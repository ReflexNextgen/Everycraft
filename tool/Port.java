import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
import org.teavm.diagnostics.DefaultProblemTextConsumer;
import org.teavm.diagnostics.Problem;
import org.teavm.tooling.*;
import org.teavm.vm.TeaVMOptimizationLevel;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import java.util.zip.*;

public class Port {
    static final String[][] PACKAGES = {
        {"java/awt/", "porter/awt/"},
        {"java/applet/", "porter/applet/"},
        {"javax/imageio/", "porter/imageio/"},
        {"javax/xml/parsers/", "porter/xml/"},
        {"org/w3c/dom/", "porter/xml/"}
    };
    static final Set<String> NET =
            Set.of(
                    "URL",
                    "URLConnection",
                    "HttpURLConnection",
                    "URLStreamHandler",
                    "Socket",
                    "SocketAddress",
                    "InetSocketAddress",
                    "InetAddress",
                    "SocketException",
                    "ConnectException",
                    "UnknownHostException");
    static final Map<String, String> CALLS = new HashMap<>();
    static final Set<String> HOLLOW = Set.of("io/netty/util/ResourceLeakDetector.addExclusions");
    static final List<String> SKIP_LIBS =
            List.of(
                    "log4j-core",
                    "httpclient",
                    "httpcore",
                    "commons-logging",
                    "commons-compress",
                    "jinput",
                    "jutils",
                    "launchwrapper",
                    "asm-all",
                    "codecjorbis",
                    "codecwav",
                    "libraryjavasound",
                    "librarylwjglopenal",
                    "soundsystem");
    static final List<String> MAINS =
            List.of(
                    "net/minecraft/client/main/Main",
                    "net/minecraft/client/Minecraft",
                    "com/mojang/minecraft/Minecraft",
                    "com/mojang/minecraft/RubyDung",
                    "com/mojang/rubydung/RubyDung");

    static {
        CALLS.put("java/lang/Class.getResource", "resource");
        CALLS.put("java/lang/Class.getResourceAsStream", "resourceStream");
        CALLS.put("java/lang/ClassLoader.getResource", "loaderResource");
        CALLS.put("java/lang/ClassLoader.getResourceAsStream", "loaderStream");
        CALLS.put("java/nio/charset/Charset.forName", "charset");
        CALLS.put("java/lang/String.split", "split");
        CALLS.put("java/io/File.toPath", "toPath");
        CALLS.put("java/nio/file/Paths.get", "path");
        CALLS.put("java/nio/file/Path.of", "path");
        CALLS.put("java/lang/ref/ReferenceQueue.remove", "queueRemove");
        CALLS.put("java/util/concurrent/TimeUnit.sleep", "sleep");
        CALLS.put("java/util/Date.from", "dateFrom");
        CALLS.put("org/apache/commons/lang3/ObjectUtils.clone", "copy");
        CALLS.put("java/lang/Class.getConstructor", "constructor");
        CALLS.put("java/lang/Class.getDeclaredConstructor", "constructor");
        CALLS.put("java/nio/file/Files.createDirectories", "makeDirs");
        CALLS.put("java/io/FileInputStream.getChannel", "channel");
        CALLS.put("java/lang/Class.isAnonymousClass", "anonymous");
        CALLS.put("java/util/concurrent/TimeUnit.timedJoin", "timedJoin");
        CALLS.put("java/util/concurrent/TimeUnit.timedWait", "timedWait");
        CALLS.put("java/lang/Class.newInstance", "create");
        CALLS.put("java/lang/Class.getGenericSuperclass", "genericSuperclass");
        CALLS.put("java/lang/Class.getGenericInterfaces", "genericInterfaces");
        CALLS.put("java/lang/String.replaceAll", "replaceAll");
        CALLS.put("java/lang/String.replaceFirst", "replaceFirst");
        CALLS.put("java/util/regex/Matcher.replaceAll", "replaceAll");
        CALLS.put("java/util/regex/Matcher.replaceFirst", "replaceFirst");
        CALLS.put("java/nio/file/Files.newByteChannel", "byteChannel");
        CALLS.put("java/lang/reflect/Array.newInstance", "newArray");
        CALLS.put("java/lang/ClassLoader.loadClass", "loadClass");
        CALLS.put("java/lang/ClassLoader.getResources", "resources");
        CALLS.put("java/lang/Class.getSigners", "getSigners");
        CALLS.put("java/lang/Thread.getAllStackTraces", "getAllStackTraces");
        CALLS.put("java/lang/Runtime.exec", "exec");
        CALLS.put("java/lang/Runtime.halt", "halt");
        CALLS.put("java/net/URI.toURL", "url");
        CALLS.put("java/net/URL.toURI", "uri");
        CALLS.put("java/lang/System.getProperty", "prop");
        CALLS.put("java/lang/System.setProperty", "setProp");
        CALLS.put("java/lang/System.getenv", "env");
        CALLS.put("java/lang/System.exit", "exit");
        CALLS.put("java/lang/System.load", "load");
        CALLS.put("java/lang/System.loadLibrary", "load");
        CALLS.put("java/lang/Object.wait", "await");
        CALLS.put("java/lang/Object.notify", "wake");
        CALLS.put("java/lang/Object.notifyAll", "wake");
        for (String m :
                List.of(
                        "stop",
                        "start",
                        "sleep",
                        "join",
                        "isAlive",
                        "interrupt",
                        "currentThread",
                        "setDaemon",
                        "isDaemon",
                        "interrupted",
                        "isInterrupted",
                        "getThreadGroup",
                        "getState",
                        "setUncaughtExceptionHandler",
                        "setDefaultUncaughtExceptionHandler",
                        "holdsLock")) CALLS.put("java/lang/Thread." + m, m);
        CALLS.put("java/lang/Thread.yield", "yield");
        CALLS.put("java/lang/Thread.dumpStack", "dumpStack");
        for (String m : List.of("maxMemory", "totalMemory", "freeMemory"))
            CALLS.put("java/lang/Runtime." + m, m);
        CALLS.put("java/lang/Runtime.addShutdownHook", "addShutdownHook");
    }

