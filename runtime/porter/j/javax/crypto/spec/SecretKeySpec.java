package porter.j.javax.crypto.spec;

import porter.j.javax.crypto.SecretKey;

public class SecretKeySpec implements SecretKey, java.security.spec.KeySpec {
    private final byte[] key;
    private final String name;

    public SecretKeySpec(byte[] key, String name) {
        this.key = key.clone();
        this.name = name;
    }

    public String getAlgorithm() {
        return name;
    }

    public String getFormat() {
        return "RAW";
    }

    public byte[] getEncoded() {
        return key.clone();
    }
}
