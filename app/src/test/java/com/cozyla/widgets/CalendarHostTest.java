package com.cozyla.widgets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Application;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.provider.Settings;
import android.util.SizeF;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.cozyla.widgets.calendar.CalendarDisplayRange;
import com.cozyla.widgets.calendar.CalendarEvent;
import com.cozyla.widgets.calendar.CalendarWidgetMode;
import com.cozyla.widgets.calendar.CalendarWidgetPreferences;
import com.cozyla.widgets.calendar.CalendarWidgetProvider;
import com.cozyla.widgets.calendar.CalendarWidgetRenderer;
import com.cozyla.widgets.calendar.CalendarWidgetSizePolicy;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.GregorianCalendar;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "en-rUS-mdpi")
public class CalendarHostTest {
    private static final int ID = 410;
    private final Context context = ApplicationProvider.getApplicationContext();
    private final AppWidgetManager manager = AppWidgetManager.getInstance(context);
    private final long monday = new GregorianCalendar(2026, 5, 22, 0, 0).getTimeInMillis();

    @Before
    public void bind() {
        Shadows.shadowOf(manager).bindAppWidgetId(ID, new ComponentName(context, CalendarWidgetProvider.class));
        CalendarWidgetPreferences.save(context, ID, CalendarWidgetMode.WEEK,
                Collections.singleton(1L), CalendarDisplayRange.of(0, 24));
    }

    private CalendarEvent event(String title, int minute, int duration) {
        return new CalendarEvent(title, monday + minute * 60000L,
                monday + (minute + duration) * 60000L, false, 0xff007788);
    }

