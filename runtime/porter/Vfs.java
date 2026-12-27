package porter;

import org.teavm.runtime.fs.VirtualFile;
import org.teavm.runtime.fs.VirtualFileAccessor;
import org.teavm.runtime.fs.VirtualFileSystem;

import java.io.IOException;

public final class Vfs implements VirtualFileSystem {
    public String getUserDir() {
        return "/home";
    }

    public VirtualFile getFile(String p) {
        return new Node(clean(p));
    }

    static String clean(String p) {
        if (p.startsWith("/") && !p.endsWith("/") && !p.contains("/.") && !p.contains("//"))
            return p;
        java.util.ArrayDeque<String> q = new java.util.ArrayDeque<>();
        for (String s : (p.startsWith("/") ? p : "/home/" + p).split("/")) {
            if (s.equals("..")) q.pollLast();
            else if (!s.isEmpty() && !s.equals(".")) q.add(s);
        }
        return "/" + String.join("/", q);
    }

    public boolean isWindows() {
        return false;
    }

    public String canonicalize(String p) {
        return p;
    }

    public String[] getRoots() {
        return new String[] {"/"};
    }

    static final class Node implements VirtualFile {
        final String path;

        Node(String path) {
            this.path = path;
        }

        private String child(String n) {
            return path.equals("/") ? "/" + n : path + "/" + n;
        }

        public String getName() {
            return path.substring(path.lastIndexOf('/') + 1);
        }

        public boolean isDirectory() {
            return JS.kind(path) == 1;
        }

        public boolean isFile() {
            return JS.kind(path) == 2;
        }

        public String[] listFiles() {
            return isDirectory() ? JS.list(path) : null;
        }

        public VirtualFileAccessor createAccessor(
                boolean readable, boolean writable, boolean append) {
            if (writable && !readable && !append) JS.truncate(path, 0);
            return isFile() ? new Access(path, append ? JS.size(path) : 0) : null;
        }

        public boolean createFile(String n) throws IOException {
            if (!isDirectory()) throw new IOException("no directory " + path);
            return JS.make(child(n), false);
        }

        public boolean createDirectory(String n) {
            return JS.make(child(n), true);
        }

        public boolean delete() {
            return JS.remove(path);
        }

        public boolean adopt(VirtualFile f, String n) {
            return JS.move(((Node) f).path, child(n));
        }

        public boolean canRead() {
            return JS.kind(path) != 0;
        }

        public boolean canWrite() {
            return JS.kind(path) != 0;
        }

        public long lastModified() {
            return (long) JS.time(path);
        }

        public boolean setLastModified(long t) {
            JS.setTime(path, t);
            return true;
        }

        public boolean setReadOnly(boolean r) {
            return false;
        }

        public int length() {
            return JS.size(path);
        }
    }

    static final class Access implements VirtualFileAccessor {
        final String path;
        int pos;

        Access(String path, int pos) {
            this.path = path;
            this.pos = pos;
        }

        public int read(byte[] b, int off, int len) {
            int n = JS.read(path, pos, b, off, len);
            if (n > 0) pos += n;
            return n;
        }

        public void write(byte[] b, int off, int len) {
            JS.write(path, pos, b, off, len);
            pos += len;
        }

        public int tell() {
            return pos;
        }

        public void seek(int p) {
            pos = p;
        }

        public void skip(int n) {
            pos += n;
        }

        public int size() {
            return JS.size(path);
        }

        public void resize(int n) {
            JS.truncate(path, n);
        }

        public void close() {}

        public void flush() {}
    }
}
