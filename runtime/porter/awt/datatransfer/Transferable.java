package porter.awt.datatransfer;

public interface Transferable {
    boolean isDataFlavorSupported(DataFlavor f);

    Object getTransferData(DataFlavor f);
}
