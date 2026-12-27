package porter.j.java.util.concurrent.locks;

import porter.Rt;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class ReentrantReadWriteLock implements ReadWriteLock, java.io.Serializable {
    private final Map<Thread, Integer> readers = new IdentityHashMap<>();
    private final ReadLock read = new ReadLock(this);
    private final WriteLock write = new WriteLock(this);
    private Thread writer;
    private int holds;

    public ReentrantReadWriteLock() {}

    public ReentrantReadWriteLock(boolean fair) {}

    public ReadLock readLock() {
        return read;
    }

    public WriteLock writeLock() {
        return write;
    }

    private abstract static class Base implements Lock, java.io.Serializable {
        final ReentrantReadWriteLock l;

        Base(ReentrantReadWriteLock l) {
            this.l = l;
        }

        public void lock() {
            while (!tryLock()) {
                try {
                    Rt.await(l);
                } catch (InterruptedException e) {
                    continue;
                }
            }
        }

        public void lockInterruptibly() throws InterruptedException {
            while (!tryLock()) Rt.await(l);
        }

        public boolean tryLock(long t, TimeUnit u) throws InterruptedException {
            long end = System.currentTimeMillis() + u.toMillis(t);
            while (!tryLock()) {
                long left = end - System.currentTimeMillis();
                if (left <= 0) return false;
                Rt.await(l, left);
            }
            return true;
        }

        public Condition newCondition() {
            throw new UnsupportedOperationException();
        }
    }

    public static class ReadLock extends Base {
        protected ReadLock(ReentrantReadWriteLock l) {
            super(l);
        }

        public boolean tryLock() {
            Thread me = Rt.currentThread();
            if (l.writer != null && l.writer != me) return false;
            l.readers.merge(me, 1, Integer::sum);
            return true;
        }

        public void unlock() {
            Thread me = Rt.currentThread();
            Integer n = l.readers.get(me);
            if (n == null) throw new IllegalMonitorStateException();
            if (n > 1) l.readers.put(me, n - 1);
            else {
                l.readers.remove(me);
                Rt.wake(l);
            }
        }
    }

    public static class WriteLock extends Base {
        protected WriteLock(ReentrantReadWriteLock l) {
            super(l);
        }

        public boolean tryLock() {
            Thread me = Rt.currentThread();
            if (l.writer != me && (l.writer != null || !l.readers.isEmpty())) return false;
            l.writer = me;
            l.holds++;
            return true;
        }

        public void unlock() {
            if (l.writer != Rt.currentThread()) throw new IllegalMonitorStateException();
            if (--l.holds > 0) return;
            l.writer = null;
            Rt.wake(l);
        }

        public boolean isHeldByCurrentThread() {
            return l.writer == Rt.currentThread();
        }

        public int getHoldCount() {
            return isHeldByCurrentThread() ? l.holds : 0;
        }
    }

    public boolean isWriteLocked() {
        return writer != null;
    }

    public boolean isWriteLockedByCurrentThread() {
        return writer == Rt.currentThread();
    }

    public int getReadLockCount() {
        int n = 0;
        for (int i : readers.values()) n += i;
        return n;
    }

    public int getReadHoldCount() {
        return readers.getOrDefault(Rt.currentThread(), 0);
    }

    public int getWriteHoldCount() {
        return write.getHoldCount();
    }
}
