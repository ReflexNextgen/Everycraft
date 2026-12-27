package org.lwjgl.openal;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

public class ALC10 {
    private static final int[] ATTRS = {4112, 255, 4113, 1, 0};

    public static long alcOpenDevice(ByteBuffer n) {
        return 1;
    }

    public static long alcOpenDevice(CharSequence n) {
        return 1;
    }

    public static boolean alcCloseDevice(long d) {
        return true;
    }

    public static long alcCreateContext(long d, IntBuffer a) {
        return 1;
    }

    public static void alcDestroyContext(long c) {}

    public static boolean alcMakeContextCurrent(long c) {
        return true;
    }

    public static int alcGetError(long d) {
        return 0;
    }

    public static int alcGetInteger(long d, int p) {
        return p == 4098 ? ATTRS.length : 0;
    }

    public static void alcGetIntegerv(long d, int p, IntBuffer b) {
        if (p == 4099)
            for (int i = 0; i < ATTRS.length && i < b.remaining(); i++)
                b.put(b.position() + i, ATTRS[i]);
    }
}
