package porter.j.java.util.logging;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class Logger {
    public static final String GLOBAL_LOGGER_NAME = "global";
    private static final Map<String, Logger> ALL = new HashMap<>();
    public static final Logger global = getLogger("global");
    private final String name;
    private final List<Handler> handlers = new ArrayList<>();
    private Level level = Level.INFO;
    private boolean up = true;
    private Logger parent;

    protected Logger(String name, String bundle) {
        this.name = name;
    }

    public static Logger getLogger(String s) {
        return ALL.computeIfAbsent(s, k -> new Logger(k, null));
    }

    public static Logger getAnonymousLogger() {
        return new Logger(null, null);
    }

    public static final Logger getGlobal() {
        return global;
    }

    public String getName() {
        return name;
    }

    public void addHandler(Handler h) {
        handlers.add(h);
    }

    public void removeHandler(Handler h) {
        handlers.remove(h);
    }

    public Handler[] getHandlers() {
        return handlers.toArray(new Handler[0]);
    }

    public void setUseParentHandlers(boolean b) {
        up = b;
    }

    public boolean getUseParentHandlers() {
        return up;
    }

    public void setParent(Logger l) {
        parent = l;
    }

    public Logger getParent() {
        return parent;
    }

    public void setLevel(Level l) {
        level = l;
    }

    public Level getLevel() {
        return level;
    }

    public boolean isLoggable(Level l) {
        return level == null || l.intValue() >= level.intValue();
    }

    public void log(LogRecord r) {
        if (!isLoggable(r.getLevel())) return;
        r.setLoggerName(name);
        for (Handler h : new ArrayList<>(handlers)) h.publish(r);
        if (parent != null && up) parent.log(r);
        else if (up && handlers.isEmpty())
            System.out.println("[" + r.getLevel() + "] " + new SimpleFormatter().formatMessage(r));
        if (r.getThrown() != null && handlers.isEmpty()) r.getThrown().printStackTrace();
    }

    public void log(Level l, String s) {
        log(new LogRecord(l, s));
    }

    public void log(Level l, Supplier<String> s) {
        if (isLoggable(l)) log(l, s.get());
    }

    public void log(Level l, String s, Object p) {
        log(l, s, new Object[] {p});
    }

    public void log(Level l, String s, Object[] p) {
        LogRecord r = new LogRecord(l, s);
        r.setParameters(p);
        log(r);
    }

    public void log(Level l, String s, Throwable t) {
        LogRecord r = new LogRecord(l, s);
        r.setThrown(t);
        log(r);
    }

    public void severe(String s) {
        log(Level.SEVERE, s);
    }

    public void warning(String s) {
        log(Level.WARNING, s);
    }

    public void info(String s) {
        log(Level.INFO, s);
    }

    public void config(String s) {
        log(Level.CONFIG, s);
    }

    public void fine(String s) {
        log(Level.FINE, s);
    }

    public void finer(String s) {
        log(Level.FINER, s);
    }

    public void finest(String s) {
        log(Level.FINEST, s);
    }
}
