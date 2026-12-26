package com.miniten.launcher.core

import android.content.Context
import android.os.Build
import java.io.File

/**
 * Inspects real on-disk mobile OpenJDK runtimes (ARM64/ARM32) and verifies
 * the presence of libjli.so and libjvm.so before reporting a runtime as installed.
 */
data class InstalledJavaRuntime(
    val id: String,
    val majorVersion: Int,
    val versionLabel: String,
    val architecture: String,
    val rootDir: File,
    val libJliFile: File,
    val libJvmFile: File
)

object RuntimeManager {
    fun runtimesDir(context: Context): File = File(context.filesDir, "runtimes")

    fun discoverInstalledRuntimes(context: Context): List<InstalledJavaRuntime> {
        val baseDir = runtimesDir(context)
        if (!baseDir.exists() || !baseDir.isDirectory) return emptyList()

        val found = mutableListOf<InstalledJavaRuntime>()
        baseDir.listFiles()?.filter { it.isDirectory }?.forEach { dir ->
            val libJli = File(dir, "lib/jli/libjli.so")
            val libJvm = File(dir, "lib/server/libjvm.so")
            val legacyJli = File(dir, "lib/aarch64/jli/libjli.so")
            val legacyJvm = File(dir, "lib/aarch64/server/libjvm.so")

            val actualJli = when {
                libJli.exists() -> libJli
                legacyJli.exists() -> legacyJli
                else -> return@forEach
            }
            val actualJvm = when {
                libJvm.exists() -> libJvm
                legacyJvm.exists() -> legacyJvm
                else -> return@forEach
            }

            val releaseMeta = parseReleaseFile(File(dir, "release"))
            val major = parseMajorVersion(releaseMeta["JAVA_VERSION"], dir.name)
            found.add(
                InstalledJavaRuntime(
                    id = dir.name,
                    majorVersion = major,
                    versionLabel = releaseMeta["JAVA_VERSION"] ?: "Java $major",
                    architecture = releaseMeta["OS_ARCH"]
                        ?: Build.SUPPORTED_ABIS.firstOrNull()
                        ?: "unknown",
                    rootDir = dir,
                    libJliFile = actualJli,
                    libJvmFile = actualJvm
                )
            )
        }
        return found.sortedByDescending { it.majorVersion }
    }

    fun selectCompatibleRuntime(
        installed: List<InstalledJavaRuntime>,
        requiredMajor: Int
    ): InstalledJavaRuntime? {
        return installed.firstOrNull { it.majorVersion == requiredMajor }
            ?: installed.firstOrNull { it.majorVersion > requiredMajor }
    }

    private fun parseReleaseFile(file: File): Map<String, String> {
        if (!file.exists()) return emptyMap()
        return runCatching {
            file.readLines()
                .mapNotNull { line ->
                    val idx = line.indexOf('=')
                    if (idx <= 0) null
                    else line.substring(0, idx).trim() to line.substring(idx + 1).trim().trim('"')
                }
                .toMap()
        }.getOrDefault(emptyMap())
    }

    private fun parseMajorVersion(versionString: String?, fallbackDirName: String): Int {
        val raw = versionString ?: fallbackDirName
        if (raw.startsWith("1.8")) return 8
        val digits = Regex("""(\d+)""").find(raw)?.groupValues?.get(1)?.toIntOrNull()
        return digits ?: 17
    }
}
