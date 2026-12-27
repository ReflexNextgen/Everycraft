package porter.j.javax.crypto;

import porter.j.javax.crypto.spec.SecretKeySpec;

public class KeyGenerator {
    private final String name;
    private int bits = 128;

    private KeyGenerator(String n) {
        name = n;
    }

    public static KeyGenerator getInstance(String s) {
        return new KeyGenerator(s);
    }

    public void init(int n) {
        bits = n;
    }

    public SecretKey generateKey() {
        byte[] b = new byte[bits / 8];
        new porter.j.java.security.SecureRandom().nextBytes(b);
        return new SecretKeySpec(b, name);
    }
}
