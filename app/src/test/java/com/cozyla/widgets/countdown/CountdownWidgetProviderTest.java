package com.cozyla.widgets.countdown;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.widget.Chronometer;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.cozyla.widgets.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class CountdownWidgetProviderTest {
    @Test
    public void runningTimerUsesCountdownChronometerForLocalSecondTicks() {
        Context context = ApplicationProvider.getApplicationContext();
        int widgetId = 8801;
        CountdownPreferences.delete(context, widgetId);
        CountdownPreferences.setDuration(context, widgetId, 125_000L);
        CountdownPreferences.start(context, widgetId, 125_000L);

        RemoteViews views = CountdownWidgetProvider.buildViews(context, widgetId);
        View root = views.apply(context, new FrameLayout(context));

        assertEquals(View.GONE, root.findViewById(R.id.countdown_static_time).getVisibility());
        Chronometer chronometer = root.findViewById(R.id.countdown_chronometer);
        assertEquals(View.VISIBLE, chronometer.getVisibility());
        assertTrue(chronometer.isCountDown());
        assertTrue(chronometer.getBase() > SystemClock.elapsedRealtime());
    }

    @Test
    public void stoppedTimerKeepsStaticTimeVisible() {
        Context context = ApplicationProvider.getApplicationContext();
        int widgetId = 8802;
        CountdownPreferences.delete(context, widgetId);
        CountdownPreferences.setDuration(context, widgetId, 70_000L);

        RemoteViews views = CountdownWidgetProvider.buildViews(context, widgetId);
        View root = views.apply(context, new FrameLayout(context));

        assertEquals(View.GONE, root.findViewById(R.id.countdown_chronometer).getVisibility());
        TextView staticTime = root.findViewById(R.id.countdown_static_time);
        assertEquals(View.VISIBLE, staticTime.getVisibility());
        assertEquals("01:10", staticTime.getText().toString());
    }

    @Test
    public void startUsesOneDeadlineAndResetRejectsOldFinish() {
        Context context = ApplicationProvider.getApplicationContext();
        ShadowAlarmManager alarms = Shadows.shadowOf(context.getSystemService(AlarmManager.class));
        alarms.setCanScheduleExactAlarms(true);
        int id = widget(context);
        CountdownPreferences.setDuration(context, id, 10_000);
        CountdownWidgetProvider.handleAction(context, CountdownWidgetProvider.ACTION_START_PAUSE, id);
        assertEquals(1, alarms.getScheduledAlarms().size());
        assertEquals(AlarmManager.ELAPSED_REALTIME_WAKEUP, alarms.peekNextScheduledAlarm().type);
        View view = CountdownWidgetProvider.buildViews(context, id).apply(context, new FrameLayout(context));
        assertEquals("00:10", ((Chronometer) view.findViewById(R.id.countdown_chronometer)).getText().toString());
        CountdownWidgetProvider.handleAction(context, CountdownWidgetProvider.ACTION_RESET, id);
        deliverFinish(context, id);
        assertTrue(alarms.getScheduledAlarms().isEmpty());
        assertEquals("00:10", staticDisplay(context, id));
    }

    @Test
    public void startWithoutAlarmAccessDoesNotClaimRunning() {
        Context context = ApplicationProvider.getApplicationContext();
        ShadowAlarmManager alarms = Shadows.shadowOf(context.getSystemService(AlarmManager.class));
        alarms.setCanScheduleExactAlarms(false);
        int id = widget(context);
        CountdownWidgetProvider.handleAction(context, CountdownWidgetProvider.ACTION_START_PAUSE, id);
        assertTrue(alarms.getScheduledAlarms().isEmpty());
        assertEquals("05:00", staticDisplay(context, id));
    }

    @Test
    public void pauseResumeRecoveryAndDeletionAreIsolatedByWidget() {
        Context context = ApplicationProvider.getApplicationContext();
        ShadowAlarmManager alarms = Shadows.shadowOf(context.getSystemService(AlarmManager.class));
        alarms.setCanScheduleExactAlarms(true);
        int a = widget(context);
        int b = widget(context);
        CountdownPreferences.setDuration(context, a, 10_000);
        CountdownWidgetProvider.handleAction(context, CountdownWidgetProvider.ACTION_START_PAUSE, a);
        CountdownWidgetProvider.handleAction(context, CountdownWidgetProvider.ACTION_START_PAUSE, b);
        assertEquals(2, alarms.getScheduledAlarms().size());
        org.robolectric.shadows.ShadowSystemClock.advanceBy(Duration.ofMillis(7400));
        CountdownWidgetProvider.handleAction(context, CountdownWidgetProvider.ACTION_START_PAUSE, a);
        assertEquals("00:03", staticDisplay(context, a));
        assertEquals(1, alarms.getScheduledAlarms().size());
        deliverFinish(context, a);
        assertEquals("00:03", staticDisplay(context, a));
        CountdownWidgetProvider.handleAction(context, CountdownWidgetProvider.ACTION_START_PAUSE, a);
        deliverFinish(context, a);
        long deadline = CountdownPreferences.state(context, a).deadline;
        assertEquals(SystemClock.elapsedRealtime() + 2600, deadline);
        CountdownAlarm.cancel(context, a);
        CountdownWidgetProvider.updateWidget(context, a);
        assertEquals(2, alarms.getScheduledAlarms().size());
        assertEquals(deadline, alarms.peekNextScheduledAlarm().triggerAtTime);
        new CountdownWidgetProvider().onDeleted(context, new int[] {a});
        deliverFinish(context, a);
        assertEquals(1, alarms.getScheduledAlarms().size());
        assertTrue(CountdownPreferences.state(context, b).running);
        assertEquals("05:00", staticDisplay(context, a));
    }

    @Test
    public void localSoundPreservesPcmAndRejectsInvalidOrOverlongClips() throws IOException {
        byte[] clip = new byte[CountdownHorn.RATE * 2 * 8];
        clip[0] = 1;
        clip[1] = 2;
        clip[clip.length - 1] = -1;
        short[] audio = CountdownHorn.readAlert(new ByteArrayInputStream(clip));
        assertEquals(8 * CountdownHorn.RATE, audio.length);
        assertEquals(513, audio[0]);
        assertEquals(-256, audio[audio.length - 1]);
        for (int invalid : new int[] {0, 3, clip.length + 2}) {
            assertArrayEquals(CountdownHorn.samples(),
                    CountdownHorn.readAlert(new ByteArrayInputStream(new byte[invalid])));
        }
    }

    @Test
    public void completionSignalHasTwoAudibleBurstsAndNoClipping() {
        short[] pcm = CountdownHorn.samples();
        int rate = CountdownHorn.RATE;
        assertEquals(14 * rate / 10, pcm.length);
        long first = 0;
        long second = 0;
        for (int i = 0; i < pcm.length; i++) {
            int level = Math.abs((int) pcm[i]);
            assertTrue(level < 31000);
            if (i < rate * 4 / 10) {
                first += level;
            } else if (i < rate * 56 / 100) {
                assertEquals(0, level);
            } else {
                second += level;
            }
        }
        assertTrue(first > rate * 1000L);
        assertTrue(second > first);
    }

    private static int widget(Context context) {
        return Shadows.shadowOf(AppWidgetManager.getInstance(context))
                .createWidget(CountdownWidgetProvider.class, R.layout.widget_countdown);
    }

    private static void deliverFinish(Context context, int id) {
        new CountdownWidgetProvider().onReceive(context, new Intent(CountdownWidgetProvider.ACTION_FINISH)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
    }

    private static String staticDisplay(Context context, int id) {
        View root = CountdownWidgetProvider.buildViews(context, id).apply(context, new FrameLayout(context));
        TextView value = root.findViewById(R.id.countdown_static_time);
        assertEquals(View.VISIBLE, value.getVisibility());
        return value.getText().toString();
    }
}
