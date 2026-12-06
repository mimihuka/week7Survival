package week7;

import java.util.HashMap;

/** 选项的一种结果：花多少分钟、各项数值怎么变、推进或提交哪个任务。 */
public class Outcome {
    public int chance;    // 抽中的权重（表现类选项不用）
    public int minutes;
    public String text;
    public HashMap<String, Integer> stats = new HashMap<String, Integer>(); // 例如 "energy" -> -10
    public String taskId;     // 推进哪个任务，null 表示不推进
    public int progress;
    public int quality;
    public String submitTask; // 提交哪个任务，null 表示不提交

    public Outcome(int chance, int minutes, String text) {
        this.chance = chance;
        this.minutes = minutes;
        this.text = text;
    }
}
