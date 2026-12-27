package org.lwjgl.system;

import org.teavm.classlib.java.nio.TNative;
import org.teavm.interop.Address;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;

public final class MemoryUtil {
    public static final long NULL = 0;

    private static Address at(long a) {
        return Address.fromInt((int) a);
    }

    public static long memAddress(ByteBuffer b) {
        return TNative.base(b) + b.position();
    }

    public static long memAddress(FloatBuffer b) {
        return TNative.base(b) + b.position() * 4L;
    }

    public static long memAddress(IntBuffer b) {
        return TNative.base(b) + b.position() * 4L;
    }

    public static long memAddressSafe(ByteBuffer b) {
        return b == null ? 0 : memAddress(b);
    }

    public static ByteBuffer memAlloc(int n) {
        return TNative.wrap(TNative.alloc(n), n);
    }

    public static ByteBuffer memCalloc(int n) {
        return TNative.wrap((int) nmemCalloc(1, n), n);
    }

    public static FloatBuffer memAllocFloat(int n) {
        return memAlloc(n * 4).asFloatBuffer();
    }

    public static IntBuffer memAllocInt(int n) {
        return memAlloc(n * 4).asIntBuffer();
    }

    public static ByteBuffer memRealloc(ByteBuffer b, int n) {
        ByteBuffer r = memAlloc(n);
        if (b == null) return r;
        int len = Math.min(b.capacity(), n), from = TNative.base(b);
        Address.moveMemoryBlock(Address.fromInt(from), Address.fromInt(TNative.base(r)), len);
        r.position(Math.min(b.position(), n));
        TNative.free(from);
        return r;
    }

    public static void memFree(Buffer b) {
        if (b != null) TNative.free(TNative.base(b));
    }

    public static long nmemAlloc(long n) {
        return TNative.alloc((int) n);
    }

    public static long nmemCalloc(long k, long n) {
        int len = (int) (k * n), a = TNative.alloc(len);
        Address.fillZero(Address.fromInt(a), len);
        return a;
    }

    public static long nmemRealloc(long a, long n) {
        int r = TNative.alloc((int) n);
        if (a != 0) {
            Address.moveMemoryBlock(at(a), Address.fromInt(r), (int) n);
            TNative.free((int) a);
        }
        return r;
    }

    public static void nmemFree(long a) {
        TNative.free((int) a);
    }

    public static ByteBuffer memByteBuffer(long a, int n) {
        return TNative.wrap((int) a, n);
    }

    public static IntBuffer memIntBuffer(long a, int n) {
        return TNative.wrap((int) a, n * 4).asIntBuffer();
    }

    public static FloatBuffer memFloatBuffer(long a, int n) {
        return TNative.wrap((int) a, n * 4).asFloatBuffer();
    }

    public static void memCopy(long from, long to, long n) {
        Address.moveMemoryBlock(at(from), at(to), (int) n);
    }

    public static void memSet(long a, int v, long n) {
        if (v == 0) Address.fillZero(at(a), (int) n);
        else Address.fill(at(a), (byte) v, (int) n);
    }

    public static byte memGetByte(long a) {
        return at(a).getByte();
    }

    public static void memPutByte(long a, byte v) {
        at(a).putByte(v);
    }

    public static short memGetShort(long a) {
        return at(a).getShort();
    }

    public static void memPutShort(long a, short v) {
        at(a).putShort(v);
    }

    public static int memGetInt(long a) {
        return at(a).getInt();
    }

    public static void memPutInt(long a, int v) {
        at(a).putInt(v);
    }

    public static float memGetFloat(long a) {
        return at(a).getFloat();
    }

    public static void memPutFloat(long a, float v) {
        at(a).putFloat(v);
    }

    public static long memGetLong(long a) {
        return at(a).getLong();
    }

    public static void memPutLong(long a, long v) {
        at(a).putLong(v);
    }

    public static long memGetAddress(long a) {
        return at(a).getLong();
    }

    public static void memPutAddress(long a, long v) {
        at(a).putLong(v);
    }

    public static byte[] bytes(long a, int n) {
        byte[] b = new byte[n];
        ByteBuffer d = TNative.wrap((int) a, n);
        d.get(b);
        return b;
    }

    public static String memASCII(ByteBuffer b, int n) {
        return new String(bytes(memAddress(b), n), StandardCharsets.ISO_8859_1);
    }

    public static String memUTF8(long a) {
        int n = 0;
        while (memGetByte(a + n) != 0) n++;
        return new String(bytes(a, n), StandardCharsets.UTF_8);
    }

    public static String memUTF8Safe(long a) {
        return a == 0 ? null : memUTF8(a);
    }

    public static int memLengthUTF8(CharSequence s, boolean end) {
        return s.toString().getBytes(StandardCharsets.UTF_8).length + (end ? 1 : 0);
    }

    public static int memUTF8(CharSequence s, boolean end, ByteBuffer to) {
        byte[] b = s.toString().getBytes(StandardCharsets.UTF_8);
        int p = to.position();
        for (int i = 0; i < b.length; i++) to.put(p + i, b[i]);
        if (end) to.put(p + b.length, (byte) 0);
        return b.length + (end ? 1 : 0);
    }

    public static ByteBuffer memUTF8(CharSequence s) {
        ByteBuffer b = memAlloc(memLengthUTF8(s, true));
        memUTF8(s, true, b);
        return b;
    }
}
