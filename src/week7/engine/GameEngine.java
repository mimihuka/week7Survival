package week7.engine;

import week7.content.Content;
import week7.model.Attributes;
import week7.model.Ending;
import week7.model.GameEvent;
import week7.model.GameState;
import week7.model.Option;
import week7.model.Outcome;
import week7.model.ScheduleEntry;
import week7.model.Task;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;

/**
 * 游戏核心循环，不依赖任何界面代码。
 * 状态只有四种：自由时间 → 选择选项 → 查看结果 → 自由时间 …… 直到周四 24:00 结束。
 */
public class GameEngine {
    public static final int FREE = 0, OPTION = 1, RESULT = 2, ENDED = 3;
    public static final int START = 8 * 60;                        // 周五 08:00
    public static final int END = 7 * GameState.DAY_MINUTES;       // 周四 24:00
    public static final int TRAVEL_MINUTES = 10;
    public static final int RANDOM_RATE = 20;                      // 每次行动后有 20% 概率触发随机事件
    private static final String[] DAY_NAMES = {"周五 12/04", "周六 12/05", "周日 12/06",
            "周一 12/07", "周二 12/08", "周三 12/09", "周四 12/10"};

    private GameState state;
    private PriorityQueue<ScheduleEntry> schedule;
    private int phase = ENDED;
    private GameEvent current;
    private String title = "";
    private String text = "";

    /** 开新局：状态、任务和日程全部重新创建，所以“再来一局”不会继承上一局。 */
    public void newGame(Attributes attributes, long seed) {
        state = new GameState(attributes, new Random(seed));
        state.stats.set("money", 50 + 50 * attributes.get("wealth"));
        for (Task t : Content.tasks()) state.tasks.put(t.id, t);
        schedule = new PriorityQueue<ScheduleEntry>(Content.schedule());
        state.time = START;
        state.log("第七周开始了。");
        next(false);
    }

    // ---------------- 玩家操作 ----------------

    /** 走到另一个地点，花 TRAVEL_MINUTES 分钟（可能被固定日程打断）。 */
    public void moveTo(String locationId) {
        if (phase != FREE || locationId.equals(state.location)) return;
        state.location = locationId;
        state.time = Math.min(state.time + TRAVEL_MINUTES, nextBoundary());
        state.log(clock() + " 走到" + Content.location(locationId).name);
        next(false);
    }

    /** 做任务：不在任务所在地点时先走过去。 */
    public void startTask(String taskId) {
        Task task = state.tasks.get(taskId);
        if (phase != FREE || task == null || !task.canWork()) return;
        moveTo(task.locationId);
        if (phase == FREE) open(Content.event(task.eventId), task.name);
    }

    /** 做当前地点的自由行动（睡觉、吃饭……）。 */
    public void startAction(String eventId) {
        if (phase == FREE) open(Content.event(eventId), null);
    }

    public void choose(int index) {
        List<Option> options = availableOptions();
        if (phase != OPTION || index < 0 || index >= options.size()) return;
        Option option = options.get(index);
        Outcome outcome = option.performanceTask != null ? pickByPerformance(option) : pickByChance(option);
        settle(outcome);
    }

    public void continueGame() {
        if (phase == RESULT) next(true);
    }

    // ---------------- 内部流程 ----------------

    /** 决定下一步：先处理到点的固定日程，再按概率抽随机事件，否则进入自由时间。 */
    private void next(boolean allowRandom) {
        if (state.time >= END) {
            finish();
            return;
        }
        ScheduleEntry due = schedule.peek();
        if (due != null && due.time <= state.time) {
            schedule.poll();
            open(Content.event(due.eventId), due.name);
            return;
        }
        if (allowRandom && state.random.nextInt(100) < RANDOM_RATE) {
            GameEvent e = rollRandomEvent();
            if (e != null) {
                open(e, null);
                return;
            }
        }
        phase = FREE;
        current = null;
        title = "自由时间";
        text = "点击地图移动，或者在右边选择要做的事。";
    }

    private void open(GameEvent event, String name) {
        current = event;
        title = name != null ? name : event.title;
        text = event.text;
        phase = OPTION;
        if (availableOptions().isEmpty()) next(false); // 没有可选项时跳过，避免卡死
    }

    private GameEvent rollRandomEvent() {
        List<GameEvent> pool = new ArrayList<GameEvent>();
        int total = 0;
        for (GameEvent e : Content.randomEvents()) {
            if (e.allows(state)) {
                pool.add(e);
                total += e.weight;
            }
        }
        if (total <= 0) return null;
        int r = state.random.nextInt(total);
        for (GameEvent e : pool) {
            r -= e.weight;
            if (r < 0) return e;
        }
        return null;
    }

    private Outcome pickByChance(Option option) {
        int total = 0;
        for (Outcome o : option.outcomes) total += o.chance;
        int r = state.random.nextInt(Math.max(1, total));
        for (Outcome o : option.outcomes) {
            r -= o.chance;
            if (r < 0) return o;
        }
        return option.outcomes.get(0);
    }

