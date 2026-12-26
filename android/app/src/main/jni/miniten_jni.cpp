#include <jni.h>
#include <android/log.h>
#include <EGL/egl.h>
#include <GLES3/gl3.h>
#include <dlfcn.h>
#include <fcntl.h>
#include <unistd.h>
#include <stdlib.h>
#include <fstream>
#include <sstream>
#include <string>

#define LOG_TAG "MinitenNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

#if defined(__aarch64__)
static constexpr const char* kCompiledAbi = "arm64-v8a";
#elif defined(__arm__)
static constexpr const char* kCompiledAbi = "armeabi-v7a";
#elif defined(__x86_64__)
static constexpr const char* kCompiledAbi = "x86_64";
#elif defined(__i386__)
static constexpr const char* kCompiledAbi = "x86";
#else
static constexpr const char* kCompiledAbi = "unknown";
#endif

static std::string jstringToStd(JNIEnv* env, jstring input) {
    if (input == nullptr) return "";
    const char* chars = env->GetStringUTFChars(input, nullptr);
    if (chars == nullptr) return "";
    std::string result(chars);
    env->ReleaseStringUTFChars(input, chars);
    return result;
}

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_miniten_launcher_core_MinitenNativeBridge_nativeGetCompiledAbi(
    JNIEnv* env,
    jobject /* thiz */
) {
    return env->NewStringUTF(kCompiledAbi);
}

JNIEXPORT jstring JNICALL
Java_com_miniten_launcher_core_MinitenNativeBridge_nativeProbeSharedLibrary(
    JNIEnv* env,
    jobject /* thiz */,
    jstring pathOrName
) {
    const std::string target = jstringToStd(env, pathOrName);
    if (target.empty()) {
        return env->NewStringUTF("ERROR: Empty library name");
    }

    dlerror(); // clear stale error state
    void* handle = dlopen(target.c_str(), RTLD_NOW | RTLD_LOCAL);
    if (handle == nullptr) {
        const char* err = dlerror();
        std::string message = "MISSING: ";
        message += (err != nullptr) ? err : "dlopen returned null";
        LOGI("Probe failed for %s -> %s", target.c_str(), message.c_str());
        return env->NewStringUTF(message.c_str());
    }

    LOGI("Probe succeeded for %s", target.c_str());
    dlclose(handle);
    return env->NewStringUTF("OK");
}

JNIEXPORT jint JNICALL
Java_com_miniten_launcher_core_MinitenNativeBridge_nativeRedirectStdio(
    JNIEnv* env,
    jobject /* thiz */,
    jstring logFilePath
) {
    const std::string path = jstringToStd(env, logFilePath);
    if (path.empty()) return -1;

    int fd = open(path.c_str(), O_WRONLY | O_CREAT | O_APPEND, 0600);
    if (fd < 0) {
        LOGE("Failed to open stdio log file: %s", path.c_str());
        return -2;
    }

    dup2(fd, STDOUT_FILENO);
    dup2(fd, STDERR_FILENO);
    close(fd);
    LOGI("Redirected stdout/stderr to %s", path.c_str());
    return 0;
}

JNIEXPORT jstring JNICALL
Java_com_miniten_launcher_core_MinitenNativeBridge_nativeInspectEgl(
    JNIEnv* env,
    jobject /* thiz */
) {
    EGLDisplay display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (display == EGL_NO_DISPLAY) {
        return env->NewStringUTF("ERROR: eglGetDisplay returned EGL_NO_DISPLAY");
    }

    EGLint major = 0;
    EGLint minor = 0;
    if (!eglInitialize(display, &major, &minor)) {
        return env->NewStringUTF("ERROR: eglInitialize failed");
    }

    const EGLint configAttribs[] = {
        EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT,
        EGL_SURFACE_TYPE, EGL_PBUFFER_BIT,
        EGL_NONE
    };
    EGLConfig config = nullptr;
    EGLint numConfigs = 0;
    const bool hasGles3 = eglChooseConfig(display, configAttribs, &config, 1, &numConfigs) == EGL_TRUE && numConfigs > 0;

    std::string summary = "EGL " + std::to_string(major) + "." + std::to_string(minor);
    summary += hasGles3 ? " | GLES3: supported" : " | GLES3: unavailable";

    eglTerminate(display);
    return env->NewStringUTF(summary.c_str());
}

/**
 * Checks whether the upstream Pojav/Amethyst native launcher library is staged and
 * exposes its expected entry symbol. Never simulates a JVM launch.
 */
JNIEXPORT jstring JNICALL
Java_com_miniten_launcher_core_MinitenNativeBridge_nativeVerifyPojavEntry(
    JNIEnv* env,
    jobject /* thiz */,
    jstring pojavLibraryPath
) {
    const std::string path = jstringToStd(env, pojavLibraryPath);
    dlerror();
    void* handle = dlopen(path.c_str(), RTLD_NOW | RTLD_GLOBAL);
    if (handle == nullptr) {
        const char* err = dlerror();
        std::string msg = "ERROR: Cannot load libpojavexec.so: ";
        msg += (err != nullptr) ? err : "unknown dlerror";
        return env->NewStringUTF(msg.c_str());
    }

    void* sym = dlsym(handle, "JNI_OnLoad");
    if (sym == nullptr) {
        dlclose(handle);
        return env->NewStringUTF("ERROR: libpojavexec.so loaded but JNI_OnLoad symbol is missing");
    }

    // Keep library loaded only for symbol presence check; actual launch requires full JRE + Surface binding.
    dlclose(handle);
    return env->NewStringUTF("OK: libpojavexec.so JNI_OnLoad verified");
}

JNIEXPORT jint JNICALL
Java_com_miniten_launcher_core_MinitenNativeBridge_nativeSetEnvVar(
    JNIEnv* env,
    jobject /* thiz */,
    jstring key,
    jstring value
) {
    const std::string k = jstringToStd(env, key);
    const std::string v = jstringToStd(env, value);
    if (k.empty()) return -1;
    return setenv(k.c_str(), v.c_str(), 1);
}

JNIEXPORT jstring JNICALL
Java_com_miniten_launcher_core_MinitenNativeBridge_nativeReadMemInfo(
    JNIEnv* env,
    jobject /* thiz */
) {
    std::ifstream file("/proc/meminfo");
    if (!file.is_open()) {
        return env->NewStringUTF("UNAVAILABLE");
    }
    std::string line;
    std::ostringstream out;
    int kept = 0;
    while (std::getline(file, line) && kept < 4) {
        if (line.rfind("MemTotal:", 0) == 0 ||
            line.rfind("MemAvailable:", 0) == 0 ||
            line.rfind("MemFree:", 0) == 0 ||
            line.rfind("SwapFree:", 0) == 0) {
            if (kept > 0) out << " | ";
            out << line;
            kept++;
        }
    }
    return env->NewStringUTF(out.str().c_str());
}

} // extern "C"
