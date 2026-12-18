#pragma once
#include <string>

namespace renzy::devkit {
std::string hex_encode(const std::string& input);
std::string hex_decode(const std::string& input);
std::string inspect_text(const std::string& input);
}
