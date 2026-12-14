package com.cozyla.widgets.countdown;

public final class CountdownFormatter {
    private CountdownFormatter() {
    }

    public static String display(long millis) {
        long totalSeconds = Math.max(0L, (millis + 999L) / 1000L);
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        String hours = minutes >= 60 ? (minutes / 60) + ":" : "";
        return hours + twoDigits(minutes % 60) + ":" + twoDigits(seconds);
    }

    private static String twoDigits(long value) {
        return value < 10 ? "0" + value : Long.toString(value);
    }
}
