package com.cozyla.widgets.calendar;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import com.cozyla.widgets.R;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

public final class CalendarWidgetRenderer {
    private static final int[] DAY_COLUMN_IDS = {
            R.id.calendar_day_1,
            R.id.calendar_day_2,
            R.id.calendar_day_3,
            R.id.calendar_day_4,
            R.id.calendar_day_5,
            R.id.calendar_day_6,
            R.id.calendar_day_7
    };

    private static final int[] DAY_LABEL_IDS = {
            R.id.calendar_day_label_1,
            R.id.calendar_day_label_2,
            R.id.calendar_day_label_3,
            R.id.calendar_day_label_4,
            R.id.calendar_day_label_5,
            R.id.calendar_day_label_6,
            R.id.calendar_day_label_7
    };

    private static final int[][] EVENT_VIEW_IDS = {
            {R.id.calendar_event_1_1, R.id.calendar_event_1_2, R.id.calendar_event_1_3, R.id.calendar_event_1_4},
            {R.id.calendar_event_2_1, R.id.calendar_event_2_2, R.id.calendar_event_2_3, R.id.calendar_event_2_4},
            {R.id.calendar_event_3_1, R.id.calendar_event_3_2, R.id.calendar_event_3_3, R.id.calendar_event_3_4},
            {R.id.calendar_event_4_1, R.id.calendar_event_4_2, R.id.calendar_event_4_3, R.id.calendar_event_4_4},
            {R.id.calendar_event_5_1, R.id.calendar_event_5_2, R.id.calendar_event_5_3, R.id.calendar_event_5_4},
            {R.id.calendar_event_6_1, R.id.calendar_event_6_2, R.id.calendar_event_6_3, R.id.calendar_event_6_4},
            {R.id.calendar_event_7_1, R.id.calendar_event_7_2, R.id.calendar_event_7_3, R.id.calendar_event_7_4}
    };

    private static final int[] SUMMARY_ALL_DAY_VIEW_IDS = {
            R.id.calendar_summary_all_day_1,
            R.id.calendar_summary_all_day_2,
            R.id.calendar_summary_all_day_3,
            R.id.calendar_summary_all_day_4,
            R.id.calendar_summary_all_day_5,
            R.id.calendar_summary_all_day_6,
            R.id.calendar_summary_all_day_7
    };

    private static final int[] TIMELINE_DAY_LABEL_IDS = {
            R.id.calendar_timeline_day_label_1,
            R.id.calendar_timeline_day_label_2,
            R.id.calendar_timeline_day_label_3,
            R.id.calendar_timeline_day_label_4,
            R.id.calendar_timeline_day_label_5,
            R.id.calendar_timeline_day_label_6,
            R.id.calendar_timeline_day_label_7
    };

    private static final int[] ALL_DAY_COLUMN_IDS = {
            R.id.calendar_all_day_1,
            R.id.calendar_all_day_2,
            R.id.calendar_all_day_3,
            R.id.calendar_all_day_4,
            R.id.calendar_all_day_5,
            R.id.calendar_all_day_6,
            R.id.calendar_all_day_7
    };

    private static final int[][] ALL_DAY_EVENT_VIEW_IDS = {
            {R.id.calendar_all_day_event_1_1, R.id.calendar_all_day_event_1_2},
            {R.id.calendar_all_day_event_2_1, R.id.calendar_all_day_event_2_2},
            {R.id.calendar_all_day_event_3_1, R.id.calendar_all_day_event_3_2},
            {R.id.calendar_all_day_event_4_1, R.id.calendar_all_day_event_4_2},
            {R.id.calendar_all_day_event_5_1, R.id.calendar_all_day_event_5_2},
            {R.id.calendar_all_day_event_6_1, R.id.calendar_all_day_event_6_2},
            {R.id.calendar_all_day_event_7_1, R.id.calendar_all_day_event_7_2}
    };

    private static final int[] TIMELINE_DAY_COLUMN_IDS = {
            R.id.calendar_timeline_day_1,
            R.id.calendar_timeline_day_2,
            R.id.calendar_timeline_day_3,
            R.id.calendar_timeline_day_4,
            R.id.calendar_timeline_day_5,
            R.id.calendar_timeline_day_6,
            R.id.calendar_timeline_day_7
    };

