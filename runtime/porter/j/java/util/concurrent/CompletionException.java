package porter.j.java.util.concurrent;

public class CompletionException extends RuntimeException {
    protected CompletionException() {}

    protected CompletionException(String s) {
        super(s);
    }

    public CompletionException(String s, Throwable t) {
        super(s, t);
    }

    public CompletionException(Throwable t) {
        super(t);
    }
}
