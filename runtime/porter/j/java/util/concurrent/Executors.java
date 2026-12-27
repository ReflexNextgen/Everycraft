package porter.j.java.util.concurrent;

import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

public class Executors {
    private static int pools;

    public static ThreadFactory defaultThreadFactory() {
        int pool = ++pools;
        int[] n = new int[1];
        return r -> new Thread(r, "pool-" + pool + "-thread-" + ++n[0]);
    }

    public static ExecutorService newFixedThreadPool(int n) {
        return newFixedThreadPool(n, defaultThreadFactory());
    }

    public static ExecutorService newFixedThreadPool(int n, ThreadFactory f) {
        return new ThreadPoolExecutor(
                n, n, 0, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(), f);
    }

    public static ExecutorService newSingleThreadExecutor() {
        return newFixedThreadPool(1);
    }

    public static ExecutorService newSingleThreadExecutor(ThreadFactory f) {
        return newFixedThreadPool(1, f);
    }

    public static ExecutorService newCachedThreadPool() {
        return newCachedThreadPool(defaultThreadFactory());
    }

    public static ExecutorService newCachedThreadPool(ThreadFactory f) {
        return new ThreadPoolExecutor(
                0, Integer.MAX_VALUE, 60, TimeUnit.SECONDS, new SynchronousQueue<>(), f);
    }

    public static ExecutorService newWorkStealingPool() {
        return newFixedThreadPool(2);
    }

    public static ScheduledExecutorService newScheduledThreadPool(int n) {
        return new ScheduledThreadPoolExecutor(n);
    }

    public static ScheduledExecutorService newScheduledThreadPool(int n, ThreadFactory f) {
        return new ScheduledThreadPoolExecutor(n, f);
    }

    public static ScheduledExecutorService newSingleThreadScheduledExecutor() {
        return new ScheduledThreadPoolExecutor(1);
    }

    public static ScheduledExecutorService newSingleThreadScheduledExecutor(ThreadFactory f) {
        return new ScheduledThreadPoolExecutor(1, f);
    }

    public static Callable<Object> callable(Runnable r) {
        return callable(r, null);
    }

    public static <T> Callable<T> callable(Runnable r, T v) {
        if (r == null) throw new NullPointerException();
        return () -> {
            r.run();
            return v;
        };
    }

    public static ExecutorService unconfigurableExecutorService(ExecutorService e) {
        return e;
    }

    public static ScheduledExecutorService unconfigurableScheduledExecutorService(
            ScheduledExecutorService e) {
        return e;
    }
}
