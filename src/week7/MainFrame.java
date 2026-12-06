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
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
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

/** 唯一的游戏窗口：上面是时间和数值，左边地图，右边图片、事件文字和按钮，下面是日志。 */
public class MainFrame extends JFrame {
    public Game game;
    private JLabel status = new JLabel();
    private MapPanel map;
    private JLabel picture = new JLabel();
    private JTextArea eventText = textArea();
    private JPanel buttons = new JPanel();
    private JTextArea log = textArea();

    public MainFrame(Game game) {
        super("Week 7 Survival Trial");
        this.game = game;
        map = new MapPanel(this);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        status.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        status.setText("<html>时间<br>数值</html>"); // 先放两行字，让 pack() 留出足够的高度
        status.setIcon(icon("characters/student_portrait", 44, 44));
        BufferedImage seal = image("ui/campus_seal");
        if (seal != null) {
            setIconImage(seal);
        }
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS));

        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setPreferredSize(new Dimension(340, 476));
        picture.setPreferredSize(new Dimension(340, 190));
        picture.setHorizontalAlignment(JLabel.CENTER);
        right.add(picture, BorderLayout.NORTH);
        right.add(new JScrollPane(eventText), BorderLayout.CENTER);
        right.add(buttons, BorderLayout.SOUTH);

        JScrollPane logPane = new JScrollPane(log);
        logPane.setPreferredSize(new Dimension(1040, 130));

        add(status, BorderLayout.NORTH);
        add(map, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
        add(logPane, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(null);
    }

    /** 弹出属性分配窗口，然后开始新的一局。 */
    public void start() {
        String[] names = {"理科能力", "文科能力", "心理韧性", "家庭经济"};
        while (true) {
            JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
            JSpinner[] spinners = new JSpinner[4];
            for (int i = 0; i < 4; i++) {
                spinners[i] = new JSpinner(new SpinnerNumberModel(3, 1, 5, 1));
                panel.add(new JLabel(names[i] + "（1-5）"));
                panel.add(spinners[i]);
            }
            int answer = JOptionPane.showConfirmDialog(null, panel,
                    "分配属性：总计不超过 " + Game.BUDGET + " 点", JOptionPane.OK_CANCEL_OPTION);
            if (answer != JOptionPane.OK_OPTION) {
                System.exit(0);
            }
            int[] a = new int[4];
            int total = 0;
            for (int i = 0; i < 4; i++) {
                a[i] = (Integer) spinners[i].getValue();
                total += a[i];
            }
            if (total <= Game.BUDGET) {
                game.newGame(a[0], a[1], a[2], a[3]);
                break;
            }
            JOptionPane.showMessageDialog(null, "总点数 " + total + " 超过了 " + Game.BUDGET + " 点。");
        }
        setVisible(true);
        refresh();
    }

    public void moveTo(String locationId) {
        game.moveTo(locationId);
        refresh();
    }

    /** 按游戏当前的状态重画整个界面。 */
    public void refresh() {
        String top = "<html><b>" + game.clock() + "</b>　下一项：" + game.nextScheduleText() + "<br>";
        for (int i = 0; i < Game.STAT_KEYS.length; i++) {
            top += Game.STAT_NAMES[i] + " " + game.stat(Game.STAT_KEYS[i]) + "　";
        }
        status.setText(top + "</html>");
        eventText.setText("【" + game.title + "】\n\n" + game.text);

        // 自由时间显示地点照片；事件中优先显示这个地点的事件插图
        ImageIcon pic = null;
        if (game.phase != Game.FREE) {
            pic = icon("events/" + game.location, 330, 185);
        }
        if (pic == null) {
            pic = icon("locations/" + game.location, 330, 185);
        }
        picture.setIcon(pic);

        buttons.removeAll();
        if (game.phase == Game.FREE) {
            for (Task t : game.tasks) {
                if (t.canWork()) {
                    addButton(t.name + "（" + game.story.location(t.locationId).name + "，进度 "
                            + t.progress + " / 质量 " + t.quality + "）", "task", t.id);
                }
            }
            for (String id : game.story.location(game.location).actions) {
                addButton(game.story.events.get(id).title, "action", id);
            }
        } else if (game.phase == Game.OPTION) {
            ArrayList<Option> options = game.availableOptions();
            for (int i = 0; i < options.size(); i++) {
                addButton(options.get(i).text, "choose", "" + i);
            }
        } else if (game.phase == Game.RESULT) {
            addButton("继续", "continue", "");
        } else {
            addButton("再来一局", "again", "");
        }

        String lines = "";
        for (String line : game.log) {
            lines += line + "\n";
        }
        log.setText(lines);
        log.setCaretPosition(0);
        validate();
        repaint();
    }

    /** 加一个按钮。kind 说明按下去做什么，value 是对应的任务 ID / 事件 ID / 选项序号。 */
    private void addButton(String label, final String kind, final String value) {
        JButton b = new JButton(label);
        b.setAlignmentX(LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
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
                    setVisible(false);
                    start();
                    return;
                }
                refresh();
            }
        });
        buttons.add(b);
    }

    private static JTextArea textArea() {
        JTextArea a = new JTextArea();
        a.setEditable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        return a;
    }

    // ---------------- 图片 ----------------

    private static HashMap<String, BufferedImage> images = new HashMap<String, BufferedImage>();

    /** 读 resources/images 里的图片（name 不带扩展名，例如 "locations/dorm"），读过的存在 HashMap 里。找不到返回 null。 */
    public static BufferedImage image(String name) {
        if (images.containsKey(name)) {
            return images.get(name);
        }
        BufferedImage result = null;
        String[] extensions = {".jpg", ".jpeg", ".png"};
        for (int i = 0; i < extensions.length && result == null; i++) {
            try {
                InputStream in = MainFrame.class.getResourceAsStream("/images/" + name + extensions[i]);
                if (in != null) {
                    result = ImageIO.read(in);
                    in.close();
                } else {
                    File file = new File("resources/images/" + name + extensions[i]);
                    if (file.isFile()) {
                        result = ImageIO.read(file);
                    }
                }
            } catch (Exception e) {
                result = null; // 图片坏了就当没有
            }
        }
        images.put(name, result);
        return result;
    }

    /** 把图片按比例缩小到不超过 w x h；没有图片返回 null。 */
    public static ImageIcon icon(String name, int w, int h) {
        BufferedImage img = image(name);
        if (img == null) {
            return null;
        }
        double k = Math.min((double) w / img.getWidth(), (double) h / img.getHeight());
        return new ImageIcon(img.getScaledInstance((int) (img.getWidth() * k), (int) (img.getHeight() * k), Image.SCALE_SMOOTH));
    }
}
