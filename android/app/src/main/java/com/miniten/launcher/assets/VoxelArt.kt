package com.miniten.launcher.assets

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.miniten.launcher.theme.MinitenColors

/**
 * Original procedural voxel logo mark drawn with Compose Canvas.
 * Uses zero proprietary Minecraft artwork.
 */
@Composable
fun MinitenVoxelEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        val topFace = Path().apply {
            moveTo(cx, h * 0.08f)
            lineTo(w * 0.90f, h * 0.30f)
            lineTo(cx, h * 0.52f)
            lineTo(w * 0.10f, h * 0.30f)
            close()
        }
        val leftFace = Path().apply {
            moveTo(w * 0.10f, h * 0.30f)
            lineTo(cx, h * 0.52f)
            lineTo(cx, h * 0.92f)
            lineTo(w * 0.10f, h * 0.70f)
            close()
        }
        val rightFace = Path().apply {
            moveTo(cx, h * 0.52f)
            lineTo(w * 0.90f, h * 0.30f)
            lineTo(w * 0.90f, h * 0.70f)
            lineTo(cx, h * 0.92f)
            close()
        }
        val coreGem = Path().apply {
            moveTo(cx, h * 0.42f)
            lineTo(cx + w * 0.14f, h * 0.57f)
            lineTo(cx, h * 0.72f)
            lineTo(cx - w * 0.14f, h * 0.57f)
            close()
        }

        drawPath(topFace, MinitenColors.GrassHighlight)
        drawPath(leftFace, MinitenColors.MossAccent)
        drawPath(rightFace, MinitenColors.ForestElevated)
        drawPath(coreGem, MinitenColors.EmeraldBright)

        // Subtle pixel bevel highlight on top crown
        drawRect(
            color = Color.White.copy(alpha = 0.18f),
            topLeft = Offset(cx - w * 0.06f, h * 0.24f),
            size = Size(w * 0.12f, h * 0.06f)
        )
    }
}
