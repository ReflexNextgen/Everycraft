package org.lwjgl.system;

import org.lwjgl.PointerBuffer;
import org.teavm.classlib.java.nio.TNative;

import porter.Rt;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.IdentityHashMap;
import java.util.Map;

public class MemoryStack implements AutoCloseable {
    private static final Map<Thread, MemoryStack> ALL = new IdentityHashMap<>();
    private static final int SIZE = 1 << 17;
    private final int base = TNative.alloc(SIZE);
    private final int[] marks = new int[64];
    private int depth, used;

    public static MemoryStack stackGet() {
        return ALL.computeIfAbsent(Rt.currentThread(), k -> new MemoryStack());
    }

    public static MemoryStack stackPush() {
        return stackGet().push();
    }

    public MemoryStack push() {
        marks[depth++] = used;
        return this;
    }

    public MemoryStack pop() {
        used = marks[--depth];
        return this;
    }

    @Override
    public void close() {
        pop();
    }

    public long nmalloc(int n) {
        int a = base + used;
        used += n + 15 & ~15;
        if (used > SIZE) throw new OutOfMemoryError("Out of stack space.");
        return a;
    }

    public ByteBuffer malloc(int n) {
        return MemoryUtil.memByteBuffer(nmalloc(n), n);
    }

    public ByteBuffer calloc(int n) {
        long a = nmalloc(n);
        MemoryUtil.memSet(a, 0, n);
        return MemoryUtil.memByteBuffer(a, n);
    }

    public IntBuffer mallocInt(int n) {
        return malloc(n * 4).asIntBuffer();
    }

    public IntBuffer callocInt(int n) {
        return calloc(n * 4).asIntBuffer();
    }

    public FloatBuffer mallocFloat(int n) {
        return malloc(n * 4).asFloatBuffer();
    }

    public PointerBuffer mallocPointer(int n) {
        return PointerBuffer.at(nmalloc(n * 8), n);
    }

    public ByteBuffer UTF8(CharSequence s, boolean end) {
        ByteBuffer b = malloc(MemoryUtil.memLengthUTF8(s, end));
        MemoryUtil.memUTF8(s, end, b);
        return b;
    }

    public ByteBuffer UTF8(CharSequence s) {
        return UTF8(s, true);
    }
}
