package porter.j.java.util.concurrent;

import java.util.Deque;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public interface BlockingDeque<E> extends BlockingQueue<E>, Deque<E> {
    void putFirst(E e) throws InterruptedException;

    void putLast(E e) throws InterruptedException;

    boolean offerFirst(E e, long t, TimeUnit u) throws InterruptedException;

    boolean offerLast(E e, long t, TimeUnit u) throws InterruptedException;

    E takeFirst() throws InterruptedException;

    E takeLast() throws InterruptedException;

    E pollFirst(long t, TimeUnit u) throws InterruptedException;

    E pollLast(long t, TimeUnit u) throws InterruptedException;
}
