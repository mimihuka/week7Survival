package week7.ui;

import week7.content.Content;
import week7.model.Location;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

/** 校园地图：纯灰色背景，每个地点画一张照片，点击照片就走过去。地点坐标按 1000 x 680 写，画的时候按窗口大小缩放。 */
public class MapPanel extends JPanel {
    private static final double MAP_W = 1000, MAP_H = 680;
    private final MainFrame frame;

    public MapPanel(MainFrame frame) {
        this.frame = frame;
        setPreferredSize(new Dimension(700, 476));
        setBackground(new Color(200, 200, 200));
        addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                for (Location l : Content.locations()) {
                    if (toScreen(l.bounds).contains(e.getPoint())) frame.moveTo(l.id);
                }
            }
        });
    }

    private double scale() {
        return Math.min(getWidth() / MAP_W, getHeight() / MAP_H);
    }

    private Rectangle toScreen(Rectangle r) {
        double k = scale();
        return new Rectangle((int) (r.x * k), (int) (r.y * k), (int) (r.width * k), (int) (r.height * k));
    }

    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        String here = frame.getEngine().getState().location;
        for (Location l : Content.locations()) {
            Rectangle r = toScreen(l.bounds);
            boolean current = l.id.equals(here);
            BufferedImage photo = Images.get("locations/" + l.id);
            if (photo != null) g.drawImage(photo, r.x, r.y, r.width, r.height, null);
            else {
                g.setColor(Color.WHITE);
                g.fillRect(r.x, r.y, r.width, r.height);
            }
            g.setStroke(new BasicStroke(current ? 4 : 1));
            g.setColor(current ? new Color(230, 120, 30) : Color.GRAY);
            g.drawRect(r.x, r.y, r.width, r.height);
            g.setColor(Color.BLACK); // 文字不加底色，用黑色阴影保证在照片上看得清
            g.drawString(l.name, r.x + 7, r.y + 17);
            g.setColor(Color.WHITE);
            g.drawString(l.name, r.x + 6, r.y + 16);
            if (current) {
                g.setColor(Color.RED);
                g.fillOval(r.x + r.width / 2 - 9, r.y + r.height / 2 - 9, 18, 18);
            }
        }
    }
}
