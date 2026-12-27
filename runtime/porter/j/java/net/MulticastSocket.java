package porter.j.java.net;

import porter.net.InetAddress;

public class MulticastSocket extends DatagramSocket {
    public MulticastSocket(int port) {
        super(port);
    }

    public void joinGroup(InetAddress a) {}

    public void leaveGroup(InetAddress a) {}

    public void setTimeToLive(int t) {}
}
