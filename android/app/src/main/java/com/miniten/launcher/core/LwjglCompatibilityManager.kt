package com.miniten.launcher.core

import android.content.Context
import java.io.File

data class LwjglCompatibilityReport(
    val bridgeDir: File,
    val compatibleJars: List<File>,
    val rejectedDesktopJars: List<File>,
    val isReady: Boolean,
    val reason: String
)

/**
 * Verifies Android-compatible LWJGL3/GLFW bridge JARs (jre_lwjgl3glfw) and explicitly
 * filters out desktop-only LWJGL native classifiers incompatible with Android ARM64.
 */
object LwjglCompatibilityManager {
    private val desktopNativeMarkers = listOf(
        "natives-windows",
        "natives-macos",
        "natives-osx",
        "natives-linux-x86_64",
        "natives-linux-arm32"
    )

    fun bridgeDirectory(context: Context): File =
        File(context.filesDir, "components/lwjgl3")

    fun isDesktopOnlyArtifact(fileName: String): Boolean {
        val lower = fileName.lowercase()
        if (desktopNativeMarkers.any { lower.contains(it) }) return true
        // Official Mojang 1.21.4 ships plain *-natives-linux.jar containing x86_64 desktop .so files
        if (lower.contains("natives-linux") && !lower.contains("arm64") && !lower.contains("aarch64")) {
            return true
        }
        return false
    }

    fun inspect(context: Context, gameLibrariesDir: File? = null): LwjglCompatibilityReport {
        val dir = bridgeDirectory(context)
        val jarFiles = dir.takeIf { it.exists() && it.isDirectory }
            ?.listFiles { f -> f.isFile && f.extension.equals("jar", ignoreCase = true) }
            ?.sortedBy { it.name }
            .orEmpty()

        val compatible = jarFiles.filterNot { isDesktopOnlyArtifact(it.name) }
        val rejected = mutableListOf<File>()
        rejected.addAll(jarFiles.filter { isDesktopOnlyArtifact(it.name) })

        if (gameLibrariesDir != null && gameLibrariesDir.exists()) {
            gameLibrariesDir.walkTopDown()
                .filter { it.isFile && it.extension.equals("jar", ignoreCase = true) }
                .filter { isDesktopOnlyArtifact(it.name) }
                .forEach { rejected.add(it) }
        }

        val ready = compatible.isNotEmpty()
        val reason = when {
            !dir.exists() -> "Bridge directory missing (${dir.absolutePath}). Stage jre_lwjgl3glfw JARs from Amethyst-Android."
            compatible.isEmpty() -> "No Android-compatible LWJGL3/GLFW JARs found in ${dir.absolutePath}."
            rejected.isNotEmpty() -> "${compatible.size} Android LWJGL JAR(s) ready; ${rejected.size} desktop-only native JAR(s) excluded."
            else -> "${compatible.size} Android LWJGL3/GLFW bridge JAR(s) verified."
        }

        return LwjglCompatibilityReport(
            bridgeDir = dir,
            compatibleJars = compatible,
            rejectedDesktopJars = rejected,
            isReady = ready,
            reason = reason
        )
    }
}
