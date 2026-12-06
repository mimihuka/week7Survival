package week7.content;

import week7.model.GameEvent;
import week7.model.Location;
import week7.model.Option;
import week7.model.Outcome;
import week7.model.ScheduleEntry;
import week7.model.Task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 全部游戏内容：任务、事件、固定日程和地点。任务和日程每次调用都返回新对象。 */
public class Content {
    public static final String PROJECT = "T_PROJECT";
    public static final String PRESENTATION = "T_PRESENTATION";
    public static final String SIMULATION = "T_SIMULATION";

    private static final Map<String, GameEvent> EVENTS = new HashMap<String, GameEvent>();
    private static final List<GameEvent> RANDOM = new ArrayList<GameEvent>();

    static {
        // ---------- 任务 ----------
        put(work("E_PROJECT_WORK", PROJECT, "继续写 Final Project",
                "你打开 IDE，准备继续开发小组项目。12/9 23:50 就要提交了。"));
        put(work("E_PRESENTATION_WORK", PRESENTATION, "准备 Final Presentation",
                "你打开演示文稿，想想 5 分钟该怎么讲你们的项目。"));
        put(work("E_SIMULATION_WORK", SIMULATION, "准备 Simulation",
                "你翻出情景材料，整理展示要用的幻灯片和论证。"));

        // ---------- 自由行动 ----------
        put(new GameEvent("E_SLEEP", "睡觉", "你决定好好睡一觉。有课的话闹钟会把你叫醒。")
                .option(new Option("睡 8 小时").add(new Outcome(100, "你睡了一个完整的觉。", 480)
                        .stat("energy", 80).stat("stress", -10).stat("health", 5))));
        put(new GameEvent("E_REST", "短休息", "你靠着椅背闭眼休息一会儿。")
                .option(new Option("休息一小时").add(new Outcome(100, "脑子清楚多了。", 60)
                        .stat("energy", 10).stat("stress", -2))));
        put(new GameEvent("E_EAT", "吃饭", "你去食堂吃一顿正经的饭。")
                .option(new Option("吃饭（¥25）").needMoney(25).add(new Outcome(100, "吃了一顿热饭，身体舒服多了。", 45)
                        .stat("money", -25).stat("energy", 12).stat("health", 4).stat("life", 4))));
        put(new GameEvent("E_FUN", "娱乐一下", "你打开游戏和视频，准备放松一会儿。")
                .option(new Option("放松一个半小时（¥40）").needMoney(40)
                        .add(new Outcome(70, "玩得挺开心，压力小了一些。", 90)
                                .stat("money", -40).stat("stress", -12).stat("life", 10).stat("energy", -5))
                        .add(new Outcome(30, "不知不觉多玩了一个小时。", 150)
                                .stat("money", -40).stat("stress", -10).stat("life", 12).stat("energy", -10))));
        put(new GameEvent("E_SOCIAL", "和朋友出去坐坐", "朋友说好久没见了，问你要不要出去坐坐。")
                .option(new Option("出去（¥60）").needMoney(60).add(new Outcome(100, "聊了两个小时，心情好多了。", 120)
                        .stat("money", -60).stat("stress", -10).stat("life", 15).stat("energy", -8))));

        put(new GameEvent("E_WALK", "出去走走", "你在草坪边慢慢走了一圈，风有点凉。")
                .option(new Option("走半小时").add(new Outcome(100, "走完回来，脑子清楚了不少。", 30)
                        .stat("energy", 3).stat("stress", -4).stat("life", 3))));
        put(new GameEvent("E_GYM", "健身房训练", "你走进健身房，暂时把课程压力隔在门外。")
                .option(new Option("训练 45 分钟").add(new Outcome(100, "出了一身汗，脑子清楚多了。", 45)
                        .stat("energy", -12).stat("health", 4).stat("stress", -4))));

        // ---------- 固定日程 ----------
        put(new GameEvent("E_LECTURE", "CS201 Lecture", "13:15，CS201 开课了。今天讲 Map 和 Hash Table。")
                .option(new Option("认真听课").add(new Outcome(100, "你跟上了老师的思路，记下了复习重点。", 75)
                        .stat("academic", 3).stat("energy", -12).stat("stress", 2)))
                .option(new Option("低头刷手机").add(new Outcome(100, "你几乎没听进去，但轻松了一点。", 75)
                        .stat("academic", -3).stat("energy", -4).stat("life", 5).stat("stress", -3))));
        put(performanceEvent("E_SIMULATION", "Simulation 展示",
                "轮到你们小组展示，并回答老师和其他联盟的问题。", SIMULATION, 6, false));
        put(new GameEvent("E_PROJECT_DUE", "CS201 Final Project 提交截止",
                "23:50，提交入口要关闭了。现在的进度和质量就是最终成绩。")
                .option(new Option("提交").add(new Outcome(100, "作品已经提交，只剩周四的展示了。", 0)
                        .submit(PROJECT))));
        put(new GameEvent("E_SWIM", "游泳课", "18:00，游泳课。水有点凉。")
                .option(new Option("认真游完").add(new Outcome(100, "游完之后整个人轻松了不少。", 75)
                        .stat("energy", -15).stat("health", 8).stat("stress", -6)))
                .option(new Option("在浅水区划水").add(new Outcome(100, "你在池边泡了大半节课。", 75)
                        .stat("energy", -5).stat("life", 3))));
        put(performanceEvent("E_FINAL_PRESENTATION", "CS201 Final Presentation",
                "16:15，Lab2。你们组只有 5 分钟加 2 分钟问答。", PRESENTATION, 10, true));

        // ---------- 随机事件 ----------
        random(new GameEvent("E_BILIBILI", "不小心刷了会儿 B 站", "你本来只想看一个视频……")
                .option(new Option("继续刷")
                        .add(new Outcome(60, "一个小时就这样过去了。", 60).stat("life", 5).stat("stress", -3))
                        .add(new Outcome(40, "回过神来已经两个小时了。", 120).stat("life", 6).stat("stress", 4)))
                .option(new Option("马上关掉").add(new Outcome(100, "你关掉了网页，回到正事上。", 0)
                        .stat("stress", 2))), 30, null);
        random(new GameEvent("E_COLLAPSE", "彻底崩溃了", "压力太大，你什么都做不下去了。")
                .option(new Option("躺一会儿").add(new Outcome(100, "两个小时过去了，你稍微缓过来一点。", 120)
                        .stat("stress", -20).stat("academic", -3).stat("life", -5))), 40,
                new GameEvent.Rule() {
                    public boolean allows(week7.model.GameState s) { return s.stats.get("stress") >= 80; }
                });
        random(new GameEvent("E_FRIEND_DINNER", "朋友约你吃饭", "朋友问你要不要出去吃顿好的。")
                .option(new Option("去（¥45）").needMoney(45).add(new Outcome(100, "吃了顿好的，聊了不少事情。", 120)
                        .stat("money", -45).stat("life", 12).stat("stress", -8).stat("energy", 6)))
                .option(new Option("不去").add(new Outcome(100, "你回了句“下次吧”。", 0).stat("life", -2))), 20, null);
        random(new GameEvent("E_AI_QUOTA", "共享的 AI 额度用完了", "你正想让 AI 帮忙查个 bug，结果额度用完了。")
                .option(new Option("自己硬写").add(new Outcome(100, "查了半天文档，最后还是自己写出来了。", 60)
                        .task(PROJECT, 6, 6).stat("stress", 8).stat("energy", -10)))
                .option(new Option("先放着").add(new Outcome(100, "你合上电脑，去楼下走了一圈。", 30)
                        .stat("stress", -3))), 20, null);
        random(new GameEvent("E_GROUP_MATE", "组员没来", "约好一起写 Project，组员却迟迟没出现。")
                .option(new Option("自己先做").add(new Outcome(100, "你一个人做完了两个人的活。", 90)
                        .task(PROJECT, 12, 4).stat("stress", 10).stat("energy", -15)))
                .option(new Option("在群里催一催").add(new Outcome(100, "等到最后也没人回。", 60)
                        .stat("stress", 6))), 20, null);
        random(new GameEvent("E_DOZE", "不小心睡着了", "你实在太困，趴在桌上就睡着了。")
                .option(new Option("继续").add(new Outcome(100, "醒来时已经过去一个半小时。", 90)
                        .stat("energy", 15).stat("stress", 3))), 40,
                new GameEvent.Rule() {
                    public boolean allows(week7.model.GameState s) { return s.stats.get("energy") < 30; }
                });
    }

