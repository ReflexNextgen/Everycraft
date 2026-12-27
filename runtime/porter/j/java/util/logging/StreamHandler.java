package porter.j.java.util.logging;

import java.io.OutputStream;

public class StreamHandler extends Handler {
    private OutputStream out;

    public StreamHandler() {}

    public StreamHandler(OutputStream o, Formatter f) {
        out = o;
        setFormatter(f);
    }

    protected void setOutputStream(OutputStream o) {
        out = o;
    }

    public void publish(LogRecord r) {
        if (!isLoggable(r) || out == null) return;
        try {
            out.write(getFormatter().format(r).getBytes());
        } catch (java.io.IOException e) {
            out = null;
        }
    }

    public void flush() {}

    public void close() {}
}
