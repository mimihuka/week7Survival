package week7;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.PriorityQueue;

/**
 * 一局游戏：玩家的数值、任务、时间、日程，以及游戏规则。这里没有界面代码。
 * 游戏状态只有四种：自由时间 → 选择选项 → 查看结果 → 自由时间 …… 直到周四 24:00 结束。
 */
public class Game {
    public static final int FREE = 0, OPTION = 1, RESULT = 2, ENDED = 3;
    public static final int DAY = 1440;              // 一天的分钟数
    public static final int START = 8 * 60;          // 周五 08:00
    public static final int END = 7 * DAY;           // 周四 24:00
    public static final int TRAVEL_MINUTES = 10;
    public static final int RANDOM_RATE = 20;        // 每做完一件事，有 20% 概率出随机事件
    public static final int BUDGET = 14;             // 四项属性总点数上限
    public static final String[] STAT_KEYS = {"academic", "stress", "energy", "life", "health", "money"};
    public static final String[] STAT_NAMES = {"学业", "压力", "精力", "生活", "健康", "金钱"};
    public static final String[] DAY_NAMES = {"周五 12/04", "周六 12/05", "周日 12/06",
            "周一 12/07", "周二 12/08", "周三 12/09", "周四 12/10"};

    public Story story;

    // 玩家
    public int stem, humanities, resilience, wealth;               // 开局分配的属性，每项 1~5
    public HashMap<String, Integer> stats = new HashMap<String, Integer>();
    public ArrayList<Task> tasks = new ArrayList<Task>();
    public ArrayList<String> results = new ArrayList<String>();    // 每次展示的结果
    public ArrayDeque<String> log = new ArrayDeque<String>();      // 当作栈用：最新的一条在最上面
    public int time;
    public String location;

    // 当前进行到哪里
    public PriorityQueue<ScheduleEntry> schedule = new PriorityQueue<ScheduleEntry>();
    public int phase = ENDED;
    public Event current;
    public String title = "";
    public String text = "";

    public Game(Story story) {
        this.story = story;
    }

    /** 开新局：所有东西都重新创建，所以“再来一局”不会留下上一局的数据。 */
    public void newGame(int stem, int humanities, int resilience, int wealth) {
        this.stem = stem;
        this.humanities = humanities;
        this.resilience = resilience;
        this.wealth = wealth;
        stats.clear();
        stats.put("academic", 60);
        stats.put("stress", 30);
        stats.put("energy", 80);
        stats.put("life", 50);
        stats.put("health", 80);
        stats.put("money", 50 + 50 * wealth);
        tasks.clear();
        for (Task t : story.tasks) {
            tasks.add(new Task(t.id, t.name, t.eventId, t.locationId, t.ability));
        }
        results.clear();
        log.clear();
        schedule.clear();
        schedule.addAll(story.schedule);
        time = START;
        location = "dorm";
        addLog("第七周开始了。");
        next(false);
    }

    // ---------------- 玩家操作 ----------------

    /** 走到另一个地点，花 10 分钟（如果到了固定日程的时间就停在那里）。 */
    public void moveTo(String locationId) {
        if (phase != FREE || locationId.equals(location)) {
            return;
        }
        location = locationId;
        time = Math.min(time + TRAVEL_MINUTES, nextBoundary());
        addLog(clock() + " 走到" + story.location(locationId).name);
        next(false);
    }

    /** 做任务：不在任务所在的地点就先走过去。 */
    public void startTask(Task task) {
        if (phase != FREE || !task.canWork()) {
            return;
        }
        moveTo(task.locationId);
        if (phase == FREE) {
            open(story.events.get(task.eventId), task.name);
        }
    }

    /** 做当前地点的事（睡觉、吃饭……）。 */
    public void startAction(String eventId) {
        if (phase == FREE) {
            open(story.events.get(eventId), null);
        }
    }

