package org.lwjgl.stb;

import org.lwjgl.system.MemoryUtil;

public class STBImageResize {
    public static int nstbir_resize_uint8(
            long from, int w, int h, int stride, long to, int tw, int th, int ts, int c) {
        if (stride == 0) stride = w * c;
        if (ts == 0) ts = tw * c;
        for (int y = 0; y < th; y++)
            for (int x = 0; x < tw; x++) {
                int x0 = x * w / tw,
                        x1 = Math.max(x0 + 1, (x + 1) * w / tw),
                        y0 = y * h / th,
                        y1 = Math.max(y0 + 1, (y + 1) * h / th);
                for (int k = 0; k < c; k++) {
                    int sum = 0;
                    for (int j = y0; j < y1; j++)
                        for (int i = x0; i < x1; i++)
                            sum +=
                                    MemoryUtil.memGetByte(from + (long) j * stride + i * c + k)
                                            & 255;
                    MemoryUtil.memPutByte(
                            to + (long) y * ts + x * c + k, (byte) (sum / ((x1 - x0) * (y1 - y0))));
                }
            }
        return 1;
    }
}
