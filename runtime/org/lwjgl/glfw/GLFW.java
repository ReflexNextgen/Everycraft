package org.lwjgl.glfw;

import org.lwjgl.PointerBuffer;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.system.MemoryUtil;
import org.teavm.interop.Import;
import org.teavm.jso.JSBody;

import porter.JS;
import porter.Rt;

import java.nio.ByteBuffer;

public class GLFW {
    private static final int[] CODES = new int[256];
    private static final boolean[] HELD = new boolean[512];
    private static final long START = System.nanoTime();
    private static GLFWKeyCallbackI key;
    private static GLFWCharCallbackI ch;
    private static GLFWCharModsCallbackI chMods;
    private static GLFWCursorPosCallbackI pos;
    private static GLFWMouseButtonCallbackI button;
    private static GLFWScrollCallbackI scroll;
    private static GLFWFramebufferSizeCallbackI frame;
    private static GLFWWindowSizeCallbackI size;
    private static GLFWWindowFocusCallbackI focus;
    private static int w, h, x = -1, y = -1;
    private static boolean seen = true, sized;
    private static GLFWErrorCallback error;

    static {
        String s =
                " \uFFFF1234567890-=\uFFFF\uFFFFQWERTYUIOP[]\uFFFF\uFFFFASDFGHJKL;'`\uFFFF\\ZXCVBNM,./";
        for (int i = 2; i < s.length(); i++) if (s.charAt(i) != '\uFFFF') CODES[i] = s.charAt(i);
        int[] m = {
            1, 256, 14, 259, 15, 258, 28, 257, 29, 341, 42, 340, 54, 344, 55, 332, 56, 342, 57, 32,
            58, 280, 69, 282, 70, 281, 71, 327, 72, 328, 73, 329, 74, 333, 75, 324, 76, 325, 77,
            326, 78, 334, 79, 321, 80, 322, 81, 323, 82, 320, 83, 330, 87, 300, 88, 301, 156, 335,
            157, 345, 181, 331, 184, 346, 197, 284, 199, 268, 200, 265, 201, 266, 203, 263, 205,
            262, 207, 269, 208, 264, 209, 267, 210, 260, 211, 261, 219, 343
        };
        for (int i = 0; i < m.length; i += 2) CODES[m[i]] = m[i + 1];
        for (int i = 0; i < 10; i++) CODES[59 + i] = 290 + i;
    }

    @Import(module = "input", name = "screenX")
    private static native int screenX();

    @Import(module = "input", name = "screenY")
    private static native int screenY();

    @Import(module = "input", name = "warp")
    private static native void warp(double x, double y);

    @JSBody(
            params = "s",
            script =
                    "if (navigator.clipboard) navigator.clipboard.writeText(s).catch(() => {}); RT.input.copy(s);")
    private static native void copy(String s);

    private static int mods() {
        return (HELD[340] || HELD[344] ? 1 : 0)
                | (HELD[341] || HELD[345] ? 2 : 0)
                | (HELD[342] || HELD[346] ? 4 : 0);
    }

    public static boolean glfwInit() {
        return true;
    }

    public static void glfwTerminate() {}

    public static void glfwDefaultWindowHints() {}

    public static void glfwWindowHint(int a, int b) {}

    public static long glfwCreateWindow(int a, int b, CharSequence t, long m, long s) {
        w = JS.width();
        h = JS.height();
        glfwSetWindowTitle(1, t);
        Keyboard.enableRepeatEvents(true);
        return 1;
    }

    public static void glfwDestroyWindow(long a) {}

    public static boolean glfwWindowShouldClose(long a) {
        return false;
    }

    public static void glfwMakeContextCurrent(long a) {}

    public static long glfwGetCurrentContext() {
        return 1;
    }

    public static int glfwGetError(PointerBuffer b) {
        return 0;
    }

    public static double glfwGetTime() {
        return (System.nanoTime() - START) / 1e9;
    }

    public static void glfwSwapInterval(int n) {}

    public static void glfwSwapBuffers(long a) {
        Rt.frame();
    }

    public static void glfwWaitEventsTimeout(double s) {
        glfwPollEvents();
        try {
            Rt.sleep((long) (s * 1000));
        } catch (InterruptedException e) {
            return;
        }
    }

    public static void glfwPollEvents() {
        if (w != JS.width() || h != JS.height()) {
            w = JS.width();
            h = JS.height();
            if (frame != null) frame.invoke(1, w, h);
            if (size != null) size.invoke(1, w, h);
        }
        if (!sized && size != null) {
            sized = true;
            size.invoke(1, w, h);
        }
        boolean now = JS.visible() != 0;
        if (now != seen) {
            seen = now;
            if (focus != null) focus.invoke(1, now);
        }
        while (Keyboard.next()) {
            int k = Keyboard.getEventKey(),
                    c = k > 0 && k < 256 ? CODES[k] : 0,
                    g = Keyboard.getEventCharacter();
            boolean on = Keyboard.getEventKeyState();
            if (c == 0) c = -1;
            int act = !on ? 0 : c > 0 && HELD[c] ? 2 : 1;
            if (c > 0) HELD[c] = on;
            if (key != null) key.invoke(1, c, k, act, mods());
            if (!on || g < 32 || g == 127 || (mods() & 2) != 0) continue;
            if (ch != null) ch.invoke(1, g);
            if (chMods != null) chMods.invoke(1, g, mods());
        }
        while (Mouse.next()) {
            move();
            int b = Mouse.getEventButton(), d = Mouse.getEventDWheel();
            if (b >= 0 && button != null)
                button.invoke(1, b, Mouse.getEventButtonState() ? 1 : 0, mods());
            if (d != 0 && scroll != null) scroll.invoke(1, 0, d / 120.0);
        }
        move();
    }

