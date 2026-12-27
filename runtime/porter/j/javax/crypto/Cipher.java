package porter.j.javax.crypto;

import porter.j.java.security.Key;
import porter.j.java.security.Rsa;

public class Cipher {
    public static final int ENCRYPT_MODE = 1, DECRYPT_MODE = 2;
    private static final int[] S = new int[256], T = new int[256];

    static {
        int p = 1, q = 1;
        do {
            p = (p ^ p << 1 ^ ((p & 128) != 0 ? 283 : 0)) & 255;
            q ^= q << 1;
            q ^= q << 2;
            q ^= q << 4;
            q &= 255;
            if ((q & 128) != 0) q ^= 9;
            S[p] =
                    (q ^ q << 1 ^ q >> 7 ^ q << 2 ^ q >> 6 ^ q << 3 ^ q >> 5 ^ q << 4 ^ q >> 4)
                                    & 255
                            ^ 99;
        } while (p != 1);
        S[0] = 99;
        for (int i = 0; i < 256; i++) {
            int s = S[i], d = (s << 1 ^ ((s & 128) != 0 ? 283 : 0)) & 255;
            T[i] = d << 24 | s << 16 | s << 8 | s ^ d;
        }
    }

    private final int[] w = new int[44];
    private boolean lock;
    private Rsa rsa;
    private int a, b, c, d;

    public static Cipher getInstance(String s) {
        return new Cipher();
    }

    private static int word(byte[] b, int i) {
        return b[i] << 24 | (b[i + 1] & 255) << 16 | (b[i + 2] & 255) << 8 | b[i + 3] & 255;
    }

    public void init(int mode, Key k) {
        lock = mode == ENCRYPT_MODE;
        rsa = k instanceof Rsa ? (Rsa) k : null;
        if (rsa != null) return;
        byte[] key = k.getEncoded();
        for (int i = 0; i < 4; i++) w[i] = word(key, i * 4);
        for (int i = 4, r = 1; i < 44; i++) {
            int t = w[i - 1];
            if (i % 4 == 0) {
                t =
                        (S[t >> 16 & 255] ^ r) << 24
                                | S[t >> 8 & 255] << 16
                                | S[t & 255] << 8
                                | S[t >>> 24];
                r = r << 1 ^ ((r & 128) != 0 ? 283 : 0);
            }
            w[i] = w[i - 4] ^ t;
        }
        a = b = c = d = 0;
    }

    public void init(int mode, Key k, java.security.spec.AlgorithmParameterSpec s) {
        init(mode, k);
        byte[] v = ((javax.crypto.spec.IvParameterSpec) s).getIV();
        a = word(v, 0);
        b = word(v, 4);
        c = word(v, 8);
        d = word(v, 12);
    }

    public int getOutputSize(int n) {
        return n;
    }

    public int getBlockSize() {
        return 16;
    }

    private int top() {
        int[] w = this.w, s = S, m = T;
        int e = a ^ w[0], f = b ^ w[1], g = c ^ w[2], h = d ^ w[3], i = 4;
        for (; i < 40; i += 4) {
            int p =
                    m[e >>> 24]
                            ^ turn(m[f >> 16 & 255], 8)
                            ^ turn(m[g >> 8 & 255], 16)
                            ^ turn(m[h & 255], 24)
                            ^ w[i];
            int q =
                    m[f >>> 24]
                            ^ turn(m[g >> 16 & 255], 8)
                            ^ turn(m[h >> 8 & 255], 16)
                            ^ turn(m[e & 255], 24)
                            ^ w[i + 1];
            int r =
                    m[g >>> 24]
                            ^ turn(m[h >> 16 & 255], 8)
                            ^ turn(m[e >> 8 & 255], 16)
                            ^ turn(m[f & 255], 24)
                            ^ w[i + 2];
            h =
                    m[h >>> 24]
                            ^ turn(m[e >> 16 & 255], 8)
                            ^ turn(m[f >> 8 & 255], 16)
                            ^ turn(m[g & 255], 24)
                            ^ w[i + 3];
            e = p;
            f = q;
            g = r;
        }
        return s[e >>> 24] ^ w[40] >>> 24;
    }

    private static int turn(int v, int n) {
        return v >>> n | v << 32 - n;
    }

    public int update(byte[] in, int off, int len, byte[] out, int to) {
        for (int i = 0; i < len; i++) {
            int v = in[off + i] & 255, r = v ^ top(), x = lock ? r : v;
            out[to + i] = (byte) r;
            a = a << 8 | b >>> 24;
            b = b << 8 | c >>> 24;
            c = c << 8 | d >>> 24;
            d = d << 8 | x;
        }
        return len;
    }

    public int update(byte[] in, int off, int len, byte[] out) {
        return update(in, off, len, out, 0);
    }

    public byte[] update(byte[] in, int off, int len) {
        byte[] r = new byte[len];
        update(in, off, len, r, 0);
        return r;
    }

    public byte[] update(byte[] in) {
        return update(in, 0, in.length);
    }

    public byte[] doFinal(byte[] in) {
        return rsa != null ? rsa.crypt(in, lock) : update(in);
    }

    public byte[] doFinal() {
        return new byte[0];
    }
}
