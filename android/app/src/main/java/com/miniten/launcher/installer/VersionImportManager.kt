package com.miniten.launcher.installer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.miniten.launcher.models.GameVersion
import com.miniten.launcher.models.VersionChannel
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipFile
import org.json.JSONObject

data class VersionImportResult(
    val versionId: String,
    val status: ImportStatus,
    val message: String,
    val extractedFiles: Int = 1,
    val sha1Verified: Boolean = false
)

enum class ImportStatus {
    READY,
    INCOMPLETE,
    DUPLICATE_UPDATED
}

/**
 * Upload-only Minecraft version importer and persistent local version catalog.
 *
 * Inspects actual JSON metadata and JAR entries rather than relying on filenames alone.
 * Performs zip-slip canonical path protection, client-vs-server JAR verification,
 * duplicate detection, optional SHA-1 verification, and safe version deletion.
 */
object VersionImportManager {
    private const val CLIENT_MAIN_CLASS = "net/minecraft/client/main/Main.class"
    private const val SERVER_BUNDLER_CLASS = "net/minecraft/bundler/Main.class"
    private const val MAX_ZIP_ENTRY_BYTES = 512L * 1024L * 1024L // 512 MB safety ceiling
    private const val MAX_JSON_BYTES = 16L * 1024L * 1024L // 16 MB safety ceiling

    private val safeIdRegex = Regex("^[a-zA-Z0-9._+-]{1,64}$")

    fun versionsRoot(context: Context): File =
        File(StorageManager.sharedRoot(context), "versions").apply { mkdirs() }

    /**
     * Scans only real user-imported version directories on disk.
     * Returns an empty list on first launch with zero hardcoded or default entries.
     */
    fun listImportedVersions(context: Context): List<GameVersion> {
        val root = versionsRoot(context)
        val dirs = root.listFiles { f -> f.isDirectory } ?: return emptyList()

        return dirs.mapNotNull { dir ->
            val dirId = dir.name
            if (!safeIdRegex.matches(dirId)) return@mapNotNull null

            val jsonFile = File(dir, "$dirId.json")
            val jarFile = File(dir, "$dirId.jar")
            val hasJson = jsonFile.isFile && jsonFile.length() > 0L
            val hasJar = jarFile.isFile && jarFile.length() > 0L
            if (!hasJson && !hasJar) return@mapNotNull null

            val meta = if (hasJson) parseVersionJson(jsonFile) else null
            val jarMeta = if (hasJar) inspectJarMetadata(jarFile) else null

            val resolvedId = meta?.id ?: jarMeta?.id ?: dirId
            val isComplete = hasJson && hasJar && (jarMeta?.isValidClientJar == true)
            val channel = if (meta?.type.equals("snapshot", ignoreCase = true)) {
                VersionChannel.SNAPSHOT
            } else {
                VersionChannel.RELEASE
            }
            val javaReq = when {
                meta?.javaMajor != null -> "Java ${meta.javaMajor}"
                jarMeta?.javaMajor != null -> "Java ${jarMeta.javaMajor}"
                else -> "Unknown Java"
            }
            val sizeMb = ((if (hasJar) jarFile.length() else 0L) +
                (if (hasJson) jsonFile.length() else 0L)) / (1024L * 1024L)

            val summary = when {
                isComplete -> "Imported locally · Verified client JAR & version JSON."
                hasJson && !hasJar -> "Incomplete · Missing client JAR ($resolvedId.jar)."
                !hasJson && hasJar && jarMeta?.isValidClientJar == true ->
                    "Incomplete · Missing version JSON ($resolvedId.json)."
                else -> "Incomplete · Client JAR failed integrity check."
            }

            GameVersion(
                id = resolvedId,
                title = "${if (channel == VersionChannel.SNAPSHOT) "Snapshot" else "Version"} $resolvedId",
                channel = channel,
                releaseDate = meta?.releaseDate?.take(10) ?: "Local import",
                javaRequirement = javaReq,
                estimatedSizeMb = sizeMb.toInt().coerceAtLeast(1),
                summary = summary,
                isSampleOnly = false,
                isInstalled = isComplete
            )
        }.sortedByDescending { it.id }
    }

