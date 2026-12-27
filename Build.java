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
    static final Map<String, String[]> OLD = new LinkedHashMap<>();
    static final Map<String, String> ARCHIVES =
            Map.of(
                    "betacraft", "https://files.betacraft.uk/launcher/assets/versions/",
                    "omniarchive", "https://vault.omniarchive.uk/archive/java/");
    static final String OLD_VERSIONS =
            """
            in-20091223-1459 2009-12-23T14:59:00 94ee2e7aa7d093fa8dfc684baa8bd8afe002580f omniarchive client-indev/in-20091223-1459
            in-20091231-2257 2009-12-31T22:55:00 3161652a6835c61817fda6fe13245c57528ed418 omniarchive client-indev/in-20091231-2255
            in-20100105 2010-01-04T22:58:00 38958105bfe0f7064b3c4996905cb6978d4d4b0b omniarchive client-indev/in-20100104-2258
            in-20100110 2010-01-10T23:02:00 a0b58472ebf12f7e562b09b8a51dcb4cacc57005 omniarchive client-indev/in-20100110
            in-20100124-2310 2010-01-24T23:10:00 2cd03bcfc26c95bcf31b5d5e1d4dda7dc071ca6a omniarchive client-indev/in-20100124-2310
            in-20100125 2010-01-25T21:00:00 baf0c7b1e231f0984e1c35e27f38eea2743f8ee2 omniarchive client-indev/in-20100125
            in-20100128-2304 2010-01-28T23:04:00 3f2418f906d438b26ae6c9dbbadf3942f5845504 omniarchive client-indev/in-20100128-2304
            in-20100129-1452 2010-01-29T14:52:00 03b858d31c090b629f406aa1d548ac7b25341f02 omniarchive client-indev/in-20100129-1452
            in-20100130 2010-01-30T01:09:00 c871e820d5356b88b3ad854789162f8b9227c80c omniarchive client-indev/in-20100130
            in-20100131-2244 2010-01-31T22:44:00 3522a5de5641e90199b835e02f05aa0fb3d0ef5d omniarchive client-indev/in-20100131-2244
            in-20100201-0025 2010-02-01T00:25:00 1f2ca31fc761207bcabc07f0cf4b725a9a3286e4 omniarchive client-indev/in-20100201-0025
            in-20100201-2227 2010-02-01T22:27:00 38d4df5132077ac60f0bdf67564f5fff4ee309e2 omniarchive client-indev/in-20100201-2227
            in-20100202-2330 2010-02-03T23:30:00 b2abb22e001abf01ca7555ced5d6024350955d70 omniarchive client-indev/in-20100202-2330
            in-20100206-2103 2010-02-06T21:03:00 049b002cdd164e5c5e9b78780b12ab4dc2e80120 omniarchive client-indev/in-20100206-2103
            in-20100207-1101 2010-02-07T11:01:00 054e3d3f4e2c0463f80aa323767e018e6c23c1cd omniarchive client-indev/in-20100207-1101
            in-20100207-1703 2010-02-07T17:03:00 fa8525be5612d00f6001be7d4cdb764b66e88f9d omniarchive client-indev/in-20100207-1703
            in-20100212-1210 2010-02-12T12:10:00 5275aaf68d6388ef8278b575e95ae83ad641fe3e omniarchive client-indev/in-20100212-1210
            in-20100212-1622 2010-02-12T16:22:00 f1ae7e37e52b33753b35402e581eb65dc5bba877 omniarchive client-indev/in-20100212-1622
            in-20100213 2010-02-13T22:58:00 e6bb9306dab60626ba6ffd24fc9742fd272f5acb omniarchive client-indev/in-20100213
            in-20100214 2010-02-14T21:43:00 dcbe38d0e4ac2caec7e5c0f9ebcb0ec9179dcdff omniarchive client-indev/in-20100214
            in-20100218 2010-02-18T00:16:00 2ba9e9a2bdac1e8af6a36819e9bb01375889b078 omniarchive client-indev/in-20100218-0016
            in-20100219 2010-02-19T15:11:00 af3d7f95ca75e130a9c5c74be0a9c09600a15686 omniarchive client-indev/in-20100219
            in-20100223 2010-02-23T15:42:00 801ce486bb7fd1b43a56bc5d226dfb1370c08678 omniarchive client-indev/in-20100223
            inf-20100227-1433 2010-02-27T14:33:00 78ba00379a9c55e692a55c9b9464a2c7f46281a9 omniarchive client-infdev/inf-20100227-1433
            inf-20100313 2010-03-13T22:26:00 65a00a10001978538ab8eef1a2533f47d4ecbe23 omniarchive client-infdev/inf-20100313
            inf-20100316 2010-03-16T16:23:00 ad7b3cd706098ac05c7dba61dacb40bafcd47db6 omniarchive client-infdev/inf-20100316
            inf-20100320 2010-03-20T20:50:00 7f1c48fc6d61dd0cbfd41b84fb0b0a22944aa02c omniarchive client-infdev/inf-20100320
            inf-20100321-1857 2010-03-21T18:17:00 2c89471a81858d37ab0b01e042131878b6853b38 omniarchive client-infdev/inf-20100321-1857
            inf-20100325-1640 2010-03-25T16:40:00 99da3b55b4db292faca59824e3ec76bf53a7eae6 omniarchive client-infdev/inf-20100325-1640
            inf-20100327 2010-03-27T20:06:00 47b1b32430a211520993552ba0a5e00c1af44724 omniarchive client-infdev/inf-20100327
            inf-20100330-1611 2010-03-30T16:11:00 a34585fe4eac38c44cc80b413236cb47d4004dae omniarchive client-infdev/inf-20100330-1611
            inf-20100413 2010-04-13T19:53:00 7b39167f14d9f0ce7af6819433856be7b82d2412 omniarchive client-infdev/inf-20100413-1953
            inf-20100414 2010-04-14T19:40:00 86dd3b1558352b38d4d15c7ec51b9131bd7aed4b omniarchive client-infdev/inf-20100414
            inf-20100415 2010-04-15T09:32:00 a91c9d8e0184eda610213b1a5425fbfa078cb191 omniarchive client-infdev/inf-20100415
            inf-20100420 2010-04-20T16:35:00 27010a5137abd2c8d8df85e99c14f5406ec197b3 omniarchive client-infdev/inf-20100420
            inf-20100607 2010-06-07T18:20:00 7bbf38d53dd47753af266be4e1c5865342a26974 omniarchive client-infdev/inf-20100607
            inf-20100608 2010-06-08T16:12:00 a9efb36c142bf835d3d410150856dc9ceeaae81b omniarchive client-infdev/inf-20100608
            inf-20100611 2010-06-11T15:04:00 421318a554f17463a56a271d08e9597941d066d9 omniarchive client-infdev/inf-20100611
            inf-20100615 2010-06-15T14:03:00 47518a623da068728b50b4b53436dea4621b7bf8 omniarchive client-infdev/inf-20100615
            inf-20100616 2010-06-16T18:08:00 510dcdef7e982fa5a98ed73199a89d34c28f6838 omniarchive client-infdev/inf-20100616-1808
            inf-20100617-1205 2010-06-17T12:05:00 06641eca013fe5032a5f1a9d1289599f0970a735 omniarchive client-infdev/inf-20100617-1205
            inf-20100617-1531 2010-06-17T15:31:00 d3eb1dce5a6c86dd0d6483ba56223276dcf32c30 omniarchive client-infdev/inf-20100617-1531
            inf-20100624 2010-06-24T17:39:00 644c050e846035e06a6637bffa2afee1e5769c8c omniarchive client-infdev/inf-20100624
            inf-20100625-0922 2010-06-25T09:22:00 990b531a26ae8e475032915938763c12cdb2dcf9 omniarchive client-infdev/inf-20100625-0922
            inf-20100625-1917 2010-06-25T19:17:00 d9fc6416186e1454945ab135f37c730c7d2c1adc omniarchive client-infdev/inf-20100625-1917
            inf-20100627 2010-06-27T08:26:00 4d31259a71c5886b987b9eca6034ca5552079eed omniarchive client-infdev/inf-20100627
            inf-20100629 2010-06-29T19:57:00 eb50bce3cb542488b3039aa0f4c3c0ec7595ab24 omniarchive client-infdev/inf-20100629
            inf-20100630-1340 2010-06-30T13:40:00 121fff417950ad72005ca4d882ca6269e874547b omniarchive client-infdev/inf-20100630-1340
            inf-20100630-1835 2010-06-30T18:35:00 88c1931650b0e5be349017e124a7785a745111e9 omniarchive client-infdev/inf-20100630-1835
            b1.9-pre1 2011-09-22T14:20:00 fdeef0129af130aa00702e53c37c5c4029b7d50e omniarchive client-beta/b1.9/pre/b1.9-pre1
            b1.9-pre2 2011-09-29T12:49:00 b0d40cf43b625631af65e2a645c34b533251da0e omniarchive client-beta/b1.9/pre/b1.9-pre2
            b1.9-pre3-201110061350 2011-10-06T13:50:00 21d02c8bbf3bc35e7dc7909808147f8a01126811 omniarchive client-beta/b1.9/pre/b1.9-pre3-1350
            b1.9-pre3-201110061402 2011-10-06T14:02:00 5b7fe76a602b7511c97740e36dc25040ccb6e76b omniarchive client-beta/b1.9/pre/b1.9-pre3-1402
            b1.9-pre4-201110131434 2011-10-13T14:34:00 5c4831d9705f2e00e3cd993e89b822636492932a omniarchive client-beta/b1.9/pre/b1.9-pre4-1434
            b1.9-pre5 2011-10-27T14:36:00 e109b297d2c4ee7a0bd6aed72f38f7e3185654cf omniarchive client-beta/b1.9/pre/b1.9-pre5
            b1.9-pre6 2011-11-11T15:33:00 f0983e65cd1c0768b0d1fec471ce4f69173b8126 omniarchive client-beta/b1.9/pre/b1.9-pre6
            12w01a 2012-01-05T12:03:23 653a9cf55884b6bc4dcf3c574331e04bd5ad1032 betacraft 1.1/12w01a
            12w03a 2012-01-19T14:02:25 e581c7c9dd57cbf73f72b833be5eff6109187df0 betacraft 1.2/12w03a
            12w04a 2012-01-26T14:34:59 4911c473e856ec8102b8419eb36d0f54dad029a0 betacraft 1.2/12w04a
            12w05a-1354 2012-02-02T13:54:00 3a86150e8e6134bc1aabad019b144038dbd946bb betacraft 1.2/12w05a-1354
            12w05a-1442 2012-02-02T14:43:49 28328e67b82564335aa8280095a0716a2eb790de betacraft 1.2/12w05a-1442
            12w05b 2012-02-03T08:28:23 75fbc4a39a244d0f1eb842ff8385e992e2b47dd5 betacraft 1.2/12w05b
            12w06a 2012-02-09T10:44:21 a8403c0d4c0cdb65722d864d9cf42663b8aab08b betacraft 1.2/12w06a
            12w07a 2012-02-15T09:06:16 e7ad115b29612b893972f0817030d993bc56fb7e betacraft 1.2/12w07a
            12w07b 2012-02-15T12:37:17 0eea35d588fc2cee5d397472aa3565f48c220217 betacraft 1.2/12w07b
            12w08a 2012-02-23T15:12:46 db2fcfdd23526b0f381ef2f3f2fd049d36227230 betacraft 1.2/12w08a
            12w15a 2012-04-12T15:13:20 c02a4a6ff3fb8079673c824d17bc8e579b5e4b77 betacraft 1.3/12w15a
            12w16a 2012-04-19T13:24:42 6b0a9fe3ac275f79ac6d259f4279752274ec05f8 betacraft 1.3/12w16a
            12w17a 2012-04-26T14:27:38 17d41f8a07e054040ba34e523593bdea7f0fb6ba betacraft 1.3/12w17a
            12w18a 2012-05-03T00:00:00 9e9ab992317048bee9158ad9d1e2bc758db2b4af betacraft 1.3/12w18a
            12w19a 2012-05-10T00:00:00 820ece2b7a126eaf2797bc0691dc4ab4d7df8574 betacraft 1.3/12w19a
            12w21a 2012-05-24T12:33:56 e755423a04b0efde01e035a9d651acadeba0aef9 betacraft 1.3/12w21a
            12w21b 2012-05-25T12:20:31 84437ded4839b29d34f83e9f3bab07cc48980faf betacraft 1.3/12w21b
            12w22a 2012-05-31T09:20:18 3631a714cb465d39f5cb5c18aa23abf38031b359 betacraft 1.3/12w22a
            12w23a 2012-06-07T11:18:51 4a5a8e3349ea2e9d67fa4dde6ec68d385bff46f0 betacraft 1.3/12w23a
            12w23b 2012-06-07T12:14:36 e107667bcbb4443afc160a7eeb8f347acc9826f8 betacraft 1.3/12w23b
            12w24a 2012-06-14T14:13:50 e479c425ffe6ca3512d97ad0e02a8cd85356bf83 betacraft 1.3/12w24a
            12w25a 2012-06-21T12:24:07 eddf53994e40ecc44f582d4b47b9a441844909b6 betacraft 1.3/12w25a
            12w26a 2012-06-27T12:52:27 2d1e782a4c4435fe921027ae464a272945cca925 betacraft 1.3/12w26a
            12w27a 2012-07-05T13:50:05 5e69b80f9c757bdc8275c1f6ce7e71820fe6d79a betacraft 1.3/12w27a
            12w30a 2012-07-23T11:08:16 368215d7fd38ee3e829725e11b3f193d45801128 betacraft 1.3/12w30a
            12w30b 2012-07-23T12:03:35 9d1e450cdb300ec426b50762e031796a8349aa1c betacraft 1.3/12w30b
            12w30c 2012-07-24T12:14:36 92817a0c3f3c913ad68bdb082ac1f147db986282 betacraft 1.3/12w30c
            12w30d 2012-07-25T09:02:49 a5e7508de2d3993cb5222d8e4f8415226745d6ff betacraft 1.3/12w30d
            12w30e 2012-07-25T10:29:10 1a37562cda14028dae15b331bfd36108e617a477 betacraft 1.3/12w30e
            12w32a 2012-08-09T15:35:04 13183e023c8918ed08c302c2fe1438f61b53d094 betacraft 1.4/12w32a
            12w34a 2012-08-23T14:49:47 41769085c020f4651b5b5dd50a6f83be2b000b29 betacraft 1.4/12w34a
            12w34b 2012-08-24T12:26:19 5fb51efc8f07ea57ffc2a02a7dac8a2835651b61 betacraft 1.4/12w34b
            12w36a 2012-09-06T11:51:41 914bd89686c4621da327d50375a1edbdd9c177da betacraft 1.4/12w36a
            12w37a 2012-09-13T12:32:49 50ea0bac2c91b13c0881bbf99aad66a046533781 betacraft 1.4/12w37a
            12w38a 2012-09-20T13:05:05 69e5a531fa615eb870345feb25f26126fe95586b betacraft 1.4/12w38a
            12w38b 2012-09-21T12:43:00 867505cb4934016bf46cb8c7833ef0eaef8d39d9 betacraft 1.4/12w38b
            12w39a 2012-09-27T12:48:28 65247c02036156b9f34c17f7d8bb053641afd0e7 betacraft 1.4/12w39a-1243
            12w39b 2012-09-28T13:42:15 620d02bfd74204462a810874f83929d0b8b0b936 betacraft 1.4/12w39b
            12w40a 2012-10-04T12:33:43 434652551e93fdfb4de30cbe64310037777f7eff betacraft 1.4/12w40a
            12w40b 2012-10-05T11:57:25 1612e0fa6062f764844c5a71ff89660c311f38ae betacraft 1.4/12w40b
            12w41a 2012-10-11T14:06:41 7327bcd4da0d194565d6ee732b1fa48e8b14b347 betacraft 1.4/12w41a
            12w41b 2012-10-12T09:22:06 d73a5b6919d10689811c11d1c3debcd817050039 betacraft 1.4/12w41b
            12w42a 2012-10-17T11:57:38 0b10f7afbd54392b387a23c34547cb0f30d48998 betacraft 1.4/12w42a
            12w42b 2012-10-18T12:47:40 74024eab7588bd33dd53baa756fd4deb92557b0a betacraft 1.4/12w42b
            12w49a 2012-12-07T15:36:57 a5a4cf65cf89207eb6ad7371c9237973865eba81 betacraft 1.4/12w49a
            12w50a 2012-12-13T12:51:58 96a6427720aef608a594ed1e0291e77cba398155 betacraft 1.4/12w50a
            12w50b 2012-12-14T10:56:28 73dc6efe46fef478cc5ed123e711872450e193fd betacraft 1.4/12w50b
            """;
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
        OLD_VERSIONS.lines().map(l -> l.split(" ")).forEach(l -> OLD.put(l[0], l));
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
        if (OLD.containsKey(v)) {
            String[] o = OLD.get(v);
            info.put(
                    "downloads",
                    Map.of(
                            "client",
                            Map.of("url", ARCHIVES.get(o[3]) + o[4] + ".jar", "sha1", o[2])));
        }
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
                all.stream().filter(v -> v.matches("(rd|c|in).*")).forEach(r::add);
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

    static void refresh() throws IOException {
        List<Path> pages;
        try (Stream<Path> s = Files.list(ROOT.resolve("build"))) {
            pages = s.filter(p -> p.toString().endsWith(".html")).sorted().toList();
        }
        for (Path p : pages) {
            String page = Files.readString(p);
            int from = page.indexOf("<script>\nconst MEM =");
            int rt = page.indexOf("<script>\nconst RealWeakRef =");
            int to = rt < 0 ? -1 : page.indexOf("\n</script>\n", rt);
            if (from < 0 || to < 0) {
                System.out.println(p.getFileName() + " skipped, too old");
                continue;
            }
            StringBuilder b = new StringBuilder(page.length() + 100000).append(page, 0, from);
            for (String f : List.of("gl.js", "net.js", "rt.js"))
                b.append("<script>\n")
                        .append(
                                Files.readString(ROOT.resolve("web/" + f))
                                        .replace("</script", "<\\/script"))
                        .append("\n</script>\n");
            Path part = p.resolveSibling(p.getFileName() + ".part");
            Files.writeString(part, b.append(page, to + 11, page.length()));
            Files.move(part, p, StandardCopyOption.REPLACE_EXISTING);
            System.out.println(p.getFileName() + " updated");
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
                            + "java Build.java classic        or alpha, beta, all, snapshots\njava Build.java list           every version there is\njava Build.java refresh        put the current web/ files in every finished build\njava Build.java scan 1.8.9     list what the jars call");
            return;
        }
        if (a[0].equals("refresh")) {
            refresh();
            return;
        }
        Map<String, String> urls = new LinkedHashMap<>();
        List<String> main = new ArrayList<>(), test = new ArrayList<>();
        List<Object> manifest = list(json(MANIFEST).get("versions"));
        Collections.reverse(manifest);
        Deque<String[]> old = new ArrayDeque<>(OLD.values());
        for (Object o : manifest) {
            Map<String, Object> v = map(o);
            if (((String) v.get("releaseTime")).compareTo("2021-02") > 0) continue;
            while (!old.isEmpty()
                    && old.peek()[1].compareTo((String) v.get("releaseTime")) < 0) {
                String id = old.poll()[0];
                urls.put(id, (String) v.get("url"));
                (id.startsWith("in") ? main : test).add(id);
            }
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
