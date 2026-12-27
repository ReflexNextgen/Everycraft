package porter.j.java.util.concurrent;

import java.util.AbstractQueue;
import java.util.Collection;
import java.util.Iterator;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class LinkedBlockingQueue<E> extends AbstractQueue<E> implements BlockingQueue<E> {
    private final LinkedBlockingDeque<E> d;

    public LinkedBlockingQueue() {
        d = new LinkedBlockingDeque<>();
    }

    public LinkedBlockingQueue(int n) {
        d = new LinkedBlockingDeque<>(n);
    }

    public LinkedBlockingQueue(Collection<? extends E> c) {
        d = new LinkedBlockingDeque<>(c);
    }

    public boolean offer(E e) {
        return d.offerLast(e);
    }

    public boolean offer(E e, long t, TimeUnit u) throws InterruptedException {
        return d.offerLast(e, t, u);
    }

    public void put(E e) throws InterruptedException {
        d.putLast(e);
    }

    public E poll() {
        return d.pollFirst();
    }

    public E poll(long t, TimeUnit u) throws InterruptedException {
        return d.pollFirst(t, u);
    }

    public E take() throws InterruptedException {
        return d.takeFirst();
    }

    public E peek() {
        return d.peekFirst();
    }

    public int remainingCapacity() {
        return d.remainingCapacity();
    }

    public int drainTo(Collection<? super E> c) {
        return d.drainTo(c);
    }

    public int drainTo(Collection<? super E> c, int max) {
        return d.drainTo(c, max);
    }

    public boolean remove(Object o) {
        return d.remove(o);
    }

    public boolean contains(Object o) {
        return d.contains(o);
    }

    public void clear() {
        d.clear();
    }

    public int size() {
        return d.size();
    }

    public Iterator<E> iterator() {
        return d.iterator();
    }
}
