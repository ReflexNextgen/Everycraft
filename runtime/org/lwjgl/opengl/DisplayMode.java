package org.lwjgl.opengl;

public class DisplayMode {
    private final int w, h;

    public DisplayMode(int w, int h) {
        this.w = w;
        this.h = h;
    }

    public int getWidth() {
        return w;
    }

    public int getHeight() {
        return h;
    }

    public int getBitsPerPixel() {
        return 32;
    }

    public int getFrequency() {
        return 60;
    }
}
