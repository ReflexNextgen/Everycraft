package porter;

import org.teavm.classlib.java.nio.TNative;
import org.teavm.interop.Import;
import org.teavm.jso.JSBody;

import java.nio.Buffer;
import java.nio.ByteBuffer;

public final class JS {
    private static final ByteBuffer BOX = ByteBuffer.allocateDirect(1 << 16);
    private static final int BOX_AT = address(BOX);

    public static int address(Buffer b) {
        return b == null ? 0 : TNative.base(b);
    }

    @Import(module = "sys", name = "width")
    public static native int width();

    @Import(module = "sys", name = "height")
    public static native int height();

    @Import(module = "sys", name = "visible")
    public static native int visible();

    @Import(module = "sys", name = "frame")
    public static native void frame();

    @Import(module = "sys", name = "sleep")
    public static native void sleep(double ms);

    @Import(module = "sys", name = "park")
    public static native void park(int id, double ms);

    @Import(module = "sys", name = "unpark")
    public static native void unpark(int id);

    @Import(module = "sys", name = "thread")
    public static native void thread(int id);

    @JSBody(params = "s", script = "RT.fail(s);")
    public static native void fail(String s);

    @JSBody(params = "s", script = "console.log(s);")
    public static native void log(String s);

    @JSBody(params = "s", script = "document.title = s;")
    public static native void title(String s);

    @JSBody(script = "return RT.version();")
    public static native String version();

    @JSBody(script = "return RT.name();")
    public static native String name();

    @JSBody(script = "return RT.input.clipboard();")
    public static native String clipboard();

    @JSBody(params = "p", script = "return RT.assetSize(p);")
    public static native int assetSize(String p);

    @JSBody(
            params = {"p", "pos", "a", "len"},
            script = "RT.assetRead(p, pos, a, len);")
    private static native void assetRead(String p, int pos, int a, int len);

    @JSBody(params = "p", script = "return RT.fs.kind(p);")
    public static native int kind(String p);

    @JSBody(params = "p", script = "return RT.fs.list(p);")
    public static native String[] list(String p);

    @JSBody(
            params = {"p", "dir"},
            script = "return RT.fs.make(p, dir);")
    public static native boolean make(String p, boolean dir);

    @JSBody(params = "p", script = "return RT.fs.remove(p);")
    public static native boolean remove(String p);

    @JSBody(
            params = {"a", "b"},
            script = "return RT.fs.move(a, b);")
    public static native boolean move(String a, String b);

    @JSBody(params = "p", script = "return RT.fs.size(p);")
    public static native int size(String p);

    @JSBody(params = "p", script = "return RT.fs.time(p);")
    public static native double time(String p);

    @JSBody(
            params = {"p", "t"},
            script = "RT.fs.setTime(p, t);")
    public static native void setTime(String p, double t);

    @JSBody(
            params = {"p", "pos", "a", "len"},
            script = "return RT.fs.read(p, pos, a, len);")
    private static native int fsRead(String p, int pos, int a, int len);

    @JSBody(
            params = {"p", "pos", "a", "len"},
            script = "RT.fs.write(p, pos, a, len);")
    private static native void fsWrite(String p, int pos, int a, int len);

    @JSBody(
            params = {"p", "n"},
            script = "RT.fs.resize(p, n);")
    public static native void truncate(String p, int n);

    @JSBody(
            params = {"h", "p"},
            script = "return NET.dial(h, p);")
    public static native int netDial(String h, int p);

    @JSBody(params = "p", script = "return NET.listen(p);")
    public static native int netListen(int p);

    @JSBody(params = "i", script = "return NET.state(i);")
    public static native int netState(int i);

    @JSBody(params = "i", script = "return NET.why(i);")
    public static native String netWhy(int i);

    @JSBody(params = "i", script = "return NET.port(i);")
    public static native int netPort(int i);

    @JSBody(params = "i", script = "return NET.waiting(i);")
    public static native int netWaiting(int i);

    @JSBody(params = "i", script = "return NET.accept(i);")
    public static native int netAccept(int i);

    @JSBody(params = "i", script = "return NET.avail(i);")
    public static native int netAvail(int i);

    @JSBody(params = "i", script = "return NET.room(i);")
    public static native boolean netRoom(int i);

    @JSBody(params = "i", script = "NET.close(i);")
    public static native void netClose(int i);

    @JSBody(params = "i", script = "NET.watch(i);")
    public static native void netWatch(int i);

    @JSBody(script = "return NET.random();")
    public static native int random();

    @JSBody(
            params = {"i", "a", "n"},
            script = "return NET.read(i, a, n);")
    private static native int netRead(int i, int a, int n);

    @JSBody(
            params = {"i", "a", "n"},
            script = "NET.write(i, a, n);")
    private static native void netWrite(int i, int a, int n);

    public static int netRead(int id, byte[] b, int off, int len) {
        int done = 0;
        while (done < len) {
            int n = netRead(id, BOX_AT, Math.min(len - done, BOX.capacity()));
            if (n <= 0) break;
            BOX.clear();
            BOX.get(b, off + done, n);
            done += n;
        }
        return done;
    }

    public static void netWrite(int id, byte[] b, int off, int len) {
        for (int i = 0; i < len; ) {
            int n = Math.min(len - i, BOX.capacity());
            BOX.clear();
            BOX.put(b, off + i, n);
            netWrite(id, BOX_AT, n);
            i += n;
        }
    }

    public static byte[] asset(String p) {
        int n = assetSize(p);
        if (n < 0) return null;
        byte[] b = new byte[n];
        for (int i = 0; i < n; ) {
            int len = Math.min(n - i, BOX.capacity());
            assetRead(p, i, BOX_AT, len);
            BOX.clear();
            BOX.get(b, i, len);
            i += len;
        }
        return b;
    }

    public static int read(String p, int pos, byte[] b, int off, int len) {
        if (len == 0) return 0;
        int done = 0;
        while (done < len) {
            int n = fsRead(p, pos + done, BOX_AT, Math.min(len - done, BOX.capacity()));
            if (n <= 0) break;
            BOX.clear();
            BOX.get(b, off + done, n);
            done += n;
        }
        return done == 0 ? -1 : done;
    }

    public static void write(String p, int pos, byte[] b, int off, int len) {
        for (int i = 0; i < len; ) {
            int n = Math.min(len - i, BOX.capacity());
            BOX.clear();
            BOX.put(b, off + i, n);
            fsWrite(p, pos + i, BOX_AT, n);
            i += n;
        }
    }
}
