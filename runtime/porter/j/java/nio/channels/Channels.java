package porter.j.java.nio.channels;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.WritableByteChannel;

public final class Channels {
    public static ReadableByteChannel newChannel(InputStream in) {
        return new ReadableByteChannel() {
            private boolean open = true;

            public int read(ByteBuffer b) throws IOException {
                byte[] t = new byte[Math.min(b.remaining(), 1 << 16)];
                int n = in.read(t, 0, t.length);
                if (n > 0) b.put(t, 0, n);
                return n;
            }

            public boolean isOpen() {
                return open;
            }

            public void close() throws IOException {
                open = false;
                in.close();
            }
        };
    }

    public static WritableByteChannel newChannel(OutputStream out) {
        return new WritableByteChannel() {
            private boolean open = true;

            public int write(ByteBuffer b) throws IOException {
                byte[] t = new byte[b.remaining()];
                b.get(t);
                out.write(t);
                return t.length;
            }

            public boolean isOpen() {
                return open;
            }

            public void close() throws IOException {
                open = false;
                out.close();
            }
        };
    }

    public static InputStream newInputStream(ReadableByteChannel c) {
        return new InputStream() {
            public int read() throws IOException {
                byte[] b = new byte[1];
                return read(b, 0, 1) < 1 ? -1 : b[0] & 255;
            }

            public int read(byte[] b, int off, int len) throws IOException {
                return c.read(ByteBuffer.wrap(b, off, len));
            }

            public void close() throws IOException {
                c.close();
            }
        };
    }

    public static OutputStream newOutputStream(WritableByteChannel c) {
        return new OutputStream() {
            public void write(int v) throws IOException {
                write(new byte[] {(byte) v}, 0, 1);
            }

            public void write(byte[] b, int off, int len) throws IOException {
                ByteBuffer t = ByteBuffer.wrap(b, off, len);
                while (t.hasRemaining()) c.write(t);
            }

            public void close() throws IOException {
                c.close();
            }
        };
    }
}
