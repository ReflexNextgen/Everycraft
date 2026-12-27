package porter.j.java.util.concurrent;

import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

public interface ScheduledExecutorService extends ExecutorService {
    ScheduledFuture<?> schedule(Runnable r, long d, TimeUnit u);

    <V> ScheduledFuture<V> schedule(Callable<V> c, long d, TimeUnit u);

    ScheduledFuture<?> scheduleAtFixedRate(Runnable r, long d, long p, TimeUnit u);

    ScheduledFuture<?> scheduleWithFixedDelay(Runnable r, long d, long p, TimeUnit u);
}
