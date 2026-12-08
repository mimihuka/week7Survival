package week7;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.PriorityQueue;

/**
 * 一局游戏：玩家的数值、任务、时间、日程，以及所有游戏规则。
 * 这个类里没有任何界面代码，界面（MainFrame）只是调用这里的方法，再把结果显示出来。
 *
 * 游戏随时处在下面四种状态（phase）之一：
 *   FREE   自由时间：玩家可以移动、做任务、做地点行动
 *   OPTION 正在一个事件里，等玩家选一个选项
 *   RESULT 选完了，正在看结果，等玩家点“继续”
 *   ENDED  周四 24:00 到了，游戏结束
 * 一般的顺序是 FREE → OPTION → RESULT → （日程 / 随机事件 / FREE）…… → ENDED
 */
public class Game {
    // ---- 常量 ----
    public static final int FREE = 0, OPTION = 1, RESULT = 2, ENDED = 3;
    public static final int DAY = 1440;              // 一天有 1440 分钟
    public static final int START = 8 * 60;          // 开始时间：第一天（周五）08:00
    public static final int END = 7 * DAY;           // 结束时间：第七天（周四）24:00
    public static final int TRAVEL_MINUTES = 10;     // 走到另一个地点要 10 分钟
    // 每做完一件事，有 20% 的概率出随机事件。测试里会临时把它改成 0，所以这里不是 final
    public static int RANDOM_RATE = 20;
    public static final int BUDGET = 14;             // 开局四项属性加起来不能超过 14 点
    public static final int ACTIONS_PER_DAY = 3;     // 每天最多自己做 3 件事（任务或地点里的活动）
    public static final String[] STAT_KEYS = {"academic", "stress", "energy", "life", "health", "money"};
    public static final String[] STAT_NAMES = {"Academic", "Stress", "Energy", "Life", "Health", "Money"};
    public static final String[] DAY_NAMES = {"Fri 12/04", "Sat 12/05", "Sun 12/06",
            "Mon 12/07", "Tue 12/08", "Wed 12/09", "Thu 12/10"};

    public Story story; // 剧情内容（只读）

    // ---- 玩家 ----
    public String playerName = "Student"; // 玩家的名字，开局时在对话框里输入
    public int stem, humanities, resilience;  // 开局分配的属性：理科、文科、心理韧性，每项 1~5
    public HashMap<String, Integer> stats = new HashMap<String, Integer>(); // 六项数值，例如 "energy" -> 80
    public ArrayList<Task> tasks = new ArrayList<Task>();      // 这一局的三个任务
    public ArrayDeque<String> log = new ArrayDeque<String>();   // 日志，当栈用：最新的一条在最上面
    public int time;          // 现在的时间（从周五 00:00 开始的分钟数）
    public String location;   // 现在在哪个地点

    // ---- 游戏进行到哪里 ----
    // 还没发生的固定日程。PriorityQueue 会自动把时间最早的放在最前面，peek() 就能看到下一个
    public PriorityQueue<ScheduleEntry> schedule = new PriorityQueue<ScheduleEntry>();
    public int phase = ENDED;  // 当前状态，见上面的说明
    public Event current;      // 正在进行的事件（自由时间时是 null）
    public String title = "";  // 右边文字框的标题
    public String text = "";   // 右边文字框的内容
    public int actionsToday;   // 今天已经做了几件事；走路、日程、随机事件都不算

    public Game(Story story) {
        this.story = story;
    }

