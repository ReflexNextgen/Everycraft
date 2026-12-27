package org.lwjgl.system;

public abstract class CustomBuffer<T extends CustomBuffer<T>> implements Pointer {
    protected long base;
    protected int position, limit, capacity;

    protected CustomBuffer(long base, int n) {
        this.base = base;
        limit = capacity = n;
    }

    public abstract int sizeof();

    @SuppressWarnings("unchecked")
    protected T self() {
        return (T) this;
    }

    @Override
    public long address() {
        return base + (long) position * sizeof();
    }

    public int capacity() {
        return capacity;
    }

    public int position() {
        return position;
    }

    public T position(int p) {
        position = p;
        return self();
    }

    public int limit() {
        return limit;
    }

    public T limit(int n) {
        limit = n;
        return self();
    }

    public int remaining() {
        return limit - position;
    }

    public boolean hasRemaining() {
        return position < limit;
    }

    public void free() {}
}
