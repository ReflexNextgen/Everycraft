package porter.j.java.security;

import java.math.BigInteger;

public final class Rsa implements PublicKey, PrivateKey {
    private static final byte[] OID = {
        48, 13, 6, 9, 42, (byte) 134, 72, (byte) 134, (byte) 247, 13, 1, 1, 1, 5, 0
    };
    private final int bits;
    private final byte[] given;
    private BigInteger n, e, d;
    private int at;

    Rsa(int bits) {
        this.bits = bits;
        given = null;
    }

    Rsa(byte[] b) {
        bits = 0;
        given = b.clone();
    }

    private int len(byte[] b) {
        int l = b[at++] & 255;
        if (l < 128) return l;
        int v = 0;
        for (int i = l & 127; i > 0; i--) v = v << 8 | b[at++] & 255;
        return v;
    }

    private BigInteger number(byte[] b) {
        at++;
        int l = len(b);
        at += l;
        return new BigInteger(java.util.Arrays.copyOfRange(b, at - l, at));
    }

    private void need() {
        if (n != null) return;
        if (given != null) {
            at = 1;
            len(given);
            at++;
            int l = len(given);
            at += l + 1;
            len(given);
            at += 2;
            len(given);
            n = number(given);
            e = number(given);
            return;
        }
        SecureRandom r = new SecureRandom();
        e = BigInteger.valueOf(65537);
        for (; ; ) {
            BigInteger p = BigInteger.probablePrime(bits / 2, r),
                    q = BigInteger.probablePrime(bits - bits / 2, r);
            BigInteger f = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE)),
                    m = p.multiply(q);
            if (m.bitLength() != bits || !f.gcd(e).equals(BigInteger.ONE)) continue;
            d = e.modInverse(f);
            n = m;
            return;
        }
    }

    private static byte[] der(int tag, byte[]... parts) {
        int l = 0;
        for (byte[] p : parts) l += p.length;
        int h = l < 128 ? 2 : l < 256 ? 3 : 4;
        byte[] r = new byte[h + l];
        r[0] = (byte) tag;
        if (h == 2) r[1] = (byte) l;
        else {
            r[1] = (byte) (126 + h);
            if (h == 4) r[2] = (byte) (l >> 8);
            r[h - 1] = (byte) l;
        }
        for (byte[] p : parts) {
            System.arraycopy(p, 0, r, h, p.length);
            h += p.length;
        }
        return r;
    }

    public byte[] crypt(byte[] b, boolean lock) {
        need();
        int size = (n.bitLength() + 7) / 8;
        if (lock) {
            byte[] m = new byte[size];
            new SecureRandom().nextBytes(m);
            for (int i = 2; i < size - b.length; i++) if (m[i] == 0) m[i] = 1;
            m[0] = 0;
            m[1] = 2;
            m[size - b.length - 1] = 0;
            System.arraycopy(b, 0, m, size - b.length, b.length);
            return e.equals(BigInteger.ONE) ? m : whole(new BigInteger(1, m).modPow(e, n), size);
        }
        if (d == null) throw new IllegalStateException("not a private key");
        byte[] m = whole(new BigInteger(1, b).modPow(d, n), size);
        int i = 2;
        while (i < size && m[i] != 0) i++;
        if (m[0] != 0 || m[1] != 2 || i >= size) throw new IllegalStateException("bad padding");
        return java.util.Arrays.copyOfRange(m, i + 1, size);
    }

    private static byte[] whole(BigInteger v, int size) {
        byte[] b = v.toByteArray(), r = new byte[size];
        int l = Math.min(b.length, size);
        System.arraycopy(b, b.length - l, r, size - l, l);
        return r;
    }

    public String getAlgorithm() {
        return "RSA";
    }

    public String getFormat() {
        return "X.509";
    }

    public byte[] getEncoded() {
        if (given != null) return given.clone();
        need();
        return der(
                48,
                OID,
                der(3, new byte[1], der(48, der(2, n.toByteArray()), der(2, e.toByteArray()))));
    }
}
