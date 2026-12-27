package paulscode.sound;

import org.teavm.jso.JSBody;

import porter.net.URL;

public class SoundSystem {
    protected Library soundLibrary = new Library();
    private float master = 1;
    private int quick;

    static boolean live(String id) {
        return playing0(id);
    }

    public void cleanup() {}

    public void backgroundMusic(String id, URL u, String n, boolean loop) {
        make(id, load(u), loop, 0, 0, 0, 0, 0);
        soundLibrary.sources.put(id, new Source(id, this));
        play(id);
    }

    public void newSource(
            boolean p,
            String id,
            URL u,
            String n,
            boolean loop,
            float x,
            float y,
            float z,
            int att,
            float d) {
        make(id, load(u), loop, x, y, z, att, d);
        soundLibrary.sources.put(id, new Source(id, this));
    }

    public void newStreamingSource(
            boolean p,
            String id,
            URL u,
            String n,
            boolean loop,
            float x,
            float y,
            float z,
            int att,
            float d) {
        make(id, load(u), loop, x, y, z, att, d);
        soundLibrary.sources.put(id, new Source(id, this));
    }

    public String quickPlay(
            boolean p, URL u, String n, boolean loop, float x, float y, float z, int att, float d) {
        String id = "quick-" + ++quick;
        newSource(p, id, u, n, loop, x, y, z, att, d);
        play(id);
        return id;
    }

    public String quickStream(
            boolean p, URL u, String n, boolean loop, float x, float y, float z, int att, float d) {
        return quickPlay(p, u, n, loop, x, y, z, att, d);
    }

    @JSBody(
            params = {"id", "path", "loop", "x", "y", "z", "att", "d"},
            script = "RT.audio.create(id, path, loop, x, y, z, att, d);")
    private static native void make(
            String id, String path, boolean loop, float x, float y, float z, int att, float d);

    @JSBody(params = "id", script = "RT.audio.play(id);")
    private static native void play0(String id);

    @JSBody(params = "id", script = "RT.audio.stop(id);")
    private static native void stop0(String id);

    @JSBody(params = "id", script = "return RT.audio.playing(id);")
    private static native boolean playing0(String id);

    @JSBody(
            params = {"id", "v"},
            script = "RT.audio.volume(id, v);")
    private static native void volume0(String id, float v);

    @JSBody(
            params = {"id", "v"},
            script = "RT.audio.pitch(id, v);")
    private static native void pitch0(String id, float v);

    @JSBody(
            params = {"x", "y", "z"},
            script = "RT.audio.listener(x, y, z);")
    private static native void listener0(float x, float y, float z);

    @JSBody(
            params = {"a", "b", "c", "d", "e", "f"},
            script = "RT.audio.orient(a, b, c, d, e, f);")
    private static native void orient0(float a, float b, float c, float d, float e, float f);

    public void play(String id) {
        Source s = soundLibrary.sources.get(id);
        if (s != null) s.paused = false;
        play0(id);
    }

    public void stop(String id) {
        stop0(id);
    }

    public boolean playing(String id) {
        return playing0(id);
    }

    public void setVolume(String id, float v) {
        volume0(id, v);
    }

    public void setPitch(String id, float v) {
        pitch0(id, v);
    }

    public void setListenerPosition(float x, float y, float z) {
        listener0(x, y, z);
    }

    public void setListenerOrientation(float a, float b, float c, float d, float e, float f) {
        orient0(a, b, c, d, e, f);
    }

    @JSBody(params = "id", script = "RT.audio.pause(id);")
    private static native void pause0(String id);

    @JSBody(
            params = {"id", "b"},
            script = "RT.audio.looping(id, b);")
    private static native void looping0(String id, boolean b);

    @JSBody(
            params = {"id", "x", "y", "z"},
            script = "RT.audio.move(id, x, y, z);")
    private static native void move0(String id, float x, float y, float z);

    public void pause(String id) {
        Source s = soundLibrary.sources.get(id);
        if (s != null) s.paused = true;
        pause0(id);
    }

    public void setLooping(String id, boolean b) {
        looping0(id, b);
    }

    public void setPosition(String id, float x, float y, float z) {
        move0(id, x, y, z);
    }

    public void setVelocity(String id, float x, float y, float z) {}

    @JSBody(params = "v", script = "RT.audio.master(v);")
    private static native void master0(float v);

    @JSBody(params = "p", script = "return RT.audio.known(p);")
    private static native boolean known(String p);

    @JSBody(
            params = {"p", "a", "n"},
            script = "RT.audio.give(p, a, n);")
    private static native void give(String p, int a, int n);

    private static String load(URL u) {
        if (u.kind.equals("file") && u.handler == null) return u.path;
        String key = "stream:" + u.path;
        if (known(key)) return key;
        try (java.io.InputStream in = u.openStream()) {
            byte[] b = in.readAllBytes();
            java.nio.ByteBuffer d = java.nio.ByteBuffer.allocateDirect(Math.max(b.length, 1));
            d.put(b);
            give(key, porter.JS.address(d), b.length);
        } catch (java.io.IOException e) {
            System.out.println("no sound " + u.path);
        }
        return key;
    }

    public void setMasterVolume(float v) {
        master = v;
        master0(v);
    }

    public float getMasterVolume() {
        return master;
    }

    public void removeSource(String id) {
        stop0(id);
        soundLibrary.sources.remove(id);
    }

    public void removeTemporarySources() {}

    public void rewind(String id) {}

    public void loadSound(URL u, String s) {}

    public void unloadSound(String s) {}
}
