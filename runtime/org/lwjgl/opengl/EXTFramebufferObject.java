package org.lwjgl.opengl;

import org.teavm.interop.Import;

public class EXTFramebufferObject {
    @Import(module = "gl", name = "bindFb")
    public static native void glBindFramebufferEXT(int t, int id);

    @Import(module = "gl", name = "bindRb")
    public static native void glBindRenderbufferEXT(int t, int id);

    @Import(module = "gl", name = "checkFb")
    public static native int glCheckFramebufferStatusEXT(int t);

    @Import(module = "gl", name = "deleteFb")
    public static native void glDeleteFramebuffersEXT(int id);

    @Import(module = "gl", name = "deleteRb")
    public static native void glDeleteRenderbuffersEXT(int id);

    @Import(module = "gl", name = "fbRb")
    public static native void glFramebufferRenderbufferEXT(int t, int a, int r, int id);

    @Import(module = "gl", name = "fbTex")
    public static native void glFramebufferTexture2DEXT(int t, int a, int k, int id, int l);

    @Import(module = "gl", name = "genFb")
    public static native int glGenFramebuffersEXT();

    @Import(module = "gl", name = "genRb")
    public static native int glGenRenderbuffersEXT();

    @Import(module = "gl", name = "rbStorage")
    public static native void glRenderbufferStorageEXT(int t, int f, int w, int h);

    public static int glGetFramebufferAttachmentParameteriEXT(int t, int a, int p) {
        return 0;
    }
}
