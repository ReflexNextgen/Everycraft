package porter.io;

import porter.JS;

import java.io.EOFException;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

public class RandomAccessFile {
    private final String path;
    private final byte[] small = new byte[8];
    private int pos;

    public RandomAccessFile(String f, String mode) throws FileNotFoundException {
        this(new File(f), mode);
    }

    public RandomAccessFile(File f, String mode) throws FileNotFoundException {
        path = f.getAbsolutePath();
        if (JS.kind(path) == 0 && mode.startsWith("rw")) JS.make(path, false);
        if (JS.kind(path) != 2) throw new FileNotFoundException(path);
    }

    public long length() {
        return JS.size(path);
    }

    public void setLength(long n) {
        JS.truncate(path, (int) n);
    }

    public void seek(long p) {
        pos = (int) p;
    }

    public long getFilePointer() {
        return pos;
    }

    public int read(byte[] b) {
        return read(b, 0, b.length);
    }

    public int read(byte[] b, int off, int len) {
        int n = JS.read(path, pos, b, off, len);
        if (n > 0) pos += n;
        return n;
    }

    private void need(int n) throws IOException {
        if (read(small, 0, n) != n) throw new EOFException();
    }

    public byte readByte() throws IOException {
        need(1);
        return small[0];
    }

    public int readInt() throws IOException {
        need(4);
        return small[0] << 24 | (small[1] & 255) << 16 | (small[2] & 255) << 8 | small[3] & 255;
    }

    public void write(byte[] b) {
        write(b, 0, b.length);
    }

    public void write(byte[] b, int off, int len) {
        JS.write(path, pos, b, off, len);
        pos += len;
    }

    public void write(int v) {
        small[0] = (byte) v;
        write(small, 0, 1);
    }

    public void writeByte(int v) {
        write(v);
    }

    public void writeInt(int v) {
        small[0] = (byte) (v >> 24);
        small[1] = (byte) (v >> 16);
        small[2] = (byte) (v >> 8);
        small[3] = (byte) v;
        write(small, 0, 4);
    }

    public void close() {}
}
