package com.miniten.launcher.installer

import android.content.Context
import android.os.StatFs
import java.io.File

data class StorageSummary(
    val freeBytes: Long,
    val totalBytes: Long,
    val sharedCacheBytes: Long,
    val instancesBytes: Long,
    val partialDownloadBytes: Long
)

/**
 * Manages isolated instance directories, shared asset/library caches,
 * free-space preflight validation, and safe partial-download cleanup.
 */
object StorageManager {
    private const val SAFETY_RESERVE_BYTES = 250L * 1024L * 1024L // 250 MB safety floor

    fun sharedRoot(context: Context): File = File(context.filesDir, "minecraft_shared")
    fun instancesRoot(context: Context): File = File(context.filesDir, "instances")

    fun instanceDir(context: Context, instanceId: String): File {
        val safeId = instanceId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(instancesRoot(context), safeId)
    }

    fun availableBytes(context: Context): Long {
        val stat = StatFs(context.filesDir.absolutePath)
        return stat.availableBlocksLong * stat.blockSizeLong
    }

    fun hasSufficientSpace(context: Context, requiredBytes: Long): Boolean {
        return availableBytes(context) >= (requiredBytes + SAFETY_RESERVE_BYTES)
    }

    fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length() }
    }

    fun partialDownloadsSizeBytes(context: Context): Long {
        val roots = listOf(sharedRoot(context), instancesRoot(context))
        return roots.filter { it.exists() }.sumOf { root ->
            root.walkTopDown()
                .filter { it.isFile && it.name.endsWith(".part") }
                .sumOf { it.length() }
        }
    }

    fun cleanupPartialDownloads(context: Context): Long {
        var freed = 0L
        listOf(sharedRoot(context), instancesRoot(context)).filter { it.exists() }.forEach { root ->
            root.walkTopDown()
                .filter { it.isFile && it.name.endsWith(".part") }
                .toList()
                .forEach { file ->
                    val size = file.length()
                    if (file.delete()) freed += size
                }
        }
        return freed
    }

    fun deleteInstanceDirectory(context: Context, instanceId: String): Boolean {
        val dir = instanceDir(context, instanceId)
        return if (dir.exists()) dir.deleteRecursively() else true
    }

    fun summary(context: Context): StorageSummary {
        val stat = StatFs(context.filesDir.absolutePath)
        return StorageSummary(
            freeBytes = stat.availableBlocksLong * stat.blockSizeLong,
            totalBytes = stat.blockCountLong * stat.blockSizeLong,
            sharedCacheBytes = directorySizeBytes(sharedRoot(context)),
            instancesBytes = directorySizeBytes(instancesRoot(context)),
            partialDownloadBytes = partialDownloadsSizeBytes(context)
        )
    }
}
