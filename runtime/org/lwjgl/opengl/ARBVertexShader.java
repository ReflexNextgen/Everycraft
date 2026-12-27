package org.lwjgl.opengl;

import org.teavm.jso.JSBody;

public class ARBVertexShader {
    @JSBody(
            params = {"id", "s"},
            script = "return GLX.attribLoc(id, s);")
    private static native int attr(int id, String s);

    public static int glGetAttribLocationARB(int p, CharSequence s) {
        return attr(p, s.toString());
    }
}
