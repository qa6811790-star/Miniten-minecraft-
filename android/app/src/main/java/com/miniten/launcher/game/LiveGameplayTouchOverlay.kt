package com.miniten.launcher.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miniten.launcher.controls.ControlId
import com.miniten.launcher.controls.GlfwInputCodes
import com.miniten.launcher.controls.LwjglTouchInputBridge
import com.miniten.launcher.controls.TouchLayoutConfig
import com.miniten.launcher.theme.MinitenColors
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Live gameplay touchscreen overlay layered above the genuine Minecraft SurfaceView.
 * Reads normalized positions/scales/opacity from TouchControlManager and dispatches
 * press/release events directly to PojavNativeBridge (LWJGL 3 / GLFW).
 */
@Composable
fun LiveGameplayTouchOverlay(
    layout: TouchLayoutConfig,
    isNativeConnected: Boolean,
    modifier: Modifier = Modifier
) {
    var activeHotbarSlot by remember { mutableIntStateOf(1) }
    var sneakToggled by remember { mutableStateOf(false) }
    var sprintToggled by remember { mutableStateOf(false) }
    var stickX by remember { mutableStateOf(0f) }
    var stickY by remember { mutableStateOf(0f) }

    DisposableEffect(Unit) {
        onDispose {
            LwjglTouchInputBridge.releaseAllMovement()
            if (sneakToggled) LwjglTouchInputBridge.sendKey(GlfwInputCodes.KEY_LEFT_SHIFT, false)
            if (sprintToggled) LwjglTouchInputBridge.sendKey(GlfwInputCodes.KEY_LEFT_CONTROL, false)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        // Full right-side camera touch-look region (behind action buttons)
        val lookCfg = layout.buttons.firstOrNull { it.id == ControlId.CAMERA_LOOK }
        if (lookCfg != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isNativeConnected) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            LwjglTouchInputBridge.sendCameraDelta(
                                deltaX = dragAmount.x,
                                deltaY = dragAmount.y,
                                sensitivity = 0.85f
                            )
                        }
                    }
            )
        }

        layout.buttons.forEach { btn ->
            if (btn.id == ControlId.CAMERA_LOOK) return@forEach

            val cx = (btn.xPct * widthPx).roundToInt()
            val cy = (btn.yPct * heightPx).roundToInt()
            val btnAlpha = (btn.alpha * layout.globalAlpha).coerceIn(0.20f, 1.0f)

            when (btn.id) {
                ControlId.JOYSTICK_MOVE -> {
                    val diameterDp = (108f * btn.scale * layout.globalScale).coerceIn(72f, 156f).dp
                    val diameterPx = with(density) { diameterDp.toPx() }
                    val maxRadius = diameterPx * 0.36f
                    val knobDp = diameterDp * 0.42f

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (cx - diameterPx / 2f).roundToInt(),
                                    y = (cy - diameterPx / 2f).roundToInt()
                                )
                            }
                            .size(diameterDp)
                            .background(Color(0xFF0A140E).copy(alpha = btnAlpha * 0.72f), CircleShape)
                            .border(1.5.dp, MinitenColors.ForestBorder.copy(alpha = btnAlpha), CircleShape)
                            .pointerInput(maxRadius) {
                                detectDragGestures(
                                    onDragEnd = {
                                        stickX = 0f
                                        stickY = 0f
                                        LwjglTouchInputBridge.sendJoystickVector(0f, 0f)
                                    },
                                    onDragCancel = {
                                        stickX = 0f
                                        stickY = 0f
                                        LwjglTouchInputBridge.sendJoystickVector(0f, 0f)
                                    }
                                ) { change, dragAmount ->
                                    change.consume()
                                    val nextX = stickX + dragAmount.x
                                    val nextY = stickY + dragAmount.y
                                    val dist = hypot(nextX, nextY)
                                    if (dist > maxRadius && dist > 0f) {
                                        val ratio = maxRadius / dist
                                        stickX = nextX * ratio
                                        stickY = nextY * ratio
                                    } else {
                                        stickX = nextX
                                        stickY = nextY
                                    }
                                    LwjglTouchInputBridge.sendJoystickVector(
                                        dx = stickX / maxRadius,
                                        dy = stickY / maxRadius
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(stickX.roundToInt(), stickY.roundToInt()) }
                                .size(knobDp)
                                .background(MinitenColors.EmeraldPrimary.copy(alpha = btnAlpha), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = btnAlpha * 0.7f), CircleShape)
                        )
                    }
                }

                ControlId.HOTBAR -> {
                    val slotSizeDp = (32f * btn.scale).coerceIn(24f, 44f).dp
                    val totalW = with(density) { (slotSizeDp * 9 + 16.dp).toPx() }
                    val totalH = with(density) { (slotSizeDp + 8.dp).toPx() }

                    Row(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (cx - totalW / 2f).roundToInt(),
                                    y = (cy - totalH / 2f).roundToInt()
                                )
                            }
                            .background(Color(0xFF0A140E).copy(alpha = btnAlpha * 0.85f), RoundedCornerShape(8.dp))
                            .border(1.dp, MinitenColors.ForestBorder.copy(alpha = btnAlpha), RoundedCornerShape(8.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (slot in 1..9) {
                            val active = slot == activeHotbarSlot
                            Box(
                                modifier = Modifier
                                    .size(slotSizeDp)
                                    .background(
                                        color = if (active) MinitenColors.EmeraldPrimary.copy(alpha = 0.75f)
                                        else Color.Transparent,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .border(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) Color.White else MinitenColors.ForestBorder.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .clickable {
                                        activeHotbarSlot = slot
                                        LwjglTouchInputBridge.selectHotbarSlot(slot)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = slot.toString(),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                ControlId.SNEAK -> {
                    val sizeDp = (50f * btn.scale * layout.globalScale).coerceIn(38f, 78f).dp
                    val sizePx = with(density) { sizeDp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset((cx - sizePx / 2f).roundToInt(), (cy - sizePx / 2f).roundToInt())
                            }
                            .size(sizeDp)
                            .background(
                                color = (if (sneakToggled) MinitenColors.EmeraldPrimary else Color(0xFF14241A))
                                    .copy(alpha = btnAlpha),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .border(1.dp, Color.White.copy(alpha = if (sneakToggled) 0.9f else 0.35f), RoundedCornerShape(10.dp))
                            .clickable {
                                sneakToggled = !sneakToggled
                                LwjglTouchInputBridge.sendKey(GlfwInputCodes.KEY_LEFT_SHIFT, sneakToggled)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(btn.label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                ControlId.SPRINT -> {
                    val sizeDp = (48f * btn.scale * layout.globalScale).coerceIn(36f, 76f).dp
                    val sizePx = with(density) { sizeDp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset((cx - sizePx / 2f).roundToInt(), (cy - sizePx / 2f).roundToInt())
                            }
                            .size(sizeDp)
                            .background(
                                color = (if (sprintToggled) MinitenColors.EmeraldPrimary else Color(0xFF14241A))
                                    .copy(alpha = btnAlpha),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .border(1.dp, Color.White.copy(alpha = if (sprintToggled) 0.9f else 0.35f), RoundedCornerShape(10.dp))
                            .clickable {
                                sprintToggled = !sprintToggled
                                LwjglTouchInputBridge.sendKey(GlfwInputCodes.KEY_LEFT_CONTROL, sprintToggled)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(btn.label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                ControlId.ATTACK, ControlId.INTERACT -> {
                    val mouseBtn = if (btn.id == ControlId.ATTACK) GlfwInputCodes.MOUSE_BUTTON_LEFT
                    else GlfwInputCodes.MOUSE_BUTTON_RIGHT
                    val sizeDp = (56f * btn.scale * layout.globalScale).coerceIn(42f, 84f).dp
                    val sizePx = with(density) { sizeDp.toPx() }

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset((cx - sizePx / 2f).roundToInt(), (cy - sizePx / 2f).roundToInt())
                            }
                            .size(sizeDp)
                            .background(Color(0xFF183022).copy(alpha = btnAlpha), CircleShape)
                            .border(1.5.dp, MinitenColors.EmeraldBright.copy(alpha = btnAlpha), CircleShape)
                            .pointerInput(mouseBtn) {
                                detectTapGestures(
                                    onPress = {
                                        LwjglTouchInputBridge.sendMouseAction(mouseBtn, true)
                                        tryAwaitRelease()
                                        LwjglTouchInputBridge.sendMouseAction(mouseBtn, false)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(btn.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                else -> {
                    val sizeDp = (50f * btn.scale * layout.globalScale).coerceIn(38f, 78f).dp
                    val sizePx = with(density) { sizeDp.toPx() }

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset((cx - sizePx / 2f).roundToInt(), (cy - sizePx / 2f).roundToInt())
                            }
                            .size(sizeDp)
                            .background(Color(0xFF14241A).copy(alpha = btnAlpha), RoundedCornerShape(10.dp))
                            .border(1.dp, MinitenColors.ForestBorder.copy(alpha = btnAlpha), RoundedCornerShape(10.dp))
                            .pointerInput(btn.glfwKeyCode) {
                                detectTapGestures(
                                    onPress = {
                                        LwjglTouchInputBridge.sendKey(btn.glfwKeyCode, true)
                                        tryAwaitRelease()
                                        LwjglTouchInputBridge.sendKey(btn.glfwKeyCode, false)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(btn.label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (!isNativeConnected) {
            Text(
                text = "Input idle · libpojavexec.so not loaded",
                color = MinitenColors.AmberWarning,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .background(Color(0xCC070F0A), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
