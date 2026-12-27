package porter.j.java.util.concurrent.atomic;

import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;

public class AtomicReferenceArray<E> implements java.io.Serializable {
    private final Object[] a;

    public AtomicReferenceArray(int n) {
        a = new Object[n];
    }

    public AtomicReferenceArray(E[] v) {
        a = new Object[v.length];
        System.arraycopy(v, 0, a, 0, v.length);
    }

    public int length() {
        return a.length;
    }

    @SuppressWarnings("unchecked")
    public E get(int i) {
        return (E) a[i];
    }

    public void set(int i, E v) {
        a[i] = v;
    }

    public void lazySet(int i, E v) {
        a[i] = v;
    }

    public E getAndSet(int i, E v) {
        E o = get(i);
        a[i] = v;
        return o;
    }

    public boolean compareAndSet(int i, E e, E v) {
        if (a[i] != e) return false;
        a[i] = v;
        return true;
    }

    public boolean weakCompareAndSet(int i, E e, E v) {
        return compareAndSet(i, e, v);
    }

    public E compareAndExchange(int i, E e, E v) {
        E o = get(i);
        if (o == e) a[i] = v;
        return o;
    }

    public E updateAndGet(int i, UnaryOperator<E> f) {
        E v = f.apply(get(i));
        a[i] = v;
        return v;
    }

    public E getAndUpdate(int i, UnaryOperator<E> f) {
        E o = get(i);
        a[i] = f.apply(o);
        return o;
    }

    public E accumulateAndGet(int i, E x, BinaryOperator<E> f) {
        E v = f.apply(get(i), x);
        a[i] = v;
        return v;
    }

    public String toString() {
        return java.util.Arrays.toString(a);
    }
}
