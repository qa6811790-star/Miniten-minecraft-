package com.miniten.launcher.core

import android.content.Context
import android.content.Intent
import com.miniten.launcher.game.GameActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface EngineLaunchState {
    data object Idle : EngineLaunchState
    data class Validating(val step: String) : EngineLaunchState
    data class Blocked(
        val title: String,
        val summary: String,
        val report: EnginePreflightReport
    ) : EngineLaunchState
    data class ReadyForGameActivity(val versionId: String, val intent: Intent) : EngineLaunchState
    data class Launching(val versionId: String) : EngineLaunchState
    data class Running(val versionId: String, val runtimeLabel: String) : EngineLaunchState
    data class Failed(val reason: String, val logPath: String) : EngineLaunchState
}

/**
 * Coordinates sequential validation, native bridge checks, EGL inspection, and real
 * diagnostic logging before any JVM launch is attempted.
 * Never transitions to Running unless the native launcher actually verifies and starts.
 */
class ProcessLifecycleManager(
    private val context: Context,
    private val bridge: PojavEngineBridge
) {
    private val _state = MutableStateFlow<EngineLaunchState>(EngineLaunchState.Idle)
    val state: StateFlow<EngineLaunchState> = _state.asStateFlow()

    fun attemptLaunch(
        config: LaunchConfiguration,
        accessToken: String = "",
        quickPlayWorld: String? = null
    ): EngineLaunchState {
        DiagnosticLogBuffer.log(
            LogSeverity.INFO,
            "Lifecycle",
            "Starting preflight for ${config.versionId} (heap=${config.allocatedHeapMb}MB/${config.maxSafeHeapMb}MB safe, renderer=${config.renderer.label})",
            context
        )

        _state.value = EngineLaunchState.Validating("Inspecting native libraries and ARM64 ABI...")
        val nativeReport = NativeLibraryLoader.inspect(context)
        DiagnosticLogBuffer.log(
            LogSeverity.NATIVE,
            "ABI",
            "primaryAbi=${nativeReport.primaryAbi}, arm64=${nativeReport.isArm64}, bridgeLoaded=${nativeReport.bridgeLoaded}, compiled=${nativeReport.compiledBridgeAbi}",
            context
        )

        _state.value = EngineLaunchState.Validating("Probing OpenGL ES 3.0+ / Vulkan graphics...")
        val gfx = GraphicsSurfaceController.inspect(context, config.renderer)
        DiagnosticLogBuffer.log(
            LogSeverity.INFO,
            "Graphics",
            "${gfx.eglProbeSummary} | vulkan1.1=${gfx.supportsVulkan11} | selected=${gfx.selectedRenderer.statusReason}",
            context
        )

        val versionStub = com.miniten.launcher.models.GameVersion(
            id = config.versionId,
            title = config.versionId,
            channel = com.miniten.launcher.models.VersionChannel.RELEASE,
            releaseDate = "",
            javaRequirement = "Java ${config.requiredJavaMajor}",
            estimatedSizeMb = 0,
            summary = ""
        )
        val settingsStub = com.miniten.launcher.settings.LauncherSettings(
            allocatedRamMb = config.allocatedHeapMb,
            resolutionScalePercent = config.resolutionScalePercent,
            fpsCap = config.fpsCap,
            renderer = config.renderer,
            renderDistanceChunks = config.renderDistanceChunks,
            graphicsPreset = config.graphicsPreset,
            vsyncEnabled = config.vsyncEnabled
        )

        val report = bridge.inspectEnvironment(versionStub, config.account, settingsStub, config.gameDir)
        if (!report.readyToLaunch) {
            val blocked = EngineLaunchState.Blocked(
                title = "Launch Blocked — 7-Step Preflight Report",
                summary = report.summaryMessage,
                report = report
            )
            DiagnosticLogBuffer.log(LogSeverity.WARN, "Preflight", report.summaryMessage, context)
            _state.value = blocked
            return blocked
        }

        DiagnosticLogBuffer.log(
            LogSeverity.INFO,
            "Pipeline",
            "1/7 Validate Installation -> 2/7 Initialize Java ${config.requiredJavaMajor} -> 3/7 Load Native Libraries -> 4/7 Initialize LWJGL -> 5/7 Initialize ${config.renderer.label} -> 6/7 Prepare Minecraft Arguments -> 7/7 Launch Minecraft ${config.versionId}",
            context
        )

        // Verify native Pojav entry symbol via libminiten_bridge.so before attempting execution
        val pojavLibPath = "${context.applicationInfo.nativeLibraryDir}/libpojavexec.so"
        val verifyResult = if (MinitenNativeBridge.isLoaded) {
            MinitenNativeBridge.nativeVerifyPojavEntry(pojavLibPath)
        } else {
            "ERROR: libminiten_bridge.so failed to load (${MinitenNativeBridge.lastLoadError})"
        }

        return if (!verifyResult.startsWith("OK")) {
            val failed = EngineLaunchState.Failed(
                reason = verifyResult,
                logPath = DiagnosticLogBuffer.latestLogFile(context).absolutePath
            )
            DiagnosticLogBuffer.log(LogSeverity.ERROR, "JNI", verifyResult, context)
            _state.value = failed
            failed
        } else {
            // Redirect native stdout/stderr for real runtime crash logs
            MinitenNativeBridge.nativeRedirectStdio(
                DiagnosticLogBuffer.latestLogFile(context).absolutePath
            )
            DiagnosticLogBuffer.log(
                LogSeverity.INFO,
                "Engine",
                "Verified native entry ($verifyResult). Launching GameActivity Surface host.",
                context
            )
            val intent = GameActivity.createIntent(
                context = context,
                versionId = config.versionId,
                javaRequirement = "Java ${config.requiredJavaMajor}",
                instanceDir = config.gameDir,
                account = config.account,
                settings = settingsStub,
                accessToken = accessToken,
                quickPlayWorld = quickPlayWorld
            )
            val ready = EngineLaunchState.ReadyForGameActivity(
                versionId = config.versionId,
                intent = intent
            )
            _state.value = ready
            ready
        }
    }

    fun reset() {
        _state.value = EngineLaunchState.Idle
    }
}
