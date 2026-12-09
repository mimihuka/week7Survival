package week7;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

/**
 * Campus map (extends JPanel and draws its own content).
 * Dark-gray roads are drawn on a gray background, then a photo for each location; the current location gets a thick orange border and a red dot. Clicking a photo walks there.
 * Location coordinates are for a 1000 x 680 map and are multiplied by a scale when drawing, so the map follows the window size.
 */
public class MapPanel extends JPanel {
    private MainFrame frame;

    public MapPanel(MainFrame frame) {
        this.frame = frame;
        setPreferredSize(new Dimension(700, 476));
        setBackground(new Color(200, 200, 200)); // gray background

        // Listen for mouse clicks: find which location's rectangle was clicked
        addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                double k = scale();
                for (Location l : frame.game.story.locations) {
                    // Multiply the map coordinates by the scale to get screen coordinates, then check whether the mouse is inside
                    boolean insideX = e.getX() >= l.x * k && e.getX() <= (l.x + l.w) * k;
                    boolean insideY = e.getY() >= l.y * k && e.getY() <= (l.y + l.h) * k;
                    if (insideX && insideY) {
                        frame.moveTo(l.id);
                    }
                }
            }
        });
    }

    /**
     * Roads: each row is a polyline with points written as x1, y1, x2, y2, ... (also 1000 x 680 map coordinates).
     * Sketched roughly from the campus map, not meant to be exact; the points are slightly off on purpose so it looks hand-drawn in a paint program.
     */
    private static final int[][] ROADS = {
        {170, 258, 360, 255, 640, 260, 810, 256},  // upper horizontal road
        {192, 466, 360, 463, 600, 470, 812, 465},  // lower horizontal road
        {368, 255, 362, 466},                      // middle vertical road (Main Street), joins the upper and lower roads
        {170, 225, 172, 258},                      // dorm -> upper road
        {800, 225, 797, 258},                      // academic building -> upper road
        {190, 258, 188, 295},                      // upper road -> library
        {195, 435, 192, 466},                      // library -> lower road
        {810, 258, 812, 300},                      // upper road -> dining hall
        {812, 435, 809, 466},                      // dining hall -> lower road
        {210, 466, 213, 500},                      // lower road -> gym
        {765, 466, 762, 500},                      // lower road -> student center
        {497, 466, 500, 430},                      // lower road -> lawn
    };

    /** Scale factor: the smaller of panel width / 1000 and height / 680, so the whole map fits. */
    private double scale() {
        return Math.min(getWidth() / 1000.0, getHeight() / 680.0);
    }

    /** Called by Swing whenever this panel needs repainting (e.g. after repaint() or a window resize). */
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0); // draw the gray background first
        Graphics2D g = (Graphics2D) g0; // Graphics2D is needed to set the line width
        double k = scale();

        // ---- Draw the background first so building photos cover it ----
        // The background image (gray ground + roads) is resources/images/map/background.png,
        // stretched with the same scale as the locations. If it is missing, the roads are drawn in code.
        BufferedImage background = MainFrame.image("map/background");
        if (background != null) {
            g.drawImage(background, 0, 0, (int) (1000 * k), (int) (680 * k), null);
        } else {
            drawRoads(g, k);
        }

        // ---- Then draw each location ----
        for (Location l : frame.game.story.locations) {
            // map coordinates -> screen coordinates
            int x = (int) (l.x * k);
            int y = (int) (l.y * k);
            int w = (int) (l.w * k);
            int h = (int) (l.h * k);
            boolean here = l.id.equals(frame.game.location); // whether the player is here now

            // Photo: stretch the image to the rectangle if there is one, otherwise draw a white box
            BufferedImage photo = MainFrame.image("locations/" + l.id);
            if (photo != null) {
                g.drawImage(photo, x, y, w, h, null);
            } else {
                g.setColor(Color.WHITE);
                g.fillRect(x, y, w, h);
            }

            // Border: 4-pixel orange for the current location, 1-pixel gray for the others
            if (here) {
                g.setStroke(new BasicStroke(4));
                g.setColor(new Color(230, 120, 30));
            } else {
                g.setStroke(new BasicStroke(1));
                g.setColor(Color.GRAY);
            }
            g.drawRect(x, y, w, h);

            // Location name: draw black text 1 pixel down-right as a shadow, then white text, so it is readable on the photo
            g.setColor(Color.BLACK);
            g.drawString(l.name, x + 7, y + 17);
            g.setColor(Color.WHITE);
            g.drawString(l.name, x + 6, y + 16);

            // draw a red dot in the middle of the current location
            if (here) {
                g.setColor(Color.RED);
                g.fillOval(x + w / 2 - 9, y + h / 2 - 9, 18, 18);
            }
        }
    }

    /** Draws the roads in code; used only when the background image is missing. */
    private void drawRoads(Graphics2D g, double k) {
        // Thick dark-gray line with round ends (like a thick brush in a paint program)
        g.setStroke(new BasicStroke((float) (22 * k), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(95, 95, 95));
        for (int[] road : ROADS) {
            int n = road.length / 2;          // number of points in this road
            int[] xs = new int[n];
            int[] ys = new int[n];
            for (int i = 0; i < n; i++) {     // scale each point to screen coordinates
                xs[i] = (int) (road[2 * i] * k);
                ys[i] = (int) (road[2 * i + 1] * k);
            }
            g.drawPolyline(xs, ys, n);        // connect the points in order
        }
    }
}
