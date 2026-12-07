package week7;

import java.util.HashMap;

/** 选项的一个结果：花多少时间，各项数值怎么变，推进或提交哪个任务。 */
public class Outcome {
    public int chance;    // 被抽中的权重，例如两个结果是 80 和 20，就是 80% 和 20%
    public int minutes;   // 这件事要花多少分钟
    public String text;   // 显示给玩家的结果文字
    // 数值变化，例如 "energy" -> -10 表示精力减 10
    public HashMap<String, Integer> stats = new HashMap<String, Integer>();
    public String taskId;     // 推进哪个任务，不推进就是 null
    public int progress;      // 任务进度加多少
    public int quality;       // 任务质量加多少
    public String submitTask; // 提交哪个任务（截止事件用），不提交就是 null

    public Outcome(int chance, int minutes, String text) {
        this.chance = chance;
        this.minutes = minutes;
        this.text = text;
    }
}
