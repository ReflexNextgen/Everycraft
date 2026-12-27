package org.lwjgl;

import org.lwjgl.system.CustomBuffer;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Pointer;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

public class PointerBuffer extends CustomBuffer<PointerBuffer> {
    private PointerBuffer(long base, int n) {
        super(base, n);
    }

    public static PointerBuffer at(long base, int n) {
        return new PointerBuffer(base, n);
    }

    public static PointerBuffer allocateDirect(int n) {
        return at(MemoryUtil.nmemCalloc(n, 8), n);
    }

    @Override
    public int sizeof() {
        return 8;
    }

    public long get() {
        return get(position++);
    }

    public long get(int i) {
        return MemoryUtil.memGetLong(base + i * 8L);
    }

    public PointerBuffer put(long v) {
        return put(position++, v);
    }

    public PointerBuffer put(int i, long v) {
        MemoryUtil.memPutLong(base + i * 8L, v);
        return this;
    }

    public PointerBuffer put(Pointer p) {
        return put(p.address());
    }

    public PointerBuffer put(ByteBuffer b) {
        return put(MemoryUtil.memAddress(b));
    }

    public PointerBuffer flip() {
        limit = position;
        position = 0;
        return this;
    }

    public PointerBuffer rewind() {
        position = 0;
        return this;
    }

    public PointerBuffer getPointerBuffer(int n) {
        return at(get(position), n);
    }

    public FloatBuffer getFloatBuffer(int i, int n) {
        return MemoryUtil.memFloatBuffer(get(i), n);
    }
}
