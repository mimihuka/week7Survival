package week7;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.PriorityQueue;

/**
 * One game: the player's stats, tasks, time and schedule, plus all game rules.
 * This class has no UI code; the UI (MainFrame) only calls methods here and displays the results.
 *
 * The game is always in one of these four states (phase):
 *   FREE   free time: the player can move, work on tasks or do location actions
 *   OPTION inside an event, waiting for the player to choose an option
 *   RESULT option chosen, showing the result, waiting for the player to click "Continue"
 *   ENDED  Thursday 24:00 reached, the game is over
 * The usual order is FREE -> OPTION -> RESULT -> (schedule / random event / FREE) ... -> ENDED
 */
public class Game {
    // ---- Constants ----
    public static final int FREE = 0, OPTION = 1, RESULT = 2, ENDED = 3;
    public static final int DAY = 1440;              // a day has 1440 minutes
    public static final int START = 8 * 60;          // start time: day 1 (Friday) 08:00
    public static final int END = 7 * DAY;           // end time: day 7 (Thursday) 24:00
    public static final int TRAVEL_MINUTES = 10;     // walking to another location takes 10 minutes
    // After each action there is a 20% chance of a random event. Tests set it to 0 temporarily, so it is not final
    public static int RANDOM_RATE = 20;
    public static final int BUDGET = 14;             // the four starting attributes may add up to at most 14 points
    public static final int ACTIONS_PER_DAY = 3;     // at most 3 own actions per day (tasks or location activities)
    public static final String[] STAT_KEYS = {"academic", "stress", "energy", "life", "health", "money"};
    public static final String[] STAT_NAMES = {"Academic", "Stress", "Energy", "Life", "Health", "Money"};
    public static final String[] DAY_NAMES = {"Fri 12/04", "Sat 12/05", "Sun 12/06",
            "Mon 12/07", "Tue 12/08", "Wed 12/09", "Thu 12/10"};

    public Story story; // story content (read-only)

    // ---- Player ----
    public String playerName = "Student"; // player's name, entered in a dialog at the start
    public int stem, humanities, resilience;  // attributes assigned at the start: STEM, humanities, resilience, each 1-5
    public HashMap<String, Integer> stats = new HashMap<String, Integer>(); // the six stats, e.g. "energy" -> 80
    public ArrayList<Task> tasks = new ArrayList<Task>();      // the three tasks of this game
    public ArrayDeque<String> log = new ArrayDeque<String>();   // log used as a stack: the newest entry is on top
    public int time;          // current time (minutes since Friday 00:00)
    public String location;   // current location

    // ---- Game progress ----
    // Fixed schedule entries that have not happened yet. PriorityQueue keeps the earliest first, so peek() shows the next one
    public PriorityQueue<ScheduleEntry> schedule = new PriorityQueue<ScheduleEntry>();
    public int phase = ENDED;  // current state, see the description above
    public Event current;      // event in progress (null during free time)
    public String title = "";  // title of the text box on the right
    public String text = "";   // content of the text box on the right
    public int actionsToday;   // actions done today; walking, schedule and random events do not count

    public Game(Story story) {
        this.story = story;
    }

    /** Starts a new game. Everything is reset, so "Play again" keeps no data from the previous game. */
    public void newGame(int stem, int humanities, int resilience, int wealth) {
        this.stem = stem;
        this.humanities = humanities;
        this.resilience = resilience;
        // The fourth parameter, wealth (family finances), only sets the starting money and is not stored afterwards

        // the six starting stats; money depends on family finances
        stats.clear();
        stats.put("academic", 60);
        stats.put("stress", 30);
        stats.put("energy", 80);
        stats.put("life", 50);
        stats.put("health", 80);
        stats.put("money", 50 + 50 * wealth);

        // Tasks are copied into new objects instead of using the ones in story, otherwise progress from the last game would remain
        actionsToday = 0;
        tasks.clear();
        for (Task t : story.tasks) {
            tasks.add(new Task(t.id, t.name, t.eventId, t.locationId, t.ability));
        }

        log.clear();
        schedule.clear();
        schedule.addAll(story.schedule); // put all fixed schedule entries into the priority queue
        time = START;
        location = "dorm";
        addLog("Week 7 begins for " + playerName + ".");
        next(false); // decide what happens first (usually free time)
    }

    // ================= Player actions (called by the UI buttons) =================

    /** Walks to another location, taking 10 minutes. */
    public void moveTo(String locationId) {
        // can only move during free time; no need to move if already here
        if (phase != FREE || locationId.equals(location)) {
            return;
        }
        location = locationId;
        // add 10 minutes, but not past the next schedule time (stop when it is due)
        time = Math.min(time + TRAVEL_MINUTES, nextBoundary());
        addLog(clock() + " Walked to " + story.location(locationId).name);
        next(false); // a schedule entry may become due while walking
    }

