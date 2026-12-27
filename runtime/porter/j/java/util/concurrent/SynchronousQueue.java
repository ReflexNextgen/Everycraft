package porter.j.java.util.concurrent;

import porter.Rt;

import java.util.AbstractQueue;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class SynchronousQueue<E> extends AbstractQueue<E> implements BlockingQueue<E> {
    private E item;
    private int takers;

    public SynchronousQueue() {}

    public SynchronousQueue(boolean fair) {}

    public boolean offer(E e) {
        if (takers == 0 || item != null) return false;
        item = e;
        Rt.wake(this);
        return true;
    }

    public boolean offer(E e, long t, TimeUnit u) throws InterruptedException {
        long end = System.currentTimeMillis() + u.toMillis(t);
        while (!offer(e)) {
            if (System.currentTimeMillis() >= end) return false;
            Rt.sleep(1);
        }
        return true;
    }

    public void put(E e) throws InterruptedException {
        while (!offer(e)) Rt.sleep(1);
    }

    public E poll() {
        E e = item;
        item = null;
        return e;
    }

    public E poll(long t, TimeUnit u) throws InterruptedException {
        long end = System.currentTimeMillis() + u.toMillis(t);
        takers++;
        try {
            while (item == null) {
                long left = end - System.currentTimeMillis();
                if (left <= 0) return null;
                Rt.await(this, left);
            }
            return poll();
        } finally {
            takers--;
        }
    }

    public E take() throws InterruptedException {
        takers++;
        try {
            while (item == null) Rt.await(this);
            return poll();
        } finally {
            takers--;
        }
    }

    public E peek() {
        return null;
    }

    public int remainingCapacity() {
        return 0;
    }

    public int drainTo(Collection<? super E> c) {
        E e = poll();
        if (e == null) return 0;
        c.add(e);
        return 1;
    }

    public int drainTo(Collection<? super E> c, int max) {
        return max > 0 ? drainTo(c) : 0;
    }

    public int size() {
        return 0;
    }

    public Iterator<E> iterator() {
        return Collections.emptyIterator();
    }
}
