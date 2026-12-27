package org.lwjgl.stb;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;
import org.teavm.interop.Import;

import porter.Rt;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;

public class STBVorbis {
    private static final int FRAME = 2048;
    private static final Map<Long, STBVorbis> OPEN = new HashMap<>();
    private int at, error;
    private long mem;

    @Import(module = "ogg", name = "open")
    private static native int open(int a, int n);

    @Import(module = "ogg", name = "rate")
    private static native int rate(int id);

    @Import(module = "ogg", name = "chans")
    private static native int chans(int id);

    @Import(module = "ogg", name = "size")
    private static native int size(int id);

    @Import(module = "ogg", name = "read")
    private static native void read(int id, int ch, int from, int n, int a);

    @Import(module = "ogg", name = "close")
    private static native void close(int id);

    private static int whole(long a, int n) {
        for (int p = 0; p + 27 <= n; ) {
            if (MemoryUtil.memGetInt(a + p) != 0x5367674F) return -1;
            int flags = MemoryUtil.memGetByte(a + p + 5),
                    segs = MemoryUtil.memGetByte(a + p + 26) & 255,
                    len = 27 + segs;
            if (p + len > n) return 0;
            for (int i = 0; i < segs; i++) len += MemoryUtil.memGetByte(a + p + 27 + i) & 255;
            p += len;
            if (p > n) return 0;
            if ((flags & 4) != 0) return p;
        }
        return 0;
    }

    public static long stb_vorbis_open_pushdata(
            ByteBuffer b, IntBuffer used, IntBuffer error, STBVorbisAlloc x) {
        long a = MemoryUtil.memAddress(b);
        int n = whole(a, b.remaining());
        if (n <= 0) {
            error.put(error.position(), n == 0 ? 1 : 34);
            return 0;
        }
        Object me = Rt.mark();
        int id = open((int) a, n);
        Rt.back(me);
        error.put(error.position(), id == 0 ? 34 : 0);
        if (id == 0) return 0;
        used.put(used.position(), n);
        STBVorbis v = new STBVorbis();
        v.mem = MemoryUtil.nmemAlloc(16 + FRAME * 8);
        OPEN.put((long) id, v);
        return id;
    }

    public static STBVorbisInfo stb_vorbis_get_info(long id, STBVorbisInfo i) {
        i.rate = rate((int) id);
        i.chans = chans((int) id);
        return i;
    }

    public static int stb_vorbis_decode_frame_pushdata(
            long id, ByteBuffer b, IntBuffer chans, PointerBuffer out, IntBuffer samples) {
        STBVorbis v = OPEN.get(id);
        int c = chans((int) id), n = Math.min(FRAME, size((int) id) - v.at);
        v.error = n > 0 ? 0 : 1;
        n = Math.max(n, 0);
        for (int i = 0; i < c && n > 0; i++) {
            long to = v.mem + 16 + i * FRAME * 4L;
            read((int) id, i, v.at, n, (int) to);
            MemoryUtil.memPutLong(v.mem + i * 8L, to);
        }
        v.at += n;
        if (chans != null) chans.put(chans.position(), c);
        samples.put(samples.position(), n);
        out.put(out.position(), v.mem);
        return 0;
    }

    public static int stb_vorbis_get_error(long id) {
        STBVorbis v = OPEN.get(id);
        return v == null ? 0 : v.error;
    }

    public static void stb_vorbis_close(long id) {
        STBVorbis v = OPEN.remove(id);
        if (v == null) return;
        MemoryUtil.nmemFree(v.mem);
        close((int) id);
    }
}
