package week7;

/** 固定日程：到点自动打开对应事件。实现 Comparable，按时间先后放进 PriorityQueue。 */
public class ScheduleEntry implements Comparable<ScheduleEntry> {
    public int time;      // 从 12/04 00:00 开始数的分钟
    public String name;
    public String eventId;

    /** day 是第几天（1 = 12/04 周五），clock 写成 "13:15"。 */
    public ScheduleEntry(int day, String clock, String name, String eventId) {
        String[] hm = clock.split(":");
        this.time = (day - 1) * Game.DAY + Integer.parseInt(hm[0]) * 60 + Integer.parseInt(hm[1]);
        this.name = name;
        this.eventId = eventId;
    }

    public int compareTo(ScheduleEntry other) {
        return this.time - other.time;
    }
}
