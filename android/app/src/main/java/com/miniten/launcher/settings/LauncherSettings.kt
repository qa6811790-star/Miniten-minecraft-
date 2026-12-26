package com.miniten.launcher.settings

enum class RendererOption(val label: String, val note: String) {
    GL4ES("Holy GL4ES", "Balanced OpenGL ES translation"),
    ZINK("Zink (Vulkan)", "Requires Vulkan 1.1+ driver"),
    ANGLE("ANGLE", "Low-overhead experimental backend"),
    VULKAN_MOD("Native Vulkan", "Planned Phase 2 extension")
}

enum class GraphicsQualityPreset(
    val label: String,
    val renderDistanceChunks: Int,
    val fpsCap: Int,
    val resolutionScalePercent: Int,
    val minecraftGraphicsMode: Int,
    val note: String
) {
    LOW("Low", 4, 30, 65, 0, "Fast graphics, 4 chunks, 65% scale for entry-level devices."),
    MEDIUM("Medium", 8, 60, 80, 1, "Fancy graphics, 8 chunks, 80% scale balanced for ARM64 phones."),
    HIGH("High", 12, 60, 100, 1, "Fancy graphics, 12 chunks, 100% scale for flagship GPUs.")
}

enum class LauncherThemeOption(val label: String) {
    DEEP_FOREST("Deep Forest"),
    EMERALD_CANOPY("Emerald Canopy"),
    OBSIDIAN_NIGHT("Obsidian Night")
}

data class LauncherSettings(
    val allocatedRamMb: Int = 2048,
    val resolutionScalePercent: Int = 80,
    val fpsCap: Int = 60,
    val renderer: RendererOption = RendererOption.GL4ES,
    val touchControlsEnabled: Boolean = true,
    val virtualControlsScale: Int = 100,
    val keyboardMouseMode: Boolean = false,
    val language: String = "English",
    val theme: LauncherThemeOption = LauncherThemeOption.DEEP_FOREST,
    val storagePath: String = "/Android/data/com.miniten.launcher/files",
    // Phase 6 performance additions with backward-compatible defaults
    val renderDistanceChunks: Int = 8,
    val graphicsPreset: GraphicsQualityPreset = GraphicsQualityPreset.MEDIUM,
    val vsyncEnabled: Boolean = false,
    val shaderPreset: String = "LOW"
)
