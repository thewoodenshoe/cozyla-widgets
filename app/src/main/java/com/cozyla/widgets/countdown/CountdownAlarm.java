package com.cozyla.widgets.countdown;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.SparseArray;

final class CountdownAlarm {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final SparseArray<Runnable> local = new SparseArray<>();

    private CountdownAlarm() {
    }

    static boolean available(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        return alarms != null && (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms());
    }

    static boolean schedule(Context context, int id, CountdownPreferences.State state) {
        if (!available(context)) {
            return false;
        }
        PendingIntent finish = intent(context, id, CountdownWidgetProvider.ACTION_FINISH);
        try {
            context.getSystemService(AlarmManager.class).setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP, state.deadline, finish);
        } catch (SecurityException denied) {
            return false;
        }

        // Android may defer very short alarms. While alive, race the alarm at the
        // same deadline. Only the first valid delivery can claim completion.
        scheduleLocal(context, id, state, finish);
        return true;
    }

    private static void scheduleLocal(Context context, int id, CountdownPreferences.State state,
                                      PendingIntent finish) {
        cancelLocal(id);
        Context app = context.getApplicationContext();
        Runnable task = () -> {
            local.remove(id);
            if (Build.VERSION.SDK_INT < 24 && CountdownPreferences.state(app, id).remainingMillis > 0) {
                CountdownWidgetProvider.render(app, id);
                scheduleLocal(app, id, CountdownPreferences.state(app, id), finish);
            } else {
                try {
                    finish.send();
                } catch (PendingIntent.CanceledException ignored) {
                    // The widget has been removed.
                }
            }
        };
        local.put(id, task);
        long delay = Math.max(1, state.deadline - android.os.SystemClock.elapsedRealtime());
        if (Build.VERSION.SDK_INT < 24) {
            delay = (delay - 1) % 1000 + 1;
        }
        MAIN.postDelayed(task, delay);
    }

    static void cancel(Context context, int id) {
        cancelLocal(id);
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms != null) {
            alarms.cancel(intent(context, id, CountdownWidgetProvider.ACTION_FINISH));
        }
    }

    private static void cancelLocal(int id) {
        Runnable task = local.get(id);
        if (task != null) {
            MAIN.removeCallbacks(task);
            local.remove(id);
        }
    }

    // Preserve request codes so replacement also cancels alarms from the old build.
    static PendingIntent intent(Context context, int id, String action) {
        Intent intent = new Intent(context, CountdownWidgetProvider.class)
                .setAction(action)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        return PendingIntent.getBroadcast(context, id * 31 + action.hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
