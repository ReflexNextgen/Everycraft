package porter.j.java.util.concurrent;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

public interface ExecutorService extends Executor {
    void shutdown();

    List<Runnable> shutdownNow();

    boolean isShutdown();

    boolean isTerminated();

    boolean awaitTermination(long t, TimeUnit u) throws InterruptedException;

    <T> Future<T> submit(Callable<T> c);

    <T> Future<T> submit(Runnable r, T v);

    Future<?> submit(Runnable r);

    <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> c) throws InterruptedException;

    <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> c, long t, TimeUnit u)
            throws InterruptedException;

    <T> T invokeAny(Collection<? extends Callable<T>> c)
            throws InterruptedException, ExecutionException;

    <T> T invokeAny(Collection<? extends Callable<T>> c, long t, TimeUnit u)
            throws InterruptedException, ExecutionException, TimeoutException;
}
