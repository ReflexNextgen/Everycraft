package org.lwjgl.util.tinyfd;

import org.lwjgl.PointerBuffer;
import org.teavm.jso.JSBody;

public class TinyFileDialogs {
    @JSBody(params = "s", script = "alert(s);")
    private static native void alert(String s);

    public static boolean tinyfd_messageBox(
            CharSequence t, CharSequence m, CharSequence kind, CharSequence icon, boolean b) {
        alert(t + "\n" + m);
        return true;
    }

    public static String tinyfd_openFileDialog(
            CharSequence t, CharSequence path, PointerBuffer f, CharSequence d, boolean many) {
        return null;
    }
}
