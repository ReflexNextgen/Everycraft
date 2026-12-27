package porter.j.java.net;

import porter.net.InetAddress;

import java.util.Collections;
import java.util.Enumeration;

public final class NetworkInterface {
    private NetworkInterface() {}

    public static Enumeration<NetworkInterface> getNetworkInterfaces() {
        return Collections.emptyEnumeration();
    }

    public static NetworkInterface getByInetAddress(InetAddress a) {
        return null;
    }

    public static NetworkInterface getByName(String s) {
        return null;
    }

    public Enumeration<InetAddress> getInetAddresses() {
        return Collections.emptyEnumeration();
    }

    public byte[] getHardwareAddress() {
        return null;
    }

    public String getName() {
        return "web";
    }

    public String getDisplayName() {
        return "web";
    }

    public boolean isLoopback() {
        return false;
    }

    public boolean isVirtual() {
        return false;
    }

    public boolean isUp() {
        return true;
    }
}
