package week7;

/**
 * A fixed schedule entry, e.g. "Monday 13:15 CS201 Lecture". When the time comes, its event is opened automatically.
 * It implements Comparable so it can go into a PriorityQueue, which keeps the earliest entry at the front.
 */
public class ScheduleEntry implements Comparable<ScheduleEntry> {
    public int time;        // minutes since Friday 12/04 00:00
    public String name;     // display name
    public String eventId;  // event opened at this time

    /**
     * @param day   day number: 1 is Friday 12/04, 7 is Thursday 12/10
     * @param clock time of day, written like "13:15"
     */
    public ScheduleEntry(int day, String clock, String name, String eventId) {
        // Split "13:15" into "13" and "15"
        String[] parts = clock.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);
        // minutes of the earlier days + minutes into this day; Game.DAY is 1440 minutes
        this.time = (day - 1) * Game.DAY + hour * 60 + minute;
        this.name = name;
        this.eventId = eventId;
    }

    /** Compares which entry happens first: a negative result means this one is earlier. PriorityQueue uses it for ordering. */
    public int compareTo(ScheduleEntry other) {
        return this.time - other.time;
    }
}
