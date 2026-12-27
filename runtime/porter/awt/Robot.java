package porter.awt;

import org.teavm.interop.Import;

public class Robot {
    @Import(module = "input", name = "warp")
    private static native void warp(int x, int y);

    public void mouseMove(int x, int y) {
        warp(x, y);
    }
}
