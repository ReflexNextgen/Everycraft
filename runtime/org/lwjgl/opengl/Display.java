package org.lwjgl.opengl;

import org.lwjgl.LWJGLException;

import porter.JS;
import porter.Rt;
import porter.awt.Canvas;

public class Display {
    public static void create() throws LWJGLException {}

    public static void create(PixelFormat f) throws LWJGLException {}

    public static void destroy() {}

    public static DisplayMode getDisplayMode() {
        return new DisplayMode(JS.width(), JS.height());
    }

    public static DisplayMode getDesktopDisplayMode() {
        return getDisplayMode();
    }

    public static DisplayMode[] getAvailableDisplayModes() {
        return new DisplayMode[] {getDisplayMode()};
    }

    public static void setDisplayMode(DisplayMode m) {}

    public static void setFullscreen(boolean b) {}

    public static void setVSyncEnabled(boolean b) {}

    public static void setLocation(int x, int y) {}

    public static void setParent(Canvas c) {}

    public static void setTitle(String s) {
        JS.title(s);
    }

    public static boolean isActive() {
        return JS.visible() != 0;
    }

    public static int getWidth() {
        return JS.width();
    }

    public static int getHeight() {
        return JS.height();
    }

    public static boolean isCreated() {
        return true;
    }

    private static int lastW, lastH;

    public static boolean wasResized() {
        boolean b = lastW != JS.width() || lastH != JS.height();
        lastW = JS.width();
        lastH = JS.height();
        return b;
    }

    public static void setResizable(boolean b) {}

    public static int setIcon(java.nio.ByteBuffer[] b) {
        return 1;
    }

    public static void sync(int fps) {}

    public static void processMessages() {}

    public static boolean isCloseRequested() {
        return false;
    }

    public static void swapBuffers() {
        update();
    }

    public static void update() {
        Rt.frame();
    }
}
