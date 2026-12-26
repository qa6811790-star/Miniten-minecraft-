package com.miniten.launcher.core

import com.miniten.launcher.models.AccountProfile
import com.miniten.launcher.settings.LauncherSettings
import java.io.File

/**
 * Expands official Mojang JVM & game launch arguments for Android ARM64 execution.
 * Never fabricates access tokens or bypasses ownership validation.
 */
data class LaunchCommandPlan(
    val jvmArgs: List<String>,
    val mainClass: String,
    val gameArgs: List<String>,
    val environmentVars: Map<String, String>
)

object LaunchCommandBuilder {
    fun build(
        metadata: ResolvedVersionMetadata,
        classpath: ClasspathBuilder.ClasspathResult,
        account: AccountProfile,
        accessToken: String,
        gameDir: File,
        nativeLibDir: File,
        renderer: RendererAvailability,
        settings: LauncherSettings,
        windowWidth: Int,
        windowHeight: Int,
        quickPlayWorld: String? = null
    ): LaunchCommandPlan {
        val isLocal = account.isLocalOffline
        if (!isLocal) {
            require(account.isMicrosoftAuthenticated && accessToken.isNotBlank()) {
                "Refusing to build Microsoft launch command without a verified access token."
            }
        }
        val effectiveAccessToken = if (isLocal) "0" else accessToken
        val effectiveUserType = if (isLocal) "legacy" else "msa"

        val assetsRoot = File(gameDir, "assets")
        val placeholders = mapOf(
            "auth_player_name" to account.displayName,
            "version_name" to metadata.id,
            "game_directory" to gameDir.absolutePath,
            "assets_root" to assetsRoot.absolutePath,
            "assets_index_name" to metadata.assetIndex.id,
            "auth_uuid" to account.uuidPreview,
            "auth_access_token" to effectiveAccessToken,
            "clientid" to if (isLocal) "0" else "miniten-android",
            "auth_xuid" to if (isLocal) "0" else "",
            "user_properties" to "{}",
            "user_type" to effectiveUserType,
            "version_type" to metadata.type,
            "natives_directory" to nativeLibDir.absolutePath,
            "launcher_name" to "MinitenLauncher",
            "launcher_version" to "0.7.0-phase7",
            "classpath" to classpath.toJvmClasspathString()
        )

        val heapMb = settings.allocatedRamMb.coerceIn(512, 8192)
        val jvmArgs = mutableListOf(
            "-Xms${(heapMb / 2).coerceAtLeast(256)}M",
            "-Xmx${heapMb}M",
            "-Djava.library.path=${nativeLibDir.absolutePath}",
            "-Dorg.lwjgl.librarypath=${nativeLibDir.absolutePath}",
            "-Duser.home=${gameDir.absolutePath}",
            "-Duser.timezone=UTC",
            "-Dlog4j2.formatMsgNoLookups=true",
            "-XX:+UnlockExperimentalVMOptions",
            "-XX:+UseG1GC",
            "-XX:G1NewSizePercent=20",
            "-XX:MaxGCPauseMillis=50",
            "-cp",
            classpath.toJvmClasspathString()
        )
        metadata.loggingConfig?.let { logCfg ->
            val logFile = File(gameDir, logCfg.path)
            if (logFile.exists()) {
                jvmArgs.add(jvmArgs.size - 2, "-Dlog4j.configurationFile=${logFile.absolutePath}")
            }
        }

        val gameArgs = if (metadata.gameArguments.isNotEmpty()) {
            metadata.gameArguments.map { expand(it, placeholders) }.toMutableList()
        } else {
            mutableListOf(
                "--username", account.displayName,
                "--version", metadata.id,
                "--gameDir", gameDir.absolutePath,
                "--assetsDir", assetsRoot.absolutePath,
                "--assetIndex", metadata.assetIndex.id,
                "--uuid", account.uuidPreview,
                "--accessToken", effectiveAccessToken,
                "--userType", effectiveUserType,
                "--versionType", metadata.type
            )
        }

        val scale = settings.resolutionScalePercent.coerceIn(50, 100) / 100f
        val scaledW = (windowWidth * scale).toInt().coerceAtLeast(320)
        val scaledH = (windowHeight * scale).toInt().coerceAtLeast(240)
        if ("--width" !in gameArgs) {
            gameArgs.addAll(listOf("--width", scaledW.toString(), "--height", scaledH.toString()))
        }
        if (!quickPlayWorld.isNullOrBlank()) {
            gameArgs.addAll(listOf("--quickPlaySingleplayer", quickPlayWorld))
        }

        return LaunchCommandPlan(
            jvmArgs = jvmArgs,
            mainClass = metadata.mainClass,
            gameArgs = gameArgs,
            environmentVars = renderer.environmentVars + mapOf(
                "HOME" to gameDir.absolutePath,
                "TMPDIR" to File(gameDir, "cache").absolutePath,
                "LD_LIBRARY_PATH" to nativeLibDir.absolutePath
            )
        )
    }

    private fun expand(template: String, vars: Map<String, String>): String {
        var result = template
        vars.forEach { (key, value) ->
            result = result.replace("\${$key}", value)
        }
        return result
    }
}
