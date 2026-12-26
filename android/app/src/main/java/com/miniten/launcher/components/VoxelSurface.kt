package com.miniten.launcher.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.miniten.launcher.theme.MinitenColors

/**
 * Reusable flat forest surface panel with single-pixel border (no nested elevation shadows).
 */
@Composable
fun VoxelPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MinitenColors.ForestSurface)
            .border(1.dp, MinitenColors.ForestBorder, shape)
            .padding(16.dp),
        content = content
    )
}
