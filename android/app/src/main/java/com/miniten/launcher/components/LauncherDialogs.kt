package com.miniten.launcher.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.miniten.launcher.theme.MinitenColors

@Composable
fun PhaseNoticeDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MinitenColors.ForestElevated,
        titleContentColor = MinitenColors.TextPrimary,
        textContentColor = MinitenColors.TextSecondary,
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Understood", color = MinitenColors.EmeraldBright)
            }
        }
    )
}
