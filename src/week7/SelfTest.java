package week7;

import java.util.ArrayList;

/** 不开窗口的自动测试：随机玩很多局，检查游戏能正常走完。运行：java -cp build week7.SelfTest */
public class SelfTest {
    private static int passed = 0, failed = 0;

    public static void main(String[] args) throws Exception {
        Story story = Story.load();
        check("story.json 读取成功", story.events.size() > 0);

        boolean allOk = true;
        for (int i = 0; i < 200; i++) {
            Game g = new Game(story);
            int lectures = play(g, true);
            if (g.phase != Game.ENDED || g.time != Game.END || lectures != 4) {
                allOk = false;
            }
        }
        check("200 局都能玩到周四 24:00，并且上了 4 次 CS201 课", allOk);

        Game again = new Game(story);
        play(again, true);
        check("同一个游戏再来一局，日程仍然完整", play(again, true) == 4);

        Game lazy = new Game(story);
        play(lazy, false);
        long expected = Math.round(lazy.stat("academic") * 0.4 + (100 - lazy.stat("stress")) * 0.15
                + lazy.stat("life") * 0.15 + lazy.stat("health") * 0.2
                + lazy.findTask("T_PROJECT").score() / 10.0);
        check("Project 加分按完成度计算", lazy.finalScore() == expected);

        Json broken = Json.parse("{\"tasks\":[],\"locations\":[],\"schedule\":[],\"endings\":[],\"events\":[]}");
        boolean caught = false;
        try {
            new Story(broken);
        } catch (Exception e) {
            caught = true;
        }
        check("剧情写错（缺少 T_PROJECT）时会报错", caught);

        System.out.println("通过 " + passed + " 项，失败 " + failed + " 项");
        if (failed > 0) {
            System.exit(1);
        }
    }

    /** 随机地自动玩一局，返回上了几次 CS201 课。doTasks 为 false 时完全不做任务。 */
    private static int play(Game g, boolean doTasks) {
        g.newGame(3, 3, 3, 3);
        int lectures = 0;
        String[] places = {"dorm", "dining", "student", "gym", "outdoor"};
        for (int step = 0; step < 100000 && g.phase != Game.ENDED; step++) {
            if (g.phase == Game.OPTION) {
                if (g.current.id.equals("E_LECTURE")) {
                    lectures++;
                }
                g.choose(random(g.availableOptions().size()));
            } else if (g.phase == Game.RESULT) {
                g.continueGame();
            } else if (doTasks && random(2) == 0) {
                g.startTask(g.tasks.get(random(g.tasks.size())));
            } else {
                g.moveTo(places[random(places.length)]);
                if (g.phase == Game.FREE) {
                    ArrayList<String> actions = g.story.location(g.location).actions;
                    g.startAction(actions.get(random(actions.size())));
                }
            }
        }
        return lectures;
    }

    private static int random(int n) {
        return (int) (Math.random() * n);
    }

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
