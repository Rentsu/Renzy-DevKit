#include "devkit_core.hpp"

#include <algorithm>
#include <cstdint>
#include <sstream>
#include <stdexcept>
#include <vector>

namespace renzy {
namespace devkit {
namespace {

const char* const kStandard = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
const char* const kUrlSafe = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
const char* const kDigits = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
const std::size_t kTextLimit = 128 * 1024;
const std::size_t kMaxLines = 400;
const std::size_t kMaxDigits = 256;

bool ascii_space(char ch) {
    return ch == ' ' || ch == '\t' || ch == '\r' || ch == '\n';
}

int digit_value(char ch) {
    if (ch >= '0' && ch <= '9') return ch - '0';
    if (ch >= 'A' && ch <= 'Z') return ch - 'A' + 10;
    if (ch >= 'a' && ch <= 'z') return ch - 'a' + 10;
    return -1;
}

std::string trimmed(const std::string& input) {
    std::size_t first = 0;
    std::size_t last = input.size();
    while (first < last && ascii_space(input[first])) ++first;
    while (last > first && ascii_space(input[last - 1])) --last;
    return input.substr(first, last - first);
}

std::vector<std::string> split_lines(const std::string& text) {
    std::vector<std::string> lines;
    if (text.empty()) return lines;
    std::size_t start = 0;
    while (start < text.size()) {
        std::size_t end = text.find('\n', start);
        if (end == std::string::npos) {
            lines.push_back(text.substr(start));
            break;
        }
        // Keep the newline in the token so final-newline changes are detected.
        lines.push_back(text.substr(start, end - start + 1));
        if (lines.size() > kMaxLines) {
            throw std::invalid_argument("Limit: 400 lines per text.");
        }
        start = end + 1;
    }
    if (lines.size() > kMaxLines) {
        throw std::invalid_argument("Limit: 400 lines per text.");
    }
    return lines;
}

void write_line(std::ostringstream& out, char sign, const std::string& line) {
    out << sign << ' ' << line;
    if (line.empty() || line.back() != '\n') {
        out << "\n\\ No newline at end of text\n";
    }
}

}  // namespace

std::string base64_encode(const std::string& input, bool url_safe) {
    if (input.size() > kTextLimit) {
        throw std::invalid_argument("Input exceeds 128 KiB.");
    }
    const char* alphabet = url_safe ? kUrlSafe : kStandard;
    std::string out;
    out.reserve((input.size() + 2) / 3 * 4);
    for (std::size_t i = 0; i < input.size(); i += 3) {
        const std::size_t remaining = input.size() - i;
        std::uint32_t n = static_cast<unsigned char>(input[i]) << 16;
        if (remaining > 1) {
            n |= static_cast<unsigned char>(input[i + 1]) << 8;
        }
        if (remaining > 2) n |= static_cast<unsigned char>(input[i + 2]);

        out += alphabet[(n >> 18) & 63];
        out += alphabet[(n >> 12) & 63];
        if (remaining > 1) out += alphabet[(n >> 6) & 63];
        else if (!url_safe) out += '=';
        if (remaining > 2) out += alphabet[n & 63];
        else if (!url_safe) out += '=';
    }
    return out;
}

std::string base64_decode(const std::string& input, bool url_safe) {
    if (input.size() > kTextLimit * 2) {
        throw std::invalid_argument("Encoded input exceeds 256 KiB.");
    }
    const std::string alphabet = url_safe ? kUrlSafe : kStandard;
    std::string clean;
    clean.reserve(input.size());
    for (char ch : input) {
        if (!ascii_space(ch)) clean += ch;
    }
    if (clean.empty()) return {};

    std::size_t payload = clean.find('=');
    if (payload == std::string::npos) payload = clean.size();
    std::size_t padding = clean.size() - payload;
    if (padding > 2 || payload % 4 == 1 ||
        (padding != 0 && (clean.size() % 4 != 0 ||
                         padding != (4 - payload % 4) % 4))) {
        throw std::invalid_argument("Invalid Base64 length or padding.");
    }
    if (padding == 0 && !url_safe && payload % 4 != 0) {
        throw std::invalid_argument("Standard Base64 requires padding.");
    }
    for (std::size_t i = payload; i < clean.size(); ++i) {
        if (clean[i] != '=') {
            throw std::invalid_argument("Invalid Base64 padding.");
        }
    }

    std::string out;
    out.reserve(payload / 4 * 3 + 2);
    std::uint32_t accumulator = 0;
    unsigned bits = 0;
    for (std::size_t i = 0; i < payload; ++i) {
        const auto index = alphabet.find(clean[i]);
        if (index == std::string::npos) {
            throw std::invalid_argument("Character is not in the selected Base64 alphabet.");
        }
        accumulator = (accumulator << 6) | static_cast<unsigned>(index);
        bits += 6;
        if (bits >= 8) {
            bits -= 8;
            out += static_cast<char>((accumulator >> bits) & 255);
        }
    }
    if (bits != 0 && (accumulator & ((1u << bits) - 1u)) != 0) {
        throw std::invalid_argument("Non-canonical Base64 tail bits.");
    }
    if (out.size() > kTextLimit) {
        throw std::invalid_argument("Decoded output exceeds 128 KiB.");
    }
    return out;
}

std::string convert_number(const std::string& input, int from_base, int to_base) {
    if (from_base < 2 || from_base > 36 || to_base < 2 || to_base > 36) {
        throw std::invalid_argument("Base must be between 2 and 36.");
    }
    if (input.size() > kMaxDigits + 16) {
        throw std::invalid_argument("Input exceeds 256 digits.");
    }

    std::string text = trimmed(input);
    std::size_t start = 0;
    bool negative = false;
    if (!text.empty() && (text[0] == '+' || text[0] == '-')) {
        negative = text[0] == '-';
        ++start;
    }
    if (text.size() >= start + 2 && text[start] == '0') {
        char prefix = text[start + 1];
        bool matched = (from_base == 16 && (prefix == 'x' || prefix == 'X')) ||
                       (from_base == 2 && (prefix == 'b' || prefix == 'B')) ||
                       (from_base == 8 && (prefix == 'o' || prefix == 'O'));
        if (matched) start += 2;
    }
    if (start >= text.size() || text.size() - start > kMaxDigits) {
        throw std::invalid_argument("Enter between 1 and 256 digits.");
    }

    // Destination-base digits, least significant first. No machine-word
    // integer overflow even for large (256-digit) input.
    std::vector<int> value(1, 0);
    for (std::size_t i = start; i < text.size(); ++i) {
        int carry = digit_value(text[i]);
        if (carry < 0 || carry >= from_base) {
            throw std::invalid_argument("Digit is invalid for the selected input base.");
        }
        for (int& digit : value) {
            int expanded = digit * from_base + carry;
            digit = expanded % to_base;
            carry = expanded / to_base;
        }
        while (carry > 0) {
            value.push_back(carry % to_base);
            carry /= to_base;
        }
    }

    while (value.size() > 1 && value.back() == 0) value.pop_back();
    std::string out;
    if (negative && !(value.size() == 1 && value.front() == 0)) out += '-';
    for (auto it = value.rbegin(); it != value.rend(); ++it) {
        out += kDigits[*it];
    }
    return out;
}

std::string line_diff(const std::string& before, const std::string& after) {
    if (before.size() > kTextLimit || after.size() > kTextLimit) {
        throw std::invalid_argument("Limit: 128 KiB per text.");
    }
    const auto a = split_lines(before);
    const auto b = split_lines(after);
    if (a == b) {
        return "Identical\n" + std::to_string(a.size()) + " line(s)";
    }
    const std::size_t cols = b.size() + 1;
    std::vector<unsigned> dp((a.size() + 1) * cols, 0);
    auto cell = [&](std::size_t i, std::size_t j) -> unsigned& {
        return dp[i * cols + j];
    };
    for (std::size_t i = a.size(); i-- > 0;) {
        for (std::size_t j = b.size(); j-- > 0;) {
            cell(i, j) = a[i] == b[j]
                ? 1 + cell(i + 1, j + 1)
                : std::max(cell(i + 1, j), cell(i, j + 1));
        }
    }
    std::ostringstream out;
    const unsigned common = cell(0, 0);
    out << (a.size() - common) << " removed / "
        << (b.size() - common) << " added\n\n";
    std::size_t i = 0;
    std::size_t j = 0;
    while (i < a.size() || j < b.size()) {
        if (i < a.size() && j < b.size() && a[i] == b[j]) {
            write_line(out, ' ', a[i++]);
            ++j;
        } else if (j == b.size() ||
                   (i < a.size() && cell(i + 1, j) >= cell(i, j + 1))) {
            write_line(out, '-', a[i++]);
        } else {
            write_line(out, '+', b[j++]);
        }
    }
    return out.str();
}

}  // namespace devkit
}  // namespace renzy
