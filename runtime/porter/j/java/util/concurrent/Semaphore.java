package porter.j.java.util.concurrent;

import porter.Rt;

import java.util.concurrent.TimeUnit;

public class Semaphore {
    private int n;

    public Semaphore(int n) {
        this.n = n;
    }

    public Semaphore(int n, boolean fair) {
        this.n = n;
    }

    public void acquire() throws InterruptedException {
        acquire(1);
    }

    public void acquire(int k) throws InterruptedException {
        while (n < k) Rt.await(this);
        n -= k;
    }

    public void acquireUninterruptibly() {
        while (n < 1) {
            try {
                Rt.await(this);
            } catch (InterruptedException e) {
                continue;
            }
        }
        n--;
    }

    public boolean tryAcquire() {
        return tryAcquire(1);
    }

    public boolean tryAcquire(int k) {
        if (n < k) return false;
        n -= k;
        return true;
    }

    public boolean tryAcquire(long t, TimeUnit u) throws InterruptedException {
        long end = System.currentTimeMillis() + u.toMillis(t);
        while (n < 1) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) return false;
            Rt.await(this, left);
        }
        n--;
        return true;
    }

    public void release() {
        release(1);
    }

    public void release(int k) {
        n += k;
        Rt.wake(this);
    }

    public int availablePermits() {
        return n;
    }

    public int drainPermits() {
        int k = n;
        n = 0;
        return k;
    }
}
