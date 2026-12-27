package porter.j.java.util.zip;

import java.io.IOException;
import java.io.OutputStream;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

public class GZIPOutputStream extends DeflaterOutputStream {
    protected CRC32 crc = new CRC32();
    private int size;
    private boolean done;

    public GZIPOutputStream(OutputStream o) throws IOException {
        this(o, 4096);
    }

    public GZIPOutputStream(OutputStream o, int n) throws IOException {
        super(o, new Deflater(-1, true), n);
        o.write(new byte[] {31, (byte) 139, 8, 0, 0, 0, 0, 0, 0, 0});
    }

    public GZIPOutputStream(OutputStream o, boolean sync) throws IOException {
        this(o, 4096);
    }

    public void write(byte[] b, int off, int len) throws IOException {
        super.write(b, off, len);
        crc.update(b, off, len);
        size += len;
    }

    private void word(int v) throws IOException {
        out.write(new byte[] {(byte) v, (byte) (v >> 8), (byte) (v >> 16), (byte) (v >> 24)});
    }

    public void finish() throws IOException {
        if (done) return;
        done = true;
        super.finish();
        word((int) crc.getValue());
        word(size);
    }
}
