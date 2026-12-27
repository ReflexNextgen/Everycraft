package porter.awt;

import porter.awt.datatransfer.Clipboard;

public class Toolkit {
    public static Toolkit getDefaultToolkit() {
        return new Toolkit();
    }

    public Clipboard getSystemClipboard() {
        return new Clipboard();
    }
}
