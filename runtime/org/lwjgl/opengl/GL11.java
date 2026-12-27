package org.lwjgl.opengl;

import org.lwjgl.system.MemoryStack;
import org.teavm.classlib.java.nio.TNative;
import org.teavm.interop.Import;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;

public class GL11 {
    @Import(module = "gl", name = "enable")
    public static native void glEnable(int a);

    @Import(module = "gl", name = "disable")
    public static native void glDisable(int a);

    @Import(module = "gl", name = "alphaFunc")
    public static native void glAlphaFunc(int a, float b);

    @Import(module = "gl", name = "blendFunc")
    public static native void glBlendFunc(int a, int b);

    @Import(module = "gl", name = "depthFunc")
    public static native void glDepthFunc(int a);

    @Import(module = "gl", name = "depthMask")
    public static native void glDepthMask(boolean a);

    @Import(module = "gl", name = "cullFace")
    public static native void glCullFace(int a);

    @Import(module = "gl", name = "colorMask")
    public static native void glColorMask(boolean a, boolean b, boolean c, boolean d);

    @Import(module = "gl", name = "clear")
    public static native void glClear(int a);

    @Import(module = "gl", name = "clearColor")
    public static native void glClearColor(float a, float b, float c, float d);

    @Import(module = "gl", name = "clearDepth")
    public static native void glClearDepth(double a);

    @Import(module = "gl", name = "lineWidth")
    public static native void glLineWidth(float a);

    @Import(module = "gl", name = "polygonOffset")
    public static native void glPolygonOffset(float a, float b);

    @Import(module = "gl", name = "viewport")
    public static native void glViewport(int a, int b, int c, int d);

    @Import(module = "gl", name = "color")
    public static native void glColor4f(float a, float b, float c, float d);

    @Import(module = "gl", name = "normal")
    public static native void glNormal3f(float a, float b, float c);

    @Import(module = "gl", name = "matrixMode")
    public static native void glMatrixMode(int a);

    @Import(module = "gl", name = "loadIdentity")
    public static native void glLoadIdentity();

    @Import(module = "gl", name = "push")
    public static native void glPushMatrix();

    @Import(module = "gl", name = "pop")
    public static native void glPopMatrix();

    @Import(module = "gl", name = "translate")
    public static native void glTranslatef(float a, float b, float c);

    @Import(module = "gl", name = "translate")
    public static native void glTranslated(double a, double b, double c);

    @Import(module = "gl", name = "scale")
    public static native void glScalef(float a, float b, float c);

    @Import(module = "gl", name = "scale")
    public static native void glScaled(double a, double b, double c);

    @Import(module = "gl", name = "rotate")
    public static native void glRotatef(float a, float b, float c, float d);

    @Import(module = "gl", name = "ortho")
    public static native void glOrtho(double a, double b, double c, double d, double e, double f);

    @Import(module = "gl", name = "fogf")
    public static native void glFogf(int a, float b);

    @Import(module = "gl", name = "drawArrays")
    public static native void glDrawArrays(int a, int b, int c);

    @Import(module = "gl", name = "newList")
    public static native void glNewList(int a, int b);

    @Import(module = "gl", name = "endList")
    public static native void glEndList();

    @Import(module = "gl", name = "callList")
    public static native void glCallList(int a);

    @Import(module = "gl", name = "deleteLists")
    public static native void glDeleteLists(int a, int b);

    @Import(module = "gl", name = "bindTexture")
    public static native void glBindTexture(int a, int b);

    @Import(module = "gl", name = "texParam")
    public static native void glTexParameteri(int a, int b, int c);

    @Import(module = "gl", name = "genLists")
    public static native int glGenLists(int n);

    @Import(module = "gl", name = "genTexture")
    private static native int genTexture();

    @Import(module = "gl", name = "deleteTexture")
    private static native void deleteTexture(int id);

    @Import(module = "gl", name = "pointer")
    private static native void pointer(int k, int n, int t, int s, int a);

    @Import(module = "gl", name = "fogv")
    private static native void fogv(int p, int a);

    @Import(module = "gl", name = "lightv")
    private static native void lightv(int l, int p, int a);

    @Import(module = "gl", name = "lightModel")
    private static native void lightModel(int p, int a);

