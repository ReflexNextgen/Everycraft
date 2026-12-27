package porter.awt.datatransfer;

import porter.JS;

public class Clipboard {
    public Transferable getContents(Object o) {
        String s = JS.clipboard();
        return new Transferable() {
            public boolean isDataFlavorSupported(DataFlavor f) {
                return true;
            }

            public Object getTransferData(DataFlavor f) {
                return s;
            }
        };
    }
}