    private static void move() {
        int nx = screenX(), ny = screenY();
        if (nx == x && ny == y) return;
        x = nx;
        y = ny;
        if (pos != null) pos.invoke(1, x, y);
    }

    public static int glfwGetKey(long a, int k) {
        return k > 0 && k < 512 && HELD[k] ? 1 : 0;
    }

    public static int glfwGetMouseButton(long a, int b) {
        return Mouse.isButtonDown(b) ? 1 : 0;
    }

    public static String glfwGetKeyName(int k, int scan) {
        return k > 32 && k < 128 ? String.valueOf((char) k).toLowerCase() : null;
    }

    public static int glfwGetKeyScancode(int k) {
        return k;
    }

    public static void glfwSetInputMode(long a, int m, int v) {
        if (m != 208897) return;
        Mouse.setGrabbed(v == 212995);
        x = screenX();
        y = screenY();
    }

    public static boolean glfwRawMouseMotionSupported() {
        return false;
    }

    public static void glfwSetCursorPos(long a, double px, double py) {
        warp(px, py);
        x = screenX();
        y = screenY();
    }

    public static String glfwGetClipboardString(long a) {
        return JS.clipboard();
    }

    public static void glfwSetClipboardString(long a, ByteBuffer b) {
        copy(MemoryUtil.memUTF8(MemoryUtil.memAddress(b)));
    }

    public static void glfwSetClipboardString(long a, CharSequence s) {
        copy(s.toString());
    }

    public static void glfwSetWindowTitle(long a, CharSequence s) {
        JS.title(s.toString());
    }

    public static void glfwSetWindowIcon(long a, GLFWImage.Buffer b) {}

    public static void glfwSetWindowMonitor(
            long a, long m, int px, int py, int nw, int nh, int r) {}

    public static long glfwGetWindowMonitor(long a) {
        return 0;
    }

    public static long glfwGetPrimaryMonitor() {
        return 1;
    }

    public static PointerBuffer glfwGetMonitors() {
        return PointerBuffer.allocateDirect(1).put(0, 1);
    }

    public static GLFWVidMode glfwGetVideoMode(long m) {
        return new GLFWVidMode();
    }

    public static GLFWVidMode.Buffer glfwGetVideoModes(long m) {
        return new GLFWVidMode.Buffer();
    }

    private static void pair(int[] a, int[] b, int p, int q) {
        a[0] = p;
        b[0] = q;
    }

    public static void glfwGetMonitorPos(long m, int[] a, int[] b) {
        pair(a, b, 0, 0);
    }

    public static void glfwGetWindowPos(long m, int[] a, int[] b) {
        pair(a, b, 0, 0);
    }

    public static void glfwGetFramebufferSize(long m, int[] a, int[] b) {
        pair(a, b, JS.width(), JS.height());
    }

    public static void glfwGetWindowSize(long m, int[] a, int[] b) {
        pair(a, b, JS.width(), JS.height());
    }

    public static GLFWErrorCallback glfwSetErrorCallback(GLFWErrorCallbackI c) {
        GLFWErrorCallback old = error;
        error = c == null ? null : GLFWErrorCallback.create(c);
        return old;
    }

    public static GLFWMonitorCallback glfwSetMonitorCallback(GLFWMonitorCallbackI c) {
        return null;
    }

    public static GLFWDropCallback glfwSetDropCallback(long a, GLFWDropCallbackI c) {
        return null;
    }

    public static GLFWWindowPosCallback glfwSetWindowPosCallback(long a, GLFWWindowPosCallbackI c) {
        return null;
    }

    public static GLFWCursorEnterCallback glfwSetCursorEnterCallback(
            long a, GLFWCursorEnterCallbackI c) {
        return null;
    }

    public static GLFWKeyCallback glfwSetKeyCallback(long a, GLFWKeyCallbackI c) {
        key = c;
        return null;
    }

    public static GLFWCharCallback glfwSetCharCallback(long a, GLFWCharCallbackI c) {
        ch = c;
        return null;
    }

    public static GLFWCharModsCallback glfwSetCharModsCallback(long a, GLFWCharModsCallbackI c) {
        chMods = c;
        return null;
    }

    public static GLFWCursorPosCallback glfwSetCursorPosCallback(long a, GLFWCursorPosCallbackI c) {
        pos = c;
        return null;
    }

    public static GLFWMouseButtonCallback glfwSetMouseButtonCallback(
            long a, GLFWMouseButtonCallbackI c) {
        button = c;
        return null;
    }

    public static GLFWScrollCallback glfwSetScrollCallback(long a, GLFWScrollCallbackI c) {
        scroll = c;
        return null;
    }

    public static GLFWFramebufferSizeCallback glfwSetFramebufferSizeCallback(
            long a, GLFWFramebufferSizeCallbackI c) {
        frame = c;
        return null;
    }

    public static GLFWWindowSizeCallback glfwSetWindowSizeCallback(
            long a, GLFWWindowSizeCallbackI c) {
        size = c;
        sized = false;
        return null;
    }

    public static GLFWWindowFocusCallback glfwSetWindowFocusCallback(
            long a, GLFWWindowFocusCallbackI c) {
        focus = c;
        return null;
    }
}
