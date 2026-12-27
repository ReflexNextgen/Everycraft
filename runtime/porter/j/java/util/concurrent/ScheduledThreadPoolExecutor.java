package porter.j.java.util.concurrent;

import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

public class ScheduledThreadPoolExecutor extends ThreadPoolExecutor
        implements ScheduledExecutorService {
    private static long count;
    private boolean drop, periodicAfter, delayedAfter = true;

    public ScheduledThreadPoolExecutor(int n) {
        super(n, Integer.MAX_VALUE, 10, TimeUnit.MILLISECONDS, new DelayedQueue());
    }

    public ScheduledThreadPoolExecutor(int n, ThreadFactory f) {
        super(n, Integer.MAX_VALUE, 10, TimeUnit.MILLISECONDS, new DelayedQueue(), f);
    }

    public ScheduledThreadPoolExecutor(int n, RejectedExecutionHandler h) {
        super(n, Integer.MAX_VALUE, 10, TimeUnit.MILLISECONDS, new DelayedQueue(), h);
    }

    public ScheduledThreadPoolExecutor(int n, ThreadFactory f, RejectedExecutionHandler h) {
        super(n, Integer.MAX_VALUE, 10, TimeUnit.MILLISECONDS, new DelayedQueue(), f, h);
    }

    static final class DelayedQueue extends PriorityBlockingQueue<Runnable> {
        DelayedQueue() {
            super(11, (a, b) -> ((Delayed) a).compareTo((Delayed) b));
        }

        long delay() {
            Runnable r = peek();
            return r == null ? Long.MAX_VALUE : ((Delayed) r).getDelay(TimeUnit.MILLISECONDS);
        }
    }

    private final class Task<V> extends FutureTask<V> implements RunnableScheduledFuture<V> {
        final long period, order = count++;
        long at;

        Task(Callable<V> c, long at, long period) {
            super(c);
            this.at = at;
            this.period = period;
        }

        public long getDelay(TimeUnit u) {
            return u.convert(at - System.nanoTime(), TimeUnit.NANOSECONDS);
        }

        public int compareTo(Delayed o) {
            if (!(o instanceof Task))
                return Long.compare(
                        getDelay(TimeUnit.NANOSECONDS), o.getDelay(TimeUnit.NANOSECONDS));
            Task<?> t = (Task<?>) o;
            return at != t.at ? Long.compare(at, t.at) : Long.compare(order, t.order);
        }

        public boolean isPeriodic() {
            return period != 0;
        }

        public boolean cancel(boolean b) {
            boolean r = super.cancel(b);
            if (r && drop) getQueue().remove(this);
            return r;
        }

        public void run() {
            if (period == 0) super.run();
            else if (runAndReset() && !isShutdown()) {
                at = period > 0 ? at + period : System.nanoTime() - period;
                getQueue().add(this);
            }
        }
    }

    private <V> ScheduledFuture<V> add(Callable<V> c, long delay, long period, TimeUnit u) {
        Task<V> t = new Task<>(c, System.nanoTime() + u.toNanos(Math.max(delay, 0)), period);
        if (isShutdown()) getRejectedExecutionHandler().rejectedExecution(t, this);
        else {
            getQueue().add(t);
            ensureStarted();
        }
        return t;
    }

    public ScheduledFuture<?> schedule(Runnable r, long d, TimeUnit u) {
        return add(Executors.callable(r), d, 0, u);
    }

    public <V> ScheduledFuture<V> schedule(Callable<V> c, long d, TimeUnit u) {
        return add(c, d, 0, u);
    }

    public ScheduledFuture<?> scheduleAtFixedRate(Runnable r, long d, long p, TimeUnit u) {
        return add(Executors.callable(r), d, u.toNanos(p), u);
    }

    public ScheduledFuture<?> scheduleWithFixedDelay(Runnable r, long d, long p, TimeUnit u) {
        return add(Executors.callable(r), d, -u.toNanos(p), u);
    }

    public void execute(Runnable r) {
        schedule(r, 0, TimeUnit.NANOSECONDS);
    }

    public Future<?> submit(Runnable r) {
        return schedule(r, 0, TimeUnit.NANOSECONDS);
    }

    public <T> Future<T> submit(Callable<T> c) {
        return schedule(c, 0, TimeUnit.NANOSECONDS);
    }

    public <T> Future<T> submit(Runnable r, T v) {
        return schedule(Executors.callable(r, v), 0, TimeUnit.NANOSECONDS);
    }

    public void setRemoveOnCancelPolicy(boolean b) {
        drop = b;
    }

    public void setContinueExistingPeriodicTasksAfterShutdownPolicy(boolean b) {
        periodicAfter = b;
    }

    public void setExecuteExistingDelayedTasksAfterShutdownPolicy(boolean b) {
        delayedAfter = b;
    }

    public void shutdown() {
        getQueue().removeIf(r -> ((Task<?>) r).isPeriodic() ? !periodicAfter : !delayedAfter);
        super.shutdown();
    }
}
