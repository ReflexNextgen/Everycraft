package porter.j.java.security;

public class SecureRandom extends java.util.Random {
    public SecureRandom() {}

    public SecureRandom(byte[] seed) {}

    public static SecureRandom getInstance(String s) {
        return new SecureRandom();
    }

    public static SecureRandom getInstanceStrong() {
        return new SecureRandom();
    }

    public byte[] generateSeed(int n) {
        byte[] b = new byte[n];
        nextBytes(b);
        return b;
    }

    protected int next(int n) {
        return porter.JS.random() >>> 32 - n;
    }

    public int nextInt() {
        return porter.JS.random();
    }

    public void nextBytes(byte[] b) {
        for (int i = 0, v = 0; i < b.length; i++, v >>= 8) {
            if (i % 4 == 0) v = porter.JS.random();
            b[i] = (byte) v;
        }
    }

    public void setSeed(byte[] b) {}

    public String getAlgorithm() {
        return "web";
    }
}
