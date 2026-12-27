package porter.j.javax.management;

import java.util.HashSet;
import java.util.Set;

public class MBeanServer {
    public ObjectInstance registerMBean(Object o, ObjectName n) {
        return new ObjectInstance();
    }

    public void unregisterMBean(ObjectName n) {}

    public boolean isRegistered(ObjectName n) {
        return false;
    }

    public Set<ObjectName> queryNames(ObjectName n, javax.management.QueryExp q) {
        return new HashSet<>();
    }
}
