package porter.j.java.util.zip;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.zip.Deflater;

public class DeflaterOutputStream extends FilterOutputStream {
    protected Deflater def;
    protected byte[] buf;
    private boolean closed;

    public DeflaterOutputStream(OutputStream o, Deflater d, int n) {
        super(o);
        def = d;
        buf = new byte[Math.max(n, 512)];
    }

    public DeflaterOutputStream(OutputStream o, Deflater d) {
        this(o, d, 4096);
    }

    public DeflaterOutputStream(OutputStream o) {
        this(o, new Deflater(), 4096);
    }

    public DeflaterOutputStream(OutputStream o, boolean sync) {
        this(o);
    }

    public void write(int b) throws IOException {
        write(new byte[] {(byte) b}, 0, 1);
    }

    public void write(byte[] b, int off, int len) throws IOException {
        if (len <= 0) return;
        def.setInput(b, off, len);
        while (!def.needsInput()) deflate();
    }

    protected void deflate() throws IOException {
        int n = def.deflate(buf, 0, buf.length);
        if (n > 0) out.write(buf, 0, n);
    }

    public void finish() throws IOException {
        if (def.finished()) return;
        def.finish();
        while (!def.finished()) deflate();
    }

    public void flush() throws IOException {
        out.flush();
    }

    public void close() throws IOException {
        if (closed) return;
        closed = true;
        finish();
        def.end();
        out.close();
    }
}
