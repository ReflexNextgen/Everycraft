package porter.j.java.net;

import porter.net.InetAddress;

public final class Inet6Address extends InetAddress {
    public Inet6Address(String host, byte[] b) {
        super(host, b);
    }

    public static Inet6Address getByAddress(String host, byte[] b, int scope) {
        return new Inet6Address(host, b);
    }

    public int getScopeId() {
        return 0;
    }

    public boolean isIPv4CompatibleAddress() {
        return false;
    }
}
