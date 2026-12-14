package com.cozyla.widgets.calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

@RunWith(RobolectricTestRunner.class)
public class CalendarVisibilityTest {
    private final Context context = ApplicationProvider.getApplicationContext();

    @Test
    public void hiddenSeriesIsScopedToOneWidgetAndCanBeRestored() {
        CalendarEvent first = new CalendarEvent("Class", 1, 2, true, 1, "series", true);
        CalendarEvent next = new CalendarEvent("Class", 8, 9, true, 1, "series", true);
        CalendarEvent other = new CalendarEvent("Class", 1, 2, true, 1, "other", false);
        CalendarEvent unknown = new CalendarEvent("Class", 1, 2, true, 1);
        List<CalendarEvent> events = new ArrayList<>(Arrays.asList(first, next, other, unknown));
        CalendarWidgetPreferences.setHiddenEvents(context, 1, Collections.singleton("series"));
        CalendarWidgetPreferences.removeHiddenEvents(context, 2, events);
        assertEquals(4, events.size());
        CalendarWidgetPreferences.removeHiddenEvents(context, 1, events);
        assertEquals(Arrays.asList(other, unknown), events);
        CalendarWidgetPreferences.setHiddenEvents(context, 1, Collections.emptySet());
        events.add(next);
        CalendarWidgetPreferences.removeHiddenEvents(context, 1, events);
        assertTrue(events.contains(next));
        CalendarWidgetPreferences.setHiddenEvents(context, 1, Collections.singleton("other"));
        CalendarWidgetPreferences.delete(context, 1);
        assertTrue(CalendarWidgetPreferences.hiddenEvents(context, 1).isEmpty());
    }

    @Test
    public void visibilityListUsesSameUtcDatesAsGridAcrossTheWholeWorkweek() {
        long monday = java.time.Instant.parse("2025-03-03T00:00:00Z").toEpochMilli();
        long day = 86_400_000L;
        for (String region : new String[]{"America/New_York", "Asia/Tokyo"}) {
            TimeZone zone = TimeZone.getTimeZone(region);
            WeekWindow week = WeekWindow.containing(monday + day, 0, zone);
            CalendarEvent friday = new CalendarEvent("A", monday + 4 * day, monday + 5 * day, true, 1);
            CalendarEvent saturday = new CalendarEvent("B", monday + 5 * day, monday + 6 * day, true, 1);
            assertTrue(friday.overlaps(week.startMillis(), week.endExclusiveMillis(5), zone));
            assertFalse(saturday.overlaps(week.startMillis(), week.endExclusiveMillis(5), zone));
            assertTrue(saturday.overlaps(week.startMillis(), week.endExclusiveMillis(7), zone));
        }
    }
}
