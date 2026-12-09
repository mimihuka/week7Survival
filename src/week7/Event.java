package week7;

import java.util.ArrayList;

/**
 * An event: a title, an opening text and several options.
 * The same class is used for scheduled events, location actions and task work, and also for random events.
 * A random event also has a weight (higher means more likely to be drawn) and may have a condition,
 * e.g. "breakdown only when stress >= 80" is condStat = "stress", condMin = 80.
 */
public class Event {
    public String id;
    public String title;
    public String text;
    public ArrayList<Option> options = new ArrayList<Option>();
    public int weight = 0;          // 0 means this is not a random event
    public String condStat = null;  // stat checked by the condition; null means it can appear at any time
    public int condMin = -1000000;  // minimum value (very small by default, i.e. no limit)
    public int condMax = 1000000;   // maximum value (very large by default, i.e. no limit)
    public String condTask = null;  // also requires this task to be not yet submitted; null means task status is ignored

    public Event(String id, String title, String text) {
        this.id = id;
        this.title = title;
        this.text = text;
    }

    /** Whether this random event can appear now: both the task condition and the stat condition must hold. */
    public boolean allows(Game game) {
        if (condTask != null) {
            Task task = game.findTask(condTask);
            if (task == null || task.submitted) {
                return false; // the task is already submitted, so random events about it should no longer appear
            }
        }
        if (condStat == null) {
            return true; // no stat condition, so it can appear at any time
        }
        int value = game.stat(condStat);
        return value >= condMin && value <= condMax;
    }
}
