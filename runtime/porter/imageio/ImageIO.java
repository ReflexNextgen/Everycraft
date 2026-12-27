package porter.imageio;

import porter.awt.image.BufferedImage;
import porter.awt.image.RenderedImage;
import porter.net.URL;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.InflaterInputStream;

public class ImageIO {
    public static BufferedImage read(URL u) throws IOException {
        if (u == null) throw new IllegalArgumentException("input == null!");
        return read(u.openStream());
    }

    public static BufferedImage read(File f) throws IOException {
        try (InputStream in = new java.io.FileInputStream(f)) {
            return read(in);
        }
    }

    public static void setUseCache(boolean b) {}

    public static boolean write(RenderedImage img, String fmt, File f) throws IOException {
        try (java.io.OutputStream o = new java.io.FileOutputStream(f)) {
            return write(img, fmt, o);
        }
    }

    public static boolean write(RenderedImage img, String fmt, java.io.OutputStream out)
            throws IOException {
        BufferedImage b = (BufferedImage) img;
        int w = b.getWidth();
        out.write(
                Png.encode(
                        w,
                        b.getHeight(),
                        4,
                        y -> {
                            byte[] o = new byte[w * 4];
                            for (int x = 0; x < w; x++) {
                                int c = b.data[y * w + x];
                                o[x * 4] = (byte) (c >> 16);
                                o[x * 4 + 1] = (byte) (c >> 8);
                                o[x * 4 + 2] = (byte) c;
                                o[x * 4 + 3] = (byte) (b.getType() == 1 ? 255 : c >> 24);
                            }
                            return o;
                        }));
        return true;
    }

