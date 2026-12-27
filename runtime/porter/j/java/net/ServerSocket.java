package porter.j.java.net;

import porter.Rt;
import porter.net.InetAddress;
import porter.net.InetSocketAddress;
import porter.net.Socket;
import porter.net.SocketAddress;
import porter.net.SocketException;
import porter.net.Wire;

import java.io.IOException;

public class ServerSocket implements java.io.Closeable {
    private Wire wire;
    private boolean closed;
    private int timeout;

    public ServerSocket() {}

    public ServerSocket(int port) throws IOException {
        wire = Wire.listen(port);
    }

    public ServerSocket(int port, int back) throws IOException {
        this(port);
    }

    public ServerSocket(int port, int back, InetAddress a) throws IOException {
        this(port);
    }

    public void bind(SocketAddress a) throws IOException {
        wire = Wire.listen(((InetSocketAddress) a).getPort());
    }

    public void bind(SocketAddress a, int back) throws IOException {
        bind(a);
    }

    public Wire wire() {
        return wire;
    }

    public Socket accept() throws IOException {
        long end = System.currentTimeMillis() + timeout;
        while (!closed) {
            Wire w = wire.accept();
            if (w != null) return new Socket(w);
            long left = end - System.currentTimeMillis();
            if (timeout > 0 && left <= 0)
                throw new java.net.SocketTimeoutException("Accept timed out");
            Rt.netWait(timeout > 0 ? left : 0);
        }
        throw new SocketException("Socket closed");
    }

    public void close() {
        if (closed) return;
        closed = true;
        if (wire != null) wire.close();
    }

    public boolean isClosed() {
        return closed;
    }

    public boolean isBound() {
        return wire != null;
    }

    public int getLocalPort() {
        return wire == null ? -1 : wire.port();
    }

    public InetAddress getInetAddress() {
        return InetAddress.getLoopbackAddress();
    }

    public SocketAddress getLocalSocketAddress() {
        return wire == null ? null : new InetSocketAddress(getInetAddress(), getLocalPort());
    }

    public void setSoTimeout(int t) {
        timeout = t;
    }

    public void setPerformancePreferences(int a, int b, int c) {}

    public void setReuseAddress(boolean b) {}

    public boolean getReuseAddress() {
        return false;
    }

    public void setReceiveBufferSize(int n) {}

    public int getReceiveBufferSize() {
        return 65536;
    }
}
