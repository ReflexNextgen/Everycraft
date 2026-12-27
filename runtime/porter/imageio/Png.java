package porter.imageio;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

public final class Png {
    public interface Rows {
        byte[] row(int y);
    }

    private static void chunk(DataOutputStream o, String id, byte[] b) throws IOException {
        byte[] n = id.getBytes();
        CRC32 c = new CRC32();
        c.update(n);
        c.update(b);
        o.writeInt(b.length);
        o.write(n);
        o.write(b);
        o.writeInt((int) c.getValue());
    }

    public static byte[] encode(int w, int h, int channels, Rows r) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream(),
                out = new ByteArrayOutputStream(),
                head = new ByteArrayOutputStream();
        try (DeflaterOutputStream d = new DeflaterOutputStream(raw)) {
            for (int y = 0; y < h; y++) {
                d.write(0);
                d.write(r.row(y));
            }
        }
        DataOutputStream o = new DataOutputStream(out), i = new DataOutputStream(head);
        i.writeInt(w);
        i.writeInt(h);
        i.write(
                new byte[] {
                    8,
                    (byte) (channels == 4 ? 6 : channels == 3 ? 2 : channels == 2 ? 4 : 0),
                    0,
                    0,
                    0
                });
        o.writeLong(0x89504E470D0A1A0AL);
        chunk(o, "IHDR", head.toByteArray());
        chunk(o, "IDAT", raw.toByteArray());
        chunk(o, "IEND", new byte[0]);
        return out.toByteArray();
    }
}
