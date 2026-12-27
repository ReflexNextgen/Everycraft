package org.lwjgl.opengl;

import org.teavm.interop.Import;

public class EXTFramebufferBlit {
    @Import(module = "gl", name = "blitFb")
    public static native void glBlitFramebufferEXT(
            int a, int b, int c, int d, int e, int f, int g, int h, int m, int k);
}
