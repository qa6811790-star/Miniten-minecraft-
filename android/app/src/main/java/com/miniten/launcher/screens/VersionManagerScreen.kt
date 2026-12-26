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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.miniten.launcher.components.VoxelPanel
import com.miniten.launcher.installer.InstallProgressSnapshot
import com.miniten.launcher.models.GameVersion
import com.miniten.launcher.models.VersionChannel
import com.miniten.launcher.theme.MinitenColors

@Composable
fun VersionManagerScreen(
    versions: List<GameVersion>,
    selectedVersion: GameVersion,
    activeInstall: InstallProgressSnapshot? = null,
    isInstallPaused: Boolean = false,
    installStatusMessage: String? = null,
    onSelectVersion: (GameVersion) -> Unit,
    onInstallVersion: (GameVersion) -> Unit = {},
    onTogglePauseInstall: () -> Unit = {},
    onCancelInstall: () -> Unit = {},
    onImportJavaRuntimeClick: () -> Unit = {},
    onImportLwjglBridgeClick: () -> Unit = {},
    onPlannedAction: (String, String) -> Unit
) {
    var activeChannel by remember { mutableStateOf(VersionChannel.RELEASE) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(versions, activeChannel, searchQuery) {
        versions.filter { item ->
            val channelMatch = when (activeChannel) {
                VersionChannel.INSTALLED -> item.isInstalled
                else -> item.channel == activeChannel
            }
            val queryMatch = searchQuery.isBlank() ||
                item.id.contains(searchQuery, ignoreCase = true) ||
                item.title.contains(searchQuery, ignoreCase = true)
            channelMatch && queryMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "Version Manager", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Downloads official Mojang manifests, client.jar, libraries & assets with SHA-1 verification.",
            style = MaterialTheme.typography.labelSmall,
            color = MinitenColors.EmeraldBright
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search version ID...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VersionChannel.entries.forEach { channel ->
                FilterChip(
                    selected = activeChannel == channel,
                    onClick = { activeChannel = channel },
                    label = { Text(channel.label) }
                )
            }
        }

        // Real Download Queue & Progress
        VoxelPanel(modifier = Modifier.fillMaxWidth()) {
            if (activeInstall != null) {
                Text(
                    text = "${activeInstall.phaseLabel} · ${activeInstall.percent}%",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (activeInstall.percent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${activeInstall.completedFiles}/${activeInstall.totalFiles} files · ${activeInstall.currentFile}",
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onTogglePauseInstall) {
                        Text(if (isInstallPaused) "Resume" else "Pause")
                    }
                    TextButton(onClick = onCancelInstall) {
                        Text("Cancel", color = MinitenColors.CoralDanger)
                    }
                }
            } else {
                Text("Automatic Official Mojang Downloader", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = installStatusMessage
                        ?: "Fetches version_manifest_v2.json, 1.21.4.json, client.jar, libraries, and assets directly inside the app (no manual JAR/JSON upload needed).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MinitenColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val mc1214 = versions.firstOrNull { it.id == "1.21.4" } ?: selectedVersion
                            onInstallVersion(mc1214)
                        }
                    ) {
                        Text("Download 1.21.4")
                    }
                    OutlinedButton(onClick = onImportJavaRuntimeClick) {
                        Text("Java 21 ZIP")
                    }
                    OutlinedButton(onClick = onImportLwjglBridgeClick) {
                        Text("LWJGL JAR")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    VoxelPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (activeChannel == VersionChannel.INSTALLED) {
                                "No installed versions yet. Tap Install on a release (e.g. 1.21.4) to download from Mojang."
                            } else {
                                "No versions match \"$searchQuery\"."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { version ->
                    val isSelected = version.id == selectedVersion.id
                    VoxelPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectVersion(version) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = version.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) MinitenColors.EmeraldBright else MinitenColors.TextPrimary
                                )
                                Text(
                                    text = "${version.releaseDate} · ${version.javaRequirement} · ~${version.estimatedSizeMb} MB",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = version.summary, style = MaterialTheme.typography.bodyMedium)
                            }
                            TextButton(
                                enabled = activeInstall == null,
                                onClick = { onInstallVersion(version) }
                            ) {
                                Text(
                                    text = if (version.isInstalled) "Repair" else "Install",
                                    color = MinitenColors.EmeraldBright
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
