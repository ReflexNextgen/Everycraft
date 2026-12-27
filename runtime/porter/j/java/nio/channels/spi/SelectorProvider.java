package porter.j.java.nio.channels.spi;

import porter.j.java.nio.channels.ServerSocketChannel;
import porter.j.java.nio.channels.SocketChannel;

import java.io.IOException;

public class SelectorProvider {
    private static final SelectorProvider ONE = new SelectorProvider();

    public static SelectorProvider provider() {
        return ONE;
    }

    public AbstractSelector openSelector() throws IOException {
        return new AbstractSelector();
    }

    public SocketChannel openSocketChannel() throws IOException {
        return new SocketChannel();
    }

    public ServerSocketChannel openServerSocketChannel() throws IOException {
        return new ServerSocketChannel();
    }

    public java.nio.channels.DatagramChannel openDatagramChannel() throws IOException {
        throw new IOException("There is no UDP in a browser");
    }
}
