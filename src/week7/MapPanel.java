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

/** 校园地图：灰色背景，每个地点画一张照片，点照片就走过去。坐标按 1000 x 680 写，画的时候按窗口大小缩放。 */
public class MapPanel extends JPanel {
    private MainFrame frame;

    public MapPanel(MainFrame frame) {
        this.frame = frame;
        setPreferredSize(new Dimension(700, 476));
        setBackground(new Color(200, 200, 200));
        addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                double k = scale();
                for (Location l : frame.game.story.locations) {
                    if (e.getX() >= l.x * k && e.getX() <= (l.x + l.w) * k
                            && e.getY() >= l.y * k && e.getY() <= (l.y + l.h) * k) {
                        frame.moveTo(l.id);
                    }
                }
            }
        });
    }

    /** 地图坐标乘以这个比例就是屏幕坐标。 */
    private double scale() {
        return Math.min(getWidth() / 1000.0, getHeight() / 680.0);
    }

    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        double k = scale();
        for (Location l : frame.game.story.locations) {
            int x = (int) (l.x * k), y = (int) (l.y * k), w = (int) (l.w * k), h = (int) (l.h * k);
            boolean here = l.id.equals(frame.game.location);
            BufferedImage photo = MainFrame.image("locations/" + l.id);
            if (photo != null) {
                g.drawImage(photo, x, y, w, h, null);
            } else {
                g.setColor(Color.WHITE);
                g.fillRect(x, y, w, h);
            }
            if (here) {
                g.setStroke(new BasicStroke(4));
                g.setColor(new Color(230, 120, 30));
            } else {
                g.setStroke(new BasicStroke(1));
                g.setColor(Color.GRAY);
            }
            g.drawRect(x, y, w, h);
            g.setColor(Color.BLACK); // 先画黑色阴影，再画白字，这样在照片上也看得清
            g.drawString(l.name, x + 7, y + 17);
            g.setColor(Color.WHITE);
            g.drawString(l.name, x + 6, y + 16);
            if (here) {
                g.setColor(Color.RED);
                g.fillOval(x + w / 2 - 9, y + h / 2 - 9, 18, 18);
            }
        }
    }
}
