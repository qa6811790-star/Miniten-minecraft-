package com.miniten.launcher.controls

/**
 * Exact GLFW 3 / LWJGL 3 keyboard codes used by Minecraft Java Edition via Pojav/Amethyst.
 * Mouse button actions are tracked separately so keyboard codes and pointer buttons never collide.
 */
object GlfwInputCodes {
    const val KEY_W = 87
    const val KEY_A = 65
    const val KEY_S = 83
    const val KEY_D = 68
    const val KEY_SPACE = 32
    const val KEY_LEFT_SHIFT = 340
    const val KEY_LEFT_CONTROL = 341
    const val KEY_E = 69
    const val KEY_ESCAPE = 256
    const val KEY_1 = 49
    const val KEY_2 = 50
    const val KEY_3 = 51
    const val KEY_4 = 52
    const val KEY_5 = 53
    const val KEY_6 = 54
    const val KEY_7 = 55
    const val KEY_8 = 56
    const val KEY_9 = 57

    const val MOUSE_BUTTON_LEFT = 0   // Attack / Break
    const val MOUSE_BUTTON_RIGHT = 1  // Interact / Place
}

enum class ControlId(val defaultLabel: String, val isAnalogRegion: Boolean = false) {
    JOYSTICK_MOVE("Move", isAnalogRegion = true),
    JUMP("Jump"),
    SNEAK("Sneak"),
    SPRINT("Sprint"),
    ATTACK("Attack"),
    INTERACT("Use"),
    CAMERA_LOOK("Look", isAnalogRegion = true),
    INVENTORY("Inv"),
    HOTBAR("1-9", isAnalogRegion = true),
    PAUSE("Menu")
}

enum class ControlPreset(val label: String, val description: String) {
    DEFAULT_THUMB("Standard Thumb", "Balanced left movement stick and right action cluster."),
    CLAW_FOUR_FINGER("Four-Finger Claw", "Attack and jump positioned near upper edges for fast PVP."),
    MINIMAL_CONTROLLER("Minimal", "Compact low-opacity overlay maximizing visible world area.")
}

data class TouchControlButtonConfig(
    val id: ControlId,
    val label: String,
    /** Normalized center X position within landscape viewport (0.04 .. 0.96). */
    val xPct: Float,
    /** Normalized center Y position within landscape viewport (0.06 .. 0.94). */
    val yPct: Float,
    /** Relative button scale multiplier (0.65 .. 1.60). */
    val scale: Float = 1.0f,
    /** Opacity multiplier (0.20 .. 1.00). */
    val alpha: Float = 0.78f,
    /** Primary GLFW keycode for keyboard-mapped buttons, or -1 for pointer/composite controls. */
    val glfwKeyCode: Int = -1
)

data class TouchLayoutConfig(
    val preset: ControlPreset = ControlPreset.DEFAULT_THUMB,
    val globalScale: Float = 1.0f,
    val globalAlpha: Float = 0.78f,
    val buttons: List<TouchControlButtonConfig> = TouchControlPresets.build(ControlPreset.DEFAULT_THUMB)
)

