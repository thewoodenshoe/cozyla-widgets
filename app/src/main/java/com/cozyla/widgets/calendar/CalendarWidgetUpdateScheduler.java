package com.cozyla.widgets.calendar;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.PersistableBundle;
import android.os.SystemClock;
import android.provider.CalendarContract;

public final class CalendarWidgetUpdateScheduler {
    static final String ACTION_TICK = "com.cozyla.widgets.calendar.LOCAL_TICK";
    private static final long REFRESH_INTERVAL = 5 * 60_000L;
    static final String EXTRA_WIDGET_ID = "app_widget_id";
    static final String EXTRA_MANUAL = "manual_refresh";
    static final int WATCH_JOB_ID = 2600;
    private static final int JOB_ID_BASE = 20_000;

    private CalendarWidgetUpdateScheduler() {
    }

    // One non-waking timer for the whole provider. Don't slide its start time
    // forward on every edit, resize or manual refresh.
    private static void ensureTimer(Context context) {
        Intent intent = new Intent(context, CalendarWidgetProvider.class).setAction(ACTION_TICK);
        PendingIntent existing = PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (existing != null) {
            return;
        }
        PendingIntent tick = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        try {
            context.getSystemService(AlarmManager.class).setRepeating(AlarmManager.ELAPSED_REALTIME,
                    SystemClock.elapsedRealtime() + REFRESH_INTERVAL, REFRESH_INTERVAL, tick);
        } catch (SecurityException | IllegalStateException restricted) {
            // The provider change trigger and host updates remain available.
            tick.cancel();
        }
    }

    private static void stopTimer(Context context) {
        Intent intent = new Intent(context, CalendarWidgetProvider.class).setAction(ACTION_TICK);
        PendingIntent tick = PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (tick != null) {
            context.getSystemService(AlarmManager.class).cancel(tick);
            tick.cancel();
        }
    }

    static boolean schedule(Context context, int appWidgetId, boolean manual) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            return false;
        }

        ensureTimer(context);
        CalendarWidgetUpdateJobService.invalidate(appWidgetId);
        PersistableBundle extras = new PersistableBundle();
        extras.putInt(EXTRA_WIDGET_ID, appWidgetId);
        extras.putBoolean(EXTRA_MANUAL, manual);
        JobInfo job = new JobInfo.Builder(jobId(appWidgetId), new ComponentName(
                context,
                CalendarWidgetUpdateJobService.class
        ))
                .setExtras(extras)
                .setOverrideDeadline(0)
                .build();
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        watch(context, false);
        try {
            return scheduler != null && scheduler.schedule(job) == JobScheduler.RESULT_SUCCESS;
        } catch (IllegalStateException quotaExceeded) {
            return false;
        }
    }

    // A single change trigger serves every instance. Never request account sync
    // from the trigger itself: that could create an endless refresh loop.
    static void watch(Context context, boolean rearm) {
        if (Build.VERSION.SDK_INT < 24) {
            return;
        }
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler == null || (!rearm && scheduler.getPendingJob(WATCH_JOB_ID) != null)) {
            return;
        }
        JobInfo job = new JobInfo.Builder(WATCH_JOB_ID, new ComponentName(
                context, CalendarWidgetUpdateJobService.class))
                .addTriggerContentUri(new JobInfo.TriggerContentUri(CalendarContract.CONTENT_URI,
                        JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS))
                .setTriggerContentUpdateDelay(1000)
                .setTriggerContentMaxDelay(5000)
                .build();
        try {
            scheduler.schedule(job);
        } catch (IllegalStateException | SecurityException unavailable) {
            // Manual and periodic reads still work when content triggers are unavailable.
        }
    }

    static void stopWatching(Context context) {
        stopTimer(context);
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler != null) {
            scheduler.cancel(WATCH_JOB_ID);
        }
    }

    public static void cancel(Context context, int appWidgetId) {
        CalendarWidgetUpdateJobService.invalidate(appWidgetId);
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler != null) {
            scheduler.cancel(jobId(appWidgetId));
        }
    }

    private static int jobId(int appWidgetId) {
        return JOB_ID_BASE + appWidgetId;
    }
}
