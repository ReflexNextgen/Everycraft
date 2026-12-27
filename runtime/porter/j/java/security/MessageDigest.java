package porter.j.java.security;

public class MessageDigest implements Cloneable {
    private static final int[] S = {7, 12, 17, 22, 5, 9, 14, 20, 4, 11, 16, 23, 6, 10, 15, 21};
    private static final int[] K = new int[64];
    private byte[] data = new byte[0];
    private int size;

    static {
        for (int i = 0; i < 64; i++)
            K[i] = (int) (long) Math.floor(Math.abs(Math.sin(i + 1)) * 4294967296.0);
    }

    private final String name;

    private MessageDigest(String name) {
        this.name = name;
    }

    public static MessageDigest getInstance(String s) {
        return new MessageDigest(s.toUpperCase().replace("-", ""));
    }

    public String getAlgorithm() {
        return name;
    }

    public int getDigestLength() {
        return name.equals("MD5") ? 16 : name.equals("SHA1") || name.equals("SHA") ? 20 : 32;
    }

    public Object clone() throws CloneNotSupportedException {
        MessageDigest m = new MessageDigest(name);
        m.data = data.clone();
        m.size = size;
        return m;
    }

    public void update(java.nio.ByteBuffer b) {
        byte[] a = new byte[b.remaining()];
        b.get(a);
        update(a);
    }

    public int digest(byte[] b, int off, int len) {
        byte[] r = digest();
        System.arraycopy(r, 0, b, off, r.length);
        return r.length;
    }

    public void reset() {
        data = new byte[0];
        size = 0;
    }

    public void update(byte b) {
        update(new byte[] {b}, 0, 1);
    }

    public void update(byte[] b) {
        update(b, 0, b.length);
    }

    public byte[] digest(byte[] b) {
        update(b);
        return digest();
    }

    public static boolean isEqual(byte[] a, byte[] b) {
        return java.util.Arrays.equals(a, b);
    }

    private byte[] sha() {
        boolean one = getDigestLength() == 20;
        int blocks = (data.length + 8) / 64 + 1;
        byte[] m = java.util.Arrays.copyOf(data, blocks * 64);
        m[data.length] = (byte) 128;
        long bits = data.length * 8L;
        for (int i = 0; i < 8; i++) m[m.length - 1 - i] = (byte) (bits >>> (8 * i));
        int[] h =
                one
                        ? new int[] {0x67452301, 0xEFCDAB89, 0x98BADCFE, 0x10325476, 0xC3D2E1F0}
                        : root(8, 1.0 / 2);
        int[] k = one ? null : root(64, 1.0 / 3), w = new int[80];
        for (int o = 0; o < m.length; o += 64) {
            for (int i = 0; i < 16; i++)
                w[i] =
                        m[o + i * 4] << 24
                                | (m[o + i * 4 + 1] & 255) << 16
                                | (m[o + i * 4 + 2] & 255) << 8
                                | m[o + i * 4 + 3] & 255;
            int[] v = h.clone();
            if (one) {
                for (int i = 16; i < 80; i++)
                    w[i] = Integer.rotateLeft(w[i - 3] ^ w[i - 8] ^ w[i - 14] ^ w[i - 16], 1);
                for (int i = 0; i < 80; i++) {
                    int f =
                            i < 20
                                    ? v[1] & v[2] | ~v[1] & v[3]
                                    : i < 40 || i >= 60
                                            ? v[1] ^ v[2] ^ v[3]
                                            : v[1] & v[2] | v[1] & v[3] | v[2] & v[3];
                    int t =
                            Integer.rotateLeft(v[0], 5)
                                    + f
                                    + v[4]
                                    + w[i]
                                    + (i < 20
                                            ? 0x5A827999
                                            : i < 40
                                                    ? 0x6ED9EBA1
                                                    : i < 60 ? 0x8F1BBCDC : 0xCA62C1D6);
                    v[4] = v[3];
                    v[3] = v[2];
                    v[2] = Integer.rotateLeft(v[1], 30);
                    v[1] = v[0];
                    v[0] = t;
                }
            } else {
                for (int i = 16; i < 64; i++) {
                    int a = w[i - 15], b = w[i - 2];
                    w[i] =
                            w[i - 16]
                                    + (Integer.rotateRight(a, 7)
                                            ^ Integer.rotateRight(a, 18)
                                            ^ a >>> 3)
                                    + w[i - 7]
                                    + (Integer.rotateRight(b, 17)
                                            ^ Integer.rotateRight(b, 19)
                                            ^ b >>> 10);
                }
                for (int i = 0; i < 64; i++) {
                    int e = v[4], a = v[0];
                    int t =
                            v[7]
                                    + (Integer.rotateRight(e, 6)
                                            ^ Integer.rotateRight(e, 11)
                                            ^ Integer.rotateRight(e, 25))
                                    + (e & v[5] ^ ~e & v[6])
                                    + k[i]
                                    + w[i];
                    int u =
                            (Integer.rotateRight(a, 2)
                                            ^ Integer.rotateRight(a, 13)
                                            ^ Integer.rotateRight(a, 22))
                                    + (a & v[1] ^ a & v[2] ^ v[1] & v[2]);
                    System.arraycopy(v, 0, v, 1, 7);
                    v[4] += t;
                    v[0] = t + u;
                }
            }
            for (int i = 0; i < h.length; i++) h[i] += v[i];
        }
        byte[] r = new byte[h.length * 4];
        for (int i = 0; i < r.length; i++) r[i] = (byte) (h[i / 4] >>> 24 - 8 * (i % 4));
        reset();
        return r;
    }

