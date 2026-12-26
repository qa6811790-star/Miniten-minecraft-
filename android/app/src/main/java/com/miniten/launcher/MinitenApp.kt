package com.miniten.launcher

import android.app.Application
import com.miniten.launcher.core.CrashRecoveryManager
import com.miniten.launcher.core.EngineComponentInstaller
import com.miniten.launcher.core.PojavEngineBridge

/**
 * Application entry point for Miniten Launcher.
 * Installs CrashRecoveryManager, extracts bundled LWJGL3 bridge JARs if packaged by CI,
 * and hosts the real PojavEngineBridge.
 */
class MinitenApp : Application() {
    val engineBridge: PojavEngineBridge by lazy { PojavEngineBridge(this) }

    override fun onCreate() {
        super.onCreate()
        CrashRecoveryManager.install(this)
        runCatching { EngineComponentInstaller.extractBundledLwjglBridgeIfPresent(this) }
    }
}
