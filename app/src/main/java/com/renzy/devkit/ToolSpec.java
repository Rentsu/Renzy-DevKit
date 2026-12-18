package com.renzy.devkit;

enum ToolSpec {
    JSON("JSON formatter", "{ }", "Pretty-print, minify, validate", "Text", false),
    BASE64("Base64", "64", "Encode and decode UTF-8", "Encoding", true),
    REGEX("Regex tester", ".*", "Find matches and capture groups", "Text", false),
    NUMBER("Number bases", "0x", "Binary, decimal, hex and more", "Conversion", true),
    DIFF("Text compare", "±", "Compare text line by line", "Text", true),
    HASH("Hash calculator", "#", "Hash text or a local file", "Verification", false),
    UUID("UUID generator", "ID", "Generate random UUID v4", "Generation", false),
    COLOR("Color converter", "◈", "HEX, RGB, ARGB and HSL", "Design", false);

    final String title;
    final String symbol;
    final String description;
    final String category;
    final boolean nativeTool;

    ToolSpec(String title, String symbol, String description,
             String category, boolean nativeTool) {
        this.title = title;
        this.symbol = symbol;
        this.description = description;
        this.category = category;
        this.nativeTool = nativeTool;
    }
}