    /** 任务事件：两个选项，先推进度或先打磨质量，各有一定概率不顺利。 */
    private static GameEvent work(String id, String taskId, String title, String text) {
        return new GameEvent(id, title, text)
                .option(new Option("先推进度")
                        .add(new Outcome(80, "进展顺利，做完了一大块。", 60)
                                .task(taskId, 20, 8).stat("stress", 5).stat("energy", -10))
                        .add(new Outcome(20, "卡在一个问题上，做得很慢。", 60)
                                .task(taskId, 10, 4).stat("stress", 9).stat("energy", -12)))
                .option(new Option("先打磨质量")
                        .add(new Outcome(85, "你检查了一遍，补掉不少漏洞。", 60)
                                .task(taskId, 8, 20).stat("stress", 4).stat("energy", -8))
                        .add(new Outcome(15, "发现一个藏得很深的问题，改起来很费劲。", 60)
                                .task(taskId, 4, 10).stat("stress", 8).stat("energy", -12)));
    }

    /** 展示类事件：结果好坏取决于对应任务的完成度。 */
    private static GameEvent performanceEvent(String id, String title, String text,
                                              String taskId, int reward, boolean submit) {
        Outcome good = new Outcome(0, "准备充分，展示和问答都很顺利。", 75)
                .stat("academic", reward).stat("stress", -10).stat("energy", -15);
        Outcome normal = new Outcome(0, "基本完成，但有几个问题没答好。", 75)
                .stat("academic", reward / 3).stat("stress", 4).stat("energy", -15);
        Outcome poor = new Outcome(0, "准备不足，老师指出了好几个问题。", 75)
                .stat("academic", -reward / 2).stat("stress", 14).stat("energy", -20);
        if (submit) {
            good.submit(taskId);
            normal.submit(taskId);
            poor.submit(taskId);
        }
        return new GameEvent(id, title, text)
                .option(new Option("开始展示").performance(taskId).add(good).add(normal).add(poor));
    }

