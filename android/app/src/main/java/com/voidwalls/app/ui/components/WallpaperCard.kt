package com.voidwalls.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import com.voidwalls.app.data.model.Wallpaper
import com.voidwalls.app.ui.theme.LocalVoidColorway

/** Real aspect ratio, clamped so a single extreme image can't break the masonry rhythm. */
fun Wallpaper.cardAspect(): Float {
    val w = width ?: 0
    val h = height ?: 0
    if (w > 0 && h > 0) return (w.toFloat() / h).coerceIn(0.52f, 1.85f)
    return if (isVertical) 9f / 16f else 16f / 10f
}

fun Wallpaper.displayTitle(): String =
    title.replace('_', ' ').replace('-', ' ').trim()
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

fun Wallpaper.qualityBadge(): String? {
    val w = maxOf(width ?: 0, height ?: 0)
    return when {
        w >= 3800 -> "4K"
        w >= 2500 -> "2K"
        else -> null
    }
}

@Composable
fun WallpaperCard(
    wallpaper: Wallpaper,
    isFavorite: Boolean,
    showTitle: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalVoidColorway.current.accent
    val context = LocalContext.current
    val shape = RoundedCornerShape(18.dp)
    val aspect = remember(wallpaper.id) { wallpaper.cardAspect() }
    val title = remember(wallpaper.id) { wallpaper.displayTitle() }
    val badge = remember(wallpaper.id) { wallpaper.qualityBadge() }

    // Heart pop: springs past 1 when the card gets saved.
    val heartScale = remember { Animatable(1f) }
    LaunchedEffect(isFavorite) {
        if (isFavorite) {
            heartScale.snapTo(0.6f)
            heartScale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .pressable(fx = null, pressedScale = 0.955f, onLongClick = onLongClick, onClick = onClick)
            .clip(shape)
            .background(Color(0xFF0E0F18)),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(wallpaper.thumbnailUrl)
                .size(600, 600)
                .precision(Precision.INEXACT)
                .crossfade(220)
                .build(),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Hairline inner edge so dark wallpapers still read as cards on AMOLED black.
        Box(
            Modifier
                .fillMaxSize()
                .border(0.75.dp, Color.White.copy(alpha = 0.07f), shape),
        )

        if (showTitle) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                    .padding(start = 12.dp, end = 44.dp, top = 22.dp, bottom = 10.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.95f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (wallpaper.isAnimated) CardBadge(if (wallpaper.isVideo) "LIVE" else "GIF", accent, Icons.Default.PlayArrow)
            if (badge != null && !wallpaper.isAnimated) CardBadge(badge, Color.White, null)
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .size(34.dp)
                .pressable(fx = null, pressedScale = 0.8f, onClick = onToggleFavorite),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = if (isFavorite) 0.55f else 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from Stash" else "Save to Stash",
                    tint = if (isFavorite) Color(0xFFFF4D6D) else Color.White.copy(alpha = 0.9f),
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer {
                            scaleX = heartScale.value
                            scaleY = heartScale.value
                        },
                )
            }
        }
    }
}

@Composable
private fun CardBadge(text: String, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector?) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.5f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = color, modifier = Modifier.size(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp),
            color = color,
        )
    }
}
