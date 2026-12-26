package com.miniten.launcher.addons

import android.content.Context
import android.net.Uri
import com.miniten.launcher.core.DiagnosticLogBuffer
import com.miniten.launcher.core.GraphicsEnvironmentReport
import com.miniten.launcher.core.LogSeverity
import com.miniten.launcher.settings.RendererOption
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

enum class ShaderQualityPreset(val label: String, val shadowMapSize: Int) {
    LOW("Low", 512),
    MEDIUM("Medium", 1024),
    HIGH("High", 2048)
}

data class ShaderPackInfo(
    val fileName: String,
    val file: File,
    val hasGlslShaders: Boolean,
    val shaderEntryCount: Int,
    val enabled: Boolean,
    val compatibilityNote: String?
)

/**
 * Manages shader pack ZIP archives inside `<instanceDir>/shaderpacks/` and writes
 * real Iris/OptiFine configuration properties. Never claims a shader is actively
 * rendered in-game unless the renderer + shader loader actually load it.
 */
object ShaderPackManager {
    fun shaderPacksDir(instanceDir: File): File =
        File(instanceDir, "shaderpacks").apply { mkdirs() }

    fun evaluateRendererCompatibility(gfx: GraphicsEnvironmentReport): Pair<Boolean, String> {
        return when (gfx.selectedRenderer.option) {
            RendererOption.VULKAN_MOD ->
                gfx.selectedRenderer.isUsable to
                    if (gfx.selectedRenderer.isUsable) "MobileGlues ready (requires Iris/Sodium or OptiFine)."
                    else "MobileGlues native library (libmobileglues.so) not bundled."
            RendererOption.ZINK ->
                (gfx.supportsVulkan11 && gfx.selectedRenderer.isUsable) to
                    if (!gfx.supportsVulkan11) "Device lacks Vulkan 1.1+; Zink cannot run shaders."
                    else if (!gfx.selectedRenderer.isUsable) "Missing libOSMesa.so for Zink."
                    else "Zink Vulkan ready (heavy shaders may run slowly on mobile GPUs)."
            RendererOption.GL4ES ->
                false to "Holy GL4ES translates OpenGL 1.5–2.1 and cannot run modern GLSL 330/460 Iris shaders. Switch to MobileGlues or Zink."
            RendererOption.ANGLE ->
                false to "ANGLE backend shader compatibility is experimental and unverified."
        }
    }

    fun importFromSafUri(
        context: Context,
        uri: Uri,
        suggestedName: String,
        instanceDir: File,
        gfx: GraphicsEnvironmentReport
    ): Result<ShaderPackInfo> = runCatching {
        val cleanName = suggestedName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        require(cleanName.endsWith(".zip", ignoreCase = true)) {
            "Only shader pack .zip files can be imported."
        }
        val dest = File(shaderPacksDir(instanceDir), cleanName)
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to read selected shader ZIP.")
        stream.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        val info = inspectPack(dest, gfx)
        if (!info.hasGlslShaders) {
            dest.delete()
            throw IllegalArgumentException("Invalid shader pack: no GLSL files found inside shaders/.")
        }
        DiagnosticLogBuffer.log(
            LogSeverity.INFO,
            "Shaders",
            "Imported shader pack ${dest.name} (${info.shaderEntryCount} shader files).",
            context
        )
        info
    }

    fun listInstalled(instanceDir: File, gfx: GraphicsEnvironmentReport): List<ShaderPackInfo> {
        val dir = shaderPacksDir(instanceDir)
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".zip", true) }
            ?.sortedBy { it.name.lowercase() }.orEmpty()
        return files.map { inspectPack(it, gfx) }
    }

    fun writeActiveShaderConfig(
        instanceDir: File,
        shaderPackFileName: String?,
        preset: ShaderQualityPreset
    ) {
        val irisConfig = File(instanceDir, "config/iris.properties")
        irisConfig.parentFile?.mkdirs()
        irisConfig.writeText(
            buildString {
                appendLine("# Written by Miniten Launcher Phase 6 (requires Iris/Sodium mod in-game)")
                appendLine("enableShaders=${!shaderPackFileName.isNullOrBlank()}")
                appendLine("shaderPack=${shaderPackFileName.orEmpty()}")
                appendLine("maxShadowRenderDistance=${if (preset == ShaderQualityPreset.LOW) 8 else if (preset == ShaderQualityPreset.MEDIUM) 16 else 24}")
            }
        )

        val optifineConfig = File(instanceDir, "optionsshaders.txt")
        optifineConfig.writeText(
            buildString {
                appendLine("shaderPack=${shaderPackFileName ?: "OFF"}")
                appendLine("shadowResMul=${if (preset == ShaderQualityPreset.LOW) "0.5" else if (preset == ShaderQualityPreset.MEDIUM) "1.0" else "1.5"}")
                appendLine("renderResMul=${if (preset == ShaderQualityPreset.LOW) "0.75" else "1.0"}")
            }
        )
    }

    fun inspectPack(file: File, gfx: GraphicsEnvironmentReport): ShaderPackInfo {
        var shaderCount = 0
        runCatching {
            ZipFile(file).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val name = entries.nextElement().name.lowercase()
                    if (name.startsWith("shaders/") &&
                        (name.endsWith(".vsh") || name.endsWith(".fsh") || name.endsWith(".gsh"))
                    ) {
                        shaderCount += 1
                    }
                }
            }
        }
        val (rendererOk, note) = evaluateRendererCompatibility(gfx)
        return ShaderPackInfo(
            fileName = file.name,
            file = file,
            hasGlslShaders = shaderCount > 0,
            shaderEntryCount = shaderCount,
            enabled = false,
            compatibilityNote = if (!rendererOk) note else null
        )
    }
}
