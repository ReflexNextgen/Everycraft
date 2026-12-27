package org.lwjgl.system;

public abstract class StructBuffer<S, T extends StructBuffer<S, T>> extends CustomBuffer<T>
        implements Iterable<S> {
    protected StructBuffer(long base, int n) {
        super(base, n);
    }

    @Override
    public java.util.Iterator<S> iterator() {
        java.util.List<S> l = new java.util.ArrayList<>();
        for (int i = position; i < limit; i++) l.add(get(i));
        return l.iterator();
    }

    public abstract S get(int i);

    public S get() {
        return get(position++);
    }

    @Override
    public int sizeof() {
        return 1;
    }
}