    /**
     * Imports a user-selected .json (version metadata), .jar (client JAR),
     * or .zip (complete version package) from Android Storage Access Framework.
     */
    fun importFromSaf(
        context: Context,
        uri: Uri,
        fallbackVersionId: String? = null
    ): Result<VersionImportResult> = runCatching {
        val displayName = resolveDisplayName(context, uri)
        val tempFile = File(context.cacheDir, "miniten_import_${System.currentTimeMillis()}_${sanitizeFileName(displayName)}")
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Could not open selected file.")
            input.use { src ->
                FileOutputStream(tempFile).use { dst ->
                    src.copyTo(dst)
                }
            }
            if (tempFile.length() == 0L) {
                throw IllegalArgumentException("Selected file is empty.")
            }

            val lower = displayName.lowercase(Locale.ROOT)
            when {
                lower.endsWith(".json") -> importVersionJson(context, tempFile)
                lower.endsWith(".jar") -> importClientJar(context, tempFile, displayName, fallbackVersionId)
                lower.endsWith(".zip") -> importVersionPackageZip(context, tempFile)
                looksLikeJson(tempFile) -> importVersionJson(context, tempFile)
                isValidZip(tempFile) -> {
                    if (isClientOrServerJar(tempFile)) {
                        importClientJar(context, tempFile, displayName, fallbackVersionId)
                    } else {
                        importVersionPackageZip(context, tempFile)
                    }
                }
                else -> throw IllegalArgumentException(
                    "Unsupported file type \"$displayName\". Upload a Minecraft .json, .jar, or .zip package."
                )
            }
        } finally {
            tempFile.delete()
        }
    }

    /**
     * Manually removes an imported version directory after strict path-containment validation.
     */
    fun deleteVersion(context: Context, versionId: String): Result<Unit> = runCatching {
        val safeId = validateSafeVersionId(versionId)
        val root = versionsRoot(context).canonicalFile
        val target = File(root, safeId).canonicalFile
        if (!target.path.startsWith(root.path + File.separator)) {
            throw SecurityException("Invalid version directory path.")
        }
        if (target.exists() && !target.deleteRecursively()) {
            throw IllegalStateException("Could not delete version directory $safeId.")
        }
    }

    private fun importVersionJson(context: Context, file: File): VersionImportResult {
        if (file.length() > MAX_JSON_BYTES) {
            throw IllegalArgumentException("Version JSON exceeds 16 MB safety limit.")
        }
        val meta = parseVersionJson(file)
            ?: throw IllegalArgumentException("Invalid Minecraft version JSON metadata (missing required \"id\" field).")
        val versionId = validateSafeVersionId(meta.id)

        val versionDir = File(versionsRoot(context), versionId).apply { mkdirs() }
        val targetJson = File(versionDir, "$versionId.json")
        val targetJar = File(versionDir, "$versionId.jar")
        val hadJson = targetJson.isFile && targetJson.length() > 0L

        file.copyTo(targetJson, overwrite = true)

        val jarValid = if (targetJar.isFile && targetJar.length() > 0L) {
            val jarMeta = inspectJarMetadata(targetJar)
            val shaOk = meta.clientSha1.isNullOrBlank() ||
                sha1Hex(targetJar).equals(meta.clientSha1, ignoreCase = true)
            if (!shaOk) {
                return VersionImportResult(
                    versionId = versionId,
                    status = ImportStatus.INCOMPLETE,
                    message = "Imported $versionId.json, but existing $versionId.jar failed SHA-1 verification. Re-upload the matching client JAR."
                )
            }
            jarMeta?.isValidClientJar == true
        } else {
            false
        }

        return when {
            jarValid && hadJson -> VersionImportResult(
                versionId = versionId,
                status = ImportStatus.DUPLICATE_UPDATED,
                message = "Updated existing version JSON for $versionId. Version is Ready.",
                sha1Verified = !meta.clientSha1.isNullOrBlank()
            )
            jarValid -> VersionImportResult(
                versionId = versionId,
                status = ImportStatus.READY,
                message = "Imported $versionId.json and verified matching client JAR. Version is Ready.",
                sha1Verified = !meta.clientSha1.isNullOrBlank()
            )
            else -> VersionImportResult(
                versionId = versionId,
                status = ImportStatus.INCOMPLETE,
                message = "Imported $versionId.json as Incomplete. Upload the matching $versionId client JAR to enable Play."
            )
        }
    }

    private fun importClientJar(
        context: Context,
        file: File,
        displayName: String,
        fallbackVersionId: String?
    ): VersionImportResult {
        val jarMeta = inspectJarMetadata(file)
            ?: throw IllegalArgumentException("File \"$displayName\" is not a valid ZIP/JAR archive.")
        if (jarMeta.isServerBundler) {
            throw IllegalArgumentException(
                "Rejected dedicated server JAR ($SERVER_BUNDLER_CLASS detected). Upload the Minecraft client JAR."
            )
        }
        if (!jarMeta.isValidClientJar) {
            throw IllegalArgumentException(
                "Rejected JAR: missing $CLIENT_MAIN_CLASS. Upload a genuine Minecraft Java client JAR."
            )
        }

        val candidateId = jarMeta.id
            ?: fallbackVersionId?.takeIf { it.isNotBlank() }
            ?: displayName.substringBeforeLast('.').takeIf { safeIdRegex.matches(it) }
            ?: throw IllegalArgumentException(
                "Could not determine Minecraft version ID from JAR metadata. Import the version JSON first or upload a ZIP package."
            )
        val versionId = validateSafeVersionId(candidateId)

        val versionDir = File(versionsRoot(context), versionId).apply { mkdirs() }
        val targetJar = File(versionDir, "$versionId.jar")
        val targetJson = File(versionDir, "$versionId.json")
        val hadJar = targetJar.isFile && targetJar.length() > 0L

        val jsonMeta = if (targetJson.isFile && targetJson.length() > 0L) parseVersionJson(targetJson) else null
        var shaVerified = false
        if (jsonMeta != null && !jsonMeta.clientSha1.isNullOrBlank()) {
            val actualSha = sha1Hex(file)
            if (!actualSha.equals(jsonMeta.clientSha1, ignoreCase = true)) {
                throw IllegalArgumentException(
                    "Client JAR SHA-1 mismatch for $versionId (expected ${jsonMeta.clientSha1.take(12)}…, got ${actualSha.take(12)}…)."
                )
            }
            shaVerified = true
        }

        file.copyTo(targetJar, overwrite = true)

        return when {
            jsonMeta != null && hadJar -> VersionImportResult(
                versionId = versionId,
                status = ImportStatus.DUPLICATE_UPDATED,
                message = "Updated existing client JAR for $versionId. Version is Ready.",
                sha1Verified = shaVerified
            )
            jsonMeta != null -> VersionImportResult(
                versionId = versionId,
                status = ImportStatus.READY,
                message = "Imported client JAR for $versionId. Version is Ready.",
                sha1Verified = shaVerified
            )
            else -> VersionImportResult(
                versionId = versionId,
                status = ImportStatus.INCOMPLETE,
                message = "Imported $versionId.jar as Incomplete. Upload $versionId.json metadata to enable Play."
            )
        }
    }

    private fun importVersionPackageZip(context: Context, file: File): VersionImportResult {
        val sharedRoot = StorageManager.sharedRoot(context).apply { mkdirs() }
        val allowedRoots = setOf("versions", "libraries", "assets", "runtime", "natives")

        var detectedVersionId: String? = null
        var detectedJsonFile: File? = null
        var detectedJarFile: File? = null
        var extractedCount = 0

        ZipFile(file).use { zip ->
            val entries = zip.entries().toList().filter { !it.isDirectory }
            if (entries.isEmpty()) {
                throw IllegalArgumentException("ZIP package is empty.")
            }

            // Pass 1: discover version ID from actual JSON metadata inside the ZIP (not filename)
            for (entry in entries) {
                val cleanName = normalizeZipEntryName(entry.name) ?: continue
                val base = cleanName.substringAfterLast('/')
                if (base.endsWith(".json", ignoreCase = true) &&
                    !cleanName.contains("assets/indexes/", ignoreCase = true) &&
                    entry.size in 1L..MAX_JSON_BYTES
                ) {
                    val parsed = zip.getInputStream(entry).use { stream ->
                        runCatching { parseVersionJsonText(stream.bufferedReader().readText()) }.getOrNull()
                    }
                    if (parsed != null && safeIdRegex.matches(parsed.id)) {
                        detectedVersionId = parsed.id
                        break
                    }
                }
            }

            // Pass 2: extract safely with zip-slip protection into allowed subdirectories
            val stagedTempDir = File(context.cacheDir, "miniten_zip_stage_${System.currentTimeMillis()}").apply { mkdirs() }
            try {
                for (entry in entries) {
                    val cleanName = normalizeZipEntryName(entry.name) ?: continue
                    val topSegment = cleanName.substringBefore('/')
                    val destFile: File = when {
                        topSegment in allowedRoots && cleanName.contains('/') -> {
                            safeChild(sharedRoot, cleanName)
                        }
                        cleanName.endsWith(".json", ignoreCase = true) || cleanName.endsWith(".jar", ignoreCase = true) -> {
                            safeChild(stagedTempDir, cleanName.substringAfterLast('/'))
                        }
                        else -> continue
                    }

                    destFile.parentFile?.mkdirs()
                    var written = 0L
                    zip.getInputStream(entry).use { src ->
                        FileOutputStream(destFile).use { dst ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = src.read(buf)
                                if (read <= 0) break
                                written += read
                                if (written > MAX_ZIP_ENTRY_BYTES) {
                                    throw SecurityException("ZIP entry exceeds maximum allowed size.")
                                }
                                dst.write(buf, 0, read)
                            }
                        }
                    }
                    extractedCount++

                    if (destFile.parentFile?.parentFile?.name == "versions") {
                        if (destFile.extension.equals("json", ignoreCase = true)) detectedJsonFile = destFile
                        if (destFile.extension.equals("jar", ignoreCase = true)) detectedJarFile = destFile
                    }
                }

                // Handle flat ZIP packages containing loose .json / .jar files
                val stagedFiles = stagedTempDir.listFiles().orEmpty()
                val flatJson = stagedFiles.firstOrNull { it.extension.equals("json", ignoreCase = true) }
                val flatJar = stagedFiles.firstOrNull { it.extension.equals("jar", ignoreCase = true) }

                if (detectedVersionId == null && flatJson != null) {
                    detectedVersionId = parseVersionJson(flatJson)?.id
                }
                if (detectedVersionId == null && flatJar != null) {
                    detectedVersionId = inspectJarMetadata(flatJar)?.id
                }

                val versionId = detectedVersionId?.let { validateSafeVersionId(it) }
                    ?: throw IllegalArgumentException(
                        "No Minecraft version metadata found inside ZIP package. Expected version JSON or client JAR with version.json."
                    )

                val versionDir = File(versionsRoot(context), versionId).apply { mkdirs() }
                if (flatJson != null && detectedJsonFile == null) {
                    val dst = File(versionDir, "$versionId.json")
                    flatJson.copyTo(dst, overwrite = true)
                    detectedJsonFile = dst
                }
                if (flatJar != null && detectedJarFile == null) {
                    val dst = File(versionDir, "$versionId.jar")
                    flatJar.copyTo(dst, overwrite = true)
                    detectedJarFile = dst
                }
            } finally {
                stagedTempDir.deleteRecursively()
            }
        }

        val versionId = validateSafeVersionId(detectedVersionId!!)
        val versionDir = File(versionsRoot(context), versionId)
        val jsonFile = File(versionDir, "$versionId.json")
        val jarFile = File(versionDir, "$versionId.jar")

        val hasJson = jsonFile.isFile && jsonFile.length() > 0L
        val jarMeta = if (jarFile.isFile && jarFile.length() > 0L) inspectJarMetadata(jarFile) else null
        val hasValidJar = jarMeta?.isValidClientJar == true
        val jsonMeta = if (hasJson) parseVersionJson(jsonFile) else null

        val shaOk = if (hasValidJar && !jsonMeta?.clientSha1.isNullOrBlank()) {
            sha1Hex(jarFile).equals(jsonMeta?.clientSha1, ignoreCase = true)
        } else {
            true
        }

        val isReady = hasJson && hasValidJar && shaOk
        return VersionImportResult(
            versionId = versionId,
            status = if (isReady) ImportStatus.READY else ImportStatus.INCOMPLETE,
            message = if (isReady) {
                "Imported package for Minecraft $versionId ($extractedCount files). Ready to play."
            } else {
                "Imported package for $versionId ($extractedCount files) as Incomplete."
            },
            extractedFiles = extractedCount,
            sha1Verified = hasValidJar && !jsonMeta?.clientSha1.isNullOrBlank() && shaOk
        )
    }

    private data class ParsedVersionJson(
        val id: String,
        val type: String?,
        val releaseDate: String?,
        val javaMajor: Int?,
        val clientSha1: String?
    )

    private data class JarMetadata(
        val id: String?,
        val javaMajor: Int?,
        val isValidClientJar: Boolean,
        val isServerBundler: Boolean
    )

    private fun parseVersionJson(file: File): ParsedVersionJson? = runCatching {
        parseVersionJsonText(file.readText())
    }.getOrNull()

    private fun parseVersionJsonText(raw: String): ParsedVersionJson? = runCatching {
        val obj = JSONObject(raw)
        val id = obj.optString("id").trim()
        if (id.isEmpty()) return null
        val hasMinecraftShape = obj.has("mainClass") || obj.has("downloads") ||
            obj.has("libraries") || obj.has("inheritsFrom")
        if (!hasMinecraftShape) return null

        val javaMajor = obj.optJSONObject("javaVersion")?.optInt("majorVersion")?.takeIf { it > 0 }
        val clientSha1 = obj.optJSONObject("downloads")
            ?.optJSONObject("client")
            ?.optString("sha1")
            ?.takeIf { it.isNotBlank() }
        ParsedVersionJson(
            id = id,
            type = obj.optString("type").takeIf { it.isNotBlank() },
            releaseDate = obj.optString("releaseTime").takeIf { it.isNotBlank() },
            javaMajor = javaMajor,
            clientSha1 = clientSha1
        )
    }.getOrNull()

    private fun inspectJarMetadata(file: File): JarMetadata? = runCatching {
        ZipFile(file).use { zip ->
            val hasClientMain = zip.getEntry(CLIENT_MAIN_CLASS) != null
            val hasServerBundler = zip.getEntry(SERVER_BUNDLER_CLASS) != null
            val versionEntry = zip.getEntry("version.json")
            var id: String? = null
            var javaMajor: Int? = null
            if (versionEntry != null && versionEntry.size in 1L..256_000L) {
                val text = zip.getInputStream(versionEntry).bufferedReader().readText()
                val obj = runCatching { JSONObject(text) }.getOrNull()
                if (obj != null) {
                    id = obj.optString("id").trim().takeIf { it.isNotEmpty() && safeIdRegex.matches(it) }
                    javaMajor = obj.optInt("java_version").takeIf { it > 0 }
                        ?: obj.optJSONObject("java_component")?.optInt("major_version")?.takeIf { it > 0 }
                }
            }
            JarMetadata(
                id = id,
                javaMajor = javaMajor,
                isValidClientJar = hasClientMain && !hasServerBundler,
                isServerBundler = hasServerBundler
            )
        }
    }.getOrNull()

    private fun isValidZip(file: File): Boolean =
        runCatching { ZipFile(file).use { it.size() >= 0 } }.getOrDefault(false)

    private fun isClientOrServerJar(file: File): Boolean = runCatching {
        ZipFile(file).use { zip ->
            zip.getEntry(CLIENT_MAIN_CLASS) != null || zip.getEntry(SERVER_BUNDLER_CLASS) != null
        }
    }.getOrDefault(false)

    private fun looksLikeJson(file: File): Boolean = runCatching {
        val text = file.inputStream().use { s ->
            val buf = ByteArray(128)
            val n = s.read(buf)
            if (n > 0) String(buf, 0, n) else ""
        }
        text.trimStart().startsWith("{")
    }.getOrDefault(false)

    private fun normalizeZipEntryName(raw: String): String? {
        val cleaned = raw.replace('\\', '/').trimStart('/')
        if (cleaned.isEmpty() || cleaned.contains("..") || cleaned.startsWith("/")) {
            throw SecurityException("Unsafe path detected inside ZIP archive: $raw")
        }
        return cleaned
    }

    private fun safeChild(baseDir: File, relativePath: String): File {
        val canonicalBase = baseDir.canonicalFile
        val target = File(canonicalBase, relativePath).canonicalFile
        if (!target.path.startsWith(canonicalBase.path + File.separator)) {
            throw SecurityException("ZIP path traversal blocked: $relativePath")
        }
        return target
    }

    private fun validateSafeVersionId(raw: String): String {
        val trimmed = raw.trim()
        if (!safeIdRegex.matches(trimmed) || trimmed.contains("..")) {
            throw IllegalArgumentException("Invalid Minecraft version identifier: \"$raw\".")
        }
        return trimmed
    }

    private fun sanitizeFileName(name: String): String =
        name.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(64).ifBlank { "upload.bin" }

    private fun resolveDisplayName(context: Context, uri: Uri): String =
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "upload.bin"

    private fun sha1Hex(file: File): String {
        val md = MessageDigest.getInstance("SHA-1")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
