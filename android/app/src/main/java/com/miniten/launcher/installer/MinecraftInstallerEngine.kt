package com.miniten.launcher.installer

import android.content.Context
import com.miniten.launcher.core.DiagnosticLogBuffer
import com.miniten.launcher.core.LogSeverity
import com.miniten.launcher.core.LwjglCompatibilityManager
import com.miniten.launcher.core.ManifestVersionSummary
import com.miniten.launcher.core.MinecraftManifestRepository
import com.miniten.launcher.core.ResolvedVersionMetadata
import com.miniten.launcher.models.AccountProfile
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class InstallProgressSnapshot(
    val instanceId: String,
    val phaseLabel: String,
    val percent: Int,
    val completedFiles: Int,
    val totalFiles: Int,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val currentFile: String
)

data class IntegrityReport(
    val instanceId: String,
    val missingOrCorruptPaths: List<String>,
    val verifiedFileCount: Int,
    val totalCheckedCount: Int
) {
    val isHealthy: Boolean get() = missingOrCorruptPaths.isEmpty() && totalCheckedCount > 0
}

/**
 * End-to-end Minecraft Java Edition installer supporting:
 * - Official manifest JSON + client.jar + libraries + asset index + assets download
 * - Real-time percentage progress, pause, resume, retry, cancel
 * - SHA-1 verification before marking INSTALLED_VERIFIED
 * - Reinstall, Delete, Repair missing/corrupt files
 * - Offline launch verification (requires verified files + cached auth)
 */