    private static final int[][] TIMELINE_EVENT_VIEW_IDS = {
            {R.id.calendar_timeline_event_1_1, R.id.calendar_timeline_event_1_2, R.id.calendar_timeline_event_1_3,
                    R.id.calendar_timeline_event_1_4, R.id.calendar_timeline_event_1_5, R.id.calendar_timeline_event_1_6,
                    R.id.calendar_timeline_event_1_7, R.id.calendar_timeline_event_1_8, R.id.calendar_timeline_event_1_9,
                    R.id.calendar_timeline_event_1_10},
            {R.id.calendar_timeline_event_2_1, R.id.calendar_timeline_event_2_2, R.id.calendar_timeline_event_2_3,
                    R.id.calendar_timeline_event_2_4, R.id.calendar_timeline_event_2_5, R.id.calendar_timeline_event_2_6,
                    R.id.calendar_timeline_event_2_7, R.id.calendar_timeline_event_2_8, R.id.calendar_timeline_event_2_9,
                    R.id.calendar_timeline_event_2_10},
            {R.id.calendar_timeline_event_3_1, R.id.calendar_timeline_event_3_2, R.id.calendar_timeline_event_3_3,
                    R.id.calendar_timeline_event_3_4, R.id.calendar_timeline_event_3_5, R.id.calendar_timeline_event_3_6,
                    R.id.calendar_timeline_event_3_7, R.id.calendar_timeline_event_3_8, R.id.calendar_timeline_event_3_9,
                    R.id.calendar_timeline_event_3_10},
            {R.id.calendar_timeline_event_4_1, R.id.calendar_timeline_event_4_2, R.id.calendar_timeline_event_4_3,
                    R.id.calendar_timeline_event_4_4, R.id.calendar_timeline_event_4_5, R.id.calendar_timeline_event_4_6,
                    R.id.calendar_timeline_event_4_7, R.id.calendar_timeline_event_4_8, R.id.calendar_timeline_event_4_9,
                    R.id.calendar_timeline_event_4_10},
            {R.id.calendar_timeline_event_5_1, R.id.calendar_timeline_event_5_2, R.id.calendar_timeline_event_5_3,
                    R.id.calendar_timeline_event_5_4, R.id.calendar_timeline_event_5_5, R.id.calendar_timeline_event_5_6,
                    R.id.calendar_timeline_event_5_7, R.id.calendar_timeline_event_5_8, R.id.calendar_timeline_event_5_9,
                    R.id.calendar_timeline_event_5_10},
            {R.id.calendar_timeline_event_6_1, R.id.calendar_timeline_event_6_2, R.id.calendar_timeline_event_6_3,
                    R.id.calendar_timeline_event_6_4, R.id.calendar_timeline_event_6_5, R.id.calendar_timeline_event_6_6,
                    R.id.calendar_timeline_event_6_7, R.id.calendar_timeline_event_6_8, R.id.calendar_timeline_event_6_9,
                    R.id.calendar_timeline_event_6_10},
            {R.id.calendar_timeline_event_7_1, R.id.calendar_timeline_event_7_2, R.id.calendar_timeline_event_7_3,
                    R.id.calendar_timeline_event_7_4, R.id.calendar_timeline_event_7_5, R.id.calendar_timeline_event_7_6,
                    R.id.calendar_timeline_event_7_7, R.id.calendar_timeline_event_7_8, R.id.calendar_timeline_event_7_9,
                    R.id.calendar_timeline_event_7_10}
    };

    private static final int[] NOW_LINE_IDS = {
            R.id.calendar_now_line_1,
            R.id.calendar_now_line_2,
            R.id.calendar_now_line_3,
            R.id.calendar_now_line_4,
            R.id.calendar_now_line_5,
            R.id.calendar_now_line_6,
            R.id.calendar_now_line_7
    };

    private static final int[] HOUR_LABEL_IDS = {
            R.id.calendar_hour_label_1, R.id.calendar_hour_label_2,
            R.id.calendar_hour_label_3, R.id.calendar_hour_label_4,
            R.id.calendar_hour_label_5, R.id.calendar_hour_label_6,
            R.id.calendar_hour_label_7, R.id.calendar_hour_label_8,
            R.id.calendar_hour_label_9, R.id.calendar_hour_label_10,
            R.id.calendar_hour_label_11, R.id.calendar_hour_label_12,
            R.id.calendar_hour_label_13, R.id.calendar_hour_label_14,
            R.id.calendar_hour_label_15, R.id.calendar_hour_label_16,
            R.id.calendar_hour_label_17, R.id.calendar_hour_label_18,
            R.id.calendar_hour_label_19, R.id.calendar_hour_label_20,
            R.id.calendar_hour_label_21, R.id.calendar_hour_label_22,
            R.id.calendar_hour_label_23, R.id.calendar_hour_label_24
    };

    private static final int[] HOUR_ROW_IDS = {
            R.id.calendar_hour_row_1, R.id.calendar_hour_row_2,
            R.id.calendar_hour_row_3, R.id.calendar_hour_row_4,
            R.id.calendar_hour_row_5, R.id.calendar_hour_row_6,
            R.id.calendar_hour_row_7, R.id.calendar_hour_row_8,
            R.id.calendar_hour_row_9, R.id.calendar_hour_row_10,
            R.id.calendar_hour_row_11, R.id.calendar_hour_row_12,
            R.id.calendar_hour_row_13, R.id.calendar_hour_row_14,
            R.id.calendar_hour_row_15, R.id.calendar_hour_row_16,
            R.id.calendar_hour_row_17, R.id.calendar_hour_row_18,
            R.id.calendar_hour_row_19, R.id.calendar_hour_row_20,
            R.id.calendar_hour_row_21, R.id.calendar_hour_row_22,
            R.id.calendar_hour_row_23, R.id.calendar_hour_row_24
    };

    private CalendarWidgetRenderer() {
    }

    static RemoteViews setup(Context context, int appWidgetId) {
        return status(context, appWidgetId, context.getString(R.string.calendar_widget_setup), true);
    }

