package week7;

import java.util.ArrayList;

/**
 * One option of an event (a button in the UI).
 * Choosing it draws one result from outcomes.
 * A normal option draws by each outcome's chance;
 * a "performance" option (e.g. giving a presentation) draws by task completion, and then outcomes must be exactly three: good, average, poor.
 */
public class Option {
    public String text;             // button text
    public int money;               // money required; the button is hidden if the player does not have enough
    public String performanceTask;  // task whose completion a performance option uses; null for a normal option
    public ArrayList<Outcome> outcomes = new ArrayList<Outcome>(); // possible results

    public Option(String text, int money, String performanceTask) {
        this.text = text;
        this.money = money;
        this.performanceTask = performanceTask;
    }
}
