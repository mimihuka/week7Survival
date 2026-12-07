package week7;

/**
 * 一条固定日程，例如“周一 13:15 CS201 Lecture”。时间一到就会强制打开对应的事件。
 * 实现 Comparable 是为了能放进 PriorityQueue：队列会自动把时间最早的放在最前面。
 */
public class ScheduleEntry implements Comparable<ScheduleEntry> {
    public int time;        // 从 12/04 周五 00:00 开始算的分钟数
    public String name;     // 显示的名字
    public String eventId;  // 到点时打开的事件

    /**
     * @param day   第几天，1 是 12/04 周五，7 是 12/10 周四
     * @param clock 时间，写成 "13:15" 这样
     */
    public ScheduleEntry(int day, String clock, String name, String eventId) {
        // 把 "13:15" 拆成 "13" 和 "15" 两部分
        String[] parts = clock.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);
        // 前面几天的分钟数 + 当天的分钟数，Game.DAY 是一天 1440 分钟
        this.time = (day - 1) * Game.DAY + hour * 60 + minute;
        this.name = name;
        this.eventId = eventId;
    }

    /** 比较两个日程谁先发生：返回负数表示 this 更早。PriorityQueue 靠它排序。 */
    public int compareTo(ScheduleEntry other) {
        return this.time - other.time;
    }
}