    final Path root, work, classes, runtime;
    final Jdk jdk;
    final Map<String, byte[]> game = new TreeMap<>(),
            assets = new TreeMap<>(),
            shims = new TreeMap<>();
    final Map<String, String> inits = new HashMap<>();
    final Set<String> reflected = new TreeSet<>(), threads = new HashSet<>();
    final Deque<String> todo = new ArrayDeque<>();
    final Set<String> seen = new HashSet<>();
    final Map<String, Set<String>> absent = new TreeMap<>();
    final Remapper names;

    Port(Path root, String version) throws IOException {
        this.root = root;
        work = root.resolve("work/" + version);
        classes = work.resolve("classes");
        runtime = root.resolve("out/runtime");
        jdk = new Jdk(runtime, root.resolve("tool/jdk.txt"));
        names =
                new Remapper(Opcodes.ASM9) {
                    public String map(String n) {
                        if (n.equals("org/teavm/classlib/java/nio/TNative")
                                || n.equals("java/nio/Native")) return "java/nio/Native";
                        for (String[] p : PACKAGES) {
                            if (!n.startsWith(p[0])) continue;
                            String to = p[1] + n.substring(p[0].length());
                            if (Files.exists(runtime.resolve(to + ".class"))) return to;
                        }
                        if (n.startsWith("java/net/") && NET.contains(n.substring(9)))
                            return "porter/net/" + n.substring(9);
                        if (n.equals("java/io/RandomAccessFile"))
                            return "porter/io/RandomAccessFile";
                        if (!jdk.missing(n)) return n;
                        if (seen.add(n)) todo.add(n);
                        return Jdk.MINE + n;
                    }
                };
    }

