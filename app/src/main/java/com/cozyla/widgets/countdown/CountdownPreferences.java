package com.cozyla.widgets.countdown;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;

final class CountdownPreferences {
    private static final String PREFERENCES = "countdown_widget_preferences";
    private static final long DEFAULT_DURATION_MILLIS = 300_000L;
    private static final long MAX_DURATION_MILLIS = 5_999_000L;

    private CountdownPreferences() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }

    static int boot(Context context) {
        return Build.VERSION.SDK_INT >= 24
                ? Settings.Global.getInt(context.getContentResolver(), Settings.Global.BOOT_COUNT, -1)
                : -1;
    }

    static State state(Context context, int id) {
        return state(context, id, SystemClock.elapsedRealtime(), System.currentTimeMillis(), boot(context));
    }

    // The wall target is only for crossing a reboot or upgrading a pre-monotonic timer.
    static State state(Context context, int id, long elapsed, long wall, int boot) {
        SharedPreferences p = prefs(context);
        long stored = clampDuration(p.getLong("duration_" + id, DEFAULT_DURATION_MILLIS));
        long preset = p.getLong("preset_" + id, stored);
        boolean active = p.getBoolean("running_" + id, false);
        if (!active) {
            return new State(stored, preset, 0, false, p.getBoolean("done_" + id, false));
        }

        long deadline = p.getLong("elapsed_" + id, 0);
        if (deadline == 0 || p.getInt("boot_" + id, -1) != boot
                || (boot < 0 && deadline - elapsed > stored)) {
            long remaining = Math.min(stored, p.getLong("target_" + id, wall) - wall);
            deadline = elapsed + Math.max(0, remaining);
            // Earlier builds never cleared running_ on expiry. Do not sound a
            // kitchen timer from a previous install or while the tablet was off.
            if (remaining <= 0) {
                stopped(context, id, 0).putLong("preset_" + id, preset)
                        .putBoolean("done_" + id, true).apply();
                return new State(0, preset, 0, false, true);
            }
            saveRunning(context, id, remaining, preset, elapsed, wall, boot);
        }
        return new State(Math.max(0, deadline - elapsed), preset, deadline, true, false);
    }

    static void setDuration(Context context, int id, long duration) {
        long value = clampDuration(duration);
        stopped(context, id, value).putLong("preset_" + id, value).apply();
    }

    static void start(Context context, int id, long duration) {
        saveRunning(context, id, duration, prefs(context).getLong("preset_" + id, duration),
                SystemClock.elapsedRealtime(), System.currentTimeMillis(), boot(context));
    }

    static void saveRunning(Context context, int id, long duration, long preset, long elapsed, long wall, int boot) {
        prefs(context).edit()
                .putLong("preset_" + id, preset)
                .putLong("duration_" + id, duration)
                .putLong("target_" + id, wall + duration)
                .putLong("elapsed_" + id, elapsed + duration)
                .putInt("boot_" + id, boot)
                .putBoolean("running_" + id, true)
                .putBoolean("done_" + id, false)
                .apply();
    }

    private static SharedPreferences.Editor stopped(Context context, int id, long duration) {
        return prefs(context).edit()
                .putLong("duration_" + id, duration)
                .putBoolean("running_" + id, false)
                .putBoolean("done_" + id, false)
                .remove("elapsed_" + id)
                .remove("boot_" + id)
                .remove("target_" + id);
    }

    static void pause(Context context, int id, State state) {
        stopped(context, id, state.remainingMillis).putLong("preset_" + id, state.presetMillis).apply();
    }

    // Receiver callbacks are serialized on the main thread. Claim before starting audio.
    static boolean finishIfDue(Context context, int id) {
        State state = state(context, id);
        if (!state.due()) {
            return false;
        }
        stopped(context, id, 0).putLong("preset_" + id, state.presetMillis)
                .putBoolean("done_" + id, true).apply();
        return true;
    }

    static void delete(Context context, int id) {
        stopped(context, id, 0).remove("duration_" + id).remove("preset_" + id)
                .remove("running_" + id).remove("done_" + id).apply();
    }

    static long clampDuration(long durationMillis) {
        return Math.max(0, Math.min(durationMillis, MAX_DURATION_MILLIS));
    }

    static final class State {
        final long remainingMillis;
        final long presetMillis;
        final long deadline;
        final boolean running;
        final boolean done;

        State(long remaining, long preset, long deadline, boolean running, boolean done) {
            this.remainingMillis = remaining;
            this.presetMillis = preset;
            this.deadline = deadline;
            this.running = running;
            this.done = done;
        }

        boolean due() {
            return running && remainingMillis == 0;
        }
    }
}
