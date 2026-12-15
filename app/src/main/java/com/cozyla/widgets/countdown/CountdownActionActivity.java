package com.cozyla.widgets.countdown;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import com.cozyla.widgets.R;

public class CountdownActionActivity extends Activity {
    private static final String SETTINGS = "countdown_controls";

    public static boolean compatibilityMode(Context context) {
        return context.getSharedPreferences(SETTINGS, MODE_PRIVATE).getBoolean("legacy", false);
    }

    public static void setCompatibilityMode(Context context, boolean enabled) {
        context.getSharedPreferences(SETTINGS, MODE_PRIVATE).edit().putBoolean("legacy", enabled).apply();
        CountdownWidgetProvider.refreshAllWidgets(context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applyAction(getIntent());
        finish();
        overridePendingTransition(0, 0);
    }

    private void applyAction(Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        if (CountdownWidgetProvider.ACTION_ALLOW.equals(intent.getAction())) {
            if (Build.VERSION.SDK_INT >= 31 && !CountdownAlarm.available(this)) {
                Toast.makeText(this, R.string.countdown_access_help, Toast.LENGTH_LONG).show();
                try {
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + getPackageName())));
                } catch (ActivityNotFoundException ignored) {
                    // On vendor builds without that screen, leave the manual instructions visible.
                }
            } else {
                CountdownWidgetProvider.refreshAllWidgets(this);
            }
            return;
        }
        int appWidgetId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
        );
        CountdownWidgetProvider.handleAction(this, intent.getAction(), appWidgetId);
    }
}
