package org.lwjgl.opengl;

import org.teavm.classlib.java.nio.TNative;
import org.teavm.interop.Import;
import org.teavm.jso.JSBody;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public class ARBShaderObjects {
    @JSBody(
            params = {"id", "s"},
            script = "GLX.shaderSource(id, s);")
    private static native void source(int id, String s);

    @JSBody(
            params = {"id", "s"},
            script = "return GLX.uniformLoc(id, s);")
    private static native int loc(int id, String s);

    @JSBody(
            params = {"id", "s"},
            script = "return GLX.attribLoc(id, s);")
    private static native int attr(int id, String s);

    @JSBody(
            params = {"id"},
            script = "return GLX.shaderLog(id);")
    private static native String shaderLog(int id);

    @JSBody(
            params = {"id"},
            script = "return GLX.programLog(id);")
    private static native String programLog(int id);

    @Import(module = "gl", name = "uniformfv")
    private static native void fv(int k, int l, int a, int n);

    @Import(module = "gl", name = "uniformiv")
    private static native void iv(int k, int l, int a, int n);

    @Import(module = "gl", name = "createShader")
    public static native int glCreateShaderObjectARB(int t);

    @Import(module = "gl", name = "compileShader")
    public static native void glCompileShaderARB(int id);

    @Import(module = "gl", name = "createProgram")
    public static native int glCreateProgramObjectARB();

    @Import(module = "gl", name = "attachShader")
    public static native void glAttachObjectARB(int p, int s);

    @Import(module = "gl", name = "linkProgram")
    public static native void glLinkProgramARB(int p);

    @Import(module = "gl", name = "useProgram")
    public static native void glUseProgramObjectARB(int p);

    @Import(module = "gl", name = "uniform1i")
    public static native void glUniform1iARB(int l, int v);

    @Import(module = "gl", name = "deleteShader")
    private static native void deleteShader(int id);

    @Import(module = "gl", name = "deleteProgram")
    private static native void deleteProgram(int id);

    @Import(module = "gl", name = "shaderi")
    private static native int shaderi(int id, int p);

    @Import(module = "gl", name = "programi")
    private static native int programi(int id, int p);

    public static void glDeleteObjectARB(int id) {
        deleteShader(id);
        deleteProgram(id);
    }

    public static int glGetObjectParameteriARB(int id, int p) {
        return p == 35713 ? shaderi(id, p) : programi(id, p);
    }

    public static String glGetInfoLogARB(int id, int n) {
        return shaderLog(id);
    }

    public static void glShaderSourceARB(int id, CharSequence s) {
        source(id, s.toString());
    }

    public static int glGetUniformLocationARB(int p, CharSequence s) {
        return loc(p, s.toString());
    }

    public static void glUniform1fvARB(int l, FloatBuffer b) {
        fv(1, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform1ivARB(int l, IntBuffer b) {
        iv(1, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform2fvARB(int l, FloatBuffer b) {
        fv(2, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform2ivARB(int l, IntBuffer b) {
        iv(2, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform3fvARB(int l, FloatBuffer b) {
        fv(3, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform3ivARB(int l, IntBuffer b) {
        iv(3, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform4fvARB(int l, FloatBuffer b) {
        fv(4, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform4ivARB(int l, IntBuffer b) {
        iv(4, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniformMatrix2fvARB(int l, boolean t, FloatBuffer b) {
        fv(12, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniformMatrix3fvARB(int l, boolean t, FloatBuffer b) {
        fv(13, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniformMatrix4fvARB(int l, boolean t, FloatBuffer b) {
        fv(14, l, TNative.base(b) + b.position() * 4, b.remaining());
    }
}
