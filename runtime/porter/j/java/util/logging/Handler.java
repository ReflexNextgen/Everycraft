package porter.j.java.util.logging;

public abstract class Handler {
    private Formatter formatter = new SimpleFormatter();
    private Level level = Level.ALL;

    protected Handler() {}

    public abstract void publish(LogRecord r);

    public abstract void flush();

    public abstract void close();

    public void setFormatter(Formatter f) {
        formatter = f;
    }

    public Formatter getFormatter() {
        return formatter;
    }

    public void setLevel(Level l) {
        level = l;
    }

    public Level getLevel() {
        return level;
    }

    public boolean isLoggable(LogRecord r) {
        return r != null && r.getLevel().intValue() >= level.intValue();
    }

    public void setEncoding(String s) {}
}
