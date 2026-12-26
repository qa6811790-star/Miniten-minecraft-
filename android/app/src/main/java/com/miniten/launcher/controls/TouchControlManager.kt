package com.miniten.launcher.controls

import android.content.Context
import com.miniten.launcher.core.DiagnosticLogBuffer
import com.miniten.launcher.core.LogSeverity
import com.miniten.launcher.core.PojavNativeBridge
import org.json.JSONArray
import org.json.JSONObject

data class TouchDispatchResult(
    val forwardedToNative: Boolean,
    val statusMessage: String
)

/**
 * Persistent storage and mutation manager for custom landscape touch control layouts.
 * Stores normalized coordinates, scale, opacity, and preset metadata in SharedPreferences JSON.
 */
class TouchControlManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadLayout(): TouchLayoutConfig {
        val raw = prefs.getString(KEY_LAYOUT_JSON, null) ?: return TouchLayoutConfig()
        return runCatching {
            val root = JSONObject(raw)
            val preset = runCatching {
                ControlPreset.valueOf(root.optString("preset", ControlPreset.DEFAULT_THUMB.name))
            }.getOrDefault(ControlPreset.DEFAULT_THUMB)
            val globalScale = root.optDouble("globalScale", 1.0).toFloat().coerceIn(0.65f, 1.60f)
            val globalAlpha = root.optDouble("globalAlpha", 0.78).toFloat().coerceIn(0.20f, 1.00f)

            val savedButtons = mutableMapOf<ControlId, TouchControlButtonConfig>()
            val array = root.optJSONArray("buttons") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = runCatching { ControlId.valueOf(obj.getString("id")) }.getOrNull() ?: continue
                savedButtons[id] = TouchControlButtonConfig(
                    id = id,
                    label = obj.optString("label", id.defaultLabel),
                    xPct = obj.optDouble("xPct", 0.5).toFloat().coerceIn(0.04f, 0.96f),
                    yPct = obj.optDouble("yPct", 0.5).toFloat().coerceIn(0.06f, 0.94f),
                    scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.65f, 1.60f),
                    alpha = obj.optDouble("alpha", 0.78).toFloat().coerceIn(0.20f, 1.00f),
                    glfwKeyCode = obj.optInt("glfwKeyCode", -1)
                )
            }

            // Fill any newly added controls from the active preset so upgrades stay safe.
            val merged = TouchControlPresets.build(preset).map { fallback ->
                savedButtons[fallback.id] ?: fallback
            }

            TouchLayoutConfig(
                preset = preset,
                globalScale = globalScale,
                globalAlpha = globalAlpha,
                buttons = merged
            )
        }.getOrElse { err ->
            DiagnosticLogBuffer.log(
                LogSeverity.WARN,
                "Controls",
                "Failed to parse saved layout (${err.message}); using defaults."
            )
            TouchLayoutConfig()
        }
    }

    fun saveLayout(layout: TouchLayoutConfig) {
        val array = JSONArray()
        layout.buttons.forEach { btn ->
            array.put(
                JSONObject().apply {
                    put("id", btn.id.name)
                    put("label", btn.label)
                    put("xPct", btn.xPct.coerceIn(0.04f, 0.96f).toDouble())
                    put("yPct", btn.yPct.coerceIn(0.06f, 0.94f).toDouble())
                    put("scale", btn.scale.coerceIn(0.65f, 1.60f).toDouble())
                    put("alpha", btn.alpha.coerceIn(0.20f, 1.00f).toDouble())
                    put("glfwKeyCode", btn.glfwKeyCode)
                }
            )
        }

        val root = JSONObject().apply {
            put("preset", layout.preset.name)
            put("globalScale", layout.globalScale.coerceIn(0.65f, 1.60f).toDouble())
            put("globalAlpha", layout.globalAlpha.coerceIn(0.20f, 1.00f).toDouble())
            put("buttons", array)
        }

        prefs.edit().putString(KEY_LAYOUT_JSON, root.toString()).apply()
        DiagnosticLogBuffer.log(
            LogSeverity.INFO,
            "Controls",
            "Saved touch layout (${layout.preset.label})."
        )
    }

    fun updateButton(
        layout: TouchLayoutConfig,
        id: ControlId,
        xPct: Float? = null,
        yPct: Float? = null,
        scale: Float? = null,
        alpha: Float? = null
    ): TouchLayoutConfig {
        val updated = layout.buttons.map { btn ->
            if (btn.id != id) btn
            else btn.copy(
                xPct = (xPct ?: btn.xPct).coerceIn(0.04f, 0.96f),
                yPct = (yPct ?: btn.yPct).coerceIn(0.06f, 0.94f),
                scale = (scale ?: btn.scale).coerceIn(0.65f, 1.60f),
                alpha = (alpha ?: btn.alpha).coerceIn(0.20f, 1.00f)
            )
        }
        return layout.copy(buttons = updated).also(::saveLayout)
    }

    fun applyPreset(preset: ControlPreset): TouchLayoutConfig {
        val next = TouchLayoutConfig(
            preset = preset,
            globalScale = 1.0f,
            globalAlpha = if (preset == ControlPreset.MINIMAL_CONTROLLER) 0.56f else 0.78f,
            buttons = TouchControlPresets.build(preset)
        )
        saveLayout(next)
        return next
    }

    fun restoreDefaults(): TouchLayoutConfig = applyPreset(ControlPreset.DEFAULT_THUMB)

    companion object {
        private const val PREFS_NAME = "miniten_touch_controls"
        private const val KEY_LAYOUT_JSON = "layout_v1"
    }
}

