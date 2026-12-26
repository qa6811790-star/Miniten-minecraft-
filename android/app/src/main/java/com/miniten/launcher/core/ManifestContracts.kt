package com.miniten.launcher.core

/**
 * Data transfer structures mirroring the official Mojang version_manifest_v2.json schema.
 * Ready to be parsed with kotlinx.serialization or Retrofit during Phase 2 integration.
 */
data class OfficialVersionManifest(
    val latest: LatestReleasePointers,
    val versions: List<ManifestVersionSummary>
)

data class LatestReleasePointers(
    val release: String,
    val snapshot: String
)

data class ManifestVersionSummary(
    val id: String,
    val type: String,
    val url: String,
    val time: String,
    val releaseTime: String,
    val sha1: String? = null
)