    private static void put(GameEvent e) {
        EVENTS.put(e.id, e);
    }

    private static void random(GameEvent e, int weight, GameEvent.Rule rule) {
        put(e.random(weight, rule));
        RANDOM.add(e);
    }

    public static GameEvent event(String id) {
        GameEvent e = EVENTS.get(id);
        if (e == null) throw new IllegalArgumentException("未知事件: " + id);
        return e;
    }

    public static List<GameEvent> randomEvents() {
        return RANDOM;
    }

    public static List<Task> tasks() {
        List<Task> list = new ArrayList<Task>();
        list.add(new Task(PROJECT, "CS201 Final Project", "E_PROJECT_WORK", "library", "stem"));
        list.add(new Task(PRESENTATION, "Final Presentation 准备", "E_PRESENTATION_WORK", "library", "stem"));
        list.add(new Task(SIMULATION, "Simulation 展示准备", "E_SIMULATION_WORK", "academic", "humanities"));
        return list;
    }

    /** 第 1 天是 12/04 周五，第 4 天是周一，第 7 天是周四。 */
    public static List<ScheduleEntry> schedule() {
        List<ScheduleEntry> list = new ArrayList<ScheduleEntry>();
        list.add(new ScheduleEntry(4, 10, 0, "Simulation Day 1", "E_SIMULATION"));
        list.add(new ScheduleEntry(6, 10, 0, "Simulation Day 2", "E_SIMULATION"));
        list.add(new ScheduleEntry(7, 10, 0, "Simulation Day 3", "E_SIMULATION"));
        for (int day = 4; day <= 7; day++) {
            list.add(new ScheduleEntry(day, 13, 15, "CS201 Lecture", "E_LECTURE"));
        }
        list.add(new ScheduleEntry(4, 18, 0, "游泳课", "E_SWIM"));
        list.add(new ScheduleEntry(6, 18, 0, "游泳课", "E_SWIM"));
        list.add(new ScheduleEntry(6, 23, 50, "Final Project 提交截止", "E_PROJECT_DUE"));
        list.add(new ScheduleEntry(7, 16, 15, "CS201 Final Presentation", "E_FINAL_PRESENTATION"));
        return list;
    }

    /** 坐标按 1000 x 680 的地图来写，界面按窗口大小缩放。 */
    public static List<Location> locations() {
        List<Location> list = new ArrayList<Location>();
        list.add(new Location("dorm", "宿舍", 55, 65, 225, 160, "E_SLEEP", "E_REST"));
        list.add(new Location("library", "图书馆", 55, 295, 270, 140));
        list.add(new Location("academic", "教学楼", 650, 60, 295, 165));
        list.add(new Location("dining", "食堂", 690, 300, 245, 135, "E_EAT"));
        list.add(new Location("gym", "健身房", 70, 500, 280, 120, "E_GYM"));
        list.add(new Location("student", "学生中心", 610, 500, 310, 125, "E_FUN", "E_SOCIAL"));
        list.add(new Location("outdoor", "草坪", 405, 410, 185, 125, "E_WALK"));
        return list;
    }

    public static Location location(String id) {
        for (Location l : locations()) {
            if (l.id.equals(id)) return l;
        }
        throw new IllegalArgumentException("未知地点: " + id);
    }
}
