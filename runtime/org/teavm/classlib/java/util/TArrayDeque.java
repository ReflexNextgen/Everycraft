package org.teavm.classlib.java.util;

import java.util.AbstractCollection;
import java.util.Collection;
import java.util.ConcurrentModificationException;
import java.util.Deque;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class TArrayDeque<E> extends AbstractCollection<E>
        implements Deque<E>, Cloneable, java.io.Serializable {
    private Object[] a;
    private int head, size, mods;

    public TArrayDeque() {
        this(8);
    }

    public TArrayDeque(int n) {
        int c = 8;
        while (c < n) c *= 2;
        a = new Object[c];
    }

    public TArrayDeque(Collection<? extends E> c) {
        this(c.size());
        addAll(c);
    }

    @SuppressWarnings("unchecked")
    private E at(int i) {
        return (E) a[head + i & a.length - 1];
    }

    private void room(E e) {
        if (e == null) throw new NullPointerException();
        mods++;
        if (size < a.length) return;
        Object[] n = new Object[a.length * 2];
        for (int i = 0; i < size; i++) n[i] = at(i);
        a = n;
        head = 0;
    }

    private void drop(int i) {
        mods++;
        int m = a.length - 1;
        if (i < size / 2) {
            for (int k = i; k > 0; k--) a[head + k & m] = a[head + k - 1 & m];
            a[head] = null;
            head = head + 1 & m;
        } else {
            for (int k = i; k < size - 1; k++) a[head + k & m] = a[head + k + 1 & m];
            a[head + size - 1 & m] = null;
        }
        size--;
    }

    @Override
    public void addFirst(E e) {
        room(e);
        head = head - 1 & a.length - 1;
        a[head] = e;
        size++;
    }

    @Override
    public void addLast(E e) {
        room(e);
        a[head + size++ & a.length - 1] = e;
    }

    @Override
    public boolean offerFirst(E e) {
        addFirst(e);
        return true;
    }

    @Override
    public boolean offerLast(E e) {
        addLast(e);
        return true;
    }

    @Override
    public E removeFirst() {
        if (size == 0) throw new NoSuchElementException();
        return pollFirst();
    }

    @Override
    public E removeLast() {
        if (size == 0) throw new NoSuchElementException();
        return pollLast();
    }

    @Override
    public E pollFirst() {
        if (size == 0) return null;
        E e = at(0);
        a[head] = null;
        head = head + 1 & a.length - 1;
        size--;
        mods++;
        return e;
    }

    @Override
    public E pollLast() {
        if (size == 0) return null;
        E e = at(--size);
        a[head + size & a.length - 1] = null;
        mods++;
        return e;
    }

    @Override
    public E getFirst() {
        if (size == 0) throw new NoSuchElementException();
        return at(0);
    }

    @Override
    public E getLast() {
        if (size == 0) throw new NoSuchElementException();
        return at(size - 1);
    }

    @Override
    public E peekFirst() {
        return size == 0 ? null : at(0);
    }

    @Override
    public E peekLast() {
        return size == 0 ? null : at(size - 1);
    }

    @Override
    public boolean removeFirstOccurrence(Object o) {
        for (int i = 0; i < size; i++) {
            if (!at(i).equals(o)) continue;
            drop(i);
            return true;
        }
        return false;
    }

    @Override
    public boolean removeLastOccurrence(Object o) {
        for (int i = size - 1; i >= 0; i--) {
            if (!at(i).equals(o)) continue;
            drop(i);
            return true;
        }
        return false;
    }

    @Override
    public boolean add(E e) {
        addLast(e);
        return true;
    }

    @Override
    public boolean offer(E e) {
        return offerLast(e);
    }

    @Override
    public E remove() {
        return removeFirst();
    }

    @Override
    public E poll() {
        return pollFirst();
    }

    @Override
    public E element() {
        return getFirst();
    }

    @Override
    public E peek() {
        return peekFirst();
    }

    @Override
    public void push(E e) {
        addFirst(e);
    }

    @Override
    public E pop() {
        return removeFirst();
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public boolean contains(Object o) {
        for (int i = 0; i < size; i++) if (at(i).equals(o)) return true;
        return false;
    }

    @Override
    public boolean remove(Object o) {
        return removeFirstOccurrence(o);
    }

    @Override
    public void clear() {
        java.util.Arrays.fill(a, null);
        head = size = 0;
        mods++;
    }

    @Override
    public TArrayDeque<E> clone() {
        return new TArrayDeque<>(this);
    }

    @Override
    public Iterator<E> iterator() {
        return new Walk(1);
    }

    @Override
    public Iterator<E> descendingIterator() {
        return new Walk(-1);
    }

    private final class Walk implements Iterator<E> {
        private final int step;
        private int next, last = -1, seen = mods;

        Walk(int step) {
            this.step = step;
            next = step > 0 ? 0 : size - 1;
        }

        @Override
        public boolean hasNext() {
            return next >= 0 && next < size;
        }

        @Override
        public E next() {
            if (seen != mods) throw new ConcurrentModificationException();
            if (!hasNext()) throw new NoSuchElementException();
            last = next;
            next += step;
            return at(last);
        }

        @Override
        public void remove() {
            if (last < 0) throw new IllegalStateException();
            drop(last);
            if (step > 0) next--;
            last = -1;
            seen = mods;
        }
    }
}
