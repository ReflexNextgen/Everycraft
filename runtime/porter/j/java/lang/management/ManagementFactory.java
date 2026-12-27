package porter.j.java.lang.management;

import java.util.ArrayList;
import java.util.List;

public class ManagementFactory {
    private static final long START = System.currentTimeMillis();

    public static RuntimeMXBean getRuntimeMXBean() {
        return new RuntimeMXBean() {
            public List<String> getInputArguments() {
                return new ArrayList<>();
            }

            public long getUptime() {
                return System.currentTimeMillis() - START;
            }

            public long getStartTime() {
                return START;
            }

            public String getName() {
                return "1@web";
            }

            public String getVmName() {
                return "TeaVM";
            }
        };
    }

    private static final porter.j.javax.management.MBeanServer SERVER =
            new porter.j.javax.management.MBeanServer();

    public static porter.j.javax.management.MBeanServer getPlatformMBeanServer() {
        return SERVER;
    }
}
