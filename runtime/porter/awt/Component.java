package porter.awt;

import porter.JS;
import porter.awt.image.ImageObserver;

public class Component implements ImageObserver {
    public int getWidth() {
        return JS.width();
    }

    public int getHeight() {
        return JS.height();
    }

    public java.awt.Point getLocationOnScreen() {
        return new java.awt.Point(0, 0);
    }

    public void requestFocus() {}

    public void setPreferredSize(Dimension d) {}

    public void setMinimumSize(Dimension d) {}

    public void setFocusable(boolean b) {}

    public void setBackground(Color c) {}

    public void setFont(Font f) {}

    public void setVisible(boolean b) {}

    public void validate() {}

    public void addNotify() {}

    public void removeNotify() {}

    public void paint(Graphics g) {}

    public Graphics getGraphics() {
        return new Graphics();
    }

    public Container getParent() {
        return null;
    }
}
