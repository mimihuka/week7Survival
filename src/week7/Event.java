package week7;

import java.util.ArrayList;

/** 一个事件：标题、开场文字和若干选项。随机事件还有权重，以及可选的出现条件（某项数值在 min~max 之间）。 */
public class Event {
    public String id;
    public String title;
    public String text;
    public ArrayList<Option> options = new ArrayList<Option>();
    public int weight;               // 大于 0 表示是随机事件
    public String condStat;          // 出现条件看哪项数值，null 表示没有条件
    public int condMin = -1000000;
    public int condMax = 1000000;

    public Event(String id, String title, String text) {
        this.id = id;
        this.title = title;
        this.text = text;
    }

    /** 随机事件现在能不能出现。 */
    public boolean allows(Game game) {
        if (condStat == null) {
            return true;
        }
        int value = game.stat(condStat);
        return value >= condMin && value <= condMax;
    }
}
