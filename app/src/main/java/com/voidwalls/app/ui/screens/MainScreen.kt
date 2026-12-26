package com.voidwalls.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.voidwalls.app.data.model.Wallpaper
import com.voidwalls.app.engine.PomodoroUiState
import com.voidwalls.app.engine.RadioUiState
import com.voidwalls.app.ui.components.WallpaperCard
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.theme.VoidDimens
import com.voidwalls.app.ui.theme.VoidPalette
import com.voidwalls.app.ui.viewmodel.ActiveModal
import com.voidwalls.app.ui.viewmodel.CollectionSummary
import com.voidwalls.app.ui.viewmodel.MainTab
import com.voidwalls.app.ui.viewmodel.VoidUiState

private val QUICK_FILTERS = listOf(
    null to "ALL",
    "4k" to "4K UHD",
    "amoled" to "AMOLED",
    "cyberpunk" to "CYBERPUNK",
    "anime" to "ANIME",
    "space" to "SPACE",
    "cars" to "CARS",
    "minimal" to "MINIMAL",
    "japanese" to "JAPANESE",
    "nord" to "NORD",
    "gruvbox" to "GRUVBOX",
)

@Composable
fun MainScreen(
    uiState: VoidUiState,
    wallpapers: List<Wallpaper>,
    featuredWallpapers: List<Wallpaper>,
    collections: List<CollectionSummary>,
    favorites: Set<String>,
    gridCols: Int,
    sfxEnabled: Boolean,
    radioState: RadioUiState,
    pomoState: PomodoroUiState,
    onSelectTab: (MainTab) -> Unit,
    onSelectCollection: (String?) -> Unit,
    onSelectQuickTag: (String?) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenWallpaper: (Wallpaper) -> Unit,
    onToggleFavorite: (Wallpaper) -> Unit,
    onRandom: () -> Unit,
    onCycleCols: () -> Unit,
    onToggleSfx: () -> Unit,
    onOpenModal: (ActiveModal) -> Unit,
) {
    val accent = LocalVoidColorway.current.accent

    val showSpotlight = uiState.mainTab == MainTab.STATIC_4K &&
        uiState.selectedCollection == null &&
        uiState.quickTag == null &&
        uiState.query.isBlank() &&
        featuredWallpapers.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidPalette.VoidBlack)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // ─── Top Neon Hairline ───
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, accent.copy(alpha = 0.85f), Color.Transparent),
                    ),
                ),
        )

        // ─── Clean Top Header ───
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = "VOID//WALLS",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFF8FAFC),
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent.copy(alpha = 0.13f))
                            .border(0.75.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.5.dp),
                    ) {
                        Text(
                            text = "虚無",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = accent,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    Text(
                        text = uiState.statusMsg,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = accent.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    BlinkingCursor(color = accent)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                HudIconButton(
                    icon = Icons.Default.Terminal,
                    active = false,
                    accent = accent,
                    onClick = { onOpenModal(ActiveModal.COMMAND_PALETTE) },
                )
                HudIconButton(
                    icon = Icons.Default.Radio,
                    active = radioState.isLive || pomoState.isRunning,
                    pulseDot = radioState.isLive,
                    accent = accent,
                    onClick = { onOpenModal(ActiveModal.RADIO_POMODORO) },
                )
                HudIconButton(
                    icon = Icons.Default.Palette,
                    active = false,
                    accent = accent,
                    onClick = { onOpenModal(ActiveModal.COLORWAY) },
                )
                HudIconButton(
                    icon = if (sfxEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    active = sfxEnabled,
                    accent = accent,
                    onClick = onToggleSfx,
                )
            }
        }

        // ─── Search + Quick Actions ───
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidBlack)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val searchShape = RoundedCornerShape(VoidDimens.ControlRadius)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(searchShape)
                    .background(VoidPalette.VoidSurface)
                    .border(1.dp, if (uiState.query.isNotEmpty()) accent.copy(alpha = 0.65f) else VoidPalette.VoidBorder, searchShape)
                    .padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (uiState.query.isEmpty()) {
                        Text(
                            text = "Search wallpapers, tags, 4K...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = VoidPalette.VoidMuted.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = uiState.query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White, fontSize = 12.sp),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (uiState.query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = VoidPalette.VoidMuted,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onQueryChange("") },
                    )
                }
            }

            HudIconButton(icon = Icons.Default.Shuffle, active = false, accent = accent, onClick = onRandom)
            HudIconButton(icon = Icons.Default.GridView, active = false, accent = accent, onClick = onCycleCols)
            HudIconButton(icon = Icons.Default.Sync, active = false, accent = accent, onClick = { onOpenModal(ActiveModal.STASH_SYNC) })
            HudIconButton(icon = Icons.Default.Info, active = false, accent = accent, onClick = { onOpenModal(ActiveModal.CREDITS) })
        }

        // ─── Quick Aesthetic Filter Pills ───
        if (uiState.mainTab != MainTab.THE_VAULTS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QUICK_FILTERS.forEach { (tagKey, label) ->
                    val selected = uiState.quickTag == tagKey
                    val pillShape = RoundedCornerShape(20.dp)
                    val bg by animateColorAsState(
                        targetValue = if (selected) accent else VoidPalette.VoidSurface,
                        label = "pillBg",
                    )
                    val txtColor by animateColorAsState(
                        targetValue = if (selected) Color.Black else VoidPalette.VoidMuted,
                        label = "pillTxt",
                    )
                    Box(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(bg)
                            .border(
                                1.dp,
                                if (selected) accent else VoidPalette.VoidBorder,
                                pillShape,
                            )
                            .clickable { onSelectQuickTag(tagKey) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = txtColor,
                        )
                    }
                }
            }
        }

        // ─── Active Collection Breadcrumb ───
        AnimatedVisibility(
            visible = uiState.selectedCollection != null,
            enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically { -it / 2 },
        ) {
            uiState.selectedCollection?.let { colName ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accent.copy(alpha = 0.09f))
                        .border(0.5.dp, accent.copy(alpha = 0.35f))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "VAULT // ${colName.uppercase()} (${wallpapers.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                    Text(
                        text = "CLEAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.clickable { onSelectCollection(null) },
                    )
                }
            }
        }

        // ─── Main Content Area ───
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = Triple(uiState.isLoading, uiState.mainTab == MainTab.THE_VAULTS, wallpapers.isEmpty()),
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                },
                label = "mainContentTransition",
            ) { (isLoading, isVaultsTab, isEmpty) ->
                when {
                    isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp)
                                Text(
                                    "MOUNTING 3,245+ WALLPAPER VAULTS...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                )
                            }
                        }
                    }

                    isVaultsTab -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(collections, key = { it.name }) { col ->
                                VaultCard(
                                    summary = col,
                                    accent = accent,
                                    onClick = { onSelectCollection(col.name) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }

                    isEmpty -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("NO_RESULTS", style = MaterialTheme.typography.headlineSmall, color = Color.White.copy(alpha = 0.28f))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (uiState.mainTab == MainTab.THE_STASH) "Tap ♥ on any wallpaper to save it here"
                                    else "Try another tag or clear search",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VoidPalette.VoidMuted,
                                )
                            }
                        }
                    }

                    else -> {
                        val gridState = rememberLazyGridState()
                        val context = LocalContext.current
                        val scope = rememberCoroutineScope()
                        val showScrollTop by remember {
                            derivedStateOf { gridState.firstVisibleItemIndex > 4 }
                        }

                        // Prefetch next 12 WebP thumbnails ahead of the viewport for zero blank cards
                        LaunchedEffect(gridState, wallpapers) {
                            snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
                                .distinctUntilChanged()
                                .collect { lastVisible ->
                                    val loader = SingletonImageLoader.get(context)
                                    val start = (lastVisible + 1).coerceAtLeast(0)
                                    val end = (start + 12).coerceAtMost(wallpapers.size)
                                    for (i in start until end) {
                                        val req = ImageRequest.Builder(context)
                                            .data(wallpapers[i].thumbnailUrl)
                                            .size(480, 320)
                                            .precision(Precision.INEXACT)
                                            .build()
                                        loader.enqueue(req)
                                    }
                                }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(gridCols),
                                contentPadding = PaddingValues(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                if (showSpotlight) {
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "hero_spotlight") {
                                        HeroSpotlightCarousel(
                                            items = featuredWallpapers,
                                            accent = accent,
                                            onOpen = onOpenWallpaper,
                                        )
                                    }
                                }
                                items(wallpapers, key = { it.id }) { wallpaper ->
                                    WallpaperCard(
                                        wallpaper = wallpaper,
                                        isFavorite = favorites.contains(wallpaper.id),
                                        onClick = { onOpenWallpaper(wallpaper) },
                                        onToggleFavorite = { onToggleFavorite(wallpaper) },
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = showScrollTop,
                                enter = fadeIn() + slideInVertically { it },
                                exit = fadeOut() + slideOutVertically { it },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color(0xE60B0C12))
                                        .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                                        .clickable {
                                            scope.launch { gridState.animateScrollToItem(0) }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Default.ArrowUpward, "Top", tint = accent, modifier = Modifier.size(14.dp))
                                    Text("TOP", style = MaterialTheme.typography.labelSmall, color = accent)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ─── Floating Radio / Pomodoro Mini Bar ───
        AnimatedVisibility(
            visible = radioState.isLive || pomoState.isRunning,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VoidPalette.VoidElevated)
                    .border(0.5.dp, accent.copy(alpha = 0.45f))
                    .clickable { onOpenModal(ActiveModal.RADIO_POMODORO) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (radioState.isLive) {
                        PulsingDot(color = accent, sizeDp = 7)
                    }
                    Text(
                        text = if (radioState.isLive) "ON AIR // ${radioState.currentTrack ?: radioState.activeStationId.uppercase()}"
                        else "CYBER AUDIO // STANDBY",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (pomoState.isRunning) {
                    val mins = pomoState.secondsLeft / 60
                    val secs = pomoState.secondsLeft % 60
                    Text(
                        text = "POMO %02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.labelSmall,
                        color = VoidPalette.VoidAmber,
                    )
                }
            }
        }

        // ─── Bottom Navigation Bar ───
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface)
                .border(0.5.dp, VoidPalette.VoidBorder)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainTab.entries.forEach { tab ->
                val selected = uiState.mainTab == tab
                val icon = when (tab) {
                    MainTab.STATIC_4K -> Icons.Default.Explore
                    MainTab.LIVE_60FPS -> Icons.Default.Bolt
                    MainTab.MOBILE_9_16 -> Icons.Default.Smartphone
                    MainTab.THE_VAULTS -> Icons.Default.FolderSpecial
                    MainTab.THE_STASH -> Icons.Default.Favorite
                }
                val itemShape = RoundedCornerShape(10.dp)
                val bg by animateColorAsState(
                    targetValue = if (selected) accent.copy(alpha = 0.14f) else Color.Transparent,
                    label = "navBg",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) accent else VoidPalette.VoidMuted,
                    label = "navFg",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(itemShape)
                        .background(bg)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = fg,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (tab == MainTab.THE_STASH && favorites.isNotEmpty()) "${tab.label} (${favorites.size})" else tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = fg,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSpotlightCarousel(
    items: List<Wallpaper>,
    accent: Color,
    onOpen: (Wallpaper) -> Unit,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { items.size })
    val cardShape = RoundedCornerShape(14.dp)

    LaunchedEffect(pagerState.isScrollInProgress, items.size) {
        if (!pagerState.isScrollInProgress && items.size > 1) {
            delay(4500L)
            val next = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(next)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val w = items[page]
            val title = w.title.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(192.dp)
                    .clip(cardShape)
                    .border(1.dp, accent.copy(alpha = 0.35f), cardShape)
                    .clickable { onOpen(w) },
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(w.thumbnailUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.12f),
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Black.copy(alpha = 0.90f),
                                ),
                            ),
                        ),
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "SPOTLIGHT // ${w.resolutionBadge ?: "4K UHD"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = accent,
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 16.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${w.categoryLabel} · ${w.format}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VoidPalette.VoidMuted,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "PREVIEW",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = Color.Black,
                        )
                    }
                }
            }
        }

        // Page indicator bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(items.size) { index ->
                val active = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(3.dp)
                        .width(if (active) 20.dp else 7.dp)
                        .clip(CircleShape)
                        .background(if (active) accent else VoidPalette.VoidBorderStrong),
                )
            }
        }
    }
}

