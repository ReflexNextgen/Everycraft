package porter.j.java.net;

import porter.Rt;
import porter.net.InetAddress;

import java.io.IOException;

public class DatagramSocket implements java.io.Closeable {
    private int timeout;
    private boolean closed;

    public DatagramSocket() {}

    public DatagramSocket(int port) {}

    public DatagramSocket(int port, InetAddress a) {}

    public void send(DatagramPacket p) throws IOException {}

    public void receive(DatagramPacket p) throws IOException {
        long end = System.currentTimeMillis() + timeout;
        try {
            while (!closed && (timeout <= 0 || System.currentTimeMillis() < end)) Rt.sleep(250);
        } catch (InterruptedException e) {
            closed = true;
        }
        if (closed) throw new porter.net.SocketException("Socket closed");
        throw Timeouts.timeout();
    }

    public void setSoTimeout(int t) {
        timeout = t;
    }

    public void close() {
        closed = true;
    }

    public boolean isClosed() {
        return closed;
    }
}
