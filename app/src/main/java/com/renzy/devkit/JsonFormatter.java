package com.renzy.devkit;

/**
 * Strict JSON syntax checking and whitespace-only formatting. Numeric
 * lexemes, property order and duplicate names are retained verbatim.
 */
public final class JsonFormatter {
    private static final int LIMIT = 64 * 1024;
    private static final int MAX_DEPTH = 64;
    private static final int OUTPUT_LIMIT = 512 * 1024;

    private final String input;
    private final boolean pretty;
    private final StringBuilder out = new StringBuilder();
    private int pos;

    private JsonFormatter(String input, boolean pretty) {
        if (input.length() > LIMIT) {
            throw new IllegalArgumentException("JSON limit: 65,536 characters.");
        }
        this.input = input;
        this.pretty = pretty;
    }

    public static String format(String input, boolean pretty) {
        JsonFormatter parser = new JsonFormatter(input, pretty);
        parser.value(0);
        parser.space();
        if (parser.pos != input.length()) {
            throw parser.error("Unexpected trailing content");
        }
        return parser.out.toString();
    }

    private void value(int depth) {
        if (depth > MAX_DEPTH) {
            throw error("JSON nesting limit exceeded");
        }
        space();
        if (pos >= input.length()) throw error("Expected a value");
        char token = input.charAt(pos);
        switch (token) {
            case '{':
                container(depth, '{', '}');
                return;
            case '[':
                container(depth, '[', ']');
                return;
            case '"':
                string();
                return;
            case 't':
                literal("true");
                return;
            case 'f':
                literal("false");
                return;
            case 'n':
                literal("null");
                return;
            default:
                if (token == '-' || digit(token)) {
                    number();
                    return;
                }
                throw error("Expected a JSON value");
        }
    }

    private void container(int depth, char open, char close) {
        pos++;
        append(open);
        space();
        if (take(close)) {
            append(close);
            return;
        }
        while (true) {
            line(depth + 1);
            if (open == '{') {
                space();
                string();
                space();
                require(':');
                append(':');
                if (pretty) append(' ');
            }
            value(depth + 1);
            space();
            if (take(close)) {
                line(depth);
                append(close);
                return;
            }
            require(',');
            append(',');
            space();
            if (pos < input.length() && input.charAt(pos) == close) {
                throw error("Trailing comma");
            }
        }
    }

    private void string() {
        int start = pos;
        require('"');
        while (pos < input.length()) {
            char ch = input.charAt(pos++);
            if (ch == '"') {
                append(input.substring(start, pos));
                return;
            }
            if (ch < 0x20) throw error("Unescaped control character");
            if (ch == '\\') {
                if (pos >= input.length()) throw error("Incomplete escape");
                char esc = input.charAt(pos++);
                if (esc == 'u') {
                    for (int i = 0; i < 4; i++) {
                        if (pos >= input.length() || !hexDigit(input.charAt(pos++))) {
                            throw error("Invalid Unicode escape");
                        }
                    }
                } else if ("\"\\/bfnrt".indexOf(esc) < 0) {
                    throw error("Invalid escape");
                }
            }
        }
        throw error("Unterminated string");
    }

    private void number() {
        int start = pos;
        take('-');
        if (take('0')) {
            if (pos < input.length() && digit(input.charAt(pos))) {
                throw error("Leading zero");
            }
        } else {
            digits();
        }
        if (take('.')) digits();
        if (take('e') || take('E')) {
            if (!take('+')) take('-');
            digits();
        }
        append(input.substring(start, pos));
    }

    private void digits() {
        int start = pos;
        while (pos < input.length() && digit(input.charAt(pos))) pos++;
        if (start == pos) throw error("Expected a digit");
    }

    private void literal(String text) {
        if (!input.startsWith(text, pos)) throw error("Invalid literal");
        pos += text.length();
        append(text);
    }

    private static boolean digit(char ch) {
        return ch >= '0' && ch <= '9';
    }

    private static boolean hexDigit(char ch) {
        return digit(ch) || (ch >= 'a' && ch <= 'f')
                || (ch >= 'A' && ch <= 'F');
    }

    private void space() {
        while (pos < input.length()) {
            char ch = input.charAt(pos);
            if (ch != ' ' && ch != '\t' && ch != '\r' && ch != '\n') return;
            pos++;
        }
    }

    private boolean take(char ch) {
        if (pos < input.length() && input.charAt(pos) == ch) {
            pos++;
            return true;
        }
        return false;
    }

    private void require(char ch) {
        if (!take(ch)) throw error("Expected '" + ch + "'");
    }

    private void line(int depth) {
        if (!pretty) return;
        append('\n');
        for (int i = 0; i < depth; i++) append("  ");
    }

    private void append(char ch) {
        if (out.length() >= OUTPUT_LIMIT) throw error("Formatted output too large");
        out.append(ch);
    }

    private void append(String text) {
        if (out.length() + text.length() > OUTPUT_LIMIT) {
            throw error("Formatted output too large");
        }
        out.append(text);
    }

    private IllegalArgumentException error(String message) {
        int line = 1;
        int column = 1;
        for (int i = 0; i < pos && i < input.length(); i++) {
            if (input.charAt(i) == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
        }
        return new IllegalArgumentException(
                message + " at line " + line + ", column " + column + "."
        );
    }
}
