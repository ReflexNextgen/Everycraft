package porter.xml;

public class DocumentBuilderFactory {
    public static DocumentBuilderFactory newInstance() {
        return new DocumentBuilderFactory();
    }

    public DocumentBuilder newDocumentBuilder() {
        return new DocumentBuilder();
    }
}
