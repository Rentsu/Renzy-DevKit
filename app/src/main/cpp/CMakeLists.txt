cmake_minimum_required(VERSION 3.18)
project(renzy_devkit LANGUAGES CXX)

add_library(renzy_devkit SHARED devkit_core.cpp extra_core.cpp native_bridge.cpp)
set_target_properties(renzy_devkit PROPERTIES
    CXX_STANDARD 17
    CXX_STANDARD_REQUIRED YES
    CXX_EXTENSIONS NO
)
target_compile_options(renzy_devkit PRIVATE -Wall -Wextra -Wpedantic)