    Map<String, String> broken(byte[] in) {
        Map<String, String> bad = new HashMap<>();
        if (!absent.isEmpty())
            new ClassReader(in)
                    .accept(
                            new ClassVisitor(Opcodes.ASM9) {
                                public MethodVisitor visitMethod(
                                        int acc, String n, String d, String s, String[] e) {
                                    return new MethodVisitor(Opcodes.ASM9) {
                                        void see(String o) {
                                            if (absent.containsKey(o)) bad.put(n + d, o);
                                        }

                                        public void visitMethodInsn(
                                                int op, String o, String n, String d, boolean itf) {
                                            see(o);
                                        }

                                        public void visitFieldInsn(
                                                int op, String o, String n, String d) {
                                            see(o);
                                        }

                                        public void visitTypeInsn(int op, String t) {
                                            see(t);
                                        }

                                        public void visitLdcInsn(Object v) {
                                            if (v instanceof Type
                                                    && ((Type) v).getSort() == Type.OBJECT)
                                                see(((Type) v).getInternalName());
                                        }
                                    };
                                }
                            },
                            ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return bad;
    }

    final Map<String, Set<String>> fields = new HashMap<>();

    String owner(String c, String key) {
        byte[] b = game.get(c);
        if (b == null) return null;
        Set<String> f =
                fields.computeIfAbsent(
                        c,
                        k -> {
                            Set<String> r = new HashSet<>();
                            new ClassReader(b)
                                    .accept(
                                            new ClassVisitor(Opcodes.ASM9) {
                                                public FieldVisitor visitField(
                                                        int a,
                                                        String n,
                                                        String d,
                                                        String s,
                                                        Object v) {
                                                    r.add(n + d);
                                                    return null;
                                                }
                                            },
                                            ClassReader.SKIP_CODE);
                            return r;
                        });
        if (f.contains(key)) return c;
        ClassReader r = new ClassReader(b);
        for (String i : r.getInterfaces()) {
            String o = owner(i, key);
            if (o != null) return o;
        }
        return r.getSuperName() == null ? null : owner(r.getSuperName(), key);
    }

    static byte[] tidy(byte[] in) {
        org.objectweb.asm.tree.ClassNode c = new org.objectweb.asm.tree.ClassNode();
        new ClassReader(in).accept(c, ClassReader.SKIP_DEBUG);
        boolean hit = false;
        for (org.objectweb.asm.tree.MethodNode m : c.methods)
            for (org.objectweb.asm.tree.AbstractInsnNode i = m.instructions.getFirst(), n;
                    i != null;
                    i = n) {
                n = i.getNext();
                if (!(i instanceof org.objectweb.asm.tree.MethodInsnNode)
                        || n == null
                        || n.getOpcode() != Opcodes.POP) continue;
                org.objectweb.asm.tree.MethodInsnNode k = (org.objectweb.asm.tree.MethodInsnNode) i;
                if (!k.name.equals("getClass")
                        || !k.desc.equals("()Ljava/lang/Class;")
                        || k.getOpcode() != Opcodes.INVOKEVIRTUAL) continue;
                m.instructions.remove(i);
                hit = true;
            }
        if (!hit) return in;
        ClassWriter w = new ClassWriter(0);
        c.accept(w);
        return w.toByteArray();
    }

    byte[] rewrite(byte[] raw) {
        byte[] in = tidy(raw);
        boolean limiter = limitsFps(in);
        Map<String, String> bad = broken(in);
        ClassWriter w = new ClassWriter(0);
        ClassVisitor calls =
                new ClassVisitor(Opcodes.ASM9, new ClassRemapper(w, names)) {
                    String self;

                    public void visit(int v, int a, String n, String s, String sup, String[] itf) {
                        self = n;
                        super.visit(v, a, n, s, sup, itf);
                    }

                    public void visitEnd() {
                        if (inits.containsKey(self)) {
                            MethodVisitor m =
                                    super.visitMethod(
                                            Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                                            "porter$init",
                                            "()V",
                                            null,
                                            null);
                            m.visitCode();
                            m.visitInsn(Opcodes.RETURN);
                            m.visitMaxs(0, 0);
                            m.visitEnd();
                        }
                        super.visitEnd();
                    }

                    public MethodVisitor visitMethod(
                            int acc, String n, String d, String s, String[] e) {
                        if (d.equals("()Ljava/lang/invoke/MethodHandle;")
                                || HOLLOW.contains(self + "." + n)) {
                            MethodVisitor m = super.visitMethod(acc, n, d, s, e);
                            m.visitCode();
                            Jdk.nothing(m, Type.getReturnType(d));
                            m.visitMaxs(2, 16);
                            m.visitEnd();
                            return null;
                        }
                        String gone = bad.get(n + d);
                        if ((acc & Opcodes.ACC_NATIVE) != 0 || gone != null) {
                            MethodVisitor m =
                                    super.visitMethod(
                                            acc & ~(Opcodes.ACC_NATIVE | Opcodes.ACC_SYNCHRONIZED),
                                            n,
                                            d,
                                            s,
                                            e);
                            m.visitCode();
                            if (gone == null) Jdk.hit(m, self.replace('/', '.') + "." + n);
                            else {
                                m.visitLdcInsn(gone.replace('/', '.'));
                                m.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        "porter/Rt",
                                        "absent",
                                        "(Ljava/lang/String;)V",
                                        false);
                            }
                            Jdk.nothing(m, Type.getReturnType(d));
                            int size = (acc & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
                            for (Type t : Type.getArgumentTypes(d)) size += t.getSize();
                            m.visitMaxs(2, size);
                            m.visitEnd();
                            return null;
                        }
                        String first = n.equals("<clinit>") ? inits.getOrDefault(self, "") : "";
                        return new MethodVisitor(
                                Opcodes.ASM9,
                                super.visitMethod(acc & ~Opcodes.ACC_SYNCHRONIZED, n, d, s, e)) {
                            public void visitCode() {
                                super.visitCode();
                                if (!first.isEmpty())
                                    super.visitMethodInsn(
                                            Opcodes.INVOKESTATIC,
                                            first,
                                            "porter$init",
                                            "()V",
                                            false);
                            }

                            public void visitMethodInsn(
                                    int op, String o, String n, String d, boolean itf) {
                                if (o.equals("org/apache/logging/log4j/LogManager")
                                        && d.startsWith("()")
                                        && (n.equals("getLogger")
                                                || n.equals("getFormatterLogger"))) {
                                    super.visitLdcInsn(self.replace('/', '.'));
                                    super.visitMethodInsn(
                                            op, o, n, "(Ljava/lang/String;)" + d.substring(2), itf);
                                    return;
                                }
                                if (threads.contains(o)
                                        && op != Opcodes.INVOKESPECIAL
                                        && CALLS.containsKey("java/lang/Thread." + n))
                                    o = "java/lang/Thread";
                                if (o.startsWith("java/lang/invoke/")) {
                                    Type[] t = Type.getArgumentTypes(d);
                                    for (int i = t.length - 1; i >= 0; i--)
                                        super.visitInsn(
                                                t[i].getSize() == 2 ? Opcodes.POP2 : Opcodes.POP);
                                    if (op == Opcodes.INVOKESTATIC) {
                                        super.visitInsn(Opcodes.ACONST_NULL);
                                        return;
                                    }
                                    super.visitInsn(Opcodes.POP);
                                    super.visitTypeInsn(
                                            Opcodes.NEW, "java/lang/NoSuchMethodException");
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitMethodInsn(
                                            Opcodes.INVOKESPECIAL,
                                            "java/lang/NoSuchMethodException",
                                            "<init>",
                                            "()V",
                                            false);
                                    super.visitInsn(Opcodes.ATHROW);
                                    return;
                                }
                                if (o.equals("java/lang/String")
                                        && n.equals("getBytes")
                                        && d.equals("(Ljava/lang/String;)[B")) {
                                    super.visitMethodInsn(
                                            Opcodes.INVOKESTATIC,
                                            "porter/Rt",
                                            "bytes",
                                            "(Ljava/lang/String;Ljava/lang/String;)[B",
                                            false);
                                    return;
                                }
                                if (o.equals("java/lang/String")
                                        && n.equals("<init>")
                                        && d.equals("([BIII)V")) {
                                    super.visitMethodInsn(
                                            Opcodes.INVOKESTATIC,
                                            "porter/Rt",
                                            "latin",
                                            "([BIII)Ljava/lang/String;",
                                            false);
                                    d = "(Ljava/lang/String;)V";
                                }
                                if (self.equals("com/mojang/datafixers/DataFixerBuilder")
                                        && (n.equals("runAsync")
                                                || o.equals("java/util/concurrent/Executor"))) {
                                    super.visitMethodInsn(
                                            Opcodes.INVOKESTATIC,
                                            "porter/Rt",
                                            "skipWarmup",
                                            n.equals("runAsync")
                                                    ? d
                                                    : "(Ljava/util/concurrent/Executor;Ljava/lang/Runnable;)V",
                                            false);
                                    return;
                                }
                                String to =
                                        CALLS.get(
                                                (d.equals("()V")
                                                                        || d.equals("(J)V")
                                                                        || d.equals("(JI)V"))
                                                                && (n.equals("wait")
                                                                        || n.startsWith("notify"))
                                                        ? "java/lang/Object." + n
                                                        : o + "." + n);
                                if (limiter && n.equals("sleep")) to = "skip";
                                boolean fixed = op == Opcodes.INVOKESTATIC;
                                if (to != null && op != Opcodes.INVOKESPECIAL) {
                                    String owner =
                                            n.equals("wait") || n.startsWith("notify")
                                                    ? "java/lang/Object"
                                                    : o;
                                    super.visitMethodInsn(
                                            Opcodes.INVOKESTATIC,
                                            "porter/Rt",
                                            to,
                                            fixed ? d : "(L" + owner + ";" + d.substring(1),
                                            false);
                                    return;
                                }
                                if (op != Opcodes.INVOKESPECIAL
                                        && !o.startsWith("[")
                                        && jdk.memberMissing(o, n, d)
                                        && names.map(o).equals(o)) {
                                    super.visitMethodInsn(
                                            Opcodes.INVOKESTATIC,
                                            "porter/Missing",
                                            jdk.redirect(
                                                    (o + "." + n).replace('/', '.'),
                                                    names.mapMethodDesc(
                                                            fixed
                                                                    ? d
                                                                    : "(L"
                                                                            + o
                                                                            + ";"
                                                                            + d.substring(1))),
                                            fixed ? d : "(L" + o + ";" + d.substring(1),
                                            false);
                                    return;
                                }
                                if (n.equals("<init>")
                                        && o.equals("java/lang/Thread")
                                        && d.startsWith("(Ljava/lang/ThreadGroup;")) {
                                    if (d.endsWith("J)V")) super.visitInsn(Opcodes.POP2);
                                    boolean two = d.contains("Runnable;Ljava/lang/String;");
                                    if (two) {
                                        super.visitInsn(Opcodes.DUP_X2);
                                        super.visitInsn(Opcodes.POP);
                                        super.visitInsn(Opcodes.SWAP);
                                        super.visitInsn(Opcodes.POP);
                                        super.visitInsn(Opcodes.SWAP);
                                    } else {
                                        super.visitInsn(Opcodes.SWAP);
                                        super.visitInsn(Opcodes.POP);
                                    }
                                    super.visitMethodInsn(
                                            op,
                                            o,
                                            n,
                                            d.replace("Ljava/lang/ThreadGroup;", "")
                                                    .replace("J)", ")"),
                                            itf);
                                    return;
                                }
                                super.visitMethodInsn(op, o, n, d, itf);
                            }

                            public void visitMaxs(int s, int l) {
                                super.visitMaxs(s + 2, l);
                            }

                            public void visitInvokeDynamicInsn(
                                    String n, String d, Handle b, Object... as) {
                                for (int i = 0; i < as.length; i++) {
                                    if (!(as[i] instanceof Handle)) continue;
                                    Handle h = (Handle) as[i];
                                    String to = CALLS.get(h.getOwner() + "." + h.getName());
                                    boolean fixed = h.getTag() == Opcodes.H_INVOKESTATIC;
                                    if (h.getTag() == Opcodes.H_NEWINVOKESPECIAL
                                            || h.getTag() < Opcodes.H_INVOKEVIRTUAL
                                            || to == null) continue;
                                    as[i] =
                                            new Handle(
                                                    Opcodes.H_INVOKESTATIC,
                                                    "porter/Rt",
                                                    to,
                                                    fixed
                                                            ? h.getDesc()
                                                            : "(L"
                                                                    + h.getOwner()
                                                                    + ";"
                                                                    + h.getDesc().substring(1),
                                                    false);
                                }
                                super.visitInvokeDynamicInsn(n, d, b, as);
                            }

                            public void visitInsn(int op) {
                                super.visitInsn(
                                        op == Opcodes.MONITORENTER || op == Opcodes.MONITOREXIT
                                                ? Opcodes.POP
                                                : op);
                            }

                            public void visitFieldInsn(int op, String o, String n, String d) {
                                String at = owner(o, n + d);
                                super.visitFieldInsn(op, at == null ? o : at, n, d);
                            }

                            public void visitLdcInsn(Object v) {
                                if (v instanceof Type) reflected.add(((Type) v).getClassName());
                                super.visitLdcInsn(v);
                            }
                        };
                    }
                };
        new ClassReader(in).accept(calls, ClassReader.SKIP_DEBUG);
        return w.toByteArray();
    }

    boolean unknown(String o) throws IOException {
        return !o.startsWith("[")
                && !o.startsWith("porter/")
                && !game.containsKey(o)
                && !shims.containsKey(o)
                && !Files.exists(runtime.resolve(o + ".class"))
                && !jdk.pulled.contains(o)
                && !(Jdk.jdk(o) || Jdk.COMPILER.contains(o))
                && jdk.teavm(o) == null
                && Jdk.bytes(o) == null;
    }

    void note(String o, String what) {
        try {
            if (unknown(o)) absent.computeIfAbsent(o, k -> new TreeSet<>()).add(what);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    void collect(byte[] in) {
        new ClassReader(in)
                .accept(
                        new ClassVisitor(Opcodes.ASM9) {
                            public void visit(
                                    int v, int a, String n, String s, String sup, String[] itf) {
                                if (sup != null) note(sup, "class");
                                for (String i : itf) note(i, "itf");
                            }

                            public MethodVisitor visitMethod(
                                    int acc, String n, String d, String s, String[] ex) {
                                if (ex != null) for (String e : ex) note(e, "error");
                                return new MethodVisitor(Opcodes.ASM9) {
                                    public void visitMethodInsn(
                                            int op, String o, String n, String d, boolean itf) {
                                        note(
                                                o,
                                                (op == Opcodes.INVOKESTATIC ? "s" : "v")
                                                        + n
                                                        + " "
                                                        + d);
                                        if (itf) note(o, "itf");
                                    }

                                    public void visitFieldInsn(
                                            int op, String o, String n, String d) {
                                        note(
                                                o,
                                                (op == Opcodes.GETSTATIC || op == Opcodes.PUTSTATIC
                                                                ? "S"
                                                                : "V")
                                                        + n
                                                        + " "
                                                        + d);
                                    }

                                    public void visitTypeInsn(int op, String t) {
                                        note(t, "class");
                                    }

                                    public void visitTryCatchBlock(
                                            Label a, Label b, Label h, String t) {
                                        if (t != null) note(t, "error");
                                    }

                                    public void visitLdcInsn(Object v) {
                                        if (v instanceof Type
                                                && ((Type) v).getSort() == Type.OBJECT)
                                            note(((Type) v).getInternalName(), "class");
                                    }
                                };
                            }
                        },
                        ClassReader.SKIP_DEBUG);
    }

    byte[] absent(String c, Set<String> what) {
        boolean itf = what.contains("itf");
        String sup = what.contains("error") ? "java/lang/RuntimeException" : "java/lang/Object";
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(
                Opcodes.V1_8,
                Opcodes.ACC_PUBLIC | (itf ? Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT : 0),
                c,
                null,
                sup,
                null);
        if (!itf && !what.contains("v<init> ()V")) ctor(w, c, sup, "()V");
        for (String s : what) {
            int i = s.indexOf(' ');
            if (i < 0) continue;
            String n = s.substring(1, i), d = s.substring(i + 1);
            char k = s.charAt(0);
            if (k == 'S' || k == 'V') {
                if (!itf)
                    w.visitField(
                                    Opcodes.ACC_PUBLIC | (k == 'S' ? Opcodes.ACC_STATIC : 0),
                                    n,
                                    d,
                                    null,
                                    null)
                            .visitEnd();
                continue;
            }
            if (n.equals("<init>")) {
                ctor(w, c, sup, d);
                continue;
            }
            boolean st = k == 's';
            MethodVisitor m =
                    w.visitMethod(
                            Opcodes.ACC_PUBLIC
                                    | (st ? Opcodes.ACC_STATIC : itf ? Opcodes.ACC_ABSTRACT : 0),
                            n,
                            d,
                            null,
                            null);
            if (st || !itf) {
                m.visitCode();
                m.visitLdcInsn(c.replace('/', '.'));
                m.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "porter/Rt",
                        "absent",
                        "(Ljava/lang/String;)V",
                        false);
                Jdk.nothing(m, Type.getReturnType(d));
                m.visitMaxs(0, 0);
            }
            m.visitEnd();
        }
        w.visitEnd();
        return w.toByteArray();
    }

    static void ctor(ClassWriter w, String c, String sup, String d) {
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", d, null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, sup, "<init>", "()V", false);
        m.visitLdcInsn(c.replace('/', '.'));
        m.visitMethodInsn(
                Opcodes.INVOKESTATIC, "porter/Rt", "absent", "(Ljava/lang/String;)V", false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
    }

    static boolean limitsFps(byte[] in) {
        boolean[] f = new boolean[2];
        ClassReader r = new ClassReader(in);
        if (Arrays.asList(r.getInterfaces()).contains("java/lang/Runnable")) return false;
        r.accept(
                new ClassVisitor(Opcodes.ASM9) {
                    public MethodVisitor visitMethod(
                            int acc, String n, String d, String s, String[] e) {
                        return new MethodVisitor(Opcodes.ASM9) {
                            public void visitMethodInsn(
                                    int op, String o, String n, String d, boolean itf) {
                                if (o.equals("org/lwjgl/opengl/Display") && n.equals("isActive"))
                                    f[0] = true;
                                if (o.equals("java/lang/Thread") && n.equals("sleep")) f[1] = true;
                            }
                        };
                    }
                },
                0);
        return f[0] && f[1];
    }

    static boolean hasMain(byte[] in) {
        return in != null && Jdk.shape(in, false).has.contains("main([Ljava/lang/String;)");
    }

    static String options(byte[] in) {
        StringBuilder b = new StringBuilder(" ");
        new ClassReader(in)
                .accept(
                        new ClassVisitor(Opcodes.ASM9) {
                            public MethodVisitor visitMethod(
                                    int acc, String n, String d, String s, String[] e) {
                                return new MethodVisitor(Opcodes.ASM9) {
                                    public void visitLdcInsn(Object v) {
                                        if (v instanceof String && ((String) v).matches("\\w+"))
                                            b.append(v).append(' ');
                                    }
                                };
                            }
                        },
                        0);
        return b.toString();
    }

    byte[] launcher() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "porter/Launch", null, "java/lang/Object", null);
        MethodVisitor m =
                w.visitMethod(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "start",
                        "(Ljava/lang/String;)V",
                        null,
                        null);
        m.visitCode();
        String main = MAINS.stream().filter(n -> hasMain(game.get(n))).findFirst().orElse(null);
        if (main != null) {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            boolean fresh = main.endsWith("main/Main");
            if (fresh) m.visitLdcInsn(options(game.get(main)));
            m.visitMethodInsn(
                    Opcodes.INVOKESTATIC,
                    "porter/Rt",
                    fresh ? "newArgs" : "oldArgs",
                    fresh
                            ? "(Ljava/lang/String;Ljava/lang/String;)[Ljava/lang/String;"
                            : "(Ljava/lang/String;)[Ljava/lang/String;",
                    false);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, main, "main", "([Ljava/lang/String;)V", false);
        } else {
            String applet =
                    game.keySet().stream()
                            .filter(
                                    n ->
                                            n.contains("minecraft/")
                                                    && "java/applet/Applet"
                                                            .equals(
                                                                    new ClassReader(game.get(n))
                                                                            .getSuperName()))
                            .min(Comparator.comparing(String::length))
                            .orElseThrow();
            m.visitTypeInsn(Opcodes.NEW, applet);
            m.visitInsn(Opcodes.DUP);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, applet, "<init>", "()V", false);
            m.visitInsn(Opcodes.DUP);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "porter/applet/Applet", "init", "()V", false);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "porter/applet/Applet", "start", "()V", false);
        }
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    void write(String name, byte[] b) throws IOException {
        Path f = classes.resolve(name + ".class");
        Files.createDirectories(f.getParent());
        Files.write(f, b);
    }

    byte[] mine(String n) throws IOException {
        Path p = runtime.resolve(n + ".class");
        return Files.exists(p) ? Files.readAllBytes(p) : null;
    }

    void read(Path jar, Map<String, byte[]> to, boolean resources) throws IOException {
        try (ZipFile z = new ZipFile(jar.toFile())) {
            for (ZipEntry e : Collections.list(z.entries())) {
                String n = e.getName();
                if (e.isDirectory() || n.startsWith("META-INF/") || n.equals("module-info.class"))
                    continue;
                byte[] b = z.getInputStream(e).readAllBytes();
                if (n.endsWith(".class")) to.put(n.substring(0, n.length() - 6), b);
                else if (resources
                        && !n.matches(
                                ".*\\.(dll|so|a|dylib|jnilib|java|html)|com/sun/jna/.*|org/apache/commons/codec/language/.*|com/ibm/icu/.*\\.(res|brk|cfu|spp|dict)|com/ibm/icu/.*/coll/.*"))
                    assets.putIfAbsent(n, b);
            }
        }
    }

    static byte[] original(String n) {
        if (n.startsWith(Jdk.MINE)) return Jdk.system(n.substring(Jdk.MINE.length()));
        for (String[] p : PACKAGES) {
            byte[] b = n.startsWith(p[1]) ? Jdk.system(p[0] + n.substring(p[1].length())) : null;
            if (b != null) return b;
        }
        if (n.startsWith("porter/net/") && NET.contains(n.substring(11)))
            return Jdk.system("java/net/" + n.substring(11));
        if (n.equals("porter/io/RandomAccessFile")) return Jdk.system("java/io/RandomAccessFile");
        return null;
    }

    void prepare(Path jar, List<Path> libs) throws IOException {
        Jdk.parents =
                n -> {
                    try {
                        byte[] b = mine(n);
                        return b == null ? null : rename(b);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                };
        Files.createDirectories(classes);
        read(jar, game, true);
        for (Path l : libs) {
            String f = l.getFileName().toString();
            if (SKIP_LIBS.stream().anyMatch(f::startsWith)) continue;
            Map<String, byte[]> c = new HashMap<>();
            read(l, c, !f.startsWith("lwjgl") && !f.startsWith("twitch"));
            c.forEach((n, b) -> (f.startsWith("lwjgl") ? shims : game).putIfAbsent(n, b));
        }
        if (!shims.containsKey("org/lwjgl/glfw/GLFW"))
            try (Stream<Path> s = Files.list(root.resolve("lwjgl"))) {
                for (Path l : s.toList()) read(l, shims, false);
            }
        game.keySet()
                .removeIf(
                        n ->
                                n.startsWith("paulscode/")
                                        || n.startsWith("com/jcraft/")
                                        || n.startsWith("net/minecraft/isom/")
                                        || n.startsWith("org/lwjgl/"));
        shims.keySet().stream()
                .filter(n -> n.startsWith("org/lwjgl/util/vector/"))
                .forEach(n -> game.put(n, shims.get(n)));
        for (int k = -1; k != threads.size(); ) {
            k = threads.size();
            game.forEach(
                    (n, b) -> {
                        String s = new ClassReader(b).getSuperName();
                        if ("java/lang/Thread".equals(s) || threads.contains(s)) threads.add(n);
                    });
        }
        game.forEach(
                (n, b) -> {
                    new ClassReader(b)
                            .accept(
                                    new ClassVisitor(Opcodes.ASM9) {
                                        public MethodVisitor visitMethod(
                                                int acc, String m, String d, String s, String[] e) {
                                            if (m.equals("<clinit>")
                                                    && (new ClassReader(b).getAccess()
                                                                    & Opcodes.ACC_INTERFACE)
                                                            == 0) inits.put(n, "");
                                            return null;
                                        }
                                    },
                                    ClassReader.SKIP_CODE);
                });
        for (String n : List.copyOf(inits.keySet())) {
            String s = n;
            do s = game.containsKey(s) ? new ClassReader(game.get(s)).getSuperName() : null;
            while (s != null && !inits.containsKey(s));
            if (s != null) inits.put(n, s);
        }
        for (byte[] b : game.values()) collect(b);
        for (Map.Entry<String, byte[]> e : game.entrySet())
            if (mine(e.getKey()) == null) write(e.getKey(), rewrite(e.getValue()));
        for (Map.Entry<String, byte[]> e : shims.entrySet())
            if (!game.containsKey(e.getKey()))
                write(
                        e.getKey(),
                        rename(
                                Jdk.stub(
                                        rename(e.getValue()),
                                        mine(e.getKey()) == null
                                                ? null
                                                : rename(mine(e.getKey())))));
        try (Stream<Path> s = Files.walk(runtime)) {
            for (Path f : s.filter(x -> x.toString().endsWith(".class")).toList()) {
                String n = runtime.relativize(f).toString().replace('\\', '/');
                n = n.substring(0, n.length() - 6);
                if (shims.containsKey(n)) continue;
                byte[] b = Files.readAllBytes(f), from = original(n);
                if (n.startsWith("org/teavm/")) write(n, b);
                else
                    write(
                            n,
                            rename(
                                    from == null
                                                    || (new ClassReader(from).getAccess()
                                                                    & Opcodes.ACC_INTERFACE)
                                                            != 0
                                            ? b
                                            : Jdk.stub(rename(from), rename(b))));
            }
        }
        for (Map.Entry<String, Set<String>> e : absent.entrySet())
            write(e.getKey(), rename(absent(e.getKey(), e.getValue())));
        write("porter/Launch", launcher());
        write("porter/Sigs", signatures());
        while (!todo.isEmpty()) {
            String c = todo.poll();
            if (mine(Jdk.MINE + c) != null) continue;
            byte[] b = Jdk.system(c);
            if (b == null) continue;
            boolean real =
                    jdk.pulled.contains(c.contains("$") ? c.substring(0, c.indexOf('$')) : c);
            if (!real) jdk.stubbed.add(c);
            write(Jdk.MINE + c, real ? rewrite(b) : rename(Jdk.stub(rename(b), null)));
        }
        write("porter/Missing", jdk.redirects());
        reflected.addAll(
                List.of(
                        "java.io.File",
                        "java.lang.Integer",
                        "java.lang.String",
                        "java.lang.Boolean",
                        "java.lang.Long",
                        "java.lang.Double"));
        Files.write(classes.resolve("porter-reflect.txt"), reflected);
        List<String> report = new ArrayList<>();
        jdk.stubbed.forEach(c -> report.add("class " + c));
        jdk.calls.keySet().forEach(c -> report.add("call " + c));
        Files.write(work.resolve("stubs.txt"), report);
    }

    static final List<String> NAMED =
            List.of(
                    "org/apache/logging/log4j/message/ReusableMessageFactory",
                    "org/apache/logging/log4j/message/ParameterizedMessageFactory",
                    "org/apache/logging/log4j/message/DefaultFlowMessageFactory");
    static final List<String> COLLECTIONS =
            List.of(
                    "AbstractCollection",
                    "AbstractList",
                    "AbstractSequentialList",
                    "AbstractSet",
                    "AbstractQueue",
                    "AbstractMap",
                    "ArrayList",
                    "LinkedList",
                    "HashSet",
                    "LinkedHashSet",
                    "TreeSet",
                    "HashMap",
                    "LinkedHashMap",
                    "TreeMap",
                    "ArrayDeque",
                    "PriorityQueue",
                    "EnumMap",
                    "Collection",
                    "List",
                    "Set",
                    "SortedSet",
                    "NavigableSet",
                    "Queue",
                    "Deque",
                    "Map",
                    "SortedMap",
                    "NavigableMap",
                    "SequencedCollection",
                    "SequencedSet",
                    "SequencedMap",
                    "Vector",
                    "Hashtable",
                    "Properties");

    byte[] signatures() {
        Map<String, String> sigs = new TreeMap<>();
        Set<String> types = new TreeSet<>();
        for (String c : COLLECTIONS) {
            byte[] b = Jdk.bytes("org/teavm/classlib/java/util/T" + c);
            String g = b == null ? null : signature(b);
            if (g != null) sigs.put("java/util/" + c, Jdk.plain(g));
        }
        game.forEach(
                (n, b) -> {
                    ClassReader r = new ClassReader(b);
                    String sup = r.getSuperName();
                    if (sup == null) return;
                    boolean token =
                            sup.endsWith("/TypeToken")
                                    || sup.endsWith("/TypeCapture")
                                    || sup.endsWith("/TypeParameter")
                                    || sup.endsWith("/TypeReference")
                                    || sup.endsWith("/TypeLiteral");
                    if (!token && !sup.startsWith("io/netty/")) return;
                    String g = signature(b);
                    if (g != null) sigs.put(n, g);
                });
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(
                Opcodes.V1_8,
                Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL,
                "porter/Sigs",
                null,
                "java/lang/Object",
                null);
        w.visitField(Opcodes.ACC_STATIC, "sigs", "Ljava/util/HashMap;", null, null).visitEnd();
        w.visitField(Opcodes.ACC_STATIC, "types", "Ljava/util/HashMap;", null, null).visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        m.visitCode();
        for (String f : List.of("sigs", "types")) {
            m.visitTypeInsn(Opcodes.NEW, "java/util/HashMap");
            m.visitInsn(Opcodes.DUP);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/util/HashMap", "<init>", "()V", false);
            m.visitFieldInsn(Opcodes.PUTSTATIC, "porter/Sigs", f, "Ljava/util/HashMap;");
        }
        sigs.forEach(
                (n, g) -> {
                    org.objectweb.asm.signature.SignatureWriter o =
                            new org.objectweb.asm.signature.SignatureWriter();
                    new org.objectweb.asm.signature.SignatureReader(g)
                            .accept(
                                    new org.objectweb.asm.commons.SignatureRemapper(o, names) {
                                        String at;

                                        public void visitClassType(String c) {
                                            types.add(at = names.map(c) == null ? c : names.map(c));
                                            super.visitClassType(c);
                                        }

                                        public void visitInnerClassType(String c) {
                                            types.add(at += "$" + c);
                                            super.visitInnerClassType(c);
                                        }
                                    });
                    put(m, "sigs", names.map(n) == null ? n : names.map(n), o.toString());
                });
        for (String t : types) put(m, "types", t, Type.getObjectType(t));
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        for (String[] k :
                new String[][] {
                    {"get", "sigs", "java/lang/String"}, {"type", "types", "java/lang/Class"}
                }) {
            MethodVisitor g =
                    w.visitMethod(
                            Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                            k[0],
                            "(Ljava/lang/String;)L" + k[2] + ";",
                            null,
                            null);
            g.visitCode();
            g.visitFieldInsn(Opcodes.GETSTATIC, "porter/Sigs", k[1], "Ljava/util/HashMap;");
            g.visitVarInsn(Opcodes.ALOAD, 0);
            g.visitMethodInsn(
                    Opcodes.INVOKEVIRTUAL,
                    "java/util/HashMap",
                    "get",
                    "(Ljava/lang/Object;)Ljava/lang/Object;",
                    false);
            g.visitTypeInsn(Opcodes.CHECKCAST, k[2]);
            g.visitInsn(Opcodes.ARETURN);
            g.visitMaxs(0, 0);
            g.visitEnd();
        }
        MethodVisitor t =
                w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "touch", "()V", null, null);
        t.visitCode();
        for (String c : NAMED) {
            if (!game.containsKey(c)
                    || (new ClassReader(game.get(c)).getAccess()
                                    & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE))
                            != 0) continue;
            reflected.add(c.replace('/', '.'));
            t.visitLdcInsn(Type.getObjectType(c));
            t.visitMethodInsn(
                    Opcodes.INVOKESTATIC,
                    "porter/Rt",
                    "create",
                    "(Ljava/lang/Class;)Ljava/lang/Object;",
                    false);
            t.visitInsn(Opcodes.POP);
        }
        t.visitInsn(Opcodes.RETURN);
        t.visitMaxs(0, 0);
        t.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    static String signature(byte[] b) {
        String[] r = new String[1];
        new ClassReader(b)
                .accept(
                        new ClassVisitor(Opcodes.ASM9) {
                            public void visit(
                                    int v, int a, String n, String g, String sup, String[] itf) {
                                r[0] = g;
                            }
                        },
                        ClassReader.SKIP_CODE);
        return r[0];
    }

    static void put(MethodVisitor m, String f, String k, Object v) {
        m.visitFieldInsn(Opcodes.GETSTATIC, "porter/Sigs", f, "Ljava/util/HashMap;");
        m.visitLdcInsn(k.replace('/', '.'));
        m.visitLdcInsn(v);
        m.visitMethodInsn(
                Opcodes.INVOKEVIRTUAL,
                "java/util/HashMap",
                "put",
                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                false);
        m.visitInsn(Opcodes.POP);
    }

    byte[] rename(byte[] b) {
        ClassWriter w = new ClassWriter(0);
        new ClassReader(b).accept(new ClassRemapper(w, names), ClassReader.SKIP_DEBUG);
        return w.toByteArray();
    }

    boolean compile(Path js) throws Exception {
        List<File> cp = new ArrayList<>(List.of(classes.toFile(), runtime.toFile()));
        try (Stream<Path> s = Files.list(root.resolve("lib"))) {
            s.sorted().forEach(p -> cp.add(p.toFile()));
        }
        java.net.URL[] urls = new java.net.URL[cp.size()];
        for (int i = 0; i < urls.length; i++) urls[i] = cp.get(i).toURI().toURL();
        TeaVMTool t = new TeaVMTool();
        t.setClassLoader(new java.net.URLClassLoader(urls, Port.class.getClassLoader()));
        t.setClassPath(cp);
        t.setMainClass("porter.Main");
        t.setTargetDirectory(js.toFile());
        t.setTargetFileName("game.wasm");
        t.setTargetType(TeaVMTargetType.WEBASSEMBLY_GC);
        t.setOptimizationLevel(TeaVMOptimizationLevel.ADVANCED);
        t.setObfuscated(!Boolean.getBoolean("names"));
        t.setStrict(true);
        t.setMinDirectBuffersSize(32 << 20);
        t.setAsyncEnabled(false);
        if (Boolean.getBoolean("debug")) t.setDebugInformationGenerated(true);
        t.generate();
        for (Problem p : t.getProblemProvider().getProblems()) {
            DefaultProblemTextConsumer c = new DefaultProblemTextConsumer();
            p.render(c);
            System.out.println(
                    p.getSeverity()
                            + " "
                            + c.getText()
                            + " @ "
                            + (p.getLocation() == null ? "" : p.getLocation().getMethod()));
        }
        return t.getProblemProvider().getSevereProblems().isEmpty();
    }

    static void clean(Path p) throws IOException {
        if (!Files.exists(p)) return;
        try (Stream<Path> s = Files.walk(p)) {
            for (Path f : s.sorted(Comparator.reverseOrder()).toList()) Files.delete(f);
        }
    }

    static void put(DataOutputStream o, String k, byte[] v) throws IOException {
        byte[] n = k.getBytes(StandardCharsets.UTF_8);
        o.writeInt(n.length);
        o.writeInt(v.length);
        o.write(n);
        o.write(v);
    }

    static OutputStream gzip(OutputStream to) throws IOException {
        return new java.util.zip.GZIPOutputStream(to, 1 << 16) {
            {
                def.setLevel(9);
            }
        };
    }

    static String text(byte[] b) {
        StringBuilder s = new StringBuilder(b.length / 7 * 8 + 16);
        int hold = 0, bits = 0;
        for (byte x : b) {
            hold = hold << 8 | x & 255;
            for (bits += 8; bits >= 7; ) s.append(letter(hold >> (bits -= 7) & 127));
            hold &= (1 << bits) - 1;
        }
        if (bits > 0) s.append(letter(hold << 7 - bits & 127));
        return s.toString();
    }

    static char letter(int v) {
        return (char) (v == 0 || v == 13 || v == 60 ? v + 128 : v);
    }

    Path pack(String version, Path js) throws IOException {
        ByteArrayOutputStream packed = new ByteArrayOutputStream();
        try (DataOutputStream o = new DataOutputStream(gzip(packed))) {
            o.writeInt(assets.size());
            for (Map.Entry<String, byte[]> e : assets.entrySet()) put(o, e.getKey(), e.getValue());
        }
        ByteArrayOutputStream wasm = new ByteArrayOutputStream();
        try (OutputStream o = gzip(wasm)) {
            o.write(Files.readAllBytes(js.resolve("game.wasm")));
        }
        Path web = root.resolve("web");
        String loader;
        try (InputStream in =
                TeaVMTool.class.getResourceAsStream(
                        "/org/teavm/backend/wasm/wasm-gc-runtime.min.js")) {
            loader = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Files.createDirectories(root.resolve("build"));
        Path html = root.resolve("build/" + version + ".html");
        try (Writer w = Files.newBufferedWriter(html)) {
            String page = Files.readString(web.resolve("page.html")).replace("%VERSION%", version);
            int cut = page.indexOf("%SCRIPTS%");
            w.write(page.substring(0, cut));
            for (String s :
                    List.of(
                            Files.readString(web.resolve("gl.js")),
                            Files.readString(web.resolve("net.js")),
                            Files.readString(web.resolve("rt.js")),
                            loader))
                w.write("<script>\n" + s.replace("</script", "<\\/script") + "\n</script>\n");
            w.write(
                    "<script type=\"text/plain\" id=\"pack\">"
                            + text(packed.toByteArray())
                            + "</script>\n");
            w.write(
                    "<script type=\"text/plain\" id=\"wasm\">"
                            + text(wasm.toByteArray())
                            + "</script>\n");
            w.write("<script>\nRT.start('" + version + "');\n</script>\n");
            w.write(page.substring(cut + 9));
        }
        return html;
    }

    public static void main(String[] a) throws Exception {
        Path root = Path.of(a[0]);
        String version = a[1];
        Port p = new Port(root, version);
        clean(p.work);
        Path js = p.work.resolve("js");
        Files.createDirectories(js);
        for (String l : Files.readAllLines(Path.of(a[3]))) {
            String[] f = l.split("\t");
            p.assets.put(f[0], Files.readAllBytes(Path.of(f[1])));
        }
        List<Path> libs = new ArrayList<>();
        for (int i = 4; i < a.length; i++) libs.add(Path.of(a[i]));
        long start = System.nanoTime();
        p.prepare(Path.of(a[2]), libs);
        boolean ok = p.compile(js);
        System.out.printf(
                "%s %s in %ds%n",
                version, ok ? "compiled" : "failed", (System.nanoTime() - start) / 1000000000L);
        if (ok) {
            Path html = p.pack(version, js);
            System.out.println(html + " " + Files.size(html) / 1024 + " KB");
        }
        System.exit(ok ? 0 : 1);
    }
}
