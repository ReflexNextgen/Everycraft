package porter.j.java.net;

import porter.net.InetAddress;
import porter.net.SocketAddress;

public final class DatagramPacket {
    private byte[] data;
    private int len;
    private InetAddress address;
    private SocketAddress to;

    public DatagramPacket(byte[] b, int n) {
        data = b;
        len = n;
    }

    public DatagramPacket(byte[] b, int n, InetAddress a, int port) {
        this(b, n);
        address = a;
    }

    public DatagramPacket(byte[] b, int n, SocketAddress a) {
        this(b, n);
        to = a;
    }

    public InetAddress getAddress() {
        return address;
    }

    public SocketAddress getSocketAddress() {
        return to;
    }

    public byte[] getData() {
        return data;
    }

    public int getLength() {
        return len;
    }

    public int getOffset() {
        return 0;
    }

    public int getPort() {
        return 0;
    }
}
