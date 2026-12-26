package com.miniten.launcher.core

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Real official Minecraft Java Edition metadata client and SHA-1 verified downloader.
 * Targets Mojang's official piston-meta & resources.download.minecraft.net endpoints.
 */
object MinecraftManifestRepository {
    const val OFFICIAL_MANIFEST_URL =
        "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
    const val OFFICIAL_RESOURCES_BASE =
        "https://resources.download.minecraft.net"

    suspend fun fetchVersionManifest(): Result<OfficialVersionManifest> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = httpGetText(OFFICIAL_MANIFEST_URL)
                val root = JSONObject(body)
                val latestObj = root.getJSONObject("latest")
                val latest = LatestReleasePointers(
                    release = latestObj.getString("release"),
                    snapshot = latestObj.getString("snapshot")
                )
                val versionsJson = root.getJSONArray("versions")
                val versions = ArrayList<ManifestVersionSummary>(versionsJson.length())
                for (i in 0 until versionsJson.length()) {
                    val v = versionsJson.getJSONObject(i)
                    versions.add(
                        ManifestVersionSummary(
                            id = v.getString("id"),
                            type = v.getString("type"),
                            url = v.getString("url"),
                            time = v.getString("time"),
                            releaseTime = v.getString("releaseTime"),
                            sha1 = v.optString("sha1").ifBlank { null }
                        )
                    )
                }
                OfficialVersionManifest(latest = latest, versions = versions)
            }
        }

    suspend fun fetchResolvedVersion(summary: ManifestVersionSummary): Result<ResolvedVersionMetadata> =
        fetchVersionJsonWithRaw(summary).map { it.second }

    suspend fun fetchVersionJsonWithRaw(summary: ManifestVersionSummary): Result<Pair<String, ResolvedVersionMetadata>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = httpGetText(summary.url)
                if (!summary.sha1.isNullOrBlank()) {
                    val actualSha1 = sha1OfBytes(body.toByteArray(Charsets.UTF_8))
                    check(actualSha1.equals(summary.sha1, ignoreCase = true)) {
                        "Version JSON SHA-1 mismatch for ${summary.id}: expected ${summary.sha1}, got $actualSha1"
                    }
                }
                body to parseVersionMetadata(JSONObject(body))
            }
        }

    fun parseVersionMetadata(root: JSONObject): ResolvedVersionMetadata {
        val downloads = root.getJSONObject("downloads")
        val clientObj = downloads.getJSONObject("client")
        val assetIndexObj = root.getJSONObject("assetIndex")
        val javaObj = root.optJSONObject("javaVersion")

        val libraries = parseLibraries(root.getJSONArray("libraries"))
        val jvmArgs = mutableListOf<String>()
        val gameArgs = mutableListOf<String>()

        val argumentsObj = root.optJSONObject("arguments")
        if (argumentsObj != null) {
            extractStringArguments(argumentsObj.optJSONArray("jvm"), jvmArgs)
            extractStringArguments(argumentsObj.optJSONArray("game"), gameArgs)
        } else {
            root.optString("minecraftArguments")
                .split(" ")
                .filter { it.isNotBlank() }
                .let { gameArgs.addAll(it) }
        }

        val loggingFileObj = root.optJSONObject("logging")?.optJSONObject("client")?.optJSONObject("file")
        val loggingConfig = loggingFileObj?.let { lf ->
            ArtifactDownload(
                path = "assets/log_configs/${lf.getString("id")}",
                url = lf.getString("url"),
                sha1 = lf.getString("sha1"),
                sizeBytes = lf.getLong("size")
            )
        }

        return ResolvedVersionMetadata(
            id = root.getString("id"),
            type = root.getString("type"),
            mainClass = root.getString("mainClass"),
            requiredJavaMajor = javaObj?.optInt("majorVersion", 8) ?: 8,
            clientJar = ArtifactDownload(
                path = "versions/${root.getString("id")}/${root.getString("id")}.jar",
                url = clientObj.getString("url"),
                sha1 = clientObj.getString("sha1"),
                sizeBytes = clientObj.getLong("size")
            ),
            assetIndex = AssetIndexDescriptor(
                id = assetIndexObj.getString("id"),
                url = assetIndexObj.getString("url"),
                sha1 = assetIndexObj.getString("sha1"),
                sizeBytes = assetIndexObj.getLong("size"),
                totalSizeBytes = assetIndexObj.optLong("totalSize", 0L)
            ),
            libraries = libraries,
            jvmArguments = jvmArgs,
            gameArguments = gameArgs,
            loggingConfig = loggingConfig
        )
    }

    /**
     * Downloads a single artifact and verifies its SHA-1 checksum before committing to disk.
     * Never reports success if checksum verification fails.
     */
    suspend fun downloadAndVerifyArtifact(
        artifact: ArtifactDownload,
        targetDir: File,
        onBytesRead: (Long) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val destination = File(targetDir, artifact.path)
            if (destination.exists() && sha1OfFile(destination).equals(artifact.sha1, ignoreCase = true)) {
                return@runCatching destination
            }

            destination.parentFile?.mkdirs()
            val tempFile = File(destination.parentFile, "${destination.name}.part")
            val digest = MessageDigest.getInstance("SHA-1")

            val conn = (URL(artifact.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                requestMethod = "GET"
            }
            try {
                val code = conn.responseCode
                check(code in 200..299) { "HTTP $code downloading ${artifact.url}" }
                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var total = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            total += read
                            onBytesRead(total)
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            val computedSha1 = digest.digest().joinToString("") { "%02x".format(it) }
            if (!computedSha1.equals(artifact.sha1, ignoreCase = true)) {
                tempFile.delete()
                throw IllegalStateException(
                    "SHA-1 verification failed for ${artifact.path}: expected ${artifact.sha1}, got $computedSha1"
                )
            }
            if (destination.exists()) destination.delete()
            check(tempFile.renameTo(destination)) { "Failed to move verified file into ${destination.path}" }
            destination
        }
    }

    private fun parseLibraries(array: JSONArray): List<LibraryArtifact> {
        val result = ArrayList<LibraryArtifact>(array.length())
        for (i in 0 until array.length()) {
            val lib = array.getJSONObject(i)
            val rules = lib.optJSONArray("rules")
            if (!isAllowedOnLinuxAndroid(rules)) continue

            val artifactObj = lib.optJSONObject("downloads")?.optJSONObject("artifact") ?: continue
            result.add(
                LibraryArtifact(
                    mavenCoordinate = lib.getString("name"),
                    path = artifactObj.getString("path"),
                    url = artifactObj.getString("url"),
                    sha1 = artifactObj.getString("sha1"),
                    sizeBytes = artifactObj.getLong("size")
                )
            )
        }
        return result
    }

    private fun isAllowedOnLinuxAndroid(rules: JSONArray?): Boolean {
        if (rules == null || rules.length() == 0) return true
        var allowed = false
        for (i in 0 until rules.length()) {
            val rule = rules.getJSONObject(i)
            val action = rule.getString("action")
            val osObj = rule.optJSONObject("os")
            val matchesOs = osObj == null || osObj.optString("name") == "linux"
            if (matchesOs) {
                allowed = action == "allow"
            }
        }
        return allowed
    }

    private fun extractStringArguments(array: JSONArray?, target: MutableList<String>) {
        if (array == null) return
        for (i in 0 until array.length()) {
            val entry = array.get(i)
            if (entry is String) target.add(entry)
        }
    }

    private fun httpGetText(urlString: String): String {
        val url = URL(urlString)
        check(url.protocol == "https") { "Refusing non-HTTPS manifest request: $urlString" }
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            check(code in 200..299) { "HTTP $code from $urlString" }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun sha1OfFile(file: File): String {
        val digest = MessageDigest.getInstance("SHA-1")
        FileInputStream(file).use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sha1OfBytes(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) }
}

data class ResolvedVersionMetadata(
    val id: String,
    val type: String,
    val mainClass: String,
    val requiredJavaMajor: Int,
    val clientJar: ArtifactDownload,
    val assetIndex: AssetIndexDescriptor,
    val libraries: List<LibraryArtifact>,
    val jvmArguments: List<String>,
    val gameArguments: List<String>,
    val loggingConfig: ArtifactDownload? = null
)

data class ArtifactDownload(
    val path: String,
    val url: String,
    val sha1: String,
    val sizeBytes: Long
)

data class LibraryArtifact(
    val mavenCoordinate: String,
    val path: String,
    val url: String,
    val sha1: String,
    val sizeBytes: Long
)

data class AssetIndexDescriptor(
    val id: String,
    val url: String,
    val sha1: String,
    val sizeBytes: Long,
    val totalSizeBytes: Long
)
