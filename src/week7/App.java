package week7;

import week7.content.Content;
import week7.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** 程序入口：先读取 story.json，出错就弹窗说明；然后在 Swing 事件线程里打开主窗口。 */
public class App {
    public static void main(String[] args) {
        try {
            Content.endings();
        } catch (Throwable e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            JOptionPane.showMessageDialog(null, "剧情文件 story.json 有问题：\n" + cause.getMessage(),
                    "无法启动", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new MainFrame().start();
            }
        });
    }
}
