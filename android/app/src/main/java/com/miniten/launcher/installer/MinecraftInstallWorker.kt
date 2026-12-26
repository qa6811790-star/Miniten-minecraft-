package com.miniten.launcher.installer

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.miniten.launcher.core.ManifestVersionSummary

/**
 * Android lifecycle-aware WorkManager CoroutineWorker for background Minecraft installation.
 * Publishes real byte/file progress via setProgress() and respects cancellation cleanly.
 */
class MinecraftInstallWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val engine = MinecraftInstallerEngine(appContext)

    override suspend fun doWork(): Result {
        val instanceId = inputData.getString(KEY_INSTANCE_ID) ?: return Result.failure()
        val versionId = inputData.getString(KEY_VERSION_ID) ?: return Result.failure()
        val versionType = inputData.getString(KEY_VERSION_TYPE) ?: "release"
        val versionUrl = inputData.getString(KEY_VERSION_URL) ?: return Result.failure()
        val versionSha1 = inputData.getString(KEY_VERSION_SHA1)
        val displayName = inputData.getString(KEY_DISPLAY_NAME) ?: versionId
        val forceReinstall = inputData.getBoolean(KEY_FORCE_REINSTALL, false)

        val summary = ManifestVersionSummary(
            id = versionId,
            type = versionType,
            url = versionUrl,
            time = "",
            releaseTime = "",
            sha1 = versionSha1
        )

        val result = engine.installOrRepair(
            instanceId = instanceId,
            displayName = displayName,
            summary = summary,
            forceReinstall = forceReinstall,
            onProgress = { snap ->
                if (isStopped) engine.pause()
                setProgressAsync(
                    workDataOf(
                        PROGRESS_PERCENT to snap.percent,
                        PROGRESS_COMPLETED_FILES to snap.completedFiles,
                        PROGRESS_TOTAL_FILES to snap.totalFiles,
                        PROGRESS_BYTES_DONE to snap.bytesDownloaded,
                        PROGRESS_BYTES_TOTAL to snap.totalBytes,
                        PROGRESS_CURRENT_FILE to snap.currentFile,
                        PROGRESS_PHASE to snap.phaseLabel
                    )
                )
            }
        )

        return if (result.isSuccess) {
            Result.success(workDataOf(KEY_INSTANCE_ID to instanceId))
        } else {
            val message = result.exceptionOrNull()?.message ?: "Installation failed"
            if (isStopped) {
                Result.retry()
            } else {
                Result.failure(workDataOf(KEY_ERROR to message))
            }
        }
    }

    companion object {
        const val KEY_INSTANCE_ID = "instance_id"
        const val KEY_VERSION_ID = "version_id"
        const val KEY_VERSION_TYPE = "version_type"
        const val KEY_VERSION_URL = "version_url"
        const val KEY_VERSION_SHA1 = "version_sha1"
        const val KEY_DISPLAY_NAME = "display_name"
        const val KEY_FORCE_REINSTALL = "force_reinstall"
        const val KEY_ERROR = "error"

        const val PROGRESS_PERCENT = "percent"
        const val PROGRESS_COMPLETED_FILES = "completed_files"
        const val PROGRESS_TOTAL_FILES = "total_files"
        const val PROGRESS_BYTES_DONE = "bytes_done"
        const val PROGRESS_BYTES_TOTAL = "bytes_total"
        const val PROGRESS_CURRENT_FILE = "current_file"
        const val PROGRESS_PHASE = "phase"

        fun enqueue(
            context: Context,
            instanceId: String,
            displayName: String,
            summary: ManifestVersionSummary,
            forceReinstall: Boolean = false
        ) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<MinecraftInstallWorker>()
                .setConstraints(constraints)
                .setInputData(
                    workDataOf(
                        KEY_INSTANCE_ID to instanceId,
                        KEY_DISPLAY_NAME to displayName,
                        KEY_VERSION_ID to summary.id,
                        KEY_VERSION_TYPE to summary.type,
                        KEY_VERSION_URL to summary.url,
                        KEY_VERSION_SHA1 to summary.sha1,
                        KEY_FORCE_REINSTALL to forceReinstall
                    )
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "install_$instanceId",
                ExistingWorkPolicy.KEEP,
                request
            )
        }
    }
}
