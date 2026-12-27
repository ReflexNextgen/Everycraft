package porter.awt;

public class Font {
    private final String name;
    private final int style, size;

    public Font(String n, int s, int z) {
        name = n;
        style = s;
        size = z;
    }

    public String getName() {
        return name;
    }

    public int getStyle() {
        return style;
    }

    public int getSize() {
        return size;
    }
}
