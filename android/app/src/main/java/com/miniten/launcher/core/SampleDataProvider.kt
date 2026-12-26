package com.miniten.launcher.core

import com.miniten.launcher.models.GameVersion
import com.miniten.launcher.models.ModCategory
import com.miniten.launcher.models.ModEntry
import com.miniten.launcher.models.VersionChannel

/**
 * Clearly marked sample catalog used strictly in Phase 1 UI preview.
 * None of these entries represent downloaded or installed files.
 */
object SampleDataProvider {
    val sampleVersions: List<GameVersion> = listOf(
        GameVersion(
            id = "1.21.4",
            title = "Release 1.21.4",
            channel = VersionChannel.RELEASE,
            releaseDate = "Dec 2024",
            javaRequirement = "Java 21",
            estimatedSizeMb = 420,
            summary = "Sample catalog entry awaiting official manifest sync.",
            isSampleOnly = true,
            isInstalled = false
        ),
        GameVersion(
            id = "1.20.4",
            title = "Release 1.20.4",
            channel = VersionChannel.RELEASE,
            releaseDate = "Dec 2023",
            javaRequirement = "Java 17",
            estimatedSizeMb = 385,
            summary = "Popular release target for Fabric and Forge modpacks (sample entry).",
            isSampleOnly = true,
            isInstalled = false
        ),
        GameVersion(
            id = "1.19.4",
            title = "Release 1.19.4",
            channel = VersionChannel.RELEASE,
            releaseDate = "Mar 2023",
            javaRequirement = "Java 17",
            estimatedSizeMb = 350,
            summary = "Legacy mod compatibility target (sample entry).",
            isSampleOnly = true,
            isInstalled = false
        ),
        GameVersion(
            id = "25w06a",
            title = "Snapshot 25w06a",
            channel = VersionChannel.SNAPSHOT,
            releaseDate = "Feb 2025",
            javaRequirement = "Java 21",
            estimatedSizeMb = 435,
            summary = "Preview snapshot entry for Phase 2 manifest testing.",
            isSampleOnly = true,
            isInstalled = false
        )
    )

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
