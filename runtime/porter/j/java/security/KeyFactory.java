package porter.j.java.security;

import java.security.spec.EncodedKeySpec;
import java.security.spec.KeySpec;

public class KeyFactory {
    public static KeyFactory getInstance(String s) {
        return new KeyFactory();
    }

    public PublicKey generatePublic(KeySpec s) {
        return new Rsa(((EncodedKeySpec) s).getEncoded());
    }

    public PrivateKey generatePrivate(KeySpec s) {
        return new Rsa(((EncodedKeySpec) s).getEncoded());
    }
}
