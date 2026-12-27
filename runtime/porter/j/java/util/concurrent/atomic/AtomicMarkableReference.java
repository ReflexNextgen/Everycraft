package porter.j.java.util.concurrent.atomic;

public class AtomicMarkableReference<V> {
    private V v;
    private boolean m;

    public AtomicMarkableReference(V v, boolean m) {
        this.v = v;
        this.m = m;
    }

    public V getReference() {
        return v;
    }

    public boolean isMarked() {
        return m;
    }

    public V get(boolean[] h) {
        h[0] = m;
        return v;
    }

    public void set(V v, boolean m) {
        this.v = v;
        this.m = m;
    }

    public boolean compareAndSet(V e, V n, boolean em, boolean nm) {
        if (v != e || m != em) return false;
        set(n, nm);
        return true;
    }
}