/**
 * Connects on-screen touch gestures to PojavNativeBridge (LWJGL 3 / GLFW input pipeline).
 * Never fakes game movement: dispatches only when libpojavexec.so is loaded in memory.
 */
object LwjglTouchInputBridge {
    private var lastW = false
    private var lastA = false
    private var lastS = false
    private var lastD = false
    private var cursorX = 0.0
    private var cursorY = 0.0

    fun isConnected(): Boolean = PojavNativeBridge.ensureLoaded().isSuccess

    fun sendKey(keyCode: Int, isDown: Boolean, modifiers: Int = 0): TouchDispatchResult {
        if (keyCode < 0) {
            return TouchDispatchResult(false, "Control has no direct GLFW keyboard binding.")
        }
        val load = PojavNativeBridge.ensureLoaded()
        if (load.isFailure) {
            return TouchDispatchResult(
                forwardedToNative = false,
                statusMessage = "Native engine not attached (libpojavexec.so missing); key $keyCode not dispatched."
            )
        }
        PojavNativeBridge.nativeSendKey(keyCode, isDown, modifiers)
        return TouchDispatchResult(true, "Sent GLFW key $keyCode (${if (isDown) "down" else "up"}). ")
    }

    fun sendJoystickVector(dx: Float, dy: Float, deadZone: Float = 0.22f): TouchDispatchResult {
        val wantW = dy < -deadZone
        val wantS = dy > deadZone
        val wantA = dx < -deadZone
        val wantD = dx > deadZone

        val load = PojavNativeBridge.ensureLoaded()
        if (load.isFailure) {
            lastW = false; lastA = false; lastS = false; lastD = false
            return TouchDispatchResult(
                forwardedToNative = false,
                statusMessage = "Joystick idle: libpojavexec.so not loaded."
            )
        }

        if (wantW != lastW) { PojavNativeBridge.nativeSendKey(GlfwInputCodes.KEY_W, wantW, 0); lastW = wantW }
        if (wantS != lastS) { PojavNativeBridge.nativeSendKey(GlfwInputCodes.KEY_S, wantS, 0); lastS = wantS }
        if (wantA != lastA) { PojavNativeBridge.nativeSendKey(GlfwInputCodes.KEY_A, wantA, 0); lastA = wantA }
        if (wantD != lastD) { PojavNativeBridge.nativeSendKey(GlfwInputCodes.KEY_D, wantD, 0); lastD = wantD }
        return TouchDispatchResult(true, "WASD vector synced to LWJGL.")
    }

    fun sendCameraDelta(deltaX: Float, deltaY: Float, sensitivity: Float = 1.0f): TouchDispatchResult {
        val load = PojavNativeBridge.ensureLoaded()
        if (load.isFailure) {
            return TouchDispatchResult(
                forwardedToNative = false,
                statusMessage = "Camera look paused: libpojavexec.so not loaded."
            )
        }
        cursorX += (deltaX * sensitivity).toDouble()
        cursorY += (deltaY * sensitivity).toDouble()
        PojavNativeBridge.nativeSendCursor(cursorX, cursorY)
        return TouchDispatchResult(true, "Camera cursor updated.")
    }

    fun selectHotbarSlot(slotOneToNine: Int): TouchDispatchResult {
        if (slotOneToNine !in 1..9) {
            return TouchDispatchResult(false, "Hotbar slot must be between 1 and 9.")
        }
        val key = GlfwInputCodes.KEY_1 + (slotOneToNine - 1)
        val down = sendKey(key, true)
        if (!down.forwardedToNative) return down
        return sendKey(key, false)
    }

    /**
     * Dispatches left (attack/break) and right (interact/place) mouse button actions
     * to libpojavexec.so. Guards UnsatisfiedLinkError if an older native build lacks the symbol.
     */
    fun sendMouseAction(button: Int, isDown: Boolean): TouchDispatchResult {
        if (PojavNativeBridge.ensureLoaded().isFailure) {
            return TouchDispatchResult(
                forwardedToNative = false,
                statusMessage = "Mouse action not sent: libpojavexec.so is not attached."
            )
        }
        return try {
            PojavNativeBridge.nativeSendMouseButton(button, isDown, 0)
            TouchDispatchResult(
                forwardedToNative = true,
                statusMessage = "Sent mouse button $button (${if (isDown) "down" else "up"})."
            )
        } catch (err: UnsatisfiedLinkError) {
            TouchDispatchResult(
                forwardedToNative = false,
                statusMessage = "Bundled libpojavexec.so is missing nativeSendMouseButton: ${err.message}"
            )
        }
    }

    fun releaseAllMovement() {
        if (PojavNativeBridge.ensureLoaded().isSuccess) {
            if (lastW) PojavNativeBridge.nativeSendKey(GlfwInputCodes.KEY_W, false, 0)
            if (lastA) PojavNativeBridge.nativeSendKey(GlfwInputCodes.KEY_A, false, 0)
            if (lastS) PojavNativeBridge.nativeSendKey(GlfwInputCodes.KEY_S, false, 0)
            if (lastD) PojavNativeBridge.nativeSendKey(GlfwInputCodes.KEY_D, false, 0)
        }
        lastW = false
        lastA = false
        lastS = false
        lastD = false
    }
}
