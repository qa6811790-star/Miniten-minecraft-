package com.miniten.launcher.core

import com.miniten.launcher.models.EnginePhaseStatus
import com.miniten.launcher.models.GameVersion
import com.miniten.launcher.settings.LauncherSettings

/**
 * Decoupled boundary between the Compose UI and the future PojavLauncher-compatible
 * Java runtime & Minecraft execution layer (Phase 2).
 */
interface EngineBridge {
    val engineStatus: EnginePhaseStatus
    val javaRuntimeLabel: String
    fun launchCheck(version: GameVersion, settings: LauncherSettings): LaunchCheckResult
}

data class LaunchCheckResult(
    val canLaunch: Boolean,
    val title: String,
    val message: String
)

class UnconfiguredEngineBridge : EngineBridge {
    override val engineStatus: EnginePhaseStatus = EnginePhaseStatus.NOT_CONFIGURED
    override val javaRuntimeLabel: String = "Not Bundled (Phase 2)"

    override fun launchCheck(
        version: GameVersion,
        settings: LauncherSettings
    ): LaunchCheckResult {
        return LaunchCheckResult(
            canLaunch = false,
            title = "Game Engine Not Configured",
            message = "Selected ${version.id} with ${settings.allocatedRamMb} MB RAM (${settings.renderer}). " +
                "This Phase 1 build provides the UI and navigation architecture only. " +
                "Connect a PojavLauncher-compatible runtime in Phase 2 to launch Minecraft Java Edition."
        )
    }
}
