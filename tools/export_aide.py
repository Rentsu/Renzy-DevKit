#!/usr/bin/env python3
"""Export a classic AIDE Android project, including ndk-build sources."""

from pathlib import Path
import sys
import zipfile


def export(destination):
    root = Path(__file__).resolve().parents[1]
    main = root / "app" / "src" / "main"
    manifest = (main / "AndroidManifest.xml").read_text(encoding="utf-8")
    original = '<manifest xmlns:android="http://schemas.android.com/apk/res/android">'
    replacement = (
        '<manifest xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    package="com.renzy.devkit"\n'
        '    android:versionCode="2"\n'
        '    android:versionName="0.1.1">\n'
        '    <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="34"/>'
    )
    assert original in manifest
    manifest = manifest.replace(original, replacement, 1)

    with zipfile.ZipFile(destination, "w", zipfile.ZIP_DEFLATED) as archive:
        folder = "RenzyDevKit/"
        archive.writestr(folder + "AndroidManifest.xml", manifest)
        archive.writestr(folder + "project.properties", "target=android-34\n")
        for source, target in [("java", "src"), ("res", "res"), ("cpp", "jni")]:
            for file in sorted((main / source).rglob("*")):
                if file.is_file() and file.name != "CMakeLists.txt":
                    relative = file.relative_to(main / source).as_posix()
                    archive.write(file, folder + target + "/" + relative)
        archive.writestr(
            folder + "README.md",
            "# Renzy DevKit — AIDE\n\n"
            "v0.1.1 · Build 002\n\n"
            "Open this folder as a classic Android project in AIDE. "
            "SDK 34 and an NDK supporting C++17 are required. "
            "Use the native build configuration in jni/Android.mk and "
            "jni/Application.mk. No binaries are bundled.\n\n"
            "Actual AIDE compilation and device testing are pending. "
            "The Gradle source archive contains the host regression tests.\n\n"
            "License selection is pending before public release.\n",
        )


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Usage: export_aide.py OUTPUT.zip")
    export(Path(sys.argv[1]))
