package com.miniten.launcher.addons

import android.content.Context
import android.net.Uri
import com.miniten.launcher.core.DiagnosticLogBuffer
import com.miniten.launcher.core.LogSeverity
import com.miniten.launcher.installer.ModLoaderType
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile
import org.json.JSONObject

data class InstalledModInfo(
    val fileName: String,
    val file: File,
    val modId: String,
    val displayName: String,
    val version: String,
    val detectedLoader: ModLoaderType,
    val requiredDeps: List<String>,
    val enabled: Boolean,
    val compatibilityWarning: String?
)

/**
 * Real Minecraft Java mod archive inspector & SAF importer connected directly to
 * Phase 4 isolated instance directories (`<instanceDir>/mods/`).
 * Enable/disable toggles `.jar` <-> `.jar.disabled` following standard loader conventions.
 */
object ModArchiveManager {
    fun modsDir(instanceDir: File): File = File(instanceDir, "mods").apply { mkdirs() }

    fun importFromSafUri(
        context: Context,
        uri: Uri,
        suggestedFileName: String,
        instanceDir: File,
        instanceLoader: ModLoaderType
    ): Result<InstalledModInfo> = runCatching {
        val cleanName = suggestedFileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        require(cleanName.endsWith(".jar", ignoreCase = true)) {
            "Only Minecraft mod .jar files can be imported."
        }
        val dest = File(modsDir(instanceDir), cleanName)
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Could not open selected file URI.")
        stream.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }

        val info = inspectModArchive(dest, instanceLoader)
        if (info.detectedLoader == ModLoaderType.VANILLA) {
            dest.delete()
            throw IllegalArgumentException(
                "Invalid mod archive: no fabric.mod.json, quilt.mod.json, mods.toml, or mcmod.info found."
            )
        }
        DiagnosticLogBuffer.log(
            LogSeverity.INFO,
            "ModManager",
            "Imported ${info.displayName} (${info.detectedLoader.label} ${info.version}) -> ${dest.name}",
            context
        )
        info
    }

    fun listInstalled(instanceDir: File, instanceLoader: ModLoaderType): List<InstalledModInfo> {
        val dir = modsDir(instanceDir)
        val files = dir.listFiles { f ->
            f.isFile && (f.name.endsWith(".jar", true) || f.name.endsWith(".jar.disabled", true))
        }?.sortedBy { it.name.lowercase() }.orEmpty()
        return files.map { inspectModArchive(it, instanceLoader) }
    }

    fun setEnabled(mod: InstalledModInfo, enable: Boolean): Result<File> = runCatching {
        val current = mod.file
        val targetName = if (enable) {
            current.name.removeSuffix(".disabled")
        } else if (current.name.endsWith(".disabled")) {
            current.name
        } else {
            "${current.name}.disabled"
        }
        val target = File(current.parentFile, targetName)
        check(current.renameTo(target)) { "Failed to rename ${current.name} -> $targetName" }
        target
    }

    fun remove(mod: InstalledModInfo): Boolean = mod.file.delete()

    fun inspectModArchive(file: File, instanceLoader: ModLoaderType): InstalledModInfo {
        val enabled = !file.name.endsWith(".disabled", ignoreCase = true)
        var loader = ModLoaderType.VANILLA
        var modId = file.nameWithoutExtension.removeSuffix(".jar")
        var displayName = modId
        var version = "unknown"
        val deps = mutableListOf<String>()

        runCatching {
            ZipFile(file).use { zip ->
                when {
                    zip.getEntry("fabric.mod.json") != null -> {
                        loader = ModLoaderType.FABRIC
                        val text = zip.getInputStream(zip.getEntry("fabric.mod.json")).bufferedReader().readText()
                        val json = JSONObject(text)
                        modId = json.optString("id", modId)
                        displayName = json.optString("name", modId)
                        version = json.optString("version", version)
                        json.optJSONObject("depends")?.keys()?.forEach { deps.add(it) }
                    }
                    zip.getEntry("quilt.mod.json") != null -> {
                        loader = ModLoaderType.QUILT
                        val text = zip.getInputStream(zip.getEntry("quilt.mod.json")).bufferedReader().readText()
                        val ql = JSONObject(text).optJSONObject("quilt_loader")
                        if (ql != null) {
                            modId = ql.optString("id", modId)
                            version = ql.optString("version", version)
                            displayName = ql.optJSONObject("metadata")?.optString("name", modId) ?: modId
                        }
                    }
                    zip.getEntry("META-INF/neoforge.mods.toml") != null -> {
                        loader = ModLoaderType.NEOFORGE
                        val text = zip.getInputStream(zip.getEntry("META-INF/neoforge.mods.toml")).bufferedReader().readText()
                        displayName = extractTomlValue(text, "displayName") ?: displayName
                        modId = extractTomlValue(text, "modId") ?: modId
                        version = extractTomlValue(text, "version") ?: version
                    }
                    zip.getEntry("META-INF/mods.toml") != null -> {
                        loader = ModLoaderType.FORGE
                        val text = zip.getInputStream(zip.getEntry("META-INF/mods.toml")).bufferedReader().readText()
                        displayName = extractTomlValue(text, "displayName") ?: displayName
                        modId = extractTomlValue(text, "modId") ?: modId
                        version = extractTomlValue(text, "version") ?: version
                    }
                    zip.getEntry("mcmod.info") != null -> {
                        loader = ModLoaderType.FORGE
                    }
                }
            }
        }

        val warning = when {
            loader == ModLoaderType.VANILLA -> "Unrecognized mod metadata; verify this is a valid Java Edition mod."
            instanceLoader != ModLoaderType.VANILLA && loader != instanceLoader &&
                !(instanceLoader == ModLoaderType.QUILT && loader == ModLoaderType.FABRIC) ->
                "Loader mismatch: mod targets ${loader.label}, instance uses ${instanceLoader.label}."
            else -> null
        }

        return InstalledModInfo(
            fileName = file.name,
            file = file,
            modId = modId,
            displayName = displayName,
            version = version,
            detectedLoader = loader,
            requiredDeps = deps,
            enabled = enabled,
            compatibilityWarning = warning
        )
    }

    private fun extractTomlValue(toml: String, key: String): String? =
        Regex("""^\s*$key\s*=\s*"([^"]+)"""", RegexOption.MULTILINE)
            .find(toml)?.groupValues?.get(1)
}
