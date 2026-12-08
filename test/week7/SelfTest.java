package week7;

import java.util.ArrayList;

/**
 * 自动测试，不打开窗口。
 * 编译：javac -encoding UTF-8 -cp build -d build-test test\week7\SelfTest.java
 * 运行：java -cp "build;build-test" week7.SelfTest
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

        // 测试 5：固定日程只会用第一个选项，所以多余的第二选项已经删掉
        check("Unused second options of fixed schedules are removed",
                story.events.get("E_LECTURE").options.size() == 1
                        && story.events.get("E_SWIM").options.size() == 1);

        // 测试 6：钱不够时，地点活动不应该消耗行动次数（以前会白白扣掉一次）
        Game poor = new Game(story);
        poor.newGame(3, 3, 3, 3);
        poor.stats.put("money", 0);
        poor.moveTo("dining");
        int before6 = poor.actionsToday;
        int time6 = poor.time;
        poor.startAction("E_EAT");
        check("No money: the action and the time are not used up",
                poor.actionsToday == before6 && poor.time == time6 && poor.phase == Game.FREE);

        // 测试 7：跨过午夜不应该跳掉一整天。
        // 周五 23:55 已经做了 2 件事，再做 60 分钟的休息，醒来应该是周六 08:00，不是周日。
        Game night = new Game(story);
        night.newGame(3, 3, 3, 3);
        int savedRate = Game.RANDOM_RATE;
        Game.RANDOM_RATE = 0;                         // 先关掉随机事件，测试才稳定
        night.time = 23 * 60 + 55;                    // 周五 23:55
        night.actionsToday = 2;
        night.startAction("E_REST");                  // 休息 60 分钟
        if (night.phase == Game.OPTION) {
            night.choose(0);
        }
        if (night.phase == Game.RESULT) {
            night.continueGame();
        }
        Game.RANDOM_RATE = savedRate;
        check("Crossing midnight goes to the next 08:00, not the day after",
                night.time == Game.DAY + Game.START);

        // 测试 8：Project 交掉之后，和它绑定的随机事件不应该再出现
        Game done = new Game(story);
        done.newGame(3, 3, 3, 3);
        Event quota = story.events.get("E_AI_QUOTA");
        boolean allowedBefore = quota.allows(done);
        done.findTask("T_PROJECT").submitted = true;
        check("Random events tied to a submitted task stop appearing",
                allowedBefore && !quota.allows(done));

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
