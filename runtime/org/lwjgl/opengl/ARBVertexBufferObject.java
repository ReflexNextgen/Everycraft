package org.lwjgl.opengl;

import org.teavm.classlib.java.nio.TNative;
import org.teavm.interop.Import;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

public class ARBVertexBufferObject {
    @Import(module = "gl", name = "genBuffer")
    private static native int gen();

    @Import(module = "gl", name = "deleteBuffer")
    private static native void delete(int id);

    @Import(module = "gl", name = "bufferData")
    private static native void data(int t, int n, int a, int u);

    @Import(module = "gl", name = "bindBuffer")
    public static native void glBindBufferARB(int t, int id);

    public static int glGenBuffersARB() {
        return gen();
    }

    public static void glGenBuffersARB(IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) b.put(i, gen());
    }

    public static void glDeleteBuffersARB(int id) {
        delete(id);
    }

    public static void glDeleteBuffersARB(IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) delete(b.get(i));
    }

    public static void glBufferDataARB(int t, ByteBuffer b, int u) {
        data(t, b.remaining(), TNative.base(b) + b.position(), u);
    }

    public static void glBufferDataARB(int t, long n, int u) {
        data(t, (int) n, 0, u);
    }
}