    public static RemoteViews permissionRequired(Context context, int appWidgetId) {
        return status(
                context,
                appWidgetId,
                context.getString(R.string.calendar_widget_permission_required),
                true
        );
    }

    public static RemoteViews updateFailed(Context context, int appWidgetId) {
        return status(
                context,
                appWidgetId,
                context.getString(R.string.calendar_widget_update_failed),
                false
        );
    }

    public static RemoteViews render(
            Context context,
            int appWidgetId,
            List<CalendarEvent> events,
            long nowMillis
    ) {
        return render(context, appWidgetId, events, nowMillis, null);
    }

    static RemoteViews render(Context context, int appWidgetId, List<CalendarEvent> events,
                              long nowMillis, CalendarSync.Result refresh) {
        return sized(context, appWidgetId, profile ->
                renderSize(context, appWidgetId, events, nowMillis, profile, refresh));
    }

    private interface LayoutFactory {
        RemoteViews create(CalendarWidgetSizePolicy.Profile profile);
    }

    private static RemoteViews sized(Context context, int id, LayoutFactory factory) {
        Bundle options = AppWidgetManager.getInstance(context).getAppWidgetOptions(id);
        if (Build.VERSION.SDK_INT >= 31) {
            Set<SizeF> sizes = CalendarWidgetSizePolicy.exactSizes(options);
            if (!sizes.isEmpty()) {
                Map<SizeF, RemoteViews> layouts = new LinkedHashMap<>();
                for (SizeF size : sizes) {
                    RemoteViews views = factory.create(CalendarWidgetSizePolicy.fromDimensions(
                            (int) size.getWidth(), (int) size.getHeight()));
                    if (sizes.size() == 1) {
                        return views;
                    }
                    layouts.put(size, views);
                }
                return new RemoteViews(layouts);
            }
        }
        return factory.create(CalendarWidgetSizePolicy.fromOptions(options));
    }

    private static RemoteViews renderSize(Context context, int appWidgetId,
            List<CalendarEvent> events, long nowMillis, CalendarWidgetSizePolicy.Profile profile,
            CalendarSync.Result refresh) {
        CalendarWidgetMode mode = CalendarWidgetPreferences.mode(context, appWidgetId);
        CalendarDisplayRange displayRange = CalendarWidgetPreferences.displayRange(
                context,
                appWidgetId
        );
        WeekWindow week = WeekWindow.containing(
                nowMillis,
                CalendarWidgetPreferences.weekOffset(context, appWidgetId),
                TimeZone.getDefault()
        );
        RemoteViews views = baseViews(context, appWidgetId, profile, week);
        views.setViewVisibility(R.id.calendar_status, View.GONE);
        if (profile.secondaryActionsVisible) {
            boolean use24HourTime = android.text.format.DateFormat.is24HourFormat(context);
            SimpleDateFormat format = new SimpleDateFormat(use24HourTime ? "HH:mm:ss" : "h:mm:ss a",
                    Locale.getDefault());
            views.setTextViewText(R.id.calendar_checked, context.getString(
                    refresh == null ? R.string.calendar_widget_checked : refresh.label,
                    format.format(new Date(nowMillis))));
        }
        boolean showTimeline = profile.timelineVisible && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
        views.setViewVisibility(R.id.calendar_day_grid, showTimeline ? View.GONE : View.VISIBLE);
        views.setViewVisibility(R.id.calendar_timeline, showTimeline ? View.VISIBLE : View.GONE);

        if (showTimeline) {
            applyTimeline(
                    context,
                    views,
                    mode,
                    week,
                    events,
                    nowMillis,
                    profile,
                    displayRange
            );
        } else {
            applySummary(context, views, mode, week, events, nowMillis, profile);
        }

        return views;
    }

    private static RemoteViews status(
            Context context,
            int appWidgetId,
            String message,
            boolean openConfiguration
    ) {
        return sized(context, appWidgetId, profile ->
                statusSize(context, appWidgetId, message, openConfiguration, profile));
    }

    private static RemoteViews statusSize(Context context, int appWidgetId, String message,
            boolean openConfiguration, CalendarWidgetSizePolicy.Profile profile) {
        WeekWindow week = WeekWindow.containing(
                System.currentTimeMillis(),
                CalendarWidgetPreferences.weekOffset(context, appWidgetId),
                TimeZone.getDefault()
        );
        RemoteViews views = baseViews(context, appWidgetId, profile, week);
        views.setViewVisibility(R.id.calendar_day_grid, View.GONE);
        views.setViewVisibility(R.id.calendar_timeline, View.GONE);
        views.setViewVisibility(R.id.calendar_toolbar, View.GONE);
        views.setViewVisibility(R.id.calendar_status, View.VISIBLE);
        views.setTextViewText(R.id.calendar_status, message);
        views.setOnClickPendingIntent(R.id.calendar_widget_root, openConfiguration
                ? configurationIntent(context, appWidgetId)
                : broadcastIntent(context, appWidgetId, CalendarWidgetProvider.ACTION_REFRESH, 4));
        return views;
    }

