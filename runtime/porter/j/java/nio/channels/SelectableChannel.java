package porter.j.java.nio.channels;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public abstract class SelectableChannel implements java.nio.channels.Channel {
    private final List<Selector.Key> keys = new ArrayList<>();
    private boolean open = true, blocking = true;

    protected SelectableChannel() {}

    abstract int ready();

    abstract void shut() throws IOException;

    public abstract int validOps();

    public porter.j.java.nio.channels.spi.SelectorProvider provider() {
        return porter.j.java.nio.channels.spi.SelectorProvider.provider();
    }

    public SelectableChannel configureBlocking(boolean b) throws IOException {
        blocking = b;
        return this;
    }

    public boolean isBlocking() {
        return blocking;
    }

    public boolean isRegistered() {
        return !keys.isEmpty();
    }

    void forget(Selector.Key k) {
        keys.remove(k);
    }

    public SelectionKey keyFor(Selector s) {
        for (Selector.Key k : keys) if (k.selector() == s) return k;
        return null;
    }

    public SelectionKey register(Selector s, int ops, Object o) throws IOException {
        if (!open) throw new java.nio.channels.ClosedChannelException();
        SelectionKey k = keyFor(s);
        if (k == null) {
            k = s.add(this);
            keys.add((Selector.Key) k);
        }
        k.interestOps(ops);
        k.attach(o);
        return k;
    }

    public SelectionKey register(Selector s, int ops) throws IOException {
        return register(s, ops, null);
    }

    public final boolean isOpen() {
        return open;
    }

    public final void close() throws IOException {
        if (!open) return;
        open = false;
        for (Selector.Key k : new ArrayList<>(keys)) k.cancel();
        shut();
    }
}
