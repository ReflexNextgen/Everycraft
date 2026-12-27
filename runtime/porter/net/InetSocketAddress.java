package porter.net;

public class InetSocketAddress extends SocketAddress {
    private final InetAddress at;
    private final int port;

    public InetSocketAddress(InetAddress a, int port) {
        at = a == null ? any() : a;
        this.port = port;
    }

    public InetSocketAddress(int port) {
        this((InetAddress) null, port);
    }

    public InetSocketAddress(String h, int port) {
        this(find(h), port);
    }

    private static InetAddress any() {
        try {
            return InetAddress.getByAddress(new byte[4]);
        } catch (UnknownHostException e) {
            throw new IllegalStateException(e);
        }
    }

    private static InetAddress find(String h) {
        try {
            return InetAddress.getByName(h);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException(h);
        }
    }

    public static InetSocketAddress createUnresolved(String h, int port) {
        return new InetSocketAddress(h, port);
    }

    public final InetAddress getAddress() {
        return at;
    }

    public final int getPort() {
        return port;
    }

    public final String getHostName() {
        return at.getHostName();
    }

    public final String getHostString() {
        return at.getHostName();
    }

    public final boolean isUnresolved() {
        return false;
    }

    public final int hashCode() {
        return at.hashCode() + port;
    }

    public final boolean equals(Object o) {
        return o instanceof InetSocketAddress
                && ((InetSocketAddress) o).port == port
                && ((InetSocketAddress) o).at.equals(at);
    }

    public String toString() {
        return at + ":" + port;
    }
}
