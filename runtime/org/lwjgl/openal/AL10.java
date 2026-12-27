package org.lwjgl.openal;

import org.lwjgl.system.MemoryUtil;
import org.teavm.interop.Import;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public class AL10 {
    @Import(module = "al", name = "genBuffer")
    private static native int genBuffer();

    @Import(module = "al", name = "deleteBuffer")
    private static native void deleteBuffer(int id);

    @Import(module = "al", name = "genSource")
    private static native int genSource();

    @Import(module = "al", name = "deleteSource")
    private static native void deleteSource(int id);

    @Import(module = "al", name = "isBuffer")
    private static native int isBuffer(int id);

    @Import(module = "al", name = "bufferData")
    private static native void bufferData(int id, int f, int a, int n, int rate);

    @Import(module = "al", name = "source3f")
    private static native void source3f(int s, int p, float x, float y, float z);

    @Import(module = "al", name = "queue")
    private static native void queue(int s, int b);

    @Import(module = "al", name = "unqueue")
    private static native int unqueue(int s);

    @Import(module = "audio", name = "listener")
    private static native void listener(double x, double y, double z);

    @Import(module = "audio", name = "orient")
    private static native void orient(double a, double b, double c, double d, double e, double f);

    @Import(module = "audio", name = "master")
    private static native void master(double v);

    @Import(module = "al", name = "sourcef")
    public static native void alSourcef(int s, int p, float v);

    @Import(module = "al", name = "sourcei")
    public static native void alSourcei(int s, int p, int v);

    @Import(module = "al", name = "geti")
    public static native int alGetSourcei(int s, int p);

    @Import(module = "al", name = "bufi")
    public static native int alGetBufferi(int b, int p);

    @Import(module = "al", name = "play")
    public static native void alSourcePlay(int s);

    @Import(module = "al", name = "pause")
    public static native void alSourcePause(int s);

    @Import(module = "al", name = "stop")
    public static native void alSourceStop(int s);

    public static void alSourceRewind(int s) {
        alSourceStop(s);
    }

    public static int alGetError() {
        return 0;
    }

    public static void alEnable(int c) {}

    public static boolean alIsBuffer(int b) {
        return isBuffer(b) != 0;
    }

    public static void alDopplerFactor(float f) {}

    public static void alDopplerVelocity(float f) {}

    public static void alBufferData(int b, int f, ByteBuffer d, int rate) {
        bufferData(b, f, (int) MemoryUtil.memAddress(d), d.remaining(), rate);
    }

    public static int alGenBuffers() {
        return genBuffer();
    }

    public static void alGenBuffers(int[] a) {
        for (int i = 0; i < a.length; i++) a[i] = genBuffer();
    }

    public static void alGenBuffers(IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) b.put(i, genBuffer());
    }

    public static void alDeleteBuffers(int id) {
        deleteBuffer(id);
    }

    public static void alDeleteBuffers(int[] a) {
        for (int i : a) deleteBuffer(i);
    }

    public static void alDeleteBuffers(IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) deleteBuffer(b.get(i));
    }

    public static int alGenSources() {
        return genSource();
    }

    public static void alGenSources(int[] a) {
        for (int i = 0; i < a.length; i++) a[i] = genSource();
    }

    public static void alGenSources(IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) b.put(i, genSource());
    }

    public static void alDeleteSources(int id) {
        deleteSource(id);
    }

    public static void alDeleteSources(int[] a) {
        for (int i : a) deleteSource(i);
    }

    public static void alDeleteSources(IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) deleteSource(b.get(i));
    }

    public static void alSource3f(int s, int p, float x, float y, float z) {
        source3f(s, p, x, y, z);
    }

    public static void alSourcefv(int s, int p, float[] v) {
        source3f(s, p, v[0], v[1], v[2]);
    }

    public static void alSourcefv(int s, int p, FloatBuffer b) {
        int i = b.position();
        source3f(s, p, b.get(i), b.get(i + 1), b.get(i + 2));
    }

    public static void alListenerf(int p, float v) {
        if (p == 4106) master(v);
    }

    public static void alListener3f(int p, float x, float y, float z) {
        if (p == 4100) listener(x, y, z);
    }

    public static void alListenerfv(int p, float[] v) {
        if (p == 4111) orient(v[0], v[1], v[2], v[3], v[4], v[5]);
        else if (p == 4100) listener(v[0], v[1], v[2]);
    }

    public static void alListenerfv(int p, FloatBuffer b) {
        float[] v = new float[b.remaining()];
        for (int i = 0; i < v.length; i++) v[i] = b.get(b.position() + i);
        alListenerfv(p, v);
    }

    public static void alSourceQueueBuffers(int s, int b) {
        queue(s, b);
    }

    public static void alSourceQueueBuffers(int s, int[] a) {
        for (int i : a) queue(s, i);
    }

    public static void alSourceQueueBuffers(int s, IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) queue(s, b.get(i));
    }

    public static int alSourceUnqueueBuffers(int s) {
        return unqueue(s);
    }

    public static void alSourceUnqueueBuffers(int s, int[] a) {
        for (int i = 0; i < a.length; i++) a[i] = unqueue(s);
    }

    public static void alSourceUnqueueBuffers(int s, IntBuffer b) {
        for (int i = b.position(); i < b.limit(); i++) b.put(i, unqueue(s));
    }
}
