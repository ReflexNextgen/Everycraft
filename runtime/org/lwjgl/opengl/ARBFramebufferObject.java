package org.lwjgl.opengl;

import org.teavm.interop.Import;

public class ARBFramebufferObject {
    @Import(module = "gl", name = "bindFb")
    public static native void glBindFramebuffer(int t, int id);

    @Import(module = "gl", name = "bindRb")
    public static native void glBindRenderbuffer(int t, int id);

    @Import(module = "gl", name = "checkFb")
    public static native int glCheckFramebufferStatus(int t);

    @Import(module = "gl", name = "deleteFb")
    public static native void glDeleteFramebuffers(int id);

    @Import(module = "gl", name = "deleteRb")
    public static native void glDeleteRenderbuffers(int id);

    @Import(module = "gl", name = "fbRb")
    public static native void glFramebufferRenderbuffer(int t, int a, int r, int id);

    @Import(module = "gl", name = "fbTex")
    public static native void glFramebufferTexture2D(int t, int a, int k, int id, int l);

    @Import(module = "gl", name = "genFb")
    public static native int glGenFramebuffers();

    @Import(module = "gl", name = "genRb")
    public static native int glGenRenderbuffers();

    @Import(module = "gl", name = "rbStorage")
    public static native void glRenderbufferStorage(int t, int f, int w, int h);

    @Import(module = "gl", name = "blitFb")
    public static native void glBlitFramebuffer(
            int a, int b, int c, int d, int e, int f, int g, int h, int m, int k);

    public static int glGetFramebufferAttachmentParameteri(int t, int a, int p) {
        return 0;
    }
}
