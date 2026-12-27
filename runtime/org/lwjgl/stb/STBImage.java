package org.lwjgl.stb;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import porter.awt.image.BufferedImage;
import porter.imageio.ImageIO;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

public class STBImage {
    private static String error;

    public static String stbi_failure_reason() {
        return error;
    }

    public static ByteBuffer stbi_load_from_memory(
            ByteBuffer b, IntBuffer w, IntBuffer h, IntBuffer n, int want) {
        BufferedImage i;
        try {
            i =
                    ImageIO.read(
                            new ByteArrayInputStream(
                                    MemoryUtil.bytes(MemoryUtil.memAddress(b), b.remaining())));
        } catch (IOException | RuntimeException e) {
            error = e.toString();
            return null;
        }
        if (i == null) {
            error = "unknown image type";
            return null;
        }
        int c = want == 0 ? 4 : want, len = i.data.length;
        w.put(w.position(), i.getWidth());
        h.put(h.position(), i.getHeight());
        n.put(n.position(), 4);
        ByteBuffer o = MemoryUtil.memAlloc(len * c);
        long a = MemoryUtil.memAddress(o);
        for (int k = 0; k < len; k++) {
            int p = i.data[k], s = p & 0xFF00FF00 | p >> 16 & 255 | (p & 255) << 16;
            if (c == 4) MemoryUtil.memPutInt(a + k * 4L, s);
            else
                for (int x = 0; x < c; x++)
                    MemoryUtil.memPutByte(
                            a + k * (long) c + x,
                            (byte) (c == 2 && x == 1 ? s >>> 24 : c < 3 ? gray(s) : s >> 8 * x));
        }
        return o;
    }

    private static int gray(int s) {
        return ((s & 255) * 77 + (s >> 8 & 255) * 150 + (s >> 16 & 255) * 29) >> 8;
    }

    public static boolean stbi_info_from_callbacks(
            STBIIOCallbacks c, long user, IntBuffer w, IntBuffer h, IntBuffer n) {
        try (MemoryStack s = MemoryStack.stackPush()) {
            long a = s.nmalloc(32);
            int got = 0;
            while (got < 26) {
                int r = c.read.invoke(user, a + got, 26 - got);
                if (r <= 0) break;
                got += r;
            }
            ByteBuffer b = MemoryUtil.memByteBuffer(a, 32).order(java.nio.ByteOrder.BIG_ENDIAN);
            if (got < 26 || b.getInt(0) != 0x89504E47) {
                error = "unknown image type";
                return false;
            }
            int t = b.get(25);
            w.put(w.position(), b.getInt(16));
            h.put(h.position(), b.getInt(20));
            n.put(n.position(), t == 6 ? 4 : t == 2 || t == 3 ? 3 : t == 4 ? 2 : 1);
            return true;
        }
    }

    public static void stbi_image_free(ByteBuffer b) {
        MemoryUtil.memFree(b);
    }

    public static void nstbi_image_free(long a) {
        MemoryUtil.nmemFree(a);
    }
}
