package week7;

import java.util.ArrayList;

/**
 * A location on the map, such as the dorm or the library.
 * x, y, w, h are its position and size on a 1000 x 680 map; drawing scales them to the window.
 */
public class Location {
    public String id;    // e.g. "dorm"; also the image file name
    public String name;  // e.g. "Dorm"
    public int x, y, w, h;
    // Things the player can do here, stored as event IDs, e.g. the dorm has "E_REST"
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
