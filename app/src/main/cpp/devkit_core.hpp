#ifndef RENZY_DEVKIT_CORE_HPP
#define RENZY_DEVKIT_CORE_HPP

#include <string>

namespace renzy {
namespace devkit {

std::string base64_encode(const std::string& input, bool url_safe);
std::string base64_decode(const std::string& input, bool url_safe);

std::string convert_number(const std::string& input, int from_base,
                           int to_base);

// Line-oriented comparison; bounded input and dynamic-programming table.
std::string line_diff(const std::string& before, const std::string& after);

}  // namespace devkit
}  // namespace renzy

#endif
