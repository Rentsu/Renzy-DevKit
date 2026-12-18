#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
cpp="app/src/main/cpp"
src="app/src/main/java/com/renzy/devkit"
compiler=("${CXX:-g++}")
javac=(javac)
if ! command -v javac >/dev/null; then
    javac=(java -m jdk.compiler/com.sun.tools.javac.Main)
fi
"${compiler[@]}" -std=c++17 -O2 -Wall -Wextra -Wpedantic -Werror \
    -I"$cpp" "$cpp/devkit_core.cpp" tests/core_test.cpp -o "$tmp/core_test"
"${compiler[@]}" -std=c++17 -O2 -Wall -Wextra -Wpedantic -Werror \
    -I"$cpp" "$cpp/extra_core.cpp" tests/extra_core_test.cpp \
    -o "$tmp/extra_core_test"
"$tmp/extra_core_test"
"$tmp/core_test"
"${javac[@]}" -source 8 -target 8 -Xlint:-options -encoding UTF-8 -d "$tmp" \
    "$src/JavaTools.java" "$src/JsonFormatter.java" "$src/NativeCore.java" \
    "$src/DevKitTheme.java" "$src/ToolSpec.java" "$src/ExtraTools.java" \
    tests/JavaToolsTest.java tests/ExtraToolsTest.java
java -cp "$tmp" com.renzy.devkit.JavaToolsTest
java -cp "$tmp" com.renzy.devkit.ExtraToolsTest
"${javac[@]}" -d "$tmp" tests/ParseSources.java
java -cp "$tmp" ParseSources "$src/"*.java
python3 - <<'PY'
from pathlib import Path
import xml.etree.ElementTree as ET
files = sorted(Path("app/src/main").rglob("*.xml"))
for file in files:
    ET.parse(file)
print(f"XML files parsed: {len(files)}")
PY

python3 tests/ui_resources.py
