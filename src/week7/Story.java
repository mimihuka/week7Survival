package week7;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Scanner;

/**
 * 游戏的全部剧情内容：任务、地点、日程、结局和事件。
 * 内容写在 resources/story.txt 里（可以用 editor/story-editor.html 编辑），
 * 每行一条记录，字段之间用 | 隔开，空的字段写 -，例如：
 *   SCHEDULE | 4 | 13:15 | CS201 Lecture | E_LECTURE
 * 这个类用 Scanner 一行一行读，看第一个字段是什么类型，就创建对应的对象。
 */
public class Story {
    public ArrayList<Task> tasks = new ArrayList<Task>();
    public ArrayList<Location> locations = new ArrayList<Location>();
    public ArrayList<ScheduleEntry> schedule = new ArrayList<ScheduleEntry>();
    public ArrayList<Event> randomEvents = new ArrayList<Event>();   // 所有随机事件，抽随机事件时用
    // 所有事件，按 ID 查找。用 HashMap 是因为游戏里经常要“根据 ID 找事件”，不用每次遍历整个列表
    public HashMap<String, Event> events = new HashMap<String, Event>();
    // 结局用三个列表存，同一个下标是同一个结局。文件里按最低分从高到低写
    public ArrayList<Integer> endingScores = new ArrayList<Integer>();
    public ArrayList<String> endingTitles = new ArrayList<String>();
    public ArrayList<String> endingTexts = new ArrayList<String>();

    /** 读取 story.txt。打包成 JAR 后文件在 JAR 里面，在 IDE 里运行时在 resources 文件夹里，两种都要支持。 */
    public static Story load() throws Exception {
        InputStream stream = Story.class.getResourceAsStream("/story.txt"); // 先在 JAR / classpath 里找
        if (stream != null) {
            return new Story(new Scanner(stream, "UTF-8"));
        }
        return new Story(new Scanner(new File("resources/story.txt"), "UTF-8")); // 再读项目文件夹里的
    }

    public Story(Scanner in) {
        Event event = null;   // 最近读到的事件：后面的 RANDOM 和 OPTION 都属于它
        Option option = null; // 最近读到的选项：后面的 OUTCOME 都属于它
        while (in.hasNextLine()) {
            String line = in.nextLine().trim();
            if (line.length() == 0 || line.startsWith("#")) {
                continue; // 跳过空行和注释
            }
            // 按 | 切开。split 的参数是正则表达式，| 在正则里有特殊意思，所以要写成 \\|
            String[] f = line.split("\\|");
            for (int i = 0; i < f.length; i++) {
                f[i] = f[i].trim(); // 去掉每个字段两边的空格
            }

            if (f[0].equals("TASK")) {
                // TASK | ID | 名称 | 事件 | 地点 | 能力
                tasks.add(new Task(f[1], f[2], f[3], f[4], f[5]));
            } else if (f[0].equals("LOCATION")) {
                // LOCATION | ID | 名称 | x | y | 宽 | 高 | 能做的事（用逗号隔开）
                Location l = new Location(f[1], f[2], toInt(f[3]), toInt(f[4]), toInt(f[5]), toInt(f[6]));
                if (!f[7].equals("-")) {
                    String[] actions = f[7].split(",");
                    for (int i = 0; i < actions.length; i++) {
                        l.actions.add(actions[i].trim());
                    }
                }
                locations.add(l);
            } else if (f[0].equals("SCHEDULE")) {
                // SCHEDULE | 第几天 | 时间 | 名称 | 事件
                schedule.add(new ScheduleEntry(toInt(f[1]), f[2], f[3], f[4]));
            } else if (f[0].equals("ENDING")) {
                // ENDING | 最低分 | 标题 | 文字
                endingScores.add(toInt(f[1]));
                endingTitles.add(f[2]);
                endingTexts.add(f[3]);
            } else if (f[0].equals("EVENT")) {
                // EVENT | ID | 标题 | 开场文字
                event = new Event(f[1], f[2], f[3]);
                events.put(event.id, event);
            } else if (f[0].equals("RANDOM")) {
                // RANDOM | 权重 | 条件数值 | 最小值 | 最大值 | 任务条件（没有的写 -）
                event.weight = toInt(f[1]);
                if (!f[2].equals("-")) {
                    event.condStat = f[2];
                }
                if (!f[3].equals("-")) {
                    event.condMin = toInt(f[3]);
                }
                if (!f[4].equals("-")) {
                    event.condMax = toInt(f[4]);
                }
                if (f.length > 5 && !f[5].equals("-")) {
                    event.condTask = f[5];
                }
                randomEvents.add(event);
            } else if (f[0].equals("OPTION")) {
                // OPTION | 按钮文字 | 需要的钱 | 表现类任务（不是就写 -）
                String performance = null;
                if (!f[3].equals("-")) {
                    performance = f[3];
                }
                option = new Option(f[1], toInt(f[2]), performance);
                event.options.add(option);
            } else if (f[0].equals("OUTCOME")) {
                option.outcomes.add(readOutcome(f));
            }
        }
        in.close();
    }

    /** OUTCOME | 概率 | 分钟 | 文字 | 数值变化 | 推进任务 | 提交任务 */
    private Outcome readOutcome(String[] f) {
        Outcome o = new Outcome(toInt(f[1]), toInt(f[2]), f[3]);
        // 数值变化写成 "energy=-10 stress=5"：先按空格切成几项，每项再按 = 切成名字和数字
        if (!f[4].equals("-")) {
            String[] changes = f[4].split(" ");
            for (int i = 0; i < changes.length; i++) {
                String[] pair = changes[i].split("=");
                o.stats.put(pair[0], toInt(pair[1]));
            }
        }
        // 推进任务写成 "T_PROJECT 20 8"：任务 ID、进度、质量
        if (!f[5].equals("-")) {
            String[] t = f[5].split(" ");
            o.taskId = t[0];
            o.progress = toInt(t[1]);
            o.quality = toInt(t[2]);
        }
        if (!f[6].equals("-")) {
            o.submitTask = f[6];
        }
        return o;
    }

    private static int toInt(String s) {
        return Integer.parseInt(s.trim());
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
}
