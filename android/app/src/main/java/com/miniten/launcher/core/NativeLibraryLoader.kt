package com.miniten.launcher.core

import android.content.Context
import android.os.Build
import java.io.File

data class NativeLibraryReport(
    val primaryAbi: String,
    val isArm64: Boolean,
    val compiledBridgeAbi: String,
    val bridgeLoaded: Boolean,
    val nativeLibraryDir: String,
    val libraryStatuses: Map<String, String>
)

/**
 * Detects CPU ABI (prioritizing arm64-v8a), loads libminiten_bridge.so, and probes
 * real native shared library linkage via POSIX dlopen/dlsym.
 */
object NativeLibraryLoader {
    private val trackedLibraries = listOf(
        "libpojavexec.so",
        "libgl4es_114.so",
        "libmobileglues.so",
        "libOSMesa.so",
        "libopenal.so"
    )

    fun inspect(context: Context): NativeLibraryReport {
        val supportedAbis = Build.SUPPORTED_ABIS.toList()
        val primaryAbi = supportedAbis.firstOrNull() ?: "unknown"
        val isArm64 = supportedAbis.contains("arm64-v8a")
        val nativeDir = File(context.applicationInfo.nativeLibraryDir)

        val bridgeLoad = MinitenNativeBridge.load()
        val compiledAbi = if (bridgeLoad.isSuccess) {
            runCatching { MinitenNativeBridge.nativeGetCompiledAbi() }.getOrDefault("error")
        } else {
            "unavailable"
        }

        val statuses = LinkedHashMap<String, String>()
        trackedLibraries.forEach { libName ->
            val file = File(nativeDir, libName)
            statuses[libName] = when {
                !file.exists() -> "Missing (${file.absolutePath})"
                bridgeLoad.isSuccess -> {
                    runCatching { MinitenNativeBridge.nativeProbeSharedLibrary(file.absolutePath) }
                        .getOrElse { "Probe error: ${it.message}" }
                }
                else -> "Present on disk (${file.length()} bytes); native bridge not loaded"
            }
        }

        return NativeLibraryReport(
            primaryAbi = primaryAbi,
            isArm64 = isArm64,
            compiledBridgeAbi = compiledAbi,
            bridgeLoaded = bridgeLoad.isSuccess,
            nativeLibraryDir = nativeDir.absolutePath,
            libraryStatuses = statuses
        )
    }
}
