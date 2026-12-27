package porter.j.java.util.concurrent;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public interface Future<V> {
    boolean cancel(boolean b);

    boolean isCancelled();

    boolean isDone();

    V get() throws InterruptedException, ExecutionException;

    V get(long t, TimeUnit u) throws InterruptedException, ExecutionException, TimeoutException;
}
