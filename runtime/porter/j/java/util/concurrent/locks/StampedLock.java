package porter.j.java.util.concurrent.locks;

import porter.Rt;

public class StampedLock implements java.io.Serializable {
    private long version = 256;
    private int readers;
    private boolean writing;

    private void pause() {
        try {
            Rt.await(this);
        } catch (InterruptedException e) {
            Rt.interrupt(Rt.currentThread());
        }
    }

    public long writeLock() {
        while (writing || readers > 0) pause();
        writing = true;
        return ++version;
    }

    public long tryWriteLock() {
        return writing || readers > 0 ? 0 : writeLock();
    }

    public long readLock() {
        while (writing) pause();
        readers++;
        return version;
    }

    public long tryOptimisticRead() {
        return writing ? 0 : version;
    }

    public boolean validate(long s) {
        return s != 0 && !writing && s == version;
    }

    public void unlockWrite(long s) {
        writing = false;
        version++;
        Rt.wake(this);
    }

    public void unlockRead(long s) {
        if (--readers == 0) Rt.wake(this);
    }

    public void unlock(long s) {
        if (writing) unlockWrite(s);
        else unlockRead(s);
    }
}