    /** 表现类选项：任务完成度越高，越容易拿到好结果（outcomes 依次是 好 / 中 / 差）。 */
    private Outcome pickByPerformance(Option option) {
        int[] chances = performanceChances(state.tasks.get(option.performanceTask).score());
        int r = state.random.nextInt(100);
        int index = r < chances[0] ? 0 : (r < chances[0] + chances[1] ? 1 : 2);
        state.results.put(title, new String[]{"好", "一般", "差"}[index]);
        return option.outcomes.get(index);
    }

    public static int[] performanceChances(int score) {
        if (score >= 80) return new int[]{75, 20, 5};
        if (score >= 50) return new int[]{45, 40, 15};
        return new int[]{15, 35, 50};
    }

    /** 结算一个结果。如果中途碰到固定日程，就只做到那个时刻，所有效果按比例打折。 */
    private void settle(Outcome o) {
        int end = Math.min(state.time + o.minutes, nextBoundary());
        int used = end - state.time;
        double ratio = o.minutes == 0 ? 1.0 : (double) used / o.minutes;
        double efficiency = energyEfficiency(state.stats.get("energy"));

        for (Map.Entry<String, Integer> change : o.stats.entrySet()) {
            double delta = change.getValue() * ratio;
            if (change.getKey().equals("stress") && delta > 0) {
                delta *= Attributes.stressFactor(state.attributes.get("resilience"));
            }
            state.stats.add(change.getKey(), (int) Math.round(delta));
        }
        if (o.taskId != null) {
            Task task = state.tasks.get(o.taskId);
            double factor = ratio * efficiency * Attributes.abilityFactor(state.attributes.get(task.ability));
            task.add((int) Math.round(o.progress * factor), (int) Math.round(o.quality * factor));
        }
        if (o.submitTask != null) state.tasks.get(o.submitTask).submit();

        state.time = end;
        text = o.text;
        if (used < o.minutes) text += "\n\n（时间到了，你只做了 " + used + " 分钟就得去做别的事。）";
        state.log(clock() + " " + title + "：" + o.text);
        phase = RESULT;
    }

    /** 下一个固定日程的开始时间（没有就是游戏结束时间）。 */
    private int nextBoundary() {
        ScheduleEntry e = schedule.peek();
        return e == null ? END : Math.min(e.time, END);
    }

    private static double energyEfficiency(int energy) {
        if (energy >= 60) return 1.0;
        if (energy >= 40) return 0.8;
        if (energy >= 20) return 0.6;
        return 0.4;
    }

    /** 结算：四项数值加权，再加上 Final Project 的完成度奖励（最多 10 分）。 */
    private void finish() {
        phase = ENDED;
        current = null;
        int score = finalScore();
        Ending ending = Content.endings().get(Content.endings().size() - 1);
        for (Ending e : Content.endings()) {
            if (score >= e.minScore) {
                ending = e;
                break;
            }
        }
        title = ending.title;
        StringBuilder sb = new StringBuilder("Week 7 结束了。综合分 " + score + " / 100。\n" + ending.text + "\n\n");
        for (Task t : state.tasks.values()) {
            sb.append(t.name).append("：进度 ").append(t.getProgress())
                    .append("，质量 ").append(t.getQuality()).append('\n');
        }
        for (Map.Entry<String, String> r : state.results.entrySet()) {
            sb.append(r.getKey()).append("：").append(r.getValue()).append('\n');
        }
        text = sb.toString();
        state.log("游戏结束：" + ending.title);
    }

    public int finalScore() {
        Task project = state.tasks.get(Content.PROJECT);
        double bonus = project.isSubmitted() ? project.score() / 10.0 : 0;
        return (int) Math.round(state.stats.get("academic") * 0.4
                + (100 - state.stats.get("stress")) * 0.15
                + state.stats.get("life") * 0.15
                + state.stats.get("health") * 0.2
                + bonus);
    }

    // ---------------- 给界面读取 ----------------

    public List<Option> availableOptions() {
        List<Option> list = new ArrayList<Option>();
        if (current == null) return list;
        for (Option o : current.options) {
            if (state.stats.get("money") >= o.minMoney) list.add(o);
        }
        return list;
    }

    public String clock() {
        if (state.time >= END) return "周四 12/10 24:00";
        int m = state.time % GameState.DAY_MINUTES;
        return DAY_NAMES[state.day() - 1] + String.format(" %02d:%02d", m / 60, m % 60);
    }

    public String nextScheduleText() {
        ScheduleEntry e = schedule.peek();
        if (e == null) return "没有更多安排";
        int m = e.time % GameState.DAY_MINUTES;
        return DAY_NAMES[e.time / GameState.DAY_MINUTES] + String.format(" %02d:%02d ", m / 60, m % 60) + e.name;
    }

    public GameState getState() { return state; }
    public int getPhase() { return phase; }
    public GameEvent getCurrentEvent() { return current; }
    public String getTitle() { return title; }
    public String getText() { return text; }
}
