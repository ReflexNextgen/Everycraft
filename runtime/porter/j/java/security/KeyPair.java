package porter.j.java.security;

public final class KeyPair {
    private final PublicKey pub;
    private final PrivateKey priv;

    public KeyPair(PublicKey a, PrivateKey b) {
        pub = a;
        priv = b;
    }

    public PublicKey getPublic() {
        return pub;
    }

    public PrivateKey getPrivate() {
        return priv;
    }
}
