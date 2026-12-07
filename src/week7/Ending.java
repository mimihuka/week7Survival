package week7;

/** 一个结局。综合分达到 minScore 就可以拿到这个结局。 */
public class Ending {
    public int minScore;  // 最低分数要求
    public String title;  // 结局标题
    public String text;   // 结局文字

    public Ending(int minScore, String title, String text) {
        this.minScore = minScore;
        this.title = title;
        this.text = text;
    }
}
