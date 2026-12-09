package week7;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * The main game window (extends JFrame). It uses BorderLayout:
 *   NORTH:  portrait, name, time and money on the left; five progress bars on the right (academic, stress, energy, life, health)
 *   CENTER: the map (MapPanel)
 *   EAST:   picture, event text, buttons
 *   SOUTH:  log
 * This class has no game rules: a button press calls a Game method, then refresh() redraws from Game's new state.
 */
public class MainFrame extends JFrame {
    public Game game;
    private JLabel status = new JLabel();       // left of the top bar: portrait, name, time, money
    private JProgressBar[] bars = new JProgressBar[5]; // the five progress bars on the top right, in the same order as the first five Game.STAT_KEYS
    private JLabel[] barLabels = new JLabel[5];        // text to the left of each bar, e.g. "Energy 80"
    private MapPanel map;                       // map
    private JLabel picture = new JLabel();      // picture in the top-right corner
    private JTextArea eventText = textArea();   // event text
    private JPanel buttons = new JPanel();      // panel holding the buttons
    private JTextArea log = textArea();         // log at the bottom

    public MainFrame(Game game) {
        super("Week 7 Survival Trial"); // window title
        this.game = game;
        map = new MapPanel(this);
        setDefaultCloseOperation(EXIT_ON_CLOSE); // closing the window exits the program

        // ---- Top status bar ----
        status.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        status.setText("<html>Time<br>Money</html>"); // two lines of placeholder text so pack() reserves the height of two lines
        status.setIcon(icon("characters/student_portrait", 44, 44)); // student portrait on the left
        BufferedImage seal = image("ui/campus_seal");
        if (seal != null) {
            setIconImage(seal); // use the campus seal as the window icon
        }

        // Five progress bars on the right show the 0-100 stats; a label on the left gives the name and number
        // (native progress bars cannot always show text on the bar, so the text is in a separate label)
        // GridLayout(0, 3): 3 cells per row, so the five bars fill two rows
        JPanel barPanel = new JPanel(new GridLayout(0, 3, 12, 4));
        barPanel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        for (int i = 0; i < bars.length; i++) {
            bars[i] = new JProgressBar(0, 100);   // minimum 0, maximum 100
            barLabels[i] = new JLabel(Game.STAT_NAMES[i]);
            barLabels[i].setPreferredSize(new Dimension(85, 20)); // fixed label width so the bars line up
            JPanel cell = new JPanel(new BorderLayout(4, 0)); // one cell = label on the left + bar on the right
            cell.add(barLabels[i], BorderLayout.WEST);
            cell.add(bars[i], BorderLayout.CENTER);
            cell.setPreferredSize(new Dimension(200, 20));
            barPanel.add(cell);
        }
        // top = text on the left + progress bars on the right
        JPanel top = new JPanel(new BorderLayout());
        top.add(status, BorderLayout.WEST);
        top.add(barPanel, BorderLayout.EAST);

        // ---- Right side: picture on top, text in the middle, buttons at the bottom ----
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS)); // buttons are stacked vertically
        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setPreferredSize(new Dimension(340, 476));
        picture.setPreferredSize(new Dimension(340, 190));
        picture.setHorizontalAlignment(JLabel.CENTER);
        right.add(picture, BorderLayout.NORTH);
        right.add(new JScrollPane(eventText), BorderLayout.CENTER); // scrollable when the text is long
        right.add(buttons, BorderLayout.SOUTH);

        // ---- Bottom log ----
        JScrollPane logPane = new JScrollPane(log);
        logPane.setPreferredSize(new Dimension(1040, 130));

        // add the four parts to the window
        add(top, BorderLayout.NORTH);
        add(map, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
        add(logPane, BorderLayout.SOUTH);
        pack();                       // size the window from its parts
        setLocationRelativeTo(null);  // center the window on the screen
    }

    /** Shows the start dialog: enter a name and assign attributes, then start a new game. */
    public void start() {
        String[] names = {"STEM", "Humanities", "Resilience", "Family Wealth"};
        // keep asking until the points are valid or the player cancels
        while (true) {
            // Two-column panel: a label on the left, and a text field or a 1-5 number spinner (default 3) on the right
            JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
            // first row: name field, filled with the last name used ("Student" the first time)
            JTextField nameField = new JTextField(game.playerName);
            panel.add(new JLabel("Your name"));
            panel.add(nameField);
            JSpinner[] spinners = new JSpinner[4];
            for (int i = 0; i < 4; i++) {
                spinners[i] = new JSpinner(new SpinnerNumberModel(3, 1, 5, 1));
                panel.add(new JLabel(names[i] + " (1-5)"));
                panel.add(spinners[i]);
            }
            // use the student portrait as the dialog icon (without one, Mac shows Java's default icon)
            int answer = JOptionPane.showConfirmDialog(null, panel,
                    "New Game (total at most " + Game.BUDGET + " points)", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE, icon("characters/student_portrait", 64, 64));
            if (answer != JOptionPane.OK_OPTION) {
                System.exit(0); // cancel or closing the dialog exits the game
            }
            // read the four numbers and check that their sum is within the budget
            int[] a = new int[4];
            int total = 0;
            for (int i = 0; i < 4; i++) {
                a[i] = (Integer) spinners[i].getValue();
                total += a[i];
            }
            // trim the name; keep "Student" if it is empty
            String name = nameField.getText().trim();
            if (name.length() == 0) {
                name = "Student";
            }
            if (total <= Game.BUDGET) {
                game.playerName = name; // must be set before newGame, because the opening log uses the name
                game.newGame(a[0], a[1], a[2], a[3]);
                break;
            }
            JOptionPane.showMessageDialog(null, "Total " + total + " is more than " + Game.BUDGET + " points.",
                    "New Game", JOptionPane.PLAIN_MESSAGE, icon("characters/student_portrait", 64, 64));
        }
        setVisible(true);
        refresh();
    }

    /** Called by MapPanel when the map is clicked. */
    public void moveTo(String locationId) {
        game.moveTo(locationId);
        refresh();
    }

    /** Redraws the whole UI from Game's current state. Called after every button press. */
    public void refresh() {
        // ---- Top left: name and time, money on the second line (money has no maximum, so no progress bar) ----
        status.setText("<html><b>" + game.playerName + "  |  " + game.clock() + "</b><br>"
                + Game.STAT_NAMES[5] + " " + game.stat("money") + "</html>");

        // ---- Top right: five progress bars; values and text follow the stats in Game ----
        for (int i = 0; i < bars.length; i++) {
            int value = game.stat(Game.STAT_KEYS[i]);
            bars[i].setValue(value);
            barLabels[i].setText(Game.STAT_NAMES[i] + " " + value);
        }

        // ---- Right-side text ----
        eventText.setText("[ " + game.title + " ]\n\n" + game.text);

        // ---- Top-right picture: during an event use the event image if there is one; otherwise (or in free time) the location photo ----
        ImageIcon pic = null;
        if (game.phase != Game.FREE) {
            pic = icon("events/" + game.location, 330, 185);
        }
        if (pic == null) {
            pic = icon("locations/" + game.location, 330, 185);
        }
        picture.setIcon(pic);

        // ---- Buttons: remove them all, then add them again for the current state ----
        buttons.removeAll();
        if (game.phase == Game.FREE) {
            // Free time: one button per task that can still be worked on, plus the actions at the current location
            for (Task t : game.tasks) {
                if (t.canWork()) {
                    String where = game.story.location(t.locationId).name;
                    addButton(t.name + " (" + where + ", progress " + t.progress + " / quality " + t.quality + ")", "task", t.id);
                }
            }
            for (String id : game.story.location(game.location).actions) {
                addButton(game.story.events.get(id).title, "action", id);
            }
        } else if (game.phase == Game.OPTION) {
            // In an event: one button per option; value remembers its index
            ArrayList<Option> options = game.availableOptions();
            for (int i = 0; i < options.size(); i++) {
                addButton(options.get(i).text, "choose", "" + i);
            }
        } else if (game.phase == Game.RESULT) {
            addButton("Continue", "continue", "");
        } else {
            addButton("Play Again", "again", "");
        }

        // ---- Bottom log: ArrayDeque iterates from the top of the stack, so the newest entry is first ----
        log.setText(String.join("\n", game.log));
        log.setCaretPosition(0); // scroll to the top

        validate(); // buttons changed, so let Swing lay out again
        repaint();  // repaint (including the map)
    }

    /**
     * Adds a button. kind says what it does when pressed; value is the matching task ID / event ID / option index.
     * This way all buttons share one handler, instead of one class per button type.
     */
    private void addButton(String label, final String kind, final String value) {
        // The text can be long (task name + location + progress / quality), so HTML is used to wrap it:
        // first get the actual width of the button panel, then limit the text to that width.
        // The height is not fixed; it is the height of the laid-out text, so it is never cut off with an ellipsis.
        int wrap = buttons.getWidth() > 0 ? buttons.getWidth() - 40 : 300;
        if (wrap < 160) {
            wrap = 160;
        }
        // Swing's HTML handles div width poorly; <table width> actually limits the width and wraps the text.
        String html = "<html><table width='" + wrap + "' cellpadding=0 cellspacing=0 border=0><tr><td>"
                + escape(label) + "</td></tr></table></html>";
        JButton b = new JButton(html);
        b.setAlignmentX(LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, b.getPreferredSize().height)); // full width, height fits the content
        // anonymous inner class: Swing calls actionPerformed when the button is clicked
        b.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (kind.equals("task")) {
                    game.startTask(game.findTask(value));
                } else if (kind.equals("action")) {
                    game.startAction(value);
                } else if (kind.equals("choose")) {
                    game.choose(Integer.parseInt(value));
                } else if (kind.equals("continue")) {
                    game.continueGame();
                } else {
                    // play again: hide the window first, then assign attributes again
                    setVisible(false);
                    start();
                    return;
                }
                refresh();
            }
        });
        buttons.add(b);
    }

    /** Escapes &amp; &lt; &gt; for HTML, otherwise task names with these symbols display wrongly. */
    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Creates a read-only text area with word wrap. */
    private static JTextArea textArea() {
        JTextArea a = new JTextArea();
        a.setEditable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        return a;
    }

    // ================= Images =================

    // cache of loaded images so they are not read from disk every time (key is the image name)
    private static HashMap<String, BufferedImage> images = new HashMap<String, BufferedImage>();

    /**
     * Reads an image from resources/images; name has no extension, e.g. "locations/dorm".
     * Tries .jpg, .jpeg and .png in turn; looks in the JAR first, then in the project folder. Returns null if not found.
     */
    public static BufferedImage image(String name) {
        if (images.containsKey(name)) {
            return images.get(name); // already loaded, return it
        }
        BufferedImage result = null;
        String[] extensions = {".jpg", ".jpeg", ".png"};
        for (int i = 0; i < extensions.length && result == null; i++) {
            try {
                InputStream in = MainFrame.class.getResourceAsStream("/images/" + name + extensions[i]);
                if (in != null) {
                    result = ImageIO.read(in);   // found in the JAR
                    in.close();
                } else {
                    File file = new File("resources/images/" + name + extensions[i]);
                    if (file.isFile()) {
                        result = ImageIO.read(file); // found in the project folder
                    }
                }
            } catch (Exception e) {
                result = null; // treat a broken image as missing; the UI leaves the space empty
            }
        }
        images.put(name, result); // also remember a missing image (store null) so we do not search again
        return result;
    }

    /** Scales an image down, keeping its aspect ratio, to fit a w x h box; returns null if there is no image. */
    public static ImageIcon icon(String name, int w, int h) {
        BufferedImage img = image(name);
        if (img == null) {
            return null;
        }
        // take the smaller of the width and height ratios so the whole image fits
        double k = Math.min((double) w / img.getWidth(), (double) h / img.getHeight());
        int newW = (int) (img.getWidth() * k);
        int newH = (int) (img.getHeight() * k);
        return new ImageIcon(img.getScaledInstance(newW, newH, Image.SCALE_SMOOTH));
    }
}
