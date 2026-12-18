package com.renzy.devkit;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Android-independent toolbox functions, exercised by the host JVM tests. */
public final class JavaTools {
    private static final char[] HEX = "0123456789abcdef".toCharArray();
    private static final int MAX_REGEX_RESULT = 32 * 1024;

    private JavaTools() {
    }

    public static String hex(byte[] bytes) {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 255;
            out[i * 2] = HEX[value >>> 4];
            out[i * 2 + 1] = HEX[value & 15];
        }
        return new String(out);
    }

    public static String digestText(String input, String algorithm)
            throws NoSuchAlgorithmException {
        return hex(MessageDigest.getInstance(algorithm)
                .digest(input.getBytes(StandardCharsets.UTF_8)));
    }

    public static String digestStream(InputStream input, String algorithm)
            throws NoSuchAlgorithmException, IOException {
        MessageDigest digest = MessageDigest.getInstance(algorithm);
        byte[] buffer = new byte[32 * 1024];
        int count;
        while ((count = input.read(buffer)) != -1) {
            if (Thread.currentThread().isInterrupted()) {
                throw new IOException("Operation cancelled.");
            }
            if (count == 0) {
                int next = input.read();
                if (next == -1) break;
                digest.update((byte) next);
            } else {
                digest.update(buffer, 0, count);
            }
        }
        return hex(digest.digest());
    }

    public static String uuids(int count) {
        if (count < 1 || count > 100) {
            throw new IllegalArgumentException("Choose 1–100 UUIDs.");
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) out.append('\n');
            out.append(UUID.randomUUID());
        }
        return out.toString();
    }

    public static String regex(String pattern, String input, boolean ignoreCase,
                               boolean multiline) {
        if (pattern.isEmpty() || pattern.length() > 256 || input.length() > 16384) {
            throw new IllegalArgumentException(
                    "Pattern: 1–256 characters; text: up to 16,384 characters."
            );
        }
        int flags = 0;
        if (ignoreCase) flags |= Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
        if (multiline) flags |= Pattern.MULTILINE;

        long deadline = System.nanoTime() + 300_000_000L;
        Matcher matcher = Pattern.compile(pattern, flags).matcher(
                new TimedText(input, deadline)
        );
        StringBuilder result = new StringBuilder();
        int matches = 0;
        try {
            while (matcher.find()) {
                matches++;
                if (matches > 100 || result.length() > MAX_REGEX_RESULT) {
                    return "First " + (matches - 1) + " matches (output limit)\n\n"
                            + result;
                }
                result.append(matches).append(". [").append(matcher.start())
                        .append("–").append(matcher.end()).append("] ")
                        .append(shorten(matcher.group())).append('\n');
                for (int group = 1; group <= Math.min(matcher.groupCount(), 20); group++) {
                    result.append("   Group ").append(group).append(": ")
                            .append(shorten(matcher.group(group))).append('\n');
                    if (result.length() > MAX_REGEX_RESULT) break;
                }
                if (Thread.currentThread().isInterrupted()) {
                    throw new IllegalArgumentException("Operation cancelled.");
                }
            }
        } catch (StackOverflowError error) {
            throw new IllegalArgumentException("Pattern is too complex.");
        }
        return matches == 0 ? "No matches" : matches + " match(es)\n\n" + result;
    }

    private static String shorten(String value) {
        if (value == null) return "(not matched)";
        if (value.length() <= 320) return value;
        return value.substring(0, 320) + "…";
    }

    /** Regex engine checks a deadline on character access, including backtracking. */
    private static final class TimedText implements CharSequence {
        private final String data;
        private final long deadline;

        TimedText(String data, long deadline) {
            this.data = data;
            this.deadline = deadline;
        }

        @Override
        public int length() {
            return data.length();
        }

        @Override
        public char charAt(int index) {
            if (Thread.currentThread().isInterrupted()
                    || System.nanoTime() - deadline >= 0) {
                throw new IllegalArgumentException("Regex timed out. Simplify the pattern.");
            }
            return data.charAt(index);
        }

        @Override
        public CharSequence subSequence(int start, int end) {
            return new TimedText(data.substring(start, end), deadline);
        }

        @Override
        public String toString() {
            return data;
        }
    }

    /** Result includes a packed ARGB int for the Android swatch. */
    public static final class ColorValue {
        public final int argb;
        public final String description;

        ColorValue(int argb, String description) {
            this.argb = argb;
            this.description = description;
        }
    }

    public static ColorValue color(String input) {
        String value = input.trim();
        int r;
        int g;
        int b;
        int a = 255;
        if (value.startsWith("#")) {
            String hex = value.substring(1);
            if (!hex.matches("[0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8}")) {
                throw new IllegalArgumentException("Use #RGB, #RRGGBB or #AARRGGBB.");
            }
            if (hex.length() == 3) {
                r = Integer.parseInt(hex.substring(0, 1), 16) * 17;
                g = Integer.parseInt(hex.substring(1, 2), 16) * 17;
                b = Integer.parseInt(hex.substring(2, 3), 16) * 17;
            } else {
                int offset = 0;
                if (hex.length() == 8) {
                    a = Integer.parseInt(hex.substring(0, 2), 16);
                    offset = 2;
                }
                r = Integer.parseInt(hex.substring(offset, offset + 2), 16);
                g = Integer.parseInt(hex.substring(offset + 2, offset + 4), 16);
                b = Integer.parseInt(hex.substring(offset + 4, offset + 6), 16);
            }
        } else {
            String[] parts = value.split(",", -1);
            if (parts.length != 3) {
                throw new IllegalArgumentException("Enter red, green, blue (0–255).");
            }
            r = channel(parts[0]);
            g = channel(parts[1]);
            b = channel(parts[2]);
        }
        double rd = r / 255.0;
        double gd = g / 255.0;
        double bd = b / 255.0;
        double max = Math.max(rd, Math.max(gd, bd));
        double min = Math.min(rd, Math.min(gd, bd));
        double delta = max - min;
        double light = (max + min) / 2;
        double saturation = delta == 0 ? 0 : delta / (1 - Math.abs(2 * light - 1));
        double hue = 0;
        if (delta != 0) {
            if (max == rd) hue = ((gd - bd) / delta) % 6;
            else if (max == gd) hue = (bd - rd) / delta + 2;
            else hue = (rd - gd) / delta + 4;
            hue = (hue * 60 + 360) % 360;
        }
        String text = String.format(Locale.US,
                "HEX   #%02X%02X%02X\nARGB  #%02X%02X%02X%02X\n"
                        + "RGB   %d, %d, %d\nHSL   %.1f°, %.1f%%, %.1f%%\nAlpha %.1f%%",
                r, g, b, a, r, g, b, r, g, b,
                hue, saturation * 100, light * 100, a / 255.0 * 100);
        return new ColorValue((a << 24) | (r << 16) | (g << 8) | b, text);
    }

    private static int channel(String text) {
        int value = Integer.parseInt(text.trim());
        if (value < 0 || value > 255) {
            throw new IllegalArgumentException("RGB channels must be 0–255.");
        }
        return value;
    }
}
