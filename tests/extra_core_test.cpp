#include "extra_core.hpp"

#include <iostream>
#include <stdexcept>
#include <string>

using namespace renzy::devkit;

namespace {
int checks = 0;

void check(bool result, const char* label) {
    ++checks;
    if (!result) throw std::runtime_error(label);
}

template <typename F>
void rejects(F action, const char* label) {
    try {
        action();
    } catch (const std::invalid_argument&) {
        check(true, label);
        return;
    }
    check(false, label);
}
}

int main() {
    check(hex_encode(std::string("A\0Z", 3)) == "41 00 5A", "encode binary");
    check(hex_decode("41 00 5a") == std::string("A\0Z", 3), "decode binary");
    check(hex_encode("\xC3\xA9") == "C3 A9", "UTF-8 bytes");
    check(hex_decode("").empty(), "empty hex");
    rejects([] { hex_decode("F"); }, "odd hex digits");
    rejects([] { hex_decode("00 ZZ"); }, "invalid hex digits");

    std::string report = inspect_text("hi \xF0\x9F\x8C\x99\n");
    check(report.find("Bytes: 8") != std::string::npos, "bytes");
    check(report.find("Unicode code points: 5") != std::string::npos,
          "Unicode characters");
    check(report.find("Tokens: 2") != std::string::npos, "whitespace tokens");
    check(report.find("Lines: 1") != std::string::npos, "lines");
    check(inspect_text("").find("Lines: 0") != std::string::npos,
          "empty input");
    check(inspect_text("a\n\n").find("Lines: 2") != std::string::npos,
          "trailing newline");
    rejects([] { inspect_text(std::string(131073, 'x')); },
            "input size limit");

    std::cout << "Extra C++ assertions passed: " << checks << '\n';
}
