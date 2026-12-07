package week7;

import java.util.ArrayList;

/**
 * 一个事件：标题、开场文字和几个选项。
 * 同一个类既用来表示固定日程的事件、地点行动、做任务，也用来表示随机事件。
 * 随机事件额外有一个权重 weight（越大越容易被抽到），还可以有一个出现条件，
 * 例如“压力 ≥ 80 才会崩溃”就是 condStat = "stress"，condMin = 80。
 */
public class Event {
    public String id;
    public String title;
    public String text;
    public ArrayList<Option> options = new ArrayList<Option>();
    public int weight = 0;          // 0 表示不是随机事件
    public String condStat = null;  // 出现条件看哪项数值，null 表示随时都可能出现
    public int condMin = -1000000;  // 条件的最小值（默认很小，相当于不限）
    public int condMax = 1000000;   // 条件的最大值（默认很大，相当于不限）

    public Event(String id, String title, String text) {
        this.id = id;
        this.title = title;
        this.text = text;
    }

    /** 这个随机事件现在能不能出现。 */
    public boolean allows(Game game) {
        if (condStat == null) {
            return true; // 没有条件，随时可以
        }
        int value = game.stat(condStat);
        return value >= condMin && value <= condMax;
    }
}
