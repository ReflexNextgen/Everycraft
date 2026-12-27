package org.lwjgl.util.glu;

import org.teavm.interop.Import;

public class GLU {
    @Import(module = "gl", name = "perspective")
    public static native void gluPerspective(float f, float a, float n, float z);

    public static String gluErrorString(int e) {
        return "GL error " + e;
    }

    public static int gluBuild2DMipmaps(
            int t, int c, int w, int h, int f, int ty, java.nio.ByteBuffer b) {
        org.lwjgl.opengl.GL11.glTexImage2D(t, 0, c, w, h, 0, f, ty, b);
        org.lwjgl.opengl.GL11.glTexParameteri(t, 10241, 9728);
        return 0;
    }

    public static void gluPickMatrix(float x, float y, float w, float h, java.nio.IntBuffer v) {
        int p = v.position();
        float vw = v.get(p + 2), vh = v.get(p + 3);
        org.lwjgl.opengl.GL11.glTranslatef(
                (vw - 2 * (x - v.get(p))) / w, (vh - 2 * (y - v.get(p + 1))) / h, 0);
        org.lwjgl.opengl.GL11.glScalef(vw / w, vh / h, 1);
    }

    public static boolean gluUnProject(
            float x,
            float y,
            float z,
            java.nio.FloatBuffer mv,
            java.nio.FloatBuffer pr,
            java.nio.IntBuffer v,
            java.nio.FloatBuffer out) {
        double[][] a = new double[4][5];
        for (int r = 0; r < 4; r++)
            for (int c = 0; c < 4; c++)
                for (int k = 0; k < 4; k++)
                    a[r][c] +=
                            (double) pr.get(pr.position() + k * 4 + r)
                                    * mv.get(mv.position() + c * 4 + k);
        int p = v.position();
        a[0][4] = (x - v.get(p)) / v.get(p + 2) * 2 - 1;
        a[1][4] = (y - v.get(p + 1)) / v.get(p + 3) * 2 - 1;
        a[2][4] = z * 2 - 1;
        a[3][4] = 1;
        for (int c = 0; c < 4; c++) {
            int b = c;
            for (int i = c; i < 4; i++) if (Math.abs(a[i][c]) > Math.abs(a[b][c])) b = i;
            double[] t = a[c];
            a[c] = a[b];
            a[b] = t;
            if (a[c][c] == 0) return false;
            for (int i = 0; i < 4; i++) {
                if (i == c) continue;
                double f = a[i][c] / a[c][c];
                for (int k = c; k < 5; k++) a[i][k] -= f * a[c][k];
            }
        }
        double w = a[3][4] / a[3][3];
        for (int i = 0; i < 3; i++) out.put(out.position() + i, (float) (a[i][4] / a[i][i] / w));
        return true;
    }
}
