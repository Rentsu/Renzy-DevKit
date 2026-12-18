package com.renzy.devkit;

public final class ExtraToolsTest {
    private static int checks;

    private static void check(boolean value, String name) {
        checks++;
        if (!value) throw new AssertionError(name);
    }

    private interface Action {
        void run();
    }

    private static void rejects(Action action, String name) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            check(true, name);
            return;
        }
        check(false, name);
    }

    public static void main(String[] args) {
        check(ExtraTools.url("a b/é", false).equals("a%20b%2F%C3%A9"),
                "RFC3986 percent encoding");
        check(ExtraTools.url("%C3%A9+%2F", true).equals("é+/"),
                "UTF-8 decoding keeps literal plus");
        check(ExtraTools.url("", false).isEmpty(), "empty URL input");
        rejects(() -> ExtraTools.url("%", true), "truncated percent escape");
        rejects(() -> ExtraTools.url("%GG", true), "invalid percent digits");
        rejects(() -> ExtraTools.url("%C3", true), "invalid UTF-8");

        check(ExtraTools.timestamp("0", 0).equals("1970-01-01T00:00:00Z"),
                "epoch seconds");
        check(ExtraTools.timestamp("1000", 1).equals("1970-01-01T00:00:01Z"),
                "epoch milliseconds");
        check(ExtraTools.timestamp("1970-01-01T00:00:01Z", 2).equals("1"),
                "ISO to epoch seconds");
        check(ExtraTools.timestamp("1970-01-01T00:00:01Z", 3).equals("1000"),
                "ISO to epoch milliseconds");
        check(ExtraTools.timestamp("-1", 0).equals("1969-12-31T23:59:59Z"),
                "negative epoch");
        rejects(() -> ExtraTools.timestamp("invalid", 2), "invalid ISO date");
        rejects(() -> ExtraTools.timestamp("0", 4), "invalid timestamp mode");

        String token = "eyJhbGciOiJub25lIn0.eyJzdWIiOiIxMjMifQ.";
        String output = ExtraTools.jwt(token);
        check(output.contains("alg") && output.contains("sub"),
                "JWT header and claims");
        check(output.contains("NOT VERIFIED"), "JWT warning");
        rejects(() -> ExtraTools.jwt("abc.def"), "JWT segments");
        rejects(() -> ExtraTools.jwt("%%%%.e30."), "invalid JWT Base64");
        rejects(() -> ExtraTools.jwt("e30.Zm9v."), "JWT payload is JSON");

        check(ExtraTools.html("a&<>\"'", true)
                .equals("a&amp;&lt;&gt;&quot;&#39;"), "HTML escaping");
        check(ExtraTools.html("&amp;lt; &unknown;", false)
                .equals("&lt; &unknown;"), "single-pass HTML decoding");
        check(ExtraTools.html("", false).isEmpty(), "empty HTML input");

        System.out.println("Extra Java assertions passed: " + checks);
    }
}