    /** 开始新的一局。所有东西都重新设置，所以“再来一局”不会留下上一局的数据。 */
    public void newGame(int stem, int humanities, int resilience, int wealth) {
        this.stem = stem;
        this.humanities = humanities;
        this.resilience = resilience;
        // 第四个参数 wealth（家庭经济）只用来算初始金钱，开局之后不再需要保存

        // 六项初始数值；钱由家庭经济决定
        stats.clear();
        stats.put("academic", 60);
        stats.put("stress", 30);
        stats.put("energy", 80);
        stats.put("life", 50);
        stats.put("health", 80);
        stats.put("money", 50 + 50 * wealth);

        // 任务要复制新的对象，不能直接用 story 里的，否则上一局的进度会留下来
        actionsToday = 0;
        tasks.clear();
        for (Task t : story.tasks) {
            tasks.add(new Task(t.id, t.name, t.eventId, t.locationId, t.ability));
        }

        log.clear();
        schedule.clear();
        schedule.addAll(story.schedule); // 把所有固定日程放进优先队列
        time = START;
        location = "dorm";
        addLog("Week 7 begins for " + playerName + ".");
        next(false); // 决定第一步是什么（一般是自由时间）
    }

    // ================= 玩家的操作（界面上的按钮会调用这些方法） =================

    /** 走到另一个地点，花 10 分钟。 */
    public void moveTo(String locationId) {
        // 只有自由时间才能走；已经在这里就不用走
        if (phase != FREE || locationId.equals(location)) {
            return;
        }
        location = locationId;
        // 加 10 分钟，但不能越过下一个日程的时间（到点了就停下）
        time = Math.min(time + TRAVEL_MINUTES, nextBoundary());
        addLog(clock() + " Walked to " + story.location(locationId).name);
        next(false); // 走路时可能刚好到了日程时间
    }

    /** 做一个任务：先走到任务的地点，再打开“做任务”的事件。 */
    public void startTask(Task task) {
        if (phase != FREE || !task.canWork()) {
            return;
        }
        moveTo(task.locationId);
        // 走路途中可能被日程打断，只有还在自由时间才开始做
        if (phase == FREE) {
            startActivity(story.events.get(task.eventId), task.name);
        }
    }

    /** 做当前地点的一件事（吃饭、运动……）。 */
    public void startAction(String eventId) {
        if (phase == FREE) {
            startActivity(story.events.get(eventId), null);
        }
    }

    /**
     * 开始一件事的公共步骤：先确认这个事件里至少有一个买得起的选项，
     * 再消耗一次行动机会并打开事件。
     * 钱不够就什么都不做（不扣行动次数、不推进时间），免得玩家白白浪费一天三次机会。
     */
    private void startActivity(Event event, String name) {
        if (event == null || event.options.isEmpty()) {
            return;
        }
        if (!hasAffordableOption(event)) {
            addLog(clock() + " Not enough money for: " + event.title);
            return;
        }
        actionsToday++; // 算今天的一件事
        open(event, name);
    }

    /** 这个事件里有没有至少一个现在买得起的选项。 */
    private boolean hasAffordableOption(Event event) {
        for (Option o : event.options) {
            if (stat("money") >= o.money) {
                return true;
            }
        }
        return false;
    }

    /** 选择第 index 个选项（只算钱够的那些选项）。 */
    public void choose(int index) {
        ArrayList<Option> options = availableOptions();
        if (phase != OPTION || index < 0 || index >= options.size()) {
            return;
        }
        Option option = options.get(index);
        resolveOption(option);
    }

    /**
     * 结算一个选项：表现类选项按任务完成度抽结果，普通选项按概率抽。
     * 玩家手动选择（choose）和固定日程自动参加（attend）都走这里，规则只写一份。
     */
    private void resolveOption(Option option) {
        if (option.performanceTask != null) {
            settle(pickByPerformance(option));
        } else {
            settle(pickByChance(option));
        }
    }

    /** 看完结果，点“继续”。 */
    public void continueGame() {
        if (phase == RESULT) {
            next(true); // true：这时候可以出随机事件
        }
    }

    // ================= 游戏内部的流程 =================

