package org.lwjgl.input;

import org.teavm.interop.Import;

public class Mouse {
    public static void create() {}

    public static void destroy() {}

    public static void poll() {}

    public static boolean isInsideWindow() {
        return true;
    }

    @Import(module = "input", name = "dwheel")
    public static native int getDWheel();

    public static boolean isCreated() {
        return true;
    }

    public static Cursor setNativeCursor(Cursor c) {
        return null;
    }

    public static void setCursorPosition(int x, int y) {}

    public static String getButtonName(int b) {
        return "BUTTON" + b;
    }

    @Import(module = "input", name = "grab")
    public static native void setGrabbed(boolean b);

    @Import(module = "input", name = "mouseNext")
    public static native boolean next();

    @Import(module = "input", name = "mouseBtn")
    public static native int getEventButton();

    @Import(module = "input", name = "mouseDown")
    public static native boolean getEventButtonState();

    @Import(module = "input", name = "mouseWheel")
    public static native int getEventDWheel();

    @Import(module = "input", name = "mouseEX")
    public static native int getEventX();

    @Import(module = "input", name = "mouseEY")
    public static native int getEventY();

    @Import(module = "input", name = "isBtn")
    public static native boolean isButtonDown(int b);

    @Import(module = "input", name = "x")
    public static native int getX();

    @Import(module = "input", name = "y")
    public static native int getY();

    @Import(module = "input", name = "dx")
    public static native int getDX();

    @Import(module = "input", name = "dy")
    public static native int getDY();
}
