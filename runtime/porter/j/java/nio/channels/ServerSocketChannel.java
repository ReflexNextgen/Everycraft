package porter.j.java.nio.channels;

import porter.Rt;
import porter.j.java.net.ServerSocket;
import porter.net.SocketAddress;
import porter.net.Wire;

import java.io.IOException;

public class ServerSocketChannel extends SelectableChannel {
    private final ServerSocket socket = new ServerSocket();

    public static ServerSocketChannel open() {
        return new ServerSocketChannel();
    }

    int ready() {
        return socket.wire() != null && socket.wire().waiting() ? SelectionKey.OP_ACCEPT : 0;
    }

    public int validOps() {
        return SelectionKey.OP_ACCEPT;
    }

    void shut() {
        socket.close();
    }

    public ServerSocket socket() {
        return socket;
    }

    public ServerSocketChannel bind(SocketAddress a) throws IOException {
        socket.bind(a);
        return this;
    }

    public ServerSocketChannel bind(SocketAddress a, int back) throws IOException {
        return bind(a);
    }

    public SocketAddress getLocalAddress() {
        return socket.getLocalSocketAddress();
    }

    public SocketChannel accept() throws IOException {
        if (!isOpen()) throw new java.nio.channels.ClosedChannelException();
        for (; ; ) {
            Wire w = socket.wire().accept();
            if (w != null) return new SocketChannel(w);
            if (!isBlocking()) return null;
            Rt.netWait(1000);
        }
    }
}
