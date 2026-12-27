package porter.j.java.util.concurrent.atomic;

public class AtomicLongArray implements java.io.Serializable {
    private final long[] a;

    public AtomicLongArray(int n) {
        a = new long[n];
    }

    public AtomicLongArray(long[] v) {
        a = v.clone();
    }

    public int length() {
        return a.length;
    }

    public long get(int i) {
        return a[i];
    }

    public void set(int i, long v) {
        a[i] = v;
    }

    public void lazySet(int i, long v) {
        a[i] = v;
    }

    public long getAndSet(int i, long v) {
        long o = a[i];
        a[i] = v;
        return o;
    }

    public boolean compareAndSet(int i, long e, long v) {
        if (a[i] != e) return false;
        a[i] = v;
        return true;
    }

    public long getAndAdd(int i, long d) {
        long o = a[i];
        a[i] += d;
        return o;
    }

    public long incrementAndGet(int i) {
        return ++a[i];
    }

    public long decrementAndGet(int i) {
        return --a[i];
    }

    public long addAndGet(int i, long d) {
        return a[i] += d;
    }
}
