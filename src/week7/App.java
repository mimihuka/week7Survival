package week7;

import javax.swing.JOptionPane;

/** 程序入口：读取剧情文件，出错就弹窗说明；然后打开游戏窗口。 */
public class App {
    public static void main(String[] args) {
        Story story;
        try {
            story = Story.load();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "剧情文件 story.txt 有问题：\n" + e.getMessage(),
                    "无法启动", JOptionPane.ERROR_MESSAGE);
            return;
        }
        new MainFrame(new Game(story)).start();
    }
}
