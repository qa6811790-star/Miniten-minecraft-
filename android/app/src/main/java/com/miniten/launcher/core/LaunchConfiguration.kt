package com.miniten.launcher.core

import com.miniten.launcher.models.AccountProfile
import com.miniten.launcher.models.DeviceResourceInfo
import com.miniten.launcher.models.GameVersion
import com.miniten.launcher.settings.GraphicsQualityPreset
import com.miniten.launcher.settings.LauncherSettings
import com.miniten.launcher.settings.RendererOption
import java.io.File

/**
 * Validated immutable launch configuration preventing unsafe JVM heap over-allocation
 * and preserving a clean separation between UI settings and execution parameters.
 */
data class LaunchConfiguration(
    val versionId: String,
    val requiredJavaMajor: Int,
    val allocatedHeapMb: Int,
    val maxSafeHeapMb: Int,
    val renderer: RendererOption,
    val resolutionScalePercent: Int,
    val fpsCap: Int,
    val gameDir: File,
    val runtimeDir: File,
    val account: AccountProfile,
    val extraJvmFlags: List<String>,
    val renderDistanceChunks: Int = 8,
    val graphicsPreset: GraphicsQualityPreset = GraphicsQualityPreset.MEDIUM,
    val vsyncEnabled: Boolean = false
)

object LaunchConfigurationFactory {
    fun build(
        version: GameVersion,
        settings: LauncherSettings,
        deviceInfo: DeviceResourceInfo,
        gameDir: File,
        runtimeDir: File,
        account: AccountProfile
    ): LaunchConfiguration {
        val requiredJava = Regex("""(\d+)""").find(version.javaRequirement)
            ?.groupValues?.get(1)?.toIntOrNull() ?: 21

        // Reserve ~35% of total device RAM for Android OS & GPU drivers to avoid LMK kills.
        val maxSafe = ((deviceInfo.totalRamMb * 0.65f).toInt())
            .coerceIn(512, 8192)
        val clampedHeap = settings.allocatedRamMb.coerceIn(512, maxSafe)

        val defaultFlags = listOf(
            "-XX:+UseG1GC",
            "-XX:+UnlockExperimentalVMOptions",
            "-XX:G1NewSizePercent=20",
            "-XX:MaxGCPauseMillis=50",
            "-Dlog4j2.formatMsgNoLookups=true"
        )

        return LaunchConfiguration(
            versionId = version.id,
            requiredJavaMajor = requiredJava,
            allocatedHeapMb = clampedHeap,
            maxSafeHeapMb = maxSafe,
            renderer = settings.renderer,
            resolutionScalePercent = settings.resolutionScalePercent.coerceIn(50, 100),
            fpsCap = settings.fpsCap.coerceIn(30, 120),
            gameDir = gameDir,
            runtimeDir = runtimeDir,
            account = account,
            extraJvmFlags = defaultFlags,
            renderDistanceChunks = settings.renderDistanceChunks.coerceIn(2, 24),
            graphicsPreset = settings.graphicsPreset,
            vsyncEnabled = settings.vsyncEnabled
        )
    }
}
