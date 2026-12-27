package porter.j.java.nio.channels;

public class FileLock implements AutoCloseable {
    private boolean ok = true;

    public boolean isValid() {
        return ok;
    }

    public void release() {
        ok = false;
    }

    public void close() {
        ok = false;
    }
}
