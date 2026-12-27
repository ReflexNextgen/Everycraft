package paulscode.sound;

public class Source {
    public boolean preLoad, toPlay, toStream;
    private final String id;
    private final SoundSystem system;
    boolean paused;

    Source(String id, SoundSystem s) {
        this.id = id;
        system = s;
    }

    public boolean playing() {
        return !paused && SoundSystem.live(id);
    }

    public boolean paused() {
        return paused;
    }

    public boolean stopped() {
        return !playing();
    }
}
