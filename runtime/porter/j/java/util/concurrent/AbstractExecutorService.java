package porter.j.java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public abstract class AbstractExecutorService implements ExecutorService {
    protected <T> RunnableFuture<T> newTaskFor(Runnable r, T v) {
        return new FutureTask<T>(r, v);
    }

    protected <T> RunnableFuture<T> newTaskFor(Callable<T> c) {
        return new FutureTask<T>(c);
    }

    public Future<?> submit(Runnable r) {
        RunnableFuture<Void> f = newTaskFor(r, null);
        execute(f);
        return f;
    }

    public <T> Future<T> submit(Runnable r, T v) {
        RunnableFuture<T> f = newTaskFor(r, v);
        execute(f);
        return f;
    }

    public <T> Future<T> submit(Callable<T> c) {
        RunnableFuture<T> f = newTaskFor(c);
        execute(f);
        return f;
    }

    public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> c)
            throws InterruptedException {
        List<Future<T>> l = new ArrayList<>();
        for (Callable<T> x : c) l.add(submit(x));
        for (Future<T> f : l) {
            try {
                f.get();
            } catch (ExecutionException | java.util.concurrent.CancellationException e) {
                continue;
            }
        }
        return l;
    }

    public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> c, long t, TimeUnit u)
            throws InterruptedException {
        return invokeAll(c);
    }

    public <T> T invokeAny(Collection<? extends Callable<T>> c)
            throws InterruptedException, ExecutionException {
        ExecutionException last = null;
        for (Callable<T> x : c) {
            try {
                return submit(x).get();
            } catch (ExecutionException e) {
                last = e;
            }
        }
        throw last;
    }

    public <T> T invokeAny(Collection<? extends Callable<T>> c, long t, TimeUnit u)
            throws InterruptedException, ExecutionException {
        return invokeAny(c);
    }
}
