package porter.j.java.nio.channels;

import porter.JS;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.ByteChannel;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.NoSuchFileException;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class FileChannel implements java.nio.channels.SeekableByteChannel, ByteChannel {
    private final String path;
    private final boolean append, gone;
    private long pos;
    private boolean open = true;

    protected FileChannel(String path, boolean append, boolean gone) {
        this.path = path;
        this.append = append;
        this.gone = gone;
    }

    public static FileChannel open(Path p, OpenOption... o) throws IOException {
        return open(p, new HashSet<>(Arrays.asList(o)));
    }

    public static FileChannel open(Path p, Set<? extends OpenOption> o, FileAttribute<?>... a)
            throws IOException {
        String s = new File(p.toString()).getAbsolutePath();
        int k = JS.kind(s);
        boolean write =
                o.contains(StandardOpenOption.WRITE) || o.contains(StandardOpenOption.APPEND);
        if (o.contains(StandardOpenOption.CREATE_NEW) && write && k != 0)
            throw new FileAlreadyExistsException(s);
        if (k == 0) {
            if (!write
                    || !o.contains(StandardOpenOption.CREATE)
                            && !o.contains(StandardOpenOption.CREATE_NEW))
                throw new NoSuchFileException(s);
            if (!JS.make(s, false)) throw new NoSuchFileException(s);
        }
        if (write && o.contains(StandardOpenOption.TRUNCATE_EXISTING)) JS.truncate(s, 0);
        return new FileChannel(
                s,
                o.contains(StandardOpenOption.APPEND),
                o.contains(StandardOpenOption.DELETE_ON_CLOSE));
    }

    public int read(ByteBuffer b, long at) {
        byte[] t = new byte[b.remaining()];
        int n = JS.read(path, (int) at, t, 0, t.length);
        if (n > 0) b.put(t, 0, n);
        return n;
    }

    public int read(ByteBuffer b) {
        int n = read(b, pos);
        if (n > 0) pos += n;
        return n;
    }

    public long read(ByteBuffer[] b) {
        return read(b, 0, b.length);
    }

    public long read(ByteBuffer[] b, int off, int len) {
        long all = 0;
        for (int i = off; i < off + len; i++) {
            int n = read(b[i]);
            if (n < 0) return all == 0 ? -1 : all;
            all += n;
            if (b[i].hasRemaining()) break;
        }
        return all;
    }

    public int write(ByteBuffer b, long at) {
        byte[] t = new byte[b.remaining()];
        b.get(t);
        JS.write(path, (int) at, t, 0, t.length);
        return t.length;
    }

    public int write(ByteBuffer b) {
        if (append) pos = size();
        int n = write(b, pos);
        pos += n;
        return n;
    }

    public long write(ByteBuffer[] b) {
        return write(b, 0, b.length);
    }

    public long write(ByteBuffer[] b, int off, int len) {
        long all = 0;
        for (int i = off; i < off + len; i++) all += write(b[i]);
        return all;
    }

    public long position() {
        return pos;
    }

    public FileChannel position(long p) {
        pos = p;
        return this;
    }

    public long size() {
        return JS.size(path);
    }

    public FileChannel truncate(long n) {
        if (n < size()) JS.truncate(path, (int) n);
        pos = Math.min(pos, n);
        return this;
    }

    public void force(boolean meta) {}

    public FileLock lock() {
        return new FileLock();
    }

    public FileLock tryLock() {
        return new FileLock();
    }

    public FileLock tryLock(long a, long b, boolean c) {
        return new FileLock();
    }

    public long transferTo(long at, long n, java.nio.channels.WritableByteChannel c)
            throws IOException {
        ByteBuffer b = ByteBuffer.allocate((int) Math.min(n, 1 << 16));
        long all = 0;
        while (all < n) {
            b.clear();
            b.limit((int) Math.min(b.capacity(), n - all));
            int k = read(b, at + all);
            if (k <= 0) break;
            b.flip();
            while (b.hasRemaining()) c.write(b);
            all += k;
        }
        return all;
    }

    public long transferFrom(java.nio.channels.ReadableByteChannel c, long at, long n)
            throws IOException {
        ByteBuffer b = ByteBuffer.allocate((int) Math.min(n, 1 << 16));
        long all = 0;
        while (all < n) {
            b.clear();
            b.limit((int) Math.min(b.capacity(), n - all));
            int k = c.read(b);
            if (k <= 0) break;
            b.flip();
            write(b, at + all);
            all += k;
        }
        return all;
    }

    public boolean isOpen() {
        return open;
    }

    public void close() {
        open = false;
        if (gone) JS.remove(path);
    }
}
