package porter.awt;

public class Color {
    public static final Color BLACK = new Color(0),
            WHITE = new Color(0xffffff),
            red = new Color(0xff0000);
    private final int rgb;

    public Color(int rgb) {
        this.rgb = 255 << 24 | rgb;
    }

    public Color(int rgb, boolean alpha) {
        this.rgb = rgb;
    }

    public int getRGB() {
        return rgb;
    }

    public static Color getHSBColor(float h, float s, float b) {
        return new Color(HSBtoRGB(h, s, b));
    }

    public static int HSBtoRGB(float h, float s, float v) {
        float k = (h - (float) Math.floor(h)) * 6, f = k - (int) k;
        float p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f)), r, g, b;
        switch ((int) k) {
            case 0:
                r = v;
                g = t;
                b = p;
                break;
            case 1:
                r = q;
                g = v;
                b = p;
                break;
            case 2:
                r = p;
                g = v;
                b = t;
                break;
            case 3:
                r = p;
                g = q;
                b = v;
                break;
            case 4:
                r = t;
                g = p;
                b = v;
                break;
            default:
                r = v;
                g = p;
                b = q;
        }
        return 255 << 24
                | (int) (r * 255 + 0.5f) << 16
                | (int) (g * 255 + 0.5f) << 8
                | (int) (b * 255 + 0.5f);
    }
}
