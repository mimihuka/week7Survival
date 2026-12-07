package week7;

import java.util.ArrayList;

/**
 * 地图上的一个地点，例如宿舍、图书馆。
 * x, y, w, h 是它在 1000 x 680 大小的地图上的位置和大小，画的时候再按窗口缩放。
 */
public class Location {
    public String id;    // 例如 "dorm"，也是图片的文件名
    public String name;  // 例如 "Dorm"
    public int x, y, w, h;
    // 在这里能做的事，存的是事件 ID，例如宿舍有 "E_SLEEP" 和 "E_REST"
    public ArrayList<String> actions = new ArrayList<String>();

    public Location(String id, String name, int x, int y, int w, int h) {
        this.id = id;
        this.name = name;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }
}
