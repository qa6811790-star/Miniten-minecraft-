package com.miniten.launcher.core

import com.miniten.launcher.models.GameVersion
import com.miniten.launcher.models.ModCategory
import com.miniten.launcher.models.ModEntry
import com.miniten.launcher.models.VersionChannel

/**
 * No Minecraft versions are preloaded. Versions are populated strictly from
 * user-uploaded packages via VersionImportManager.
 */
object SampleDataProvider {
    val sampleVersions: List<GameVersion> = emptyList()

    val sampleMods: List<ModEntry> = listOf(
        ModEntry(
            id = "fabric-api-sample",
            name = "Fabric API (Sample Slot)",
            loaderOrType = "Fabric",
            version = "0.110.5",
            targetGameVersion = "1.21.4",
            author = "Core Hook Preview",
            category = ModCategory.FABRIC,
            description = "Placeholder slot showing how Fabric library entries will display once connected."
        ),
        ModEntry(
            id = "forge-loader-sample",
            name = "Forge Loader Profile (Sample)",
            loaderOrType = "Forge",
            version = "54.0.12",
            targetGameVersion = "1.21.4",
            author = "Loader Target",
            category = ModCategory.FORGE,
            description = "Interface preview for Forge profile management in Phase 2."
        ),
        ModEntry(
            id = "quilt-loader-sample",
            name = "Quilt Standard Lib (Sample)",
            loaderOrType = "Quilt",
            version = "9.1.0",
            targetGameVersion = "1.20.4",
            author = "Quilt Slot",
            category = ModCategory.QUILT,
            description = "Preview card illustrating Quilt loader compatibility metadata."
        )
    )
}
