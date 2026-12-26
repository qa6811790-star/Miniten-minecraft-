package com.miniten.launcher.core

import android.content.Context
import android.content.pm.PackageManager
import com.miniten.launcher.settings.RendererOption
import java.io.File

/**
 * Checks real native library presence inside nativeLibraryDir and Android Vulkan
 * capability before declaring any graphics translation renderer ready.
 */
data class RendererAvailability(
    val option: RendererOption,
    val nativeLibraryName: String,
    val isLibraryBundled: Boolean,
    val hardwareSupported: Boolean,
    val environmentVars: Map<String, String>,
    val statusReason: String
) {
    val isUsable: Boolean get() = isLibraryBundled && hardwareSupported
}

object RendererRegistry {
    fun inspect(context: Context, option: RendererOption): RendererAvailability {
        val nativeDir = File(context.applicationInfo.nativeLibraryDir)
        val hasVulkan = context.packageManager.hasSystemFeature(
            PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL,
            1
        )

        val (libName, hwOk, env) = when (option) {
            RendererOption.GL4ES -> Triple(
                "libgl4es_114.so",
                true,
                mapOf(
                    "POJAV_RENDERER" to "opengles2",
                    "LIBGL_ES" to "2",
                    "LIBGL_MIPMAP" to "3",
                    "LIBGL_NOERROR" to "1"
                )
            )
            RendererOption.ZINK -> Triple(
                "libOSMesa.so",
                hasVulkan,
                mapOf(
                    "POJAV_RENDERER" to "vulkan_zink",
                    "GALLIUM_DRIVER" to "zink",
                    "MESA_GL_VERSION_OVERRIDE" to "4.6",
                    "MESA_GLSL_VERSION_OVERRIDE" to "460"
                )
            )
            RendererOption.ANGLE -> Triple(
                "libtinywrapper.so",
                true,
                mapOf(
                    "POJAV_RENDERER" to "opengles3_desktopgl_angle_vulkan"
                )
            )
            RendererOption.VULKAN_MOD -> Triple(
                "libmobileglues.so",
                true,
                mapOf(
                    "POJAV_RENDERER" to "mobileglues",
                    "MG_DIR_PATH" to File(context.filesDir, "mobileglues").absolutePath
                )
            )
        }

        val bundled = if (option == RendererOption.GL4ES) {
            File(nativeDir, "libgl4es_114.so").exists() || File(nativeDir, "libGL.so").exists()
        } else {
            File(nativeDir, libName).exists()
        }
        val actualLibName = if (option == RendererOption.GL4ES &&
            !File(nativeDir, "libgl4es_114.so").exists() &&
            File(nativeDir, "libGL.so").exists()
        ) "libGL.so" else libName
        val reason = when {
            !hwOk -> "Device does not advertise required Vulkan 1.1+ hardware feature."
            !bundled -> "Missing native library $libName${if (option == RendererOption.GL4ES) " (or libGL.so)" else ""} in jniLibs (${nativeDir.absolutePath})."
            else -> "Ready ($actualLibName found)."
        }

        return RendererAvailability(
            option = option,
            nativeLibraryName = actualLibName,
            isLibraryBundled = bundled,
            hardwareSupported = hwOk,
            environmentVars = env,
            statusReason = reason
        )
    }

    fun inspectAll(context: Context): List<RendererAvailability> =
        RendererOption.entries.map { inspect(context, it) }
}
