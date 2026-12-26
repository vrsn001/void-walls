package com.voidwalls.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.voidwalls.app.ui.theme.LocalVoidColorway

@Composable
fun CrtOverlay(enabled: Boolean) {
    if (!enabled) return
    val accent = LocalVoidColorway.current.accent

    Canvas(modifier = Modifier.fillMaxSize()) {
        val stepPx = 9f
        var y = 0f
        while (y < size.height) {
            drawRect(
                color = Color.Black.copy(alpha = 0.22f),
                topLeft = Offset(0f, y),
                size = Size(size.width, 3f),
            )
            y += stepPx
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.03f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.50f),
                ),
                center = center,
                radius = size.maxDimension * 0.72f,
            ),
        )
    }
}
