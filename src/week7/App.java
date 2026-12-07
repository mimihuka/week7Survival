package week7;

import javax.swing.JOptionPane;

/** 程序入口。运行 java -jar Week7SurvivalTrial.jar 时从这里的 main 开始。 */
public class App {
    public static void main(String[] args) {
        // 1. 读剧情文件。文件找不到或者写错了，就弹窗告诉玩家原因，然后结束程序
        Story story;
        try {
            story = Story.load();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Could not read story file story.txt:\n" + e.getMessage(),
                    "Cannot start", JOptionPane.ERROR_MESSAGE);
            return;
        }
        // 2. 创建游戏和窗口，start() 会先弹出属性分配框，再开始第一局
        Game game = new Game(story);
        MainFrame frame = new MainFrame(game);
        frame.start();
    }
}
