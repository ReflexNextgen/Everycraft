package porter.j.javax.management;

public class ObjectName implements java.io.Serializable {
    private final String s;

    public ObjectName(String s) {
        this.s = s;
    }

    public String getCanonicalName() {
        return s;
    }

    public String toString() {
        return s;
    }

    public int hashCode() {
        return s.hashCode();
    }

    public boolean equals(Object o) {
        return o instanceof ObjectName && ((ObjectName) o).s.equals(s);
    }
}
