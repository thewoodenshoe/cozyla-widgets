package com.cozyla.widgets.calendar;

public final class CalendarEvent {
    public final String title;
    public final long beginMillis;
    public final long endMillis;
    public final boolean allDay;
    public final int color;

    // A span covering a full local day belongs above that day's appointments.
    // Keep ordinary overnight events timed, including on a 23/25-hour DST day.
    boolean isOngoing(long dayStart, long dayEnd) {
        return !allDay && ((beginMillis <= dayStart && endMillis >= dayEnd)
                || endMillis - beginMillis >= 48L * 60 * 60 * 1000);
    }

    public CalendarEvent(String title, long beginMillis, long endMillis, boolean allDay, int color) {
        this.title = title;
        this.beginMillis = beginMillis;
        this.endMillis = endMillis;
        this.allDay = allDay;
        this.color = color;
    }
}
