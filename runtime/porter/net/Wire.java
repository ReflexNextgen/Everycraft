package porter.net;

import porter.JS;
import porter.Rt;

import java.io.IOException;

public final class Wire {
    private static int guests;
    public final int id;
    public final SocketAddress remote;
    private boolean closed;

    private Wire(int id, SocketAddress remote) {
        this.id = id;
        this.remote = remote;
    }

    public static Wire dial(SocketAddress a) {
        InetSocketAddress to = (InetSocketAddress) a;
        return new Wire(JS.netDial(to.getHostString(), to.getPort()), a);
    }

    public static Wire listen(int port) throws IOException {
        int id = JS.netListen(port);
        while (id != 0 && JS.netState(id) == 0) Rt.netWait(1000);
        if (id == 0 || JS.netState(id) != 1)
            throw new java.net.BindException(
                    id == 0 ? "Port " + port + " is not available" : JS.netWhy(id));
        return new Wire(id, null);
    }

    public Wire accept() throws UnknownHostException {
        int k = JS.netAccept(id);
        if (k == 0) return null;
        int n = ++guests;
        return new Wire(
                k,
                new InetSocketAddress(
                        InetAddress.getByAddress(
                                new byte[] {10, (byte) (n >> 16), (byte) (n >> 8), (byte) n}),
                        25565));
    }

    public int port() {
        return JS.netPort(id);
    }

    public boolean waiting() {
        return JS.netWaiting(id) > 0;
    }

    public int state() {
        return closed ? 2 : JS.netState(id);
    }

    public String why() {
        return JS.netWhy(id);
    }

    public int avail() {
        return closed ? 0 : JS.netAvail(id);
    }

    public boolean room() {
        return !closed && JS.netRoom(id);
    }

    public int read(byte[] b, int off, int len) {
        return JS.netRead(id, b, off, len);
    }

    public void write(byte[] b, int off, int len) {
        JS.netWrite(id, b, off, len);
    }

    public boolean closed() {
        return closed;
    }

    public void close() {
        if (closed) return;
        closed = true;
        JS.netClose(id);
    }
}