    /** Works on a task: first walks to the task's location, then opens its "work on task" event. */
    public void startTask(Task task) {
        if (phase != FREE || !task.canWork()) {
            return;
        }
        moveTo(task.locationId);
        // walking may be interrupted by the schedule, so only start if it is still free time
        if (phase == FREE) {
            startActivity(story.events.get(task.eventId), task.name);
        }
    }

    /** Does an activity at the current location (eating, exercising, ...). */
    public void startAction(String eventId) {
        if (phase == FREE) {
            startActivity(story.events.get(eventId), null);
        }
    }

    /**
     * Common steps for starting an action: first check that the event has at least one affordable option,
     * then use up one action and open the event.
     * If money is short, nothing happens (no action used, no time passes), so the player does not waste one of the three daily actions.
     */
    private void startActivity(Event event, String name) {
        if (event == null || event.options.isEmpty()) {
            return;
        }
        if (!hasAffordableOption(event)) {
            addLog(clock() + " Not enough money for: " + event.title);
            return;
        }
        actionsToday++; // counts as one of today's actions
        open(event, name);
    }

    /** Whether this event has at least one option the player can afford now. */
    private boolean hasAffordableOption(Event event) {
        for (Option o : event.options) {
            if (stat("money") >= o.money) {
                return true;
            }
        }
        return false;
    }

    /** Chooses option number index (counting only affordable options). */
    public void choose(int index) {
        ArrayList<Option> options = availableOptions();
        if (phase != OPTION || index < 0 || index >= options.size()) {
            return;
        }
        Option option = options.get(index);
        resolveOption(option);
    }

    /**
     * Resolves an option: a performance option draws its result by task completion, a normal option by chance.
     * Both the player's choice (choose) and automatic schedule attendance (attend) go through here, so the rules are written once.
     */
    private void resolveOption(Option option) {
        if (option.performanceTask != null) {
            settle(pickByPerformance(option));
        } else {
            settle(pickByChance(option));
        }
    }

    /** Called when the player clicks "Continue" after reading the result. */
    public void continueGame() {
        if (phase == RESULT) {
            next(true); // true: a random event may happen now
        }
    }

    // ================= Internal game flow =================

    /**
     * Decides what happens next, checking in this order:
     *   1. Time reached Thursday 24:00 -> end
     *   2. A schedule entry is due -> attend it automatically, no choice needed
     *   3. 20% chance -> draw a random event
     *   4. Today's 3 actions are used up -> sleep until the next day (endDay)
     *   5. Otherwise -> free time
     */
    private void next(boolean allowRandom) {
        if (time >= END) {
            finish();
            return;
        }
        ScheduleEntry due = schedule.peek(); // look at the earliest entry (without removing it)
        if (due != null && due.time <= time) {
            schedule.poll();                 // it is due, so remove it from the queue
            attend(due);
            return;
        }
        if (allowRandom && dice(100) < RANDOM_RATE) {
            Event e = rollRandomEvent();
            if (e != null) {
                open(e, null);
                return;
            }
        }
        if (actionsToday >= ACTIONS_PER_DAY) {
            endDay();
            return;
        }
        phase = FREE;
        current = null;
        title = "Free Time";
        text = "Click the map to move, or choose what to do on the right.\n\n"
                + "Things left today: " + (ACTIONS_PER_DAY - actionsToday) + " / " + ACTIONS_PER_DAY;
    }

    /**
     * Today's actions are done: jump to 08:00 the next day.
     * If a schedule entry comes first (e.g. an evening swim class or a 23:50 deadline), stop at its time so it happens as usual;
     * after it, next() calls this again to continue to the next day.
     */
    private void endDay() {
        // The next 08:00. Using (time - START) means a time after midnight (e.g. Saturday 00:55) still belongs to the previous game day,
        // so we do not skip an extra full day just because time / DAY has already moved to the next day.
        int tomorrow = ((time - START) / DAY + 1) * DAY + START;
        int stop = Math.min(tomorrow, nextBoundary());  // do not go past the next schedule entry
        time = stop;
        if (stop == tomorrow) {
            // Really reached the next day: the player went back to the dorm and slept.
            // These numbers used to be in E_SLEEP in story.txt, but the game never opened that event, so they are written here.
            HashMap<String, Integer> before = new HashMap<String, Integer>(stats);
            addStat("energy", 80);
            addStat("stress", -10);
            addStat("health", 5);
            location = "dorm";
            actionsToday = 0; // new day, reset the count
            addLog(clock() + " Day over. You went back to the dorm and slept." + changeText(before));
        }
        next(false); // check whether it is now a schedule entry, the end of the game, or free time on the new day
    }

