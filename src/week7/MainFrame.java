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
 * 游戏的主窗口（继承 JFrame）。布局用 BorderLayout：
 *   上（NORTH）：左边头像、名字、时间、金钱；右边五个进度条（学业、压力、精力、生活、健康）
 *   中（CENTER）：地图 MapPanel
 *   右（EAST）：图片、事件文字、按钮
 *   下（SOUTH）：日志
 * 这个类不管游戏规则：按钮按下时调用 Game 的方法，然后 refresh() 按 Game 的新状态重画。
 */
public class MainFrame extends JFrame {
    public Game game;
    private JLabel status = new JLabel();       // 顶部状态栏左边：头像、名字、时间、金钱
    private JProgressBar[] bars = new JProgressBar[5]; // 顶部右边的五个进度条，顺序和 Game.STAT_KEYS 的前五个一样
    private JLabel[] barLabels = new JLabel[5];        // 每个进度条左边的文字，例如 "Energy 80"
    private MapPanel map;                       // 地图
    private JLabel picture = new JLabel();      // 右上角的图片
    private JTextArea eventText = textArea();   // 事件文字
    private JPanel buttons = new JPanel();      // 放按钮的面板
    private JTextArea log = textArea();         // 底部日志

    public MainFrame(Game game) {
        super("Week 7 Survival Trial"); // 窗口标题
        this.game = game;
        map = new MapPanel(this);
        setDefaultCloseOperation(EXIT_ON_CLOSE); // 关窗口就退出程序

        // ---- 顶部状态栏 ----
        status.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        status.setText("<html>Time<br>Money</html>"); // 先放两行字，让 pack() 留出两行的高度
        status.setIcon(icon("characters/student_portrait", 44, 44)); // 左边的学生头像
        BufferedImage seal = image("ui/campus_seal");
        if (seal != null) {
            setIconImage(seal); // 窗口图标用校徽
        }

        // 右边的五个进度条：0~100 的数值用进度条显示，左边一个标签写名字和数字
        // （系统原生的进度条不一定能在条上显示文字，所以文字单独放在标签里）
        // GridLayout(0, 3)：每行 3 格，五个自动排成两行
        JPanel barPanel = new JPanel(new GridLayout(0, 3, 12, 4));
        barPanel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        for (int i = 0; i < bars.length; i++) {
            bars[i] = new JProgressBar(0, 100);   // 最小 0，最大 100
            barLabels[i] = new JLabel(Game.STAT_NAMES[i]);
            barLabels[i].setPreferredSize(new Dimension(85, 20)); // 标签固定宽度，进度条才能对齐
            JPanel cell = new JPanel(new BorderLayout(4, 0)); // 一格 = 左边标签 + 右边进度条
            cell.add(barLabels[i], BorderLayout.WEST);
            cell.add(bars[i], BorderLayout.CENTER);
            cell.setPreferredSize(new Dimension(200, 20));
            barPanel.add(cell);
        }
        // 顶部 = 左边文字 + 右边进度条
        JPanel top = new JPanel(new BorderLayout());
        top.add(status, BorderLayout.WEST);
        top.add(barPanel, BorderLayout.EAST);

        // ---- 右边：图片在上，文字在中间，按钮在下 ----
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS)); // 按钮竖着排
        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setPreferredSize(new Dimension(340, 476));
        picture.setPreferredSize(new Dimension(340, 190));
        picture.setHorizontalAlignment(JLabel.CENTER);
        right.add(picture, BorderLayout.NORTH);
        right.add(new JScrollPane(eventText), BorderLayout.CENTER); // 文字太长时可以滚动
        right.add(buttons, BorderLayout.SOUTH);

        // ---- 底部日志 ----
        JScrollPane logPane = new JScrollPane(log);
        logPane.setPreferredSize(new Dimension(1040, 130));

        // 把四块放进窗口
        add(top, BorderLayout.NORTH);
        add(map, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
        add(logPane, BorderLayout.SOUTH);
        pack();                       // 按各部分的大小算出窗口大小
        setLocationRelativeTo(null);  // 窗口放在屏幕中间
    }

    /** 弹出开局窗口：输入名字、分配属性，填好后开始新的一局。 */
    public void start() {
        String[] names = {"STEM", "Humanities", "Resilience", "Family Wealth"};
        // 一直问，直到玩家分配的点数合法，或者点了取消
        while (true) {
            // 做一个两列的面板：左边是说明文字，右边是输入框或 1~5 的数字选择框（默认 3）
            JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
            // 第一行：名字输入框，默认填上一次的名字（第一次是 "Student"）
            JTextField nameField = new JTextField(game.playerName);
            panel.add(new JLabel("Your name"));
            panel.add(nameField);
            JSpinner[] spinners = new JSpinner[4];
            for (int i = 0; i < 4; i++) {
                spinners[i] = new JSpinner(new SpinnerNumberModel(3, 1, 5, 1));
                panel.add(new JLabel(names[i] + " (1-5)"));
                panel.add(spinners[i]);
            }
            // 对话框左边的图标用游戏里的学生头像（不传图标的话，Mac 上会显示 Java 自带的图标）
            int answer = JOptionPane.showConfirmDialog(null, panel,
                    "New Game (total at most " + Game.BUDGET + " points)", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE, icon("characters/student_portrait", 64, 64));
            if (answer != JOptionPane.OK_OPTION) {
                System.exit(0); // 点了取消或关掉对话框，就退出游戏
            }
            // 读出四个数字，加起来看有没有超过上限
            int[] a = new int[4];
            int total = 0;
            for (int i = 0; i < 4; i++) {
                a[i] = (Integer) spinners[i].getValue();
                total += a[i];
            }
            // 名字去掉前后空格；没填就还用 "Student"
            String name = nameField.getText().trim();
            if (name.length() == 0) {
                name = "Student";
            }
            if (total <= Game.BUDGET) {
                game.playerName = name; // 要在 newGame 之前设好，开局日志会用到名字
                game.newGame(a[0], a[1], a[2], a[3]);
                break;
            }
            JOptionPane.showMessageDialog(null, "Total " + total + " is more than " + Game.BUDGET + " points.",
                    "New Game", JOptionPane.PLAIN_MESSAGE, icon("characters/student_portrait", 64, 64));
        }
        setVisible(true);
        refresh();
    }

    /** 地图被点击时，MapPanel 会调用这里。 */
    public void moveTo(String locationId) {
        game.moveTo(locationId);
        refresh();
    }

    /** 按 Game 现在的状态，把整个界面重新画一遍。每按一次按钮都会调用。 */
    public void refresh() {
        // ---- 顶部左边：名字、时间，第二行是金钱（金钱没有上限，所以不用进度条） ----
        status.setText("<html><b>" + game.playerName + "  |  " + game.clock() + "</b><br>"
                + Game.STAT_NAMES[5] + " " + game.stat("money") + "</html>");

        // ---- 顶部右边：五个进度条，值和文字都按 Game 里的数值更新 ----
        for (int i = 0; i < bars.length; i++) {
            int value = game.stat(Game.STAT_KEYS[i]);
            bars[i].setValue(value);
            barLabels[i].setText(Game.STAT_NAMES[i] + " " + value);
        }

        // ---- 右边文字 ----
        eventText.setText("[ " + game.title + " ]\n\n" + game.text);

        // ---- 右上图片：事件中优先用这个地点的事件图，没有的话（或者自由时间）用地点照片 ----
        ImageIcon pic = null;
        if (game.phase != Game.FREE) {
            pic = icon("events/" + game.location, 330, 185);
        }
        if (pic == null) {
            pic = icon("locations/" + game.location, 330, 185);
        }
        picture.setIcon(pic);

        // ---- 按钮：先全部删掉，再按当前状态重新加 ----
        buttons.removeAll();
        if (game.phase == Game.FREE) {
            // 自由时间：每个还能做的任务一个按钮，再加上当前地点能做的事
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
            // 事件中：每个选项一个按钮，value 记住它是第几个
            ArrayList<Option> options = game.availableOptions();
            for (int i = 0; i < options.size(); i++) {
                addButton(options.get(i).text, "choose", "" + i);
            }
        } else if (game.phase == Game.RESULT) {
            addButton("Continue", "continue", "");
        } else {
            addButton("Play Again", "again", "");
        }

        // ---- 底部日志：ArrayDeque 从栈顶开始遍历，所以最新的一条在最上面 ----
        log.setText(String.join("\n", game.log));
        log.setCaretPosition(0); // 滚动到最上面

        validate(); // 按钮变了，让 Swing 重新排版
        repaint();  // 重画（包括地图）
    }

    /**
     * 加一个按钮。kind 说明按下去要做什么，value 是对应的任务 ID / 事件 ID / 选项序号。
     * 这样所有按钮共用同一段处理代码，不用为每种按钮写一个类。
     */
    private void addButton(String label, final String kind, final String value) {
        // 文字可能很长（任务名 + 地点 + 进度 / 质量），所以用 HTML 让它自动换行：
        // 先算出按钮面板的实际宽度，再把文字限制在这个宽度里。
        // 高度不写死，用文字排完之后自己的高度，这样不会被截成省略号。
        int wrap = buttons.getWidth() > 0 ? buttons.getWidth() - 40 : 300;
        if (wrap < 160) {
            wrap = 160;
        }
        // Swing 的 HTML 对 div 的 width 支持不好，用 <table width> 才能真正限制宽度并自动换行。
        String html = "<html><table width='" + wrap + "' cellpadding=0 cellspacing=0 border=0><tr><td>"
                + escape(label) + "</td></tr></table></html>";
        JButton b = new JButton(html);
        b.setAlignmentX(LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, b.getPreferredSize().height)); // 横向占满，高度自适应
        // 匿名内部类：按钮被点击时 Swing 会调用 actionPerformed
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
                    // 再来一局：先藏起窗口，重新分配属性
                    setVisible(false);
                    start();
                    return;
                }
                refresh();
            }
        });
        buttons.add(b);
    }

    /** HTML 里的 &amp; &lt; &gt; 要转义，否则任务名里有这些符号会显示错。 */
    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** 创建一个只读、自动换行的文字框。 */
    private static JTextArea textArea() {
        JTextArea a = new JTextArea();
        a.setEditable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        return a;
    }

    // ================= 图片 =================

    // 读过的图片存起来，下次直接用，不用每次都从硬盘读（key 是图片名字）
    private static HashMap<String, BufferedImage> images = new HashMap<String, BufferedImage>();

    /**
     * 读 resources/images 里的一张图片，name 不带扩展名，例如 "locations/dorm"。
     * 依次试 .jpg .jpeg .png；先在 JAR 里找，找不到再到项目文件夹里找。找不到返回 null。
     */
    public static BufferedImage image(String name) {
        if (images.containsKey(name)) {
            return images.get(name); // 读过了，直接返回
        }
        BufferedImage result = null;
        String[] extensions = {".jpg", ".jpeg", ".png"};
        for (int i = 0; i < extensions.length && result == null; i++) {
            try {
                InputStream in = MainFrame.class.getResourceAsStream("/images/" + name + extensions[i]);
                if (in != null) {
                    result = ImageIO.read(in);   // 在 JAR 里找到了
                    in.close();
                } else {
                    File file = new File("resources/images/" + name + extensions[i]);
                    if (file.isFile()) {
                        result = ImageIO.read(file); // 在项目文件夹里找到了
                    }
                }
            } catch (Exception e) {
                result = null; // 图片坏了就当没有，界面那里会留空
            }
        }
        images.put(name, result); // 找不到也记下来（存 null），下次就不用再找
        return result;
    }

    /** 把图片按原来的比例缩小，放进 w x h 的框里；没有图片返回 null。 */
    public static ImageIcon icon(String name, int w, int h) {
        BufferedImage img = image(name);
        if (img == null) {
            return null;
        }
        // 宽和高各自的缩放比例，取小的那个，保证整张图都放得下
        double k = Math.min((double) w / img.getWidth(), (double) h / img.getHeight());
        int newW = (int) (img.getWidth() * k);
        int newH = (int) (img.getHeight() * k);
        return new ImageIcon(img.getScaledInstance(newW, newH, Image.SCALE_SMOOTH));
    }
}
