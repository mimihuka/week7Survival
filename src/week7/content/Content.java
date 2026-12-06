package week7.content;

import week7.model.Ending;
import week7.model.GameEvent;
import week7.model.Location;
import week7.model.Option;
import week7.model.Outcome;
import week7.model.ScheduleEntry;
import week7.model.Stats;
import week7.model.Task;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 所有剧情内容都写在 resources/story.json 里（可以用 editor/story-editor.html 编辑），这里负责读取和检查。
 * 任务和日程每次调用都返回新对象，所以每局都是全新的。
 */
@SuppressWarnings("unchecked")
public class Content {
    /** 结算时计算加分的任务，story.json 里必须有它。 */
    public static final String PROJECT = "T_PROJECT";

    private static final Map<String, Object> STORY = load();
    private static final Map<String, GameEvent> EVENTS = new LinkedHashMap<String, GameEvent>();
    private static final List<GameEvent> RANDOM = new ArrayList<GameEvent>();

    static {
        for (Map<String, Object> e : list(STORY, "events")) {
            GameEvent event = new GameEvent(str(e, "id"), str(e, "title"), str(e, "text"));
            for (Map<String, Object> o : list(e, "options")) event.options.add(option(o));
            Map<String, Object> random = (Map<String, Object>) e.get("random");
            if (random != null) {
                event.weight = num(random, "weight", 0);
                event.ruleStat = (String) random.get("stat");
                event.ruleMin = num(random, "min", Integer.MIN_VALUE);
                event.ruleMax = num(random, "max", Integer.MAX_VALUE);
                RANDOM.add(event);
            }
            if (EVENTS.put(event.id, event) != null) throw bad("事件 ID 重复：" + event.id);
        }
        validate();
    }

    private static Option option(Map<String, Object> o) {
        Option option = new Option(str(o, "text"));
        option.minMoney = num(o, "money", 0);
        option.performanceTask = (String) o.get("performance");
        for (Map<String, Object> r : list(o, "outcomes")) {
            Outcome outcome = new Outcome(num(r, "chance", 0), str(r, "text"), num(r, "minutes", 0));
            Map<String, Object> stats = (Map<String, Object>) r.get("stats");
            if (stats != null) {
                for (Map.Entry<String, Object> s : stats.entrySet()) outcome.stat(s.getKey(), (Integer) s.getValue());
            }
            Map<String, Object> task = (Map<String, Object>) r.get("task");
            if (task != null) outcome.task(str(task, "id"), num(task, "progress", 0), num(task, "quality", 0));
            outcome.submitTask = (String) r.get("submit");
            option.add(outcome);
        }
        return option;
    }

    /** 检查所有引用都存在，写错时启动就报出具体是哪一项。 */
    private static void validate() {
        List<String> taskIds = new ArrayList<String>();
        for (Task t : tasks()) {
            taskIds.add(t.id);
            event(t.eventId);
            location(t.locationId);
        }
        if (!taskIds.contains(PROJECT)) throw bad("缺少任务 " + PROJECT);
        for (ScheduleEntry s : schedule()) event(s.eventId);
        for (Location l : locations()) for (String a : l.actions) event(a);
        for (GameEvent e : EVENTS.values()) {
            if (e.options.isEmpty()) throw bad("事件 " + e.id + " 没有选项");
            if (e.ruleStat != null) new Stats().get(e.ruleStat);
            for (Option o : e.options) {
                if (o.outcomes.isEmpty()) throw bad("事件 " + e.id + " 的选项「" + o.text + "」没有结果");
                if (o.performanceTask != null && (!taskIds.contains(o.performanceTask) || o.outcomes.size() != 3)) {
                    throw bad("事件 " + e.id + " 的表现类选项需要一个存在的任务和正好 3 个结果（好/中/差）");
                }
                for (Outcome r : o.outcomes) {
                    for (String k : r.stats.keySet()) new Stats().get(k);
                    if (r.taskId != null && !taskIds.contains(r.taskId)) throw bad("事件 " + e.id + " 引用了不存在的任务 " + r.taskId);
                    if (r.submitTask != null && !taskIds.contains(r.submitTask)) throw bad("事件 " + e.id + " 提交了不存在的任务 " + r.submitTask);
                }
            }
        }
        if (endings().isEmpty()) throw bad("至少要有一个结局");
    }

