# Renzy DevKit

An offline Android toolbox for developers.

**v0.1.2 · Build 003** · Java 8 · C++17 · Android 8.0+

## Tools

| Utility | Capabilities | Engine |
| --- | --- | --- |
| JSON formatter | Format, minify, validate | Java |
| Base64 | Standard / URL-safe; UTF-8 and hex output | C++ |
| Regex tester | Matches, groups, case and multiline flags | Java |
| Number bases | Signed integer conversion, bases 2–36 | C++ |
| Text compare | Line differences, final-newline detection | C++ |
| Hash calculator | SHA-256, SHA-512 and SHA-1; text or file | Java |
| UUID generator | 1–100 random version 4 UUIDs | Java |
| Color converter | RGB picker, HEX, ARGB, RGB and HSL output | Java |

Nine appearance palettes, native vector icons, adaptive equal-height
tool cards, searchable tool grid, selectable results and clipboard copying. No Internet permission or external runtime libraries.

## Build

### CodeAssist

Clone this repository, open the project and build with a compatible
Android SDK and NDK. The main project uses Gradle and CMake; classic
ndk-build configuration is included in the C++ directory.
CodeAssist build compatibility is pending on-device verification.

### Android Studio

Open this directory as an Android project. Use JDK 17, Gradle 8.7,
Android Gradle Plugin 8.5.2, SDK 34, NDK 26.3.11579264 and CMake 3.22.1.
Sync the project and build the debug APK. Configure your own signing
credentials for release builds.

Native builds target ARMv7, ARM64, x86 and x86_64. No Gradle wrapper or
precompiled binaries are bundled.

### AIDE / ndk-build

Use the separate AIDE source archive, or generate one using:

```sh
python3 tools/export_aide.py /path/to/RenzyDevKit_AIDE.zip
```

Extract the archive, then open its Android project directory in AIDE.
The installed SDK and NDK must support SDK 34 and C++17. The classic
project contains `AndroidManifest.xml`, `src/`, `res/` and `jni/`.
Older AIDE toolchains may require adjustment; no device build was verified.

## Tests

```sh
bash tools/test.sh
```

Host checks: C++ core, Java tool logic, Java syntax and XML parsing.
A C++17 compiler, Java compiler (8+ for application tests, 17+ recommended
for the full script), and Python 3 are required.

## Notes

- Text inputs are not saved. Only the selected theme is persisted.
- File hashing uses the system document picker with read-only access.
- File providers may delay I/O. The UI has timeouts; cancellation of
  blocked provider calls and Android regex evaluation is best-effort.
  Regex and file hashing have isolated background workers.
- SHA-1 is provided for legacy checksum interoperability only.
- JSON formatting preserves numeric lexemes, order and duplicate names.
- Actual Android compilation, JNI loading and device testing are pending.

License selection is pending before public release.

### Build 003 additions

- URL component encoder/decoder (RFC 3986)
- Unix timestamp converter (UTC, seconds and milliseconds)
- JWT decoder (inspection only; no signature verification)
- HTML escape/unescape (common entities)
- Text inspector (UTF-8 bytes, code points, ASCII whitespace tokens, lines)
- Hex converter (UTF-8 text and hexadecimal bytes)

Android device verification remains pending.
