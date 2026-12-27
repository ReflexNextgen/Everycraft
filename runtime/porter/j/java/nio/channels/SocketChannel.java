package porter.j.java.nio.channels;

import porter.Rt;
import porter.net.ConnectException;
import porter.net.Socket;
import porter.net.SocketAddress;
import porter.net.Wire;

import java.io.IOException;
import java.nio.ByteBuffer;

public class SocketChannel extends SelectableChannel
        implements java.nio.channels.ByteChannel,
                java.nio.channels.ScatteringByteChannel,
                java.nio.channels.GatheringByteChannel {
    private final byte[] box = new byte[8192];
    private final Socket socket;
    private Wire wire;
    private boolean connected;

    public SocketChannel() {
        socket = new Socket();
    }

    SocketChannel(Wire w) {
        wire = w;
        socket = new Socket(w);
        connected = true;
    }

    public static SocketChannel open() {
        return new SocketChannel();
    }

    int ready() {
        if (wire == null) return 0;
        int s = wire.state();
        if (!connected) return s == 0 ? 0 : SelectionKey.OP_CONNECT;
        return (wire.avail() > 0 || s == 2 ? SelectionKey.OP_READ : 0)
                | (s == 2 || wire.room() ? SelectionKey.OP_WRITE : 0);
    }

    public int validOps() {
        return SelectionKey.OP_READ | SelectionKey.OP_WRITE | SelectionKey.OP_CONNECT;
    }

    void shut() throws IOException {
        socket.close();
    }

    public SocketChannel bind(SocketAddress a) {
        return this;
    }

    public Socket socket() {
        return socket;
    }

    public boolean connect(SocketAddress a) throws IOException {
        wire = Wire.dial(a);
        socket.use(wire);
        return wire.state() != 0 && finishConnect();
    }

    public boolean finishConnect() throws IOException {
        if (connected) return true;
        while (isBlocking() && wire.state() == 0) Rt.netWait(1000);
        if (wire.state() == 2) throw new ConnectException(wire.why());
        return connected = wire.state() == 1;
    }

    public boolean isConnected() {
        return connected;
    }

    public boolean isConnectionPending() {
        return wire != null && !connected;
    }

    public SocketAddress getRemoteAddress() {
        return socket.getRemoteSocketAddress();
    }

    public SocketAddress getLocalAddress() {
        return socket.getLocalSocketAddress();
    }

    public int read(ByteBuffer b) throws IOException {
        if (!isOpen()) throw new java.nio.channels.ClosedChannelException();
        if (!b.hasRemaining()) return 0;
        while (isBlocking() && wire.avail() == 0 && wire.state() == 1) Rt.netWait(1000);
        if (wire.avail() == 0) return wire.state() == 2 ? -1 : 0;
        int done = 0;
        while (b.hasRemaining()) {
            int n = wire.read(box, 0, Math.min(box.length, b.remaining()));
            if (n <= 0) break;
            b.put(box, 0, n);
            done += n;
        }
        return done;
    }

    public long read(ByteBuffer[] b, int off, int len) throws IOException {
        long all = 0;
        for (int i = off; i < off + len; i++) {
            if (!b[i].hasRemaining()) continue;
            int n = read(b[i]);
            if (n < 0) return all == 0 ? -1 : all;
            all += n;
            if (b[i].hasRemaining()) break;
        }
        return all;
    }

    public long read(ByteBuffer[] b) throws IOException {
        return read(b, 0, b.length);
    }

    public int write(ByteBuffer b) throws IOException {
        if (!isOpen()) throw new java.nio.channels.ClosedChannelException();
        if (wire.state() == 2) throw new porter.net.SocketException("Connection reset");
        int done = 0;
        while (b.hasRemaining() && wire.room()) {
            int n = Math.min(box.length, b.remaining());
            b.get(box, 0, n);
            wire.write(box, 0, n);
            done += n;
        }
        return done;
    }

    public long write(ByteBuffer[] b, int off, int len) throws IOException {
        long all = 0;
        for (int i = off; i < off + len; i++) {
            all += write(b[i]);
            if (b[i].hasRemaining()) break;
        }
        return all;
    }

    public long write(ByteBuffer[] b) throws IOException {
        return write(b, 0, b.length);
    }

    public SocketChannel shutdownInput() {
        socket.shutdownInput();
        return this;
    }

    public SocketChannel shutdownOutput() {
        socket.shutdownOutput();
        return this;
    }
}
