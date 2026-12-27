package porter.j.java.util.concurrent;

import porter.Rt;

public class ForkJoinWorkerThread extends Thread {
    private static int count;
    private final ForkJoinPool pool;

    protected ForkJoinWorkerThread(ForkJoinPool p) {
        super("ForkJoinPool-worker-" + ++count);
        pool = p;
    }

    public ForkJoinPool getPool() {
        return pool;
    }

    static boolean help() {
        Thread t = Rt.currentThread();
        if (!(t instanceof ForkJoinWorkerThread)) return false;
        ForkJoinWorkerThread w = (ForkJoinWorkerThread) t;
        Runnable r = w.pool.queue.poll();
        if (r != null) w.step(r);
        return r != null;
    }

    private void step(Runnable r) {
        pool.active++;
        try {
            r.run();
        } catch (Throwable t) {
            if (pool.handler != null) pool.handler.uncaughtException(this, t);
            else t.printStackTrace();
        } finally {
            pool.active--;
        }
        Rt.breathe();
    }

    protected void onStart() {}

    protected void onTermination(Throwable t) {}

    public void run() {
        Throwable bad = null;
        try {
            onStart();
            while (true) {
                Runnable r = pool.queue.poll();
                if (r == null) {
                    if (pool.stop) break;
                    pool.idle++;
                    try {
                        r = pool.queue.take();
                    } catch (InterruptedException e) {
                        continue;
                    } finally {
                        pool.idle--;
                    }
                }
                step(r);
            }
        } catch (Throwable t) {
            bad = t;
        } finally {
            pool.workers.remove(this);
            onTermination(bad);
        }
    }
}