    public static BufferedImage read(InputStream in) throws IOException {
        if (in == null) throw new IllegalArgumentException("input == null!");
        DataInputStream d = new DataInputStream(in);
        long magic = d.readLong();
        if (magic >>> 40 == 0x474946)
            return gif(d, (int) (magic >> 8 & 255) | (int) (magic & 255) << 8);
        if (magic != 0x89504E470D0A1A0AL) return null;
        int w = 0, h = 0, depth = 8, type = 6;
        byte[] pal = null, trns = null;
        ByteArrayOutputStream idat = new ByteArrayOutputStream();
        while (true) {
            int len = d.readInt(), id = d.readInt();
            byte[] c = new byte[len];
            d.readFully(c);
            d.readInt();
            if (id == 0x49484452) {
                DataInputStream x = new DataInputStream(new ByteArrayInputStream(c));
                w = x.readInt();
                h = x.readInt();
                depth = x.readByte();
                type = x.readByte();
                if (c[12] != 0) throw new IOException("interlaced png");
            } else if (id == 0x504C5445) pal = c;
            else if (id == 0x74524E53) trns = c;
            else if (id == 0x49444154) idat.write(c, 0, len);
            else if (id == 0x49454E44) break;
        }
        int ch = type == 6 ? 4 : type == 2 ? 3 : type == 4 ? 2 : 1;
        int bpp = Math.max(1, ch * depth / 8), stride = (w * ch * depth + 7) / 8;
        byte[] raw = new byte[(stride + 1) * h];
        new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(idat.toByteArray())))
                .readFully(raw);
        BufferedImage img = new BufferedImage(w, h, 2);
        byte[] prev = new byte[stride], cur = new byte[stride];
        for (int y = 0; y < h; y++) {
            int o = y * (stride + 1), f = raw[o++];
            for (int i = 0; i < stride; i++) {
                int a = i >= bpp ? cur[i - bpp] & 255 : 0,
                        b = prev[i] & 255,
                        c = i >= bpp ? prev[i - bpp] & 255 : 0,
                        v = raw[o + i];
                if (f == 1) v += a;
                else if (f == 2) v += b;
                else if (f == 3) v += (a + b) / 2;
                else if (f == 4) {
                    int p = a + b - c,
                            pa = Math.abs(p - a),
                            pb = Math.abs(p - b),
                            pc = Math.abs(p - c);
                    v += pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
                }
                cur[i] = (byte) v;
            }
            for (int x = 0; x < w; x++) img.data[y * w + x] = pixel(cur, x, type, depth, pal, trns);
            byte[] t = prev;
            prev = cur;
            cur = t;
        }
        return img;
    }

    private static int word(DataInputStream d) throws IOException {
        return d.readUnsignedByte() | d.readUnsignedByte() << 8;
    }

    private static int[] table(DataInputStream d, int bits) throws IOException {
        int[] t = new int[256];
        for (int i = 0; i < 2 << (bits & 7); i++)
            t[i] =
                    255 << 24
                            | d.readUnsignedByte() << 16
                            | d.readUnsignedByte() << 8
                            | d.readUnsignedByte();
        return t;
    }

    private static BufferedImage gif(DataInputStream d, int w) throws IOException {
        int h = word(d), flags = d.readUnsignedByte(), clear = -1;
        d.readUnsignedShort();
        int[] pal = (flags & 128) != 0 ? table(d, flags) : null;
        while (true) {
            int b = d.readUnsignedByte();
            if (b == 0x21) {
                int kind = d.readUnsignedByte();
                for (int n; (n = d.readUnsignedByte()) != 0; ) {
                    byte[] x = new byte[n];
                    d.readFully(x);
                    if (kind == 0xF9 && (x[0] & 1) != 0) clear = x[3] & 255;
                }
                continue;
            }
            if (b != 0x2C) return null;
            int left = word(d), top = word(d), iw = word(d), ih = word(d), f = d.readUnsignedByte();
            if ((f & 128) != 0) pal = table(d, f);
            int min = d.readUnsignedByte();
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            for (int n; (n = d.readUnsignedByte()) != 0; ) {
                byte[] x = new byte[n];
                d.readFully(x);
                all.write(x, 0, n);
            }
            byte[] px = lzw(all.toByteArray(), min, iw * ih);
            BufferedImage img = new BufferedImage(w, h, 2);
            int[] from = {0, 4, 2, 1}, step = {8, 8, 4, 2};
            for (int pass = 0, i = 0; pass < ((f & 64) != 0 ? 4 : 1); pass++)
                for (int y = (f & 64) != 0 ? from[pass] : 0;
                        y < ih;
                        y += (f & 64) != 0 ? step[pass] : 1)
                    for (int x = 0; x < iw; x++) {
                        int c = px[i++] & 255;
                        img.data[(top + y) * w + left + x] = c == clear ? 0 : pal[c];
                    }
            return img;
        }
    }

    private static byte[] lzw(byte[] in, int min, int size) {
        byte[] out = new byte[size], suffix = new byte[4097], stack = new byte[4097];
        int[] prefix = new int[4097];
        int clear = 1 << min,
                bits = min + 1,
                next = clear + 2,
                old = -1,
                buf = 0,
                have = 0,
                o = 0,
                first = 0;
        for (int i = 0; i < clear; i++) suffix[i] = (byte) i;
        for (int p = 0; o < size; ) {
            while (have < bits) {
                if (p == in.length) return out;
                buf |= (in[p++] & 255) << have;
                have += 8;
            }
            int code = buf & (1 << bits) - 1;
            buf >>>= bits;
            have -= bits;
            if (code == clear) {
                bits = min + 1;
                next = clear + 2;
                old = -1;
                continue;
            }
            if (code == clear + 1) break;
            int c = code, n = 0;
            if (old >= 0 && code >= next) {
                stack[n++] = (byte) first;
                c = old;
            }
            while (c >= clear) {
                stack[n++] = suffix[c];
                c = prefix[c];
            }
            first = suffix[c] & 255;
            stack[n++] = (byte) first;
            while (n > 0 && o < size) out[o++] = stack[--n];
            if (old >= 0 && next < 4096) {
                prefix[next] = old;
                suffix[next++] = (byte) first;
                if (next == 1 << bits && bits < 12) bits++;
            }
            old = code;
        }
        return out;
    }

    private static int at(byte[] r, int i, int depth) {
        if (depth == 8) return r[i] & 255;
        if (depth == 16) return r[i * 2] & 255;
        return (r[i * depth / 8] & 255) >> (8 - depth - i * depth % 8) & (1 << depth) - 1;
    }

    private static int pixel(byte[] r, int x, int type, int depth, byte[] pal, byte[] trns) {
        if (type == 6)
            return at(r, x * 4 + 3, depth) << 24
                    | at(r, x * 4, depth) << 16
                    | at(r, x * 4 + 1, depth) << 8
                    | at(r, x * 4 + 2, depth);
        if (type == 2) {
            int c =
                    at(r, x * 3, depth) << 16
                            | at(r, x * 3 + 1, depth) << 8
                            | at(r, x * 3 + 2, depth);
            if (trns != null
                    && depth == 8
                    && c == ((trns[1] & 255) << 16 | (trns[3] & 255) << 8 | trns[5] & 255))
                return c;
            return 255 << 24 | c;
        }
        if (type == 4) return at(r, x * 2 + 1, depth) << 24 | at(r, x * 2, depth) * 0x10101;
        int v = at(r, x, depth);
        if (type == 3) {
            int a = trns != null && v < trns.length ? trns[v] & 255 : 255;
            return a << 24
                    | (pal[v * 3] & 255) << 16
                    | (pal[v * 3 + 1] & 255) << 8
                    | pal[v * 3 + 2] & 255;
        }
        if (depth < 8) v = v * 255 / ((1 << depth) - 1);
        return (trns != null && v == (trns[1] & 255) ? 0 : 255 << 24) | v * 0x10101;
    }
}
