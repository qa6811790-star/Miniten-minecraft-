package com.miniten.launcher.addons

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile
import org.json.JSONObject

data class ResourcePackInfo(
    val fileName: String,
    val file: File,
    val description: String,
    val packFormat: Int,
    val hasThumbnailPng: Boolean,
    val thumbnailBytes: ByteArray?,
    val enabled: Boolean,
    val priorityOrder: Int,
    val compatibilityWarning: String?
)

/**
 * Manages Minecraft Java resource packs inside `<instanceDir>/resourcepacks/`,
 * reads pack.mcmeta & pack.png, validates pack_format compatibility, and persists
 * priority ordering directly into `<instanceDir>/options.txt`.
 */
object ResourcePackManager {
    private val versionToPackFormat = mapOf(
        "1.19.4" to 13,
        "1.20.1" to 15,
        "1.20.4" to 22,
        "1.21.1" to 34,
        "1.21.4" to 46
    )

    fun packsDir(instanceDir: File): File =
        File(instanceDir, "resourcepacks").apply { mkdirs() }

    fun importFromSafUri(
        context: Context,
        uri: Uri,
        suggestedName: String,
        instanceDir: File,
        targetGameVersion: String
    ): Result<ResourcePackInfo> = runCatching {
        val cleanName = suggestedName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        require(cleanName.endsWith(".zip", ignoreCase = true)) {
            "Only resource pack .zip files can be imported."
        }
        val dest = File(packsDir(instanceDir), cleanName)
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open selected resource pack ZIP.")
        stream.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        val info = inspectPack(dest, enabled = false, priorityOrder = 0, targetGameVersion = targetGameVersion)
        if (info.packFormat <= 0) {
            dest.delete()
            throw IllegalArgumentException("Invalid resource pack: missing valid pack.mcmeta.")
        }
        info
    }

    fun inspectPack(
        file: File,
        enabled: Boolean,
        priorityOrder: Int,
        targetGameVersion: String
    ): ResourcePackInfo {
        var packFormat = -1
        var description = "No description"
        var thumb: ByteArray? = null

        runCatching {
            ZipFile(file).use { zip ->
                zip.getEntry("pack.mcmeta")?.let { entry ->
                    val json = JSONObject(zip.getInputStream(entry).bufferedReader().readText())
                    val packObj = json.optJSONObject("pack")
                    if (packObj != null) {
                        packFormat = packObj.optInt("pack_format", -1)
                        description = packObj.optString("description", description)
                    }
                }
                zip.getEntry("pack.png")?.let { entry ->
                    thumb = zip.getInputStream(entry).readBytes()
                }
            }
        }

        val expected = versionToPackFormat[targetGameVersion]
        val warning = when {
            packFormat <= 0 -> "Missing pack.mcmeta metadata."
            expected != null && packFormat != expected ->
                "Pack format $packFormat differs from expected format $expected for $targetGameVersion."
            else -> null
        }

        return ResourcePackInfo(
            fileName = file.name,
            file = file,
            description = description,
            packFormat = packFormat,
            hasThumbnailPng = thumb != null,
            thumbnailBytes = thumb,
            enabled = enabled,
            priorityOrder = priorityOrder,
            compatibilityWarning = warning
        )
    }

    fun persistPriorityToOptionsTxt(instanceDir: File, enabledOrderedFileNames: List<String>) {
        val optionsFile = File(instanceDir, "options.txt")
        val existingLines = if (optionsFile.exists()) optionsFile.readLines().toMutableList() else mutableListOf()
        val formatted = enabledOrderedFileNames.joinToString(",") { "\"file/$it\"" }
        val newLine = "resourcePacks:[$formatted]"

        val idx = existingLines.indexOfFirst { it.startsWith("resourcePacks:") }
        if (idx >= 0) existingLines[idx] = newLine else existingLines.add(newLine)
        optionsFile.parentFile?.mkdirs()
        optionsFile.writeText(existingLines.joinToString("\n") + "\n")
    }
}
