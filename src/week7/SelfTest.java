package week7;

import java.util.ArrayList;

/**
 * 自动测试，不打开窗口。运行：java -cp build week7.SelfTest
 * 做法是让电脑随机乱玩很多局，检查游戏每次都能正常走完，没有卡住或报错。
 */
public class SelfTest {
    private static int passed = 0;
    private static int failed = 0;
    private static int maxPerDay = 0; // 随机玩的时候，一天里最多做了几件事

    public static void main(String[] args) throws Exception {
        // 测试 1：剧情文件能读
        Story story = Story.load();
        check("story.txt loads", story.events.size() > 0);

        // 测试 2：随机玩 200 局，每局都要走到周四 24:00，并且 11 个日程都参加了
        boolean allOk = true;
        for (int i = 0; i < 200; i++) {
            Game g = new Game(story);
            int attended = play(g, true);
            if (g.phase != Game.ENDED || g.time != Game.END || attended != story.schedule.size()) {
                allOk = false;
            }
        }
        check("200 games all reach Thu 24:00 and attend every scheduled event", allOk);
        check("Never more than 3 things in one day", maxPerDay <= Game.ACTIONS_PER_DAY);

        // 测试 3：同一个 Game 对象再玩一局，日程要重新装满（以前出过上一局把日程用光的 bug）
        Game again = new Game(story);
        play(again, true);
        check("Play again on the same Game keeps the full schedule", play(again, true) == story.schedule.size());

        // 测试 4：用公式自己算一遍综合分，看和 finalScore() 一样不一样
        // 这局完全不做任务，所以 Project 的完成度很低，用来检查加分是按完成度算的
        Game lazy = new Game(story);
        play(lazy, false);
        long expected = Math.round(lazy.stat("academic") * 0.4 + (100 - lazy.stat("stress")) * 0.15
                + lazy.stat("life") * 0.15 + lazy.stat("health") * 0.2
                + lazy.findTask("T_PROJECT").score() / 10.0);
        check("Project bonus follows its score", lazy.finalScore() == expected);

        System.out.println("Passed " + passed + ", failed " + failed);
        if (failed > 0) {
            System.exit(1); // 有失败时返回非 0，方便脚本判断
        }
    }

    /**
     * 随机地自动玩一局，返回参加了几个日程。
     * doTasks 为 false 时完全不做任务，只在几个地点之间乱走。
     */
    private static int play(Game g, boolean doTasks) {
        g.newGame(3, 3, 3, 3);
        int attended = 0;
        String[] places = {"dorm", "dining", "student", "gym", "outdoor"};
        // 最多走 100000 步，防止万一有 bug 时死循环
        for (int step = 0; step < 100000 && g.phase != Game.ENDED; step++) {
            int before = g.schedule.size(); // 日程队列少了几个，就是这一步自动参加了几个日程
            if (g.phase == Game.OPTION) {
                // 在事件里：随便选一个选项
                g.choose(random(g.availableOptions().size()));
            } else if (g.phase == Game.RESULT) {
                g.continueGame();
            } else if (doTasks && random(2) == 0) {
                // 自由时间，一半概率随便做一个任务
                g.startTask(g.tasks.get(random(g.tasks.size())));
                maxPerDay = Math.max(maxPerDay, g.actionsToday);
            } else {
                // 否则随便走到一个地点，做那里的一件事
                g.moveTo(places[random(places.length)]);
                if (g.phase == Game.FREE) {
                    ArrayList<String> actions = g.story.location(g.location).actions;
                    g.startAction(actions.get(random(actions.size())));
                    maxPerDay = Math.max(maxPerDay, g.actionsToday);
                }
            }
            attended += before - g.schedule.size();
        }
        return attended;
    }

    /** 0 到 n-1 的随机整数。 */
    private static int random(int n) {
        return (int) (Math.random() * n);
    }

    /** 打印一项测试的结果并计数。 */
    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }
}
