package porter.j.java.lang.management;

import java.util.List;

public interface RuntimeMXBean {
    List<String> getInputArguments();

    long getUptime();

    long getStartTime();

    String getName();

    String getVmName();
}
