package porter.j.java.util;

public abstract class TimerTask implements Runnable {
    long at, period;
    boolean cancelled;

    protected TimerTask() {}

    public abstract void run();

    public boolean cancel() {
        boolean b = !cancelled;
        cancelled = true;
        return b;
    }
}
