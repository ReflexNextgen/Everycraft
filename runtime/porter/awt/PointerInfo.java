package porter.awt;

import java.awt.Point;

public class PointerInfo {
    public Point getLocation() {
        return new Point(MouseInfo.screenX(), MouseInfo.screenY());
    }
}