    private void resize(int width, int height) {
        Bundle options = new Bundle();
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height);
        manager.updateAppWidgetOptions(ID, options);
    }

    private View layout(int width, int height, List<CalendarEvent> events) {
        resize(width, height);
        RemoteViews views = CalendarWidgetRenderer.render(context, ID, events, monday);
        View root = views.apply(context, new FrameLayout(context));
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, height);
        return root;
    }

    @Test
    public void navigationAndRemovalOnlyAffectOneWidget() {
        int other = ID + 1;
        Shadows.shadowOf(manager).bindAppWidgetId(other, new ComponentName(context, CalendarWidgetProvider.class));
        CalendarWidgetPreferences.save(context, other, CalendarWidgetMode.WORKWEEK, Collections.singleton(3L));
        CalendarWidgetProvider provider = new CalendarWidgetProvider();
        provider.onReceive(context, new Intent(CalendarWidgetProvider.ACTION_NEXT_WEEK)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, ID));
        assertEquals(1, CalendarWidgetPreferences.weekOffset(context, ID));
        assertEquals(0, CalendarWidgetPreferences.weekOffset(context, other));
        provider.onDeleted(context, new int[]{ID});
        assertFalse(CalendarWidgetPreferences.isConfigured(context, ID));
        assertEquals(0, CalendarWidgetPreferences.weekOffset(context, ID));
        assertEquals(Collections.singleton(3L), CalendarWidgetPreferences.calendarIds(context, other));
    }

    @Test
    public void summaryControlsAndTimesFollowAvailableSpace() {
        for (int width : new int[]{419, 420, 459, 460, 488}) {
            for (int height : new int[]{159, 160, 189, 190, 239, 240}) {
                View root = layout(width, height, Collections.singletonList(event("Visit", 600, 60)));
                assertEquals(height >= 160 ? View.VISIBLE : View.GONE,
                        root.findViewById(R.id.calendar_toolbar).getVisibility());
                View settings = root.findViewById(R.id.calendar_settings);
                boolean actions = width >= 460 && height >= 160;
                assertEquals(actions ? View.VISIBLE : View.GONE, settings.getVisibility());
                if (actions) {
                    assertTrue(settings.getHeight() >= 48 && settings.getWidth() >= 48);
                }
                TextView item = root.findViewById(R.id.calendar_event_1_1);
                assertEquals(width >= 460 && height >= 190, item.getText().toString().contains("\n"));
            }
        }
    }

    @Test
    public void weekLabelIncludesBothYearsAtNewYear() {
        resize(620, 300);
        long newYear = new GregorianCalendar(2027, 0, 1, 12, 0).getTimeInMillis();
        View root = CalendarWidgetRenderer.render(context, ID, Collections.emptyList(), newYear)
                .apply(context, new FrameLayout(context));
        assertEquals("Dec 28, 2026 - Jan 3, 2027",
                root.<TextView>findViewById(R.id.calendar_week_label).getText().toString());
    }

    @Test
    public void manualRefreshIsDistinctFromProviderChangesAndWatcherStopsWithLastWidget() {
        Shadows.shadowOf((Application) context).grantPermissions(Manifest.permission.READ_CALENDAR);
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        CalendarWidgetProvider provider = new CalendarWidgetProvider();
        provider.onReceive(context, new Intent(CalendarWidgetProvider.ACTION_REFRESH)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, ID));
        JobInfo watch = scheduler.getAllPendingJobs().stream()
                .filter(job -> job.getTriggerContentUris() != null).findFirst().get();
        assertEquals(CalendarContract.CONTENT_URI, watch.getTriggerContentUris()[0].getUri());
        assertFalse(watch.getExtras().getBoolean("manual_refresh"));
        assertTrue(scheduler.getAllPendingJobs().stream()
                .anyMatch(job -> job.getExtras().getBoolean("manual_refresh")));
        provider.onUpdate(context, manager, new int[]{ID});
        assertFalse(scheduler.getAllPendingJobs().stream()
                .anyMatch(job -> job.getExtras().getBoolean("manual_refresh")));
        provider.onDeleted(context, new int[]{ID});
        provider.onDisabled(context);
        assertTrue(scheduler.getAllPendingJobs().isEmpty());
    }

    @Test
    public void calendarUsesOneFiveMinuteNonWakeupAlarmWithoutRequestingAccountSync() {
        Shadows.shadowOf((Application) context).grantPermissions(Manifest.permission.READ_CALENDAR);
        CalendarWidgetProvider provider = new CalendarWidgetProvider();
        provider.onUpdate(context, manager, new int[]{ID});
        CalendarWidgetProvider.refreshAllWidgets(context);
        org.robolectric.shadows.ShadowAlarmManager alarms =
                Shadows.shadowOf(context.getSystemService(AlarmManager.class));
        assertEquals(1, alarms.getScheduledAlarms().size());
        org.robolectric.shadows.ShadowAlarmManager.ScheduledAlarm tick = alarms.peekNextScheduledAlarm();
        assertEquals(AlarmManager.ELAPSED_REALTIME, tick.type);
        assertEquals(300_000L, tick.interval);
        Intent action = Shadows.shadowOf(tick.operation).getSavedIntent();
        assertEquals(new ComponentName(context, CalendarWidgetProvider.class), action.getComponent());
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        scheduler.cancelAll();
        provider.onReceive(context, action);
        assertTrue(scheduler.getAllPendingJobs().stream()
                .anyMatch(job -> job.getExtras().getInt("app_widget_id") == ID
                        && !job.getExtras().getBoolean("manual_refresh")));
        assertEquals(1, alarms.getScheduledAlarms().size());
        provider.onDisabled(context);
        assertTrue(alarms.getScheduledAlarms().isEmpty());
    }

    @Test
    public void roundedEventTintSurvivesEmptyAndRecoloredReapply() {
        for (int[] size : new int[][]{{300, 120}, {620, 160}, {300, 300}, {620, 300},
                {500, 360}, {662, 411}, {1000, 700}}) {
            boolean timeline = size[0] >= 500 && size[1] >= 360;
            View root = layout(size[0], size[1], Collections.singletonList(event("Class", 600, 90)));
            TextView chip = root.findViewById(timeline
                    ? R.id.calendar_timeline_event_1_1 : R.id.calendar_event_1_1);
            assertTrue(chip.getBackground() instanceof GradientDrawable);
            int firstColor = chip.getBackgroundTintList().getDefaultColor();
            CalendarWidgetRenderer.render(context, ID, Collections.emptyList(), monday).reapply(context, root);
            CalendarEvent changed = new CalendarEvent("Swim", monday + 36000000,
                    monday + 39600000, false, 0xffdb5242);
            CalendarWidgetRenderer.render(context, ID, Collections.singletonList(changed), monday)
                    .reapply(context, root);
            assertTrue(chip.getBackground() instanceof GradientDrawable);
            assertTrue(firstColor != chip.getBackgroundTintList().getDefaultColor());
            assertTrue(chip.getText().toString().contains("Swim"));
            if (timeline) {
                CalendarWidgetSizePolicy.Profile profile =
                        CalendarWidgetSizePolicy.fromDimensions(size[0], size[1]);
                assertEquals(profile.timelineHeightDp, root.findViewById(R.id.calendar_timeline_day_grid).getHeight());
                assertEquals(profile.timelineDayWidthDp(7),
                        root.findViewById(R.id.calendar_timeline_day_1).getWidth(), 1f);
            }
        }
    }

    @Test
    public void localReadTimeChangesOnRefreshAndRespectsSystemFormat() {
        Settings.System.putString(context.getContentResolver(), Settings.System.TIME_12_24, "24");
        View root = layout(662, 427, Collections.emptyList());
        TextView label = root.findViewById(R.id.calendar_checked);
        assertEquals(View.VISIBLE, label.getVisibility());
        assertTrue(label.getText().toString().endsWith("00:00:00"));
        CalendarWidgetRenderer.render(context, ID, Collections.emptyList(), monday + 5000)
                .reapply(context, root);
        assertTrue(label.getText().toString().endsWith("00:00:05"));
    }

    @Test
    public void spanningRecordsNeverConsumeAppointmentLanesOrCompactSlots() {
        CalendarWidgetPreferences.save(context, ID, CalendarWidgetMode.WEEK,
                Collections.singleton(1L), CalendarDisplayRange.of(8, 22));
        List<CalendarEvent> week = Arrays.asList(event("Span A", -1440, 5_000_000),
                event("Span B", -1440, 5_000_000), event("Visit", 600, 60));
        View root = layout(662, 427, week);
        TextView visit = root.findViewById(R.id.calendar_timeline_event_1_1);
        assertEquals("Visit", visit.getText().toString());
        assertTrue(visit.getWidth() > 75 && visit.getHeight() < 30);
        assertEquals(View.GONE, root.findViewById(R.id.calendar_timeline_event_7_1).getVisibility());
        assertEquals("2 ongoing", root.<TextView>findViewById(R.id.calendar_all_day_event_1_1)
                .getText().toString());
        CalendarWidgetRenderer.render(context, ID, Collections.singletonList(week.get(2)), monday)
                .reapply(context, root);
        assertEquals(View.GONE, root.findViewById(R.id.calendar_all_day_event_1_1).getVisibility());

        View small = layout(300, 120, week);
        assertEquals("Visit", small.<TextView>findViewById(R.id.calendar_event_1_1).getText().toString());
        assertEquals("2 ongoing", small.<TextView>findViewById(R.id.calendar_summary_all_day_1)
                .getText().toString());
        assertEquals(View.GONE, small.findViewById(R.id.calendar_event_2_1).getVisibility());
        View crowded = layout(662, 427, Collections.nCopies(5, week.get(0)));
        assertEquals("5 ongoing", crowded.<TextView>findViewById(R.id.calendar_all_day_event_1_1)
                .getText().toString());
    }

    @Test
    public void timelineContainsShortAdjacentAndLastMinuteEvents() {
        View root = layout(500, 360, Arrays.asList(event("A", 600, 5), event("B", 605, 5),
                event("Late", 1439, 5)));
        View day = root.findViewById(R.id.calendar_timeline_day_1);
        Rect previous = new Rect();
        for (int id : new int[]{R.id.calendar_timeline_event_1_1, R.id.calendar_timeline_event_1_2,
                R.id.calendar_timeline_event_1_3}) {
            View view = day.findViewById(id);
            assertEquals(View.VISIBLE, view.getVisibility());
            Rect rect = new Rect();
            view.getHitRect(rect);
            assertTrue(rect.toString(), rect.height() >= 12 && rect.bottom <= day.getHeight());
            assertFalse(rect.toString(), Rect.intersects(rect, previous));
            previous = rect;
        }
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    public void shortOverlappingChipsCannotClipAPartialSecondLine() {
        View root = layout(610, 580, Arrays.asList(
                event("First", 540, 120), event("A long overlapping appointment", 600, 60)));
        TextView item = root.findViewById(R.id.calendar_timeline_event_1_2);
        assertEquals(1, item.getMaxLines());
        assertEquals(1, item.getLineCount());
        assertTrue(item.getLayout().getEllipsisCount(0) > 0);
        assertTrue(item.getLayout().getLineBottom(0) <= item.getHeight());
    }

    @Test
    public void extraLauncherSpaceDoesNotStretchTheHourScaleAwayFromAppointments() {
        CalendarWidgetPreferences.save(context, ID, CalendarWidgetMode.WEEK,
                Collections.singleton(1L), CalendarDisplayRange.of(8, 22));
        View root = layout(640, 387, Collections.singletonList(event("Afternoon", 1080, 60)));
        root.measure(View.MeasureSpec.makeMeasureSpec(662, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(411, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 662, 411);
        View grid = root.findViewById(R.id.calendar_timeline_day_grid);
        View label = root.findViewById(R.id.calendar_hour_label_11);
        View event = root.findViewById(R.id.calendar_timeline_event_1_1);
        assertEquals(View.VISIBLE, label.getVisibility());
        assertEquals(10f / 14f * grid.getHeight(), label.getTop(), 1f);
        assertEquals(label.getTop(), event.getTop(), 1f);
        assertEquals(label.getTop(), root.findViewById(R.id.calendar_hour_row_11).getTop());
    }

    @Test
    public void denseAxisGroupsLabelsWithoutChangingTheHourlyGrid() {
        View root = layout(500, 360, Collections.emptyList());
        View first = root.findViewById(R.id.calendar_hour_label_1);
        assertTrue(first.getHeight() >= 15);
        assertEquals(View.GONE, root.findViewById(R.id.calendar_hour_label_2).getVisibility());
        assertEquals(View.VISIBLE, root.findViewById(R.id.calendar_hour_row_2).getVisibility());
        assertEquals(root.findViewById(R.id.calendar_hour_row_3).getTop(),
                root.findViewById(R.id.calendar_hour_label_3).getTop(), 1);
    }

    @Test
    public void crowdedTimelineHasVisibleCountInsideItsDay() {
        View root = layout(500, 360, Collections.nCopies(15, event("Meeting", 600, 60)));
        FrameLayout day = root.findViewById(R.id.calendar_timeline_day_1);
        boolean overflow = false;
        for (int index = 0; index < day.getChildCount(); index++) {
            TextView child = (TextView) day.getChildAt(index);
            if (child.getVisibility() != View.VISIBLE || child.getId() == R.id.calendar_now_line_1) {
                continue;
            }
            assertTrue(child.getRight() <= day.getWidth());
            assertTrue(child.getWidth() >= 20);
            overflow |= child.getText().toString().contains("+");
        }
        assertTrue(overflow);
    }

    @Test
    public void summaryUsesSystemTimeAndDistinguishesOvernightContinuation() {
        Settings.System.putString(context.getContentResolver(), Settings.System.TIME_12_24, "24");
        View root = layout(620, 300, Arrays.asList(event("Late", 1380, 120)));
        assertTrue(root.<TextView>findViewById(R.id.calendar_event_1_1).getText().toString().startsWith("23:00"));
        assertFalse(root.<TextView>findViewById(R.id.calendar_event_2_1).getText().toString().startsWith("23:00"));
    }

    @Test
    public void exactSizeTakesPriorityOverUnrelatedMinimumBounds() {
        Bundle options = new Bundle();
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 100);
        options.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES,
                new ArrayList<>(Collections.singletonList(new SizeF(900, 480))));
        manager.updateAppWidgetOptions(ID, options);
        View root = CalendarWidgetRenderer.render(context, ID, Collections.emptyList(), monday)
                .apply(context, new FrameLayout(context));
        assertEquals(View.VISIBLE, root.findViewById(R.id.calendar_timeline).getVisibility());
    }

    @Test
    @Config(sdk = {28, 34})
    public void resizesAcrossBreakpointsAndReappliesWithoutStaleContent() {
        for (int[] size : new int[][]{{250, 100}, {300, 120}, {620, 160}, {300, 300},
                {620, 300}, {499, 360}, {500, 359}, {500, 360}, {500, 800}, {1000, 700}}) {
            View root = layout(size[0], size[1], Arrays.asList(event("Meeting", 720, 60)));
            boolean timeline = android.os.Build.VERSION.SDK_INT >= 31 && size[0] >= 500 && size[1] >= 360;
            TextView item = root.findViewById(timeline ? R.id.calendar_timeline_event_1_1 : R.id.calendar_event_1_1);
            assertEquals(View.VISIBLE, item.getVisibility());
            assertTrue(item.getHeight() > 0 && item.getWidth() > 0);
            CalendarWidgetRenderer.permissionRequired(context, ID).reapply(context, root);
            assertEquals(View.VISIBLE, root.findViewById(R.id.calendar_status).getVisibility());
            assertEquals("", item.getText().toString());
        }
    }
}