    private static RemoteViews baseViews(
            Context context,
            int appWidgetId,
            CalendarWidgetSizePolicy.Profile profile,
            WeekWindow week
    ) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_calendar);
        int padding = Math.round(profile.paddingDp * context.getResources().getDisplayMetrics().density);
        views.setViewPadding(R.id.calendar_widget_root, padding, padding, padding, padding);
        // Hosts can reapply a new RemoteViews to an old hierarchy. Clear even the
        // hidden layout so permission loss and workweek changes remove old titles.
        for (int day = 0; day < DAY_COLUMN_IDS.length; day++) {
            views.setTextViewText(SUMMARY_ALL_DAY_VIEW_IDS[day], "");
            clearTitles(views, EVENT_VIEW_IDS[day]);
            clearTitles(views, ALL_DAY_EVENT_VIEW_IDS[day]);
            clearTitles(views, TIMELINE_EVENT_VIEW_IDS[day]);
        }
        views.setViewVisibility(
                R.id.calendar_toolbar,
                profile.toolbarVisible ? View.VISIBLE : View.GONE
        );
        int secondaryVisibility = profile.secondaryActionsVisible ? View.VISIBLE : View.GONE;
        views.setViewVisibility(R.id.calendar_today, secondaryVisibility);
        views.setViewVisibility(R.id.calendar_refresh, secondaryVisibility);
        views.setViewVisibility(R.id.calendar_checked, secondaryVisibility);
        views.setViewVisibility(R.id.calendar_settings, secondaryVisibility);
        views.setTextViewText(R.id.calendar_week_label, formatWeekLabel(week,
                CalendarWidgetPreferences.mode(context, appWidgetId)));

        views.setOnClickPendingIntent(
                R.id.calendar_previous,
                broadcastIntent(context, appWidgetId, CalendarWidgetProvider.ACTION_PREVIOUS_WEEK, 1)
        );
        views.setOnClickPendingIntent(
                R.id.calendar_next,
                broadcastIntent(context, appWidgetId, CalendarWidgetProvider.ACTION_NEXT_WEEK, 2)
        );
        views.setOnClickPendingIntent(
                R.id.calendar_today,
                broadcastIntent(context, appWidgetId, CalendarWidgetProvider.ACTION_TODAY, 3)
        );
        views.setOnClickPendingIntent(
                R.id.calendar_refresh,
                broadcastIntent(context, appWidgetId, CalendarWidgetProvider.ACTION_REFRESH, 4)
        );
        views.setOnClickPendingIntent(
                R.id.calendar_settings,
                configurationIntent(context, appWidgetId)
        );
        views.setOnClickPendingIntent(
                R.id.calendar_widget_root,
                openCalendarIntent(context, appWidgetId, week.startMillis())
        );
        return views;
    }

    private static void clearTitles(RemoteViews views, int[] ids) {
        for (int id : ids) {
            views.setTextViewText(id, "");
        }
    }

    private static void applySummary(
            Context context,
            RemoteViews views,
            CalendarWidgetMode mode,
            WeekWindow week,
            List<CalendarEvent> events,
            long nowMillis,
            CalendarWidgetSizePolicy.Profile profile
    ) {
        for (int dayIndex = 0; dayIndex < DAY_COLUMN_IDS.length; dayIndex++) {
            boolean visibleDay = dayIndex < mode.dayCount();
            views.setViewVisibility(DAY_COLUMN_IDS[dayIndex], visibleDay ? View.VISIBLE : View.GONE);
            if (!visibleDay) {
                continue;
            }

            long dayStart = week.dayStartMillis(dayIndex);
            long dayEnd = week.dayStartMillis(dayIndex + 1);
            applyDayLabel(
                    context,
                    views,
                    DAY_LABEL_IDS[dayIndex],
                    dayStart,
                    nowMillis,
                    profile.compactDayLabels
            );
            List<CalendarEvent> dayEvents = eventsOnDay(
                    events,
                    dayStart,
                    dayEnd,
                    week.timeZone()
            );
            int ongoing = removeOngoing(dayEvents, dayStart, dayEnd);
            applySummaryAllDayEvent(
                    context,
                    views,
                    SUMMARY_ALL_DAY_VIEW_IDS[dayIndex],
                    dayEvents, ongoing
            );
            applyEvents(
                    context,
                    views,
                    EVENT_VIEW_IDS[dayIndex],
                    dayEvents,
                    dayStart, ongoing,
                    profile
            );
        }
    }

    private static void applyTimeline(
            Context context,
            RemoteViews views,
            CalendarWidgetMode mode,
            WeekWindow week,
            List<CalendarEvent> events,
            long nowMillis,
            CalendarWidgetSizePolicy.Profile profile,
            CalendarDisplayRange displayRange
    ) {
        // Some hosts allocate more space than they advertise. A weighted grid
        // would stretch only the hour rows, not the positioned events.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setViewLayoutHeight(R.id.calendar_timeline_body, profile.timelineHeightDp,
                    TypedValue.COMPLEX_UNIT_DIP);
        }
        applyHourLabels(context, views, week.timeZone(), displayRange, profile.timelineHeightDp);
        float dayWidthDp = profile.timelineDayWidthDp(mode.dayCount());

        for (int dayIndex = 0; dayIndex < TIMELINE_DAY_COLUMN_IDS.length; dayIndex++) {
            boolean visibleDay = dayIndex < mode.dayCount();
            int visibility = visibleDay ? View.VISIBLE : View.GONE;
            views.setViewVisibility(TIMELINE_DAY_LABEL_IDS[dayIndex], visibility);
            views.setViewVisibility(ALL_DAY_COLUMN_IDS[dayIndex], visibility);
            views.setViewVisibility(TIMELINE_DAY_COLUMN_IDS[dayIndex], visibility);
            if (!visibleDay) {
                continue;
            }

            long dayStart = week.dayStartMillis(dayIndex);
            long dayEnd = week.dayStartMillis(dayIndex + 1);
            List<CalendarEvent> dayEvents = eventsOnDay(
                    events,
                    dayStart,
                    dayEnd,
                    week.timeZone()
            );
            applyDayLabel(
                    context,
                    views,
                    TIMELINE_DAY_LABEL_IDS[dayIndex],
                    dayStart,
                    nowMillis,
                    false
            );
            views.setInt(TIMELINE_DAY_COLUMN_IDS[dayIndex], "setBackgroundResource",
                    sameLocalDate(dayStart, nowMillis, week.timeZone())
                            ? R.drawable.calendar_today_column
                            : R.drawable.calendar_timeline_column_background);
            int ongoing = removeOngoing(dayEvents, dayStart, dayEnd);
            applyAllDayEvents(
                    context,
                    views,
                    ALL_DAY_EVENT_VIEW_IDS[dayIndex],
                    dayEvents, ongoing
            );
            applyTimedEvents(
                    context,
                    views,
                    TIMELINE_EVENT_VIEW_IDS[dayIndex],
                    CalendarTimelineLayout.position(
                            dayEvents,
                            dayStart,
                            dayEnd,
                            week.timeZone(),
                            displayRange
                    ),
                    profile.timelineHeightDp,
                    dayWidthDp,
                    displayRange
            );
            applyNowLine(
                    views,
                    NOW_LINE_IDS[dayIndex],
                    dayStart,
                    nowMillis,
                    week.timeZone(),
                    profile.timelineHeightDp,
                    displayRange
            );
        }
    }

    private static List<CalendarEvent> eventsOnDay(
            List<CalendarEvent> events,
            long dayStart,
            long dayEnd,
            TimeZone timeZone
    ) {
        List<CalendarEvent> dayEvents = new ArrayList<>();
        for (CalendarEvent event : events) {
            if (event.overlaps(dayStart, dayEnd, timeZone)) {
                dayEvents.add(event);
            }
        }
        return dayEvents;
    }

    private static int removeOngoing(List<CalendarEvent> events, long dayStart, long dayEnd) {
        int count = 0;
        java.util.Iterator<CalendarEvent> it = events.iterator();
        while (it.hasNext()) {
            if (it.next().isOngoing(dayStart, dayEnd)) {
                it.remove();
                count++;
            }
        }
        return count;
    }

    private static void showOngoing(Context context, RemoteViews views, int id, int count) {
        views.setViewVisibility(id, View.VISIBLE);
        views.setTextViewText(id, context.getResources().getQuantityString(
                R.plurals.calendar_widget_ongoing, count, count));
        views.setTextColor(id, context.getColor(R.color.calendar_widget_secondary));
        views.setInt(id, "setBackgroundResource", 0);
    }

    private static List<CalendarEvent> timedEvents(List<CalendarEvent> events) {
        List<CalendarEvent> timedEvents = new ArrayList<>();
        for (CalendarEvent event : events) {
            if (!event.allDay) {
                timedEvents.add(event);
            }
        }
        return timedEvents;
    }

    private static void applySummaryAllDayEvent(
            Context context,
            RemoteViews views,
            int viewId,
            List<CalendarEvent> events,
            int ongoing
    ) {
        views.setViewVisibility(viewId, View.GONE);
        List<CalendarEvent> allDayEvents = new ArrayList<>();
        for (CalendarEvent event : events) {
            if (event.allDay) {
                allDayEvents.add(event);
            }
        }
        if (allDayEvents.isEmpty()) {
            if (ongoing > 0) {
                showOngoing(context, views, viewId, ongoing);
            }
            return;
        }

        CalendarEvent first = allDayEvents.get(0);
        String text = first.title;
        if (allDayEvents.size() + ongoing > 1) {
            text = context.getString(R.string.calendar_widget_overflow, allDayEvents.size() + ongoing - 1) + " " + text;
        }
        views.setViewVisibility(viewId, View.VISIBLE);
        views.setTextViewText(viewId, text);
        views.setTextColor(viewId, context.getColor(R.color.calendar_widget_event_text));
        eventBackground(views, viewId, first.color);
    }

    private static void applyAllDayEvents(
            Context context,
            RemoteViews views,
            int[] viewIds,
            List<CalendarEvent> events,
            int ongoing
    ) {
        for (int viewId : viewIds) {
            views.setViewVisibility(viewId, View.GONE);
        }

        List<CalendarEvent> allDayEvents = new ArrayList<>();
        for (CalendarEvent event : events) {
            if (event.allDay) {
                allDayEvents.add(event);
            }
        }
        int eventCount = allDayEvents.size() + (ongoing > 0 ? 1 : 0) > viewIds.length
                ? viewIds.length - 1
                : allDayEvents.size();
        for (int index = 0; index < eventCount; index++) {
            CalendarEvent event = allDayEvents.get(index);
            int viewId = viewIds[index];
            views.setViewVisibility(viewId, View.VISIBLE);
            views.setTextViewText(viewId, event.title);
            views.setTextColor(viewId, context.getColor(R.color.calendar_widget_event_text));
            eventBackground(views, viewId, event.color);
        }

        if (ongoing > 0 && allDayEvents.size() == eventCount) {
            showOngoing(context, views, viewIds[eventCount], ongoing);
        } else if (allDayEvents.size() > eventCount) {
            int overflowViewId = viewIds[viewIds.length - 1];
            views.setViewVisibility(overflowViewId, View.VISIBLE);
            views.setTextViewText(overflowViewId, context.getString(R.string.calendar_widget_overflow, allDayEvents.size() + ongoing - eventCount));
            views.setTextColor(overflowViewId, context.getColor(R.color.calendar_widget_secondary));
            views.setInt(overflowViewId, "setBackgroundResource", 0);
        }
    }

    @android.annotation.TargetApi(Build.VERSION_CODES.S)
    private static void applyTimedEvents(
            Context context,
            RemoteViews views,
            int[] viewIds,
            List<CalendarTimelineLayout.PositionedEvent> events,
            int timelineHeightDp,
            float dayWidthDp,
            CalendarDisplayRange displayRange
    ) {
        for (int viewId : viewIds) {
            views.setViewVisibility(viewId, View.GONE);
        }

        events = CalendarTimelineLayout.fit(events, displayRange, timelineHeightDp, dayWidthDp, viewIds.length);
        int renderedCount = events.size();
        for (int index = 0; index < renderedCount; index++) {
            CalendarTimelineLayout.PositionedEvent positioned = events.get(index);
            int viewId = viewIds[index];
            float topDp = timelineHeightDp
                    * (positioned.startMinute - displayRange.startMinute())
                    / (float) displayRange.minutesShown();
            float bottomDp = timelineHeightDp
                    * (positioned.endMinute - displayRange.startMinute())
                    / (float) displayRange.minutesShown();
            float heightDp = Math.round(bottomDp) - Math.round(topDp);
            topDp = Math.round(topDp);
            float laneWidthDp = (dayWidthDp - 2f) / positioned.laneCount;
            float leftDp = 2f + positioned.lane * laneWidthDp;
            float widthDp = laneWidthDp - 2f;
            // Keep short appointments readable, even when two events touch.
            if (heightDp >= 19f) {
                heightDp -= 2f;
                topDp += 1f;
            }

            views.setViewVisibility(viewId, View.VISIBLE);
            views.setViewLayoutMargin(
                    viewId,
                    RemoteViews.MARGIN_TOP,
                    topDp,
                    TypedValue.COMPLEX_UNIT_DIP
            );
            views.setViewLayoutMargin(
                    viewId,
                    RemoteViews.MARGIN_LEFT,
                    leftDp,
                    TypedValue.COMPLEX_UNIT_DIP
            );
            views.setViewLayoutHeight(viewId, heightDp, TypedValue.COMPLEX_UNIT_DIP);
            views.setViewLayoutWidth(viewId, widthDp, TypedValue.COMPLEX_UNIT_DIP);
            float textSp = widthDp < 45f ? 10f : 11f;
            float lineDp = (textSp + 3f) * context.getResources().getConfiguration().fontScale;
            int lines = Math.max(1, Math.min(3, (int) ((heightDp - 2f) / lineDp)));
            views.setInt(viewId, "setMaxLines", lines);
            views.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, textSp);
            views.setTextColor(viewId, context.getColor(R.color.calendar_widget_event_text));
            eventBackground(views, viewId, positioned.event.color);

            if (positioned.hiddenCount > 0) {
                views.setTextViewText(viewId, context.getString(R.string.calendar_widget_overflow,
                        positioned.hiddenCount));
            } else {
                views.setTextViewText(
                        viewId,
                        formatTimelineEvent(context, positioned.event, heightDp, widthDp, lines)
                );
            }
        }
    }

    @android.annotation.TargetApi(Build.VERSION_CODES.S)
    private static void applyNowLine(
            RemoteViews views,
            int viewId,
            long dayStartMillis,
            long nowMillis,
            TimeZone timeZone,
            int timelineHeightDp,
            CalendarDisplayRange displayRange
    ) {
        views.setViewVisibility(viewId, View.GONE);
        if (!sameLocalDate(dayStartMillis, nowMillis, timeZone)) {
            return;
        }

        Calendar now = Calendar.getInstance(timeZone);
        now.setTimeInMillis(nowMillis);
        int minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        if (minute < displayRange.startMinute() || minute >= displayRange.endMinute()) {
            return;
        }

        float topDp = timelineHeightDp
                * (minute - displayRange.startMinute())
                / (float) displayRange.minutesShown();
        views.setViewVisibility(viewId, View.VISIBLE);
        views.setViewLayoutMargin(
                viewId,
                RemoteViews.MARGIN_TOP,
                Math.min(topDp, timelineHeightDp - 2f),
                TypedValue.COMPLEX_UNIT_DIP
        );
    }

    @android.annotation.TargetApi(Build.VERSION_CODES.S)
    private static void applyHourLabels(
            Context context,
            RemoteViews views,
            TimeZone timeZone,
            CalendarDisplayRange displayRange,
            int heightDp
    ) {
        boolean use24HourTime = android.text.format.DateFormat.is24HourFormat(context);
        SimpleDateFormat formatter = new SimpleDateFormat(use24HourTime ? "HH:mm" : "h a", Locale.getDefault());
        formatter.setTimeZone(timeZone);
        Calendar hour = Calendar.getInstance(timeZone);
        hour.clear();
        hour.set(2026, Calendar.JANUARY, 1, displayRange.startHour, 0, 0);
        // Keep the grid hourly, but give axis labels multiple rows when the
        // selected time span would otherwise clip the text.
        int hours = displayRange.hourCount();
        float rowDp = heightDp / (float) hours;
        float minimumDp = 14f * context.getResources().getConfiguration().fontScale;
        int step = Math.max(1, (int) Math.ceil(minimumDp / rowDp));
        for (int index = 0; index < HOUR_LABEL_IDS.length; index++) {
            views.setViewVisibility(HOUR_ROW_IDS[index], index < hours ? View.VISIBLE : View.GONE);
            if (index < hours) {
                // Round shared boundaries, not each row independently. Weighted
                // rows otherwise accumulate a visible offset from the time axis.
                int rowHeight = Math.round(rowDp * (index + 1)) - Math.round(rowDp * index);
                views.setViewLayoutHeight(HOUR_ROW_IDS[index], rowHeight, TypedValue.COMPLEX_UNIT_DIP);
            }
            int label = HOUR_LABEL_IDS[index];
            boolean show = index < hours && index % step == 0
                    && (index == 0 || hours - index >= step);
            views.setViewVisibility(label, show ? View.VISIBLE : View.GONE);
            if (show) {
                int end = index + step * 2 > hours ? hours : index + step;
                int spanDp = Math.round(rowDp * end) - Math.round(rowDp * index);
                views.setViewLayoutHeight(label, spanDp, TypedValue.COMPLEX_UNIT_DIP);
                views.setTextViewText(label, formatter.format(hour.getTime()));
            }
            hour.add(Calendar.HOUR_OF_DAY, 1);
        }
    }

    private static String formatTimelineEvent(
            Context context,
            CalendarEvent event,
            float heightDp,
            float widthDp,
            int lines
    ) {
        if (lines < 2 || heightDp < 36f || widthDp < 50f) {
            return event.title;
        }
        java.text.DateFormat formatter = android.text.format.DateFormat.getTimeFormat(context);
        return event.title
                + "\n"
                + formatter.format(new Date(event.beginMillis))
                + " - "
                + formatter.format(new Date(event.endMillis));
    }

    private static void applyDayLabel(
            Context context,
            RemoteViews views,
            int viewId,
            long dayMillis,
            long nowMillis,
            boolean compact
    ) {
        String pattern = compact ? "EEEEE\nd" : "EEE\nd";
        SimpleDateFormat formatter = new SimpleDateFormat(pattern, Locale.getDefault());
        formatter.setTimeZone(TimeZone.getDefault());
        views.setTextViewText(viewId, formatter.format(new Date(dayMillis)).toUpperCase(Locale.getDefault()));
        views.setTextViewTextSize(
                viewId,
                TypedValue.COMPLEX_UNIT_SP,
                compact ? 10f : 11f
        );

        if (sameLocalDate(dayMillis, nowMillis, TimeZone.getDefault())) {
            views.setInt(viewId, "setBackgroundResource", R.drawable.calendar_today_background);
            views.setTextColor(viewId, context.getColor(R.color.calendar_widget_today_text));
        } else {
            views.setInt(viewId, "setBackgroundResource", 0);
            views.setTextColor(viewId, context.getColor(R.color.calendar_widget_secondary));
        }
    }

    private static void applyEvents(
            Context context,
            RemoteViews views,
            int[] eventViewIds,
            List<CalendarEvent> events,
            long dayStart,
            int ongoing,
            CalendarWidgetSizePolicy.Profile profile
    ) {
        for (int eventViewId : eventViewIds) {
            views.setViewVisibility(eventViewId, View.GONE);
        }

        int slotCount = Math.min(profile.maxEventsPerDay, eventViewIds.length);
        if (events.isEmpty() && ongoing == 0) {
            int emptyViewId = eventViewIds[0];
            views.setViewVisibility(emptyViewId, View.VISIBLE);
            views.setTextViewText(emptyViewId, context.getString(R.string.calendar_widget_no_events));
            views.setTextColor(emptyViewId, context.getColor(R.color.calendar_widget_empty));
            views.setInt(emptyViewId, "setBackgroundResource", 0);
            return;
        }

        events = timedEvents(events);
        int renderedEvents = events.size() > slotCount && slotCount > 1
                ? slotCount - 1
                : Math.min(events.size(), slotCount);
        for (int index = 0; index < renderedEvents; index++) {
            CalendarEvent event = events.get(index);
            int eventViewId = eventViewIds[index];
            views.setViewVisibility(eventViewId, View.VISIBLE);
            views.setTextViewText(eventViewId, formatEvent(context, event, dayStart, profile.showEventTimes));
            views.setTextViewTextSize(
                    eventViewId,
                    TypedValue.COMPLEX_UNIT_SP,
                    profile.compactDayLabels ? 8f : 10f
            );
            views.setTextColor(eventViewId, context.getColor(R.color.calendar_widget_event_text));
            eventBackground(views, eventViewId, event.color);
        }

        if (events.size() > renderedEvents) {
            if (slotCount == 1) {
                int overflow = events.size() - 1;
                if (overflow > 0) {
                    CalendarEvent event = events.get(0);
                    views.setTextViewText(
                            eventViewIds[0],
                            context.getString(R.string.calendar_widget_overflow, overflow) + " " + event.title
                    );
                }
            } else {
                int overflowViewId = eventViewIds[slotCount - 1];
                views.setViewVisibility(overflowViewId, View.VISIBLE);
                views.setTextViewText(
                        overflowViewId,
                        context.getString(R.string.calendar_widget_overflow, events.size() - renderedEvents)
                );
                views.setTextColor(overflowViewId, context.getColor(R.color.calendar_widget_secondary));
                views.setInt(overflowViewId, "setBackgroundResource", 0);
            }
        }
    }

    private static String formatEvent(Context context, CalendarEvent event, long dayStart, boolean showTime) {
        if (!showTime) {
            return event.title;
        }
        String start = event.beginMillis < dayStart
                ? context.getString(R.string.calendar_widget_continue)
                : android.text.format.DateFormat.getTimeFormat(context).format(new Date(event.beginMillis));
        return start + "\n" + event.title;
    }

    private static boolean sameLocalDate(long first, long second, TimeZone timeZone) {
        Calendar firstDate = Calendar.getInstance(timeZone);
        firstDate.setTimeInMillis(first);
        Calendar secondDate = Calendar.getInstance(timeZone);
        secondDate.setTimeInMillis(second);
        return firstDate.get(Calendar.ERA) == secondDate.get(Calendar.ERA)
                && firstDate.get(Calendar.YEAR) == secondDate.get(Calendar.YEAR)
                && firstDate.get(Calendar.DAY_OF_YEAR) == secondDate.get(Calendar.DAY_OF_YEAR);
    }

    private static String formatWeekLabel(WeekWindow week, CalendarWidgetMode mode) {
        long start = week.startMillis();
        long end = week.dayStartMillis(mode.dayCount() - 1);
        Calendar startDate = Calendar.getInstance(week.timeZone());
        startDate.setTimeInMillis(start);
        Calendar endDate = Calendar.getInstance(week.timeZone());
        endDate.setTimeInMillis(end);
        boolean sameMonth = startDate.get(Calendar.YEAR) == endDate.get(Calendar.YEAR)
                && startDate.get(Calendar.MONTH) == endDate.get(Calendar.MONTH);
        SimpleDateFormat startFormat = new SimpleDateFormat(
                startDate.get(Calendar.YEAR) == endDate.get(Calendar.YEAR) ? "MMM d" : "MMM d, yyyy",
                Locale.getDefault());
        SimpleDateFormat endFormat = new SimpleDateFormat(
                sameMonth ? "d, yyyy" : "MMM d, yyyy",
                Locale.getDefault()
        );
        startFormat.setTimeZone(week.timeZone());
        endFormat.setTimeZone(week.timeZone());
        return startFormat.format(new Date(start)) + " - " + endFormat.format(new Date(end));
    }

    private static void eventBackground(RemoteViews views, int id, int color) {
        int tint = pastelColor(color);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Reapply can reuse an empty or overflow slot with no background.
            views.setInt(id, "setBackgroundResource", R.drawable.calendar_event_background);
            views.setColorStateList(id, "setBackgroundTintList", ColorStateList.valueOf(tint));
        } else {
            views.setInt(id, "setBackgroundColor", tint);
        }
    }

    private static int pastelColor(int color) {
        float sourceWeight = 0.24f;
        int red = Math.round(Color.red(color) * sourceWeight + 255 * (1 - sourceWeight));
        int green = Math.round(Color.green(color) * sourceWeight + 255 * (1 - sourceWeight));
        int blue = Math.round(Color.blue(color) * sourceWeight + 255 * (1 - sourceWeight));
        return Color.rgb(red, green, blue);
    }

    private static PendingIntent broadcastIntent(
            Context context,
            int appWidgetId,
            String action,
            int actionCode
    ) {
        Intent intent = new Intent(context, CalendarWidgetProvider.class)
                .setAction(action)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        return PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + actionCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static PendingIntent configurationIntent(Context context, int appWidgetId) {
        Intent intent = new Intent(context, CalendarWidgetConfigureActivity.class)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        return PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 5,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static PendingIntent openCalendarIntent(Context context, int appWidgetId, long timeMillis) {
        Uri uri = CalendarContract.CONTENT_URI.buildUpon()
                .appendPath("time")
                .appendPath(String.valueOf(timeMillis))
                .build();
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        return PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 6,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
