package com.miniten.launcher.core

import android.content.Context
import android.net.Uri
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

data class ComponentInstallResult(
    val component: String,
    val installedFiles: Int,
    val targetDir: File,
    val detail: String
)

/**
 * Installs genuine external Android engine components without fabricating binaries
 * or committing huge JDK archives into git:
 * 1. Automatically extracts bundled assets/components/lwjgl3/*.jar (staged by GitHub Actions).
 * 2. Imports a real ARM64 OpenJDK 21 runtime ZIP (from PojavLauncherTeam/android-openjdk-build-multiarch)
 *    via Android Storage Access Framework, validating libjli.so, libjvm.so, and ARM64 release metadata.
 * 3. Imports genuine jre_lwjgl3glfw bridge JARs via SAF, rejecting desktop-only native classifiers.
 */
object EngineComponentInstaller {

    /**
     * Copies bundled LWJGL3/GLFW bridge JARs from APK assets/components/lwjgl3/ into
     * app-managed files/components/lwjgl3/ if present in the APK build.
     */
    fun extractBundledLwjglBridgeIfPresent(context: Context): ComponentInstallResult? {
        val assetEntries = runCatching {
            context.assets.list("components/lwjgl3").orEmpty()
        }.getOrDefault(emptyArray())
        val jars = assetEntries.filter { it.endsWith(".jar", ignoreCase = true) }
        if (jars.isEmpty()) return null

        val targetDir = LwjglCompatibilityManager.bridgeDirectory(context).apply { mkdirs() }
        var copied = 0
        jars.forEach { name ->
            if (LwjglCompatibilityManager.isDesktopOnlyArtifact(name)) return@forEach
            val dest = File(targetDir, name)
            if (!dest.exists() || dest.length() == 0L) {
                context.assets.open("components/lwjgl3/$name").use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                copied++
            }
        }

    }
        return ComponentInstallResult(
            component = "LWJGL3 Android Bridge",
            installedFiles = copied,
            targetDir = targetDir,
            detail = "Extracted $copied bundled JAR(s) from APK assets."
        )
    }

    /**
     * Imports a genuine ARM64 OpenJDK 21 ZIP archive chosen via Storage Access Framework.
     * Guards against zip-slip attacks and rejects incomplete or non-ARM64 runtimes.
     */
    fun importOpenJdkZipFromSaf(
        context: Context,
        uri: Uri,
        runtimeId: String = "jre21-arm64"
    ): Result<InstalledJavaRuntime> = runCatching {
        val safeId = runtimeId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destDir = File(RuntimeManager.runtimesDir(context), safeId)
        val tempDir = File(RuntimeManager.runtimesDir(context), "${safeId}_importing")
        if (tempDir.exists()) tempDir.deleteRecursively()
        tempDir.mkdirs()

        val canonicalTemp = tempDir.canonicalPath
        var extractedCount = 0

        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open selected OpenJDK ZIP file.")
        stream.use { raw ->
            ZipInputStream(BufferedInputStream(raw)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val outFile = File(tempDir, entry.name)
                    if (!outFile.canonicalPath.startsWith(canonicalTemp + File.separator)) {
                        throw SecurityException("Blocked unsafe ZIP entry path: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { out -> zis.copyTo(out) }
                        if (entry.name.endsWith("/bin/java") || entry.name.endsWith(".so")) {
                            outFile.setExecutable(true, false)
                        }
                        extractedCount++
                    }
                    zis.closeEntry()
                }
            }
        }

        // Handle archives wrapped in a single top-level directory (e.g. jre21-aarch64/lib/...)
        val runtimeRoot = locateRuntimeRoot(tempDir)
            ?: run {
                tempDir.deleteRecursively()
                throw IllegalArgumentException(
                    "Invalid OpenJDK archive ($extractedCount files): missing lib/jli/libjli.so and lib/server/libjvm.so."
                )
            }

        if (destDir.exists()) destDir.deleteRecursively()
        check(runtimeRoot.renameTo(destDir)) {
            "Failed moving extracted runtime into ${destDir.absolutePath}."
        }
        if (tempDir.exists()) tempDir.deleteRecursively()

        val discovered = RuntimeManager.discoverInstalledRuntimes(context)
            .firstOrNull { it.rootDir.absolutePath == destDir.absolutePath }
            ?: throw IllegalStateException("Extracted runtime failed discovery validation.")

        val isArm64 = discovered.architecture.contains("aarch64", ignoreCase = true) ||
            discovered.architecture.contains("arm64", ignoreCase = true)
        if (!isArm64) {
            destDir.deleteRecursively()
            throw IllegalArgumentException(
                "Incompatible runtime architecture (${discovered.architecture}). Android requires ARM64 (aarch64)."
            )
        }

        DiagnosticLogBuffer.log(
            LogSeverity.INFO,
            "RuntimeInstaller",
            "Installed ${discovered.versionLabel} (${discovered.architecture}) into ${destDir.name}",
            context
        )
        discovered
    }

    /**
     * Imports a genuine Android-compatible LWJGL3/GLFW bridge JAR via SAF.
     */
    fun importLwjglBridgeJarFromSaf(
        context: Context,
        uri: Uri,
        suggestedFileName: String
    ): Result<File> = runCatching {
        val cleanName = suggestedFileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        require(cleanName.endsWith(".jar", ignoreCase = true)) {
            "Only .jar files can be imported into components/lwjgl3."
        }
        require(!LwjglCompatibilityManager.isDesktopOnlyArtifact(cleanName)) {
            "Rejected desktop-only LWJGL artifact: $cleanName."
        }
        val dest = File(LwjglCompatibilityManager.bridgeDirectory(context).apply { mkdirs() }, cleanName)
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Could not open selected JAR URI.")
        stream.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        dest
    }

    private fun locateRuntimeRoot(dir: File): File? {
        fun looksValid(candidate: File): Boolean {
            val hasJli = File(candidate, "lib/jli/libjli.so").exists() ||
                File(candidate, "lib/aarch64/jli/libjli.so").exists()
            val hasJvm = File(candidate, "lib/server/libjvm.so").exists() ||
                File(candidate, "lib/aarch64/server/libjvm.so").exists()
            return hasJli && hasJvm
        }
        if (looksValid(dir)) return dir
        return dir.listFiles()?.firstOrNull { it.isDirectory && looksValid(it) }
    }
}
