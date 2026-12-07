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
 * 校园地图（继承 JPanel，自己画内容）。
 * 灰色背景上先画深灰色的道路，再为每个地点画一张照片，当前所在地点加橙色粗边框和一个红点。点一张照片就走到那里。
 * 地点的坐标是按 1000 x 680 的地图写的，画的时候乘一个比例，让地图跟着窗口大小缩放。
 */
public class MapPanel extends JPanel {
    private MainFrame frame;

    public MapPanel(MainFrame frame) {
        this.frame = frame;
        setPreferredSize(new Dimension(700, 476));
        setBackground(new Color(200, 200, 200)); // 灰色背景

        // 监听鼠标点击：看点在了哪个地点的矩形里
        addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                double k = scale();
                for (Location l : frame.game.story.locations) {
                    // 把地点的地图坐标乘以比例，变成屏幕坐标，再判断鼠标是否在里面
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
     * 道路：每一行是一条折线，按 x1, y1, x2, y2, ... 的顺序写点（也是 1000 x 680 的地图坐标）。
     * 参考校园图随手画的，不追求准确；点故意歪一点，看起来像用画图软件手画的。
     */
    private static final int[][] ROADS = {
        {170, 258, 360, 255, 640, 260, 810, 256},  // 上面的横路
        {192, 466, 360, 463, 600, 470, 812, 465},  // 下面的横路
        {368, 255, 362, 466},                      // 中间的竖路（Main Street），连接上下两条横路
        {170, 225, 172, 258},                      // 宿舍 → 上面横路
        {800, 225, 797, 258},                      // 教学楼 → 上面横路
        {190, 258, 188, 295},                      // 上面横路 → 图书馆
        {195, 435, 192, 466},                      // 图书馆 → 下面横路
        {810, 258, 812, 300},                      // 上面横路 → 食堂
        {812, 435, 809, 466},                      // 食堂 → 下面横路
        {210, 466, 213, 500},                      // 下面横路 → 健身房
        {765, 466, 762, 500},                      // 下面横路 → 学生中心
        {497, 466, 500, 430},                      // 下面横路 → 草坪
    };

    /** 缩放比例：面板宽÷1000 和 高÷680 里取小的，保证整张地图都放得下。 */
    private double scale() {
        return Math.min(getWidth() / 1000.0, getHeight() / 680.0);
    }

    /** Swing 需要重画这个面板时会自动调用（例如 repaint() 或窗口大小改变）。 */
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0); // 先画灰色背景
        Graphics2D g = (Graphics2D) g0; // Graphics2D 才能设置线条粗细
        double k = scale();

        // ---- 先画道路，这样建筑照片会盖在道路上面 ----
        // 粗的深灰色线，两头是圆的（像画图软件的粗画笔）
        g.setStroke(new BasicStroke((float) (22 * k), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(95, 95, 95));
        for (int[] road : ROADS) {
            int n = road.length / 2;          // 这条路有几个点
            int[] xs = new int[n];
            int[] ys = new int[n];
            for (int i = 0; i < n; i++) {     // 每个点都乘比例，变成屏幕坐标
                xs[i] = (int) (road[2 * i] * k);
                ys[i] = (int) (road[2 * i + 1] * k);
            }
            g.drawPolyline(xs, ys, n);        // 把这些点依次连起来
        }

        // ---- 再画每个地点 ----
        for (Location l : frame.game.story.locations) {
            // 地图坐标 → 屏幕坐标
            int x = (int) (l.x * k);
            int y = (int) (l.y * k);
            int w = (int) (l.w * k);
            int h = (int) (l.h * k);
            boolean here = l.id.equals(frame.game.location); // 是不是玩家现在所在的地点

            // 照片：有图就把图拉伸到矩形大小，没有就画个白色方块
            BufferedImage photo = MainFrame.image("locations/" + l.id);
            if (photo != null) {
                g.drawImage(photo, x, y, w, h, null);
            } else {
                g.setColor(Color.WHITE);
                g.fillRect(x, y, w, h);
            }

            // 边框：当前地点用 4 像素的橙色，其他用 1 像素的灰色
            if (here) {
                g.setStroke(new BasicStroke(4));
                g.setColor(new Color(230, 120, 30));
            } else {
                g.setStroke(new BasicStroke(1));
                g.setColor(Color.GRAY);
            }
            g.drawRect(x, y, w, h);

            // 地点名字：先在右下偏 1 像素画黑字当阴影，再画白字，这样在照片上也看得清
            g.setColor(Color.BLACK);
            g.drawString(l.name, x + 7, y + 17);
            g.setColor(Color.WHITE);
            g.drawString(l.name, x + 6, y + 16);

            // 当前地点中间画一个红点
            if (here) {
                g.setColor(Color.RED);
                g.fillOval(x + w / 2 - 9, y + h / 2 - 9, 18, 18);
            }
        }
    }
}
