package porter.j.java.util.logging;

public abstract class Formatter {
    protected Formatter() {}

    public abstract String format(LogRecord r);

    public String formatMessage(LogRecord r) {
        String s = r.getMessage();
        Object[] p = r.getParameters();
        if (s == null || p == null) return s;
        for (int i = 0; i < p.length; i++) s = s.replace("{" + i + "}", String.valueOf(p[i]));
        return s;
    }

    public String getHead(Handler h) {
        return "";
    }

    public String getTail(Handler h) {
        return "";
    }
}
