package porter.net;

import porter.Rt;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;

public final class URL {
    private static final String JAR = "file:///jar/";
    public final String kind, path;
    public URLStreamHandler handler;

    public URL(String kind, String path) {
        this.kind = kind;
        this.path = path;
    }

    public URL(String s) throws MalformedURLException {
        this(
                s.startsWith(JAR) ? "asset" : s.startsWith("file:") ? "file" : "web",
                s.startsWith(JAR)
                        ? s.substring(JAR.length())
                        : s.startsWith("file:") ? s.replaceFirst("file:/*", "/") : s);
    }

    public URL(URL base, String s) throws MalformedURLException {
        this(base.kind, base.path + s);
    }

    public URL(URL base, String s, URLStreamHandler h) throws MalformedURLException {
        this("file", s.startsWith("mcsounddomain:") ? s.substring(14) : s);
        handler = h;
    }

    public URL(String protocol, String host, String file) throws MalformedURLException {
        this("web", protocol + "://" + host + file);
    }

    public URL(String protocol, String host, int port, String file) throws MalformedURLException {
        this(protocol, host + (port < 0 ? "" : ":" + port), file);
    }

    public InputStream openStream() throws IOException {
        if (handler != null) return handler.openConnection(this).getInputStream();
        if (kind.equals("asset")) return Rt.open(path);
        if (kind.equals("file")) return new FileInputStream(new File(path));
        return new HttpURLConnection(this).getInputStream();
    }

    public URLConnection openConnection() throws IOException {
        if (handler != null) return handler.openConnection(this);
        return new HttpURLConnection(this);
    }

    public String getPath() {
        return kind.equals("asset") ? "/jar/" + path : path;
    }

    public String getFile() {
        return path;
    }

    public String getHost() {
        int i = path.indexOf("://");
        return kind.equals("web") && i > 0 ? path.substring(i + 3).split("[/:]", 2)[0] : "";
    }

    public int getPort() {
        return -1;
    }

    public String toString() {
        return kind.equals("asset") ? JAR + path : kind.equals("file") ? "file://" + path : path;
    }

    public URLConnection openConnection(java.net.Proxy p) throws IOException {
        return openConnection();
    }

    public String getProtocol() {
        return kind.equals("web") && path.contains(":")
                ? path.substring(0, path.indexOf(':'))
                : "file";
    }

    public String getQuery() {
        return null;
    }

    public String toExternalForm() {
        return toString();
    }

    public int hashCode() {
        return path.hashCode();
    }

    public boolean equals(Object o) {
        return o instanceof URL && ((URL) o).path.equals(path) && ((URL) o).kind.equals(kind);
    }
}
