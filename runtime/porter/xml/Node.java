package porter.xml;

public interface Node {
    short getNodeType();

    NodeList getChildNodes();

    String getNodeValue();
}
