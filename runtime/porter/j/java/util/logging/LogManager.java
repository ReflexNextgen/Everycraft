package porter.j.java.util.logging;

public class LogManager {
    private static final LogManager ONE = new LogManager();

    public static LogManager getLogManager() {
        return ONE;
    }

    public void reset() {}

    public Logger getLogger(String s) {
        return Logger.getLogger(s);
    }
}
