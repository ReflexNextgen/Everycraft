package porter.net;

public class ConnectException extends SocketException {
    public ConnectException() {}

    public ConnectException(String s) {
        super(s);
    }
}
