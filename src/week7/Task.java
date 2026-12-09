package week7;

/**
 * An assignment (Final Project, Presentation, Simulation).
 * Each work session adds "progress" and "quality", both between 0 and 100.
 * It is submitted at its deadline and cannot change after that.
 */
public class Task {
    public String id;          // name used in story.txt, e.g. "T_PROJECT"
    public String name;        // name shown to the player
    public String eventId;     // event opened by the "work on task" button
    public String locationId;  // location where it is done (the player walks there first if elsewhere)
    public String ability;     // ability that gives a bonus: "stem" (science) or "humanities"
    public int progress = 0;   // progress 0-100
    public int quality = 0;    // quality 0-100
    public boolean submitted = false; // whether it has been submitted

    public Task(String id, String name, String eventId, String locationId, String ability) {
        this.id = id;
        this.name = name;
        this.eventId = eventId;
        this.locationId = locationId;
        this.ability = ability;
    }

    /** Adds progress and quality. A submitted task no longer changes. */
    public void add(int progressDelta, int qualityDelta) {
        if (submitted) {
            return;
        }
        // Keep the result within 0-100: Math.max keeps it >= 0, Math.min keeps it <= 100
        progress = Math.max(0, Math.min(100, progress + progressDelta));
        quality = Math.max(0, Math.min(100, quality + qualityDelta));
    }

    /** Whether it can still be worked on: not submitted, and progress or quality is below 100. */
    public boolean canWork() {
        return !submitted && (progress < 100 || quality < 100);
    }

    /** Completion = average of progress and quality. It decides how presentations go and the final bonus. */
    public int score() {
        return (progress + quality) / 2;
    }
}
