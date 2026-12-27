import java.io.*;
import java.lang.management.ManagementFactory;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.*;

import javax.tools.*;

public class Build {
    static final String MANIFEST =
            "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
    static final String CENTRAL = "https://repo1.maven.org/maven2/";
    static final String TEAVM = "0.17.1", ASM = "9.10.1", LWJGL = "2.9.4-nightly-20150209";
    static final List<String> LIBS =
            new ArrayList<>(
                    List.of(
                            "com.carrotsearch:hppc:0.10.0",
                            "joda-time:joda-time:2.12.2",
                            "com.jcraft:jzlib:1.1.3",
                            "org.mozilla:rhino:1.9.1",
                            "commons-cli:commons-cli:1.11.0"));
    static final HttpClient HTTP =
            HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
    static final Path ROOT = Path.of("").toAbsolutePath();
    static final Map<String, String> APRIL_FOOLS = new LinkedHashMap<>();
    static final long BIG_HEAP = 5600;

    static {
        for (String s :
                "classlib core extension-apis extension-spi extension-spi-util interop jso jso-apis jso-impl metaprogramming-api metaprogramming-impl platform tooling"
                        .split(" ")) LIBS.add("org.teavm:teavm-" + s + ":" + TEAVM);
        for (String s : "asm asm-analysis asm-commons asm-tree asm-util hppc rhino".split(" "))
            LIBS.add("org.teavm:teavm-relocated-libs-" + s + ":" + TEAVM);
        for (String s : "asm asm-analysis asm-commons asm-tree asm-util".split(" "))
            LIBS.add("org.ow2.asm:" + s + ":" + ASM);
    }

    static {
        APRIL_FOOLS.put("2.0-red", "8da6087efaed9e2397d76e74dd558337cc47538f");
        APRIL_FOOLS.put("2.0-blue", "a9add3b4aca10f190fec4dd460ccb4f0f9115d5f");
        APRIL_FOOLS.put("2.0-purple", "ab9e35004d8dfa8f87419876cd9e0c0df9d2d949");
    }

    static Map<String, Object> info(String v, String url) throws Exception {
        Map<String, Object> info = json(url);
        if (APRIL_FOOLS.containsKey(v))
            info.put(
                    "downloads",
                    Map.of(
                            "client",
                            Map.of(
                                    "url",
                                    ROOT.resolve("extra/" + v + ".jar").toUri().toString(),
                                    "sha1",
                                    APRIL_FOOLS.get(v))));
        return info;
    }

    static byte[] get(String url) throws Exception {
        if (url.startsWith("file:")) return Files.readAllBytes(Path.of(URI.create(url)));
        for (int i = 0; ; i++) {
            try {
                HttpResponse<byte[]> r =
                        HTTP.send(
                                HttpRequest.newBuilder(URI.create(url)).build(),
                                HttpResponse.BodyHandlers.ofByteArray());
                if (r.statusCode() != 200) throw new IOException(r.statusCode() + " " + url);
                return r.body();
            } catch (IOException e) {
                if (i == 3) throw e;
                Thread.sleep(1000);
            }
        }
    }

    static String text(String url) throws Exception {
        return new String(get(url), StandardCharsets.UTF_8);
    }

