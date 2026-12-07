package week7;

import java.util.ArrayList;

/**
 * 事件里的一个选项（界面上就是一个按钮）。
 * 选了以后会从 outcomes 里抽出一个结果。
 * 普通选项按每个结果的 chance 抽；
 * “表现类”选项（例如上台展示）按任务完成度抽，这时 outcomes 必须正好是 好、一般、差 三个。
 */
public class Option {
    public String text;             // 按钮上的文字
    public int money;               // 需要多少钱，钱不够这个按钮就不显示
    public String performanceTask;  // 表现类选项看哪个任务的完成度；普通选项是 null
    public ArrayList<Outcome> outcomes = new ArrayList<Outcome>(); // 可能出现的结果

    public Option(String text, int money, String performanceTask) {
        this.text = text;
        this.money = money;
        this.performanceTask = performanceTask;
    }
}
