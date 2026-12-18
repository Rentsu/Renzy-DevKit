#include <jni.h>

#include "devkit_core.hpp"
#include "extra_core.hpp"

#include <exception>
#include <stdexcept>
#include <string>

namespace {

std::string read_bytes(JNIEnv* env, jbyteArray array) {
    if (!array) throw std::invalid_argument("Missing input.");
    const jsize length = env->GetArrayLength(array);
    if (length > 393216) {
        throw std::invalid_argument("Native input exceeds 384 KiB.");
    }
    std::string result(static_cast<std::size_t>(length), '\0');
    if (length > 0) {
        env->GetByteArrayRegion(array, 0, length,
                                reinterpret_cast<jbyte*>(&result[0]));
    }
    if (env->ExceptionCheck()) throw std::runtime_error("JNI input failed.");
    return result;
}

jbyteArray write_bytes(JNIEnv* env, const std::string& value) {
    auto result = env->NewByteArray(static_cast<jsize>(value.size()));
    if (result && !value.empty()) {
        env->SetByteArrayRegion(result, 0, static_cast<jsize>(value.size()),
                               reinterpret_cast<const jbyte*>(value.data()));
    }
    return result;
}

void fail(JNIEnv* env, const char* message) {
    if (env->ExceptionCheck()) return;
    jclass kind = env->FindClass("java/lang/IllegalArgumentException");
    if (kind) env->ThrowNew(kind, message);
}

}  // namespace

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_renzy_devkit_NativeCore_runNative(
        JNIEnv* env, jclass, jint tool, jbyteArray input,
        jbyteArray second, jint option_a, jint option_b) {
    try {
        using namespace renzy::devkit;
        std::string data = read_bytes(env, input);
        std::string result;
        switch (tool) {
            case 0:
                result = base64_encode(data, option_a != 0);
                break;
            case 1:
                result = base64_decode(data, option_a != 0);
                break;
            case 2:
                result = convert_number(data, option_a, option_b);
                break;
            case 3:
                result = line_diff(data, read_bytes(env, second));
                break;
            case 4:
                result = inspect_text(data);
                break;
            case 5:
                result = hex_encode(data);
                break;
            case 6:
                result = hex_decode(data);
                break;
            default:
                throw std::invalid_argument("Unknown native tool.");
        }
        return write_bytes(env, result);
    } catch (const std::exception& error) {
        fail(env, error.what());
    } catch (...) {
        fail(env, "Unexpected native error.");
    }
    return nullptr;
}
