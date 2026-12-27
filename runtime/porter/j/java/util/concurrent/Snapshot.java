package porter.j.java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;

final class Snapshot<E> implements Iterator<E> {
    private final Collection<E> from;
    private final Iterator<E> i;
    private E last;

    Snapshot(Collection<E> c) {
        from = c;
        i = new ArrayList<>(c).iterator();
    }

    public boolean hasNext() {
        return i.hasNext();
    }

    public E next() {
        return last = i.next();
    }

    public void remove() {
        from.remove(last);
    }
}
