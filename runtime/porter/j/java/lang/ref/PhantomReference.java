package porter.j.java.lang.ref;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;

public class PhantomReference<T> extends WeakReference<T> {
    public PhantomReference(T t, ReferenceQueue<? super T> q) {
        super(t, q);
    }

    public T get() {
        return null;
    }
}
