package com.miniten.launcher.core

import java.io.File

/**
 * Constructs the ordered Java classpath from resolved Mojang version metadata,
 * downloaded Maven libraries, the client JAR, and Amethyst/Pojav LWJGL3 bridge JARs.
 */
object ClasspathBuilder {
    data class ClasspathResult(
        val entries: List<File>,
        val missingEntries: List<File>
    ) {
        val isComplete: Boolean get() = missingEntries.isEmpty() && entries.isNotEmpty()
        fun toJvmClasspathString(): String =
            entries.joinToString(separator = File.pathSeparator) { it.absolutePath }
    }

    fun build(
        gameDir: File,
        lwjglBridgeDir: File,
        metadata: ResolvedVersionMetadata
    ): ClasspathResult {
        val found = mutableListOf<File>()
        val missing = mutableListOf<File>()

        // 1. Prioritize Android-compatible jre_lwjgl3glfw bridge JARs ahead of desktop LWJGL
        val lwjglJars = lwjglBridgeDir
            .takeIf { it.exists() && it.isDirectory }
            ?.listFiles { f -> f.isFile && f.extension == "jar" }
            ?.sortedBy { it.name }
            .orEmpty()
        found.addAll(lwjglJars)

        // 2. Resolved Mojang library artifacts (excluding desktop-only native JARs incompatible with Android ARM64)
        val librariesRoot = File(gameDir, "libraries")
        metadata.libraries
            .filterNot { LwjglCompatibilityManager.isDesktopOnlyArtifact(it.path.substringAfterLast('/')) }
            .forEach { lib ->
                val file = File(librariesRoot, lib.path)
                if (file.exists() && file.length() > 0L) {
                    found.add(file)
                } else {
                    missing.add(file)
                }
            }

        // 3. Minecraft client JAR
        val clientJar = File(gameDir, metadata.clientJar.path)
        if (clientJar.exists() && clientJar.length() > 0L) {
            found.add(clientJar)
        } else {
            missing.add(clientJar)
        }

        return ClasspathResult(entries = found, missingEntries = missing)
    }
}
