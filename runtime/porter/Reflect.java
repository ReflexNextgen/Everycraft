package porter;

import org.teavm.extension.spi.reflection.SimpleReflectionPolicy;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.Set;

public class Reflect extends SimpleReflectionPolicy {
    protected void setup() {
        Set<String> names = new HashSet<>();
        try (InputStream in =
                Reflect.class.getClassLoader().getResourceAsStream("porter-reflect.txt")) {
            BufferedReader r = new BufferedReader(new InputStreamReader(in));
            for (String l; (l = r.readLine()) != null; ) names.add(l);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        selectClasses(c -> names.contains(c.name()))
                .reflectableMethods(
                        m ->
                                m.isConstructor()
                                        || m.name().equals("valueOf")
                                                && m.parameters().size() == 1);
    }
}