    /**
     * Attends a schedule entry automatically (lecture, presentation, deadline): no options are shown, the first option is chosen,
     * a line saying it was attended is logged along with the result, and the time is skipped.
     */
    private void attend(ScheduleEntry due) {
        Event event = story.events.get(due.eventId);
        current = event;
        title = due.name;
        addLog(clock() + " Attended " + due.name + ".");
        Option option = event.options.get(0); // the first option of a schedule event is "attend normally"
        resolveOption(option);                 // same as a manual choice, just without asking
        next(false); // settle stops at the result screen; skip it here and continue
    }

    /** Opens an event and waits for the player's choice. If name is not null it is used as the title (e.g. the schedule name "Simulation Day 1"). */
    private void open(Event event, String name) {
        current = event;
        title = event.title;
        if (name != null) {
            title = name;
        }
        text = event.text;
        phase = OPTION;
        // If no option is affordable, skip this event so the game does not get stuck
        if (availableOptions().size() == 0) {
            next(false);
        }
    }

    /**
     * Draws a random event by weight.
     * Method: put the events that can appear now into pool, sum their weights into total, pick a random r in 0..total-1,
     * then subtract each event's weight in turn; the one that makes r negative is drawn. A larger weight covers a longer range, so it is more likely.
     */
    private Event rollRandomEvent() {
        ArrayList<Event> pool = new ArrayList<Event>();
        int total = 0;
        for (Event e : story.randomEvents) {
            if (e.allows(this)) {        // e.g. "breakdown" can only appear when stress >= 80
                pool.add(e);
                total += e.weight;
            }
        }
        if (total <= 0) {
            return null;                 // no random event can appear now
        }
        int r = dice(total);
        for (Event e : pool) {
            r -= e.weight;
            if (r < 0) {
                return e;
            }
        }
        return null;
    }

    /** Normal option: draws one outcome by its chance, the same way as rollRandomEvent. */
    private Outcome pickByChance(Option option) {
        int total = 0;
        for (Outcome o : option.outcomes) {
            total += o.chance;
        }
        int r = dice(Math.max(1, total)); // Math.max guards against total being 0
        for (Outcome o : option.outcomes) {
            r -= o.chance;
            if (r < 0) {
                return o;
            }
        }
        return option.outcomes.get(0);
    }

    /** Performance option: the higher the task completion, the more likely "good" is. outcomes are good / average / poor in order. */
    private Outcome pickByPerformance(Option option) {
        int score = findTask(option.performanceTask).score();
        // completion decides the chance (percent) of "good" and "average"; the rest is "poor"
        int good, normal;
        if (score >= 80) {
            good = 75;
            normal = 20;
        } else if (score >= 50) {
            good = 45;
            normal = 40;
        } else {
            good = 15;
            normal = 35;
        }
        // r is in 0-99: 0 to good-1 is good, the next normal numbers are average, the rest is poor
        int r = dice(100);
        int index = 2;
        if (r < good) {
            index = 0;
        } else if (r < good + normal) {
            index = 1;
        }
        return option.outcomes.get(index);
    }

    /**
     * Applies an outcome to the game: changes stats, advances tasks, passes time.
     * If the next schedule entry is reached midway, the action stops there and all effects are scaled by the fraction done.
     */
    private void settle(Outcome o) {
        // 1. Work out how many minutes were actually spent
        int end = Math.min(time + o.minutes, nextBoundary());
        int used = end - time;
        double ratio = 1.0; // fraction done; below 1 when interrupted
        if (o.minutes > 0) {
            ratio = (double) used / o.minutes;
        }
        double efficiency = energyEfficiency(); // efficiency uses the energy before the action

        // 2. Change stats (scaled by the fraction). Copy the old stats first so the change can be shown at the end
        HashMap<String, Integer> before = new HashMap<String, Integer>(stats);
        for (String key : o.stats.keySet()) {
            double delta = o.stats.get(key) * ratio;
            if (key.equals("stress") && delta > 0) {
                // stress increases are multiplied by a factor: 1.2x at resilience 1, 0.8x at resilience 5
                delta = delta * (1.3 - 0.1 * resilience);
            }
            addStat(key, (int) Math.round(delta));
        }

        // 3. Advance the task: fraction x energy efficiency x ability factor (0.8x at level 1, 1.2x at level 5)
        if (o.taskId != null) {
            Task task = findTask(o.taskId);
            int level = stem;
            if (task.ability.equals("humanities")) {
                level = humanities;
            }
            double factor = ratio * efficiency * (0.7 + 0.1 * level);
            task.add((int) Math.round(o.progress * factor), (int) Math.round(o.quality * factor));
        }

        // 4. Submit the task (deadline events only)
        if (o.submitTask != null) {
            findTask(o.submitTask).submitted = true;
        }

        // 5. Pass time and show the result
        time = end;
        String changes = changeText(before); // e.g. " (Energy -10, Stress +5)"; empty string if nothing changed
        text = o.text + changes;
        if (used < o.minutes) {
            text += "\n\n(Time's up: you only got " + used + " minutes in before you had to go.)";
        }
        addLog(clock() + " " + title + ": " + o.text + changes);
        phase = RESULT;
    }