    @Import(module = "gl", name = "getFloat")
    private static native void getFloat(int p, int a);

    @Import(module = "gl", name = "client")
    private static native void client(int c, boolean b);

    @Import(module = "gl", name = "texImage")
    private static native void texImage(int l, int in, int w, int h, int f, int type, int a);

    @Import(module = "gl", name = "texSub")
    private static native void texSub(int l, int x, int y, int w, int h, int f, int a);

    @Import(module = "gl", name = "copyTexSub")
    private static native void copyTexSub(int l, int a, int b, int x, int y, int w, int h);

    @Import(module = "gl", name = "readPixels")
    private static native void readPixels(int x, int y, int w, int h, int f, int a);

    @Import(module = "gl", name = "begin")
    public static native void glBegin(int a);

    @Import(module = "gl", name = "end")
    public static native void glEnd();

    @Import(module = "gl", name = "vertex")
    public static native void glVertex3f(float a, float b, float c);

    @Import(module = "gl", name = "texCoord")
    public static native void glTexCoord2f(float a, float b);

    @Import(module = "gl", name = "initNames")
    public static native void glInitNames();

    @Import(module = "gl", name = "pushName")
    public static native void glPushName(int a);

    @Import(module = "gl", name = "popName")
    public static native void glPopName();

    @Import(module = "gl", name = "loadName")
    public static native void glLoadName(int a);

    @Import(module = "gl", name = "texEnv")
    private static native void texEnv(int p, float v);

    @Import(module = "gl", name = "texEnvv")
    private static native void texEnvv(int p, int a);

    @Import(module = "gl", name = "texGen")
    private static native void texGen(int c, int m);

    @Import(module = "gl", name = "texGenv")
    private static native void texGenv(int c, int p, int a);

    @Import(module = "gl", name = "renderMode")
    public static native int glRenderMode(int m);

    @Import(module = "gl", name = "selectBuffer")
    private static native void selectBuffer(int a, int n);

    @Import(module = "gl", name = "multMatrix")
    private static native void multMatrix(int a);

    @Import(module = "gl", name = "getInt")
    public static native int glGetInteger(int p);

    @Import(module = "gl", name = "getInts")
    private static native void getInts(int p, int a);

    @Import(module = "gl", name = "getTex")
    private static native void getTex(int a, int f, int l);

    @Import(module = "gl", name = "pixelStore")
    public static native void glPixelStorei(int p, int v);

    @Import(module = "gl", name = "pushAttrib")
    public static native void glPushAttrib(int m);

    @Import(module = "gl", name = "popAttrib")
    public static native void glPopAttrib();

    @Import(module = "gl", name = "getTexParam")
    public static native int glGetTexParameteri(int t, int p);

    @Import(module = "gl", name = "getTexParam")
    public static native float glGetTexParameterf(int t, int p);

    @Import(module = "gl", name = "scissor")
    public static native void glScissor(int x, int y, int w, int h);

    public static void glVertex2f(float x, float y) {
        glVertex3f(x, y, 0);
    }

    public static void glTexEnvi(int t, int p, int v) {
        if (t == 8960) texEnv(p, v);
    }

    public static void glTexEnvf(int t, int p, float v) {
        if (t == 8960) texEnv(p, v);
    }

    public static void glTexEnv(int t, int p, FloatBuffer b) {
        if (t == 8960) texEnvv(p, at(b, 2));
    }

    public static void glTexGeni(int c, int p, int v) {
        if (p == 9472) texGen(c, v);
    }

    public static void glTexGen(int c, int p, FloatBuffer b) {
        texGenv(c, p, at(b, 2));
    }

    public static void glSelectBuffer(IntBuffer b) {
        selectBuffer(at(b, 2), b.remaining());
    }

    public static void glMultMatrix(FloatBuffer b) {
        multMatrix(at(b, 2));
    }

    public static void glGetInteger(int p, IntBuffer b) {
        getInts(p, at(b, 2));
    }

    public static float glGetFloat(int p) {
        return 0;
    }

    public static int glGenTextures() {
        return genTexture();
    }

    public static void glDeleteTextures(int id) {
        deleteTexture(id);
    }

