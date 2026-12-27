package porter.j.java.util.logging;

public class SimpleFormatter extends Formatter {
    public String format(LogRecord r) {
        return "[" + r.getLevel() + "] " + formatMessage(r) + "\n";
    }
}
