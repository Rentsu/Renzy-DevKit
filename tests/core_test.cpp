#include "devkit_core.hpp"

#include <cstdint>
#include <iostream>
#include <random>
#include <stdexcept>
#include <string>
#include <vector>

using namespace renzy::devkit;

namespace {
unsigned checks = 0;

void check(bool condition, const std::string& description) {
    ++checks;
    if (!condition) {
        throw std::runtime_error("Failed: " + description);
    }
}

template <typename F>
void rejects(F action, const std::string& description) {
    try {
        action();
    } catch (const std::invalid_argument&) {
        check(true, description);
        return;
    }
    check(false, description);
}

std::string represent(std::uint64_t value, unsigned base) {
    static const char* digits = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    std::string result;
    do {
        result.insert(result.begin(), digits[value % base]);
        value /= base;
    } while (value != 0);
    return result;
}
}

int main() {
    const std::vector<std::string> inputs = {
        "", "f", "fo", "foo", "foob", "fooba", "foobar"
    };
    const std::vector<std::string> encoded = {
        "", "Zg==", "Zm8=", "Zm9v", "Zm9vYg==", "Zm9vYmE=", "Zm9vYmFy"
    };
    for (std::size_t i = 0; i < inputs.size(); ++i) {
        check(base64_encode(inputs[i], false) == encoded[i], "RFC vector encode");
        check(base64_decode(encoded[i], false) == inputs[i], "RFC vector decode");
    }
    std::mt19937_64 random(20261218);
    for (int i = 0; i < 1200; ++i) {
        std::string binary(random() % 513, '\0');
        for (char& ch : binary) ch = static_cast<char>(random() & 255);
        for (bool url : {false, true}) {
            const auto text = base64_encode(binary, url);
            check(base64_decode(text, url) == binary, "random binary round trip");
        }
    }
    check(base64_encode("\xfb\xff", true) == "-_8", "URL alphabet");
    check(base64_decode(" Z m 8 =\n", false) == "fo", "whitespace");
    for (const auto* invalid : {"A", "Zg=", "Zg===", "Zg=A", "Zh==", "Zm9=",
                                "%%%%", "Zg", "====", "-_8="}) {
        rejects([&] { base64_decode(invalid, false); }, "invalid standard encoding");
    }
    rejects([] { base64_decode("Zh", true); }, "invalid URL tail bits");
    const std::string largest(128 * 1024, 'a');
    check(base64_decode(base64_encode(largest, false), false) == largest,
          "maximum size");
    rejects([&] { base64_encode(largest + "x", false); }, "size limit");

    for (int from = 2; from <= 36; ++from) {
        for (int to = 2; to <= 36; ++to) {
            for (int i = 0; i < 5; ++i) {
                const std::uint64_t value = random();
                check(convert_number(represent(value, from), from, to)
                      == represent(value, to), "all base pairs");
            }
        }
    }
    check(convert_number(" -0xFF ", 16, 10) == "-255", "signed prefix");
    check(convert_number("000", 10, 2) == "0", "leading zeros");
    check(convert_number("-0", 10, 16) == "0", "negative zero");
    check(convert_number("18446744073709551616", 10, 16)
          == "10000000000000000", "larger than uint64");
    check(convert_number(std::string(256, 'F'), 16, 2)
          == std::string(1024, '1'), "256 digit conversion");
    rejects([] { convert_number("2", 2, 10); }, "bad digit");
    rejects([] { convert_number("0x", 16, 10); }, "empty prefix");
    rejects([] { convert_number("1", 1, 10); }, "bad base");
    rejects([] { convert_number(std::string(257, '1'), 10, 2); }, "digit limit");

    check(line_diff("", "") == "Identical\n0 line(s)", "empty diff");
    check(line_diff("a\n", "a\n") == "Identical\n1 line(s)", "equal diff");
    check(line_diff("a\n", "b\n") == "1 removed / 1 added\n\n- a\n+ b\n",
          "replacement");
    check(line_diff("", "b\n") == "0 removed / 1 added\n\n+ b\n",
          "insert");
    check(line_diff("a\n", "") == "1 removed / 0 added\n\n- a\n",
          "delete");
    check(line_diff("a", "a\n").find("No newline") != std::string::npos,
          "final newline difference");
    std::string many;
    for (int i = 0; i < 400; ++i) many += "a\n";
    check(line_diff(many, many) == "Identical\n400 line(s)", "line limit");
    rejects([&] { line_diff(many + "a", ""); }, "too many lines");
    rejects([&] { line_diff(largest + "x", ""); }, "too much text");

    std::cout << "C++ assertions passed: " << checks << '\n';
}
