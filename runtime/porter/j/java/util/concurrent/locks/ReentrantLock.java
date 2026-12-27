package porter.j.java.util.concurrent.locks;

import porter.Rt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class ReentrantLock implements Lock, java.io.Serializable {
    private final List<Thread> queue = new ArrayList<>();
    private Thread owner;
    private int holds;

    public ReentrantLock() {}

    public ReentrantLock(boolean fair) {}

    public boolean tryLock() {
        Thread me = Rt.currentThread();
        if (owner != null && owner != me) return false;
        owner = me;
        holds++;
        return true;
    }

    public void lock() {
        while (!tryLock()) {
            try {
                waitTurn(0);
            } catch (InterruptedException e) {
                continue;
            }
        }
    }

    private void waitTurn(long ms) throws InterruptedException {
        Thread me = Rt.currentThread();
        queue.add(me);
        try {
            Rt.await(this, ms);
        } finally {
            queue.remove(me);
        }
    }

    public void lockInterruptibly() throws InterruptedException {
        while (!tryLock()) waitTurn(0);
    }

    public boolean tryLock(long t, TimeUnit u) throws InterruptedException {
        long end = System.currentTimeMillis() + u.toMillis(t);
        while (!tryLock()) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) return false;
            waitTurn(left);
        }
        return true;
    }

    public void unlock() {
        if (owner != Rt.currentThread()) throw new IllegalMonitorStateException();
        if (--holds > 0) return;
        owner = null;
        Rt.wake(this);
    }

    public Condition newCondition() {
        return new Cond();
    }

    private final class Cond implements Condition {
        private boolean pause(long ms) throws InterruptedException {
            int n = holds;
            holds = 1;
            unlock();
            long start = System.currentTimeMillis();
            try {
                Rt.await(this, ms);
            } finally {
                lock();
                holds = n;
            }
            return ms <= 0 || System.currentTimeMillis() - start < ms;
        }

        public void await() throws InterruptedException {
            pause(0);
        }

        public void awaitUninterruptibly() {
            try {
                pause(0);
            } catch (InterruptedException e) {
                Rt.interrupt(Rt.currentThread());
            }
        }

        public long awaitNanos(long n) throws InterruptedException {
            if (n <= 0) return n;
            long start = System.nanoTime();
            pause(Math.max(1, n / 1000000));
            return n - (System.nanoTime() - start);
        }

        public boolean await(long t, TimeUnit u) throws InterruptedException {
            long ms = u.toMillis(t);
            return ms > 0 && pause(ms);
        }

        public boolean awaitUntil(Date d) throws InterruptedException {
            return await(d.getTime() - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
        }

        public void signal() {
            Rt.wake(this);
        }

        public void signalAll() {
            Rt.wake(this);
        }
    }

    public boolean isLocked() {
        return owner != null;
    }

    public boolean isHeldByCurrentThread() {
        return owner == Rt.currentThread();
    }

    public int getHoldCount() {
        return isHeldByCurrentThread() ? holds : 0;
    }

    public final boolean isFair() {
        return false;
    }

    protected Thread getOwner() {
        return owner;
    }

    public final boolean hasQueuedThreads() {
        return !queue.isEmpty();
    }

    public final int getQueueLength() {
        return queue.size();
    }

    protected Collection<Thread> getQueuedThreads() {
        return new ArrayList<>(queue);
    }
}