    public static GameEvent event(String id) {
        GameEvent e = EVENTS.get(id);
        if (e == null) throw bad("未知事件: " + id);
        return e;
    }

    public static List<GameEvent> randomEvents() {
        return RANDOM;
    }

    public static List<Task> tasks() {
        List<Task> list = new ArrayList<Task>();
        for (Map<String, Object> t : list(STORY, "tasks")) {
            list.add(new Task(str(t, "id"), str(t, "name"), str(t, "event"), str(t, "location"), str(t, "ability")));
        }
        return list;
    }

    /** 第 1 天是 12/04 周五，第 4 天是周一，第 7 天是周四。time 写成 "13:15"。 */
    public static List<ScheduleEntry> schedule() {
        List<ScheduleEntry> list = new ArrayList<ScheduleEntry>();
        for (Map<String, Object> s : list(STORY, "schedule")) {
            String[] hm = str(s, "time").split(":");
            list.add(new ScheduleEntry(num(s, "day", 1), Integer.parseInt(hm[0].trim()),
                    Integer.parseInt(hm[1].trim()), str(s, "name"), str(s, "event")));
        }
        return list;
    }

    /** 坐标按 1000 x 680 的地图来写，界面按窗口大小缩放。 */
    public static List<Location> locations() {
        List<Location> list = new ArrayList<Location>();
        for (Map<String, Object> l : list(STORY, "locations")) {
            List<Object> actions = (List<Object>) l.get("actions");
            list.add(new Location(str(l, "id"), str(l, "name"), num(l, "x", 0), num(l, "y", 0),
                    num(l, "w", 100), num(l, "h", 100), actions.toArray(new String[0])));
        }
        return list;
    }

    public static Location location(String id) {
        for (Location l : locations()) {
            if (l.id.equals(id)) return l;
        }
        throw bad("未知地点: " + id);
    }

    /** 按 minScore 从高到低排好的结局。 */
    public static List<Ending> endings() {
        List<Ending> list = new ArrayList<Ending>();
        for (Map<String, Object> e : list(STORY, "endings")) {
            list.add(new Ending(num(e, "minScore", 0), str(e, "title"), str(e, "text")));
        }
        java.util.Collections.sort(list, new java.util.Comparator<Ending>() {
            public int compare(Ending a, Ending b) { return b.minScore - a.minScore; }
        });
        return list;
    }

    // ---------------- 读取文件的小工具 ----------------

    /** 先从 JAR/classpath 读 /story.json，没有就读项目文件夹里的 resources/story.json。 */
    private static Map<String, Object> load() {
        try {
            InputStream in = Content.class.getResourceAsStream("/story.json");
            if (in == null) in = new FileInputStream(new File("resources/story.json"));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            in.close();
            return (Map<String, Object>) Json.parse(out.toString("UTF-8"));
        } catch (java.io.IOException e) {
            throw bad("找不到 story.json：" + e.getMessage());
        }
    }

    private static List<Map<String, Object>> list(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (!(v instanceof List)) throw bad("缺少列表 \"" + key + "\"");
        return (List<Map<String, Object>>) v;
    }

    private static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (!(v instanceof String)) throw bad("缺少文字字段 \"" + key + "\"：" + m);
        return (String) v;
    }

    private static int num(Map<String, Object> m, String key, int fallback) {
        Object v = m.get(key);
        return v instanceof Integer ? (Integer) v : fallback;
    }

    private static RuntimeException bad(String message) {
        return new IllegalStateException("story.json 有问题：" + message);
    }
}
