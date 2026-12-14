package com.cozyla.widgets.calendar;

import java.util.Calendar;
import java.util.TimeZone;

public final class CalendarEvent {
    public final String title;
    public final long beginMillis;
    public final long endMillis;
    public final boolean allDay;
    public final int color;
    final String visibilityKey;
    final boolean recurring;

    boolean overlaps(long start, long end, TimeZone zone) {
        if (endMillis <= beginMillis) {
            return false;
        }
        if (allDay) {
            start = utcDate(start, zone);
            end = utcDate(end, zone);
        }
        return beginMillis < end && endMillis > start;
    }

    private static long utcDate(long instant, TimeZone zone) {
        Calendar local = Calendar.getInstance(zone);
        local.setTimeInMillis(instant);
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH));
        return utc.getTimeInMillis();
    }

    // A span covering a full local day belongs above that day's appointments.
    // Keep ordinary overnight events timed, including on a 23/25-hour DST day.
    boolean isOngoing(long dayStart, long dayEnd) {
        return !allDay && ((beginMillis <= dayStart && endMillis >= dayEnd)
                || endMillis - beginMillis >= 48L * 60 * 60 * 1000);
    }

    public CalendarEvent(String title, long beginMillis, long endMillis, boolean allDay, int color) {
        this(title, beginMillis, endMillis, allDay, color, null, false);
    }

    CalendarEvent(String title, long beginMillis, long endMillis, boolean allDay, int color,
                  String visibilityKey, boolean recurring) {
        this.visibilityKey = visibilityKey;
        this.recurring = recurring;
        this.title = title;
        this.beginMillis = beginMillis;
        this.endMillis = endMillis;
        this.allDay = allDay;
        this.color = color;
    }
}
