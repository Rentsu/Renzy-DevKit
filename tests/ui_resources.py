"""Validate icon resources and UI wiring without requiring an Android SDK."""

from pathlib import Path
import re
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "app" / "src" / "main"
ANDROID = "{http://schemas.android.com/apk/res/android}"
checks = 0


def check(condition, name):
    global checks
    checks += 1
    if not condition:
        raise AssertionError(name)


drawables = {
    path.stem: path
    for path in (MAIN / "res" / "drawable").glob("*.xml")
}
java = {
    path.stem: path.read_text(encoding="utf-8")
    for path in (MAIN / "java").rglob("*.java")
}
references = set(
    re.findall(r"R\.drawable\.(\w+)", "\n".join(java.values()))
)
expected = {
    "ic_back", "ic_settings", "ic_check", "ic_chevron_right",
    "ic_chevron_down", "ic_search", "ic_copy", "ic_json",
    "ic_base64", "ic_regex", "ic_number", "ic_diff",
    "ic_hash", "ic_uuid", "ic_color", "ic_devkit",
    "ic_url", "ic_timestamp", "ic_jwt", "ic_html", "ic_inspect", "ic_hex",
}
check(references == expected, "all expected icon references")
for name in sorted(references):
    check(name in drawables, f"resource exists: {name}")
    root = ET.parse(drawables[name]).getroot()
    check(root.tag == "vector", f"vector resource: {name}")
    size = "108" if name == "ic_devkit" else "24"
    check(root.attrib[ANDROID + "width"] == size + "dp", f"icon width: {name}")
    check(root.attrib[ANDROID + "height"] == size + "dp", f"icon height: {name}")
    check(root.attrib[ANDROID + "viewportWidth"] == size, f"viewport width: {name}")
    check(root.attrib[ANDROID + "viewportHeight"] == size, f"viewport height: {name}")
    paths = root.findall("path")
    check(bool(paths), f"path exists: {name}")
    for path in paths:
        check(bool(path.attrib[ANDROID + "pathData"].strip()), f"path data: {name}")
        if name != "ic_devkit":
            check(path.attrib[ANDROID + "strokeWidth"] == "1.8",
                  f"uniform icon stroke: {name}")

spec = java["ToolSpec"]
check("final String symbol" not in spec, "no glyph placeholders in tool spec")
for kind in ["JSON", "BASE64", "REGEX", "NUMBER", "DIFF", "HASH", "UUID", "COLOR",
             "URL", "TIMESTAMP", "JWT", "HTML", "INSPECT", "HEX"]:
    check(f"case {kind}: resource = R.drawable.ic_{kind.lower()};" in java["DevKitUi"],
          f"tool mapped: {kind}")
check("button.setContentDescription(label)" in java["DevKitUi"], "accessible icon buttons")
check("button.setMinimumHeight(dp(48))" in java["DevKitUi"], "minimum touch target")
check("resultCount.setText(toolCount(populate(grid, search)))" in java["MainActivity"],
      "visible result count")
check("Build 003" in java["MainActivity"], "visible build")
check("versionCode 3" in (ROOT / "app" / "build.gradle").read_text(), "version code")
check("versionName '0.1.2'" in (ROOT / "app" / "build.gradle").read_text(), "version name")
print(f"Static UI/resource checks passed: {checks}")