    /**
     * How much each stat changed compared with before, written like " (Academic +3, Money -25)".
     * Stats are checked in STAT_KEYS order and unchanged ones are skipped; if none changed, returns an empty string (no parentheses).
     */
    private String changeText(HashMap<String, Integer> before) {
        String result = "";
        for (int i = 0; i < STAT_KEYS.length; i++) {
            int delta = stat(STAT_KEYS[i]) - before.get(STAT_KEYS[i]);
            if (delta != 0) {
                if (result.length() > 0) {
                    result += ", ";
                }
                String sign = "";
                if (delta > 0) {
                    sign = "+"; // negative numbers already have "-"; add "+" for positive ones
                }
                result += STAT_NAMES[i] + " " + sign + delta;
            }
        }
        if (result.length() == 0) {
            return "";
        }
        return " (" + result + ")";
    }

    /** Start time of the next fixed schedule entry, or the end of the game if none are left. Actions and walking cannot go past it. */
    private int nextBoundary() {
        ScheduleEntry e = schedule.peek();
        if (e == null) {
            return END;
        }
        return Math.min(e.time, END);
    }

    /** The lower the energy, the lower the efficiency of task work. */
    private double energyEfficiency() {
        int energy = stat("energy");
        if (energy >= 60) {
            return 1.0;
        } else if (energy >= 40) {
            return 0.8;
        } else if (energy >= 20) {
            return 0.6;
        }
        return 0.4;
    }

    /** Ends the game: computes the overall score, picks the ending and writes the summary text. */
    private void finish() {
        phase = ENDED;
        current = null;
        int score = finalScore();
        // Endings are listed from highest to lowest score; the first one reached is used, otherwise the last one
        int chosen = story.endingScores.size() - 1;
        for (int i = 0; i < story.endingScores.size(); i++) {
            if (score >= story.endingScores.get(i)) {
                chosen = i;
                break;
            }
        }
        title = story.endingTitles.get(chosen);
        text = "Week 7 is over for " + playerName + ". Final score: " + score + " / 100.\n" + story.endingTexts.get(chosen) + "\n\n";
        for (Task t : tasks) {
            text += t.name + ": progress " + t.progress + ", quality " + t.quality + "\n";
        }
        addLog("Game over: " + title);
    }

    /**
     * Overall score (about 100 max) = academic x 0.4 + (100 - stress) x 0.15 + life x 0.15 + health x 0.2
     *               + Final Project completion / 10 (only if submitted, at most 10 points)
     */
    public int finalScore() {
        Task project = findTask("T_PROJECT");
        double bonus = 0;
        if (project.submitted) {
            bonus = project.score() / 10.0;
        }
        return (int) Math.round(stat("academic") * 0.4 + (100 - stat("stress")) * 0.15
                + stat("life") * 0.15 + stat("health") * 0.2 + bonus);
    }

    // ================= Helpers (also used by the UI) =================

    /** Returns one stat. */
    public int stat(String key) {
        return stats.get(key);
    }

    /** Changes one stat: money cannot go below 0, the other five stay within 0-100. */
    public void addStat(String key, int delta) {
        int value = Math.max(0, stat(key) + delta);   // minimum is 0
        if (!key.equals("money")) {
            value = Math.min(100, value);             // maximum is 100 except for money
        }
        stats.put(key, value);
    }

    /** Finds a task of this game by ID. */
    public Task findTask(String id) {
        for (Task t : tasks) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return null;
    }

    /** Options of the current event the player can afford (unaffordable ones are hidden). */
    public ArrayList<Option> availableOptions() {
        ArrayList<Option> list = new ArrayList<Option>();
        if (current == null) {
            return list;
        }
        for (Option o : current.options) {
            if (stat("money") >= o.money) {
                list.add(o);
            }
        }
        return list;
    }

    /** Adds a log entry: push puts it on top; beyond 30 entries the oldest (bottom) one is removed. */
    public void addLog(String line) {
        log.push(line);
        if (log.size() > 30) {
            log.removeLast();
        }
    }

    /** The current time, e.g. "Mon 12/07 13:15". */
    public String clock() {
        if (time >= END) {
            return "Thu 12/10 24:00";
        }
        int m = time % DAY;
        // %02d pads 5 to "05" automatically, so no padding method is needed
        return String.format("%s %02d:%02d", DAY_NAMES[time / DAY], m / 60, m % 60);
    }

    /** Returns a random integer from 0 to n-1. Math.random() returns a decimal from 0 up to (not including) 1. */
    private static int dice(int n) {
        return (int) (Math.random() * n);
    }
}
