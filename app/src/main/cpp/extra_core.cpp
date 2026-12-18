#include "extra_core.hpp"
#include <stdexcept>

namespace renzy::devkit {
namespace {
bool space(unsigned char c) {
    return c == ' ' || c == '\t' || c == '\r' ||
           c == '\n' || c == '\f' || c == '\v';
}
int digit(unsigned char c) {
    if (c >= '0' && c <= '9') return c - '0';
    if (c >= 'A' && c <= 'F') return c - 'A' + 10;
    if (c >= 'a' && c <= 'f') return c - 'a' + 10;
    throw std::invalid_argument("Invalid hexadecimal digit.");
}
void limit(const std::string& input, std::size_t max) {
    if (input.size() > max)
        throw std::invalid_argument("Input exceeds size limit.");
}
}
std::string hex_encode(const std::string& input) {
    limit(input, 131072);
    const char* digits = "0123456789ABCDEF";
    std::string out;
    for (unsigned char c : input) {
        if (!out.empty()) out += ' ';
        out += digits[c >> 4];
        out += digits[c & 15];
    }
    return out;
}
std::string hex_decode(const std::string& input) {
    limit(input, 393216);
    std::string out;
    int high = -1;
    for (unsigned char c : input) {
        if (space(c)) continue;
        int n = digit(c);
        if (high < 0) high = n;
        else {
            out += static_cast<char>((high << 4) | n);
            high = -1;
        }
    }
    if (high >= 0) throw std::invalid_argument("Odd hexadecimal length.");
    limit(out, 131072);
    return out;
}
std::string inspect_text(const std::string& input) {
    limit(input, 131072);
    std::size_t points = 0, tokens = 0, lines = 0;
    bool in_token = false;
    for (unsigned char c : input) {
        if ((c & 0xC0) != 0x80) ++points;
        if (c == '\n') ++lines;
        if (space(c)) in_token = false;
        else if (!in_token) {
            ++tokens;
            in_token = true;
        }
    }
    if (!input.empty() && input.back() != '\n') ++lines;
    return "Bytes: " + std::to_string(input.size()) +
           "\nUnicode code points: " + std::to_string(points) +
           "\nTokens: " + std::to_string(tokens) +
           "\nLines: " + std::to_string(lines);
}
}
