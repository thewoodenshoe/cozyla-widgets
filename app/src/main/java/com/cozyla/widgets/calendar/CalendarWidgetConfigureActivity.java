package com.cozyla.widgets.calendar;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.content.ComponentName;
import android.appwidget.AppWidgetProviderInfo;
import android.net.Uri;
import android.provider.Settings;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;

import com.cozyla.widgets.R;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CalendarWidgetConfigureActivity extends Activity {
    private static final String DRAFT_IDS = "draft_ids";
    private static final String DRAFT_HIDDEN = "draft_hidden";
    private Set<Long> draftIds;
    private Set<String> hidden;
    private Button visibilityButton;
    private AlertDialog visibilityDialog;
    private boolean awaitingSettings;
    private static final int ACCOUNT_REQUEST = 4103;
    private final CancellationSignal accountCheck = new CancellationSignal();
    private Button syncButton;
    private static final int CALENDAR_PERMISSION_REQUEST = 4102;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private TextView statusView;
    private Button grantButton;
    private Button saveButton;
    private ListView calendarList;
    private RadioButton weekMode;
    private RadioButton workweekMode;
    private Spinner startTimeSpinner;
    private Spinner endTimeSpinner;
    private List<CalendarRepository.CalendarChoice> calendarChoices = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);
        setContentView(R.layout.activity_calendar_widget_configure);

        appWidgetId = getIntent().getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
        );
        AppWidgetProviderInfo info = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId);
        if (appWidgetId <= AppWidgetManager.INVALID_APPWIDGET_ID || info == null
                || !new ComponentName(this, CalendarWidgetProvider.class).equals(info.provider)) {
            finish();
            return;
        }

        setResult(RESULT_CANCELED, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId));
        if (savedInstanceState != null && savedInstanceState.containsKey(DRAFT_IDS)) {
            draftIds = new HashSet<>();
            for (long id : savedInstanceState.getLongArray(DRAFT_IDS)) {
                draftIds.add(id);
            }
        }
        hidden = savedInstanceState != null && savedInstanceState.containsKey(DRAFT_HIDDEN)
                ? new HashSet<>(savedInstanceState.getStringArrayList(DRAFT_HIDDEN))
                : CalendarWidgetPreferences.hiddenEvents(this, appWidgetId);
        visibilityButton = findViewById(R.id.calendar_event_visibility);
        visibilityButton.setOnClickListener(view -> loadVisibilityChoices());
        statusView = findViewById(R.id.calendar_config_status);
        grantButton = findViewById(R.id.calendar_grant_permission);
        syncButton = findViewById(R.id.calendar_sync_access);
        syncButton.setOnClickListener(view -> checkSyncAccess(true));
        saveButton = findViewById(R.id.calendar_config_save);
        calendarList = findViewById(R.id.calendar_list);
        weekMode = findViewById(R.id.calendar_mode_week);
        workweekMode = findViewById(R.id.calendar_mode_workweek);
        startTimeSpinner = findViewById(R.id.calendar_start_time);
        endTimeSpinner = findViewById(R.id.calendar_end_time);

        CalendarWidgetMode storedMode = CalendarWidgetPreferences.mode(this, appWidgetId);
        weekMode.setChecked(storedMode == CalendarWidgetMode.WEEK);
        workweekMode.setChecked(storedMode == CalendarWidgetMode.WORKWEEK);
        configureTimeSpinners(CalendarWidgetPreferences.displayRange(this, appWidgetId));
        if (CalendarWidgetPreferences.isConfigured(this, appWidgetId)) {
            saveButton.setText(R.string.calendar_config_update);
        }

        findViewById(R.id.calendar_config_cancel).setOnClickListener(view -> finish());
        saveButton.setOnClickListener(view -> saveConfiguration());

        if (hasCalendarPermission()) {
            loadCalendars();
        } else {
            showPermissionRequired(true);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != CALENDAR_PERMISSION_REQUEST) {
            return;
        }

        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadCalendars();
        } else {
            showPermissionRequired(false);
        }
    }

    @Override
    protected void onDestroy() {
        if (visibilityDialog != null) {
            visibilityDialog.dismiss();
        }
        accountCheck.cancel();
        executor.shutdownNow();
        super.onDestroy();
    }

    private void loadVisibilityChoices() {
        Set<Long> selected = selectedIds();
        if (selected.isEmpty()) {
            showSyncStatus(R.string.calendar_config_select_one);
            return;
        }
        int days = workweekMode.isChecked() ? 5 : 7;
        WeekWindow week = WeekWindow.containing(System.currentTimeMillis(),
                CalendarWidgetPreferences.weekOffset(this, appWidgetId), TimeZone.getDefault());
        visibilityButton.setEnabled(false);
        executor.execute(() -> {
            List<CalendarEvent> result;
            try {
                result = new CalendarRepository(getContentResolver()).loadEvents(
                        week.startMillis(), week.endExclusiveMillis(days), selected, accountCheck);
            } catch (RuntimeException unavailable) {
                result = null;
            }
            List<CalendarEvent> events = result;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                visibilityButton.setEnabled(true);
                if (!selected.equals(selectedIds()) || !hasCalendarPermission()
                        || days != (workweekMode.isChecked() ? 5 : 7)) {
                    return;
                }
                if (events == null) {
                    showSyncStatus(R.string.calendar_config_visibility_error);
                } else {
                    showVisibilityChoices(events, week, days);
                }
            });
        });
    }

    private void showVisibilityChoices(List<CalendarEvent> events, WeekWindow week, int days) {
        List<String> keys = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        java.text.DateFormat date = android.text.format.DateFormat.getMediumDateFormat(this);
        java.text.DateFormat time = android.text.format.DateFormat.getTimeFormat(this);
        for (CalendarEvent event : events) {
            if (event.visibilityKey == null || keys.contains(event.visibilityKey)
                    || !event.overlaps(week.startMillis(), week.endExclusiveMillis(days), week.timeZone())) {
                continue;
            }
            keys.add(event.visibilityKey);
            date.setTimeZone(event.allDay ? TimeZone.getTimeZone("UTC") : week.timeZone());
            Date start = new Date(event.beginMillis);
            String when = date.format(start) + (event.allDay ? "" : " " + time.format(start));
            String title = event.recurring
                    ? getString(R.string.calendar_config_visibility_series, event.title) : event.title;
            labels.add(getString(R.string.calendar_config_visibility_item, when, title));
        }
        boolean[] checked = new boolean[keys.size()];
        for (int i = 0; i < keys.size(); i++) {
            checked[i] = hidden.contains(keys.get(i));
        }
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.calendar_config_visibility_title)
                .setNegativeButton(android.R.string.cancel, null);
        if (keys.isEmpty()) {
            dialog.setMessage(R.string.calendar_config_visibility_empty);
        } else {
            dialog.setMultiChoiceItems(labels.toArray(new String[0]), checked,
                    (d, index, value) -> checked[index] = value);
            dialog.setPositiveButton(android.R.string.ok, (d, which) -> {
                for (int i = 0; i < keys.size(); i++) {
                    if (checked[i]) {
                        hidden.add(keys.get(i));
                    } else {
                        hidden.remove(keys.get(i));
                    }
                }
            });
        }
        if (!hidden.isEmpty()) {
            dialog.setNeutralButton(R.string.calendar_config_visibility_restore,
                    (d, which) -> hidden.clear());
        }
        visibilityDialog = dialog.show();
    }

    private void checkSyncAccess(boolean openChooser) {
        Set<Long> selected = selectedIds();
        if (selected.isEmpty()) {
            showSyncStatus(R.string.calendar_config_select_one);
            return;
        }
        syncButton.setEnabled(false);
        executor.execute(() -> {
            CalendarSync result;
            try {
                result = CalendarSync.inspect(getApplicationContext(), selected, accountCheck);
            } catch (RuntimeException unavailable) {
                result = null;
            }
            CalendarSync access = result;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                syncButton.setEnabled(true);
                if (!selected.equals(selectedIds()) || !hasCalendarPermission()) {
                    return;
                }
                if (access == null || (!access.hasMissingAccounts() && !access.allAvailable())) {
                    showSyncStatus(R.string.calendar_config_sync_unavailable);
                } else if (access.allAvailable()) {
                    showSyncStatus(R.string.calendar_config_sync_already);
                } else if (openChooser) {
                    try {
                        startActivityForResult(access.chooser(this), ACCOUNT_REQUEST);
                    } catch (ActivityNotFoundException | SecurityException unavailable) {
                        showSyncStatus(R.string.calendar_config_sync_unavailable);
                    }
                } else {
                    showSyncStatus(R.string.calendar_config_sync_more);
                }
            });
        });
    }

    private void showSyncStatus(int message) {
        statusView.setText(message);
        statusView.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == ACCOUNT_REQUEST && resultCode == RESULT_OK && !calendarChoices.isEmpty()) {
            // Never trust or persist chooser extras. Recheck visibility with Android.
            checkSyncAccess(false);
        }
    }

    private void requestCalendarPermission() {
        requestPermissions(
                new String[]{Manifest.permission.READ_CALENDAR},
                CALENDAR_PERMISSION_REQUEST
        );
    }

    private boolean hasCalendarPermission() {
        return checkSelfPermission(Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (awaitingSettings) {
            awaitingSettings = false;
            if (hasCalendarPermission()) {
                loadCalendars();
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (hidden != null) {
            state.putStringArrayList(DRAFT_HIDDEN, new ArrayList<>(hidden));
        }
        Set<Long> selection = calendarChoices.isEmpty() ? draftIds : selectedIds();
        if (selection != null) {
            long[] ids = new long[selection.size()];
            int index = 0;
            for (long id : selection) {
                ids[index++] = id;
            }
            state.putLongArray(DRAFT_IDS, ids);
        }
    }

    private void showPermissionRequired(boolean firstRequest) {
        boolean settings = !firstRequest && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR);
        grantButton.setText(settings ? R.string.calendar_config_settings : R.string.calendar_config_grant_access);
        grantButton.setOnClickListener(view -> {
            if (settings) {
                awaitingSettings = true;
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", getPackageName(), null)));
            } else {
                requestCalendarPermission();
            }
        });
        statusView.setText(firstRequest
                ? R.string.calendar_config_permission_explanation
                : R.string.calendar_config_permission_denied);
        statusView.setVisibility(View.VISIBLE);
        grantButton.setVisibility(View.VISIBLE);
        calendarList.setVisibility(View.GONE);
        visibilityButton.setVisibility(View.GONE);
        syncButton.setVisibility(View.GONE);
        saveButton.setEnabled(false);
    }

    private void loadCalendars() {
        statusView.setText(R.string.calendar_config_loading);
        statusView.setVisibility(View.VISIBLE);
        grantButton.setVisibility(View.GONE);
        calendarList.setVisibility(View.GONE);
        visibilityButton.setVisibility(View.GONE);
        syncButton.setVisibility(View.GONE);
        saveButton.setEnabled(false);

        executor.execute(() -> {
            try {
                List<CalendarRepository.CalendarChoice> loaded = new CalendarRepository(
                        getContentResolver()
                ).loadVisibleCalendars();
                runOnUiThread(() -> showCalendars(loaded));
            } catch (RuntimeException error) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (!hasCalendarPermission()) {
                        showPermissionRequired(false);
                        return;
                    }
                    grantButton.setText(R.string.calendar_config_retry);
                    grantButton.setOnClickListener(view -> loadCalendars());
                    grantButton.setVisibility(View.VISIBLE);
                    statusView.setText(R.string.calendar_config_load_failed);
                    statusView.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private void showCalendars(List<CalendarRepository.CalendarChoice> loaded) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        calendarChoices = loaded;
        if (loaded.isEmpty()) {
            grantButton.setText(R.string.calendar_config_retry);
            grantButton.setOnClickListener(view -> loadCalendars());
            grantButton.setVisibility(View.VISIBLE);
            statusView.setText(R.string.calendar_config_no_calendars);
            statusView.setVisibility(View.VISIBLE);
            calendarList.setVisibility(View.GONE);
            saveButton.setEnabled(false);
            return;
        }

        List<String> labels = new ArrayList<>();
        for (CalendarRepository.CalendarChoice calendar : loaded) {
            labels.add(calendar.label());
        }
        calendarList.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_multiple_choice,
                labels
        ));

        Set<Long> storedIds = draftIds != null ? draftIds : CalendarWidgetPreferences.calendarIds(this, appWidgetId);
        for (int index = 0; index < loaded.size(); index++) {
            calendarList.setItemChecked(index, storedIds.contains(loaded.get(index).id));
        }

        statusView.setVisibility(View.GONE);
        calendarList.setVisibility(View.VISIBLE);
        visibilityButton.setVisibility(View.VISIBLE);
        syncButton.setVisibility(Build.VERSION.SDK_INT >= 33 ? View.VISIBLE : View.GONE);
        calendarList.setOnItemClickListener((parent, view, position, id) -> statusView.setVisibility(View.GONE));
        saveButton.setEnabled(true);
    }

    private Set<Long> selectedIds() {
        Set<Long> selectedIds = new HashSet<>();
        for (int index = 0; index < calendarChoices.size(); index++) {
            if (calendarList.isItemChecked(index)) {
                selectedIds.add(calendarChoices.get(index).id);
            }
        }

        return selectedIds;
    }

    private void saveConfiguration() {
        Set<Long> selectedIds = selectedIds();
        if (!hasCalendarPermission()) {
            draftIds = selectedIds;
            showPermissionRequired(false);
            return;
        }
        if (selectedIds.isEmpty()) {
            statusView.setText(R.string.calendar_config_select_one);
            statusView.setVisibility(View.VISIBLE);
            return;
        }

        CalendarWidgetMode mode = workweekMode.isChecked()
                ? CalendarWidgetMode.WORKWEEK
                : CalendarWidgetMode.WEEK;
        int startHour = startTimeSpinner.getSelectedItemPosition();
        int endHour = endTimeSpinner.getSelectedItemPosition() + 1;
        if (!CalendarDisplayRange.isValid(startHour, endHour)) {
            statusView.setText(R.string.calendar_config_invalid_time_range);
            statusView.setVisibility(View.VISIBLE);
            return;
        }
        CalendarWidgetPreferences.save(
                this,
                appWidgetId,
                mode,
                selectedIds,
                CalendarDisplayRange.of(startHour, endHour)
        );
        CalendarWidgetPreferences.setHiddenEvents(this, appWidgetId, hidden);
        CalendarWidgetProvider.updateWidget(this, AppWidgetManager.getInstance(this), appWidgetId);

        Intent result = new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        setResult(RESULT_OK, result);
        finish();
    }

    private void configureTimeSpinners(CalendarDisplayRange displayRange) {
        List<String> startLabels = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            startLabels.add(formatHour(hour, false));
        }
        List<String> endLabels = new ArrayList<>();
        for (int hour = 1; hour <= 24; hour++) {
            endLabels.add(formatHour(hour, hour == 24));
        }

        startTimeSpinner.setAdapter(timeAdapter(startLabels));
        endTimeSpinner.setAdapter(timeAdapter(endLabels));
        startTimeSpinner.setSelection(displayRange.startHour);
        endTimeSpinner.setSelection(displayRange.endHour - 1);
    }

    private ArrayAdapter<String> timeAdapter(List<String> labels) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                labels
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    private String formatHour(int hour, boolean midnightEnd) {
        boolean use24HourTime = android.text.format.DateFormat.is24HourFormat(this);
        SimpleDateFormat formatter = new SimpleDateFormat(
                use24HourTime ? "HH:mm" : "h:mm a",
                Locale.getDefault()
        );
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(2026, Calendar.JANUARY, 1, hour % 24, 0, 0);
        String label = formatter.format(calendar.getTime());
        return midnightEnd
                ? getString(R.string.calendar_config_midnight_end, label)
                : label;
    }
}
