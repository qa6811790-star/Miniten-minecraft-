package com.miniten.launcher.installer

import com.miniten.launcher.core.MinecraftManifestRepository
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay

/**
 * Resumable HTTP Range downloader with pause, retry (exponential backoff),
 * cancellation, and official SHA-1 integrity verification before commit.
 */
object ResumableDownloadTask {
    data class DownloadSpec(
        val url: String,
        val destination: File,
        val expectedSha1: String,
        val expectedSizeBytes: Long
    )

    sealed interface Outcome {
        data class Completed(val file: File, val skippedExisting: Boolean) : Outcome
        data class Paused(val partialBytes: Long) : Outcome
        data object Cancelled : Outcome
        data class Failed(val error: String) : Outcome
    }

    private val officialMojangHosts = setOf(
        "piston-meta.mojang.com",
        "piston-data.mojang.com",
        "launchermeta.mojang.com",
        "launcher.mojang.com",
        "libraries.minecraft.net",
        "resources.download.minecraft.net"
    )

    fun isOfficialMojangUrl(url: URL): Boolean =
        url.protocol == "https" && officialMojangHosts.contains(url.host.lowercase())

    suspend fun download(
        spec: DownloadSpec,
        isPaused: AtomicBoolean,
        isCancelled: AtomicBoolean,
        maxRetries: Int = 3,
        onProgressBytes: (bytesOnDisk: Long) -> Unit = {}
    ): Outcome {
        val url = URL(spec.url)
        if (!isOfficialMojangUrl(url)) {
            return Outcome.Failed("Refusing unofficial or non-HTTPS URL: ${spec.url}")
        }

        // Skip if verified file already exists locally
        if (spec.destination.exists() &&
            MinecraftManifestRepository.sha1OfFile(spec.destination)
                .equals(spec.expectedSha1, ignoreCase = true)
        ) {
            onProgressBytes(spec.destination.length())
            return Outcome.Completed(spec.destination, skippedExisting = true)
        }

        spec.destination.parentFile?.mkdirs()
        val partFile = File(spec.destination.parentFile, "${spec.destination.name}.part")

        var attempt = 0
        var lastError = "Unknown network error"

        while (attempt <= maxRetries) {
            if (isCancelled.get()) {
                partFile.delete()
                return Outcome.Cancelled
            }
            while (isPaused.get() && !isCancelled.get()) {
                delay(250L)
            }
            if (isCancelled.get()) {
                partFile.delete()
                return Outcome.Cancelled
            }

            try {
                val existingBytes = if (partFile.exists()) partFile.length() else 0L
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    requestMethod = "GET"
                    if (existingBytes > 0L) {
                        setRequestProperty("Range", "bytes=$existingBytes-")
                    }
                }

                try {
                    val code = conn.responseCode
                    val resuming = code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L
                    if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                        throw IOException("HTTP $code for ${spec.url}")
                    }

                    var written = if (resuming) existingBytes else 0L
                    conn.inputStream.use { input ->
                        FileOutputStream(partFile, resuming).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                if (isCancelled.get()) {
                                    output.flush()
                                    partFile.delete()
                                    return Outcome.Cancelled
                                }
                                if (isPaused.get()) {
                                    output.flush()
                                    while (isPaused.get() && !isCancelled.get()) {
                                        delay(250L)
                                    }
                                    if (isCancelled.get()) {
                                        partFile.delete()
                                        return Outcome.Cancelled
                                    }
                                }
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                written += read
                                onProgressBytes(written)
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }

                val actualSha1 = MinecraftManifestRepository.sha1OfFile(partFile)
                if (!actualSha1.equals(spec.expectedSha1, ignoreCase = true)) {
                    partFile.delete()
                    throw IOException(
                        "SHA-1 mismatch for ${spec.destination.name}: expected ${spec.expectedSha1}, got $actualSha1"
                    )
                }

                if (spec.destination.exists()) spec.destination.delete()
                if (!partFile.renameTo(spec.destination)) {
                    throw IOException("Failed to move verified file into ${spec.destination.absolutePath}")
                }
                return Outcome.Completed(spec.destination, skippedExisting = false)
            } catch (ex: Exception) {
                lastError = ex.message ?: ex::class.java.simpleName
                attempt += 1
                if (attempt <= maxRetries && !isCancelled.get() && !isPaused.get()) {
                    delay(800L * attempt)
                }
            }
        }

        return Outcome.Failed(lastError)
    }
}
