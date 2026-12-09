package week7;

import javax.swing.JOptionPane;

/** Program entry point. Running java -jar Week7SurvivalTrial.jar starts at main here. */
public class App {
    public static void main(String[] args) {
        // 1. Read the story file. If it is missing or malformed, show the reason in a dialog and exit
        Story story;
        try {
            story = Story.load();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Could not read story file story.txt:\n" + e.getMessage(),
                    "Cannot start", JOptionPane.ERROR_MESSAGE);
            return;
        }
        // 2. Create the game and the window; start() first shows the attribute dialog, then begins the first game
        Game game = new Game(story);
        MainFrame frame = new MainFrame(game);
        frame.start();
    }
}
