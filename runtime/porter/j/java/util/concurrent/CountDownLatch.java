package porter.j.java.util.concurrent;

import porter.Rt;

import java.util.concurrent.TimeUnit;

public class CountDownLatch {
    private long n;

    public CountDownLatch(int n) {
        this.n = n;
    }

    public void await() throws InterruptedException {
        while (n > 0) Rt.await(this);
    }

    public boolean await(long t, TimeUnit u) throws InterruptedException {
        long end = System.currentTimeMillis() + u.toMillis(t);
        while (n > 0) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) return false;
            Rt.await(this, left);
        }
        return true;
    }

    public void countDown() {
        if (n > 0 && --n == 0) Rt.wake(this);
    }

    public long getCount() {
        return n;
    }
}
