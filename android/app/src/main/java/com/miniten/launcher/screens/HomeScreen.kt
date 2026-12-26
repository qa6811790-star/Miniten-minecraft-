package com.miniten.launcher.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miniten.launcher.assets.MinitenVoxelEmblem
import com.miniten.launcher.components.EmeraldPlayButton
import com.miniten.launcher.components.VoxelPanel
import com.miniten.launcher.models.AccountProfile
import com.miniten.launcher.models.DeviceResourceInfo
import com.miniten.launcher.models.GameVersion
import com.miniten.launcher.navigation.MinitenDestination
import com.miniten.launcher.theme.MinitenColors

@Composable
fun HomeScreen(
    selectedVersion: GameVersion?,
    account: AccountProfile,
    deviceInfo: DeviceResourceInfo,
    javaRuntimeLabel: String,
    isLandscape: Boolean,
    onPlayClick: () -> Unit,
    onNavigate: (MinitenDestination) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Lockup
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MinitenVoxelEmblem(modifier = Modifier.size(44.dp))
            Column {
                Text(
                    text = "MINITEN LAUNCHER",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MinitenColors.TextPrimary
                )
                Text(
                    text = "Phase 7 · Real Engine Pipeline",
                    style = MaterialTheme.typography.labelSmall,
                    color = MinitenColors.EmeraldBright
                )
            }
        }

        // Primary Launch Card
        VoxelPanel(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = selectedVersion?.title ?: "No Minecraft Versions Installed",
                style = MaterialTheme.typography.displaySmall,
                color = MinitenColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    selectedVersion == null -> "Upload a Minecraft version package in Versions to get started."
                    selectedVersion.isInstalled -> "Ready · ${selectedVersion.javaRequirement} · Verified local import"
                    else -> "Incomplete · ${selectedVersion.javaRequirement} · Missing required files"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    selectedVersion?.isInstalled == true -> MinitenColors.EmeraldBright
                    else -> MinitenColors.TextSecondary
                }
            )
            Spacer(modifier = Modifier.height(18.dp))
            EmeraldPlayButton(
                label = if (selectedVersion?.isInstalled == true) "PLAY" else "UPLOAD VERSION",
                onClick = {
                    if (selectedVersion?.isInstalled == true) {
                        onPlayClick()
                    } else {
                        onNavigate(MinitenDestination.VERSIONS)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        imageVector = if (selectedVersion?.isInstalled == true) Icons.Rounded.PlayArrow else Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = MinitenColors.ForestObsidian
                    )
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Java Runtime: $javaRuntimeLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MinitenColors.AmberWarning
            )
        }

        // Status Overview
        val statusRows = listOf(
            "Installation" to when {
                selectedVersion == null -> "No Minecraft Versions Installed"
                selectedVersion.isInstalled -> "Ready (${selectedVersion.id})"
                else -> "Incomplete (${selectedVersion.id})"
            },
            "Java Runtime" to javaRuntimeLabel,
            "Account" to account.displayName,
            "Available RAM" to "${deviceInfo.availableRamMb} / ${deviceInfo.totalRamMb} MB",
            "Free Storage" to "%.1f / %.1f GB".format(
                deviceInfo.availableStorageGb,
                deviceInfo.totalStorageGb
            ),
            "CPU ABI" to deviceInfo.architecture
        )

        VoxelPanel(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Environment Status",
                style = MaterialTheme.typography.titleMedium,
                color = MinitenColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (isLandscape) {
                statusRows.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        pair.forEach { (k, v) ->
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = k, style = MaterialTheme.typography.labelSmall)
                                Text(text = v, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            } else {
                statusRows.forEach { (k, v) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = k, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = v,
                            style = MaterialTheme.typography.labelMedium,
                            color = MinitenColors.TextPrimary
                        )
                    }
                }
            }
        }

        // Quick Shortcuts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShortcutTile(
                label = "Versions",
                icon = Icons.Rounded.Layers,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(MinitenDestination.VERSIONS) }
            )
            ShortcutTile(
                label = "Mods",
                icon = Icons.Rounded.Extension,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(MinitenDestination.MODS) }
            )
            ShortcutTile(
                label = "Settings",
                icon = Icons.Rounded.Settings,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(MinitenDestination.SETTINGS) }
            )
        }
    }
}

@Composable
private fun ShortcutTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    VoxelPanel(
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MinitenColors.EmeraldBright,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MinitenColors.TextPrimary
        )
    }
}
