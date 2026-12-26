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
import androidx.compose.material3.AlertDialog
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
    selectedVersion: GameVersion?,
    activeInstall: InstallProgressSnapshot? = null,
    isInstallPaused: Boolean = false,
    installStatusMessage: String? = null,
    onSelectVersion: (GameVersion) -> Unit,
    onUploadVersionClick: () -> Unit = {},
    onDeleteVersion: (GameVersion) -> Unit = {},
    onInstallVersion: (GameVersion) -> Unit = {},
    onTogglePauseInstall: () -> Unit = {},
    onCancelInstall: () -> Unit = {},
    onImportJavaRuntimeClick: () -> Unit = {},
    onImportLwjglBridgeClick: () -> Unit = {},
    onPlannedAction: (String, String) -> Unit
) {
    var activeChannel by remember { mutableStateOf<VersionChannel?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<GameVersion?>(null) }

    val filtered = remember(versions, activeChannel, searchQuery) {
        versions.filter { item ->
            val channelMatch = when (activeChannel) {
                null -> true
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
            text = "Upload Minecraft Version JSON, Client JAR, or complete ZIP packages.",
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
            FilterChip(
                selected = activeChannel == null,
                onClick = { activeChannel = null },
                label = { Text("All") }
            )
            VersionChannel.entries.forEach { channel ->
                FilterChip(
                    selected = activeChannel == channel,
                    onClick = { activeChannel = channel },
                    label = { Text(channel.label) }
                )
            }
        }

        // Upload-Only Version Import Panel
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
                Text("Upload Minecraft Version", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = installStatusMessage
                        ?: "Select a Minecraft Version JSON (.json), Client JAR (.jar), or complete version package (.zip). Files are verified from metadata and saved locally.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MinitenColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onUploadVersionClick) {
                        Text("Upload Version")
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
            if (versions.isEmpty()) {
                item {
                    VoxelPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No Minecraft Versions Installed",
                                style = MaterialTheme.typography.titleMedium,
                                color = MinitenColors.TextPrimary
                            )
                            Text(
                                text = "Upload a Version JSON, Client JAR, or complete version ZIP package to add a version.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MinitenColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(onClick = onUploadVersionClick) {
                                Text("Upload Version")
                            }
                        }
                    }
                }
            } else if (filtered.isEmpty()) {
                item {
                    VoxelPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (activeChannel == VersionChannel.INSTALLED) {
                                "No complete versions installed yet. Incomplete imports require both a valid version JSON and client JAR."
                            } else {
                                "No versions match \"$searchQuery\"."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { version ->
                    val isSelected = version.id == selectedVersion?.id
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
                                    text = "${version.releaseDate} · ${version.javaRequirement} · ~${version.estimatedSizeMb} MB · ${if (version.isInstalled) "Ready" else "Incomplete"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (version.isInstalled) MinitenColors.EmeraldBright else MinitenColors.AmberWarning
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = version.summary, style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (!version.isInstalled) {
                                    TextButton(
                                        enabled = activeInstall == null,
                                        onClick = { onUploadVersionClick() }
                                    ) {
                                        Text(
                                            text = "Complete",
                                            color = MinitenColors.EmeraldBright
                                        )
                                    }
                                }
                                TextButton(
                                    enabled = activeInstall == null,
                                    onClick = { pendingDelete = version }
                                ) {
                                    Text(
                                        text = "Delete",
                                        color = MinitenColors.CoralDanger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Version ${target.id}?") },
            text = {
                Text("This permanently removes the imported files for ${target.id} from local storage.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDeleteVersion(target)
                    }
                ) {
                    Text("Delete Version")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
