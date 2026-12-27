package porter.net;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class HttpURLConnection extends URLConnection {
    HttpURLConnection(URL u) {
        super(u);
    }

    static byte[] answer(String u) {
        String s =
                u.contains("/session/minecraft/join") || u.contains("/session/minecraft/hasJoined")
                        ? ""
                        : u.contains("/game/joinserver.jsp")
                                ? "OK"
                                : u.contains("/game/checkserver.jsp") ? "YES" : null;
        return s == null ? null : s.getBytes();
    }

    private byte[] need() throws IOException {
        byte[] b = answer(url.path);
        if (b == null) throw new IOException("offline");
        return b;
    }

    public void connect() throws IOException {
        need();
    }

    public InputStream getInputStream() throws IOException {
        return new ByteArrayInputStream(need());
    }

    public InputStream getErrorStream() {
        return null;
    }

    public void disconnect() {}

    public void setDoInput(boolean b) {}

    public void setDoOutput(boolean b) {}

    public int getResponseCode() throws IOException {
        return need().length == 0 ? 204 : 200;
    }

    public void setRequestMethod(String s) {}

    public void setRequestProperty(String k, String v) {}

    public void setUseCaches(boolean b) {}

    public void setConnectTimeout(int t) {}

    public void setReadTimeout(int t) {}

    public java.io.OutputStream getOutputStream() throws IOException {
        need();
        return new ByteArrayOutputStream();
    }
}
