package com.miniten.launcher.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.miniten.launcher.components.VoxelPanel
import com.miniten.launcher.models.ModCategory
import com.miniten.launcher.models.ModEntry
import com.miniten.launcher.theme.MinitenColors

@Composable
fun ModManagerScreen(
    mods: List<ModEntry>,
    onPlannedAction: (String, String) -> Unit
) {
    var activeCategory by remember { mutableStateOf(ModCategory.FABRIC) }
    val filtered = remember(mods, activeCategory) {
        mods.filter { it.category == activeCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "Mod Manager", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Phase 6 Addon Managers active · Uses Storage Access Framework for .jar/.zip imports into isolated instances.",
            style = MaterialTheme.typography.labelSmall,
            color = MinitenColors.EmeraldPrimary
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ModCategory.entries) { category ->
                FilterChip(
                    selected = activeCategory == category,
                    onClick = { activeCategory = category },
                    label = { Text(category.label) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    onPlannedAction(
                        "Import ${activeCategory.label} Package (SAF)",
                        "Connects to ModArchiveManager / ShaderPackManager / ResourcePackManager via Storage Access Framework when an isolated Phase 4 instance directory is selected."
                    )
                }
            ) {
                Text("Import File")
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
                            text = "No ${activeCategory.label} items installed yet.",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "This section is ready for real file discovery and loader profiles in Phase 2.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { mod ->
                    VoxelPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(text = mod.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${mod.loaderOrType} ${mod.version} · Target ${mod.targetGameVersion} · Sample",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = mod.description, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
