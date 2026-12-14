package com.cozyla.widgets.calendar;

import android.Manifest;
import android.app.job.JobParameters;
import android.app.job.JobService;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.util.SparseArray;
import android.widget.RemoteViews;

import java.util.List;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class CalendarWidgetUpdateJobService extends JobService {
    // Scheduling, deletion, and job callbacks run on the main thread. Invalidate
    // the old query immediately, even before the system delivers onStopJob.
    private static final SparseArray<CancellationSignal> active = new SparseArray<>();
    // JobParameters can be re-parceled between onStartJob and onStopJob.
    private final SparseArray<CancellationSignal> running = new SparseArray<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    static void invalidate(int id) {
        CancellationSignal signal = active.get(id);
        if (signal != null) {
            active.remove(id);
            signal.cancel();
        }
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        if (params.getJobId() == CalendarWidgetUpdateScheduler.WATCH_JOB_ID) {
            AppWidgetManager manager = AppWidgetManager.getInstance(this);
            int[] ids = manager.getAppWidgetIds(new ComponentName(this, CalendarWidgetProvider.class));
            if (ids.length != 0) {
                for (int id : ids) {
                    CalendarWidgetProvider.updateWidget(this, manager, id);
                }
                if (checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
                    CalendarWidgetUpdateScheduler.watch(this, true);
                }
            }
            return false;
        }
        int id = params.getExtras().getInt(CalendarWidgetUpdateScheduler.EXTRA_WIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID);
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || !CalendarWidgetPreferences.isConfigured(this, id)) {
            return false;
        }
        invalidate(id);
        CancellationSignal signal = new CancellationSignal();
        running.put(id, signal);
        active.put(id, signal);
        boolean manual = params.getExtras().getBoolean(CalendarWidgetUpdateScheduler.EXTRA_MANUAL);
        executor.execute(() -> {
            RemoteViews result = null;
            try {
                signal.throwIfCanceled();
                result = load(getApplicationContext(), id, signal, manual);
            } catch (SecurityException denied) {
                result = CalendarWidgetRenderer.permissionRequired(this, id);
            } catch (RuntimeException unavailable) {
                if (!signal.isCanceled()) {
                    result = CalendarWidgetRenderer.updateFailed(this, id);
                }
            } finally {
                RemoteViews views = result;
                main.post(() -> complete(params, id, signal, views));
            }
        });
        return true;
    }

    private void complete(JobParameters params, int id, CancellationSignal signal, RemoteViews views) {
        if (running.get(id) != signal) {
            return;
        }
        running.remove(id);
        try {
            if (active.get(id) != signal) {
                return;
            }
            active.remove(id);
            if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
                views = CalendarWidgetRenderer.permissionRequired(this, id);
            }
            AppWidgetManager manager = AppWidgetManager.getInstance(this);
            try {
                manager.updateAppWidget(id, views);
            } catch (RuntimeException rejected) {
                manager.updateAppWidget(id, CalendarWidgetRenderer.updateFailed(this, id));
            }
        } finally {
            jobFinished(params, false);
        }
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        int id = params.getExtras().getInt(CalendarWidgetUpdateScheduler.EXTRA_WIDGET_ID);
        return stop(id);
    }

    private boolean stop(int id) {
        CancellationSignal signal = running.get(id);
        running.remove(id);
        if (signal == null || signal != active.get(id)) {
            return false;
        }
        invalidate(id);
        return true;
    }

    @Override
    public void onDestroy() {
        while (running.size() > 0) {
            stop(running.keyAt(0));
        }
        executor.shutdownNow();
        super.onDestroy();
    }

    private static RemoteViews load(Context context, int id, CancellationSignal signal, boolean manual) {
        CalendarWidgetMode mode = CalendarWidgetPreferences.mode(context, id);
        Set<Long> ids = CalendarWidgetPreferences.calendarIds(context, id);
        if (ids.isEmpty()) {
            return CalendarWidgetRenderer.setup(context, id);
        }
        CalendarRepository repository = new CalendarRepository(context.getContentResolver());
        CalendarSync.Result refresh = null;
        if (manual) {
            try {
                refresh = CalendarSync.request(context, ids, signal);
            } catch (RuntimeException unavailable) {
                // A failed sync request must not prevent reading the local calendar.
                signal.throwIfCanceled();
                refresh = CalendarSync.Result.DEVICE_ONLY;
            }
        }
        long now = System.currentTimeMillis();
        WeekWindow week = WeekWindow.containing(now,
                CalendarWidgetPreferences.weekOffset(context, id), TimeZone.getDefault());
        List<CalendarEvent> events = repository.loadEvents(
                week.startMillis(), week.endExclusiveMillis(mode.dayCount()), ids, signal);
        signal.throwIfCanceled();
        CalendarWidgetPreferences.removeHiddenEvents(context, id, events);
        return CalendarWidgetRenderer.render(context, id, events, now, refresh);
    }
}
