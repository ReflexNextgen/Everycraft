package porter.j.java.nio.channels;

import porter.Rt;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class Selector implements java.io.Closeable {
    static final class Key extends SelectionKey {
        private final Selector at;
        private final SelectableChannel ch;
        private int want, ready;
        private boolean dead;

        Key(Selector at, SelectableChannel ch) {
            this.at = at;
            this.ch = ch;
        }

        private void check() {
            if (dead) throw new java.nio.channels.CancelledKeyException();
        }

        public SelectableChannel channel() {
            return ch;
        }

        public Selector selector() {
            return at;
        }

        public boolean isValid() {
            return !dead;
        }

        public void cancel() {
            if (dead) return;
            dead = true;
            at.keys.remove(this);
            at.selected.remove(this);
            ch.forget(this);
        }

        public int interestOps() {
            check();
            return want;
        }

        public SelectionKey interestOps(int n) {
            check();
            want = n;
            return this;
        }

        public int readyOps() {
            check();
            return ready;
        }
    }

    private final Set<SelectionKey> keys = new HashSet<>(), selected = new HashSet<>();
    private boolean woken, open = true;
    private Thread sleeper;

    protected Selector() {}

    public static Selector open() {
        return new Selector();
    }

    Key add(SelectableChannel c) {
        Key k = new Key(this, c);
        keys.add(k);
        wakeup();
        return k;
    }

    private int scan() {
        int n = 0;
        for (SelectionKey s : new ArrayList<>(keys)) {
            Key k = (Key) s;
            k.ready = k.want == 0 ? 0 : k.want & k.ch.ready();
            if (k.ready == 0) continue;
            selected.add(k);
            n++;
        }
        return n;
    }

    public int select() {
        return select(0);
    }

    public int select(long ms) {
        long end = System.currentTimeMillis() + ms;
        for (; ; ) {
            int n = scan();
            long left = end - System.currentTimeMillis();
            if (n > 0
                    || woken
                    || !open
                    || ms > 0 && left <= 0
                    || Rt.isInterrupted(Rt.currentThread())) {
                woken = false;
                return n;
            }
            sleeper = Rt.currentThread();
            if (keys.isEmpty()) Rt.park(ms > 0 ? left : 0);
            else Rt.netWait(ms > 0 ? left : 0);
            sleeper = null;
        }
    }

    public int selectNow() {
        woken = false;
        return scan();
    }

    public Selector wakeup() {
        woken = true;
        if (sleeper != null) Rt.unpark(sleeper);
        return this;
    }

    public Set<SelectionKey> keys() {
        return keys;
    }

    public Set<SelectionKey> selectedKeys() {
        return selected;
    }

    public boolean isOpen() {
        return open;
    }

    public porter.j.java.nio.channels.spi.SelectorProvider provider() {
        return porter.j.java.nio.channels.spi.SelectorProvider.provider();
    }

    public void close() {
        open = false;
        for (SelectionKey k : new ArrayList<>(keys)) k.cancel();
        wakeup();
    }
}
