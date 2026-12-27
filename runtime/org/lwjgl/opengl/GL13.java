package org.lwjgl.opengl;

import org.teavm.interop.Import;

public class GL13 extends GL12 {
    @Import(module = "gl", name = "activeTexture")
    public static native void glActiveTexture(int t);

    @Import(module = "gl", name = "clientActive")
    public static native void glClientActiveTexture(int t);

    @Import(module = "gl", name = "multiTex")
    public static native void glMultiTexCoord2f(int t, float x, float y);
}