    static void fetch(String url, Path to, String sha1) throws Exception {
        if (Files.exists(to)) return;
        byte[] b = get(url);
        if (sha1 != null) {
            String h = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(b));
            if (!h.equals(sha1)) throw new IOException("bad checksum " + url);
        }
        Files.createDirectories(to.getParent());
        Path tmp =
                to.resolveSibling(
                        to.getFileName() + "." + Thread.currentThread().getId() + ".part");
        Files.write(tmp, b);
        Files.move(tmp, to, StandardCopyOption.REPLACE_EXISTING);
    }

    static class Json {
        final String s;
        int i;

        Json(String s) {
            this.s = s;
        }

        char next() {
            while (Character.isWhitespace(s.charAt(i))) i++;
            return s.charAt(i);
        }

        Object value() {
            char c = next();
            if (c == '{') {
                Map<String, Object> m = new LinkedHashMap<>();
                for (i++; next() != '}'; ) {
                    if (s.charAt(i) == ',') i++;
                    String k = (String) value();
                    next();
                    i++;
                    m.put(k, value());
                }
                i++;
                return m;
            }
            if (c == '[') {
                List<Object> l = new ArrayList<>();
                for (i++; next() != ']'; ) {
                    if (s.charAt(i) == ',') i++;
                    l.add(value());
                }
                i++;
                return l;
            }
            if (c == '"') {
                StringBuilder b = new StringBuilder();
                for (i++; (c = s.charAt(i++)) != '"'; ) {
                    if (c != '\\') {
                        b.append(c);
                        continue;
                    }
                    c = s.charAt(i++);
                    if (c == 'u') {
                        b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        i += 4;
                    } else b.append(c == 'n' ? '\n' : c == 't' ? '\t' : c == 'r' ? '\r' : c);
                }
                return b.toString();
            }
            int from = i;
            while (i < s.length() && ",]} \r\n\t".indexOf(s.charAt(i)) < 0) i++;
            return s.substring(from, i);
        }
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> map(Object o) {
        return o == null ? Map.of() : (Map<String, Object>) o;
    }

    @SuppressWarnings("unchecked")
    static List<Object> list(Object o) {
        return o == null ? List.of() : (List<Object>) o;
    }

    static Map<String, Object> json(String url) throws Exception {
        return map(new Json(text(url)).value());
    }

    static void fetch(Map<String, Object> file, Path to) throws Exception {
        fetch((String) file.get("url"), to, (String) file.get("sha1"));
    }

    static void compile(Path src, String cp, Path out) throws Exception {
        Files.createDirectories(out);
        List<String> args =
                new ArrayList<>(List.of("-nowarn", "-proc:none", "-cp", cp, "-d", out.toString()));
        try (Stream<Path> s = Files.walk(src)) {
            s.filter(f -> f.toString().endsWith(".java")).forEach(f -> args.add(f.toString()));
        }
        if (ToolProvider.getSystemJavaCompiler().run(null, null, null, args.toArray(new String[0]))
                != 0) throw new IOException("compile failed: " + src);
    }

    static final long RAM =
            ((com.sun.management.OperatingSystemMXBean)
                                    ManagementFactory.getOperatingSystemMXBean())
                            .getTotalMemorySize()
                    >> 20;
    static final long USABLE_RAM = Math.max(RAM - 1200, 2400);
    static final int CORES = Runtime.getRuntime().availableProcessors();

    static long heap(boolean big) {
        return !big ? 2000 : Math.min(USABLE_RAM - 400, BIG_HEAP);
    }

    static int java(long heap, Path log, String... args) throws Exception {
        String cp =
                ROOT.resolve("out")
                        + File.pathSeparator
                        + ROOT.resolve("lib")
                        + File.separator
                        + "*";
        List<String> c =
                new ArrayList<>(
                        List.of(
                                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                                "-Xmx" + heap + "m",
                                "-XX:+UseParallelGC",
                                "-cp",
                                cp));
        c.addAll(List.of(args));
        ProcessBuilder b = new ProcessBuilder(c).directory(ROOT.toFile());
        if (log == null) b.inheritIO();
        else b.redirectErrorStream(true).redirectOutput(log.toFile());
        Process p = b.start();
        if (p.waitFor(60, TimeUnit.MINUTES)) return p.exitValue();
        p.destroyForcibly().waitFor();
        if (log != null) Files.writeString(log, "\ntook too long\n", StandardOpenOption.APPEND);
        return 124;
    }

    static boolean allowed(Map<String, Object> lib) {
        List<Object> rules = list(lib.get("rules"));
        boolean ok = rules.isEmpty();
        for (Object r : rules) {
            Object os = map(map(r).get("os")).get("name");
            if (os == null || os.equals("linux")) ok = map(r).get("action").equals("allow");
        }
        return ok;
    }

    static List<String> libraries(Map<String, Object> info) throws Exception {
        Set<String> all = new LinkedHashSet<>();
        for (Object l : list(info.get("libraries"))) {
            Map<String, Object> file = map(map(map(l).get("downloads")).get("artifact"));
            if (file.isEmpty() || !allowed(map(l))) continue;
            Path to = ROOT.resolve("jars/libs/" + file.get("path"));
            fetch(file, to);
            all.add(to.toString());
        }
        return new ArrayList<>(all);
    }

    static String sounds = "";

    static boolean wanted(String k, long size) {
        if (sounds.equals("nosound") && k.endsWith(".ogg")) return false;
        if (!sounds.equals("full") && k.matches(".*sounds?/ambient/(nether|underwater)/.*"))
            return false;
        if (k.contains("music")
                || k.contains("records/")
                || k.contains("streaming/")
                || k.contains("lang/")
                || k.startsWith("realms/")
                || k.endsWith(".icns")
                || k.endsWith(".zip")) return false;
        return size < 400000 || k.contains("textures/");
    }

    static Path assets(String version, Map<String, Object> info) throws Exception {
        Map<String, Object> index = map(info.get("assetIndex"));
        String id = (String) index.get("id");
        boolean old = id.equals("pre-1.6"), flat = id.equals("legacy");
        Map<String, Object> keep = new TreeMap<>(), size = new HashMap<>();
        map(json((String) index.get("url")).get("objects"))
                .forEach(
                        (k, v) -> {
                            if (wanted(k, Long.parseLong((String) map(v).get("size")))
                                    && (!old || k.matches("(new)?sound3?/.*")))
                                keep.put(k, map(v).get("hash"));
                            size.put(k, map(v).get("size"));
                        });
        new HashSet<>(keep.values())
                .parallelStream()
                        .forEach(
                                o -> {
                                    String h = (String) o;
                                    try {
                                        fetch(
                                                "https://resources.download.minecraft.net/"
                                                        + h.substring(0, 2)
                                                        + "/"
                                                        + h,
                                                ROOT.resolve(
                                                        "assets/" + h.substring(0, 2) + "/" + h),
                                                h);
                                    } catch (Exception x) {
                                        throw new RuntimeException(x);
                                    }
                                });
        List<String> lines = new ArrayList<>();
        StringJoiner objects = new StringJoiner(",", "{\"objects\":{", "}}");
        keep.forEach(
                (k, v) -> {
                    String h = (String) v, p = h.substring(0, 2) + "/" + h;
                    objects.add(
                            "\"" + k + "\":{\"hash\":\"" + h + "\",\"size\":" + size.get(k) + "}");
                    lines.add(
                            (old
                                            ? "resources/" + k
                                            : flat ? "assets-dir/" + k : "assets-dir/objects/" + p)
                                    + "\t"
                                    + ROOT.resolve("assets/" + p));
                });
        Path work = ROOT.resolve("work/" + version + "-assets"),
                list = work.resolve("list.txt"),
                json = work.resolve(id + ".json");
        Files.createDirectories(work);
        if (!old) {
            Files.writeString(json, objects.toString());
            lines.add("assets-dir/indexes/" + id + ".json\t" + json);
        }
        Files.write(list, new LinkedHashSet<>(lines));
        return list;
    }

    static List<String> pick(List<String> all, List<String> test, List<String> want) {
        Set<String> r = new LinkedHashSet<>();
        for (String w : want) {
            String[] p = w.split("\\.\\.(?=\\D|\\d)", 2);
            if (all.contains(w) || test.contains(w)) r.add(w);
            else if (w.equals("all")) r.addAll(all);
            else if (w.equals("snapshots")) r.addAll(test);
            else if (w.equals("classic"))
                all.stream().filter(v -> v.matches("(rd|c|inf).*")).forEach(r::add);
            else if (w.equals("alpha") || w.equals("beta"))
                all.stream().filter(v -> v.startsWith(w.substring(0, 1))).forEach(r::add);
            else if (p.length == 2 && all.contains(p[0]) && all.contains(p[1]))
                r.addAll(all.subList(all.indexOf(p[0]), all.indexOf(p[1]) + 1));
            else throw new IllegalArgumentException("unknown version " + w + ", pick from " + all);
        }
        return new ArrayList<>(r);
    }

    static Path log(String v) {
        return ROOT.resolve("work/" + v + ".log");
    }

    static String buildVersion(String v, String url, long heap) throws Exception {
        try {
            Map<String, Object> info = info(v, url);
            Path jar = ROOT.resolve("jars/" + v + ".jar");
            fetch(map(map(info.get("downloads")).get("client")), jar);
            List<String> args =
                    new ArrayList<>(
                            List.of(
                                    "Port",
                                    ROOT.toString(),
                                    v,
                                    jar.toString(),
                                    assets(v, info).toString()));
            if (!map(info.get("assetIndex")).get("id").equals("pre-1.6")
                    || info.get("mainClass").equals("net.minecraft.client.main.Main"))
                args.addAll(libraries(info));
            System.out.println(v + " started");
            boolean ok = java(heap, log(v), args.toArray(new String[0])) == 0;
            List<String> l = Files.readAllLines(log(v));
            System.out.println(
                    String.join("\n", l.subList(Math.max(0, l.size() - (ok ? 2 : 30)), l.size())));
            return ok ? "built" : "failed";
        } catch (IOException | RuntimeException e) {
            if (!String.valueOf(e.getMessage()).matches("(?s)(.*Exception: )?4\\d\\d .*")) throw e;
            Files.writeString(log(v), e.getMessage());
            return "failed";
        }
    }

    static synchronized void runHook(String v, String result) {
        String s = System.getenv("AFTER");
        if (s == null) return;
        try {
            if (new ProcessBuilder("bash", s, v, result)
                            .directory(ROOT.toFile())
                            .inheritIO()
                            .start()
                            .waitFor()
                    != 0) System.out.println(v + " could not be saved");
        } catch (IOException | InterruptedException e) {
            System.out.println(v + " could not be saved: " + e);
        }
    }

    public static void main(String[] a) throws Exception {
        if (a.length > 1 && (a[0].equals("nosound") || a[0].equals("full"))) {
            sounds = a[0];
            a = Arrays.copyOfRange(a, 1, a.length);
        }
        if (a.length == 0) {
            System.out.println(
                    "java Build.java 1.8.9 b1.7.3   build one or more versions\njava Build.java 1.8..1.12.2    build a range\n"
                            + "java Build.java classic        or alpha, beta, all, snapshots\njava Build.java list           every version there is\njava Build.java scan 1.8.9     list what the jars call");
            return;
        }
        Map<String, String> urls = new LinkedHashMap<>();
        List<String> main = new ArrayList<>(), test = new ArrayList<>();
        List<Object> manifest = list(json(MANIFEST).get("versions"));
        Collections.reverse(manifest);
        for (Object o : manifest) {
            Map<String, Object> v = map(o);
            if (((String) v.get("releaseTime")).compareTo("2021-02") > 0) continue;
            urls.put((String) v.get("id"), (String) v.get("url"));
            (v.get("type").equals("snapshot") ? test : main).add((String) v.get("id"));
            if (v.get("id").equals("1.5.1"))
                for (String f : APRIL_FOOLS.keySet()) {
                    if (!Files.exists(ROOT.resolve("extra/" + f + ".jar"))) continue;
                    urls.put(f, (String) v.get("url"));
                    test.add(f);
                }
        }
        if (a[0].equals("list")) {
            main.forEach(v -> System.out.println("main\t" + v));
            test.forEach(v -> System.out.println("snapshot\t" + v));
            return;
        }
        List<String> order = new ArrayList<>(urls.keySet());
        boolean scan = a[0].equals("scan");
        List<String> want = pick(main, test, List.of(a).subList(scan ? 1 : 0, a.length));

        for (String l : LIBS) {
            String[] p = l.split(":");
            String f = p[1] + "-" + p[2] + ".jar";
            fetch(
                    CENTRAL + p[0].replace('.', '/') + "/" + p[1] + "/" + p[2] + "/" + f,
                    ROOT.resolve("lib/" + f),
                    null);
        }
        for (String n : List.of("lwjgl", "lwjgl_util"))
            fetch(
                    "https://libraries.minecraft.net/org/lwjgl/lwjgl/"
                            + n
                            + "/"
                            + LWJGL
                            + "/"
                            + n
                            + "-"
                            + LWJGL
                            + ".jar",
                    ROOT.resolve("lwjgl/" + n + ".jar"),
                    null);
        String libs =
                Files.list(ROOT.resolve("lib"))
                        .map(Path::toString)
                        .collect(Collectors.joining(File.pathSeparator));
        compile(ROOT.resolve("tool"), libs, ROOT.resolve("out"));
        compile(ROOT.resolve("stubs"), libs, ROOT.resolve("out/stubs"));
        compile(
                ROOT.resolve("runtime"),
                ROOT.resolve("out/stubs") + File.pathSeparator + libs,
                ROOT.resolve("out/runtime"));
        Path services = ROOT.resolve("out/runtime/META-INF/services");
        Files.createDirectories(services);
        Files.writeString(
                services.resolve("org.teavm.extension.spi.reflection.ReflectionPolicy"),
                "porter.Reflect\n");
        Files.createDirectories(ROOT.resolve("work"));

        if (scan) {
            List<String> jars = new ArrayList<>(List.of("Scanner"));
            for (String v : want) {
                Path jar = ROOT.resolve("jars/" + v + ".jar");
                fetch(map(map(info(v, urls.get(v)).get("downloads")).get("client")), jar);
                jars.add(jar.toString());
            }
            System.exit(java(USABLE_RAM, null, jars.toArray(new String[0])));
        }
        List<String> failed = Collections.synchronizedList(new ArrayList<>()),
                skipped = Collections.synchronizedList(new ArrayList<>());
        Semaphore ram = new Semaphore((int) USABLE_RAM, true);
        ExecutorService pool =
                Executors.newFixedThreadPool(Math.min(CORES, Math.max(want.size(), 1)));
        int from = main.contains("1.12.2") ? order.indexOf("1.12.2") : 0;
        for (String v : want)
            pool.submit(
                    () -> {
                        boolean big = order.indexOf(v) > from;
                        long heap = heap(big);
                        int need = (int) Math.min(heap + 400, USABLE_RAM);
                        ram.acquireUninterruptibly(need);
                        String result;
                        try {
                            result = buildVersion(v, urls.get(v), heap);
                        } catch (Throwable e) {
                            System.out.println(v + " stopped: " + e);
                            result = "stopped";
                        }
                        ram.release(need);
                        if (result.equals("failed")) failed.add(v);
                        if (result.equals("stopped")) skipped.add(v);
                        runHook(v, result);
                    });
        pool.shutdown();
        pool.awaitTermination(7, TimeUnit.DAYS);
        System.out.println(
                (want.size() - failed.size() - skipped.size())
                        + " of "
                        + want.size()
                        + " built"
                        + (failed.isEmpty() ? "" : ", failed: " + failed)
                        + (skipped.isEmpty() ? "" : ", stopped: " + skipped));
        System.exit(!skipped.isEmpty() ? 1 : failed.isEmpty() ? 0 : 2);
    }
}