object TouchControlPresets {
    fun build(preset: ControlPreset): List<TouchControlButtonConfig> = when (preset) {
        ControlPreset.DEFAULT_THUMB -> listOf(
            TouchControlButtonConfig(ControlId.JOYSTICK_MOVE, "MOVE", 0.14f, 0.72f, 1.15f, 0.80f, -1),
            TouchControlButtonConfig(ControlId.JUMP, "JUMP", 0.89f, 0.78f, 1.05f, 0.82f, GlfwInputCodes.KEY_SPACE),
            TouchControlButtonConfig(ControlId.SNEAK, "SNEAK", 0.80f, 0.85f, 0.90f, 0.78f, GlfwInputCodes.KEY_LEFT_SHIFT),
            TouchControlButtonConfig(ControlId.SPRINT, "SPRINT", 0.14f, 0.45f, 0.86f, 0.75f, GlfwInputCodes.KEY_LEFT_CONTROL),
            TouchControlButtonConfig(ControlId.ATTACK, "ATK", 0.82f, 0.62f, 1.00f, 0.82f, -1),
            TouchControlButtonConfig(ControlId.INTERACT, "USE", 0.91f, 0.56f, 0.96f, 0.82f, -1),
            TouchControlButtonConfig(ControlId.CAMERA_LOOK, "LOOK", 0.63f, 0.44f, 1.25f, 0.25f, -1),
            TouchControlButtonConfig(ControlId.INVENTORY, "INV", 0.73f, 0.90f, 0.82f, 0.80f, GlfwInputCodes.KEY_E),
            TouchControlButtonConfig(ControlId.HOTBAR, "HOTBAR", 0.50f, 0.91f, 1.00f, 0.88f, -1),
            TouchControlButtonConfig(ControlId.PAUSE, "II", 0.94f, 0.11f, 0.78f, 0.85f, GlfwInputCodes.KEY_ESCAPE)
        )

        ControlPreset.CLAW_FOUR_FINGER -> listOf(
            TouchControlButtonConfig(ControlId.JOYSTICK_MOVE, "MOVE", 0.13f, 0.74f, 1.08f, 0.75f, -1),
            TouchControlButtonConfig(ControlId.JUMP, "JUMP", 0.88f, 0.28f, 1.00f, 0.82f, GlfwInputCodes.KEY_SPACE),
            TouchControlButtonConfig(ControlId.SNEAK, "SNEAK", 0.14f, 0.28f, 0.92f, 0.78f, GlfwInputCodes.KEY_LEFT_SHIFT),
            TouchControlButtonConfig(ControlId.SPRINT, "SPRINT", 0.24f, 0.28f, 0.85f, 0.76f, GlfwInputCodes.KEY_LEFT_CONTROL),
            TouchControlButtonConfig(ControlId.ATTACK, "ATK", 0.80f, 0.28f, 1.04f, 0.84f, -1),
            TouchControlButtonConfig(ControlId.INTERACT, "USE", 0.89f, 0.66f, 1.02f, 0.82f, -1),
            TouchControlButtonConfig(ControlId.CAMERA_LOOK, "LOOK", 0.62f, 0.50f, 1.30f, 0.20f, -1),
            TouchControlButtonConfig(ControlId.INVENTORY, "INV", 0.74f, 0.90f, 0.80f, 0.78f, GlfwInputCodes.KEY_E),
            TouchControlButtonConfig(ControlId.HOTBAR, "HOTBAR", 0.50f, 0.91f, 0.96f, 0.88f, -1),
            TouchControlButtonConfig(ControlId.PAUSE, "II", 0.06f, 0.11f, 0.76f, 0.85f, GlfwInputCodes.KEY_ESCAPE)
        )

        ControlPreset.MINIMAL_CONTROLLER -> listOf(
            TouchControlButtonConfig(ControlId.JOYSTICK_MOVE, "MOVE", 0.12f, 0.76f, 0.92f, 0.52f, -1),
            TouchControlButtonConfig(ControlId.JUMP, "JUMP", 0.90f, 0.78f, 0.88f, 0.56f, GlfwInputCodes.KEY_SPACE),
            TouchControlButtonConfig(ControlId.SNEAK, "SNEAK", 0.82f, 0.86f, 0.78f, 0.50f, GlfwInputCodes.KEY_LEFT_SHIFT),
            TouchControlButtonConfig(ControlId.SPRINT, "SPRINT", 0.12f, 0.52f, 0.76f, 0.48f, GlfwInputCodes.KEY_LEFT_CONTROL),
            TouchControlButtonConfig(ControlId.ATTACK, "ATK", 0.83f, 0.64f, 0.86f, 0.55f, -1),
            TouchControlButtonConfig(ControlId.INTERACT, "USE", 0.91f, 0.58f, 0.84f, 0.55f, -1),
            TouchControlButtonConfig(ControlId.CAMERA_LOOK, "LOOK", 0.60f, 0.42f, 1.20f, 0.14f, -1),
            TouchControlButtonConfig(ControlId.INVENTORY, "INV", 0.76f, 0.92f, 0.72f, 0.55f, GlfwInputCodes.KEY_E),
            TouchControlButtonConfig(ControlId.HOTBAR, "HOTBAR", 0.50f, 0.92f, 0.88f, 0.68f, -1),
            TouchControlButtonConfig(ControlId.PAUSE, "II", 0.95f, 0.10f, 0.70f, 0.58f, GlfwInputCodes.KEY_ESCAPE)
        )
    }
}
