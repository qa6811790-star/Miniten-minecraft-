package com.miniten.launcher.settings

import android.app.ActivityManager
import android.content.Context
import com.miniten.launcher.core.DiagnosticLogBuffer
import com.miniten.launcher.core.GraphicsSurfaceController
import com.miniten.launcher.core.LogSeverity
import java.io.File

data class RamSafetyReport(
    val totalDeviceRamMb: Int,
    val safeCeilingMb: Int,
    val requestedHeapMb: Int,
    val recommendedHeapMb: Int,
    val clampedHeapMb: Int,
    val warning: String?
)

data class RendererDiagnostics(
    val renderer: RendererOption,
    val supportsOpenGlEs3: Boolean,
    val supportsVulkan11: Boolean,
    val isNativeLibraryUsable: Boolean,
    val supportsModernShaders: Boolean,
    val note: String
)

/**
 * Persists performance settings directly into an instance's Minecraft Java options.txt
 * and calculates safe JVM heap ceilings based on actual Android ActivityManager RAM metrics.
 */
object PerformanceOptionsWriter {

    fun evaluateRamSafety(context: Context, requestedHeapMb: Int): RamSafetyReport {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val totalMb = (memInfo.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(1024)
        // Reserve ~35% of device RAM for Android OS, SurfaceFlinger, and GPU drivers.
        val safeCeilingMb = (totalMb * 0.65f).toInt().coerceIn(512, 8192)
        val recommendedMb = (totalMb * 0.45f).toInt().coerceIn(1024, 4096).coerceAtMost(safeCeilingMb)
        val clampedMb = requestedHeapMb.coerceIn(512, safeCeilingMb)

        val warning = if (requestedHeapMb > safeCeilingMb) {
            "Requested ${requestedHeapMb} MB exceeds safe 65% ceiling (${safeCeilingMb} MB of ${totalMb} MB total); clamped to prevent OOM kills."
        } else null

        return RamSafetyReport(
            totalDeviceRamMb = totalMb,
            safeCeilingMb = safeCeilingMb,
            requestedHeapMb = requestedHeapMb,
            recommendedHeapMb = recommendedMb,
            clampedHeapMb = clampedMb,
            warning = warning
        )
    }

    fun evaluateRendererCompatibility(
        context: Context,
        renderer: RendererOption
    ): RendererDiagnostics {
        val report = GraphicsSurfaceController.inspect(context, renderer)
        val usable = report.selectedRenderer.isUsable
        return when (renderer) {
            RendererOption.GL4ES -> RendererDiagnostics(
                renderer = renderer,
                supportsOpenGlEs3 = report.supportsOpenGlEs3,
                supportsVulkan11 = report.supportsVulkan11,
                isNativeLibraryUsable = usable,
                supportsModernShaders = false,
                note = "GL4ES offers broad vanilla compatibility, but modern GLSL 330/460 shaders typically fail to compile. ${report.selectedRenderer.statusReason}"
            )
            RendererOption.ZINK -> RendererDiagnostics(
                renderer = renderer,
                supportsOpenGlEs3 = report.supportsOpenGlEs3,
                supportsVulkan11 = report.supportsVulkan11,
                isNativeLibraryUsable = usable,
                supportsModernShaders = report.supportsVulkan11 && usable,
                note = if (report.supportsVulkan11 && usable) {
                    "Zink over Vulkan 1.1+ can run compatible Iris/OptiFine shaders (heavy packs may drop FPS)."
                } else {
                    "Zink shader rendering unavailable: ${report.selectedRenderer.statusReason}"
                }
            )
            RendererOption.ANGLE -> RendererDiagnostics(
                renderer = renderer,
                supportsOpenGlEs3 = report.supportsOpenGlEs3,
                supportsVulkan11 = report.supportsVulkan11,
                isNativeLibraryUsable = usable,
                supportsModernShaders = false,
                note = "ANGLE backend is experimental; shader packs are not guaranteed to work. ${report.selectedRenderer.statusReason}"
            )
            RendererOption.VULKAN_MOD -> RendererDiagnostics(
                renderer = renderer,
                supportsOpenGlEs3 = report.supportsOpenGlEs3,
                supportsVulkan11 = report.supportsVulkan11,
                isNativeLibraryUsable = usable,
                supportsModernShaders = usable,
                note = if (usable) {
                    "MobileGlues native library found; compatible with Iris/Sodium shaders when installed in-game."
                } else {
                    "MobileGlues library unavailable: ${report.selectedRenderer.statusReason}"
                }
            )
        }
    }

    /**
     * Merges maxFps, renderDistance, enableVsync, and graphicsMode into <instanceDir>/options.txt
     * without erasing unrelated user keybinds or resource pack priority entries.
     */
    fun writeOptionsTxt(instanceDir: File, settings: LauncherSettings): Result<File> = runCatching {
        if (!instanceDir.exists()) instanceDir.mkdirs()
        val optionsFile = File(instanceDir, "options.txt")
        val lines = if (optionsFile.exists()) {
            optionsFile.readLines().toMutableList()
        } else {
            mutableListOf()
        }

        val updates = linkedMapOf(
            "maxFps" to settings.fpsCap.coerceIn(30, 120).toString(),
            "renderDistance" to settings.renderDistanceChunks.coerceIn(2, 24).toString(),
            "enableVsync" to settings.vsyncEnabled.toString(),
            "graphicsMode" to settings.graphicsPreset.minecraftGraphicsMode.toString()
        )

        val seen = mutableSetOf<String>()
        for (i in lines.indices) {
            val line = lines[i]
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val key = line.substring(0, idx)
            val replacement = updates[key]
            if (replacement != null) {
                lines[i] = "$key:$replacement"
                seen += key
            }
        }
        updates.forEach { (k, v) ->
            if (k !in seen) lines.add("$k:$v")
        }

        optionsFile.writeText(lines.joinToString("\n") + "\n")
        DiagnosticLogBuffer.log(
            LogSeverity.INFO,
            "Performance",
            "Updated options.txt (FPS=${settings.fpsCap}, RD=${settings.renderDistanceChunks}, VSync=${settings.vsyncEnabled}, Preset=${settings.graphicsPreset.label})."
        )
        optionsFile
    }
}
