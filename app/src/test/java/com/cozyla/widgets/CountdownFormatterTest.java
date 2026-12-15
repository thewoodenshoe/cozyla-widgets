package com.cozyla.widgets;

import static org.junit.Assert.assertEquals;

import com.cozyla.widgets.countdown.CountdownFormatter;

import org.junit.Test;

public class CountdownFormatterTest {
    @Test
    public void formatsMinuteSecondTimerValues() {
        assertEquals("00:00", CountdownFormatter.display(0L));
        assertEquals("00:01", CountdownFormatter.display(1));
        assertEquals("01:00", CountdownFormatter.display(59_100));
        assertEquals("00:10", CountdownFormatter.display(10_000L));
        assertEquals("05:00", CountdownFormatter.display(300_000L));
        assertEquals("1:39:59", CountdownFormatter.display(5_999_000L));
    }
}