    private static int[] root(int n, double p) {
        int[] r = new int[n];
        for (int i = 0, c = 2; i < n; c++) {
            boolean prime = true;
            for (int d = 2; d * d <= c; d++) if (c % d == 0) prime = false;
            if (!prime) continue;
            double x = Math.pow(c, p);
            r[i++] = (int) (long) ((x - Math.floor(x)) * 4294967296.0);
        }
        return r;
    }

    public void update(byte[] b, int off, int len) {
        if (size + len > data.length)
            data = java.util.Arrays.copyOf(data, Math.max(size + len, size * 2));
        System.arraycopy(b, off, data, size, len);
        size += len;
    }

    public byte[] digest() {
        data = java.util.Arrays.copyOf(data, size);
        if (!name.equals("MD5")) return sha();
        int blocks = (data.length + 8) / 64 + 1;
        byte[] m = java.util.Arrays.copyOf(data, blocks * 64);
        m[data.length] = (byte) 128;
        long bits = data.length * 8L;
        for (int i = 0; i < 8; i++) m[m.length - 8 + i] = (byte) (bits >>> (8 * i));
        int[] h = {0x67452301, 0xefcdab89, 0x98badcfe, 0x10325476};
        int[] w = new int[16];
        for (int o = 0; o < m.length; o += 64) {
            for (int i = 0; i < 16; i++)
                w[i] =
                        m[o + i * 4] & 255
                                | (m[o + i * 4 + 1] & 255) << 8
                                | (m[o + i * 4 + 2] & 255) << 16
                                | m[o + i * 4 + 3] << 24;
            int a = h[0], b = h[1], c = h[2], d = h[3];
            for (int i = 0; i < 64; i++) {
                int f, g;
                if (i < 16) {
                    f = b & c | ~b & d;
                    g = i;
                } else if (i < 32) {
                    f = d & b | ~d & c;
                    g = (5 * i + 1) & 15;
                } else if (i < 48) {
                    f = b ^ c ^ d;
                    g = (3 * i + 5) & 15;
                } else {
                    f = c ^ (b | ~d);
                    g = (7 * i) & 15;
                }
                f += a + K[i] + w[g];
                a = d;
                d = c;
                c = b;
                b += Integer.rotateLeft(f, S[i / 16 * 4 + i % 4]);
            }
            h[0] += a;
            h[1] += b;
            h[2] += c;
            h[3] += d;
        }
        byte[] r = new byte[16];
        for (int i = 0; i < 16; i++) r[i] = (byte) (h[i / 4] >>> (8 * (i % 4)));
        data = new byte[0];
        return r;
    }
}