    /**
     * 决定接下来发生什么，按顺序检查：
     *   1. 时间到了周四 24:00 → 结束
     *   2. 有日程到点了 → 自动去上（attend），不用玩家选
     *   3. 20% 概率 → 抽一个随机事件
     *   4. 今天的 3 件事已经做完 → 直接睡到第二天（endDay）
     *   5. 都没有 → 自由时间
     */
    private void next(boolean allowRandom) {
        if (time >= END) {
            finish();
            return;
        }
        ScheduleEntry due = schedule.peek(); // 看一眼最早的日程（不取出来）
        if (due != null && due.time <= time) {
            schedule.poll();                 // 到点了，把它从队列里取出来
            attend(due);
            return;
        }
        if (allowRandom && dice(100) < RANDOM_RATE) {
            Event e = rollRandomEvent();
            if (e != null) {
                open(e, null);
                return;
            }
        }
        if (actionsToday >= ACTIONS_PER_DAY) {
            endDay();
            return;
        }
        phase = FREE;
        current = null;
        title = "Free Time";
        text = "Click the map to move, or choose what to do on the right.\n\n"
                + "Things left today: " + (ACTIONS_PER_DAY - actionsToday) + " / " + ACTIONS_PER_DAY;
    }

    /**
     * 今天的事做完了：直接跳到第二天 08:00。
     * 中间如果有日程（例如晚上的游泳课、23:50 的截止），就先停在日程的时间，让日程照常发生，
     * 日程结束后 next() 会再调用这里，继续往第二天跳。
     */
    private void endDay() {
        // 下一个 08:00。用 (time - START) 来算，跨过午夜后（例如周六 00:55）仍然属于“周六这一天”，
        // 不会再因为 time / DAY 已经变成第二天而多跳一整天。
        int tomorrow = ((time - START) / DAY + 1) * DAY + START;
        int stop = Math.min(tomorrow, nextBoundary());  // 不能越过下一个日程
        time = stop;
        if (stop == tomorrow) {
            // 真的到了第二天：自动回宿舍睡了一觉。
            // 这几个数字以前写在 story.txt 的 E_SLEEP 里，但游戏从来不会打开那个事件，所以直接写在这里。
            HashMap<String, Integer> before = new HashMap<String, Integer>(stats);
            addStat("energy", 80);
            addStat("stress", -10);
            addStat("health", 5);
            location = "dorm";
            actionsToday = 0; // 新的一天，重新计数
            addLog(clock() + " Day over. You went back to the dorm and slept." + changeText(before));
        }
        next(false); // 看看现在是日程、游戏结束，还是新一天的自由时间
    }

    /**
     * 自动参加一个日程（上课、展示、截止）：不弹出选项，直接选第一个选项，
     * 在日志里写一行“去上了”，结果也写进日志，然后跳过这段时间继续。
     */
    private void attend(ScheduleEntry due) {
        Event event = story.events.get(due.eventId);
        current = event;
        title = due.name;
        addLog(clock() + " Attended " + due.name + ".");
        Option option = event.options.get(0); // 日程事件的第一个选项就是“正常参加”
        resolveOption(option);                 // 和玩家手动选一样，只是不用问
        next(false); // settle 会停在“看结果”，这里直接跳过，接着往下走
    }

    /** 打开一个事件，等玩家选择。name 不为 null 时用它当标题（例如日程名 "Simulation Day 1"）。 */
    private void open(Event event, String name) {
        current = event;
        title = event.title;
        if (name != null) {
            title = name;
        }
        text = event.text;
        phase = OPTION;
        // 如果钱不够，一个选项都选不了，就直接跳过这个事件，免得游戏卡住
        if (availableOptions().size() == 0) {
            next(false);
        }
    }

