package porter.j.java.util.logging;

import java.io.FileOutputStream;
import java.io.IOException;

public class FileHandler extends StreamHandler {
    public FileHandler(String s) throws IOException {
        this(s, false);
    }

    public FileHandler(String s, boolean append) throws IOException {
        setOutputStream(new FileOutputStream(s.replace("%", ""), append));
    }

    public FileHandler(String s, int limit, int n, boolean append) throws IOException {
        this(s, append);
    }
}
