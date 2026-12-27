package porter.net;

import java.io.IOException;

public abstract class URLStreamHandler {
    protected abstract URLConnection openConnection(URL u) throws IOException;
}
