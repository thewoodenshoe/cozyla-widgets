package com.cozyla.widgets.calendar;

import android.Manifest;
import android.content.pm.PackageManager;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.cozyla.widgets.R;

public final class CalendarWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_PREVIOUS_WEEK = "com.cozyla.widgets.calendar.PREVIOUS_WEEK";
    public static final String ACTION_NEXT_WEEK = "com.cozyla.widgets.calendar.NEXT_WEEK";
    public static final String ACTION_TODAY = "com.cozyla.widgets.calendar.TODAY";
    public static final String ACTION_REFRESH = "com.cozyla.widgets.calendar.REFRESH";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, manager, appWidgetId);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(
            Context context,
            AppWidgetManager manager,
            int appWidgetId,
            Bundle newOptions
    ) {
        updateWidget(context, manager, appWidgetId);
    }

    @Override
    public void onDisabled(Context context) {
        CalendarWidgetUpdateScheduler.stopWatching(context);
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            CalendarWidgetUpdateScheduler.cancel(context, appWidgetId);
            CalendarWidgetPreferences.delete(context, appWidgetId);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (CalendarWidgetUpdateScheduler.ACTION_TICK.equals(action)) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, CalendarWidgetProvider.class));
            boolean active = false;
            for (int id : ids) {
                if (CalendarWidgetPreferences.isConfigured(context, id)) {
                    active = true;
                    updateWidget(context, manager, id);
                }
            }
            if (!active) {
                CalendarWidgetUpdateScheduler.stopWatching(context);
            }
            return;
        }
        if (Intent.ACTION_TIMEZONE_CHANGED.equals(action) || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)) {
            refreshAllWidgets(context);
            return;
        }
        if (ACTION_PREVIOUS_WEEK.equals(action)
                || ACTION_NEXT_WEEK.equals(action)
                || ACTION_TODAY.equals(action)
                || ACTION_REFRESH.equals(action)) {
            int appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
            );
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                if (ACTION_PREVIOUS_WEEK.equals(action)) {
                    CalendarWidgetPreferences.changeWeekOffset(context, appWidgetId, -1);
                } else if (ACTION_NEXT_WEEK.equals(action)) {
                    CalendarWidgetPreferences.changeWeekOffset(context, appWidgetId, 1);
                } else if (ACTION_TODAY.equals(action)) {
                    CalendarWidgetPreferences.resetWeekOffset(context, appWidgetId);
                }

                boolean manual = ACTION_REFRESH.equals(action);
                if (manual) {
                    Toast.makeText(context, R.string.calendar_widget_refreshing, Toast.LENGTH_SHORT).show();
                }
                updateWidget(context, AppWidgetManager.getInstance(context), appWidgetId, manual);
            }
            return;
        }

        super.onReceive(context, intent);
    }

    public static void refreshAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName provider = new ComponentName(context, CalendarWidgetProvider.class);
        int[] widgetIds = manager.getAppWidgetIds(provider);
        for (int widgetId : widgetIds) {
            updateWidget(context, manager, widgetId);
        }
    }

    static void updateWidget(Context context, AppWidgetManager manager, int appWidgetId) {
        updateWidget(context, manager, appWidgetId, false);
    }

    private static void updateWidget(Context context, AppWidgetManager manager, int appWidgetId,
                                     boolean manual) {
        if (!CalendarWidgetPreferences.isConfigured(context, appWidgetId)
                || CalendarWidgetPreferences.calendarIds(context, appWidgetId).isEmpty()) {
            manager.updateAppWidget(appWidgetId, CalendarWidgetRenderer.setup(context, appWidgetId));
        } else if (context.checkSelfPermission(Manifest.permission.READ_CALENDAR)
                != PackageManager.PERMISSION_GRANTED) {
            CalendarWidgetUpdateScheduler.cancel(context, appWidgetId);
            CalendarWidgetUpdateScheduler.stopWatching(context);
            manager.updateAppWidget(appWidgetId, CalendarWidgetRenderer.permissionRequired(context, appWidgetId));
        } else if (!CalendarWidgetUpdateScheduler.schedule(context, appWidgetId, manual)) {
            manager.updateAppWidget(appWidgetId, CalendarWidgetRenderer.updateFailed(context, appWidgetId));
        }
    }
}
