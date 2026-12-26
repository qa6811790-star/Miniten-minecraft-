package com.miniten.launcher.installer

/**
 * Legitimate upstream metadata endpoints and installer contracts for mod loaders.
 * Actual installer execution invokes the bundled JVM runtime once Phase 3 JRE is staged.
 */
object ModLoaderInstallerContracts {
    data class LoaderEndpointSpec(
        val loaderType: ModLoaderType,
        val metadataApiBase: String,
        val license: String,
        val requiresJvmInstaller: Boolean,
        val notes: String
    )

    val officialEndpoints: List<LoaderEndpointSpec> = listOf(
        LoaderEndpointSpec(
            loaderType = ModLoaderType.FABRIC,
            metadataApiBase = "https://meta.fabricmc.net/v2/versions/loader",
            license = "Apache-2.0",
            requiresJvmInstaller = false,
            notes = "Exposes direct profile JSON with Maven coordinates and SHA-1 metadata."
        ),
        LoaderEndpointSpec(
            loaderType = ModLoaderType.QUILT,
            metadataApiBase = "https://meta.quiltmc.org/v3/versions/loader",
            license = "Apache-2.0",
            requiresJvmInstaller = false,
            notes = "Exposes direct profile JSON compatible with standard library resolution."
        ),
        LoaderEndpointSpec(
            loaderType = ModLoaderType.FORGE,
            metadataApiBase = "https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json",
            license = "LGPL-2.1",
            requiresJvmInstaller = true,
            notes = "Requires running official Forge installer JAR through Phase 3 ARM64 OpenJDK."
        ),
        LoaderEndpointSpec(
            loaderType = ModLoaderType.NEOFORGE,
            metadataApiBase = "https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge",
            license = "LGPL-2.1",
            requiresJvmInstaller = true,
            notes = "Requires running official NeoForge installer JAR through Phase 3 ARM64 OpenJDK."
        )
    )

    fun specFor(type: ModLoaderType): LoaderEndpointSpec? =
        officialEndpoints.firstOrNull { it.loaderType == type }
}
