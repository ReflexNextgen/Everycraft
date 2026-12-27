package org.lwjgl.opengl;

import org.teavm.classlib.java.nio.TNative;
import org.teavm.interop.Import;
import org.teavm.jso.JSBody;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public class GL20 extends GL15 {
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
    public static native int glCreateShader(int t);

    @Import(module = "gl", name = "compileShader")
    public static native void glCompileShader(int id);

    @Import(module = "gl", name = "createProgram")
    public static native int glCreateProgram();

    @Import(module = "gl", name = "attachShader")
    public static native void glAttachShader(int p, int s);

    @Import(module = "gl", name = "linkProgram")
    public static native void glLinkProgram(int p);

    @Import(module = "gl", name = "useProgram")
    public static native void glUseProgram(int p);

    @Import(module = "gl", name = "uniform1i")
    public static native void glUniform1i(int l, int v);

    @Import(module = "gl", name = "deleteShader")
    public static native void glDeleteShader(int id);

    @Import(module = "gl", name = "deleteProgram")
    public static native void glDeleteProgram(int id);

    @Import(module = "gl", name = "shaderi")
    public static native int glGetShaderi(int id, int p);

    @Import(module = "gl", name = "programi")
    public static native int glGetProgrami(int id, int p);

    public static String glGetShaderInfoLog(int id, int n) {
        return shaderLog(id);
    }

    public static String glGetProgramInfoLog(int id, int n) {
        return programLog(id);
    }

    public static void glEnableVertexAttribArray(int i) {}

    public static void glDisableVertexAttribArray(int i) {}

    public static void glVertexAttribPointer(int i, int n, int t, boolean norm, int s, long o) {}

    public static void glShaderSource(int id, CharSequence s) {
        source(id, s.toString());
    }

    public static int glGetUniformLocation(int p, CharSequence s) {
        return loc(p, s.toString());
    }

    public static int glGetAttribLocation(int p, CharSequence s) {
        return attr(p, s.toString());
    }

    public static void glUniform1fv(int l, FloatBuffer b) {
        fv(1, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform1iv(int l, IntBuffer b) {
        iv(1, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform2fv(int l, FloatBuffer b) {
        fv(2, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform2iv(int l, IntBuffer b) {
        iv(2, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform3fv(int l, FloatBuffer b) {
        fv(3, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform3iv(int l, IntBuffer b) {
        iv(3, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform4fv(int l, FloatBuffer b) {
        fv(4, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniform4iv(int l, IntBuffer b) {
        iv(4, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniformMatrix2fv(int l, boolean t, FloatBuffer b) {
        fv(12, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniformMatrix3fv(int l, boolean t, FloatBuffer b) {
        fv(13, l, TNative.base(b) + b.position() * 4, b.remaining());
    }

    public static void glUniformMatrix4fv(int l, boolean t, FloatBuffer b) {
        fv(14, l, TNative.base(b) + b.position() * 4, b.remaining());
    }
}
