package com.miniten.launcher
import com.miniten.launcher.core.EngineComponentInstaller
import android.app.Application
import com.miniten.launcher.core.ComponentInstallResult
import com.miniten.launcher.core.CrashRecoveryManager
import com.miniten.launcher.core.DiagnosticLogBuffer
import com.miniten.launcher.core.EngineComponentInstaller
import com.miniten.launcher.core.LogSeverity
import com.miniten.launcher.core.PojavEngineBridge

/**
 * Application entry point for Miniten Launcher.
 * No Hilt/Dagger is used in this project; components are plain Kotlin objects/classes
 * inside com.miniten.launcher.core.
 */
class MinitenApp : Application() {
    val engineBridge: PojavEngineBridge by lazy { PojavEngineBridge(this) }

    override fun onCreate() {
        super.onCreate()
        CrashRecoveryManager.install(this)

        runCatching {
            EngineComponentInstaller.extractBundledLwjglBridgeIfPresent(this)
        }.onSuccess { result: ComponentInstallResult? ->
            if (result != null && result.installedFiles > 0) {
                DiagnosticLogBuffer.log(
                    severity = LogSeverity.INFO,
                    tag = "MinitenApp",
                    message = result.detail,
                    context = this
                )
            }
        }.onFailure { err: Throwable ->
            DiagnosticLogBuffer.log(
                severity = LogSeverity.WARN,
                tag = "MinitenApp",
                message = "Skipped bundled LWJGL3 extraction: ${err.message}",
                context = this
            )
        }
    }
}
