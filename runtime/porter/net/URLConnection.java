package porter.net;

import java.io.IOException;
import java.io.InputStream;

public abstract class URLConnection {
    protected URL url;

    protected URLConnection(URL url) {
        this.url = url;
    }

    public abstract void connect() throws IOException;

    public InputStream getInputStream() throws IOException {
        return url.openStream();
    }
}
