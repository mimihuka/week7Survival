package week7;

/**
 * 一项作业（Final Project、Presentation、Simulation）。
 * 每做一次会增加“进度”和“质量”，两个都在 0~100 之间。
 * 到截止时间会被提交，提交以后就不能再改了。
 */
public class Task {
    public String id;          // 在 story.json 里用的名字，例如 "T_PROJECT"
    public String name;        // 显示给玩家看的名字
    public String eventId;     // 点“做任务”按钮时打开哪个事件
    public String locationId;  // 要在哪个地点做（不在的话会先走过去）
    public String ability;     // 吃哪项能力的加成："stem"（理科）或 "humanities"（文科）
    public int progress = 0;   // 进度 0~100
    public int quality = 0;    // 质量 0~100
    public boolean submitted = false; // 是否已经提交

    public Task(String id, String name, String eventId, String locationId, String ability) {
        this.id = id;
        this.name = name;
        this.eventId = eventId;
        this.locationId = locationId;
        this.ability = ability;
    }

    /** 增加进度和质量。已经提交的任务不会再变。 */
    public void add(int progressDelta, int qualityDelta) {
        if (submitted) {
            return;
        }
        progress = progress + progressDelta;
        quality = quality + qualityDelta;
        // 把结果限制在 0~100 之间，不能超过满分，也不能变成负数
        if (progress > 100) progress = 100;
        if (progress < 0) progress = 0;
        if (quality > 100) quality = 100;
        if (quality < 0) quality = 0;
    }

    /** 还能不能继续做：没提交，并且进度或质量还没满。 */
    public boolean canWork() {
        return !submitted && (progress < 100 || quality < 100);
    }

    /** 完成度 = 进度和质量的平均值。展示的好坏、最后的加分都看它。 */
    public int score() {
        return (progress + quality) / 2;
    }
}
