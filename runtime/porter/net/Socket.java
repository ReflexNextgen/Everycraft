package porter.net;

import porter.Rt;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class Socket implements java.io.Closeable {
    private Wire wire;
    private int timeout;
    private boolean closed, noIn, noOut;

    public Socket() {}

    public Socket(Wire w) {
        wire = w;
    }

    public Socket(InetAddress a, int port) throws IOException {
        connect(new InetSocketAddress(a, port), 0);
    }

    public Socket(String h, int port) throws IOException {
        this(InetAddress.getByName(h), port);
    }

    public void use(Wire w) {
        wire = w;
    }

    public void bind(SocketAddress a) {}

    public void connect(SocketAddress a) throws IOException {
        connect(a, 0);
    }

    public void connect(SocketAddress a, int ms) throws IOException {
        wire = Wire.dial(a);
        long end = System.currentTimeMillis() + (ms > 0 ? Math.max(ms, 60000) : 60000);
        while (wire.state() == 0) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) {
                close();
                throw new java.net.SocketTimeoutException("connect timed out");
            }
            Rt.netWait(left);
        }
        if (wire.state() == 2) throw new ConnectException(wire.why());
    }

    private void check() throws SocketException {
        if (closed) throw new SocketException("Socket closed");
        if (wire == null) throw new SocketException("Socket is not connected");
    }

    public InputStream getInputStream() throws IOException {
        check();
        return new InputStream() {
            public int read() throws IOException {
                byte[] b = new byte[1];
                return read(b, 0, 1) < 0 ? -1 : b[0] & 255;
            }

            public int read(byte[] b, int off, int len) throws IOException {
                if (len == 0) return 0;
                long end = System.currentTimeMillis() + timeout;
                while (wire.avail() == 0) {
                    check();
                    if (noIn || wire.state() == 2) return -1;
                    long left = end - System.currentTimeMillis();
                    if (timeout > 0 && left <= 0)
                        throw new java.net.SocketTimeoutException("Read timed out");
                    Rt.netWait(timeout > 0 ? left : 0);
                }
                return wire.read(b, off, len);
            }

            public int available() {
                return wire.avail();
            }

            public void close() throws IOException {
                Socket.this.close();
            }
        };
    }

    public OutputStream getOutputStream() throws IOException {
        check();
        return new OutputStream() {
            public void write(int v) throws IOException {
                write(new byte[] {(byte) v}, 0, 1);
            }

            public void write(byte[] b, int off, int len) throws IOException {
                check();
                while (wire.state() == 1 && !wire.room()) Rt.netWait(1000);
                check();
                if (noOut || wire.state() == 2) throw new SocketException("Connection reset");
                wire.write(b, off, len);
            }

            public void close() throws IOException {
                Socket.this.close();
            }
        };
    }

    public void close() throws IOException {
        if (closed) return;
        closed = true;
        if (wire != null) wire.close();
    }

    public void shutdownInput() {
        noIn = true;
    }

    public void shutdownOutput() {
        noOut = true;
    }

    public boolean isInputShutdown() {
        return noIn;
    }

    public boolean isOutputShutdown() {
        return noOut;
    }

    public boolean isClosed() {
        return closed;
    }

    public boolean isBound() {
        return wire != null;
    }

    public boolean isConnected() {
        return wire != null;
    }

    public SocketAddress getRemoteSocketAddress() {
        return wire == null ? null : wire.remote;
    }

    public SocketAddress getLocalSocketAddress() {
        return new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);
    }

    public InetAddress getInetAddress() {
        return wire == null ? null : ((InetSocketAddress) wire.remote).getAddress();
    }

    public InetAddress getLocalAddress() {
        return InetAddress.getLoopbackAddress();
    }

    public int getPort() {
        return wire == null ? 0 : ((InetSocketAddress) wire.remote).getPort();
    }

    public int getLocalPort() {
        return 0;
    }

    public void setSoTimeout(int t) throws SocketException {
        timeout = t;
    }

    public int getSoTimeout() {
        return timeout;
    }

    public void setTcpNoDelay(boolean b) {}

    public boolean getTcpNoDelay() {
        return true;
    }

    public void setKeepAlive(boolean b) {}

    public boolean getKeepAlive() {
        return false;
    }

    public void setReuseAddress(boolean b) {}

    public boolean getReuseAddress() {
        return false;
    }

    public void setTrafficClass(int t) throws SocketException {}

    public int getTrafficClass() {
        return 0;
    }

    public void setSoLinger(boolean b, int n) {}

    public int getSoLinger() {
        return -1;
    }

    public void setSendBufferSize(int n) {}

    public int getSendBufferSize() {
        return 65536;
    }

    public void setReceiveBufferSize(int n) {}

    public int getReceiveBufferSize() {
        return 65536;
    }

    public void setPerformancePreferences(int a, int b, int c) {}
}
