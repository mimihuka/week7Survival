package week7;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Scanner;

/**
 * 游戏的全部剧情内容：任务、地点、日程、结局和事件。
 * 这些内容都写在 resources/story.json 里（可以用 editor/story-editor.html 编辑），
 * 这个类负责把它读进来，变成 Java 对象，并检查有没有写错。
 * 剧情只读一次，之后每一局游戏都共用这一份（任务会在每局开始时复制一份新的）。
 */
public class Story {
    public ArrayList<Task> tasks = new ArrayList<Task>();
    public ArrayList<Location> locations = new ArrayList<Location>();
    public ArrayList<ScheduleEntry> schedule = new ArrayList<ScheduleEntry>();
    public ArrayList<Ending> endings = new ArrayList<Ending>();      // 按最低分从高到低排好
    public ArrayList<Event> randomEvents = new ArrayList<Event>();   // 所有随机事件，抽随机事件时用
    // 所有事件，按 ID 查找。用 HashMap 是因为游戏里经常要“根据 ID 找事件”，不用每次遍历整个列表
    public HashMap<String, Event> events = new HashMap<String, Event>();

    /** 读取 story.json。打包成 JAR 后文件在 JAR 里面，在 IDE 里运行时文件在 resources 文件夹里，两种都要支持。 */
    public static Story load() throws Exception {
        Scanner in;
        InputStream stream = Story.class.getResourceAsStream("/story.json"); // 先在 JAR / classpath 里找
        if (stream != null) {
            in = new Scanner(stream, "UTF-8");
        } else {
            in = new Scanner(new File("resources/story.json"), "UTF-8"); // 找不到就读项目文件夹里的
        }
        // 一行一行读进来，拼成一整段文字
        String text = "";
        while (in.hasNextLine()) {
            text += in.nextLine() + "\n";
        }
        in.close();
        // 交给 Json 解析，再用解析结果创建 Story；出错时在信息前面加上文件名
        try {
            return new Story(Json.parse(text));
        } catch (Exception e) {
            throw new Exception("story.json " + e.getMessage());
        }
    }

    /** 把解析好的 JSON 变成各种对象。root 就是整个文件最外层的 { }。 */
    public Story(Json root) throws Exception {
        // ---- 任务 ----
        for (Json t : root.getList("tasks")) {
            tasks.add(new Task(t.getText("id"), t.getText("name"), t.getText("event"),
                    t.getText("location"), t.getText("ability")));
        }

        // ---- 地点：位置大小，以及在这里能做的事 ----
        for (Json l : root.getList("locations")) {
            Location location = new Location(l.getText("id"), l.getText("name"),
                    l.getInt("x", 0), l.getInt("y", 0), l.getInt("w", 100), l.getInt("h", 100));
            for (Json action : l.getList("actions")) {
                location.actions.add(action.text);
            }
            locations.add(location);
        }

        // ---- 固定日程 ----
        for (Json s : root.getList("schedule")) {
            schedule.add(new ScheduleEntry(s.getInt("day", 1), s.getText("time"),
                    s.getText("name"), s.getText("event")));
        }

        // ---- 结局：一边读一边插到正确的位置，保证分数高的在前面 ----
        for (Json e : root.getList("endings")) {
            Ending ending = new Ending(e.getInt("minScore", 0), e.getText("title"), e.getText("text"));
            int i = 0;
            while (i < endings.size() && endings.get(i).minScore >= ending.minScore) {
                i++; // 往后找，直到遇到比它分数低的结局
            }
            endings.add(i, ending); // 插在那个结局前面（插入排序的思路）
        }

        // ---- 事件：每个事件有几个选项，每个选项有几个结果 ----
        for (Json e : root.getList("events")) {
            Event event = new Event(e.getText("id"), e.getText("title"), e.getText("text"));
            if (events.containsKey(event.id)) {
                throw new Exception("事件 ID 重复：" + event.id);
            }
            events.put(event.id, event);

            // 有 "random" 这一项的才是随机事件
            Json random = e.fields.get("random");
            if (random != null) {
                event.weight = random.getInt("weight", 0);
                event.condStat = random.getTextOrNull("stat");
                event.condMin = random.getInt("min", event.condMin); // 没写就保持默认（不限）
                event.condMax = random.getInt("max", event.condMax);
                randomEvents.add(event);
            }

            for (Json o : e.getList("options")) {
                Option option = new Option(o.getText("text"), o.getInt("money", 0), o.getTextOrNull("performance"));
                for (Json r : o.getList("outcomes")) {
                    option.outcomes.add(readOutcome(r));
                }
                event.options.add(option);
            }
        }

        check(); // 全部读完以后再统一检查
    }

