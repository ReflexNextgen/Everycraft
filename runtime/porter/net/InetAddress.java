package porter.net;

import porter.j.java.net.Inet4Address;
import porter.j.java.net.Inet6Address;

public class InetAddress implements java.io.Serializable {
    private final String host;
    private final byte[] at;

    protected InetAddress(String host, byte[] at) {
        this.host = host;
        this.at = at;
    }

    private static byte[] numbers(String h) {
        String[] p = h.split("\\.", -1);
        byte[] b = new byte[4];
        if (p.length != 4) return null;
        for (int i = 0; i < 4; i++) {
            if (p[i].isEmpty() || p[i].length() > 3) return null;
            int v = 0;
            for (char c : p[i].toCharArray()) {
                if (c < '0' || c > '9') return null;
                v = v * 10 + c - '0';
            }
            if (v > 255) return null;
            b[i] = (byte) v;
        }
        return b;
    }

    public static InetAddress getByName(String h) throws UnknownHostException {
        if (h == null || h.isEmpty() || h.equals("localhost")) return getLoopbackAddress();
        byte[] b = numbers(h);
        return new Inet4Address(h, b == null ? new byte[4] : b);
    }

    public static InetAddress[] getAllByName(String h) throws UnknownHostException {
        return new InetAddress[] {getByName(h)};
    }

    public static InetAddress getByAddress(String h, byte[] b) throws UnknownHostException {
        return b.length == 4 ? new Inet4Address(h, b.clone()) : new Inet6Address(h, b.clone());
    }

    public static InetAddress getByAddress(byte[] b) throws UnknownHostException {
        return getByAddress(null, b);
    }

    public static InetAddress getLocalHost() throws UnknownHostException {
        return getLoopbackAddress();
    }

    public static InetAddress getLoopbackAddress() {
        return new Inet4Address("localhost", new byte[] {127, 0, 0, 1});
    }

    public byte[] getAddress() {
        return at.clone();
    }

    private boolean blank() {
        for (byte b : at) if (b != 0) return false;
        return true;
    }

    public String getHostName() {
        return host != null ? host : getHostAddress();
    }

    public String getCanonicalHostName() {
        return getHostName();
    }

    public String getHostAddress() {
        if (host != null && blank()) return host;
        StringBuilder s = new StringBuilder();
        if (at.length == 4)
            for (int i = 0; i < 4; i++) s.append(i > 0 ? "." : "").append(at[i] & 255);
        else
            for (int i = 0; i < 16; i += 2)
                s.append(i > 0 ? ":" : "")
                        .append(Integer.toHexString((at[i] & 255) << 8 | at[i + 1] & 255));
        return s.toString();
    }

    public boolean isAnyLocalAddress() {
        return host == null && blank();
    }

    public boolean isLoopbackAddress() {
        return at.length == 4 && at[0] == 127;
    }

    public boolean isLinkLocalAddress() {
        return false;
    }

    public boolean isSiteLocalAddress() {
        return at.length == 4 && (at[0] == 10 || at[0] == (byte) 192 && at[1] == (byte) 168);
    }

    public boolean isMulticastAddress() {
        return at.length == 4 && (at[0] & 0xF0) == 0xE0;
    }

    public boolean isReachable(int ms) {
        return true;
    }

    public int hashCode() {
        return getHostAddress().hashCode();
    }

    public boolean equals(Object o) {
        return o instanceof InetAddress
                && ((InetAddress) o).getHostAddress().equals(getHostAddress());
    }

    public String toString() {
        return (host == null ? "" : host) + "/" + getHostAddress();
    }
}
