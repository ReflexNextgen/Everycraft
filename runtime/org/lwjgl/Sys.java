package org.lwjgl;

import org.teavm.jso.JSBody;

public class Sys {
    public static String getVersion() {
        return "2.9.0";
    }

    public static long getTimerResolution() {
        return 1000;
    }

    public static long getTime() {
        return System.currentTimeMillis();
    }

    @JSBody(params = "u", script = "window.open(u, '_blank'); return true;")
    public static native boolean openURL(String u);
}
