package week7;

import java.util.ArrayList;

/**
 * Automated test; no window is opened.
 * Compile: javac -encoding UTF-8 -cp build -d build-test test\week7\SelfTest.java
 * Run:     java -cp "build;build-test" week7.SelfTest
 * It plays many random games and checks that every game finishes normally without getting stuck or throwing errors.
 */
public class SelfTest {
    private static int passed = 0;
    private static int failed = 0;
    private static int maxPerDay = 0; // most actions done in one day during random play

    public static void main(String[] args) throws Exception {
        // Test 1: the story file can be read
        Story story = Story.load();
        check("story.txt loads", story.events.size() > 0);

        // Test 2: play 200 random games; each must reach Thursday 24:00 and attend all 11 schedule entries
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

        // Test 3: play again with the same Game object; the schedule must be refilled (an earlier bug left it empty after one game)
        Game again = new Game(story);
        play(again, true);
        check("Play again on the same Game keeps the full schedule", play(again, true) == story.schedule.size());

        // Test 4: compute the overall score by formula and compare it with finalScore()
        // This game does no tasks, so Project completion is low; this checks that the bonus uses completion
        Game lazy = new Game(story);
        play(lazy, false);
        long expected = Math.round(lazy.stat("academic") * 0.4 + (100 - lazy.stat("stress")) * 0.15
                + lazy.stat("life") * 0.15 + lazy.stat("health") * 0.2
                + lazy.findTask("T_PROJECT").score() / 10.0);
        check("Project bonus follows its score", lazy.finalScore() == expected);

        // Test 5: fixed schedule events only use their first option, so the extra second options were removed
        check("Unused second options of fixed schedules are removed",
                story.events.get("E_LECTURE").options.size() == 1
                        && story.events.get("E_SWIM").options.size() == 1);

        // Test 6: with too little money, a location activity must not use up an action (it used to waste one)
        Game poor = new Game(story);
        poor.newGame(3, 3, 3, 3);
        poor.stats.put("money", 0);
        poor.moveTo("dining");
        int before6 = poor.actionsToday;
        int time6 = poor.time;
        poor.startAction("E_EAT");
        check("No money: the action and the time are not used up",
                poor.actionsToday == before6 && poor.time == time6 && poor.phase == Game.FREE);

        // Test 7: crossing midnight must not skip a whole day.
        // At Friday 23:55 with 2 actions done, a 60-minute rest should wake up at Saturday 08:00, not Sunday.
        Game night = new Game(story);
        night.newGame(3, 3, 3, 3);
        int savedRate = Game.RANDOM_RATE;
        Game.RANDOM_RATE = 0;                         // turn off random events so the test is deterministic
        night.time = 23 * 60 + 55;                    // Friday 23:55
        night.actionsToday = 2;
        night.startAction("E_REST");                  // rest for 60 minutes
        if (night.phase == Game.OPTION) {
            night.choose(0);
        }
        if (night.phase == Game.RESULT) {
            night.continueGame();
        }
        Game.RANDOM_RATE = savedRate;
        check("Crossing midnight goes to the next 08:00, not the day after",
                night.time == Game.DAY + Game.START);

        // Test 8: after the Project is submitted, random events tied to it must no longer appear
        Game done = new Game(story);
        done.newGame(3, 3, 3, 3);
        Event quota = story.events.get("E_AI_QUOTA");
        boolean allowedBefore = quota.allows(done);
        done.findTask("T_PROJECT").submitted = true;
        check("Random events tied to a submitted task stop appearing",
                allowedBefore && !quota.allows(done));

        System.out.println("Passed " + passed + ", failed " + failed);
        if (failed > 0) {
            System.exit(1); // exit with non-zero on failure so scripts can detect it
        }
    }

    /**
     * Plays one game automatically at random and returns how many schedule entries were attended.
     * If doTasks is false, no tasks are done; the player only wanders between locations.
     */
    private static int play(Game g, boolean doTasks) {
        g.newGame(3, 3, 3, 3);
        int attended = 0;
        String[] places = {"dorm", "dining", "student", "gym", "outdoor"};
        // at most 100000 steps, to avoid an endless loop if there is a bug
        for (int step = 0; step < 100000 && g.phase != Game.ENDED; step++) {
            int before = g.schedule.size(); // how much the schedule queue shrank = schedule entries attended in this step
            if (g.phase == Game.OPTION) {
                // in an event: pick a random option
                g.choose(random(g.availableOptions().size()));
            } else if (g.phase == Game.RESULT) {
                g.continueGame();
            } else if (doTasks && random(2) == 0) {
                // free time: half the time, work on a random task
                g.startTask(g.tasks.get(random(g.tasks.size())));
                maxPerDay = Math.max(maxPerDay, g.actionsToday);
            } else {
                // otherwise walk to a random location and do an activity there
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

    /** Random integer from 0 to n-1. */
    private static int random(int n) {
        return (int) (Math.random() * n);
    }

    /** Prints the result of one check and counts it. */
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
