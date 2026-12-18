LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := renzy_devkit
LOCAL_SRC_FILES := devkit_core.cpp extra_core.cpp native_bridge.cpp
LOCAL_CPPFLAGS := -std=c++17 -Wall -Wextra -Wpedantic -fexceptions
include $(BUILD_SHARED_LIBRARY)
