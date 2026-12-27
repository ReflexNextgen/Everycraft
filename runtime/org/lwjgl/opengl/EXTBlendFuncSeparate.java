package org.lwjgl.opengl;

import org.teavm.interop.Import;

public class EXTBlendFuncSeparate {
    @Import(module = "gl", name = "blendSeparate")
    public static native void glBlendFuncSeparateEXT(int a, int b, int c, int d);
}
