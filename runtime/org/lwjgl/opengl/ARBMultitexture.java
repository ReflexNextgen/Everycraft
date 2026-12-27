package org.lwjgl.opengl;

import org.teavm.interop.Import;

public class ARBMultitexture {
    @Import(module = "gl", name = "activeTexture")
    public static native void glActiveTextureARB(int t);

    @Import(module = "gl", name = "clientActive")
    public static native void glClientActiveTextureARB(int t);

    @Import(module = "gl", name = "multiTex")
    public static native void glMultiTexCoord2fARB(int t, float x, float y);
}
