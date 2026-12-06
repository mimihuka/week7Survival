package week7.test;

import week7.content.Content;
import week7.engine.GameEngine;
import week7.model.Attributes;
import week7.model.GameEvent;
import week7.model.Option;

import java.util.Random;

/** 不开窗口的自动测试：随机玩很多局，检查能正常结束、可复现、再来一局正常。 */
public class SelfTest {
    private static int passed, failed;

    public static void main(String[] args) {
        Attributes over = new Attributes();
        for (String k : Attributes.KEYS) over.set(k, 5);
        check("属性超预算无效", !over.isValid());
        check("默认属性有效", new Attributes().isValid());

        for (long seed = 1; seed <= 200; seed++) {
            GameEngine g = new GameEngine();
            int lectures = play(g, seed, true);
            if (g.getPhase() != GameEngine.ENDED || g.getState().time != GameEngine.END || lectures != 4) {
                check("第 " + seed + " 局正常结束并上了 4 次课", false);
            }
        }
        check("200 局都能跑完", failed == 0);

        GameEngine a = new GameEngine(), b = new GameEngine();
        play(a, 42, true);
        play(b, 42, true);
        check("同一种子结果相同", a.finalScore() == b.finalScore());

        GameEngine again = new GameEngine();
        play(again, 7, true);
        check("同一个引擎再来一局仍有固定日程", play(again, 8, true) == 4);

        GameEngine lazy = new GameEngine();
        play(lazy, 3, false);
        week7.model.GameState s = lazy.getState();
        long expected = Math.round(s.stats.get("academic") * 0.4 + (100 - s.stats.get("stress")) * 0.15
                + s.stats.get("life") * 0.15 + s.stats.get("health") * 0.2
                + s.tasks.get(Content.PROJECT).score() / 10.0);
        check("Project 加分按完成度计算", lazy.finalScore() == expected);

        System.out.println("通过 " + passed + " 项，失败 " + failed + " 项");
        if (failed > 0) System.exit(1);
    }

    /** 随机自动玩一局，返回上了几次 CS201 课。 */
    private static int play(GameEngine g, long seed, boolean doTasks) {
        Random r = new Random(seed);
        g.newGame(new Attributes(), seed);
        int lectures = 0;
        for (int step = 0; step < 100000 && g.getPhase() != GameEngine.ENDED; step++) {
            if (g.getPhase() == GameEngine.OPTION) {
                GameEvent e = g.getCurrentEvent();
                if (e.id.equals("E_LECTURE")) lectures++;
                g.choose(r.nextInt(g.availableOptions().size()));
            } else if (g.getPhase() == GameEngine.RESULT) {
                g.continueGame();
            } else if (doTasks && r.nextBoolean()) {
                g.startTask(Content.tasks().get(r.nextInt(Content.tasks().size())).id);
            } else {
                String[] places = {"dorm", "dining", "student", "gym", "outdoor"};
                g.moveTo(places[r.nextInt(places.length)]);
                if (g.getPhase() == GameEngine.FREE) {
                    String[] actions = Content.location(g.getState().location).actions;
                    g.startAction(actions[r.nextInt(actions.length)]);
                }
            }
        }
        return lectures;
    }

    private static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "[PASS] " : "[FAIL] ") + name);
    }
}
