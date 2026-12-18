package com.renzy.devkit;

enum ToolSpec {
    JSON("JSON formatter", "Pretty-print, minify, validate", "Text", false),
    BASE64("Base64", "Encode and decode UTF-8", "Encoding", true),
    REGEX("Regex tester", "Find matches and capture groups", "Text", false),
    NUMBER("Number bases", "Binary, decimal, hex and more", "Conversion", true),
    DIFF("Text compare", "Compare text line by line", "Text", true),
    HASH("Hash calculator", "Hash text or a local file", "Verification", false),
    UUID("UUID generator", "Generate random UUID v4", "Generation", false),
    COLOR("Color converter", "HEX, RGB, ARGB and HSL", "Design", false),
    URL("URL encoder", "Percent encode and decode", "Encoding", false),
    TIMESTAMP("Unix timestamp", "Epoch seconds, milliseconds and UTC", "Conversion", false),
    JWT("JWT decoder", "Inspect header and payload offline", "Verification", false),
    HTML("HTML escape", "Escape and unescape common entities", "Encoding", false),
    INSPECT("Text inspector", "Count bytes, code points, tokens and lines", "Text", true),
    HEX("Hex converter", "Convert UTF-8 text and hexadecimal bytes", "Encoding", true);

    final String title;
    final String description;
    final String category;
    final boolean nativeTool;

    ToolSpec(String title, String description,
             String category, boolean nativeTool) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.nativeTool = nativeTool;
    }
}
