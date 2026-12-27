package porter.awt;

import porter.awt.image.ImageObserver;

public class Graphics {
    public void setColor(Color c) {}

    public Font getFont() {
        return new Font("Dialog", 0, 12);
    }

    public void setFont(Font f) {}

    public void fillRect(int x, int y, int w, int h) {}

    public void drawString(String s, int x, int y) {}

    public FontMetrics getFontMetrics() {
        return new FontMetrics();
    }

    public boolean drawImage(Image i, int x, int y, ImageObserver o) {
        return true;
    }

    public boolean drawImage(Image i, int x, int y, int w, int h, ImageObserver o) {
        return true;
    }

    public boolean drawImage(
            Image i,
            int dx1,
            int dy1,
            int dx2,
            int dy2,
            int sx1,
            int sy1,
            int sx2,
            int sy2,
            ImageObserver o) {
        return true;
    }

    public void dispose() {}
}
