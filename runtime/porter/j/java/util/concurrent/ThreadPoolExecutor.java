package porter.j.java.util.concurrent;

import porter.Rt;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class ThreadPoolExecutor extends AbstractExecutorService {
    public static class AbortPolicy implements RejectedExecutionHandler {
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {
            throw new RejectedExecutionException("Task " + r + " rejected from " + e);
        }
    }

    public static class CallerRunsPolicy implements RejectedExecutionHandler {
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {
            if (!e.isShutdown()) r.run();
        }
    }

    public static class DiscardPolicy implements RejectedExecutionHandler {
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {}
    }

    public static class DiscardOldestPolicy implements RejectedExecutionHandler {
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {
            e.getQueue().poll();
            e.execute(r);
        }
    }

    private final BlockingQueue<Runnable> queue;
    private final List<Thread> workers = new ArrayList<>();
    private ThreadFactory factory;
    private RejectedExecutionHandler reject;
    private int core, max, idle, active;
    private long keep, completed;
    private boolean stop, coreTimeout;

    public ThreadPoolExecutor(int core, int max, long keep, TimeUnit u, BlockingQueue<Runnable> q) {
        this(core, max, keep, u, q, Executors.defaultThreadFactory(), new AbortPolicy());
    }

    public ThreadPoolExecutor(
            int core, int max, long keep, TimeUnit u, BlockingQueue<Runnable> q, ThreadFactory f) {
        this(core, max, keep, u, q, f, new AbortPolicy());
    }

    public ThreadPoolExecutor(
            int core,
            int max,
            long keep,
            TimeUnit u,
            BlockingQueue<Runnable> q,
            RejectedExecutionHandler h) {
        this(core, max, keep, u, q, Executors.defaultThreadFactory(), h);
    }

    public ThreadPoolExecutor(
            int core,
            int max,
            long keep,
            TimeUnit u,
            BlockingQueue<Runnable> q,
            ThreadFactory f,
            RejectedExecutionHandler h) {
        this.core = core;
        this.max = max;
        this.keep = u.toMillis(keep);
        queue = q;
        factory = f;
        reject = h;
    }

    protected void beforeExecute(Thread t, Runnable r) {}

    protected void afterExecute(Runnable r, Throwable t) {}

    protected void terminated() {}

    private Runnable next() {
        while (true) {
            Runnable r = queue.poll();
            if (r != null || stop) return r;
            boolean limited = workers.size() > core || coreTimeout;
            idle++;
            try {
                r = limited ? queue.poll(Math.max(keep, 1), TimeUnit.MILLISECONDS) : queue.take();
            } catch (InterruptedException e) {
                r = null;
            } finally {
                idle--;
            }
            if (r != null) return r;
            if (limited && !stop) return null;
        }
    }

    private void work(Runnable first) {
        Thread me = Rt.currentThread();
        try {
            for (Runnable r = first; r != null || (r = next()) != null; r = null) {
                Throwable bad = null;
                active++;
                try {
                    beforeExecute(me, r);
                    r.run();
                } catch (RuntimeException | Error e) {
                    bad = e;
                    throw e;
                } finally {
                    active--;
                    completed++;
                    afterExecute(r, bad);
                }
                Rt.breathe();
            }
        } finally {
            workers.remove(me);
            if (stop && workers.isEmpty()) {
                terminated();
                Rt.wake(this);
            } else if (!stop && !queue.isEmpty() && workers.size() < core) grow(null);
        }
    }

    private boolean grow(Runnable first) {
        Thread t = factory.newThread(() -> work(first));
        if (t == null) return false;
        workers.add(t);
        Rt.start(t);
        return true;
    }

    void ensureStarted() {
        if (workers.size() < Math.max(core, 1)) grow(null);
    }

    public void execute(Runnable r) {
        if (r == null) throw new NullPointerException();
        if (stop) reject.rejectedExecution(r, this);
        else if (workers.size() < core && idle == 0) grow(r);
        else if (idle == 0 && workers.size() < max && queue instanceof SynchronousQueue) grow(r);
        else if (queue.offer(r)) ensureStarted();
        else if (workers.size() < max) grow(r);
        else reject.rejectedExecution(r, this);
    }

    public void shutdown() {
        stop = true;
        for (Thread t : new ArrayList<>(workers)) if (idle > 0) Rt.interrupt(t);
        if (workers.isEmpty()) terminated();
    }

    public List<Runnable> shutdownNow() {
        List<Runnable> l = new ArrayList<>();
        for (Runnable r; (r = queue.poll()) != null; ) l.add(r);
        stop = true;
        for (Thread t : new ArrayList<>(workers)) Rt.interrupt(t);
        return l;
    }

    public boolean isShutdown() {
        return stop;
    }

    public boolean isTerminating() {
        return stop && !workers.isEmpty();
    }

    public boolean isTerminated() {
        return stop && workers.isEmpty();
    }

    public boolean awaitTermination(long t, TimeUnit u) throws InterruptedException {
        long end = System.currentTimeMillis() + Math.min(u.toMillis(t), 1L << 50);
        while (!isTerminated()) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) return false;
            Rt.await(this, Math.min(left, 1000));
        }
        return true;
    }

    public BlockingQueue<Runnable> getQueue() {
        return queue;
    }

    public boolean remove(Runnable r) {
        return queue.remove(r);
    }

    public void purge() {
        queue.removeIf(r -> r instanceof Future && ((Future<?>) r).isCancelled());
    }

    public void setThreadFactory(ThreadFactory f) {
        factory = f;
    }

    public ThreadFactory getThreadFactory() {
        return factory;
    }

    public void setRejectedExecutionHandler(RejectedExecutionHandler h) {
        reject = h;
    }

    public RejectedExecutionHandler getRejectedExecutionHandler() {
        return reject;
    }

    public int getActiveCount() {
        return active;
    }

    public int getPoolSize() {
        return workers.size();
    }

    public int getLargestPoolSize() {
        return max;
    }

    public int getCorePoolSize() {
        return core;
    }

    public void setCorePoolSize(int n) {
        core = n;
    }

    public int getMaximumPoolSize() {
        return max;
    }

    public void setMaximumPoolSize(int n) {
        max = n;
    }

    public long getKeepAliveTime(TimeUnit u) {
        return u.convert(keep, TimeUnit.MILLISECONDS);
    }

    public void setKeepAliveTime(long t, TimeUnit u) {
        keep = u.toMillis(t);
    }

    public void allowCoreThreadTimeOut(boolean b) {
        coreTimeout = b;
    }

    public boolean allowsCoreThreadTimeOut() {
        return coreTimeout;
    }

    public boolean prestartCoreThread() {
        return workers.size() < core && grow(null);
    }

    public int prestartAllCoreThreads() {
        int n = 0;
        while (prestartCoreThread()) n++;
        return n;
    }

    public long getCompletedTaskCount() {
        return completed;
    }

    public long getTaskCount() {
        return completed + active + queue.size();
    }
}
