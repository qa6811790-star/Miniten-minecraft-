package com.miniten.launcher.core

import android.view.Surface

/**
 * JNI boundary matching AngelAuraMC/Amethyst-Android (LGPL-3.0) libpojavexec.so entry points.
 * Safely reports UnsatisfiedLinkError if native ARM64 binaries have not yet been staged in jniLibs.
 */
object PojavNativeBridge {
    const val CORE_LIBRARY_NAME = "pojavexec"

    private var loaded: Boolean = false
    private var loadFailureReason: String? = null

    fun ensureLoaded(): Result<Unit> {
        if (loaded) return Result.success(Unit)
        return try {
            System.loadLibrary(CORE_LIBRARY_NAME)
            loaded = true
            loadFailureReason = null
            Result.success(Unit)
        } catch (err: UnsatisfiedLinkError) {
            val msg = "Native library lib${CORE_LIBRARY_NAME}.so is not bundled in this build (${err.message})."
            loadFailureReason = msg
            Result.failure(err)
        }
    }

    fun statusMessage(): String =
        if (loaded) "lib$CORE_LIBRARY_NAME.so loaded"
        else loadFailureReason ?: "lib$CORE_LIBRARY_NAME.so not yet staged in jniLibs/arm64-v8a/"

    @JvmStatic
    external fun nativeInitRuntime(runtimeHome: String, gameDir: String): Int

    @JvmStatic
    external fun nativeRedirectStdio(logFilePath: String): Int

    @JvmStatic
    external fun nativeAttachSurface(surface: Surface, width: Int, height: Int): Unit

    @JvmStatic
    external fun nativeDetachSurface(): Unit

    @JvmStatic
    external fun nativeLaunchJvm(
        libJliPath: String,
        jvmArgs: Array<String>,
        mainClass: String,
        gameArgs: Array<String>
    ): Int

    @JvmStatic
    external fun nativeSendKey(keyCode: Int, isDown: Boolean, modifiers: Int): Unit

    @JvmStatic
    external fun nativeSendMouseButton(button: Int, isDown: Boolean, modifiers: Int): Unit

    @JvmStatic
    external fun nativeSendCursor(x: Double, y: Double): Unit

    @JvmStatic
    external fun nativeSetWindowSize(width: Int, height: Int): Unit
}
