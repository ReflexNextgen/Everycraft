package porter.j.java.nio.channels;

public abstract class SelectionKey {
    public static final int OP_READ = 1, OP_WRITE = 4, OP_CONNECT = 8, OP_ACCEPT = 16;
    private Object attachment;

    protected SelectionKey() {}

    public abstract SelectableChannel channel();

    public abstract Selector selector();

    public abstract boolean isValid();

    public abstract void cancel();

    public abstract int interestOps();

    public abstract SelectionKey interestOps(int n);

    public abstract int readyOps();

    public final Object attach(Object o) {
        Object was = attachment;
        attachment = o;
        return was;
    }

    public final Object attachment() {
        return attachment;
    }
}
