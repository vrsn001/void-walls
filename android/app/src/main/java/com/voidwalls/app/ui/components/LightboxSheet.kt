package com.voidwalls.app.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.voidwalls.app.engine.Fx
import com.voidwalls.app.engine.OutputFormat
import com.voidwalls.app.engine.SizePreset
import com.voidwalls.app.engine.TransferProgressState
import com.voidwalls.app.engine.WallpaperTarget
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.theme.PlusJakartaFamily
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.max

@Composable
fun LightboxSheet(
    wallpapers: List<Wallpaper>,
    activeWallpaper: Wallpaper,
    favorites: Set<String>,
    isBusy: Boolean,
    transferProgress: TransferProgressState? = null,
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
    val feedback = LocalFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val pagerItems = remember(wallpapers, activeWallpaper.id) {
        if (wallpapers.any { it.id == activeWallpaper.id }) wallpapers else listOf(activeWallpaper)
    }
    val initialPage = remember(pagerItems) { pagerItems.indexOfFirst { it.id == activeWallpaper.id }.coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pagerItems.size })

    LaunchedEffect(pagerState, pagerItems) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .drop(1)
            .collect { page ->
                feedback(Fx.DETENT)
                pagerItems.getOrNull(page)?.let { if (it.id != activeWallpaper.id) onWallpaperChanged(it) }
            }
    }

    val wallpaper = pagerItems.getOrElse(pagerState.currentPage) { activeWallpaper }
    val isFavorite = favorites.contains(wallpaper.id)

    var chromeVisible by remember { mutableStateOf(true) }
    var fill by remember { mutableStateOf(true) }
    var panel by remember(wallpaper.id) { mutableStateOf(Panel.NONE) }
    var mockup by remember(wallpaper.id) { mutableStateOf(false) }
    var selectedFormat by remember(wallpaper.id) { mutableStateOf(OutputFormat.ORIGINAL) }
    var selectedPreset by remember(wallpaper.id) { mutableStateOf(SizePreset.ORIGINAL) }

    var zoom by remember(wallpaper.id) { mutableFloatStateOf(1f) }
    var panX by remember(wallpaper.id) { mutableFloatStateOf(0f) }
    var panY by remember(wallpaper.id) { mutableFloatStateOf(0f) }

    // Swipe-down to dismiss.
    val dismissY = remember { Animatable(0f) }
    val dismissThreshold = with(density) { 140.dp.toPx() }
    val dragProgress = (abs(dismissY.value) / (dismissThreshold * 2.2f)).coerceIn(0f, 1f)

    BackHandler {
        when {
            panel != Panel.NONE -> { feedback(Fx.CLOSE); panel = Panel.NONE }
            mockup -> { feedback(Fx.TOGGLE_OFF); mockup = false }
            else -> onClose()
        }
    }

    val longEdge = max(wallpaper.width ?: 0, wallpaper.height ?: 0)
    val presets = remember(wallpaper.id) {
        if (!wallpaper.canConvert || longEdge == 0) listOf(SizePreset.ORIGINAL)
        else listOf(SizePreset.ORIGINAL) + SizePreset.entries.filter { it.longEdge != null && it.longEdge < longEdge }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 1f - dragProgress * 0.85f)),
    ) {
        // ── Stage ──
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            userScrollEnabled = zoom <= 1.02f && !mockup,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = dismissY.value
                    val s = 1f - dragProgress * 0.18f
                    scaleX = s
                    scaleY = s
                }
                .draggable(
                    orientation = Orientation.Vertical,
                    enabled = zoom <= 1.02f,
                    state = rememberDraggableState { delta ->
                        scope.launch { dismissY.snapTo(dismissY.value + delta) }
                    },
                    onDragStarted = { chromeVisible = false },
                    onDragStopped = { velocity ->
                        if (abs(dismissY.value) > dismissThreshold || abs(velocity) > 2400f) {
                            onClose()
                        } else {
                            chromeVisible = true
                            dismissY.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 500f))
                        }
                    },
                ),
        ) { page ->
            val item = pagerItems[page]
            val current = page == pagerState.currentPage
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(item.id) {
                        detectTapGestures(
                            onTap = {
                                chromeVisible = !chromeVisible
                                if (!chromeVisible) panel = Panel.NONE
                            },
                            onDoubleTap = {
                                feedback(Fx.TICK)
                                zoom = if (zoom > 1.1f) 1f else 2.4f
                                panX = 0f
                                panY = 0f
                            },
                        )
                    }
                    .then(
                        if (current && zoom > 1.02f) {
                            Modifier.pointerInput(item.id) {
                                detectTransformGestures { _, pan, z, _ ->
                                    zoom = (zoom * z).coerceIn(1f, 5f)
                                    if (zoom > 1.02f) {
                                        panX += pan.x
                                        panY += pan.y
                                    } else {
                                        panX = 0f
                                        panY = 0f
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
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = null,
                        contentScale = if (fill) ContentScale.Crop else ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (current) VideoLoop(url = item.fullUrl, fill = fill)
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(item.fullUrl)
                            .placeholderMemoryCacheKey(item.thumbnailUrl)
                            .crossfade(260)
                            .build(),
                        contentDescription = item.title,
                        contentScale = if (fill || (mockup && current)) ContentScale.Crop else ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (current) {
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = panX
                                    translationY = panY
                                }
                            },
                    )
                }
            }
        }

        AnimatedVisibility(visible = mockup, enter = fadeIn(tween(260)), exit = fadeOut(tween(200))) {
            LockscreenMockupOverlay()
        }

        // ── Top chrome ──
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(tween(200)) + slideInVertically(tween(260, easing = FastOutSlowInEasing)) { -it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", fx = null, onClick = onClose)
                Spacer(Modifier.weight(1f))
                if (pagerItems.size > 1) {
                    Text(
                        "${pagerState.currentPage + 1} / ${"%,d".format(pagerItems.size)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .glass(RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                GlassIconButton(
                    if (fill) Icons.Default.FitScreen else Icons.Default.Fullscreen,
                    if (fill) "Show whole image" else "Fill screen",
                    fx = Fx.TICK,
                ) {
                    fill = !fill
                    zoom = 1f; panX = 0f; panY = 0f
                }
                Spacer(Modifier.width(8.dp))
                if (!wallpaper.isVideo) {
                    GlassIconButton(
                        Icons.Default.Smartphone,
                        "Preview on lock screen",
                        active = mockup,
                        fx = if (mockup) Fx.TOGGLE_OFF else Fx.TOGGLE_ON,
                    ) { mockup = !mockup }
                    Spacer(Modifier.width(8.dp))
                }
                GlassIconButton(Icons.Default.Share, "Share", fx = Fx.TAP) { onShare(wallpaper) }
            }
        }

        // ── Bottom chrome ──
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(tween(200)) + slideInVertically(spring(dampingRatio = 0.82f, stiffness = 420f)) { it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f), Color.Black.copy(alpha = 0.92f))))
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            wallpaper.displayTitle(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOfNotNull(wallpaper.categoryLabel, wallpaper.resolution, wallpaper.format, wallpaper.sizeFormatted.ifBlank { null })
                                .joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                            color = Color.White.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    HeartButton(isFavorite) { onToggleFavorite(wallpaper) }
                }

                if (wallpaper.tags.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(end = 16.dp)) {
                        items(wallpaper.tags.distinct().take(10)) { tag ->
                            Text(
                                "#$tag",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, letterSpacing = 0.sp),
                                color = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier
                                    .pressable(fx = Fx.TAP, pressedScale = 0.92f) { onTagClick(tag) }
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.1f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                // Expandable panels
                AnimatedVisibility(
                    visible = panel == Panel.TARGETS,
                    enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 500f)) + fadeIn(),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                ) {
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TargetTile(Icons.Default.Home, "Home", Modifier.weight(1f)) {
                            panel = Panel.NONE; onApplyStatic(wallpaper, WallpaperTarget.HOME)
                        }
                        TargetTile(Icons.Default.Lock, "Lock", Modifier.weight(1f)) {
                            panel = Panel.NONE; onApplyStatic(wallpaper, WallpaperTarget.LOCK)
                        }
                        TargetTile(Icons.Default.PhoneAndroid, "Both", Modifier.weight(1f)) {
                            panel = Panel.NONE; onApplyStatic(wallpaper, WallpaperTarget.BOTH)
                        }
                    }
                }
                AnimatedVisibility(
                    visible = panel == Panel.MORE,
                    enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 500f)) + fadeIn(),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                ) {
                    Column(Modifier.padding(top = 14.dp)) {
                        if (!wallpaper.isVideo) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TargetTile(Icons.Default.AddToHomeScreen, "PC → Phone", Modifier.weight(1f), onClick = onOpenPhoneConverter)
                                TargetTile(Icons.Default.Contrast, "AMOLED", Modifier.weight(1f), onClick = onOpenCrusher)
                                TargetTile(Icons.Default.AutoAwesome, "Palette", Modifier.weight(1f), onClick = onOpenRiceForge)
                            }
                        }
                        if (wallpaper.canConvert) {
                            Spacer(Modifier.height(12.dp))
                            Text("Save as", style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = Color.White.copy(alpha = 0.55f))
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(OutputFormat.entries) { f ->
                                    VoidChip(
                                        if (f == OutputFormat.ORIGINAL) "Original" else f.label,
                                        selectedFormat == f,
                                        accent,
                                    ) { selectedFormat = f }
                                }
                            }
                            if (presets.size > 1) {
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(presets) { p -> VoidChip(p.label, selectedPreset == p, accent) { selectedPreset = p } }
                                }
                            }
                        } else {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Saved as the original ${wallpaper.format} file.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                color = Color.White.copy(alpha = 0.55f),
                            )
                        }
                    }
                }

                if (transferProgress != null) {
                    Spacer(Modifier.height(10.dp))
                    VoidProgressIndicator(progress = transferProgress)
                }

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier
                            .weight(1f)
                            .height(54.dp)
                            .pressable(fx = Fx.TAP, pressedScale = 0.96f, enabled = !isBusy) {
                                if (wallpaper.isVideo) onApplyLiveVideo(wallpaper)
                                else panel = if (panel == Panel.TARGETS) Panel.NONE else Panel.TARGETS
                            }
                            .clip(RoundedCornerShape(50))
                            .background(accent),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Default.Wallpaper, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (wallpaper.isVideo) "Set live wallpaper" else "Set wallpaper",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                color = Color.Black,
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    GlassIconButton(Icons.Default.Download, "Save to gallery", size = 54.dp, fx = null) {
                        onDownload(wallpaper, selectedFormat, selectedPreset)
                    }
                    Spacer(Modifier.width(10.dp))
                    GlassIconButton(
                        Icons.Default.MoreHoriz,
                        "More tools",
                        size = 54.dp,
                        active = panel == Panel.MORE,
                        fx = Fx.TAP,
                    ) { panel = if (panel == Panel.MORE) Panel.NONE else Panel.MORE }
                }
            }
        }
    }
}

