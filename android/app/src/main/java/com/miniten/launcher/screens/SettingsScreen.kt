package com.miniten.launcher.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.miniten.launcher.components.VoxelPanel
import com.miniten.launcher.settings.LauncherSettings
import com.miniten.launcher.settings.LauncherThemeOption
import com.miniten.launcher.settings.RendererOption
import com.miniten.launcher.theme.MinitenColors

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(text = "Settings", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Runtime controls are UI-only until Phase 2 engine wiring.",
            style = MaterialTheme.typography.labelSmall,
            color = MinitenColors.AmberWarning
        )

        VoxelPanel(modifier = Modifier.fillMaxWidth()) {
            Text("Memory & Graphics (UI-only)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            Text("RAM Allocation: ${settings.allocatedRamMb} MB", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = settings.allocatedRamMb.toFloat(),
                onValueChange = { val mb = it.toInt(); onUpdate { s -> s.copy(allocatedRamMb = mb) } },
                valueRange = 1024f..8192f
            )
            Text("Resolution Scale: ${settings.resolutionScalePercent}%", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = settings.resolutionScalePercent.toFloat(),
                onValueChange = { val pct = it.toInt(); onUpdate { s -> s.copy(resolutionScalePercent = pct) } },
                valueRange = 50f..100f
            )
            Text("Target FPS Cap: ${settings.fpsCap} FPS", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = settings.fpsCap.toFloat(),
                onValueChange = { val fps = it.toInt(); onUpdate { s -> s.copy(fpsCap = fps) } },
                valueRange = 30f..120f
            )
        }

        VoxelPanel(modifier = Modifier.fillMaxWidth()) {
            Text("Renderer Backend (Not Connected)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            RendererOption.entries.forEach { option ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(option.label, style = MaterialTheme.typography.bodyMedium, color = MinitenColors.TextPrimary)
                        Text(option.note, style = MaterialTheme.typography.labelSmall)
                    }
                    FilterChip(
                        selected = settings.renderer == option,
                        onClick = { onUpdate { s -> s.copy(renderer = option) } },
                        label = { Text(if (settings.renderer == option) "Active" else "Select") }
                    )
                }
            }
        }

        VoxelPanel(modifier = Modifier.fillMaxWidth()) {
            Text("Input Controls (UI-only)", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Touch Controls Overlay", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = settings.touchControlsEnabled,
                    onCheckedChange = { enabled -> onUpdate { s -> s.copy(touchControlsEnabled = enabled) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Keyboard & Mouse Capture", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = settings.keyboardMouseMode,
                    onCheckedChange = { enabled -> onUpdate { s -> s.copy(keyboardMouseMode = enabled) } }
                )
            }
        }

        VoxelPanel(modifier = Modifier.fillMaxWidth()) {
            Text("Theme & Storage", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LauncherThemeOption.entries.forEach { theme ->
                    FilterChip(
                        selected = settings.theme == theme,
                        onClick = { onUpdate { s -> s.copy(theme = theme) } },
                        label = { Text(theme.label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Language: ${settings.language}", style = MaterialTheme.typography.bodyMedium)
            Text("Storage: ${settings.storagePath}", style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text("About: Miniten Launcher 0.1.0-phase1 (UI Foundation)", style = MaterialTheme.typography.labelSmall)
        }
    }
}
