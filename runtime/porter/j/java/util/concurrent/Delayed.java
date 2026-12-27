package porter.j.java.util.concurrent;

import java.util.concurrent.TimeUnit;

public interface Delayed extends Comparable<Delayed> {
    long getDelay(TimeUnit u);
}
