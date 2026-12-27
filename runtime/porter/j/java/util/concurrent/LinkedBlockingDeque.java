package porter.j.java.util.concurrent;

import porter.Rt;

import java.util.AbstractQueue;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.concurrent.TimeUnit;

public class LinkedBlockingDeque<E> extends AbstractQueue<E> implements BlockingDeque<E> {
    final ArrayDeque<E> q = new ArrayDeque<>();
    final int cap;

    public LinkedBlockingDeque() {
        this(Integer.MAX_VALUE);
    }

    public LinkedBlockingDeque(int n) {
        if (n <= 0) throw new IllegalArgumentException();
        cap = n;
    }

    public LinkedBlockingDeque(Collection<? extends E> c) {
        this();
        addAll(c);
    }

    private <T> T out(T v) {
        if (v != null) Rt.wake(this);
        return v;
    }

    private void room() throws InterruptedException {
        while (q.size() >= cap) Rt.await(this);
    }

    private boolean until(boolean room, long t, TimeUnit u) throws InterruptedException {
        long end = System.currentTimeMillis() + u.toMillis(t);
        while (room ? q.size() >= cap : q.isEmpty()) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) return false;
            Rt.await(this, left);
        }
        return true;
    }

    public boolean offerFirst(E e) {
        if (q.size() >= cap) return false;
        q.addFirst(e);
        Rt.wake(this);
        return true;
    }

    public boolean offerLast(E e) {
        if (q.size() >= cap) return false;
        q.addLast(e);
        Rt.wake(this);
        return true;
    }

    public void addFirst(E e) {
        if (!offerFirst(e)) throw new IllegalStateException("Deque full");
    }

    public void addLast(E e) {
        if (!offerLast(e)) throw new IllegalStateException("Deque full");
    }

    public void putFirst(E e) throws InterruptedException {
        room();
        offerFirst(e);
    }

    public void putLast(E e) throws InterruptedException {
        room();
        offerLast(e);
    }

    public boolean offerFirst(E e, long t, TimeUnit u) throws InterruptedException {
        return until(true, t, u) && offerFirst(e);
    }

    public boolean offerLast(E e, long t, TimeUnit u) throws InterruptedException {
        return until(true, t, u) && offerLast(e);
    }

    public E pollFirst() {
        return out(q.pollFirst());
    }

    public E pollLast() {
        return out(q.pollLast());
    }

    public E takeFirst() throws InterruptedException {
        while (q.isEmpty()) Rt.await(this);
        return pollFirst();
    }

    public E takeLast() throws InterruptedException {
        while (q.isEmpty()) Rt.await(this);
        return pollLast();
    }

    public E pollFirst(long t, TimeUnit u) throws InterruptedException {
        return until(false, t, u) ? pollFirst() : null;
    }

    public E pollLast(long t, TimeUnit u) throws InterruptedException {
        return until(false, t, u) ? pollLast() : null;
    }

    private static <T> T need(T v) {
        if (v == null) throw new NoSuchElementException();
        return v;
    }

    public E removeFirst() {
        return need(pollFirst());
    }

    public E removeLast() {
        return need(pollLast());
    }

    public E getFirst() {
        return need(q.peekFirst());
    }

    public E getLast() {
        return need(q.peekLast());
    }

    public E peekFirst() {
        return q.peekFirst();
    }

    public E peekLast() {
        return q.peekLast();
    }

    public boolean offer(E e) {
        return offerLast(e);
    }

    public boolean offer(E e, long t, TimeUnit u) throws InterruptedException {
        return offerLast(e, t, u);
    }

    public void put(E e) throws InterruptedException {
        putLast(e);
    }

    public E poll() {
        return pollFirst();
    }

    public E poll(long t, TimeUnit u) throws InterruptedException {
        return pollFirst(t, u);
    }

    public E take() throws InterruptedException {
        return takeFirst();
    }

    public E peek() {
        return peekFirst();
    }

    public void push(E e) {
        addFirst(e);
    }

    public E pop() {
        return removeFirst();
    }

    public int remainingCapacity() {
        return cap - q.size();
    }

    public int drainTo(Collection<? super E> c) {
        return drainTo(c, Integer.MAX_VALUE);
    }

    public int drainTo(Collection<? super E> c, int max) {
        int n = 0;
        for (E e; n < max && (e = q.pollFirst()) != null; n++) c.add(e);
        Rt.wake(this);
        return n;
    }

    public boolean remove(Object o) {
        return q.remove(o);
    }

    public boolean removeFirstOccurrence(Object o) {
        return q.removeFirstOccurrence(o);
    }

    public boolean removeLastOccurrence(Object o) {
        return q.removeLastOccurrence(o);
    }

    public boolean contains(Object o) {
        return q.contains(o);
    }

    public void clear() {
        q.clear();
        Rt.wake(this);
    }

    public int size() {
        return q.size();
    }

    public Iterator<E> iterator() {
        return new Snapshot<>(q);
    }

    public Iterator<E> descendingIterator() {
        java.util.List<E> l = new java.util.ArrayList<>(q);
        java.util.Collections.reverse(l);
        return l.iterator();
    }
}
