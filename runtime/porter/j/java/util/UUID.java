package porter.j.java.util;

import java.util.Random;

public final class UUID implements Comparable<UUID>, java.io.Serializable {
    private static final Random RANDOM = new Random();
    private final long hi, lo;

    public UUID(long hi, long lo) {
        this.hi = hi;
        this.lo = lo;
    }

    public static UUID randomUUID() {
        return new UUID(
                RANDOM.nextLong() & ~0xF000L | 0x4000L,
                RANDOM.nextLong() & 0x3FFFFFFFFFFFFFFFL | 0x8000000000000000L);
    }

    public static UUID nameUUIDFromBytes(byte[] b) {
        byte[] d = porter.j.java.security.MessageDigest.getInstance("MD5").digest(b);
        long h = 0, l = 0;
        for (int i = 0; i < 8; i++) h = h << 8 | d[i] & 255;
        for (int i = 8; i < 16; i++) l = l << 8 | d[i] & 255;
        return new UUID(h & ~0xF000L | 0x3000L, l & 0x3FFFFFFFFFFFFFFFL | 0x8000000000000000L);
    }

    public static UUID fromString(String s) {
        String[] p = s.split("-");
        if (p.length != 5) throw new IllegalArgumentException("Invalid UUID string: " + s);
        long[] v = new long[5];
        for (int i = 0; i < 5; i++) v[i] = Long.parseLong(p[i], 16);
        return new UUID(v[0] << 32 | v[1] << 16 | v[2], v[3] << 48 | v[4]);
    }

    public long getMostSignificantBits() {
        return hi;
    }

    public long getLeastSignificantBits() {
        return lo;
    }

    public int version() {
        return (int) (hi >> 12 & 15);
    }

    private static String hex(long v, int n) {
        long top = 1L << n * 4;
        return Long.toHexString(top | v & top - 1).substring(1);
    }

    public String toString() {
        return hex(hi >> 32, 8)
                + "-"
                + hex(hi >> 16, 4)
                + "-"
                + hex(hi, 4)
                + "-"
                + hex(lo >> 48, 4)
                + "-"
                + hex(lo, 12);
    }

    public int hashCode() {
        long x = hi ^ lo;
        return (int) (x >> 32) ^ (int) x;
    }

    public boolean equals(Object o) {
        return o instanceof UUID && ((UUID) o).hi == hi && ((UUID) o).lo == lo;
    }

    public int compareTo(UUID o) {
        return hi != o.hi ? Long.compare(hi, o.hi) : Long.compare(lo, o.lo);
    }
}
