package week7;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Scanner;

/**
 * All story content of the game: tasks, locations, schedule, endings and events.
 * The content is in resources/story.txt (editable with editor/story-editor.html),
 * one record per line, fields separated by |, an empty field written as -, for example:
 *   SCHEDULE | 4 | 13:15 | CS201 Lecture | E_LECTURE
 * This class reads it line by line with a Scanner and creates an object based on the first field (the record type).
 */
public class Story {
    public ArrayList<Task> tasks = new ArrayList<Task>();
    public ArrayList<Location> locations = new ArrayList<Location>();
    public ArrayList<ScheduleEntry> schedule = new ArrayList<ScheduleEntry>();
    public ArrayList<Event> randomEvents = new ArrayList<Event>();   // all random events, used when drawing a random event
    // All events, looked up by ID. A HashMap is used because the game often finds events by ID, so it does not scan the whole list each time
    public HashMap<String, Event> events = new HashMap<String, Event>();
    // Endings are kept in three lists; the same index is the same ending. The file lists them by minimum score, highest first
    public ArrayList<Integer> endingScores = new ArrayList<Integer>();
    public ArrayList<String> endingTitles = new ArrayList<String>();
    public ArrayList<String> endingTexts = new ArrayList<String>();

    /** Reads story.txt. In the JAR the file is inside the JAR; when run from an IDE it is in the resources folder. Both are supported. */
    public static Story load() throws Exception {
        InputStream stream = Story.class.getResourceAsStream("/story.txt"); // first look in the JAR / classpath
        if (stream != null) {
            return new Story(new Scanner(stream, "UTF-8"));
        }
        return new Story(new Scanner(new File("resources/story.txt"), "UTF-8")); // then read the one in the project folder
    }

    public Story(Scanner in) {
        Event event = null;   // last event read: the following RANDOM and OPTION lines belong to it
        Option option = null; // last option read: the following OUTCOME lines belong to it
        while (in.hasNextLine()) {
            String line = in.nextLine().trim();
            if (line.length() == 0 || line.startsWith("#")) {
                continue; // skip blank lines and comments
            }
            // Split on |. split takes a regular expression, and | is special in a regex, so it is written as \\|
            String[] f = line.split("\\|");
            for (int i = 0; i < f.length; i++) {
                f[i] = f[i].trim(); // trim spaces around each field
            }

            if (f[0].equals("TASK")) {
                // TASK | ID | name | event | location | ability
                tasks.add(new Task(f[1], f[2], f[3], f[4], f[5]));
            } else if (f[0].equals("LOCATION")) {
                // LOCATION | ID | name | x | y | width | height | actions (comma-separated)
                Location l = new Location(f[1], f[2], toInt(f[3]), toInt(f[4]), toInt(f[5]), toInt(f[6]));
                if (!f[7].equals("-")) {
                    String[] actions = f[7].split(",");
                    for (int i = 0; i < actions.length; i++) {
                        l.actions.add(actions[i].trim());
                    }
                }
                locations.add(l);
            } else if (f[0].equals("SCHEDULE")) {
                // SCHEDULE | day | time | name | event
                schedule.add(new ScheduleEntry(toInt(f[1]), f[2], f[3], f[4]));
            } else if (f[0].equals("ENDING")) {
                // ENDING | minimum score | title | text
                endingScores.add(toInt(f[1]));
                endingTitles.add(f[2]);
                endingTexts.add(f[3]);
            } else if (f[0].equals("EVENT")) {
                // EVENT | ID | title | opening text
                event = new Event(f[1], f[2], f[3]);
                events.put(event.id, event);
            } else if (f[0].equals("RANDOM")) {
                // RANDOM | weight | condition stat | min | max | task condition (- if none)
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
                // OPTION | button text | money required | performance task (- if not)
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

    /** OUTCOME | chance | minutes | text | stat changes | task to advance | task to submit */
    private Outcome readOutcome(String[] f) {
        Outcome o = new Outcome(toInt(f[1]), toInt(f[2]), f[3]);
        // Stat changes are written like "energy=-10 stress=5": split on spaces, then split each item on = into name and number
        if (!f[4].equals("-")) {
            String[] changes = f[4].split(" ");
            for (int i = 0; i < changes.length; i++) {
                String[] pair = changes[i].split("=");
                o.stats.put(pair[0], toInt(pair[1]));
            }
        }
        // Task progress is written like "T_PROJECT 20 8": task ID, progress, quality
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

    /** Finds a location by ID, or returns null. There are only 7 locations, so a simple loop is enough. */
    public Location location(String id) {
        for (Location l : locations) {
            if (l.id.equals(id)) {
                return l;
            }
        }
        return null;
    }
}
