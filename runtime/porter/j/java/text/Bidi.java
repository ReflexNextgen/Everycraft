package porter.j.java.text;

public final class Bidi {
    private final int length;
    private final boolean rtl;

    public Bidi(String s, int flags) {
        length = s.length();
        char[] c = s.toCharArray();
        rtl = flags == 1 || flags == -1 && requiresBidi(c, 0, c.length);
    }

    public static boolean requiresBidi(char[] c, int from, int to) {
        for (int i = from; i < to; i++)
            if (c[i] >= 0x590 && c[i] <= 0x8FF
                    || c[i] >= 0xFB1D && c[i] <= 0xFDFF
                    || c[i] >= 0xFE70 && c[i] <= 0xFEFC) return true;
        return false;
    }

    public int getRunCount() {
        return 1;
    }

    public int getRunLevel(int i) {
        return rtl ? 1 : 0;
    }

    public int getRunStart(int i) {
        return 0;
    }

    public int getRunLimit(int i) {
        return length;
    }

    public boolean isLeftToRight() {
        return !rtl;
    }

    public boolean isRightToLeft() {
        return rtl;
    }

    public boolean isMixed() {
        return false;
    }

    public boolean baseIsLeftToRight() {
        return !rtl;
    }

    public static void reorderVisually(byte[] levels, int ls, Object[] o, int os, int n) {
        int max = 0;
        for (int i = 0; i < n; i++) max = Math.max(max, levels[ls + i]);
        for (int l = max; l > 0; l--)
            for (int i = 0; i < n; i++) {
                int s = i;
                while (i < n && levels[ls + i] >= l) i++;
                for (int a = s, b = i - 1; a < b; a++, b--) {
                    Object t = o[os + a];
                    o[os + a] = o[os + b];
                    o[os + b] = t;
                }
            }
    }
}
