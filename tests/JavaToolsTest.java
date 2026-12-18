package com.renzy.devkit;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class JavaToolsTest {
    private static int checks;

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }

    private interface Operation {
        void run() throws Exception;
    }

    private static void rejects(Operation operation, String label) throws Exception {
        try {
            operation.run();
        } catch (IllegalArgumentException expected) {
            check(true, label);
            return;
        }
        check(false, label);
    }

    private static void equal(String a, String b, String label) {
        check(a.equals(b), label);
    }

    public static void main(String[] args) throws Exception {
        String sample = "{\"x\":1e1000,\"x\":2,\"a\":[true,false,null,\"🌙\"]}";
        equal(JsonFormatter.format(JsonFormatter.format(sample, true), false),
                sample, "JSON preserves numbers, duplicate keys and Unicode");
        equal(JsonFormatter.format(" [ 1 , 2 ] ", true),
                "[\n  1,\n  2\n]", "pretty format");
        equal(JsonFormatter.format("{}", true), "{}", "empty object");
        equal(JsonFormatter.format("[]", true), "[]", "empty array");
        equal(JsonFormatter.format("-0.05e+10", false), "-0.05e+10", "number");
        for (String invalid : new String[]{"", " ", "{a:1}", "[1,]", "{\"a\":1,}",
                "01", "1e", "1.", "-", "true false", "\"\\q\"", "\"\\uXYZ1\"",
                "\"\n\"", "NaN", "[", "nullx"}) {
            rejects(() -> JsonFormatter.format(invalid, false), "invalid JSON");
        }
        StringBuilder nested = new StringBuilder();
        for (int i = 0; i < 70; i++) nested.append("[");
        nested.append("0");
        for (int i = 0; i < 70; i++) nested.append("]");
        rejects(() -> JsonFormatter.format(nested.toString(), true), "JSON nesting");

        Random random = new Random(20261218L);
        for (int i = 0; i < 500; i++) {
            String input = "{\"value\":" + random.nextLong()
                    + ",\"list\":[true,null,\"text\"]}";
            equal(JsonFormatter.format(JsonFormatter.format(input, true), false),
                    input, "JSON format/minify round trip");
            byte[] bytes = new byte[random.nextInt(4096)];
            random.nextBytes(bytes);
            for (String alg : new String[]{"SHA-256", "SHA-512", "SHA-1"}) {
                String expected = JavaTools.hex(MessageDigest.getInstance(alg).digest(bytes));
                equal(JavaTools.digestStream(new ByteArrayInputStream(bytes), alg),
                        expected, "stream digest");
            }
        }
        equal(JavaTools.digestText("abc", "SHA-256"),
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                "SHA256 known vector");
        equal(JavaTools.digestText("abc", "SHA-1"),
                "a9993e364706816aba3e25717850c26c9cd0d89d", "SHA1 known vector");
        InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("test stream failure");
            }
        };
        try {
            JavaTools.digestStream(broken, "SHA-256");
            check(false, "broken stream");
        } catch (IOException expected) {
            check(true, "broken stream");
        }

        Set<UUID> seen = new HashSet<UUID>();
        for (int batch = 0; batch < 10; batch++) {
            String[] ids = JavaTools.uuids(100).split("\n");
            check(ids.length == 100, "UUID count");
            for (String text : ids) {
                UUID id = UUID.fromString(text);
                check(id.version() == 4 && id.variant() == 2, "UUID v4");
                check(seen.add(id), "UUID unique");
            }
        }
        rejects(() -> JavaTools.uuids(0), "zero UUIDs");
        rejects(() -> JavaTools.uuids(101), "excess UUIDs");
        check(JavaTools.regex("(a)(b)", "ab ab", false, false)
                .startsWith("2 match(es)"), "regex groups");
        check(JavaTools.regex("ABC", "abc", true, false)
                .startsWith("1 match(es)"), "ignore case");
        check(JavaTools.regex("^a", "a\na", false, true)
                .startsWith("2 match(es)"), "multiline");
        equal(JavaTools.regex("z", "abc", false, false), "No matches", "no match");
        check(JavaTools.regex("(?=a)", "aa", false, false)
                .startsWith("2 match(es)"), "zero width");
        rejects(() -> JavaTools.regex("[", "", false, false), "invalid regex");
        rejects(() -> JavaTools.regex("", "", false, false), "empty regex");
        check(JavaTools.color("#abc").argb == 0xffaabbcc, "short hex");
        check(JavaTools.color("#80FF0000").argb == 0x80ff0000, "alpha hex");
        check(JavaTools.color("184,255,92").argb == 0xffb8ff5c, "RGB");
        check(JavaTools.color("#FF0000").description.contains("0.0°, 100.0%, 50.0%"),
                "HSL red");
        rejects(() -> JavaTools.color("256,0,0"), "invalid channel");
        rejects(() -> JavaTools.color("#INVALID"), "invalid color");
        for (int i = 0; i < 500; i++) {
            int argb = random.nextInt();
            String hex = String.format(java.util.Locale.US, "#%08X", argb);
            check(JavaTools.color(hex).argb == argb, "ARGB round trip");
        }
        check(DevKitTheme.values().length == 9, "nine themes");
        for (DevKitTheme theme : DevKitTheme.values()) {
            check(DevKitTheme.fromId(theme.id) == theme, "theme persistence");
        }
        check(DevKitTheme.fromId("unknown") == DevKitTheme.ARCADE, "theme fallback");
        check(ToolSpec.values().length == 14, "fourteen tools");
        if (!NativeCore.available()) {
            try {
                NativeCore.base64("test", false, false);
                check(false, "missing native library");
            } catch (IllegalStateException expected) {
                check(true, "missing native library");
            }
        }
        System.out.println("Java assertions passed: " + checks);
    }
}
