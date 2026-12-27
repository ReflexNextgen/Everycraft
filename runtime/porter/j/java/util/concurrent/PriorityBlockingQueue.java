package porter.j.java.util.concurrent;

import porter.Rt;

import java.util.AbstractQueue;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.PriorityQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class PriorityBlockingQueue<E> extends AbstractQueue<E> implements BlockingQueue<E> {
    private final PriorityQueue<E> q;

    public PriorityBlockingQueue() {
        q = new PriorityQueue<>();
    }

    public PriorityBlockingQueue(int n) {
        q = new PriorityQueue<>(Math.max(n, 1));
    }

    public PriorityBlockingQueue(int n, Comparator<? super E> c) {
        q = new PriorityQueue<>(Math.max(n, 1), c);
    }

    public PriorityBlockingQueue(Collection<? extends E> c) {
        this();
        addAll(c);
    }

    long delay() {
        return q.isEmpty() ? Long.MAX_VALUE : 0;
    }

    public boolean offer(E e) {
        q.offer(e);
        Rt.wake(this);
        return true;
    }

    public boolean offer(E e, long t, TimeUnit u) {
        return offer(e);
    }

    public void put(E e) {
        offer(e);
    }

    public E poll() {
        return delay() > 0 ? null : q.poll();
    }

    public E peek() {
        return q.peek();
    }

    public E take() throws InterruptedException {
        for (long d; (d = delay()) > 0; ) Rt.await(this, d == Long.MAX_VALUE ? 0 : d);
        return q.poll();
    }

    public E poll(long t, TimeUnit u) throws InterruptedException {
        long end = System.currentTimeMillis() + u.toMillis(t);
        for (long d; (d = delay()) > 0; ) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) return null;
            Rt.await(this, Math.min(left, d));
        }
        return q.poll();
    }

    public int remainingCapacity() {
        return Integer.MAX_VALUE;
    }

    public int drainTo(Collection<? super E> c) {
        return drainTo(c, Integer.MAX_VALUE);
    }

    public int drainTo(Collection<? super E> c, int max) {
        int n = 0;
        for (E e; n < max && (e = poll()) != null; n++) c.add(e);
        return n;
    }

    public boolean remove(Object o) {
        return q.remove(o);
    }

    public boolean contains(Object o) {
        return q.contains(o);
    }

    public void clear() {
        q.clear();
    }

    public int size() {
        return q.size();
    }

    public Iterator<E> iterator() {
        Iterator<E> i = new ArrayList<>(q).iterator();
        return new Iterator<E>() {
            private E last;

            public boolean hasNext() {
                return i.hasNext();
            }

            public E next() {
                return last = i.next();
            }

            public void remove() {
                q.remove(last);
            }
        };
    }
}
