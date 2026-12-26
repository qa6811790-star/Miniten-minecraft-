package com.miniten.launcher.core

import android.content.Context
import android.net.Uri
import android.os.Build
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

data class ComponentInstallResult(
    val component: String,
    val installedFiles: Int,
    val targetDir: File,
    val detail: String,
    val architecture: String = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
    val skippedExistingFiles: Int = 0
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

    private const val LWJGL_ASSET_PATH = "components/lwjgl3"

    /**
     * Copies bundled LWJGL3/GLFW bridge JARs from APK assets/components/lwjgl3/ into
     * app-managed files/components/lwjgl3/ if present in the APK build.
     * Writes atomically via temp files and skips already-installed valid JARs.
     * Throws on extraction I/O failure so callers never report false success.
     */
    fun extractBundledLwjglBridgeIfPresent(context: Context): ComponentInstallResult? {
        val assetEntries: Array<String> = runCatching {
            context.assets.list(LWJGL_ASSET_PATH).orEmpty()
        }.getOrDefault(emptyArray())

        val jars: List<String> = assetEntries.filter { it.endsWith(".jar", ignoreCase = true) }
        if (jars.isEmpty()) return null

        val deviceAbi: String = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        val targetDir: File = LwjglCompatibilityManager.bridgeDirectory(context)
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            throw IllegalStateException("Failed to create LWJGL3 bridge directory: ${targetDir.absolutePath}")
        }

        var copied = 0
        var skippedExisting = 0
        var rejectedDesktop = 0

        jars.forEach { name ->
            val safeName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            if (LwjglCompatibilityManager.isDesktopOnlyArtifact(safeName)) {
                rejectedDesktop++
                return@forEach
            }

            val dest = File(targetDir, safeName)
            if (dest.isFile && dest.length() > 0L) {
                skippedExisting++
                return@forEach
            }

            val temp = File(targetDir, "$safeName.tmp")
            try {
                context.assets.open("$LWJGL_ASSET_PATH/$name").use { input ->
                    FileOutputStream(temp).use { output ->
                        input.copyTo(output)
                        output.fd.sync()
                    }
                  }
                }
                if (temp.length() == 0L) {
                    throw IllegalStateException("Extracted asset '$name' is empty.")
                }
                if (dest.exists() && !dest.delete()) {
                    throw IllegalStateException("Could not replace existing empty file: ${dest.name}")
                }
                if (!temp.renameTo(dest)) {
                    throw IllegalStateException("Failed to move extracted asset into ${dest.absolutePath}")
                }
                copied++
            } catch (err: Exception) {
                if (temp.exists()) temp.delete()
                throw IllegalStateException("Failed extracting bundled LWJGL3 JAR '$name': ${err.message}", err)
            }
        }

        val summary = buildString {
            append("LWJGL3 ($deviceAbi): extracted $copied new JAR(s)")
            if (skippedExisting > 0) append(", kept $skippedExisting existing")
            if (rejectedDesktop > 0) append(", rejected $rejectedDesktop desktop-only")
            append(".")
        }

        return ComponentInstallResult(
            component = "LWJGL3 Android Bridge",
            installedFiles = copied,
            targetDir = targetDir,
            detail = summary,
            architecture = deviceAbi,
            skippedExistingFiles = skippedExisting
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
        val runtimesRoot = RuntimeManager.runtimesDir(context)
        val destDir = File(runtimesRoot, safeId)
        val tempDir = File(runtimesRoot, "${safeId}_importing")
        if (tempDir.exists()) tempDir.deleteRecursively()
        if (!tempDir.mkdirs()) {
            throw IllegalStateException("Failed to create temp directory: ${tempDir.absolutePath}")
        }

        try {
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
                ?: throw IllegalArgumentException(
                    "Invalid OpenJDK archive ($extractedCount files): missing lib/jli/libjli.so and lib/server/libjvm.so."
                )

            if (destDir.exists()) destDir.deleteRecursively()
            check(runtimeRoot.renameTo(destDir)) {
                "Failed moving extracted runtime into ${destDir.absolutePath}."
            }

            val discovered: InstalledJavaRuntime = RuntimeManager.discoverInstalledRuntimes(context)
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
        } finally {
            if (tempDir.exists()) tempDir.deleteRecursively()
        }
    }

    /**
     * Imports a genuine Android-compatible LWJGL3/GLFW bridge JAR via SAF.
     * Writes atomically via a temp file so partial copies are never kept.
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

        val targetDir = LwjglCompatibilityManager.bridgeDirectory(context)
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            throw IllegalStateException("Failed to create LWJGL3 directory: ${targetDir.absolutePath}")
        }

        val dest = File(targetDir, cleanName)
        val temp = File(targetDir, "$cleanName.tmp")
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Could not open selected JAR URI.")
            stream.use { input ->
                FileOutputStream(temp).use { output ->
                    input.copyTo(output)
                    output.fd.sync()
                }
            }
            if (temp.length() == 0L) {
                throw IllegalArgumentException("Selected JAR file '$cleanName' is empty.")
            }
            if (dest.exists() && !dest.delete()) {
                throw IllegalStateException("Could not replace existing file: ${dest.name}")
            }
            check(temp.renameTo(dest)) {
                "Failed moving imported JAR into ${dest.absolutePath}."
            }
            dest
        } catch (err: Exception) {
            if (temp.exists()) temp.delete()
            throw err
        }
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
