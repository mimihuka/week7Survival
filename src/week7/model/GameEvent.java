package week7.model;

import java.util.ArrayList;
import java.util.List;

/** 事件模板：标题、描述和若干选项。随机事件额外有权重和出现条件（某项数值在 min~max 之间）。 */
public class GameEvent {
    public final String id;
    public final String title;
    public final String text;
    public final List<Option> options = new ArrayList<Option>();
    public int weight;          // > 0 表示可以作为随机事件出现
    public String ruleStat;     // 为 null 表示随时可能出现
    public int ruleMin = Integer.MIN_VALUE;
    public int ruleMax = Integer.MAX_VALUE;

    public GameEvent(String id, String title, String text) {
        this.id = id;
        this.title = title;
        this.text = text;
    }

    /** 随机事件此刻能不能出现。 */
    public boolean allows(GameState state) {
        if (ruleStat == null) return true;
        int v = state.stats.get(ruleStat);
        return v >= ruleMin && v <= ruleMax;
    }
}
