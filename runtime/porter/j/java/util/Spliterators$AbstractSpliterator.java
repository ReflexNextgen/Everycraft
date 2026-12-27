package porter.j.java.util;

import java.util.Spliterator;
import java.util.function.Consumer;

public abstract class Spliterators$AbstractSpliterator<T> implements Spliterator<T> {
    private final long size;
    private final int flags;

    protected Spliterators$AbstractSpliterator(long size, int flags) {
        this.size = size;
        this.flags = flags;
    }

    @Override
    public Spliterator<T> trySplit() {
        return null;
    }

    @Override
    public void forEachRemaining(Consumer<? super T> c) {
        while (tryAdvance(c))
            ;
    }

    @Override
    public long estimateSize() {
        return size;
    }

    @Override
    public int characteristics() {
        return flags;
    }
}
