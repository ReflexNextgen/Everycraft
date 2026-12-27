package porter.j.java.security;

public class KeyPairGenerator {
    private int bits = 1024;

    public static KeyPairGenerator getInstance(String s) {
        return new KeyPairGenerator();
    }

    public void initialize(int n) {
        bits = n;
    }

    public KeyPair generateKeyPair() {
        Rsa k = new Rsa(bits);
        return new KeyPair(k, k);
    }
}
