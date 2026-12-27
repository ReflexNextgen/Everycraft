package porter.j.java.util.logging;

public class LogRecord implements java.io.Serializable {
    private Level level;
    private String message, logger;
    private long time = System.currentTimeMillis();
    private Throwable thrown;
    private Object[] params;

    public LogRecord(Level l, String s) {
        level = l;
        message = s;
    }

    public Level getLevel() {
        return level;
    }

    public void setLevel(Level l) {
        level = l;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String s) {
        message = s;
    }

    public long getMillis() {
        return time;
    }

    public void setMillis(long t) {
        time = t;
    }

    public Throwable getThrown() {
        return thrown;
    }

    public void setThrown(Throwable t) {
        thrown = t;
    }

    public Object[] getParameters() {
        return params;
    }

    public void setParameters(Object[] p) {
        params = p;
    }

    public String getLoggerName() {
        return logger;
    }

    public void setLoggerName(String s) {
        logger = s;
    }

    public String getSourceClassName() {
        return null;
    }

    public String getSourceMethodName() {
        return null;
    }

    public void setSourceClassName(String s) {}

    public void setSourceMethodName(String s) {}
}
