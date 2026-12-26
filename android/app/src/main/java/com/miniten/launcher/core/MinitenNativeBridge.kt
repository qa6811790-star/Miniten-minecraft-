package com.miniten.launcher.core

/**
 * Kotlin JNI interface bound to app/src/main/jni/miniten_jni.cpp (libminiten_bridge.so).
 * Handles real ABI detection, POSIX dlopen/dlsym probing, stdio redirection, and EGL inspection.
 */
object MinitenNativeBridge {
    private const val LIB_NAME = "miniten_bridge"
    private var loaded = false
    private var loadError: String? = null

    fun load(): Result<Unit> {
        if (loaded) return Result.success(Unit)
        return try {
            System.loadLibrary(LIB_NAME)
            loaded = true
            loadError = null
            Result.success(Unit)
        } catch (err: UnsatisfiedLinkError) {
            loadError = err.message ?: "UnsatisfiedLinkError loading lib$LIB_NAME.so"
            Result.failure(err)
        }
    }

    val isLoaded: Boolean get() = loaded
    val lastLoadError: String? get() = loadError

    @JvmStatic
    external fun nativeGetCompiledAbi(): String

    @JvmStatic
    external fun nativeProbeSharedLibrary(pathOrName: String): String

    @JvmStatic
    external fun nativeRedirectStdio(logFilePath: String): Int

    @JvmStatic
    external fun nativeInspectEgl(): String

    @JvmStatic
    external fun nativeVerifyPojavEntry(pojavLibraryPath: String): String

    @JvmStatic
    external fun nativeSetEnvVar(key: String, value: String): Int

    @JvmStatic
    external fun nativeReadMemInfo(): String
}
