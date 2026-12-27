package porter.awt.image;

import porter.awt.Graphics;
import porter.awt.Graphics2D;
import porter.awt.Image;

public class BufferedImage extends Image implements RenderedImage {
    public final int[] data;
    private final int w, h, type;

    public BufferedImage(int w, int h, int type) {
        this.w = w;
        this.h = h;
        this.type = type;
        data = new int[w * h];
    }

    public int getWidth() {
        return w;
    }

    public int getHeight() {
        return h;
    }

    public int getType() {
        return type;
    }

    public int getRGB(int x, int y) {
        return data[y * w + x];
    }

    public int[] getRGB(int x, int y, int cw, int ch, int[] out, int off, int scan) {
        if (out == null) out = new int[off + ch * scan];
        for (int i = 0; i < ch; i++)
            System.arraycopy(data, (y + i) * w + x, out, off + i * scan, cw);
        return out;
    }

    public void setRGB(int x, int y, int cw, int ch, int[] in, int off, int scan) {
        for (int i = 0; i < ch; i++)
            System.arraycopy(in, off + i * scan, data, (y + i) * w + x, cw);
    }

    public void setRGB(int x, int y, int c) {
        data[y * w + x] = c;
    }

    public int getTransparency() {
        return type == 1 ? 1 : 3;
    }

    public BufferedImage getSubimage(int x, int y, int cw, int ch) {
        BufferedImage b = new BufferedImage(cw, ch, type);
        for (int i = 0; i < ch; i++) System.arraycopy(data, (y + i) * w + x, b.data, i * cw, cw);
        return b;
    }

    public WritableRaster getRaster() {
        return new WritableRaster(data);
    }

    public Graphics2D createGraphics() {
        return new Pen(this);
    }

    public Graphics getGraphics() {
        return new Pen(this);
    }

    private static final class Pen extends Graphics2D {
        final BufferedImage img;

        Pen(BufferedImage img) {
            this.img = img;
        }

        public boolean drawImage(Image i, int x, int y, ImageObserver o) {
            BufferedImage s = (BufferedImage) i;
            return drawImage(i, x, y, x + s.w, y + s.h, 0, 0, s.w, s.h, o);
        }

        public boolean drawImage(Image i, int x, int y, int w, int h, ImageObserver o) {
            BufferedImage s = (BufferedImage) i;
            return drawImage(i, x, y, x + w, y + h, 0, 0, s.w, s.h, o);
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
            BufferedImage s = (BufferedImage) i;
            int dw = dx2 - dx1, dh = dy2 - dy1;
            for (int py = Math.max(0, Math.min(dy1, dy2));
                    py < Math.min(img.h, Math.max(dy1, dy2));
                    py++) {
                int sy = (int) Math.floor(sy1 + (py + 0.5 - dy1) * (sy2 - sy1) / dh);
                for (int px = Math.max(0, Math.min(dx1, dx2));
                        px < Math.min(img.w, Math.max(dx1, dx2));
                        px++) {
                    int sx = (int) Math.floor(sx1 + (px + 0.5 - dx1) * (sx2 - sx1) / dw);
                    if (sx < 0 || sy < 0 || sx >= s.w || sy >= s.h) continue;
                    int v = s.data[sy * s.w + sx] | (s.type == 1 ? 255 << 24 : 0);
                    if (v >>> 24 != 0) img.data[py * img.w + px] = v;
                }
            }
            return true;
        }
    }
}