    public static void glTexParameterf(int t, int p, float v) {
        glTexParameteri(t, p, (int) v);
    }

    private static int proxy;

    public static int glGetTexLevelParameteri(int t, int l, int p) {
        return t == 3553 ? 1 : proxy;
    }

    public static void glGetTexImage(int t, int l, int f, int ty, IntBuffer b) {
        getTex(at(b, 2), f, l);
    }

    public static void glTexImage2D(
            int t, int l, int in, int w, int h, int border, int f, int type, IntBuffer b) {
        if (t != 3553) {
            proxy = w <= glGetInteger(3379) && h <= glGetInteger(3379) ? w : 0;
            return;
        }
        texImage(l, in, w, h, f, type, b == null ? 0 : at(b, 2));
    }

    public static void glTexSubImage2D(
            int t, int l, int x, int y, int w, int h, int f, int type, IntBuffer b) {
        texSub(l, x, y, w, h, f, at(b, 2));
    }

    public static void glReadPixels(int x, int y, int w, int h, int f, int t, IntBuffer b) {
        readPixels(x, y, w, h, f, at(b, 2));
    }

    public static void glColorPointer(int n, int s, FloatBuffer b) {
        pointer(2, n, 5126, s, at(b, 2));
    }

    public static void glVertexPointer(int n, int t, int s, ByteBuffer b) {
        pointer(0, n, t, s, at(b, 0));
    }

    public static void glTexCoordPointer(int n, int t, int s, ByteBuffer b) {
        pointer(1, n, t, s, at(b, 0));
    }

    public static void glColorPointer(int n, int t, int s, ByteBuffer b) {
        pointer(2, n, t, s, at(b, 0));
    }

    public static void glNormalPointer(int t, int s, ByteBuffer b) {
        pointer(3, 3, t, s, at(b, 0));
    }

    public static void glInterleavedArrays(int f, int s, FloatBuffer b) {
        int uv = f == 10791 || f == 10794 ? 2 : 0,
                col = f == 10788 || f == 10794 ? 3 : 0,
                st = s == 0 ? (uv + col + 3) * 4 : s,
                a = at(b, 2);
        client(32884, true);
        client(32886, col > 0);
        client(32888, uv > 0);
        client(32885, false);
        if (uv > 0) pointer(1, 2, 5126, st, a);
        if (col > 0) pointer(2, 3, 5126, st, a + uv * 4);
        pointer(0, 3, 5126, st, a + (uv + col) * 4);
    }

    public static void glFlush() {}

    public static void glLogicOp(int o) {}

    public static void glPolygonMode(int f, int m) {}

    private static int at(Buffer b, int shift) {
        return TNative.base(b) + (b.position() << shift);
    }

    public static void glColor3f(float r, float g, float b) {
        glColor4f(r, g, b, 1);
    }

    public static void glFogi(int p, int v) {
        glFogf(p, v);
    }

    public static void glFog(int p, FloatBuffer b) {
        fogv(p, at(b, 2));
    }

    public static void glLight(int l, int p, FloatBuffer b) {
        lightv(l, p, at(b, 2));
    }

    public static void glLightModel(int p, FloatBuffer b) {
        lightModel(p, at(b, 2));
    }

    public static void glGetFloat(int p, FloatBuffer b) {
        getFloat(p, at(b, 2));
    }

    public static void glEnableClientState(int c) {
        client(c, true);
    }

    public static void glDisableClientState(int c) {
        client(c, false);
    }

    public static void glVertexPointer(int n, int s, FloatBuffer b) {
        pointer(0, n, 5126, s, at(b, 2));
    }

    public static void glTexCoordPointer(int n, int s, FloatBuffer b) {
        pointer(1, n, 5126, s, at(b, 2));
    }

    public static void glTexCoordPointer(int n, int s, ShortBuffer b) {
        pointer(1, n, 5122, s, at(b, 1));
    }

    public static void glColorPointer(int n, boolean u, int s, ByteBuffer b) {
        pointer(2, n, u ? 5121 : 5120, s, at(b, 0));
    }

    public static void glNormalPointer(int s, ByteBuffer b) {
        pointer(3, 3, 5120, s, at(b, 0));
    }

    public static void glVertexPointer(int n, int t, int s, long o) {
        pointer(0, n, t, s, (int) o);
    }