    /** 读一个结果。数值变化、推进任务、提交任务这三项都可以不写。 */
    private Outcome readOutcome(Json r) throws Exception {
        Outcome outcome = new Outcome(r.getInt("chance", 0), r.getInt("minutes", 0), r.getText("text"));
        // "stats": { "energy": -10, "stress": 5 }  → 每一项放进 HashMap
        Json stats = r.fields.get("stats");
        if (stats != null) {
            for (String key : stats.fields.keySet()) {
                outcome.stats.put(key, stats.fields.get(key).number);
            }
        }
        // "task": { "id": "T_PROJECT", "progress": 20, "quality": 8 }
        Json task = r.fields.get("task");
        if (task != null) {
            outcome.taskId = task.getText("id");
            outcome.progress = task.getInt("progress", 0);
            outcome.quality = task.getInt("quality", 0);
        }
        outcome.submitTask = r.getTextOrNull("submit");
        return outcome;
    }

    /**
     * 检查剧情有没有写错，例如日程用了一个不存在的事件 ID。
     * 在这里提前发现，比玩到一半突然崩溃好得多。
     */
    private void check() throws Exception {
        if (findTask("T_PROJECT") == null) {
            throw new Exception("缺少任务 T_PROJECT（结算加分要用）");
        }
        if (endings.size() == 0) {
            throw new Exception("至少要有一个结局");
        }
        // 任务、日程、地点里写的事件 ID 都必须存在
        for (Task t : tasks) {
            needEvent(t.eventId, "任务 " + t.name);
            if (location(t.locationId) == null) {
                throw new Exception("任务 " + t.name + " 的地点不存在：" + t.locationId);
            }
        }
        for (ScheduleEntry s : schedule) {
            needEvent(s.eventId, "日程 " + s.name);
        }
        for (Location l : locations) {
            for (String action : l.actions) {
                needEvent(action, "地点 " + l.name);
            }
        }
        // 每个事件、每个选项、每个结果
        for (Event e : events.values()) {
            if (e.options.size() == 0) {
                throw new Exception("事件 " + e.id + " 没有选项");
            }
            if (e.condStat != null && !isStat(e.condStat)) {
                throw new Exception("事件 " + e.id + " 的条件数值名写错了：" + e.condStat);
            }
            for (Option o : e.options) {
                if (o.outcomes.size() == 0) {
                    throw new Exception("事件 " + e.id + " 的选项「" + o.text + "」没有结果");
                }
                // 表现类选项按 好/一般/差 抽，所以必须正好 3 个结果
                if (o.performanceTask != null && (findTask(o.performanceTask) == null || o.outcomes.size() != 3)) {
                    throw new Exception("事件 " + e.id + " 的表现类选项要有存在的任务和正好 3 个结果");
                }
                for (Outcome r : o.outcomes) {
                    for (String key : r.stats.keySet()) {
                        if (!isStat(key)) {
                            throw new Exception("事件 " + e.id + " 里的数值名写错了：" + key);
                        }
                    }
                    if (r.taskId != null && findTask(r.taskId) == null) {
                        throw new Exception("事件 " + e.id + " 推进了不存在的任务 " + r.taskId);
                    }
                    if (r.submitTask != null && findTask(r.submitTask) == null) {
                        throw new Exception("事件 " + e.id + " 提交了不存在的任务 " + r.submitTask);
                    }
                }
            }
        }
    }

    /** 事件 ID 不存在就报错，where 说明是在哪里用到的。 */
    private void needEvent(String id, String where) throws Exception {
        if (!events.containsKey(id)) {
            throw new Exception(where + " 用到的事件不存在：" + id);
        }
    }

    /** 是不是六项数值之一（academic、stress……）。 */
    private boolean isStat(String key) {
        for (int i = 0; i < Game.STAT_KEYS.length; i++) {
            if (Game.STAT_KEYS[i].equals(key)) {
                return true;
            }
        }
        return false;
    }

    /** 按 ID 找地点，找不到返回 null。地点只有 7 个，直接遍历就够了。 */
    public Location location(String id) {
        for (Location l : locations) {
            if (l.id.equals(id)) {
                return l;
            }
        }
        return null;
    }

    /** 按 ID 找任务，找不到返回 null。 */
    public Task findTask(String id) {
        for (Task t : tasks) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return null;
    }
}
