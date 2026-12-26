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
import androidx.compose.material3.Button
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
import com.miniten.launcher.models.AccountProfile
import com.miniten.launcher.models.AccountType
import com.miniten.launcher.models.LocalPlayerProfile
import com.miniten.launcher.theme.MinitenColors

@Composable
fun AccountScreen(
    account: AccountProfile,
    localProfiles: List<LocalPlayerProfile>,
    onMicrosoftConnectClick: () -> Unit,
    onCreateLocalProfile: (String) -> Result<LocalPlayerProfile>,
    onSelectLocalProfile: (String) -> Unit,
    onRenameLocalProfile: (String, String) -> Result<Unit>,
    onDeleteLocalProfile: (String) -> Unit,
    onLogoutClick: () -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    var renamingId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(text = "Account", style = MaterialTheme.typography.headlineMedium)

        // Active Profile Summary
        VoxelPanel(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Active Profile · ${account.type.badge}",
                style = MaterialTheme.typography.labelSmall,
                color = when (account.type) {
                    AccountType.MICROSOFT -> MinitenColors.EmeraldBright
                    AccountType.LOCAL -> MinitenColors.AmberWarning
                    AccountType.NONE -> MinitenColors.TextMuted
                }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = account.displayName, style = MaterialTheme.typography.titleMedium)
            Text(text = account.accountType, style = MaterialTheme.typography.bodyMedium)
            Text(text = "ID: ${account.uuidPreview}", style = MaterialTheme.typography.labelSmall)
            if (account.type != AccountType.NONE) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(onClick = onLogoutClick, modifier = Modifier.fillMaxWidth()) {
                    Text(if (account.isLocalOffline) "Switch Out of Local Profile" else "Sign Out")
                }
            }
        }

        // Option 1: Microsoft Account
        VoxelPanel(modifier = Modifier.fillMaxWidth()) {
            Text("Continue with Microsoft", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Required for online multiplayer and verified ownership. Uses legitimate OAuth 2.0 in Phase 2+ — no passwords collected here.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onMicrosoftConnectClick, modifier = Modifier.fillMaxWidth()) {
                Text("Continue with Microsoft")
            }
        }

        // Option 2: Local Offline Player
        VoxelPanel(modifier = Modifier.fillMaxWidth()) {
            Text("Continue with Local Player", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Offline single-player only. No email, password, or internet required. Does not claim Microsoft ownership or generate fake tokens.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = nameInput,
                onValueChange = {
                    nameInput = it
                    inputError = null
                },
                label = { Text("Player Name (3–16 chars)") },
                singleLine = true,
                isError = inputError != null,
                modifier = Modifier.fillMaxWidth()
            )
            inputError?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = it, color = MinitenColors.CoralDanger, style = MaterialTheme.typography.labelSmall)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    val result = onCreateLocalProfile(nameInput)
                    result.onSuccess {
                        nameInput = ""
                        inputError = null
                    }.onFailure { err ->
                        inputError = err.message ?: "Invalid player name."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue with Local Player")
            }
        }

        // Saved Local Profiles Manager
        VoxelPanel(modifier = Modifier.fillMaxWidth()) {
            Text("Saved Local Profiles (${localProfiles.size})", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            if (localProfiles.isEmpty()) {
                Text(
                    text = "No local profiles saved yet. Create one above to play offline single-player.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                localProfiles.forEach { profile ->
                    val isSelected = account.localProfileId == profile.profileId
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        if (renamingId == profile.profileId) {
                            OutlinedTextField(
                                value = renameDraft,
                                onValueChange = { renameDraft = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    val res = onRenameLocalProfile(profile.profileId, renameDraft)
                                    res.onSuccess { renamingId = null }
                                        .onFailure { inputError = it.message }
                                }) {
                                    Text("Save", color = MinitenColors.EmeraldBright)
                                }
                                TextButton(onClick = { renamingId = null }) {
                                    Text("Cancel")
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${profile.username} · LOCAL",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) MinitenColors.EmeraldBright else MinitenColors.TextPrimary
                                    )
                                    Text(
                                        text = profile.offlineUuid,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Row {
                                    TextButton(onClick = { onSelectLocalProfile(profile.profileId) }) {
                                        Text(if (isSelected) "Active" else "Use")
                                    }
                                    TextButton(onClick = {
                                        renamingId = profile.profileId
                                        renameDraft = profile.username
                                    }) {
                                        Text("Rename")
                                    }
                                    TextButton(onClick = { onDeleteLocalProfile(profile.profileId) }) {
                                        Text("Delete", color = MinitenColors.CoralDanger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
