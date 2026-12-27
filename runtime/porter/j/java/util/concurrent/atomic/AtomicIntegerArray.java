package porter.j.java.util.concurrent.atomic;

public class AtomicIntegerArray implements java.io.Serializable {
    private final int[] a;

    public AtomicIntegerArray(int n) {
        a = new int[n];
    }

    public AtomicIntegerArray(int[] v) {
        a = v.clone();
    }

    public int length() {
        return a.length;
    }

    public int get(int i) {
        return a[i];
    }

    public void set(int i, int v) {
        a[i] = v;
    }

    public void lazySet(int i, int v) {
        a[i] = v;
    }

    public int getAndSet(int i, int v) {
        int o = a[i];
        a[i] = v;
        return o;
    }

    public boolean compareAndSet(int i, int e, int v) {
        if (a[i] != e) return false;
        a[i] = v;
        return true;
    }

    public int getAndIncrement(int i) {
        return a[i]++;
    }

    public int getAndDecrement(int i) {
        return a[i]--;
    }

    public int getAndAdd(int i, int d) {
        int o = a[i];
        a[i] += d;
        return o;
    }

    public int incrementAndGet(int i) {
        return ++a[i];
    }

    public int decrementAndGet(int i) {
        return --a[i];
    }

    public int addAndGet(int i, int d) {
        return a[i] += d;
    }
}
