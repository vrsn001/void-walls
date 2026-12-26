package com.voidwalls.app.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.voidwalls.app.data.model.Wallpaper
import com.voidwalls.app.engine.OutputFormat
import com.voidwalls.app.engine.SizePreset
import com.voidwalls.app.engine.WallpaperTarget
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.theme.PlusJakartaFamily
import com.voidwalls.app.ui.theme.VoidDimens
import com.voidwalls.app.ui.theme.VoidPalette
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.max

@OptIn(UnstableApi::class)
@Composable
fun LightboxSheet(
    wallpapers: List<Wallpaper>,
    activeWallpaper: Wallpaper,
    favorites: Set<String>,
    isBusy: Boolean,
    onWallpaperChanged: (Wallpaper) -> Unit,
    onClose: () -> Unit,
    onToggleFavorite: (Wallpaper) -> Unit,
    onApplyStatic: (Wallpaper, WallpaperTarget) -> Unit,
    onApplyLiveVideo: (Wallpaper) -> Unit,
    onDownload: (Wallpaper, OutputFormat, SizePreset) -> Unit,
    onShare: (Wallpaper) -> Unit,
    onOpenCrusher: () -> Unit,
    onOpenRiceForge: () -> Unit,
    onOpenPhoneConverter: () -> Unit,
    onTagClick: (String) -> Unit,
) {
    val accent = LocalVoidColorway.current.accent
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pagerItems = remember(wallpapers, activeWallpaper.id) {
        if (wallpapers.any { it.id == activeWallpaper.id }) wallpapers else listOf(activeWallpaper)
    }
    val initialPage = remember(pagerItems, activeWallpaper.id) {
        pagerItems.indexOfFirst { it.id == activeWallpaper.id }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pagerItems.size })

    LaunchedEffect(pagerState.currentPage, pagerItems) {
        pagerItems.getOrNull(pagerState.currentPage)?.let { current ->
            if (current.id != activeWallpaper.id) {
                onWallpaperChanged(current)
            }
        }
    }

    val wallpaper = pagerItems.getOrElse(pagerState.currentPage) { activeWallpaper }
    val isFavorite = favorites.contains(wallpaper.id)

    var selectedFormat by remember(wallpaper.id) { mutableStateOf(OutputFormat.ORIGINAL) }
    var selectedPreset by remember(wallpaper.id) { mutableStateOf(SizePreset.ORIGINAL) }
    var showApplyTargets by remember(wallpaper.id) { mutableStateOf(false) }
    var showLockscreenMockup by remember(wallpaper.id) { mutableStateOf(false) }

    var zoomScale by remember(wallpaper.id) { mutableFloatStateOf(1f) }
    var offsetX by remember(wallpaper.id) { mutableFloatStateOf(0f) }
    var offsetY by remember(wallpaper.id) { mutableFloatStateOf(0f) }

    val longEdge = max(wallpaper.width ?: 0, wallpaper.height ?: 0)
    val availablePresets = remember(wallpaper.id) {
        if (!wallpaper.canConvert || longEdge == 0) listOf(SizePreset.ORIGINAL)
        else listOf(SizePreset.ORIGINAL) + SizePreset.entries.filter { it.longEdge != null && it.longEdge < longEdge }
    }

    val displayTitle = remember(wallpaper.title) {
        wallpaper.title.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5000000))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // ─── Top Bar ───
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface)
                .border(0.5.dp, VoidPalette.VoidBorder)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${wallpaper.categoryLabel} · ${wallpaper.resolution ?: wallpaper.resolutionBadge ?: "HD"} · ${wallpaper.format}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ActionSquare(
                    icon = Icons.Default.Smartphone,
                    tint = if (showLockscreenMockup) Color.Black else Color.White,
                    bgColor = if (showLockscreenMockup) accent else VoidPalette.VoidCard,
                    onClick = { showLockscreenMockup = !showLockscreenMockup },
                )
                ActionSquare(
                    icon = Icons.Default.Share,
                    tint = Color.White,
                    bgColor = VoidPalette.VoidCard,
                    onClick = { onShare(wallpaper) },
                )
                ActionSquare(
                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    tint = if (isFavorite) VoidPalette.VoidRose else Color.White,
                    bgColor = VoidPalette.VoidCard,
                    onClick = { onToggleFavorite(wallpaper) },
                )
                ActionSquare(
                    icon = Icons.Default.Close,
                    tint = Color.White,
                    bgColor = VoidPalette.VoidCard,
                    onClick = onClose,
                )
            }
        }

        // ─── Swipeable Pager Stage + Pinch-to-Zoom + Lockscreen Mockup ───
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(VoidPalette.VoidBlack),
            contentAlignment = Alignment.Center,
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = zoomScale <= 1.05f && !showLockscreenMockup,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val item = pagerItems[page]
                val isCurrentPage = page == pagerState.currentPage

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(item.id, isCurrentPage) {
                            detectTapGestures(
                                onDoubleTap = {
                                    zoomScale = if (zoomScale > 1.1f) 1f else 2.2f
                                    offsetX = 0f
                                    offsetY = 0f
                                },
                            )
                        }
                        .then(
                            if (isCurrentPage && zoomScale > 1.05f) {
                                Modifier.pointerInput(item.id) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val next = (zoomScale * zoom).coerceIn(1f, 4f)
                                        zoomScale = next
                                        if (next > 1.05f) {
                                            offsetX += pan.x
                                            offsetY += pan.y
                                        } else {
                                            offsetX = 0f
                                            offsetY = 0f
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (item.isVideo) {
                        if (isCurrentPage) VideoLoopPreview(url = item.fullUrl)
                    } else {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(item.fullUrl)
                                .placeholderMemoryCacheKey(item.thumbnailUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = item.title,
                            contentScale = if (showLockscreenMockup && isCurrentPage) ContentScale.Crop else ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (isCurrentPage) {
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                        translationX = offsetX
                                        translationY = offsetY
                                    }
                                },
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showLockscreenMockup,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                LockscreenMockupOverlay(accent = accent)
            }

            if (pagerState.currentPage > 0 && !showLockscreenMockup) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(10.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(1.dp, VoidPalette.VoidBorderStrong, CircleShape)
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous", tint = Color.White)
                }
            }

            if (pagerState.currentPage < pagerItems.lastIndex && !showLockscreenMockup) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(10.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(1.dp, VoidPalette.VoidBorderStrong, CircleShape)
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next", tint = Color.White)
                }
            }

            if (isBusy) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.85f))
                        .border(1.dp, accent, RoundedCornerShape(12.dp))
                        .padding(18.dp),
                ) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
                }
            }
        }

        // ─── Bottom Controls ───
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface)
                .border(0.5.dp, VoidPalette.VoidBorder)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (wallpaper.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    wallpaper.tags.distinct().take(8).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(VoidDimens.PillRadius))
                                .background(VoidPalette.VoidCard)
                                .border(1.dp, VoidPalette.VoidBorder, RoundedCornerShape(VoidDimens.PillRadius))
                                .clickable { onTagClick(tag) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("#$tag", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = VoidPalette.VoidMuted)
                        }
                    }
                }
            }

            if (!wallpaper.isVideo) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    StudioToolButton(
                        icon = Icons.Default.Smartphone,
                        label = "PC -> PHONE",
                        accent = accent,
                        onClick = onOpenPhoneConverter,
                        modifier = Modifier.weight(1f),
                    )
                    StudioToolButton(
                        icon = Icons.Default.Tune,
                        label = "BLACK CRUSH",
                        accent = accent,
                        onClick = onOpenCrusher,
                        modifier = Modifier.weight(1f),
                    )
                    StudioToolButton(
                        icon = Icons.Default.Palette,
                        label = "RICE FORGE",
                        accent = accent,
                        onClick = onOpenRiceForge,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (wallpaper.canConvert) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutputFormat.entries.forEach { fmt ->
                        VoidChip(
                            label = fmt.label,
                            selected = selectedFormat == fmt,
                            accent = accent,
                            onClick = { selectedFormat = fmt },
                        )
                    }
                    if (availablePresets.size > 1) {
                        Spacer(modifier = Modifier.size(4.dp))
                        availablePresets.forEach { preset ->
                            VoidChip(
                                label = preset.label.uppercase(),
                                selected = selectedPreset == preset,
                                accent = accent,
                                onClick = { selectedPreset = preset },
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showApplyTargets && !wallpaper.isVideo) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    WallpaperTarget.entries.forEach { target ->
                        val shape = RoundedCornerShape(VoidDimens.ControlRadius)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .background(accent.copy(alpha = 0.15f))
                                .border(1.dp, accent.copy(alpha = 0.75f), shape)
                                .clickable {
                                    showApplyTargets = false
                                    onApplyStatic(wallpaper, target)
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(target.label, style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                val primaryShape = RoundedCornerShape(VoidDimens.ControlRadius)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(primaryShape)
                        .background(accent)
                        .clickable {
                            if (wallpaper.isVideo) onApplyLiveVideo(wallpaper)
                            else showApplyTargets = !showApplyTargets
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.Default.Wallpaper, null, tint = Color.Black, modifier = Modifier.size(17.dp))
                        Text(
                            text = if (wallpaper.isVideo) "SET 60FPS LIVE WALLPAPER" else "SET WALLPAPER",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.Black,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(primaryShape)
                        .background(VoidPalette.VoidCard)
                        .border(1.dp, accent.copy(alpha = 0.6f), primaryShape)
                        .clickable { onDownload(wallpaper, selectedFormat, selectedPreset) }
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Download, null, tint = accent, modifier = Modifier.size(17.dp))
                        Text("SAVE", style = MaterialTheme.typography.labelMedium, color = accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun LockscreenMockupOverlay(accent: Color) {
    val now = remember { LocalDateTime.now() }
    val timeStr = remember(now) { now.format(DateTimeFormatter.ofPattern("HH:mm")) }
    val dateStr = remember(now) { now.format(DateTimeFormatter.ofPattern("EEE, MMM d")).uppercase() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.45f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.55f),
                    ),
                ),
            )
            .padding(vertical = 28.dp, horizontal = 24.dp),
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Default.Lock, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = timeStr,
                fontFamily = PlusJakartaFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 64.sp,
                letterSpacing = (-2).sp,
                color = Color.White.copy(alpha = 0.94f),
            )
            Text(
                text = dateStr,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Fingerprint, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(30.dp))
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoLoopPreview(url: String) {
    val context = LocalContext.current
    val exoPlayer = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            setMediaItem(MediaItem.fromUri(url))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
        },
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun ActionSquare(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    bgColor: Color,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(VoidDimens.PillRadius)
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, VoidPalette.VoidBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun StudioToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(VoidDimens.ControlRadius)
    Row(
        modifier = modifier
            .clip(shape)
            .background(VoidPalette.VoidCard)
            .border(1.dp, accent.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.size(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
fun VoidChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(VoidDimens.PillRadius)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.16f) else VoidPalette.VoidBlack)
            .border(1.dp, if (selected) accent else VoidPalette.VoidBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else VoidPalette.VoidMuted,
        )
    }
}
