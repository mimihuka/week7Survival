package week7;

import java.util.ArrayList;

/** 地图上的一个地点：在 1000 x 680 地图上的矩形，以及在这里能做的事（事件 ID）。 */
public class Location {
    public String id;
    public String name;
    public int x, y, w, h;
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
