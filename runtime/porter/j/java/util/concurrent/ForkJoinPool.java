package porter.j.java.util.concurrent;

import porter.Rt;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class ForkJoinPool extends AbstractExecutorService {
    public interface ForkJoinWorkerThreadFactory {
        ForkJoinWorkerThread newThread(ForkJoinPool p);
    }

    public interface ManagedBlocker {
        boolean block() throws InterruptedException;

        boolean isReleasable();
    }

    public static final ForkJoinWorkerThreadFactory defaultForkJoinWorkerThreadFactory =
            p -> new ForkJoinWorkerThread(p);
    private static ForkJoinPool common;
    final LinkedBlockingQueue<Runnable> queue = new LinkedBlockingQueue<>();
    final List<Thread> workers = new ArrayList<>();
    final Thread.UncaughtExceptionHandler handler;
    private final int size;
    private final ForkJoinWorkerThreadFactory factory;
    int idle, active;
    boolean stop;

    public ForkJoinPool() {
        this(2);
    }

    public ForkJoinPool(int n) {
        this(n, defaultForkJoinWorkerThreadFactory, null, false);
    }

    public ForkJoinPool(
            int n,
            ForkJoinWorkerThreadFactory f,
            Thread.UncaughtExceptionHandler h,
            boolean async) {
        size = n;
        factory = f;
        handler = h;
    }

    public static ForkJoinPool commonPool() {
        if (common == null) common = new ForkJoinPool();
        return common;
    }

    public static int getCommonPoolParallelism() {
        return 2;
    }

    public static void managedBlock(ManagedBlocker b) throws InterruptedException {
        while (!b.isReleasable() && !b.block()) Rt.sleep(0);
    }

    public void execute(Runnable r) {
        if (r == null) throw new NullPointerException();
        if (stop) throw new RejectedExecutionException();
        queue.add(r);
        if (idle > 0 || workers.size() >= size) return;
        Thread t = factory.newThread(this);
        workers.add(t);
        Rt.start(t);
    }

    public void shutdown() {
        if (this == common) return;
        stop = true;
        for (Thread t : new ArrayList<>(workers)) if (idle > 0) Rt.interrupt(t);
    }

    public List<Runnable> shutdownNow() {
        List<Runnable> l = new ArrayList<>();
        queue.drainTo(l);
        shutdown();
        return l;
    }

    public boolean isShutdown() {
        return stop;
    }

    public boolean isTerminated() {
        return stop && workers.isEmpty();
    }

    public boolean awaitTermination(long t, TimeUnit u) throws InterruptedException {
        long end = System.currentTimeMillis() + u.toMillis(t);
        while (!isTerminated()) {
            if (System.currentTimeMillis() >= end) return false;
            Rt.sleep(5);
        }
        return true;
    }

    public boolean awaitQuiescence(long t, TimeUnit u) {
        long end = System.currentTimeMillis() + u.toMillis(t);
        while (active > 0 || !queue.isEmpty()) {
            if (System.currentTimeMillis() >= end) return false;
            try {
                Rt.sleep(1);
            } catch (InterruptedException e) {
                return false;
            }
        }
        return true;
    }

    public int getParallelism() {
        return size;
    }

    public int getPoolSize() {
        return workers.size();
    }

    public int getActiveThreadCount() {
        return active;
    }

    public int getRunningThreadCount() {
        return active;
    }

    public boolean isQuiescent() {
        return active == 0 && queue.isEmpty();
    }

    public int getQueuedSubmissionCount() {
        return queue.size();
    }

    public long getQueuedTaskCount() {
        return 0;
    }

    public long getStealCount() {
        return 0;
    }
}
