package porter.j.java.util;

import porter.Rt;

import java.util.ArrayList;
import java.util.List;

public class Timer {
    private final List<TimerTask> tasks = new ArrayList<>();
    private Thread thread;
    private boolean dead;
    private final String name;

    public Timer() {
        this("Timer");
    }

    public Timer(boolean daemon) {
        this("Timer");
    }

    public Timer(String name, boolean daemon) {
        this(name);
    }

    public Timer(String name) {
        this.name = name;
    }

    private void loop() {
        while (!dead) {
            TimerTask next = null;
            for (TimerTask t : tasks) if (next == null || t.at < next.at) next = t;
            if (next == null) {
                thread = null;
                return;
            }
            long wait = next.at - System.currentTimeMillis();
            if (wait > 0) {
                Rt.park(wait);
                continue;
            }
            if (next.period > 0 && !next.cancelled) next.at += next.period;
            else tasks.remove(next);
            if (!next.cancelled) next.run();
        }
    }

    private void add(TimerTask t, long delay, long period) {
        t.at = System.currentTimeMillis() + delay;
        t.period = period;
        tasks.add(t);
        if (thread == null) {
            thread = new Thread(this::loop, name);
            Rt.start(thread);
        } else Rt.unpark(thread);
    }

    public void schedule(TimerTask t, long delay) {
        add(t, delay, 0);
    }

    public void schedule(TimerTask t, long delay, long period) {
        add(t, delay, period);
    }

    public void scheduleAtFixedRate(TimerTask t, long delay, long period) {
        add(t, delay, period);
    }

    public void cancel() {
        dead = true;
        tasks.clear();
    }

    public int purge() {
        return 0;
    }
}
