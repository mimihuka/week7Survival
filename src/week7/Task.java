package week7;

/** 一项需要反复投入时间的任务，有进度和质量两个百分比（0~100）。提交以后就不能再改了。 */
public class Task {
    public String id;
    public String name;
    public String eventId;    // 点击任务时打开的事件
    public String locationId; // 在哪个地点做
    public String ability;    // 用哪项能力加成：stem 或 humanities
    public int progress;
    public int quality;
    public boolean submitted;

    public Task(String id, String name, String eventId, String locationId, String ability) {
        this.id = id;
        this.name = name;
        this.eventId = eventId;
        this.locationId = locationId;
        this.ability = ability;
    }

    /** 推进任务，结果限制在 0~100 之间。 */
    public void add(int progressDelta, int qualityDelta) {
        if (submitted) {
            return;
        }
        progress = Math.max(0, Math.min(100, progress + progressDelta));
        quality = Math.max(0, Math.min(100, quality + qualityDelta));
    }

    public boolean canWork() {
        return !submitted && (progress < 100 || quality < 100);
    }

    /** 综合完成度：进度和质量的平均值。 */
    public int score() {
        return (progress + quality) / 2;
    }
}
