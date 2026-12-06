package week7.model;

/** 结局：综合分达到 minScore 就是这个结局（按分数从高到低检查）。 */
public class Ending {
    public final int minScore;
    public final String title;
    public final String text;

    public Ending(int minScore, String title, String text) {
        this.minScore = minScore;
        this.title = title;
        this.text = text;
    }
}
