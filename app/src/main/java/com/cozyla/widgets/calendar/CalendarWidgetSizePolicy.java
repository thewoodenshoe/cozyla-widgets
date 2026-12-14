package com.cozyla.widgets.calendar;

import android.appwidget.AppWidgetManager;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class CalendarWidgetSizePolicy {
    private CalendarWidgetSizePolicy() {
    }

    // Some hosts omit sizes, supply zero dimensions, or repeat a size. Bound the
    // number of RemoteViews variants because they share a single binder transaction.
    @SuppressWarnings("deprecation")
    static Set<SizeF> exactSizes(Bundle options) {
        Set<SizeF> result = new LinkedHashSet<>();
        if (Build.VERSION.SDK_INT >= 31 && options != null) {
            List<SizeF> sizes = options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
            if (sizes != null) {
                for (SizeF size : sizes) {
                    if (size != null && size.getWidth() >= 1 && size.getHeight() >= 1) {
                        result.add(size);
                    }
                    if (result.size() > 4) {
                        return java.util.Collections.emptySet();
                    }
                }
            }
        }
        return result;
    }

    public static Profile fromOptions(Bundle options) {
        if (options == null) {
            return fromDimensions(300, 120);
        }
        int width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300);
        int height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120);
        return fromDimensions(width > 0 ? width : 300, height > 0 ? height : 120);
    }

    public static Profile fromDimensions(int widthDp, int heightDp) {
        boolean toolbarVisible = heightDp >= 160;
        boolean secondaryActionsVisible = toolbarVisible && widthDp >= 460;
        boolean showEventTimes = widthDp >= 460 && heightDp >= 190;
        boolean timelineVisible = widthDp >= 500 && heightDp >= 360;
        int maxEventsPerDay;

        if (heightDp < 160) {
            maxEventsPerDay = 1;
        } else if (heightDp < 240) {
            maxEventsPerDay = 2;
        } else if (heightDp < 360) {
            maxEventsPerDay = 3;
        } else {
            maxEventsPerDay = 4;
        }

        int paddingDp = widthDp >= 500 && heightDp >= 360 ? 12 : heightDp >= 240 ? 9 : 6;
        return new Profile(
                toolbarVisible,
                secondaryActionsVisible,
                showEventTimes,
                maxEventsPerDay,
                widthDp < 420,
                timelineVisible,
                widthDp,
                paddingDp,
                Math.max(180, heightDp - 2 * paddingDp - 48 - 36 - 42)
        );
    }

    public static final class Profile {
        public final boolean toolbarVisible;
        public final boolean secondaryActionsVisible;
        public final boolean showEventTimes;
        public final int maxEventsPerDay;
        public final boolean compactDayLabels;
        public final boolean timelineVisible;
        public final int widthDp;
        public final int paddingDp;
        public final int timelineHeightDp;

        private Profile(
                boolean toolbarVisible,
                boolean secondaryActionsVisible,
                boolean showEventTimes,
                int maxEventsPerDay,
                boolean compactDayLabels,
                boolean timelineVisible,
                int widthDp,
                int paddingDp,
                int timelineHeightDp
        ) {
            this.toolbarVisible = toolbarVisible;
            this.secondaryActionsVisible = secondaryActionsVisible;
            this.showEventTimes = showEventTimes;
            this.maxEventsPerDay = maxEventsPerDay;
            this.compactDayLabels = compactDayLabels;
            this.timelineVisible = timelineVisible;
            this.widthDp = widthDp;
            this.paddingDp = paddingDp;
            this.timelineHeightDp = timelineHeightDp;
        }

        public float timelineDayWidthDp(int dayCount) {
            return Math.max(1f, (widthDp - 2 * paddingDp - 42f) / dayCount);
        }
    }
}
