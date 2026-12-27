package porter.j.java.util.concurrent;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Iterator;

public class ConcurrentLinkedDeque<E> extends ArrayDeque<E> {
    public ConcurrentLinkedDeque() {}

    public ConcurrentLinkedDeque(Collection<? extends E> c) {
        super(c);
    }

    public Iterator<E> iterator() {
        java.util.List<E> l = new java.util.ArrayList<>(size());
        for (Iterator<E> i = super.iterator(); i.hasNext(); ) l.add(i.next());
        Iterator<E> i = l.iterator();
        return new Iterator<E>() {
            private E last;

            public boolean hasNext() {
                return i.hasNext();
            }

            public E next() {
                return last = i.next();
            }

            public void remove() {
                removeFirstOccurrence(last);
            }
        };
    }
}
