import org.objectweb.asm.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Jdk {
    static final class Shape {
        int access;
        String sup;
        List<String> itf = List.of();
        final Set<String> has = new HashSet<>();
    }

    static final Set<String> COMPILER =
            Set.of(
                    "java/lang/invoke/LambdaMetafactory",
                    "java/lang/invoke/StringConcatFactory",
                    "java/lang/runtime/ObjectMethods",
                    "java/lang/runtime/SwitchBootstraps",
                    "java/lang/invoke/MethodHandles$Lookup",
                    "java/lang/invoke/CallSite",
                    "java/lang/invoke/MethodType",
                    "java/lang/Object");
    static final String MINE = "porter/j/";
    final Path runtime;
    final Map<String, Optional<Shape>> teavm = new HashMap<>(), real = new HashMap<>();
    final Set<String> pulled;
    final Map<String, Boolean> gone = new HashMap<>();
    final TreeSet<String> stubbed = new TreeSet<>();
    final Map<String, String> calls = new LinkedHashMap<>();

    Jdk(Path runtime, Path list) throws IOException {
        this.runtime = runtime;
        pulled = new HashSet<>(Files.readAllLines(list));
        live = this;
    }

    static byte[] bytes(String res) {
        try (InputStream in = Jdk.class.getClassLoader().getResourceAsStream(res + ".class")) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static byte[] system(String c) {
        try (InputStream in = ClassLoader.getSystemResourceAsStream(c + ".class")) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String plain(String n) {
        return n.replace("org/threeten/bp", "java/time")
                .replace("org/teavm/classlib/java", "java")
                .replaceAll("/T([A-Z][A-Za-z0-9]*)", "/$1")
                .replace("$T", "$");
    }

    static Shape shape(byte[] b, boolean names) {
        return shape(b, names, false);
    }

    static Shape shape(byte[] b, boolean names, boolean all) {
        Shape s = new Shape();
        new ClassReader(b)
                .accept(
                        new ClassVisitor(Opcodes.ASM9) {
                            public void visit(
                                    int v, int a, String n, String g, String sup, String[] itf) {
                                s.access = a;
                                s.sup = sup == null ? null : names ? plain(sup) : sup;
                                s.itf = Arrays.stream(itf).map(i -> names ? plain(i) : i).toList();
                            }

                            public MethodVisitor visitMethod(
                                    int a, String n, String d, String g, String[] e) {
                                String p = d.substring(0, d.indexOf(')') + 1),
                                        q = names ? plain(p) : p;
                                if (all || (a & Opcodes.ACC_PRIVATE) == 0) s.has.add(n + q);
                                return !names
                                        ? null
                                        : new MethodVisitor(Opcodes.ASM9) {
                                            public AnnotationVisitor visitAnnotation(
                                                    String t, boolean v) {
                                                return !t.endsWith("/Rename;")
                                                        ? null
                                                        : new AnnotationVisitor(Opcodes.ASM9) {
                                                            public void visit(String k, Object v) {
                                                                s.has.add(v + q);
                                                            }
                                                        };
                                            }
                                        };
                            }

                            public FieldVisitor visitField(
                                    int a, String n, String d, String g, Object v) {
                                if (all || (a & Opcodes.ACC_PRIVATE) == 0) s.has.add("#" + n);
                                return null;
                            }
                        },
                        ClassReader.SKIP_CODE);
        return s;
    }

    Shape teavm(String c) {
        return teavm.computeIfAbsent(
                        c,
                        x -> {
                            int i = x.lastIndexOf('/');
                            String dir = x.substring(0, i + 1), s = x.substring(i + 1);
                            String[] names =
                                    x.startsWith("java/time/")
                                            ? new String[] {"org/threeten/bp" + x.substring(9)}
                                            : new String[] {
                                                "org/teavm/classlib/"
                                                        + dir
                                                        + "T"
                                                        + s.replace("$", "$T"),
                                                "org/teavm/classlib/" + dir + "T" + s
                                            };
                            for (String n : names) {
                                byte[] b = bytes(n);
                                if (b != null) return Optional.of(shape(b, true));
                            }
                            return Optional.empty();
                        })
                .orElse(null);
    }

    static boolean jdk(String c) {
        return c.startsWith("java/")
                || (c.startsWith("javax/")
                                || c.startsWith("jdk/")
                                || c.startsWith("sun/")
                                || c.startsWith("com/sun/") && !c.startsWith("com/sun/jna")
                                || c.startsWith("org/w3c/dom")
                                || c.startsWith("org/xml/sax"))
                        && ClassLoader.getSystemResource(c + ".class") != null;
    }

    boolean missing(String c) {
        if (COMPILER.contains(c) || !jdk(c)) return false;
        return gone.computeIfAbsent(
                c,
                x ->
                        Files.exists(runtime.resolve(MINE + x + ".class"))
                                || pulled.contains(
                                        x.contains("$") ? x.substring(0, x.indexOf('$')) : x)
                                || teavm(x) == null);
    }

    String name(String c) {
        return missing(c) ? MINE + c : c;
    }

    boolean has(String c, String key) {
        Deque<String> q = new ArrayDeque<>(List.of(c, "java/lang/Object"));
        Set<String> seen = new HashSet<>();
        while (!q.isEmpty()) {
            String x = q.poll();
            Shape s = seen.add(x) ? teavm(x) : null;
            if (s == null) continue;
            if (s.has.contains(key) && (!key.startsWith("<") || x.equals(c))) return true;
            if (s.sup != null) q.add(s.sup);
            q.addAll(s.itf);
        }
        return false;
    }

    boolean exists(String c, String key) {
        Deque<String> q = new ArrayDeque<>(List.of(c, "java/lang/Object"));
        Set<String> seen = new HashSet<>();
        while (!q.isEmpty()) {
            String x = q.poll();
            Shape s =
                    seen.add(x)
                            ? real.computeIfAbsent(
                                            x,
                                            k -> {
                                                byte[] b = system(k);
                                                return b == null
                                                        ? Optional.empty()
                                                        : Optional.of(shape(b, false));
                                            })
                                    .orElse(null)
                            : null;
            if (s == null) continue;
            if (s.has.contains(key)) return true;
            if (s.sup != null) q.add(s.sup);
            q.addAll(s.itf);
        }
        return false;
    }

    boolean memberMissing(String owner, String name, String desc) {
        if (!jdk(owner) || missing(owner) || COMPILER.contains(owner)) return false;
        String key = name + desc.substring(0, desc.indexOf(')') + 1);
        return !has(owner, key) && exists(owner, key);
    }

    static String old(String n) {
        if (n.startsWith(MINE)) return n.substring(MINE.length());
        for (String[] p : Port.PACKAGES)
            if (n.startsWith(p[1])) return p[0] + n.substring(p[1].length());
        return n.startsWith("porter/net/") ? "java/net/" + n.substring(11) : n;
    }

    static void nothing(MethodVisitor m, Type r) {
        switch (r.getSort()) {
            case Type.VOID:
                m.visitInsn(Opcodes.RETURN);
                break;
            case Type.LONG:
                m.visitInsn(Opcodes.LCONST_0);
                m.visitInsn(Opcodes.LRETURN);
                break;
            case Type.FLOAT:
                m.visitInsn(Opcodes.FCONST_0);
                m.visitInsn(Opcodes.FRETURN);
                break;
            case Type.DOUBLE:
                m.visitInsn(Opcodes.DCONST_0);
                m.visitInsn(Opcodes.DRETURN);
                break;
            case Type.OBJECT:
            case Type.ARRAY:
                m.visitInsn(Opcodes.ACONST_NULL);
                m.visitInsn(Opcodes.ARETURN);
                break;
            default:
                m.visitInsn(Opcodes.ICONST_0);
                m.visitInsn(Opcodes.IRETURN);
        }
    }

    static void hit(MethodVisitor m, String what) {
        m.visitLdcInsn(what);
        m.visitMethodInsn(
                Opcodes.INVOKESTATIC, "porter/Rt", "stub", "(Ljava/lang/String;)V", false);
    }

    static java.util.function.Function<String, byte[]> parents = n -> null;
    static Jdk live;

    static String root(String s) {
        while (s != null && (s.startsWith("porter/") || s.startsWith("org/lwjgl/"))) {
            byte[] b = parents.apply(s);
            s = b == null ? null : new ClassReader(b).getSuperName();
        }
        return s;
    }

    static byte[] stub(byte[] in, byte[] mine) {
        Shape have = mine == null ? new Shape() : shape(mine, false, true);
        for (String s = have.sup;
                s != null && (s.startsWith("porter/") || s.startsWith("org/lwjgl/")); ) {
            byte[] b = parents.apply(s);
            if (b == null) break;
            Shape up = shape(b, false);
            up.has.stream().filter(k -> !k.startsWith("<")).forEach(have.has::add);
            s = up.sup;
        }
        Set<String> met = new HashSet<>();
        if (mine != null && live != null)
            for (String s = root(have.sup);
                    s != null && !s.equals("java/lang/Object") && met.add(s); ) {
                Shape up = live.teavm(s);
                if (up == null) break;
                up.has.stream().filter(k -> !k.startsWith("<")).forEach(have.has::add);
                s = up.sup;
            }
        ClassReader r = new ClassReader(in);
        String cn = r.getClassName(),
                sup = mine == null ? r.getSuperName() : new ClassReader(mine).getSuperName();
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        if (mine != null) {
            ClassReader o = new ClassReader(mine);
            o.accept(
                    new ClassVisitor(Opcodes.ASM9, w) {
                        public void visitEnd() {}
                    },
                    0);
        }
        boolean[] ctor = new boolean[1];
        r.accept(
                new ClassVisitor(Opcodes.ASM9) {
                    boolean itf;
                    List<String> consts = new ArrayList<>();

                    public void visit(int v, int a, String n, String g, String s, String[] i) {
                        itf = (a & Opcodes.ACC_INTERFACE) != 0;
                        if (mine == null)
                            w.visit(
                                    Math.min(v & 0xffff, 52),
                                    a & ~(Opcodes.ACC_FINAL | Opcodes.ACC_RECORD),
                                    n,
                                    null,
                                    s,
                                    i);
                    }

                    public FieldVisitor visitField(int a, String n, String d, String g, Object v) {
                        if ((a & Opcodes.ACC_PRIVATE) == 0 && !have.has.contains("#" + n)) {
                            boolean en = (a & Opcodes.ACC_ENUM) != 0;
                            if (en && mine == null) consts.add(n);
                            w.visitField(
                                            itf
                                                    ? a
                                                    : a & ~Opcodes.ACC_FINAL
                                                            | (v != null ? Opcodes.ACC_FINAL : 0),
                                            n,
                                            d,
                                            null,
                                            v)
                                    .visitEnd();
                        }
                        return null;
                    }

                    public MethodVisitor visitMethod(
                            int a, String n, String d, String g, String[] e) {
                        if (!itf
                                && (a & Opcodes.ACC_ABSTRACT) == 0
                                && (n + d)
                                        .matches(
                                                "equals\\(Ljava/lang/Object;\\)Z|hashCode\\(\\)I|toString\\(\\)Ljava/lang/String;"))
                            return null;
                        if (n.equals("<clinit>")
                                || have.has.contains(n + d.substring(0, d.indexOf(')') + 1)))
                            return null;
                        if ((a & Opcodes.ACC_PRIVATE) != 0
                                && !(n.equals("<init>") && !consts.isEmpty())) return null;
                        boolean en = !consts.isEmpty();
                        if (en && (n.equals("values") || n.equals("valueOf") || n.equals("<init>")))
                            return null;
                        if (mine != null
                                && (a & Opcodes.ACC_ABSTRACT) != 0
                                && (new ClassReader(mine).getAccess() & Opcodes.ACC_ABSTRACT) == 0)
                            a &= ~Opcodes.ACC_ABSTRACT;
                        MethodVisitor m =
                                w.visitMethod(
                                        a
                                                & ~(Opcodes.ACC_NATIVE
                                                        | Opcodes.ACC_SYNCHRONIZED
                                                        | Opcodes.ACC_FINAL),
                                        n,
                                        d,
                                        null,
                                        e);
                        if ((a & Opcodes.ACC_ABSTRACT) != 0) {
                            m.visitEnd();
                            return null;
                        }
                        m.visitCode();
                        if (n.equals("<init>")) superInit(m, sup, d);
                        hit(m, old(cn).replace('/', '.') + "." + n);
                        nothing(m, Type.getReturnType(d));
                        m.visitMaxs(0, 0);
                        m.visitEnd();
                        return null;
                    }

                    public void visitEnd() {
                        if (!consts.isEmpty()) enums(w, cn, consts);
                    }
                },
                ClassReader.SKIP_CODE);
        w.visitEnd();
        return w.toByteArray();
    }

    static void superInit(MethodVisitor m, String sup, String d) {
        m.visitVarInsn(Opcodes.ALOAD, 0);
        byte[] b = system(old(sup));
        String best = null;
        if (b != null)
            for (String k : shape(b, false).has)
                if (k.startsWith("<init>") && (best == null || k.length() < best.length()))
                    best = k;
        if (best == null || sup.equals("java/lang/Object")) best = "<init>()";
        String sd = best.substring(6) + "V";
        for (Type t : Type.getArgumentTypes(sd)) {
            switch (t.getSort()) {
                case Type.LONG:
                    m.visitInsn(Opcodes.LCONST_0);
                    break;
                case Type.FLOAT:
                    m.visitInsn(Opcodes.FCONST_0);
                    break;
                case Type.DOUBLE:
                    m.visitInsn(Opcodes.DCONST_0);
                    break;
                case Type.OBJECT:
                case Type.ARRAY:
                    m.visitInsn(Opcodes.ACONST_NULL);
                    break;
                default:
                    m.visitInsn(Opcodes.ICONST_0);
            }
        }
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, sup, "<init>", sd, false);
    }

    static void enums(ClassWriter w, String c, List<String> names) {
        String self = "L" + c + ";", arr = "[" + self;
        w.visitField(Opcodes.ACC_STATIC, "$all", arr, null, null).visitEnd();
        MethodVisitor i = w.visitMethod(0, "<init>", "(Ljava/lang/String;I)V", null, null);
        i.visitCode();
        i.visitVarInsn(Opcodes.ALOAD, 0);
        i.visitVarInsn(Opcodes.ALOAD, 1);
        i.visitVarInsn(Opcodes.ILOAD, 2);
        i.visitMethodInsn(
                Opcodes.INVOKESPECIAL, "java/lang/Enum", "<init>", "(Ljava/lang/String;I)V", false);
        i.visitInsn(Opcodes.RETURN);
        i.visitMaxs(0, 0);
        i.visitEnd();
        MethodVisitor s = w.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        s.visitCode();
        s.visitIntInsn(Opcodes.SIPUSH, names.size());
        s.visitTypeInsn(Opcodes.ANEWARRAY, c);
        for (int k = 0; k < names.size(); k++) {
            s.visitInsn(Opcodes.DUP);
            s.visitIntInsn(Opcodes.SIPUSH, k);
            s.visitTypeInsn(Opcodes.NEW, c);
            s.visitInsn(Opcodes.DUP);
            s.visitLdcInsn(names.get(k));
            s.visitIntInsn(Opcodes.SIPUSH, k);
            s.visitMethodInsn(Opcodes.INVOKESPECIAL, c, "<init>", "(Ljava/lang/String;I)V", false);
            s.visitInsn(Opcodes.DUP);
            s.visitFieldInsn(Opcodes.PUTSTATIC, c, names.get(k), self);
            s.visitInsn(Opcodes.AASTORE);
        }
        s.visitFieldInsn(Opcodes.PUTSTATIC, c, "$all", arr);
        s.visitInsn(Opcodes.RETURN);
        s.visitMaxs(0, 0);
        s.visitEnd();
        MethodVisitor v =
                w.visitMethod(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "values", "()" + arr, null, null);
        v.visitCode();
        v.visitFieldInsn(Opcodes.GETSTATIC, c, "$all", arr);
        v.visitMethodInsn(Opcodes.INVOKEVIRTUAL, arr, "clone", "()Ljava/lang/Object;", false);
        v.visitTypeInsn(Opcodes.CHECKCAST, arr);
        v.visitInsn(Opcodes.ARETURN);
        v.visitMaxs(0, 0);
        v.visitEnd();
        MethodVisitor o =
                w.visitMethod(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "valueOf",
                        "(Ljava/lang/String;)" + self,
                        null,
                        null);
        o.visitCode();
        o.visitLdcInsn(Type.getObjectType(c));
        o.visitVarInsn(Opcodes.ALOAD, 0);
        o.visitMethodInsn(
                Opcodes.INVOKESTATIC,
                "java/lang/Enum",
                "valueOf",
                "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;",
                false);
        o.visitTypeInsn(Opcodes.CHECKCAST, c);
        o.visitInsn(Opcodes.ARETURN);
        o.visitMaxs(0, 0);
        o.visitEnd();
    }

    byte[] redirects() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "porter/Missing", null, "java/lang/Object", null);
        calls.forEach(
                (k, n) -> {
                    int i = k.indexOf('|');
                    String d = k.substring(i + 1), what = k.substring(0, i);
                    MethodVisitor m =
                            w.visitMethod(
                                    Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, n, d, null, null);
                    m.visitCode();
                    hit(m, what);
                    nothing(m, Type.getReturnType(d));
                    m.visitMaxs(0, 0);
                    m.visitEnd();
                });
        w.visitEnd();
        return w.toByteArray();
    }

    String redirect(String what, String desc) {
        return calls.computeIfAbsent(what + "|" + desc, k -> "m" + calls.size());
    }
}
