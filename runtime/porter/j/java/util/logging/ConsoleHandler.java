package porter.j.java.util.logging;

public class ConsoleHandler extends StreamHandler {
    public void publish(LogRecord r) {
        if (isLoggable(r)) System.out.print(getFormatter().format(r));
    }
}
