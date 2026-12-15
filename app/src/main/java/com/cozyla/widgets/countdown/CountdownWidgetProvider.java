package com.cozyla.widgets.countdown;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;

import com.cozyla.widgets.R;
import com.cozyla.widgets.countdown.CountdownPreferences.State;

import java.util.LinkedHashMap;
import java.util.Map;

public class CountdownWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_ADD_MINUTE = "com.cozyla.widgets.countdown.ADD_MINUTE";
    public static final String ACTION_SUBTRACT_MINUTE = "com.cozyla.widgets.countdown.SUBTRACT_MINUTE";
    public static final String ACTION_ADD_TEN_SECONDS = "com.cozyla.widgets.countdown.ADD_TEN_SECONDS";
    public static final String ACTION_SUBTRACT_TEN_SECONDS = "com.cozyla.widgets.countdown.SUBTRACT_TEN_SECONDS";
    public static final String ACTION_START_PAUSE = "com.cozyla.widgets.countdown.START_PAUSE";
    public static final String ACTION_RESET = "com.cozyla.widgets.countdown.RESET";
    public static final String ACTION_FINISH = "com.cozyla.widgets.countdown.FINISH";
    static final String ACTION_ALLOW = "com.cozyla.widgets.countdown.ALLOW";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (ACTION_FINISH.equals(action)) {
            if (CountdownPreferences.finishIfDue(context, id)) {
                CountdownAlarm.cancel(context, id);
                render(context, id);
                CountdownHorn.play(context, goAsync());
            }
        } else if (AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED.equals(action)) {
            refreshAllWidgets(context);
        } else if (action != null && action.startsWith("com.cozyla.widgets.countdown.")) {
            handleAction(context, action, id);
        } else {
            super.onReceive(context, intent);
        }
    }

    static void handleAction(Context context, String action, int id) {
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || action == null) {
            return;
        }
        State state = CountdownPreferences.state(context, id);
        if (state.due()) {
            deliverDue(context, id);
            return;
        }
        switch (action) {
            case ACTION_START_PAUSE:
                if (state.running) {
                    CountdownPreferences.pause(context, id, state);
                    CountdownAlarm.cancel(context, id);
                } else {
                    long duration = state.done ? state.presetMillis : state.remainingMillis;
                    if (duration > 0 && CountdownAlarm.available(context)) {
                        CountdownPreferences.start(context, id, duration);
                    }
                }
                break;
            case ACTION_RESET:
                CountdownAlarm.cancel(context, id);
                CountdownPreferences.setDuration(context, id, state.presetMillis);
                break;
            case ACTION_ADD_MINUTE:
            case ACTION_SUBTRACT_MINUTE:
            case ACTION_ADD_TEN_SECONDS:
            case ACTION_SUBTRACT_TEN_SECONDS:
                if (state.running) {
                    return;
                }
                long step = ACTION_ADD_MINUTE.equals(action) || ACTION_SUBTRACT_MINUTE.equals(action)
                        ? 60_000L : 10_000L;
                boolean add = ACTION_ADD_MINUTE.equals(action) || ACTION_ADD_TEN_SECONDS.equals(action);
                CountdownPreferences.setDuration(context, id, state.remainingMillis + (add ? step : -step));
                break;
            default:
                return;
        }
        updateWidget(context, id);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            updateWidget(context, id);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        render(context, id);
    }

    @Override
    public void onDeleted(Context context, int[] ids) {
        for (int id : ids) {
            CountdownAlarm.cancel(context, id);
            CountdownPreferences.delete(context, id);
        }
    }

    private static void deliverDue(Context context, int id) {
        context.sendBroadcast(new Intent(context, CountdownWidgetProvider.class)
                .setAction(ACTION_FINISH).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
    }

    static void updateWidget(Context context, int id) {
        State state = CountdownPreferences.state(context, id);
        if (state.due()) {
            deliverDue(context, id);
            return;
        }
        if (state.running && !CountdownAlarm.schedule(context, id, state)) {
            CountdownPreferences.pause(context, id, state);
            CountdownAlarm.cancel(context, id);
        }
        render(context, id);
    }

    static void render(Context context, int id) {
        AppWidgetManager.getInstance(context).updateAppWidget(id, buildViews(context, id));
    }

    public static void refreshAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName provider = new ComponentName(context, CountdownWidgetProvider.class);
        for (int id : manager.getAppWidgetIds(provider)) {
            updateWidget(context, id);
        }
    }

    static RemoteViews buildViews(Context context, int id) {
        State state = CountdownPreferences.state(context, id);
        Bundle options = AppWidgetManager.getInstance(context).getAppWidgetOptions(id);
        if (Build.VERSION.SDK_INT >= 31) {
            Map<SizeF, RemoteViews> layouts = new LinkedHashMap<>();
            for (SizeF size : new SizeF[] {new SizeF(150, 120), new SizeF(150, 190),
                    new SizeF(150, 260), new SizeF(276, 260)}) {
                layouts.put(size, sizedViews(context, id, state, (int) size.getWidth(), (int) size.getHeight()));
            }
            return new RemoteViews(layouts);
        }
        return sizedViews(context, id, state,
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 212),
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 150));
    }

    static RemoteViews sizedViews(Context context, int id, State state, int width, int height) {
        // Some hosts allocate less than minResizeWidth. Stack the control pairs when tall.
        boolean tall = width < 276 && height >= 260;
        RemoteViews views = new RemoteViews(context.getPackageName(),
                tall ? R.layout.widget_countdown_tall : R.layout.widget_countdown);
        boolean running = state.running && !state.due();
        boolean allow = !running && !CountdownAlarm.available(context);
        boolean empty = !running && state.remainingMillis == 0 && state.presetMillis == 0;
        int status = running ? R.string.countdown_running : state.done || state.due() ? R.string.countdown_done
                : state.remainingMillis != state.presetMillis ? R.string.countdown_paused : R.string.countdown_ready;
        views.setViewVisibility(R.id.countdown_header, running || height >= 190 ? View.VISIBLE : View.GONE);
        views.setTextViewText(R.id.countdown_status, context.getString(status));
        views.setTextViewText(R.id.countdown_start_pause, context.getString(allow
                ? R.string.countdown_allow : running ? R.string.countdown_pause : R.string.countdown_start));
        views.setBoolean(R.id.countdown_start_pause, "setEnabled", !empty || allow);
        views.setInt(R.id.countdown_start_pause, "setBackgroundResource",
                empty && !allow ? R.drawable.countdown_control_background : R.drawable.countdown_start_background);
        views.setTextColor(R.id.countdown_start_pause,
                context.getColor(empty && !allow ? R.color.countdown_secondary : R.color.countdown_on_accent));
        views.setTextViewText(R.id.countdown_static_time, CountdownFormatter.display(state.remainingMillis));
        boolean live = running && Build.VERSION.SDK_INT >= 24;
        if (Build.VERSION.SDK_INT >= 24) {
            // Chronometer floors its remaining milliseconds. Only the display rounds up.
            views.setChronometerCountDown(R.id.countdown_chronometer, true);
            views.setChronometer(R.id.countdown_chronometer, live ? state.deadline + 999 : 0, null, live);
        }
        views.setViewVisibility(R.id.countdown_static_time, live ? View.GONE : View.VISIBLE);
        views.setViewVisibility(R.id.countdown_chronometer, live ? View.VISIBLE : View.GONE);
        views.setViewVisibility(R.id.countdown_adjustments, running ? View.GONE : View.VISIBLE);
        boolean compat = CountdownActionActivity.compatibilityMode(context);
        bind(context, views, id, R.id.countdown_add_minute, ACTION_ADD_MINUTE, compat);
        bind(context, views, id, R.id.countdown_subtract_minute, ACTION_SUBTRACT_MINUTE, compat);
        bind(context, views, id, R.id.countdown_add_ten_seconds, ACTION_ADD_TEN_SECONDS, compat);
        bind(context, views, id, R.id.countdown_subtract_ten_seconds, ACTION_SUBTRACT_TEN_SECONDS, compat);
        bind(context, views, id, R.id.countdown_start_pause, allow ? ACTION_ALLOW : ACTION_START_PAUSE, allow || compat);
        bind(context, views, id, R.id.countdown_reset, ACTION_RESET, compat);
        return views;
    }

    private static void bind(Context context, RemoteViews views, int id, int viewId, String action, boolean activity) {
        PendingIntent pending = activity
                ? PendingIntent.getActivity(context, id, new Intent(context, CountdownActionActivity.class)
                        .setAction(action)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION
                                | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)
                : CountdownAlarm.intent(context, id, action);
        views.setOnClickPendingIntent(viewId, pending);
    }
}
