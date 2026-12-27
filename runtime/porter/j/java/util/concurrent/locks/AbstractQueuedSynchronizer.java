package porter.j.java.util.concurrent.locks;

import porter.Rt;

public abstract class AbstractQueuedSynchronizer extends AbstractOwnableSynchronizer {
    private int state, waiting;

    protected AbstractQueuedSynchronizer() {}

    protected final int getState() {
        return state;
    }

    protected final void setState(int s) {
        state = s;
    }

    protected final boolean compareAndSetState(int e, int v) {
        if (state != e) return false;
        state = v;
        return true;
    }

    protected boolean tryAcquire(int a) {
        throw new UnsupportedOperationException();
    }

    protected boolean tryRelease(int a) {
        throw new UnsupportedOperationException();
    }

    protected int tryAcquireShared(int a) {
        throw new UnsupportedOperationException();
    }

    protected boolean tryReleaseShared(int a) {
        throw new UnsupportedOperationException();
    }

    protected boolean isHeldExclusively() {
        throw new UnsupportedOperationException();
    }

    private boolean pause(long ms) throws InterruptedException {
        waiting++;
        try {
            Rt.await(this, ms);
        } finally {
            waiting--;
        }
        return true;
    }

    private boolean take(int a, boolean shared) {
        return shared ? tryAcquireShared(a) >= 0 : tryAcquire(a);
    }

    private void hold(int a, boolean shared) {
        while (!take(a, shared)) {
            try {
                pause(0);
            } catch (InterruptedException e) {
                continue;
            }
        }
    }

    private boolean hold(int a, boolean shared, long nanos) throws InterruptedException {
        long end = System.nanoTime() + nanos;
        while (!take(a, shared)) {
            long left = nanos < 0 ? 0 : (end - System.nanoTime()) / 1000000;
            if (nanos >= 0 && left <= 0) return false;
            pause(left);
        }
        return true;
    }

    public final void acquire(int a) {
        hold(a, false);
    }

    public final void acquireInterruptibly(int a) throws InterruptedException {
        hold(a, false, -1);
    }

    public final boolean tryAcquireNanos(int a, long n) throws InterruptedException {
        return hold(a, false, Math.max(n, 0));
    }

    public final boolean release(int a) {
        if (!tryRelease(a)) return false;
        Rt.wake(this);
        return true;
    }

    public final void acquireShared(int a) {
        hold(a, true);
    }

    public final void acquireSharedInterruptibly(int a) throws InterruptedException {
        hold(a, true, -1);
    }

    public final boolean tryAcquireSharedNanos(int a, long n) throws InterruptedException {
        return hold(a, true, Math.max(n, 0));
    }

    public final boolean releaseShared(int a) {
        if (!tryReleaseShared(a)) return false;
        Rt.wake(this);
        return true;
    }

    public final boolean hasQueuedThreads() {
        return waiting > 0;
    }

    public final int getQueueLength() {
        return waiting;
    }

    public final boolean hasContended() {
        return waiting > 0;
    }
}
