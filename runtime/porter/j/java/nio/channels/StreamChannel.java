package porter.j.java.nio.channels;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;

public class StreamChannel extends FileChannel {
    private final InputStream in;

    public StreamChannel(InputStream in) {
        super("", false, false);
        this.in = in;
    }

    @Override
    public int read(ByteBuffer b) {
        byte[] t = new byte[b.remaining()];
        try {
            int n = in.read(t);
            if (n > 0) b.put(t, 0, n);
            return n;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public long size() {
        try {
            return in.available();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void close() {
        try {
            in.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
