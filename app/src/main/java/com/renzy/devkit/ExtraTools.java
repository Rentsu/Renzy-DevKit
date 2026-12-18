package com.renzy.devkit;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CharacterCodingException;
import java.time.Instant;
import java.time.DateTimeException;
import java.util.Base64;

public final class ExtraTools {
    private ExtraTools() {}

    private static String utf8(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException error) {
            throw new IllegalArgumentException("Invalid UTF-8.", error);
        }
    }

    public static String url(String input, boolean decode) {
        byte[] bytes = input.getBytes(StandardCharsets.UTF_8);
        if (decode) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            for (int i = 0; i < bytes.length; i++) {
                int c = bytes[i] & 255;
                if (c == '%') {
                    if (i + 2 >= bytes.length)
                        throw new IllegalArgumentException("Incomplete escape.");
                    int a = Character.digit((char) bytes[++i], 16);
                    int b = Character.digit((char) bytes[++i], 16);
                    if (a < 0 || b < 0)
                        throw new IllegalArgumentException("Invalid escape.");
                    c = (a << 4) | b;
                }
                out.write(c);
            }
            return utf8(out.toByteArray());
        }
        StringBuilder out = new StringBuilder();
        String digits = "0123456789ABCDEF";
        for (byte value : bytes) {
            int c = value & 255;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || "-._~".indexOf(c) >= 0) {
                out.append((char) c);
            } else {
                out.append('%').append(digits.charAt(c >> 4))
                        .append(digits.charAt(c & 15));
            }
        }
        return out.toString();
    }

    public static String timestamp(String input, int mode) {
        try {
            switch (mode) {
                case 0: return Instant.ofEpochSecond(
                        Long.parseLong(input.trim())).toString();
                case 1: return Instant.ofEpochMilli(
                        Long.parseLong(input.trim())).toString();
                case 2: return Long.toString(
                        Instant.parse(input.trim()).getEpochSecond());
                case 3: return Long.toString(
                        Instant.parse(input.trim()).toEpochMilli());
                default: throw new IllegalArgumentException("Invalid mode.");
            }
        } catch (DateTimeException | ArithmeticException error) {
            throw new IllegalArgumentException("Invalid timestamp.", error);
        }
    }

    public static String jwt(String input) {
        String[] parts = input.trim().split("\\.", -1);
        if (parts.length != 3)
            throw new IllegalArgumentException("Expected three JWT segments.");
        String header = jwtObject(parts[0]);
        String payload = jwtObject(parts[1]);
        if (!parts[2].matches("[A-Za-z0-9_-]*"))
            throw new IllegalArgumentException("Invalid signature encoding.");
        return "NOT VERIFIED — inspection only\n\nHeader\n" + header
                + "\n\nPayload\n" + payload;
    }

    private static String jwtObject(String part) {
        if (!part.matches("[A-Za-z0-9_-]+"))
            throw new IllegalArgumentException("Invalid JWT segment.");
        String json = utf8(Base64.getUrlDecoder().decode(part)).trim();
        if (!json.startsWith("{"))
            throw new IllegalArgumentException("Expected JSON object.");
        return JsonFormatter.format(json, true);
    }

    public static String html(String input, boolean encode) {
        if (encode) {
            return input.replace("&", "&amp;").replace("<", "&lt;")
                    .replace(">", "&gt;").replace("\"", "&quot;")
                    .replace("'", "&#39;");
        }
        return input.replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'")
                .replace("&apos;", "'").replace("&amp;", "&");
    }
}