    public void choose(int index) {
        ArrayList<Option> options = availableOptions();
        if (phase != OPTION || index < 0 || index >= options.size()) {
            return;
        }
        Option option = options.get(index);
        if (option.performanceTask != null) {
            settle(pickByPerformance(option));
        } else {
            settle(pickByChance(option));
        }
    }

    public void continueGame() {
        if (phase == RESULT) {
            next(true);
        }
    }

    // ---------------- 内部流程 ----------------

    /** 决定接下来发生什么：先看有没有到点的日程，再按概率抽随机事件，都没有就是自由时间。 */
    private void next(boolean allowRandom) {
        if (time >= END) {
            finish();
            return;
        }
        ScheduleEntry due = schedule.peek();
        if (due != null && due.time <= time) {
            schedule.poll();
            open(story.events.get(due.eventId), due.name);
            return;
        }
        if (allowRandom && dice(100) < RANDOM_RATE) {
            Event e = rollRandomEvent();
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

    private void open(Event event, String name) {
        current = event;
        title = event.title;
        if (name != null) {
            title = name;
        }
        text = event.text;
        phase = OPTION;
        if (availableOptions().size() == 0) {
            next(false); // 钱不够、一个选项都没有时直接跳过，避免卡住
        }
    }

    /** 按权重抽一个现在能出现的随机事件。 */
    private Event rollRandomEvent() {
        ArrayList<Event> pool = new ArrayList<Event>();
        int total = 0;
        for (Event e : story.randomEvents) {
            if (e.allows(this)) {
                pool.add(e);
                total += e.weight;
            }
        }
        if (total <= 0) {
            return null;
        }
        int r = dice(total);
        for (Event e : pool) {
            r -= e.weight;
            if (r < 0) {
                return e;
            }
        }
        return null;
    }

    private Outcome pickByChance(Option option) {
        int total = 0;
        for (Outcome o : option.outcomes) {
            total += o.chance;
        }
        int r = dice(Math.max(1, total));
        for (Outcome o : option.outcomes) {
            r -= o.chance;
            if (r < 0) {
                return o;
            }
        }
        return option.outcomes.get(0);
    }

    /** 表现类选项：任务完成度越高，越容易抽到好结果。outcomes 依次是 好 / 一般 / 差。 */
    private Outcome pickByPerformance(Option option) {
        int score = findTask(option.performanceTask).score();
        int good, normal; // “好”和“一般”的概率，剩下的是“差”
        if (score >= 80) {
            good = 75;
            normal = 20;
        } else if (score >= 50) {
            good = 45;
            normal = 40;
        } else {
            good = 15;
            normal = 35;
        }
        int r = dice(100);
        int index = 2;
        if (r < good) {
            index = 0;
        } else if (r < good + normal) {
            index = 1;
        }
        String[] words = {"好", "一般", "差"};
        results.add(title + "：" + words[index]);
        return option.outcomes.get(index);
    }

    /** 结算一个结果。如果中途到了固定日程的时间，就只做到那一刻，所有效果按比例打折。 */
    private void settle(Outcome o) {
        int end = Math.min(time + o.minutes, nextBoundary());
        int used = end - time;
        double ratio = 1.0;
        if (o.minutes > 0) {
            ratio = (double) used / o.minutes;
        }
        double efficiency = energyEfficiency(); // 按做事之前的精力算效率

        for (String key : o.stats.keySet()) {
            double delta = o.stats.get(key) * ratio;
            if (key.equals("stress") && delta > 0) {
                delta = delta * (1.3 - 0.1 * resilience); // 心理韧性越高，压力涨得越慢
            }
            addStat(key, (int) Math.round(delta));
        }
        if (o.taskId != null) {
            Task task = findTask(o.taskId);
            int level = stem;
            if (task.ability.equals("humanities")) {
                level = humanities;
            }
            double factor = ratio * efficiency * (0.7 + 0.1 * level);
            task.add((int) Math.round(o.progress * factor), (int) Math.round(o.quality * factor));
        }
        if (o.submitTask != null) {
            findTask(o.submitTask).submitted = true;
        }

        time = end;
        text = o.text;
        if (used < o.minutes) {
            text += "\n\n（时间到了，你只做了 " + used + " 分钟就得去做别的事。）";
        }
        addLog(clock() + " " + title + "：" + o.text);
        phase = RESULT;
    }

    /** 下一个固定日程的开始时间（没有的话就是游戏结束时间）。 */
    private int nextBoundary() {
        ScheduleEntry e = schedule.peek();
        if (e == null) {
            return END;
        }
        return Math.min(e.time, END);
    }

    /** 精力越低，做事效率越低。 */
    private double energyEfficiency() {
        int energy = stat("energy");
        if (energy >= 60) {
            return 1.0;
        } else if (energy >= 40) {
            return 0.8;
        } else if (energy >= 20) {
            return 0.6;
        }
        return 0.4;
    }

    /** 结算：给出综合分和结局。 */
    private void finish() {
        phase = ENDED;
        current = null;
        int score = finalScore();
        Ending ending = story.endings.get(story.endings.size() - 1);
        for (Ending e : story.endings) {
            if (score >= e.minScore) {
                ending = e;
                break;
            }
        }
        title = ending.title;
        text = "Week 7 结束了。综合分 " + score + " / 100。\n" + ending.text + "\n\n";
        for (Task t : tasks) {
            text += t.name + "：进度 " + t.progress + "，质量 " + t.quality + "\n";
        }
        for (String r : results) {
            text += r + "\n";
        }
        addLog("游戏结束：" + ending.title);
    }

    /** 综合分：四项数值加权，再加上 Final Project 的完成度奖励（提交了才有，最多 10 分）。 */
    public int finalScore() {
        Task project = findTask("T_PROJECT");
        double bonus = 0;
        if (project.submitted) {
            bonus = project.score() / 10.0;
        }
        return (int) Math.round(stat("academic") * 0.4 + (100 - stat("stress")) * 0.15
                + stat("life") * 0.15 + stat("health") * 0.2 + bonus);
    }

    // ---------------- 小工具，界面也会用到 ----------------

    public int stat(String key) {
        return stats.get(key);
    }

    /** 改一项数值：金钱不能小于 0，其他数值限制在 0~100。 */
    public void addStat(String key, int delta) {
        int value = stats.get(key) + delta;
        if (value < 0) {
            value = 0;
        }
        if (value > 100 && !key.equals("money")) {
            value = 100;
        }
        stats.put(key, value);
    }

    public Task findTask(String id) {
        for (Task t : tasks) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return null;
    }

    /** 钱够的选项才显示。 */
    public ArrayList<Option> availableOptions() {
        ArrayList<Option> list = new ArrayList<Option>();
        if (current == null) {
            return list;
        }
        for (Option o : current.options) {
            if (stat("money") >= o.money) {
                list.add(o);
            }
        }
        return list;
    }

    public void addLog(String line) {
        log.push(line);
        if (log.size() > 30) {
            log.removeLast();
        }
    }

    public String clock() {
        if (time >= END) {
            return "周四 12/10 24:00";
        }
        return timeText(time);
    }

    public String nextScheduleText() {
        ScheduleEntry e = schedule.peek();
        if (e == null) {
            return "没有更多安排";
        }
        return timeText(e.time) + " " + e.name;
    }

    /** 把分钟数变成 "周一 12/07 13:15" 这样的文字。 */
    private static String timeText(int minutes) {
        int m = minutes % DAY;
        return DAY_NAMES[minutes / DAY] + " " + twoDigits(m / 60) + ":" + twoDigits(m % 60);
    }

    private static String twoDigits(int n) {
        if (n < 10) {
            return "0" + n;
        }
        return "" + n;
    }

    /** 0 到 n-1 之间的随机整数。 */
    private static int dice(int n) {
        return (int) (Math.random() * n);
    }
}