    public static void glTexCoordPointer(int n, int t, int s, long o) {
        pointer(1, n, t, s, (int) o);
    }

    public static void glColorPointer(int n, int t, int s, long o) {
        pointer(2, n, t, s, (int) o);
    }

    public static void glNormalPointer(int t, int s, long o) {
        pointer(3, 3, t, s, (int) o);
    }

    public static void glCallLists(IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) glCallList(b.get(i));
    }

    public static void glGenTextures(IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) b.put(i, genTexture());
    }

    public static void glDeleteTextures(IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) deleteTexture(b.get(i));
    }

    public static void glTexImage2D(
            int t, int l, int in, int w, int h, int border, int f, int type, ByteBuffer b) {
        if (t != 3553) {
            proxy = w <= glGetInteger(3379) && h <= glGetInteger(3379) ? w : 0;
            return;
        }
        texImage(l, in, w, h, f, type, b == null ? 0 : at(b, 0));
    }

    public static void glTexSubImage2D(
            int t, int l, int x, int y, int w, int h, int f, int type, ByteBuffer b) {
        texSub(l, x, y, w, h, f, at(b, 0));
    }

    public static void glCopyTexSubImage2D(int t, int l, int a, int b, int x, int y, int w, int h) {
        copyTexSub(l, a, b, x, y, w, h);
    }

    public static void glReadPixels(int x, int y, int w, int h, int f, int t, ByteBuffer b) {
        readPixels(x, y, w, h, f, at(b, 0));
    }

    public static void glShadeModel(int m) {}

    public static void glColorMaterial(int f, int m) {}

    public static void glHint(int t, int m) {}

    public static int glGetError() {
        return 0;
    }

    public static String glGetString(int n) {
        return n == 7939 ? "" : "WebGL2";
    }

    public static void glGetFloatv(int p, FloatBuffer b) {
        glGetFloat(p, b);
    }

    public static void glGetIntegerv(int p, IntBuffer b) {
        glGetInteger(p, b);
    }

    public static void glFogfv(int p, FloatBuffer b) {
        glFog(p, b);
    }

    public static void glFogfv(int p, float[] v) {
        try (MemoryStack m = MemoryStack.stackPush()) {
            FloatBuffer b = m.mallocFloat(v.length);
            for (int i = 0; i < v.length; i++) b.put(i, v[i]);
            glFog(p, b);
        }
    }

    public static void glLightfv(int l, int p, FloatBuffer b) {
        glLight(l, p, b);
    }

    public static void glLightModelfv(int p, FloatBuffer b) {
        glLightModel(p, b);
    }

    public static void glMultMatrixf(FloatBuffer b) {
        glMultMatrix(b);
    }

    public static void glTexEnvfv(int t, int p, FloatBuffer b) {
        glTexEnv(t, p, b);
    }

    public static void glTexGenfv(int c, int p, FloatBuffer b) {
        glTexGen(c, p, b);
    }

    public static void glGenTextures(int[] a) {
        for (int i = 0; i < a.length; i++) a[i] = genTexture();
    }

    public static void glDeleteTextures(int[] a) {
        for (int i : a) deleteTexture(i);
    }

    public static void glTexImage2D(
            int t, int l, int in, int w, int h, int border, int f, int type, long a) {
        if (t == 3553) texImage(l, in, w, h, f, type, (int) a);
        else proxy = w <= glGetInteger(3379) && h <= glGetInteger(3379) ? w : 0;
    }

    public static void glTexSubImage2D(
            int t, int l, int x, int y, int w, int h, int f, int type, long a) {
        texSub(l, x, y, w, h, f, (int) a);
    }

    public static void glGetTexImage(int t, int l, int f, int ty, long a) {
        getTex((int) a, f, l);
    }

    public static void glReadPixels(int x, int y, int w, int h, int f, int t, long a) {
        readPixels(x, y, w, h, f, (int) a);
    }

    public static void glPixelTransferf(int p, float v) {}

    public static void glClearStencil(int v) {}

    public static void glStencilFunc(int f, int r, int m) {}

    public static void glStencilMask(int m) {}

    public static void glStencilOp(int a, int b, int c) {}
}
