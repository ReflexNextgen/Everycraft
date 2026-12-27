package paulscode.sound.codecs;

import porter.net.URL;
import porter.net.URLConnection;

import java.io.InputStream;

public class CodecJOrbis {
    protected URL url;
    protected URLConnection urlConnection;

    protected InputStream openInputStream() throws java.io.IOException {
        return urlConnection.getInputStream();
    }
}
