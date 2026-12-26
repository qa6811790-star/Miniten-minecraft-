package com.miniten.launcher.models

enum class VersionChannel(val label: String) {
    RELEASE("Release"),
    SNAPSHOT("Snapshot"),
    INSTALLED("Installed")
}

data class GameVersion(
    val id: String,
    val title: String,
    val channel: VersionChannel,
    val releaseDate: String,
    val javaRequirement: String,
    val estimatedSizeMb: Int,
    val summary: String,
    val isSampleOnly: Boolean = true,
    val isInstalled: Boolean = false
)

enum class ModCategory(val label: String) {
    FORGE("Forge"),
    FABRIC("Fabric"),
    QUILT("Quilt"),
    INSTALLED_MODS("Installed Mods"),
    RESOURCE_PACKS("Resource Packs"),
    SHADER_PACKS("Shader Packs")
}

data class ModEntry(
    val id: String,
    val name: String,
    val loaderOrType: String,
    val version: String,
    val targetGameVersion: String,
    val author: String,
    val category: ModCategory,
    val description: String,
    val isSampleOnly: Boolean = true
)

enum class AccountType(val badge: String) {
    NONE("NONE"),
    LOCAL("LOCAL"),
    MICROSOFT("MICROSOFT")
}

data class LocalPlayerProfile(
    val profileId: String,
    val username: String,
    val offlineUuid: String,
    val createdAtMs: Long,
    val lastUsedAtMs: Long
)

data class AccountProfile(
    val type: AccountType = AccountType.NONE,
    val isAuthenticated: Boolean = false,
    val displayName: String = "No Account Selected",
    val accountType: String = "Not Connected",
    val uuidPreview: String = "Not linked",
    val localProfileId: String? = null
) {
    val isLocalOffline: Boolean get() = type == AccountType.LOCAL
    val isMicrosoftAuthenticated: Boolean get() = type == AccountType.MICROSOFT && isAuthenticated
}

data class DeviceResourceInfo(
    val availableRamMb: Long,
    val totalRamMb: Long,
    val availableStorageGb: Float,
    val totalStorageGb: Float,
    val architecture: String
)

enum class EnginePhaseStatus {
    NOT_CONFIGURED,
    READY
}
