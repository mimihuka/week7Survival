package week7;

import java.util.HashMap;

/** One result of an option: how much time it takes, how the stats change, and which task it advances or submits. */
public class Outcome {
    public int chance;    // draw weight, e.g. two outcomes of 80 and 20 mean 80% and 20%
    public int minutes;   // how many minutes this takes
    public String text;   // result text shown to the player
    // Stat changes, e.g. "energy" -> -10 means energy goes down by 10
    public HashMap<String, Integer> stats = new HashMap<String, Integer>();
    public String taskId;     // task to advance, or null
    public int progress;      // progress added to the task
    public int quality;       // quality added to the task
    public String submitTask; // task to submit (used by deadline events), or null

    public Outcome(int chance, int minutes, String text) {
        this.chance = chance;
        this.minutes = minutes;
        this.text = text;
    }
}
