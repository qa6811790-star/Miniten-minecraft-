package com.miniten.launcher.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.miniten.launcher.theme.MinitenColors
import kotlin.math.roundToInt

/**
 * Interactive Jetpack Compose editor for positioning, resizing, and tuning opacity of
 * MINITEN LAUNCHER touch controls. Persists directly via TouchControlManager.
 */
@Composable
fun TouchControlEditorPanel(
    manager: TouchControlManager,
    modifier: Modifier = Modifier
) {
    var layout by remember { mutableStateOf(manager.loadLayout()) }
    var selectedId by remember { mutableStateOf(ControlId.JUMP) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val selected = layout.buttons.firstOrNull { it.id == selectedId } ?: layout.buttons.first()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Touch Control Layout Editor",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = if (LwjglTouchInputBridge.isConnected())
                "Connected to libpojavexec.so LWJGL input pipeline."
            else
                "Layout saves locally. Live gameplay dispatch requires libpojavexec.so.",
            style = MaterialTheme.typography.labelSmall,
            color = if (LwjglTouchInputBridge.isConnected()) MinitenColors.EmeraldPrimary else MinitenColors.AmberWarning
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ControlPreset.entries.forEach { preset ->
                FilterChip(
                    selected = layout.preset == preset,
                    onClick = { layout = manager.applyPreset(preset) },
                    label = { Text(preset.label) }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(MinitenColors.ForestObsidian, RoundedCornerShape(12.dp))
                .border(1.dp, MinitenColors.ForestBorder, RoundedCornerShape(12.dp))
                .onSizeChanged { canvasSize = it }
        ) {
            layout.buttons.forEach { button ->
                val isSelected = button.id == selectedId
                val wPx = (52f * button.scale * layout.globalScale).coerceIn(36f, 120f)
                val hPx = (if (button.id == ControlId.HOTBAR) 36f else 48f) * button.scale
                val centerX = (button.xPct * canvasSize.width).roundToInt()
                val centerY = (button.yPct * canvasSize.height).roundToInt()

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (centerX - (wPx / 2f)).roundToInt(),
                                y = (centerY - (hPx / 2f)).roundToInt()
                            )
                        }
                        .size(
                            width = if (button.id == ControlId.HOTBAR) 128.dp else (wPx / 1.4f).dp,
                            height = (hPx / 1.4f).dp
                        )
                        .background(
                            color = (if (isSelected) MinitenColors.EmeraldPrimary else Color(0xFF1F3828))
                                .copy(alpha = button.alpha.coerceIn(0.20f, 1.0f)),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color.White else MinitenColors.ForestBorder,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { selectedId = button.id }
                        .pointerInput(button.id, canvasSize) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                selectedId = button.id
                                if (canvasSize.width > 0 && canvasSize.height > 0) {
                                    val nx = (button.xPct + dragAmount.x / canvasSize.width)
                                    val ny = (button.yPct + dragAmount.y / canvasSize.height)
                                    layout = manager.updateButton(layout, button.id, xPct = nx, yPct = ny)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = button.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Selected: ${selected.id.defaultLabel} · Size ${(selected.scale * 100).roundToInt()}% · Opacity ${(selected.alpha * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall
            )
            Slider(
                value = selected.scale,
                onValueChange = { layout = manager.updateButton(layout, selected.id, scale = it) },
                valueRange = 0.65f..1.60f
            )
            Slider(
                value = selected.alpha,
                onValueChange = { layout = manager.updateButton(layout, selected.id, alpha = it) },
                valueRange = 0.20f..1.00f
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(onClick = { manager.saveLayout(layout) }) {
                Text("Save Layout")
            }
            OutlinedButton(onClick = { layout = manager.restoreDefaults() }) {
                Text("Restore Defaults")
            }
        }
    }
}
