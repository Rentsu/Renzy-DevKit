package com.renzy.devkit;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/** Narrow byte-array JNI interface: UTF-8 strings never use modified UTF-8. */
public final class NativeCore {
    private static final boolean AVAILABLE;

    static {
        boolean loaded;
        try {
            System.loadLibrary("renzy_devkit");
            loaded = true;
        } catch (LinkageError error) {
            loaded = false;
        }
        AVAILABLE = loaded;
    }

    private NativeCore() {
    }

    public static boolean available() {
        return AVAILABLE;
    }

    public static String base64(String text, boolean decode, boolean urlSafe)
            throws CharacterCodingException {
        return strictUtf8(run(
                decode ? 1 : 0,
                text, "", urlSafe ? 1 : 0, 0
        ));
    }

    public static String decodeBase64Hex(String text, boolean urlSafe) {
        return JavaTools.hex(run(1, text, "", urlSafe ? 1 : 0, 0));
    }

    public static String convertNumber(String text, int from, int to)
            throws CharacterCodingException {
        return strictUtf8(run(2, text, "", from, to));
    }

    public static String compare(String before, String after)
            throws CharacterCodingException {
        return strictUtf8(run(3, before, after, 0, 0));
    }

    public static String inspect(String text) throws CharacterCodingException {
        return strictUtf8(run(4, text, "", 0, 0));
    }

    public static String hex(String text, boolean decode)
            throws CharacterCodingException {
        return strictUtf8(run(decode ? 6 : 5, text, "", 0, 0));
    }

    private static byte[] run(
            int tool, String input, String second, int first, int last
    ) {
        if (!AVAILABLE) {
            throw new IllegalStateException(
                    "Native engine unavailable. Build the app with its NDK libraries."
            );
        }
        return runNative(tool, input.getBytes(StandardCharsets.UTF_8),
                second.getBytes(StandardCharsets.UTF_8), first, last);
    }

    private static String strictUtf8(byte[] bytes)
            throws CharacterCodingException {
        return StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString();
    }

    private static native byte[] runNative(
            int tool, byte[] input, byte[] second, int first, int last
    );
}
