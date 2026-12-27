import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public class Scanner {
    static Map<String, byte[]> read(Path jar) throws IOException {
        Map<String, byte[]> out = new LinkedHashMap<>();
        try (ZipFile z = new ZipFile(jar.toFile())) {
            for (ZipEntry e : Collections.list(z.entries()))
                if (!e.isDirectory()) out.put(e.getName(), z.getInputStream(e).readAllBytes());
        }
        return out;
    }

    static Set<String> scan(Path jar) throws IOException {
        Map<String, byte[]> files = read(jar);
        Set<String> own = new HashSet<>();
        for (String n : files.keySet())
            if (n.endsWith(".class")) own.add(n.substring(0, n.length() - 6));
        Set<String> refs = new TreeSet<>();
        for (Map.Entry<String, byte[]> f : files.entrySet()) {
            if (!f.getKey().endsWith(".class")) continue;
            ClassReader r = new ClassReader(f.getValue());
            r.accept(
                    new ClassVisitor(Opcodes.ASM9) {
                        public void visit(
                                int v, int a, String n, String s, String sup, String[] itf) {
                            if (!own.contains(sup)) refs.add("extends " + sup);
                            for (String i : itf) if (!own.contains(i)) refs.add("implements " + i);
                        }

                        public MethodVisitor visitMethod(
                                int a, String n, String d, String s, String[] ex) {
                            return new MethodVisitor(Opcodes.ASM9) {
                                void ref(String o, String m) {
                                    if (o.startsWith("[")) return;
                                    if (!own.contains(o)) refs.add(o + m);
                                }

                                public void visitMethodInsn(
                                        int op, String o, String n, String d, boolean i) {
                                    ref(o, "." + n + d);
                                }

                                public void visitFieldInsn(int op, String o, String n, String d) {
                                    ref(o, "#" + n + ":" + d);
                                }

                                public void visitTypeInsn(int op, String t) {
                                    if (op == Opcodes.NEW) ref(t, "");
                                }
                            };
                        }
                    },
                    0);
        }
        return refs;
    }

    public static void main(String[] a) throws IOException {
        Map<String, Set<String>> all = new LinkedHashMap<>();
        for (String s : a)
            all.put(Path.of(s).getFileName().toString().replace(".jar", ""), scan(Path.of(s)));
        Map<String, Integer> count = new TreeMap<>();
        for (Set<String> s : all.values()) for (String r : s) count.merge(r, 1, Integer::sum);
        int n = all.size();
        System.out.println(
                "versions "
                        + n
                        + ", distinct outside refs "
                        + count.size()
                        + ", used by every version "
                        + count.values().stream().filter(c -> c == n).count());
        Set<String> seen = new HashSet<>();
        all.forEach(
                (v, s) -> {
                    long fresh = s.stream().filter(seen::add).count();
                    System.out.printf("%-8s uses %4d  new %d%n", v, s.size(), fresh);
                });
        try (PrintWriter w = new PrintWriter("work/scan.txt")) {
            count.forEach((r, c) -> w.println(c + "\t" + r));
        }
    }
}
