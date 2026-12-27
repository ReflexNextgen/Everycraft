package porter.j.java.util.concurrent.locks;

import java.util.concurrent.TimeUnit;

public interface Condition {
    void await() throws InterruptedException;

    void awaitUninterruptibly();

    long awaitNanos(long n) throws InterruptedException;

    boolean await(long t, TimeUnit u) throws InterruptedException;

    boolean awaitUntil(java.util.Date d) throws InterruptedException;

    void signal();

    void signalAll();
}
