package porter.j.java.util.concurrent.locks;

import porter.Rt;

public class LockSupport {
    public static void park() {
        Rt.park(0);
    }

    public static void park(Object o) {
        Rt.park(0);
    }

    public static void parkNanos(long n) {
        if (n > 0) Rt.park(Math.max(1, n / 1000000));
    }

    public static void parkNanos(Object o, long n) {
        parkNanos(n);
    }

    public static void parkUntil(long t) {
        Rt.park(Math.max(1, t - System.currentTimeMillis()));
    }

    public static void parkUntil(Object o, long t) {
        parkUntil(t);
    }

    public static void unpark(Thread t) {
        if (t != null) Rt.unpark(t);
    }
}