    /**
     * 按权重抽一个随机事件。
     * 做法：把现在能出现的事件放进 pool，权重加起来得到 total，在 0~total-1 之间取一个随机数 r，
     * 再依次减去每个事件的权重，减到小于 0 时就是抽中的那个。权重越大，占的区间越长，越容易抽中。
     */
    private Event rollRandomEvent() {
        ArrayList<Event> pool = new ArrayList<Event>();
        int total = 0;
        for (Event e : story.randomEvents) {
            if (e.allows(this)) {        // 例如“崩溃”只有压力 ≥ 80 才能出现
                pool.add(e);
                total += e.weight;
            }
        }
        if (total <= 0) {
            return null;                 // 现在没有能出现的随机事件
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

    /** 普通选项：按每个结果的 chance 抽一个，做法和 rollRandomEvent 一样。 */
    private Outcome pickByChance(Option option) {
        int total = 0;
        for (Outcome o : option.outcomes) {
            total += o.chance;
        }
        int r = dice(Math.max(1, total)); // Math.max 防止 total 是 0
        for (Outcome o : option.outcomes) {
            r -= o.chance;
            if (r < 0) {
                return o;
            }
        }
        return option.outcomes.get(0);
    }

    /** 表现类选项：任务完成度越高，越容易抽到“好”。outcomes 依次是 好 / 一般 / 差。 */
    private Outcome pickByPerformance(Option option) {
        int score = findTask(option.performanceTask).score();
        // 根据完成度决定“好”和“一般”的概率（百分比），剩下的就是“差”
        int good, normal;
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
        // r 在 0~99 之间：0 ~ good-1 是好，接下来 normal 个数是一般，其余是差
        int r = dice(100);
        int index = 2;
        if (r < good) {
            index = 0;
        } else if (r < good + normal) {
            index = 1;
        }
        return option.outcomes.get(index);
    }

    /**
     * 把一个结果算进游戏里：改数值、推进任务、过时间。
     * 如果做到一半到了下一个日程的时间，就只做到那一刻，所有效果按做了的比例打折。
     */
    private void settle(Outcome o) {
        // 1. 算这件事实际做了多少分钟
        int end = Math.min(time + o.minutes, nextBoundary());
        int used = end - time;
        double ratio = 1.0; // 做了的比例，被打断时小于 1
        if (o.minutes > 0) {
            ratio = (double) used / o.minutes;
        }
        double efficiency = energyEfficiency(); // 效率按做事之前的精力算

        // 2. 改数值（按比例打折）。先复制一份改之前的数值，最后好算出变化了多少
        HashMap<String, Integer> before = new HashMap<String, Integer>(stats);
        for (String key : o.stats.keySet()) {
            double delta = o.stats.get(key) * ratio;
            if (key.equals("stress") && delta > 0) {
                // 压力增加时乘一个系数：韧性 1 级是 1.2 倍，5 级是 0.8 倍
                delta = delta * (1.3 - 0.1 * resilience);
            }
            addStat(key, (int) Math.round(delta));
        }

        // 3. 推进任务：比例 × 精力效率 × 能力系数（能力 1 级 0.8 倍，5 级 1.2 倍）
        if (o.taskId != null) {
            Task task = findTask(o.taskId);
            int level = stem;
            if (task.ability.equals("humanities")) {
                level = humanities;
            }
            double factor = ratio * efficiency * (0.7 + 0.1 * level);
            task.add((int) Math.round(o.progress * factor), (int) Math.round(o.quality * factor));
        }

        // 4. 提交任务（截止事件才有）
        if (o.submitTask != null) {
            findTask(o.submitTask).submitted = true;
        }

        // 5. 过时间，显示结果
        time = end;
        String changes = changeText(before); // 例如 " (Energy -10, Stress +5)"，没变化就是空字符串
        text = o.text + changes;
        if (used < o.minutes) {
            text += "\n\n(Time's up: you only got " + used + " minutes in before you had to go.)";
        }
        addLog(clock() + " " + title + ": " + o.text + changes);
        phase = RESULT;
    }

    /**
     * 和 before 比，现在每项数值变了多少，写成 " (Academic +3, Money -25)"。
     * 按 STAT_KEYS 的顺序检查，没变的不写；一项都没变就返回空字符串（不加括号）。
     */
    private String changeText(HashMap<String, Integer> before) {
        String result = "";
        for (int i = 0; i < STAT_KEYS.length; i++) {
            int delta = stat(STAT_KEYS[i]) - before.get(STAT_KEYS[i]);
            if (delta != 0) {
                if (result.length() > 0) {
                    result += ", ";
                }
                String sign = "";
                if (delta > 0) {
                    sign = "+"; // 负数自己带 "-"，正数要手动加 "+"
                }
                result += STAT_NAMES[i] + " " + sign + delta;
            }
        }
        if (result.length() == 0) {
            return "";
        }
        return " (" + result + ")";
    }

    /** 下一个固定日程的开始时间；没有日程了就是游戏结束时间。做事和走路都不能越过它。 */
    private int nextBoundary() {
        ScheduleEntry e = schedule.peek();
        if (e == null) {
            return END;
        }
        return Math.min(e.time, END);
    }

    /** 精力越低，做任务的效率越低。 */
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

    /** 游戏结束：算综合分，选结局，写总结文字。 */
    private void finish() {
        phase = ENDED;
        current = null;
        int score = finalScore();
        // 结局在文件里按分数从高到低写，第一个满足条件的就是结局；都不满足就用最后一个
        int chosen = story.endingScores.size() - 1;
        for (int i = 0; i < story.endingScores.size(); i++) {
            if (score >= story.endingScores.get(i)) {
                chosen = i;
                break;
            }
        }
        title = story.endingTitles.get(chosen);
        text = "Week 7 is over for " + playerName + ". Final score: " + score + " / 100.\n" + story.endingTexts.get(chosen) + "\n\n";
        for (Task t : tasks) {
            text += t.name + ": progress " + t.progress + ", quality " + t.quality + "\n";
        }
        addLog("Game over: " + title);
    }

    /**
     * 综合分（满分大约 100）= 学业×0.4 + (100-压力)×0.15 + 生活×0.15 + 健康×0.2
     *                     + Final Project 完成度÷10（提交了才有，最多 10 分）
     */
    public int finalScore() {
        Task project = findTask("T_PROJECT");
        double bonus = 0;
        if (project.submitted) {
            bonus = project.score() / 10.0;
        }
        return (int) Math.round(stat("academic") * 0.4 + (100 - stat("stress")) * 0.15
                + stat("life") * 0.15 + stat("health") * 0.2 + bonus);
    }

    // ================= 小工具（界面也会用到） =================

    /** 取一项数值。 */
    public int stat(String key) {
        return stats.get(key);
    }

    /** 改一项数值：金钱不能小于 0，其他五项限制在 0~100。 */
    public void addStat(String key, int delta) {
        int value = Math.max(0, stat(key) + delta);   // 最低是 0
        if (!key.equals("money")) {
            value = Math.min(100, value);             // 除金钱外最高是 100
        }
        stats.put(key, value);
    }

    /** 按 ID 找这一局的任务。 */
    public Task findTask(String id) {
        for (Task t : tasks) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return null;
    }

    /** 当前事件里钱够的选项（钱不够的不显示）。 */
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

    /** 加一条日志：push 放到最上面；超过 30 条就把最旧的（最下面的）删掉。 */
    public void addLog(String line) {
        log.push(line);
        if (log.size() > 30) {
            log.removeLast();
        }
    }

    /** 现在的时间，例如 "Mon 12/07 13:15"。 */
    public String clock() {
        if (time >= END) {
            return "Thu 12/10 24:00";
        }
        int m = time % DAY;
        // %02d 会自动把 5 补成 "05"，不需要自己写补零的方法
        return String.format("%s %02d:%02d", DAY_NAMES[time / DAY], m / 60, m % 60);
    }

    /** 返回 0 到 n-1 之间的随机整数。Math.random() 返回 0 到 1 之间（不含 1）的小数。 */
    private static int dice(int n) {
        return (int) (Math.random() * n);
    }
}
