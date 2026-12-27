package porter.j.java.util.concurrent;

import porter.Rt;

import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public class FutureTask<V> implements RunnableFuture<V> {
    private Callable<V> call;
    private V value;
    private Throwable error;
    private int state;
    private Thread runner;

    public FutureTask(Callable<V> c) {
        if (c == null) throw new NullPointerException();
        call = c;
    }

    public FutureTask(Runnable r, V v) {
        this(Executors.callable(r, v));
    }

    private void finish(int s) {
        state = s;
        call = null;
        Rt.wake(this);
        done();
    }

    protected void done() {}

    protected void set(V v) {
        if (state != 0) return;
        value = v;
        finish(1);
    }

    protected void setException(Throwable t) {
        if (state != 0) return;
        error = t;
        finish(2);
    }

    public void run() {
        if (state != 0 || runner != null) return;
        runner = Rt.currentThread();
        try {
            set(call.call());
        } catch (Throwable t) {
            setException(t);
        } finally {
            runner = null;
        }
    }

    protected boolean runAndReset() {
        if (state != 0) return false;
        try {
            call.call();
            return state == 0;
        } catch (Throwable t) {
            setException(t);
            return false;
        }
    }

    public boolean cancel(boolean stop) {
        if (state != 0) return false;
        if (stop && runner != null) Rt.interrupt(runner);
        finish(3);
        return true;
    }

    public boolean isCancelled() {
        return state == 3;
    }

    public boolean isDone() {
        return state != 0;
    }

    private V report() throws ExecutionException {
        if (state == 3) throw new CancellationException();
        if (state == 2) throw new ExecutionException(error);
        return value;
    }

    public V get() throws InterruptedException, ExecutionException {
        while (state == 0) Rt.await(this);
        return report();
    }

    public V get(long t, TimeUnit u)
            throws InterruptedException, ExecutionException, TimeoutException {
        long end = System.currentTimeMillis() + u.toMillis(t);
        while (state == 0) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) throw new TimeoutException();
            Rt.await(this, left);
        }
        return report();
    }
}
