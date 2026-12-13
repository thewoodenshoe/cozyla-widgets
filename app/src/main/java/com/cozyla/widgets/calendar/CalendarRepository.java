package com.cozyla.widgets.calendar;

import android.accounts.Account;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.database.Cursor;
import android.graphics.Color;
import android.provider.CalendarContract;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CalendarRepository {
    private static final String[] CALENDAR_PROJECTION = {
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR
    };

    private static final String[] INSTANCE_PROJECTION = {
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_COLOR,
            CalendarContract.Instances.CALENDAR_COLOR,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.STATUS,
            CalendarContract.Events.DELETED
    };

    private final ContentResolver contentResolver;

    public CalendarRepository(ContentResolver contentResolver) {
        this.contentResolver = contentResolver;
    }

    public List<CalendarChoice> loadVisibleCalendars() {
        List<CalendarChoice> calendars = new ArrayList<>();
        String selection = CalendarContract.Calendars.VISIBLE + "=1";
        String sortOrder = CalendarContract.Calendars.ACCOUNT_NAME + ", "
                + CalendarContract.Calendars.CALENDAR_DISPLAY_NAME;

        try (Cursor cursor = contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                CALENDAR_PROJECTION,
                selection,
                null,
                sortOrder
        )) {
            if (cursor == null) {
                throw new IllegalStateException("Calendar provider unavailable");
            }

            while (cursor.moveToNext()) {
                calendars.add(new CalendarChoice(
                        cursor.getLong(0),
                        safeText(cursor.getString(1), "Calendar"),
                        safeText(cursor.getString(2), "Android account"),
                        cursor.isNull(3) ? Color.GRAY : cursor.getInt(3)
                ));
            }
        }

        return calendars;
    }

    // Ask the system's existing sync adapters. Never change sync preferences,
    // force disabled accounts to sync, or retain account identifiers.
    void requestSync(Set<Long> selectedIds, CancellationSignal cancellation) {
        if (selectedIds.isEmpty()) {
            return;
        }
        String[] args = new String[selectedIds.size()];
        int index = 0;
        for (long id : selectedIds) {
            args[index++] = Long.toString(id);
        }
        String filter = CalendarContract.Calendars.VISIBLE + "=1 AND "
                + CalendarContract.Calendars.SYNC_EVENTS + "=1 AND "
                + CalendarContract.Calendars._ID + " IN ("
                + android.text.TextUtils.join(",", Collections.nCopies(args.length, "?")) + ")";
        Set<Account> accounts = new HashSet<>();
        try (Cursor rows = contentResolver.query(CalendarContract.Calendars.CONTENT_URI,
                new String[]{CalendarContract.Calendars.ACCOUNT_NAME, CalendarContract.Calendars.ACCOUNT_TYPE},
                filter, args, null, cancellation)) {
            while (rows != null && rows.moveToNext()) {
                String name = rows.getString(0);
                String type = rows.getString(1);
                if (!android.text.TextUtils.isEmpty(name) && !android.text.TextUtils.isEmpty(type)
                        && !CalendarContract.ACCOUNT_TYPE_LOCAL.equals(type)) {
                    accounts.add(new Account(name, type));
                }
            }
        }
        for (Account account : accounts) {
            cancellation.throwIfCanceled();
            Bundle extras = new Bundle();
            extras.putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true);
            try {
                ContentResolver.requestSync(account, CalendarContract.AUTHORITY, extras);
            } catch (SecurityException | IllegalArgumentException restricted) {
                // An account can be visible to Calendar but restricted for sync requests.
            }
        }
    }

    public List<CalendarEvent> loadEvents(
            long beginMillis,
            long endMillis,
            Set<Long> selectedCalendarIds,
            CancellationSignal cancellation
    ) {
        cancellation.throwIfCanceled();
        List<CalendarEvent> events = new ArrayList<>();
        if (selectedCalendarIds.isEmpty()) {
            return events;
        }

        // Match Instances.query's visibility constraint while allowing cancellation
        // and limiting the returned titles to the calendars selected for this widget.
        Uri.Builder uri = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(uri, beginMillis);
        ContentUris.appendId(uri, endMillis);
        String[] args = new String[selectedCalendarIds.size()];
        int index = 0;
        for (long id : selectedCalendarIds) {
            args[index++] = Long.toString(id);
        }
        String selection = CalendarContract.Instances.VISIBLE + "=1 AND "
                + CalendarContract.Instances.CALENDAR_ID + " IN ("
                + android.text.TextUtils.join(",", Collections.nCopies(args.length, "?")) + ")";
        try (Cursor cursor = contentResolver.query(uri.build(), INSTANCE_PROJECTION,
                selection, args, null, cancellation)) {
            if (cursor == null) {
                throw new IllegalStateException("Calendar instances unavailable");
            }
            while (cursor.moveToNext()) {
                cancellation.throwIfCanceled();
                long calendarId = cursor.getLong(6);
                if (!selectedCalendarIds.contains(calendarId)
                        || cursor.getInt(7) == CalendarContract.Events.STATUS_CANCELED
                        || cursor.getInt(8) != 0
                        || cursor.getLong(2) <= cursor.getLong(1)) {
                    continue;
                }

                int eventColor = cursor.isNull(4) ? 0 : cursor.getInt(4);
                int calendarColor = cursor.isNull(5) ? Color.GRAY : cursor.getInt(5);
                events.add(new CalendarEvent(
                        boundedTitle(cursor.getString(0)),
                        cursor.getLong(1),
                        cursor.getLong(2),
                        cursor.getInt(3) != 0,
                        eventColor == 0 ? calendarColor : eventColor
                ));
            }
        }

        Collections.sort(events, new Comparator<CalendarEvent>() {
            @Override
            public int compare(CalendarEvent first, CalendarEvent second) {
                int timeComparison = Long.compare(first.beginMillis, second.beginMillis);
                if (timeComparison != 0) {
                    return timeComparison;
                }
                return String.CASE_INSENSITIVE_ORDER.compare(first.title, second.title);
            }
        });
        return events;
    }

    private static String boundedTitle(String raw) {
        String title = safeText(raw, "Untitled event");
        // Bound the parcel even if every visible day contains unusually long titles.
        return title.length() > 120 ? title.substring(0, Character.isHighSurrogate(
                title.charAt(119)) ? 119 : 120) + "\u2026" : title;
    }

    private static String safeText(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }

    public static final class CalendarChoice {
        public final long id;
        public final String displayName;
        public final String accountName;
        public final int color;

        public CalendarChoice(long id, String displayName, String accountName, int color) {
            this.id = id;
            this.displayName = displayName;
            this.accountName = accountName;
            this.color = color;
        }

        public String label() {
            return displayName + " - " + accountName;
        }
    }
}
