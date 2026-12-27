package porter;

import porter.j.java.nio.channels.FileChannel;
import porter.net.URL;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Type;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Rt {
    public static final class Exit extends Error {}

    public static String[] oldArgs(String name) {
        return new String[] {name, "-"};
    }

    public static String[] newArgs(String name, String known) {
        String[] all = {
            "--username",
            name,
            "--version",
            prop("porter.version"),
            "--gameDir",
            "/home/.minecraft",
            "--assetsDir",
            "/home/.minecraft/assets",
            "--accessToken",
            "0",
            "--session",
            "-",
            "--uuid",
            "00000000000000000000000000000000",
            "--userProperties",
            "{}",
            "--userType",
            "legacy",
            "--assetIndex",
            assetIndex()
        };
        List<String> l = new ArrayList<>();
        for (int i = 0; i < all.length; i += 2) {
            if (!known.contains(" " + all[i].substring(2) + " ")) continue;
            l.add(all[i]);
            l.add(all[i + 1]);
        }
        return l.toArray(new String[0]);
    }

    private static String assetIndex() {
        String[] l = JS.list("/home/.minecraft/assets/indexes");
        return l == null || l.length == 0 ? "legacy" : l[0].replace(".json", "");
    }

    private static String path(Class<?> c, String p) {
        return p.startsWith("/") ? p.substring(1) : p;
    }

    public static InputStream open(String p) {
        byte[] b = JS.asset(p);
        return b == null ? null : new ByteArrayInputStream(b);
    }

    public static InputStream resourceStream(Class<?> c, String p) {
        return open(path(c, p));
    }

    public static URL resource(Class<?> c, String p) {
        String s = path(c, p);
        return JS.assetSize(s) < 0 && JS.kind("/jar/" + s) != 1 ? null : new URL("asset", s);
    }

    public static URL loaderResource(ClassLoader c, String p) {
        return resource(null, p);
    }

    public static URL url(URI u) {
        return new URL("file", u.getPath());
    }

    public static String prop(String k) {
        return prop(k, null);
    }

    private static final Map<String, String> PROPS = new HashMap<>();

    public static String prop(String k, String d) {
        if (PROPS.containsKey(k)) return PROPS.get(k);
        if (k.equals("os.version") || k.equals("porter.version")) return JS.version();
        if (k.equals("file.separator")) return "/";
        if (k.equals("java.io.tmpdir")) return "/tmp";
        if (k.equals("user.dir")) return "/home/.minecraft";
        if (k.equals("os.name")) return "Linux";
        if (k.equals("os.arch")) return "web";
        if (k.equals("java.version")) return "1.8.0_51";
        if (k.equals("java.specification.version")) return "1.8";
        if (k.equals("java.class.version")) return "52.0";
        if (k.startsWith("java.vm.")) return k.equals("java.vm.version") ? "1" : "TeaVM";
        if (k.equals("java.home") || k.equals("java.class.path") || k.equals("java.library.path"))
            return "/";
        if (k.equals("java.vendor.url")) return "";
        if (k.equals("sun.arch.data.model")) return "32";
        if (k.equals("user.name")) return "player";
        if (k.equals("user.language")) return "en";
        if (k.equals("user.country")) return "US";
        if (k.equals("file.encoding")) return "UTF-8";
        if (k.equals("path.separator")) return ":";
        if (k.equals("io.netty.leakDetectionLevel") || k.equals("io.netty.leakDetection.level"))
            return "disabled";
        if (k.equals("java.vendor")) return "TeaVM";
        if (k.equals("user.home")) return "/home";
        if (k.equals("io.netty.noUnsafe") || k.equals("log4j2.disable.jmx")) return "true";
        if (k.equals("org.apache.logging.log4j.simplelog.level")
                || k.equals("org.apache.logging.log4j.simplelog.StatusLogger.level")) return "INFO";
        if (k.equals("line.separator")) return "\n";
        return d;
    }

    public static String env(String k) {
        return null;
    }

    public static void exit(int c) {
        throw new Exit();
    }

    public static InputStream loaderStream(ClassLoader c, String p) {
        return open(p.startsWith("/") ? p.substring(1) : p);
    }

    public static byte[] bytes(String s, String n) throws java.io.UnsupportedEncodingException {
        return s.getBytes(charset(n));
    }

    public static Charset charset(String n) {
        String s = n.toUpperCase().replace('_', '-');
        if (s.equals("UTF8")) s = "UTF-8";
        if (s.equals("ISO8859-1") || s.equals("LATIN1")) s = "ISO-8859-1";
        if (s.equals("ASCII")) s = "US-ASCII";
        return Charset.forName(s);
    }

    private static String replace(Matcher m, String in, String r, boolean all) {
        StringBuilder b = new StringBuilder();
        int at = 0;
        m.reset();
        while (m.find()) {
            b.append(in, at, m.start());
            for (int i = 0; i < r.length(); i++) {
                char c = r.charAt(i);
                if (c == '\\' && i + 1 < r.length()) b.append(r.charAt(++i));
                else if (c == '$'
                        && i + 1 < r.length()
                        && r.charAt(i + 1) >= '0'
                        && r.charAt(i + 1) <= '9') {
                    int g = r.charAt(++i) - '0';
                    while (i + 1 < r.length()
                            && r.charAt(i + 1) >= '0'
                            && r.charAt(i + 1) <= '9'
                            && g * 10 + r.charAt(i + 1) - '0' <= m.groupCount())
                        g = g * 10 + r.charAt(++i) - '0';
                    String s = m.group(g);
                    if (s != null) b.append(s);
                } else b.append(c);
            }
            at = m.end();
            if (!all) break;
        }
        return at == 0 && b.length() == 0 ? in : b.append(in, at, in.length()).toString();
    }

    private static String text(Matcher m) {
        StringBuffer b = new StringBuffer();
        m.reset();
        m.appendTail(b);
        return b.toString();
    }

    public static String replaceAll(String s, String p, String r) {
        return replace(Pattern.compile(p).matcher(s), s, r, true);
    }

    public static String replaceFirst(String s, String p, String r) {
        return replace(Pattern.compile(p).matcher(s), s, r, false);
    }

    public static String replaceAll(Matcher m, String r) {
        return replace(m, text(m), r, true);
    }

    public static String replaceFirst(Matcher m, String r) {
        return replace(m, text(m), r, false);
    }

    public static Type genericSuperclass(Class<?> c) {
        return Generics.sup(c);
    }

    public static Type[] genericInterfaces(Class<?> c) {
        return Generics.itf(c);
    }

    public static String latin(byte[] b, int hi, int from, int n) {
        char[] c = new char[n];
        for (int i = 0; i < n; i++) c[i] = (char) (b[from + i] & 255 | hi << 8);
        return new String(c);
    }

    public static Object create(Class<?> c) throws InstantiationException, IllegalAccessException {
        for (Constructor<?> k : c.getDeclaredConstructors()) {
            if (k.getParameterCount() != 0) continue;
            try {
                k.setAccessible(true);
                return k.newInstance();
            } catch (InvocationTargetException e) {
                throw Rt.<RuntimeException>sneak(e.getCause());
            }
        }
        throw new InstantiationException(c.getName());
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> T sneak(Throwable t) throws T {
        throw (T) t;
    }

    public static Path path(String a, String... b) {
        return Paths.get(a, b);
    }

    public static Path path(URI u) {
        return Paths.get(u.getPath());
    }

    public static java.lang.ref.Reference<?> queueRemove(java.lang.ref.ReferenceQueue<?> q)
            throws InterruptedException {
        return queueRemove(q, 0);
    }

    public static java.lang.ref.Reference<?> queueRemove(java.lang.ref.ReferenceQueue<?> q, long ms)
            throws InterruptedException {
        for (long end = System.currentTimeMillis() + ms; ; ) {
            java.lang.ref.Reference<?> r = q.poll();
            if (r != null || ms > 0 && System.currentTimeMillis() >= end) return r;
            sleep(500);
        }
    }

    public static Path toPath(File f) {
        return Paths.get(f.getPath());
    }

    public static java.nio.channels.SeekableByteChannel byteChannel(Path p, OpenOption... o)
            throws IOException {
        return FileChannel.open(p, o);
    }

    public static java.nio.channels.SeekableByteChannel byteChannel(
            Path p, Set<? extends OpenOption> o, FileAttribute<?>... a) throws IOException {
        return FileChannel.open(p, o);
    }

    public static Object newArray(Class<?> c, int... n) {
        return newArray(c, 0, n);
    }

    public static Object newArray(Class<?> c, int n) {
        return Array.newInstance(c, n);
    }

    private static Object newArray(Class<?> c, int at, int[] n) {
        Class<?> k = c;
        for (int i = at + 1; i < n.length; i++) k = Array.newInstance(k, 0).getClass();
        Object a = Array.newInstance(k, n[at]);
        if (at + 1 < n.length)
            for (int i = 0; i < n[at]; i++) Array.set(a, i, newArray(c, at + 1, n));
        return a;
    }

    public static Class<?> loadClass(ClassLoader l, String s) throws ClassNotFoundException {
        return Class.forName(s);
    }

    public static Enumeration<URL> resources(ClassLoader c, String p) {
        URL u = resource(null, "/" + (p.startsWith("/") ? p.substring(1) : p));
        return u == null
                ? Collections.emptyEnumeration()
                : Collections.enumeration(Collections.singletonList(u));
    }

    public static Object[] getSigners(Class<?> c) {
        return new Object[0];
    }

    public static Map<Thread, StackTraceElement[]> getAllStackTraces() {
        return new HashMap<>();
    }

    public static Process exec(Runtime r, String s) throws IOException {
        throw new IOException("There are no programs to run in a browser: " + s);
    }

    public static Process exec(Runtime r, String[] s) throws IOException {
        return exec(r, String.join(" ", s));
    }

    public static void halt(Runtime r, int c) {
        throw new Exit();
    }

    public static URI uri(URL u) {
        return URI.create((u.kind.equals("asset") ? "file:///jar/" : "file://") + u.path);
    }

    public static String setProp(String k, String v) {
        return PROPS.put(k, v);
    }

    public static void load(String s) {
        throw new UnsatisfiedLinkError(s);
    }

    public static void absent(String s) {
        throw new NoClassDefFoundError(s);
    }

    private static final Set<String> STUBS = new HashSet<>();

    public static void stub(String s) {
        if (STUBS.add(s)) System.out.println("STUB HIT: " + s);
    }

    private static final class Task {
        final int id;
        final Thread t;
        boolean interrupted, permit, alive = true;

        Task(int id, Thread t) {
            this.id = id;
            this.t = t;
        }
    }

    private static final Map<Thread, Task> TASKS = new IdentityHashMap<>();
    private static final Map<Integer, Task> BY_ID = new HashMap<>();
    private static final Task FIRST = new Task(0, new Thread("main"));
    private static final Map<Object, List<Task>> WAITING = new IdentityHashMap<>();
    private static Task now = FIRST;
    private static int nextThread;

    private static Task task(Thread t) {
        return t == FIRST.t ? FIRST : TASKS.get(t);
    }

    public static void start(Thread t) {
        Task k = new Task(++nextThread, t);
        TASKS.put(t, k);
        BY_ID.put(k.id, k);
        JS.thread(k.id);
    }

    static void run(int id) {
        Task k = BY_ID.get(id), was = now;
        now = k;
        try {
            k.t.run();
        } catch (Exit e) {
            System.out.println("stopped");
        } catch (Throwable e) {
            System.out.println("thread " + k.t.getName() + " died");
            e.printStackTrace();
        }
        k.alive = false;
        TASKS.remove(k.t);
        BY_ID.remove(id);
        now = was;
        wake(k.t);
    }

    public static Thread currentThread() {
        return now.t;
    }

    public static boolean isAlive(Thread t) {
        Task k = task(t);
        return k != null && k.alive;
    }

    public static void frame() {
        Task me = now;
        JS.frame();
        now = me;
    }

    public static void park(long ms) {
        Task me = now;
        if (!me.permit && !me.interrupted) {
            JS.park(me.id, ms);
            now = me;
        }
        me.permit = false;
    }

    public static void unpark(Thread t) {
        Task k = task(t);
        if (k == null) return;
        k.permit = true;
        JS.unpark(k.id);
    }

    public static void sleep(long ms) throws InterruptedException {
        Task me = now;
        long end = System.currentTimeMillis() + ms;
        do {
            if (me.interrupted) {
                me.interrupted = false;
                throw new InterruptedException();
            }
            JS.sleep(Math.min(250, Math.max(0, end - System.currentTimeMillis())));
            now = me;
        } while (System.currentTimeMillis() < end);
    }

    public static void netWait(long ms) {
        Task me = now;
        JS.netWatch(me.id);
        JS.park(me.id, ms);
        now = me;
    }

    public static String[] split(String s, String p) {
        return split(s, p, 0);
    }

    public static String[] split(String s, String p, int n) {
        return p.equals(":") && (s.startsWith("ws://") || s.startsWith("wss://"))
                ? new String[] {s}
                : s.split(p, n);
    }

    public static Object mark() {
        return now;
    }

    public static void back(Object t) {
        now = (Task) t;
    }

    private static long breath;

    public static void breathe() {
        if (System.currentTimeMillis() - breath < 6) return;
        Task me = now;
        JS.sleep(0);
        now = me;
        breath = System.currentTimeMillis();
    }

    public static void skip(long ms) {}

    public static void join(Thread t) throws InterruptedException {
        while (isAlive(t)) sleep(5);
    }

    public static void join(Thread t, long ms) throws InterruptedException {
        long end = System.currentTimeMillis() + ms;
        while (isAlive(t) && System.currentTimeMillis() < end) sleep(5);
    }

    public static void await(Object o) throws InterruptedException {
        await(o, 0);
    }

    public static void await(Object o, long ms, int ns) throws InterruptedException {
        await(o, ns > 0 ? ms + 1 : ms);
    }

    public static java.util.concurrent.CompletableFuture<Void> skipWarmup(
            Runnable r, java.util.concurrent.Executor e) {
        return java.util.concurrent.CompletableFuture.completedFuture(null);
    }

    public static void skipWarmup(java.util.concurrent.Executor e, Runnable r) {}

    public static FileChannel channel(java.io.FileInputStream in) {
        return (FileChannel) (Object) new porter.j.java.nio.channels.StreamChannel(in);
    }

    public static Path makeDirs(Path p, FileAttribute<?>... a) throws IOException {
        File f = new File(p.toString());
        if (!f.isDirectory() && !f.mkdirs())
            throw new java.nio.file.FileAlreadyExistsException(p.toString());
        return p;
    }

    @SuppressWarnings("unchecked")
    public static <T> Constructor<T> constructor(Class<T> c, Class<?>... p)
            throws NoSuchMethodException {
        for (Constructor<?> k : c.getDeclaredConstructors())
            if (java.util.Arrays.equals(k.getParameterTypes(), p)) return (Constructor<T>) k;
        throw new NoSuchMethodException(c.getName());
    }

    public static Object copy(Object o) {
        if (o instanceof java.util.BitSet) return ((java.util.BitSet) o).clone();
        if (o instanceof Object[]) return ((Object[]) o).clone();
        if (o instanceof int[]) return ((int[]) o).clone();
        if (o instanceof byte[]) return ((byte[]) o).clone();
        if (o instanceof long[]) return ((long[]) o).clone();
        if (o instanceof float[]) return ((float[]) o).clone();
        if (o instanceof double[]) return ((double[]) o).clone();
        if (o instanceof char[]) return ((char[]) o).clone();
        if (o instanceof short[]) return ((short[]) o).clone();
        if (o instanceof boolean[]) return ((boolean[]) o).clone();
        if (o instanceof java.util.ArrayList) return ((java.util.ArrayList<?>) o).clone();
        if (o instanceof java.util.HashMap) return ((java.util.HashMap<?, ?>) o).clone();
        if (o instanceof java.util.HashSet) return ((java.util.HashSet<?>) o).clone();
        if (o instanceof Cloneable)
            throw new UnsupportedOperationException("clone " + o.getClass().getName());
        return null;
    }

    public static java.util.Date dateFrom(java.time.Instant i) {
        return new java.util.Date(i.toEpochMilli());
    }

    public static boolean anonymous(Class<?> c) {
        String n = c.getName();
        int i = n.lastIndexOf('$') + 1;
        return i > 0 && i < n.length() && Character.isDigit(n.charAt(i));
    }

    public static void timedJoin(java.util.concurrent.TimeUnit u, Thread t, long n)
            throws InterruptedException {
        join(t, Math.max(1, u.toMillis(n)));
    }

    public static void timedWait(java.util.concurrent.TimeUnit u, Object o, long n)
            throws InterruptedException {
        await(o, Math.max(1, u.toMillis(n)));
    }

    public static void sleep(java.util.concurrent.TimeUnit u, long n) throws InterruptedException {
        sleep(u.toMillis(n));
    }

    public static void await(Object o, long ms) throws InterruptedException {
        Task me = now;
        List<Task> l = WAITING.computeIfAbsent(o, k -> new ArrayList<>());
        l.add(me);
        long end = System.currentTimeMillis() + ms;
        while (l.contains(me) && !me.interrupted) {
            long left = end - System.currentTimeMillis();
            if (ms > 0 && left <= 0) break;
            park(ms > 0 ? left : 0);
        }
        l.remove(me);
        if (l.isEmpty()) WAITING.remove(o);
        if (me.interrupted) {
            me.interrupted = false;
            throw new InterruptedException();
        }
    }

    public static void wake(Object o) {
        List<Task> l = WAITING.remove(o);
        if (l == null) return;
        List<Task> all = new ArrayList<>(l);
        l.clear();
        for (Task t : all) {
            t.permit = true;
            JS.unpark(t.id);
        }
    }

    public static void interrupt(Thread t) {
        Task k = task(t);
        if (k == null) return;
        k.interrupted = true;
        JS.unpark(k.id);
    }

    public static boolean interrupted() {
        boolean b = now.interrupted;
        now.interrupted = false;
        return b;
    }

    public static boolean isInterrupted(Thread t) {
        Task k = task(t);
        return k != null && k.interrupted;
    }

    public static void setDaemon(Thread t, boolean b) {}

    public static boolean isDaemon(Thread t) {
        return false;
    }

    public static boolean holdsLock(Object o) {
        return true;
    }

    public static ThreadGroup getThreadGroup(Thread t) {
        return null;
    }

    public static Thread.State getState(Thread t) {
        return null;
    }

    public static void setUncaughtExceptionHandler(Thread t, Thread.UncaughtExceptionHandler h) {}

    public static void setDefaultUncaughtExceptionHandler(Thread.UncaughtExceptionHandler h) {}

    public static void addShutdownHook(Runtime r, Thread t) {}

    public static void stop(Thread t) {
        interrupt(t);
    }

    public static void yield() {
        Task me = now;
        JS.sleep(0);
        now = me;
    }

    public static void dumpStack() {}

    public static long maxMemory(Runtime r) {
        return 1L << 30;
    }

    public static long totalMemory(Runtime r) {
        return 512L << 20;
    }

    public static long freeMemory(Runtime r) {
        return 256L << 20;
    }
}
