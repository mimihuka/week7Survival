package week7;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Scanner;

/**
 * 剧情内容：从 story.json 读进来（可以用 editor/story-editor.html 编辑）。
 * 读完以后检查所有 ID 都能找到，写错了就抛出异常，告诉你是哪一项。
 */
public class Story {
    public ArrayList<Task> tasks = new ArrayList<Task>();
    public ArrayList<Location> locations = new ArrayList<Location>();
    public ArrayList<ScheduleEntry> schedule = new ArrayList<ScheduleEntry>();
    public ArrayList<Ending> endings = new ArrayList<Ending>();             // 按分数从高到低
    public ArrayList<Event> randomEvents = new ArrayList<Event>();
    public HashMap<String, Event> events = new HashMap<String, Event>();    // 事件 ID -> 事件

    /** 先从 JAR 里找 story.json，找不到再读项目文件夹里的 resources/story.json。 */
    public static Story load() throws Exception {
        Scanner in;
        InputStream stream = Story.class.getResourceAsStream("/story.json");
        if (stream != null) {
            in = new Scanner(stream, "UTF-8");
        } else {
            in = new Scanner(new File("resources/story.json"), "UTF-8");
        }
        String text = "";
        while (in.hasNextLine()) {
            text += in.nextLine() + "\n";
        }
        in.close();
        try {
            return new Story(Json.parse(text));
        } catch (Exception e) {
            throw new Exception("story.json " + e.getMessage());
        }
    }

    public Story(Json root) throws Exception {
        for (Json t : root.getList("tasks")) {
            tasks.add(new Task(t.getText("id"), t.getText("name"), t.getText("event"),
                    t.getText("location"), t.getText("ability")));
        }
        for (Json l : root.getList("locations")) {
            Location location = new Location(l.getText("id"), l.getText("name"), l.getInt("x", 0),
                    l.getInt("y", 0), l.getInt("w", 100), l.getInt("h", 100));
            for (Json a : l.getList("actions")) {
                location.actions.add(a.text);
            }
            locations.add(location);
        }
        for (Json s : root.getList("schedule")) {
            schedule.add(new ScheduleEntry(s.getInt("day", 1), s.getText("time"), s.getText("name"), s.getText("event")));
        }
        for (Json e : root.getList("endings")) {
            addEnding(new Ending(e.getInt("minScore", 0), e.getText("title"), e.getText("text")));
        }
        for (Json e : root.getList("events")) {
            Event event = new Event(e.getText("id"), e.getText("title"), e.getText("text"));
            if (events.containsKey(event.id)) {
                throw new Exception("事件 ID 重复：" + event.id);
            }
            events.put(event.id, event);
            Json random = e.fields.get("random");
            if (random != null) {
                event.weight = random.getInt("weight", 0);
                event.condStat = random.getTextOrNull("stat");
                event.condMin = random.getInt("min", event.condMin);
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
        check();
    }

    private Outcome readOutcome(Json r) throws Exception {
        Outcome o = new Outcome(r.getInt("chance", 0), r.getInt("minutes", 0), r.getText("text"));
        Json stats = r.fields.get("stats");
        if (stats != null) {
            for (String key : stats.fields.keySet()) {
                o.stats.put(key, stats.fields.get(key).number);
            }
        }
        Json task = r.fields.get("task");
        if (task != null) {
            o.taskId = task.getText("id");
            o.progress = task.getInt("progress", 0);
            o.quality = task.getInt("quality", 0);
        }
        o.submitTask = r.getTextOrNull("submit");
        return o;
    }

    /** 插入排序：保持结局按 minScore 从高到低。 */
    private void addEnding(Ending ending) {
        int i = 0;
        while (i < endings.size() && endings.get(i).minScore >= ending.minScore) {
            i++;
        }
        endings.add(i, ending);
    }

    /** 检查所有引用都存在。 */
    private void check() throws Exception {
        if (findTask("T_PROJECT") == null) {
            throw new Exception("缺少任务 T_PROJECT（结算加分要用）");
        }
        if (endings.size() == 0) {
            throw new Exception("至少要有一个 ENDING");
        }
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
            for (String a : l.actions) {
                needEvent(a, "地点 " + l.name);
            }
        }
        for (Event e : events.values()) {
            if (e.options.size() == 0) {
                throw new Exception("事件 " + e.id + " 没有 OPTION");
            }
            if (e.condStat != null) {
                needStat(e.condStat, e.id);
            }
            for (Option o : e.options) {
                if (o.outcomes.size() == 0) {
                    throw new Exception("事件 " + e.id + " 的选项「" + o.text + "」没有 OUTCOME");
                }
                if (o.performanceTask != null && (findTask(o.performanceTask) == null || o.outcomes.size() != 3)) {
                    throw new Exception("事件 " + e.id + " 的表现类选项要有存在的任务和正好 3 个 OUTCOME");
                }
                for (Outcome r : o.outcomes) {
                    for (String key : r.stats.keySet()) {
                        needStat(key, e.id);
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

    private void needEvent(String id, String where) throws Exception {
        if (!events.containsKey(id)) {
            throw new Exception(where + " 用到的事件不存在：" + id);
        }
    }

    private void needStat(String key, String eventId) throws Exception {
        for (int i = 0; i < Game.STAT_KEYS.length; i++) {
            if (Game.STAT_KEYS[i].equals(key)) {
                return;
            }
        }
        throw new Exception("事件 " + eventId + " 里的数值名写错了：" + key);
    }

    public Location location(String id) {
        for (Location l : locations) {
            if (l.id.equals(id)) {
                return l;
            }
        }
        return null;
    }

    public Task findTask(String id) {
        for (Task t : tasks) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return null;
    }
}