@Composable
private fun BlinkingCursor(color: Color) {
    val transition = rememberInfiniteTransition(label = "cursor")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(animation = tween(550), repeatMode = RepeatMode.Reverse),
        label = "cursorAlpha",
    )
    Text(
        text = " █",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        color = color,
        modifier = Modifier.alpha(alpha),
    )
}

@Composable
private fun PulsingDot(color: Color, sizeDp: Int) {
    val transition = rememberInfiniteTransition(label = "dot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(animation = tween(650), repeatMode = RepeatMode.Reverse),
        label = "dotAlpha",
    )
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .alpha(alpha)
            .background(color),
    )
}

@Composable
private fun HudIconButton(
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    pulseDot: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(VoidDimens.PillRadius)
    val bg by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.16f) else VoidPalette.VoidCard,
        label = "hudBtnBg",
    )
    val border by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.65f) else VoidPalette.VoidBorder,
        label = "hudBtnBorder",
    )

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) accent else Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(16.dp),
        )
        if (pulseDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
            ) {
                PulsingDot(color = accent, sizeDp = 5)
            }
        }
    }
}

@Composable
private fun VaultCard(
    summary: CollectionSummary,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(VoidDimens.CardRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(VoidPalette.VoidSurface)
            .border(1.dp, VoidPalette.VoidBorder, shape)
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(summary.coverWallpaper.thumbnailUrl)
                .crossfade(true)
                .build(),
            contentDescription = summary.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .background(VoidPalette.VoidBlack),
        )
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = summary.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                color = Color(0xFFF8FAFC),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${summary.count} ASSETS",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
