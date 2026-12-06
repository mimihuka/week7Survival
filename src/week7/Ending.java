package week7;

/** 结局：综合分达到 minScore 就是这个结局。story.txt 里按分数从高到低写。 */
public class Ending {
    public int minScore;
    public String title;
    public String text;

    public Ending(int minScore, String title, String text) {
        this.minScore = minScore;
        this.title = title;
        this.text = text;
    }
}
