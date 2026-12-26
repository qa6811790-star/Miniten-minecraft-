package com.miniten.launcher.core

import android.content.Context
import android.content.pm.PackageManager
import com.miniten.launcher.settings.RendererOption

data class GraphicsEnvironmentReport(
    val eglProbeSummary: String,
    val supportsOpenGlEs3: Boolean,
    val supportsVulkan11: Boolean,
    val selectedRenderer: RendererAvailability,
    val recommendedOption: RendererOption
)

/**
 * Coordinates EGL/OpenGL ES 3.0+ capability probing and Vulkan hardware checks
 * to guard renderer initialization on ARM64 Android GPUs.
 */
object GraphicsSurfaceController {
    fun inspect(context: Context, selectedOption: RendererOption): GraphicsEnvironmentReport {
        val eglSummary = if (MinitenNativeBridge.load().isSuccess) {
            runCatching { MinitenNativeBridge.nativeInspectEgl() }
                .getOrElse { "EGL probe failed: ${it.message}" }
        } else {
            "Native bridge not loaded; using Android PackageManager fallback"
        }

        val pm = context.packageManager
        val hasGles3 = eglSummary.contains("GLES3: supported") ||
            pm.systemAvailableFeatures.any { f ->
                f.name == null && f.reqGlEsVersion >= 0x00030000
            }
        val hasVulkan11 = pm.hasSystemFeature(
            PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL,
            1
        )

        val selected = RendererRegistry.inspect(context, selectedOption)
        val recommended = when {
            RendererRegistry.inspect(context, RendererOption.VULKAN_MOD).isUsable -> RendererOption.VULKAN_MOD
            RendererRegistry.inspect(context, RendererOption.GL4ES).isUsable -> RendererOption.GL4ES
            hasVulkan11 && RendererRegistry.inspect(context, RendererOption.ZINK).isUsable -> RendererOption.ZINK
            else -> RendererOption.GL4ES
        }

        return GraphicsEnvironmentReport(
            eglProbeSummary = eglSummary,
            supportsOpenGlEs3 = hasGles3,
            supportsVulkan11 = hasVulkan11,
            selectedRenderer = selected,
            recommendedOption = recommended
        )
    }
}
