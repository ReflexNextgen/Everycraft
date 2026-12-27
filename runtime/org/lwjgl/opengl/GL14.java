package org.lwjgl.opengl;

import org.teavm.interop.Import;

public class GL14 extends GL13 {
    @Import(module = "gl", name = "blendSeparate")
    public static native void glBlendFuncSeparate(int a, int b, int c, int d);

    @Import(module = "gl", name = "blendEquation")
    public static native void glBlendEquation(int m);

    @Import(module = "gl", name = "blendColor")
    public static native void glBlendColor(float r, float g, float b, float a);
}
