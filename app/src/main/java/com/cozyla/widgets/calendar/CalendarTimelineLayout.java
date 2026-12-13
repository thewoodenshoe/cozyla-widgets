package com.cozyla.widgets.calendar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.TimeZone;

public final class CalendarTimelineLayout {
    private CalendarTimelineLayout() {
    }

    public static List<PositionedEvent> position(
            List<CalendarEvent> events,
            long dayStartMillis,
            long dayEndMillis,
            TimeZone timeZone,
            CalendarDisplayRange displayRange
    ) {
        int startMinute = displayRange.startMinute();
        int endMinute = displayRange.endMinute();
        List<PositionedEvent> positioned = new ArrayList<>();

        for (CalendarEvent event : events) {
            if (event.allDay || event.isOngoing(dayStartMillis, dayEndMillis)
                    || event.endMillis <= event.beginMillis
                    || event.endMillis <= dayStartMillis || event.beginMillis >= dayEndMillis) {
                continue;
            }

            // Clip in wall-clock minutes. Setting a Calendar to 1 or 2 AM can select
            // the second occurrence of a repeated hour or normalize a missing one.
            long start = Math.max(dayStartMillis, event.beginMillis);
            long end = Math.min(dayEndMillis, event.endMillis);
            int localStart = minuteOfDay(start, timeZone);
            int localEnd = end == dayEndMillis ? 1440 : minuteOfDay(end - 1, timeZone) + 1;
            if (localEnd <= localStart) {
                localEnd = localStart + (int) Math.ceil((end - start) / 60_000d);
            }
            int eventStartMinute = Math.max(localStart, startMinute);
            int eventEndMinute = Math.min(localEnd, endMinute);
            if (eventEndMinute > eventStartMinute) {
                positioned.add(new PositionedEvent(event, eventStartMinute, eventEndMinute));
            }
        }

        Collections.sort(positioned, new Comparator<PositionedEvent>() {
            @Override
            public int compare(PositionedEvent first, PositionedEvent second) {
                int startComparison = Integer.compare(first.startMinute, second.startMinute);
                if (startComparison != 0) {
                    return startComparison;
                }
                int endComparison = Integer.compare(first.endMinute, second.endMinute);
                if (endComparison != 0) {
                    return endComparison;
                }
                return String.CASE_INSENSITIVE_ORDER.compare(first.event.title, second.event.title);
            }
        });
        assignOverlapLanes(positioned);
        return positioned;
    }

    // A short event still needs a readable chip. Allocate lanes for the actual
    // painted rectangles, including chips moved up against the bottom edge.
    static List<PositionedEvent> fit(List<PositionedEvent> events, CalendarDisplayRange range,
                                     int heightDp, float dayWidthDp, int slots) {
        int minMinutes = (int) Math.ceil(16d * range.minutesShown() / heightDp);
        List<PositionedEvent> blocks = new ArrayList<>();
        for (PositionedEvent event : events) {
            int start = Math.min(event.startMinute, range.endMinute() - minMinutes);
            blocks.add(new PositionedEvent(event.event, start, Math.max(event.endMinute, start + minMinutes)));
        }
        assignOverlapLanes(blocks);
        int lanes = Math.max(1, (int) ((dayWidthDp - 2) / 28));
        List<PositionedEvent> visible = new ArrayList<>();
        for (int i = 0; i < blocks.size();) {
            int end = i + 1;
            int until = blocks.get(i).endMinute;
            while (end < blocks.size() && blocks.get(end).startMinute < until) {
                until = Math.max(until, blocks.get(end++).endMinute);
            }
            int count = blocks.get(i).laneCount;
            boolean crowded = count > lanes;
            PositionedEvent overflow = null;
            for (int n = i; n < end; n++) {
                PositionedEvent block = blocks.get(n);
                block.laneCount = Math.min(count, lanes);
                if (crowded && block.lane >= lanes - 1) {
                    if (overflow == null) {
                        overflow = block;
                        overflow.lane = lanes - 1;
                        visible.add(overflow);
                    }
                    overflow.hiddenCount++;
                } else {
                    visible.add(block);
                }
            }
            i = end;
        }
        if (visible.size() > slots) {
            int hidden = 0;
            for (int i = slots - 1; i < visible.size(); i++) {
                hidden += Math.max(1, visible.get(i).hiddenCount);
            }
            visible.get(slots - 1).hiddenCount = hidden;
            visible.subList(slots, visible.size()).clear();
        }
        return visible;
    }

    private static void assignOverlapLanes(List<PositionedEvent> events) {
        int clusterStart = 0;
        while (clusterStart < events.size()) {
            int clusterEndMinute = events.get(clusterStart).endMinute;
            int clusterEnd = clusterStart + 1;
            while (clusterEnd < events.size()
                    && events.get(clusterEnd).startMinute < clusterEndMinute) {
                clusterEndMinute = Math.max(clusterEndMinute, events.get(clusterEnd).endMinute);
                clusterEnd++;
            }
            assignClusterLanes(events, clusterStart, clusterEnd);
            clusterStart = clusterEnd;
        }
    }

    private static void assignClusterLanes(List<PositionedEvent> events, int start, int end) {
        List<Integer> laneEndMinutes = new ArrayList<>();
        for (int index = start; index < end; index++) {
            PositionedEvent event = events.get(index);
            int lane = 0;
            while (lane < laneEndMinutes.size() && laneEndMinutes.get(lane) > event.startMinute) {
                lane++;
            }
            if (lane == laneEndMinutes.size()) {
                laneEndMinutes.add(event.endMinute);
            } else {
                laneEndMinutes.set(lane, event.endMinute);
            }
            event.lane = lane;
        }

        int laneCount = Math.max(1, laneEndMinutes.size());
        for (int index = start; index < end; index++) {
            events.get(index).laneCount = laneCount;
        }
    }

    private static int minuteOfDay(long timeMillis, TimeZone timeZone) {
        Calendar calendar = Calendar.getInstance(timeZone);
        calendar.setTimeInMillis(timeMillis);
        return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE);
    }

    public static final class PositionedEvent {
        public final CalendarEvent event;
        public final int startMinute;
        public final int endMinute;
        int hiddenCount;
        public int lane;
        public int laneCount = 1;

        private PositionedEvent(CalendarEvent event, int startMinute, int endMinute) {
            this.event = event;
            this.startMinute = startMinute;
            this.endMinute = endMinute;
        }
    }
}
