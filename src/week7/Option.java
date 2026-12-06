package week7;

import java.util.ArrayList;

/**
 * 事件里的一个按钮。普通选项按每个结果的 chance 抽一个结果。
 * 如果写了 performanceTask，就是“表现类”选项：按任务完成度抽 好/一般/差（outcomes 依次放这三个）。
 */
public class Option {
    public String text;
    public int money;               // 钱不够就不显示这个选项
    public String performanceTask;  // null 表示普通选项
    public ArrayList<Outcome> outcomes = new ArrayList<Outcome>();

    public Option(String text, int money, String performanceTask) {
        this.text = text;
        this.money = money;
        this.performanceTask = performanceTask;
    }
}