class MinecraftInstallerEngine(
    private val context: Context,
    private val database: InstalledVersionsDatabase = InstalledVersionsDatabase(context)
) {
    val isPaused = AtomicBoolean(false)
    val isCancelled = AtomicBoolean(false)

    private val sharedRoot get() = StorageManager.sharedRoot(context)

    fun pause() {
        isPaused.set(true)
    }

    fun resume() {
        isPaused.set(false)
    }

    fun cancel() {
        isCancelled.set(true)
    }

    suspend fun installOrRepair(
        instanceId: String,
        displayName: String,
        summary: ManifestVersionSummary,
        loaderType: ModLoaderType = ModLoaderType.VANILLA,
        loaderVersion: String? = null,
        forceReinstall: Boolean = false,
        onProgress: (InstallProgressSnapshot) -> Unit = {}
    ): Result<InstalledVersionRecord> = withContext(Dispatchers.IO) {
        isPaused.set(false)
        isCancelled.set(false)

        runCatching {
            val instanceDir = StorageManager.instanceDir(context, instanceId)
            instanceDir.mkdirs()

            if (forceReinstall) {
                File(sharedRoot, "versions/${summary.id}").deleteRecursively()
            }

            DiagnosticLogBuffer.log(
                LogSeverity.INFO,
                "Installer",
                "Resolving official version JSON for ${summary.id}",
                context
            )
            onProgress(
                InstallProgressSnapshot(
                    instanceId = instanceId,
                    phaseLabel = "Fetching ${summary.id} JSON from Mojang",
                    percent = 1,
                    completedFiles = 0,
                    totalFiles = 1,
                    bytesDownloaded = 0L,
                    totalBytes = 1L,
                    currentFile = "${summary.id}.json"
                )
            )
            val (rawJsonText, metadata) = MinecraftManifestRepository.fetchVersionJsonWithRaw(summary).getOrThrow()

            // Persist the complete official Mojang version JSON for offline boot, GameActivity parsing & repair
            val versionJsonFile = File(sharedRoot, "versions/${metadata.id}/${metadata.id}.json")
            versionJsonFile.parentFile?.mkdirs()
            versionJsonFile.writeText(rawJsonText)

            // Filter incompatible desktop-only LWJGL native classifiers (including plain natives-linux x86_64)
            val androidLibs = metadata.libraries.filterNot {
                LwjglCompatibilityManager.isDesktopOnlyArtifact(it.path.substringAfterLast('/'))
            }

            // Download & parse official asset index first to calculate accurate total bytes
            onProgress(
                InstallProgressSnapshot(
                    instanceId = instanceId,
                    phaseLabel = "Downloading asset index ${metadata.assetIndex.id}",
                    percent = 2,
                    completedFiles = 0,
                    totalFiles = 1,
                    bytesDownloaded = 0L,
                    totalBytes = metadata.assetIndex.sizeBytes.coerceAtLeast(1L),
                    currentFile = "${metadata.assetIndex.id}.json"
                )
            )
            val assetIndexFile = File(sharedRoot, "assets/indexes/${metadata.assetIndex.id}.json")
            val indexOutcome = ResumableDownloadTask.download(
                spec = ResumableDownloadTask.DownloadSpec(
                    url = metadata.assetIndex.url,
                    destination = assetIndexFile,
                    expectedSha1 = metadata.assetIndex.sha1,
                    expectedSizeBytes = metadata.assetIndex.sizeBytes
                ),
                isPaused = isPaused,
                isCancelled = isCancelled
            )
            if (indexOutcome !is ResumableDownloadTask.Outcome.Completed) {
                throw IllegalStateException("Asset index download stopped: $indexOutcome")
            }

            val assetObjects = AssetIndexParser.parse(assetIndexFile.readText(Charsets.UTF_8))
            val totalExpectedBytes = metadata.clientJar.sizeBytes +
                androidLibs.sumOf { it.sizeBytes } +
                assetObjects.sumOf { it.sizeBytes }

            // Check storage space BEFORE downloading hundreds of megabytes
            if (!StorageManager.hasSufficientSpace(context, totalExpectedBytes)) {
                val freeMb = StorageManager.availableBytes(context) / (1024L * 1024L)
                val needMb = totalExpectedBytes / (1024L * 1024L)
                throw IllegalStateException(
                    "Insufficient storage space: need ~${needMb}MB (+250MB reserve), only ${freeMb}MB free."
                )
            }

            val now = System.currentTimeMillis()
            database.upsert(
                InstalledVersionRecord(
                    instanceId = instanceId,
                    versionId = metadata.id,
                    displayName = displayName,
                    channel = metadata.type,
                    loaderType = loaderType,
                    loaderVersion = loaderVersion,
                    gameDirPath = instanceDir.absolutePath,
                    requiredJavaMajor = metadata.requiredJavaMajor,
                    assetIndexId = metadata.assetIndex.id,
                    status = InstallStatus.DOWNLOADING,
                    verifiedBytes = 0L,
                    totalExpectedBytes = totalExpectedBytes,
                    lastVerifiedAtMs = 0L,
                    createdAtMs = database.getById(instanceId)?.createdAtMs ?: now
                )
            )

            // Build full download queue
            val queue = ArrayList<ResumableDownloadTask.DownloadSpec>(2 + androidLibs.size + assetObjects.size)
            metadata.loggingConfig?.let { logCfg ->
                queue.add(
                    ResumableDownloadTask.DownloadSpec(
                        url = logCfg.url,
                        destination = File(sharedRoot, logCfg.path),
                        expectedSha1 = logCfg.sha1,
                        expectedSizeBytes = logCfg.sizeBytes
                    )
                )
            }
            queue.add(
                ResumableDownloadTask.DownloadSpec(
                    url = metadata.clientJar.url,
                    destination = File(sharedRoot, metadata.clientJar.path),
                    expectedSha1 = metadata.clientJar.sha1,
                    expectedSizeBytes = metadata.clientJar.sizeBytes
                )
            )
            androidLibs.forEach { lib ->
                queue.add(
                    ResumableDownloadTask.DownloadSpec(
                        url = lib.url,
                        destination = File(sharedRoot, "libraries/${lib.path}"),
                        expectedSha1 = lib.sha1,
                        expectedSizeBytes = lib.sizeBytes
                    )
                )
            }
            assetObjects.forEach { asset ->
                queue.add(
                    ResumableDownloadTask.DownloadSpec(
                        url = asset.downloadUrl,
                        destination = File(sharedRoot, asset.relativeObjectPath),
                        expectedSha1 = asset.hash,
                        expectedSizeBytes = asset.sizeBytes
                    )
                )
            }

            var completedFiles = 0
            var completedBytes = 0L
            for (spec in queue) {
                val outcome = ResumableDownloadTask.download(
                    spec = spec,
                    isPaused = isPaused,
                    isCancelled = isCancelled,
                    onProgressBytes = { partial ->
                        val currentTotal = (completedBytes + partial).coerceAtMost(totalExpectedBytes)
                        val pct = if (totalExpectedBytes > 0L) {
                            ((currentTotal * 100L) / totalExpectedBytes).toInt().coerceIn(0, 100)
                        } else 0
                        onProgress(
                            InstallProgressSnapshot(
                                instanceId = instanceId,
                                phaseLabel = "Downloading",
                                percent = pct,
                                completedFiles = completedFiles,
                                totalFiles = queue.size,
                                bytesDownloaded = currentTotal,
                                totalBytes = totalExpectedBytes,
                                currentFile = spec.destination.name
                            )
                        )
                    }
                )

                when (outcome) {
                    is ResumableDownloadTask.Outcome.Completed -> {
                        completedFiles += 1
                        completedBytes += spec.expectedSizeBytes
                    }
                    is ResumableDownloadTask.Outcome.Paused -> {
                        database.updateStatus(instanceId, InstallStatus.PAUSED, completedBytes)
                        throw IllegalStateException("Download paused by user.")
                    }
                    ResumableDownloadTask.Outcome.Cancelled -> {
                        database.updateStatus(instanceId, InstallStatus.NOT_INSTALLED, 0L)
                        throw IllegalStateException("Download cancelled by user.")
                    }
                    is ResumableDownloadTask.Outcome.Failed -> {
                        database.updateStatus(instanceId, InstallStatus.FAILED, completedBytes)
                        throw IllegalStateException("Failed downloading ${spec.destination.name}: ${outcome.error}")
                    }
                }
            }

            // Mandatory final verification pass before marking INSTALLED_VERIFIED
            database.updateStatus(instanceId, InstallStatus.VERIFYING, completedBytes)
            val integrity = verifyIntegrity(instanceId, metadata, assetObjects)
            if (!integrity.isHealthy) {
                database.updateStatus(instanceId, InstallStatus.MISSING_FILES, completedBytes)
                throw IllegalStateException(
                    "Verification failed: ${integrity.missingOrCorruptPaths.size} missing or corrupt file(s)."
                )
            }

            val finalRecord = InstalledVersionRecord(
                instanceId = instanceId,
                versionId = metadata.id,
                displayName = displayName,
                channel = metadata.type,
                loaderType = loaderType,
                loaderVersion = loaderVersion,
                gameDirPath = instanceDir.absolutePath,
                requiredJavaMajor = metadata.requiredJavaMajor,
                assetIndexId = metadata.assetIndex.id,
                status = InstallStatus.INSTALLED_VERIFIED,
                verifiedBytes = totalExpectedBytes,
                totalExpectedBytes = totalExpectedBytes,
                lastVerifiedAtMs = System.currentTimeMillis(),
                createdAtMs = database.getById(instanceId)?.createdAtMs ?: now
            )
            database.upsert(finalRecord)
            DiagnosticLogBuffer.log(
                LogSeverity.INFO,
                "Installer",
                "Verified ${finalRecord.versionId} (${queue.size} files, ${totalExpectedBytes / (1024 * 1024)} MB).",
                context
            )
            finalRecord
        }
    }

    suspend fun installVersionById(
        versionId: String,
        instanceId: String = "mc_${versionId.replace(Regex("[^a-zA-Z0-9._-]"), "_")}",
        displayName: String = "Minecraft $versionId",
        forceReinstall: Boolean = false,
        onProgress: (InstallProgressSnapshot) -> Unit = {}
    ): Result<InstalledVersionRecord> = withContext(Dispatchers.IO) {
        val manifest = MinecraftManifestRepository.fetchVersionManifest().getOrElse {
            return@withContext Result.failure(it)
        }
        val summary = manifest.versions.firstOrNull { it.id == versionId }
            ?: return@withContext Result.failure(
                IllegalArgumentException("Version '$versionId' not found in official Mojang manifest.")
            )
        installOrRepair(
            instanceId = instanceId,
            displayName = displayName,
            summary = summary,
            forceReinstall = forceReinstall,
            onProgress = onProgress
        )
    }

    fun verifyIntegrity(
        instanceId: String,
        metadata: ResolvedVersionMetadata,
        assets: List<AssetObjectDescriptor>
    ): IntegrityReport {
        val missing = mutableListOf<String>()
        var checked = 0

        fun checkFile(relativePath: String, expectedSha1: String) {
            checked += 1
            val file = File(sharedRoot, relativePath)
            if (!file.exists() || !MinecraftManifestRepository.sha1OfFile(file)
                    .equals(expectedSha1, ignoreCase = true)
            ) {
                missing.add(relativePath)
            }
        }

        checkFile(metadata.clientJar.path, metadata.clientJar.sha1)
        metadata.libraries
            .filterNot { LwjglCompatibilityManager.isDesktopOnlyArtifact(it.path.substringAfterLast('/')) }
            .forEach { checkFile("libraries/${it.path}", it.sha1) }
        assets.forEach { checkFile(it.relativeObjectPath, it.hash) }

        return IntegrityReport(
            instanceId = instanceId,
            missingOrCorruptPaths = missing,
            verifiedFileCount = checked - missing.size,
            totalCheckedCount = checked
        )
    }

    fun canLaunchOffline(instanceId: String, account: AccountProfile): Pair<Boolean, String> {
        val record = database.getById(instanceId)
            ?: return false to "Instance record not found in local database."
        if (record.status != InstallStatus.INSTALLED_VERIFIED) {
            return false to "Instance status is ${record.status.name}; verify or repair files first."
        }
        if (!account.isMicrosoftAuthenticated && !account.isLocalOffline) {
            return false to "Select a Local Player profile or sign in with Microsoft before launching."
        }
        val clientJar = File(sharedRoot, "versions/${record.versionId}/${record.versionId}.jar")
        if (!clientJar.exists() || clientJar.length() == 0L) {
            database.updateStatus(instanceId, InstallStatus.MISSING_FILES)
            return false to "Missing client JAR (${clientJar.absolutePath})."
        }
        val modeNote = if (account.isLocalOffline) {
            "LOCAL offline single-player profile"
        } else {
            "MICROSOFT account"
        }
        return true to "Verified local files ready for offline launch ($modeNote)."
    }

    fun deleteInstance(instanceId: String, removeGameDir: Boolean): Boolean {
        if (removeGameDir) {
            StorageManager.deleteInstanceDirectory(context, instanceId)
        }
        return database.delete(instanceId) > 0
    }
}
