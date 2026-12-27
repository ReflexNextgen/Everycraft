package porter.j.java.util.concurrent;

import java.util.AbstractQueue;
import java.util.Collection;
import java.util.Iterator;
import java.util.Queue;

public class ConcurrentLinkedQueue<E> extends AbstractQueue<E>
        implements Queue<E>, java.io.Serializable {
    private final ConcurrentLinkedDeque<E> d = new ConcurrentLinkedDeque<>();

    public ConcurrentLinkedQueue() {}

    public ConcurrentLinkedQueue(Collection<? extends E> c) {
        addAll(c);
    }

    public boolean add(E e) {
        return d.offerLast(e);
    }

    public boolean offer(E e) {
        return d.offerLast(e);
    }

    public E poll() {
        return d.pollFirst();
    }

    public E peek() {
        return d.peekFirst();
    }

    public boolean isEmpty() {
        return d.isEmpty();
    }

    public int size() {
        return d.size();
    }

    public boolean remove(Object o) {
        return d.removeFirstOccurrence(o);
    }

    public Iterator<E> iterator() {
        return d.iterator();
    }
}