private enum class Panel { NONE, TARGETS, MORE }

@Composable
private fun HeartButton(isFavorite: Boolean, onClick: () -> Unit) {
    val pop = remember { Animatable(1f) }
    LaunchedEffect(isFavorite) {
        if (isFavorite) {
            pop.snapTo(0.55f)
            pop.animateTo(1f, spring(dampingRatio = 0.32f, stiffness = 420f))
        }
    }
    Box(
        Modifier
            .size(48.dp)
            .pressable(fx = null, pressedScale = 0.85f, onClick = onClick)
            .glass(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            if (isFavorite) "Remove from Stash" else "Save to Stash",
            tint = if (isFavorite) Color(0xFFFF4D6D) else Color.White,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                },
        )
    }
}

@Composable
private fun TargetTile(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = LocalVoidColorway.current.accent
    Column(
        modifier
            .pressable(fx = Fx.TAP, pressedScale = 0.94f, onClick = onClick)
            .glass(RoundedCornerShape(18.dp))
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, letterSpacing = 0.sp), color = Color.White)
    }
}

@Composable
private fun LockscreenMockupOverlay() {
    val now = remember { LocalDateTime.now() }
    val time = remember(now) { now.format(DateTimeFormatter.ofPattern("HH:mm")) }
    val date = remember(now) { now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, Color.Black.copy(alpha = 0.45f))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 90.dp, bottom = 200.dp),
    ) {
        Column(Modifier.align(Alignment.TopCenter), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Lock, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
            Spacer(Modifier.height(8.dp))
            Text(date, fontFamily = PlusJakartaFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Color.White.copy(alpha = 0.9f))
            Text(
                time,
                fontFamily = PlusJakartaFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 84.sp,
                letterSpacing = (-3).sp,
                color = Color.White.copy(alpha = 0.95f),
            )
        }
        Icon(
            Icons.Default.Fingerprint,
            null,
            tint = Color.White.copy(alpha = 0.75f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(40.dp),
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoLoop(url: String, fill: Boolean) {
    val context = LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            setMediaItem(MediaItem.fromUri(url))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                useController = false
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                resizeMode = if (fill) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
        },
        update = { it.resizeMode = if (fill) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT },
        modifier = Modifier.fillMaxSize(),
    )
}
