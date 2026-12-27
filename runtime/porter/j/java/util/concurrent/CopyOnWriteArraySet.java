package porter.j.java.util.concurrent;

import java.util.AbstractSet;
import java.util.Collection;
import java.util.Iterator;
import java.util.concurrent.CopyOnWriteArrayList;

public class CopyOnWriteArraySet<E> extends AbstractSet<E> implements java.io.Serializable {
    private final CopyOnWriteArrayList<E> l = new CopyOnWriteArrayList<>();

    public CopyOnWriteArraySet() {}

    public CopyOnWriteArraySet(Collection<? extends E> c) {
        addAll(c);
    }

    public boolean add(E e) {
        return !l.contains(e) && l.add(e);
    }

    public boolean contains(Object o) {
        return l.contains(o);
    }

    public boolean remove(Object o) {
        return l.remove(o);
    }

    public void clear() {
        l.clear();
    }

    public int size() {
        return l.size();
    }

    public Iterator<E> iterator() {
        return l.iterator();
    }
}
