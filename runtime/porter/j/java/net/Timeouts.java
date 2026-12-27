package porter.j.java.net;

final class Timeouts {
    static java.io.IOException timeout() {
        return new java.net.SocketTimeoutException("Receive timed out");
    }
}
