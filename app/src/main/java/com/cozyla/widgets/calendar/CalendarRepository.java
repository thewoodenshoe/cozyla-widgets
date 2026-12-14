package com.cozyla.widgets.calendar;

import android.accounts.Account;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.net.Uri;
import android.os.CancellationSignal;
import android.database.Cursor;
import android.graphics.Color;
import android.provider.CalendarContract;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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

    // Android's stock provider exposes these Events columns on Instances. A
    // vendor provider may only accept the narrower public Instances projection.
    private static final String[] WITH_SOURCE = {
            CalendarContract.Events.ACCOUNT_TYPE,
            CalendarContract.Events._SYNC_ID,
            CalendarContract.Instances.ORGANIZER,
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.DTSTART,
            CalendarContract.Instances.DTEND,
            CalendarContract.Instances.RRULE,
            CalendarContract.Instances.RDATE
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

    Set<Account> syncAccounts(Set<Long> selectedIds, CancellationSignal cancellation) {
        cancellation.throwIfCanceled();
        if (selectedIds.isEmpty()) {
            return Collections.emptySet();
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
        return accounts;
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
        Map<SharedOccurrence, Long> seen = new HashMap<>();
        try (Cursor cursor = queryInstances(uri.build(), selection, args, cancellation)) {
            if (cursor == null) {
                throw new IllegalStateException("Calendar instances unavailable");
            }
            int type = cursor.getColumnIndex(CalendarContract.Events.ACCOUNT_TYPE);
            int sync = cursor.getColumnIndex(CalendarContract.Events._SYNC_ID);
            int organizer = cursor.getColumnIndex(CalendarContract.Instances.ORGANIZER);
            int eventId = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID);
            int start = cursor.getColumnIndex(CalendarContract.Instances.DTSTART);
            int end = cursor.getColumnIndex(CalendarContract.Instances.DTEND);
            int rule = cursor.getColumnIndex(CalendarContract.Instances.RRULE);
            int dates = cursor.getColumnIndex(CalendarContract.Instances.RDATE);
            while (cursor.moveToNext()) {
                cancellation.throwIfCanceled();
                long calendarId = cursor.getLong(6);
                if (!selectedCalendarIds.contains(calendarId)
                        || cursor.getInt(7) == CalendarContract.Events.STATUS_CANCELED
                        || cursor.getInt(8) != 0
                        || cursor.getLong(2) <= cursor.getLong(1)) {
                    continue;
                }

                // A Google ID is scoped to its calendar. Require the organizer
                // and the exact occurrence to match before merging invitations.
                boolean shared = type >= 0 && sync >= 0 && organizer >= 0
                        && "com.google".equals(cursor.getString(type))
                        && !android.text.TextUtils.isEmpty(cursor.getString(sync))
                        && !android.text.TextUtils.isEmpty(cursor.getString(organizer));
                if (shared) {
                    SharedOccurrence key = new SharedOccurrence(cursor.getString(sync),
                            cursor.getString(organizer), cursor.getString(0), cursor.getLong(1),
                            cursor.getLong(2), cursor.getInt(3));
                    Long previous = seen.get(key);
                    if (previous != null && previous != calendarId) {
                        continue;
                    }
                    seen.put(key, calendarId);
                }
                boolean recurring = rule >= 0 && dates >= 0
                        && (!cursor.isNull(rule) || !cursor.isNull(dates));
                String key = null;
                if (eventId >= 0 && !cursor.isNull(eventId) && start >= 0 && end >= 0
                        && rule >= 0 && dates >= 0 && sync >= 0) {
                    // Use the series base, not the expanded occurrence. A reschedule
                    // produces a new key so a corrected event can reappear.
                    String source = shared ? cursor.getString(organizer)
                            : calendarId + ":" + cursor.getLong(eventId);
                    key = visibilityKey(source, cursor.getString(sync), cursor.getString(start),
                            cursor.getString(end), cursor.getString(rule), cursor.getString(dates),
                            cursor.getString(3));
                }
                int eventColor = cursor.isNull(4) ? 0 : cursor.getInt(4);
                int calendarColor = cursor.isNull(5) ? Color.GRAY : cursor.getInt(5);
                events.add(new CalendarEvent(
                        boundedTitle(cursor.getString(0)),
                        cursor.getLong(1),
                        cursor.getLong(2),
                        cursor.getInt(3) != 0,
                        eventColor == 0 ? calendarColor : eventColor, key, recurring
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

    private static String visibilityKey(String... fields) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String field : fields) {
                if (field != null) {
                    digest.update(field.getBytes(StandardCharsets.UTF_8));
                }
                digest.update((byte) 0);
            }
            return android.util.Base64.encodeToString(digest.digest(), android.util.Base64.NO_WRAP);
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private record SharedOccurrence(String id, String organizer, String title,
                                    long begin, long end, int allDay) {}

    private Cursor queryInstances(Uri uri, String selection, String[] args, CancellationSignal signal) {
        String[] columns = Arrays.copyOf(INSTANCE_PROJECTION,
                INSTANCE_PROJECTION.length + WITH_SOURCE.length);
        System.arraycopy(WITH_SOURCE, 0, columns, INSTANCE_PROJECTION.length, WITH_SOURCE.length);
        try {
            return contentResolver.query(uri, columns, selection, args, null, signal);
        } catch (IllegalArgumentException unsupportedColumns) {
            signal.throwIfCanceled();
            return contentResolver.query(uri, INSTANCE_PROJECTION, selection, args, null, signal);
        }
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
