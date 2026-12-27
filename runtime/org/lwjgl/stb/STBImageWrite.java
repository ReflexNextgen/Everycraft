package org.lwjgl.stb;

import org.lwjgl.system.MemoryUtil;

import porter.imageio.Png;

import java.io.IOException;
import java.nio.ByteBuffer;

public class STBImageWrite {
    private static boolean write(
            STBIWriteCallbackI f, long user, int w, int h, int c, long a, int stride) {
        byte[] b;
        try {
            int row = stride == 0 ? w * c : stride;
            b = Png.encode(w, h, c, y -> MemoryUtil.bytes(a + (long) y * row, w * c));
        } catch (IOException e) {
            return false;
        }
        ByteBuffer m = MemoryUtil.memAlloc(b.length);
        m.put(b);
        f.invoke(user, MemoryUtil.memAddress(m) - b.length, b.length);
        MemoryUtil.memFree(m);
        return true;
    }

    public static boolean stbi_write_png_to_func(
            STBIWriteCallbackI f, long user, int w, int h, int c, ByteBuffer b, int stride) {
        return write(f, user, w, h, c, MemoryUtil.memAddress(b), stride);
    }

    public static int nstbi_write_png_to_func(
            long f, long user, int w, int h, int c, long a, int stride) {
        return write(
                        (STBIWriteCallbackI) org.lwjgl.system.Callback.get(f),
                        user,
                        w,
                        h,
                        c,
                        a,
                        stride)
                ? 1
                : 0;
    }
}
