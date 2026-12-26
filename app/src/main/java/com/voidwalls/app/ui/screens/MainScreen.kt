package com.voidwalls.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import com.voidwalls.app.data.model.Wallpaper
import com.voidwalls.app.engine.Fx
import com.voidwalls.app.engine.PomodoroUiState
import com.voidwalls.app.engine.RadioUiState
import com.voidwalls.app.ui.components.GlassIconButton
import com.voidwalls.app.ui.components.LocalFeedback
import com.voidwalls.app.ui.components.PeekOverlay
import com.voidwalls.app.ui.components.VoidChip
import com.voidwalls.app.ui.components.VoidLogoMark
import com.voidwalls.app.ui.components.WallpaperCard
import com.voidwalls.app.ui.components.displayTitle
import com.voidwalls.app.ui.components.glass
import com.voidwalls.app.ui.components.pressable
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.viewmodel.ActiveModal
import com.voidwalls.app.ui.viewmodel.CollectionSummary
import com.voidwalls.app.ui.viewmodel.MainTab
import com.voidwalls.app.ui.viewmodel.VoidUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private val QUICK_FILTERS = listOf(
    null to "All",
    "4k" to "4K",
    "amoled" to "AMOLED",
    "cyberpunk" to "Cyberpunk",
    "anime" to "Anime",
    "space" to "Space",
    "cars" to "Cars",
    "minimal" to "Minimal",
    "japanese" to "Japanese",
    "nord" to "Nord",
    "gruvbox" to "Gruvbox",
)

private data class NavItem(val tab: MainTab, val on: ImageVector, val off: ImageVector)

private val NAV = listOf(
    NavItem(MainTab.STATIC_4K, Icons.Filled.Explore, Icons.Outlined.Explore),
    NavItem(MainTab.LIVE_60FPS, Icons.Filled.Bolt, Icons.Outlined.Bolt),
    NavItem(MainTab.MOBILE_9_16, Icons.Filled.Smartphone, Icons.Outlined.Smartphone),
    NavItem(MainTab.THE_VAULTS, Icons.Filled.FolderSpecial, Icons.Outlined.FolderSpecial),
    NavItem(MainTab.THE_STASH, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
)

private enum class ContentMode { LOADING, VAULTS, EMPTY, GRID }

@Composable
fun MainScreen(
    uiState: VoidUiState,
    wallpapers: List<Wallpaper>,
    featuredWallpapers: List<Wallpaper>,
    collections: List<CollectionSummary>,
    favorites: Set<String>,
    gridCols: Int,
    radioState: RadioUiState,
    pomoState: PomodoroUiState,
    onSelectTab: (MainTab) -> Unit,
    onSelectCollection: (String?) -> Unit,
    onSelectQuickTag: (String?) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenWallpaper: (Wallpaper) -> Unit,
    onToggleFavorite: (Wallpaper) -> Unit,
    onRandom: () -> Unit,
    onOpenModal: (ActiveModal) -> Unit,
) {
    val accent = LocalVoidColorway.current.accent
    val density = LocalDensity.current
    val feedback = LocalFeedback.current
    val scope = rememberCoroutineScope()

    var peek by remember { mutableStateOf<Wallpaper?>(null) }
    val activeGrid = remember { mutableStateOf<LazyStaggeredGridState?>(null) }

    // ── Collapsing header (enter-always): hides on scroll down, returns on scroll up ──
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var headerOffset by remember { mutableFloatStateOf(0f) }
    val collapse = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                headerOffset = (headerOffset + available.y).coerceIn(-headerHeightPx.toFloat(), 0f)
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(uiState.mainTab, uiState.selectedCollection, uiState.quickTag) {
        Animatable(headerOffset).animateTo(0f, tween(220)) { headerOffset = value }
    }

    val navInsets = WindowInsets.navigationBars.asPaddingValues()
    val miniPlayerVisible = radioState.isLive || pomoState.isRunning
    val headerHeightDp = with(density) { headerHeightPx.toDp() }
    val bottomPad = navInsets.calculateBottomPadding() + 96.dp + if (miniPlayerVisible) 60.dp else 0.dp
    val contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = headerHeightDp + 4.dp, bottom = bottomPad)

    // ── Back: peek → filters → Explore, before the system closes the app ──
    BackHandler(
        enabled = uiState.mainTab != MainTab.STATIC_4K || uiState.selectedCollection != null ||
            uiState.quickTag != null || uiState.query.isNotEmpty(),
    ) {
        when {
            uiState.query.isNotEmpty() -> onQueryChange("")
            uiState.selectedCollection != null -> onSelectCollection(null)
            uiState.quickTag != null -> onSelectQuickTag(null)
            else -> onSelectTab(MainTab.STATIC_4K)
        }
    }
    BackHandler(enabled = peek != null) {
        feedback(Fx.CLOSE)
        peek = null
    }

    val showSpotlight = uiState.mainTab == MainTab.STATIC_4K && uiState.selectedCollection == null &&
        uiState.quickTag == null && uiState.query.isBlank() && featuredWallpapers.isNotEmpty()

    val mode = when {
        uiState.isLoading -> ContentMode.LOADING
        uiState.mainTab == MainTab.THE_VAULTS && uiState.selectedCollection == null -> ContentMode.VAULTS
        wallpapers.isEmpty() -> ContentMode.EMPTY
        else -> ContentMode.GRID
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .nestedScroll(collapse),
    ) {
        AnimatedContent(
            targetState = mode to uiState.mainTab,
            transitionSpec = {
                (fadeIn(tween(240, delayMillis = 40)) + scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.985f)) togetherWith
                    fadeOut(tween(120))
            },
            label = "tabContent",
        ) { (m, _) ->
            when (m) {
                ContentMode.LOADING -> LoadingState()
                ContentMode.EMPTY -> EmptyState(uiState.mainTab == MainTab.THE_STASH, contentPadding)
                ContentMode.VAULTS -> {
                    val state = rememberLazyStaggeredGridState()
                    SideEffect { activeGrid.value = state }
                    LazyVerticalStaggeredGrid(
                        state = state,
                        columns = StaggeredGridCells.Fixed(2),
                        contentPadding = contentPadding,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalItemSpacing = 10.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(collections, key = { it.name }) { col ->
                            VaultCard(col, onClick = { onSelectCollection(col.name) }, modifier = Modifier.animateItem())
                        }
                    }
                }
                ContentMode.GRID -> {
                    val state = rememberLazyStaggeredGridState()
                    SideEffect { activeGrid.value = state }
                    val context = LocalContext.current

                    // Warm the next screenful of thumbnails so cards never pop in blank.
                    LaunchedEffect(state, wallpapers) {
                        snapshotFlow { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
                            .distinctUntilChanged()
                            .collect { last ->
                                val loader = SingletonImageLoader.get(context)
                                for (i in (last + 1).coerceAtLeast(0) until (last + 14).coerceAtMost(wallpapers.size)) {
                                    loader.enqueue(
                                        ImageRequest.Builder(context)
                                            .data(wallpapers[i].thumbnailUrl)
                                            .size(600, 600)
                                            .precision(Precision.INEXACT)
                                            .build(),
                                    )
                                }
                            }
                    }

                    LazyVerticalStaggeredGrid(
                        state = state,
                        columns = StaggeredGridCells.Fixed(gridCols),
                        contentPadding = contentPadding,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalItemSpacing = 8.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (showSpotlight) {
                            item(key = "spotlight", span = StaggeredGridItemSpan.FullLine) {
                                SpotlightCarousel(featuredWallpapers, onOpen = onOpenWallpaper)
                            }
                        }
                        items(wallpapers, key = { it.id }) { w ->
                            WallpaperCard(
                                wallpaper = w,
                                isFavorite = favorites.contains(w.id),
                                showTitle = gridCols < 3,
                                onClick = { onOpenWallpaper(w) },
                                onLongClick = { peek = w },
                                onToggleFavorite = { onToggleFavorite(w) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }

        // ── Header ──
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { headerHeightPx = it.height }
                .graphicsLayer {
                    translationY = headerOffset
                    alpha = if (headerHeightPx == 0) 1f else (1f + headerOffset / headerHeightPx * 1.4f).coerceIn(0f, 1f)
                }
                .background(Brush.verticalGradient(listOf(Color.Black, Color.Black, Color.Black.copy(alpha = 0.86f))))
                .statusBarsPadding()
                .padding(top = 6.dp, bottom = 10.dp),
        ) {
            HeaderTitleRow(
                tab = uiState.mainTab,
                subtitle = subtitleFor(uiState, wallpapers.size, collections.size, favorites.size),
                radioLive = radioState.isLive,
                onRandom = onRandom,
                onOpenControlCenter = { onOpenModal(ActiveModal.CONTROL_CENTER) },
            )
            Spacer(Modifier.height(10.dp))
            SearchPill(query = uiState.query, onQueryChange = onQueryChange, modifier = Modifier.padding(horizontal = 16.dp))
            if (uiState.mainTab != MainTab.THE_VAULTS || uiState.selectedCollection != null) {
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.selectedCollection?.let { col ->
                        item(key = "collection") {
                            CollectionChip(col, onClear = { onSelectCollection(null) })
                        }
                    }
                    items(QUICK_FILTERS, key = { it.second }) { (tag, label) ->
                        VoidChip(label = label, selected = uiState.quickTag == tag, accent = accent) {
                            onSelectQuickTag(tag)
                        }
                    }
                }
            }
        }

        // Status-bar scrim so scrolled wallpapers never sit under the clock.
        Box(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Black, Color.Black.copy(alpha = 0.7f))))
                .statusBarsPadding(),
        )

        // Bottom fade so content dissolves before it reaches the nav.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(150.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f), Color.Black))),
        )
        // ── Bottom: mini player + floating nav ──
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(
                visible = miniPlayerVisible,
                enter = fadeIn() + slideInVertically(spring(dampingRatio = 0.8f, stiffness = 400f)) { it },
                exit = fadeOut() + slideOutVertically { it },
            ) {
                MiniPlayer(radioState, pomoState) { onOpenModal(ActiveModal.RADIO_POMODORO) }
            }
            FloatingNav(
                selected = uiState.mainTab,
                stashCount = favorites.size,
                onSelect = { tab ->
                    if (tab == uiState.mainTab && uiState.selectedCollection == null) {
                        feedback(Fx.TICK)
                        scope.launch {
                            activeGrid.value?.animateScrollToItem(0)
                            Animatable(headerOffset).animateTo(0f, tween(220)) { headerOffset = value }
                        }
                    } else {
                        onSelectTab(tab)
                    }
                },
            )
        }

        // ── Long-press peek ──
        AnimatedVisibility(visible = peek != null, enter = fadeIn(tween(120)), exit = fadeOut(tween(160))) {
            var last by remember { mutableStateOf(peek) }
            if (peek != null) last = peek
            last?.let { w ->
                PeekOverlay(
                    wallpaper = w,
                    isFavorite = favorites.contains(w.id),
                    onDismiss = { feedback(Fx.CLOSE); peek = null },
                    onOpen = { peek = null; onOpenWallpaper(w) },
                    onToggleFavorite = { onToggleFavorite(w) },
                    onMoreLikeThis = { peek = null; onSelectCollection(w.categoryLabel) },
                )
            }
        }
    }
}

private fun subtitleFor(ui: VoidUiState, count: Int, vaults: Int, saved: Int): String {
    val n = "%,d".format(count)
    return when {
        ui.isLoading -> "Loading library…"
        ui.selectedCollection != null -> "$n in ${ui.selectedCollection}"
        ui.query.isNotBlank() -> "$n results"
        else -> when (ui.mainTab) {
            MainTab.STATIC_4K -> "$n wallpapers"
            MainTab.LIVE_60FPS -> "$n motion loops"
            MainTab.MOBILE_9_16 -> "$n made for phones"
            MainTab.THE_VAULTS -> "$vaults collections"
            MainTab.THE_STASH -> if (saved == 0) "Nothing saved yet" else "$saved saved"
        }
    }
}

@Composable
private fun HeaderTitleRow(
    tab: MainTab,
    subtitle: String,
    radioLive: Boolean,
    onRandom: () -> Unit,
    onOpenControlCenter: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VoidLogoMark(size = 34.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            AnimatedContent(
                targetState = tab.label,
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 3 }) togetherWith
                        (fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 3 })
                },
                label = "title",
            ) { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp, letterSpacing = (-0.8).sp),
                    color = Color.White,
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                color = Color.White.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        GlassIconButton(Icons.Default.Shuffle, "Random wallpaper", fx = null, onClick = onRandom)
        Spacer(Modifier.width(8.dp))
        GlassIconButton(Icons.Default.Tune, "Control center", fx = null, badge = radioLive, onClick = onOpenControlCenter)
    }
}

@Composable
private fun SearchPill(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val accent = LocalVoidColorway.current.accent
    val focus = LocalFocusManager.current
    val feedback = LocalFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF13141D))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Search, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    "Search anime, cyberpunk, nord…",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    color = Color.White.copy(alpha = 0.38f),
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White, fontSize = 15.sp),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        AnimatedVisibility(visible = query.isNotEmpty(), enter = fadeIn() + scaleIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .size(26.dp)
                    .pressable(fx = null, pressedScale = 0.85f) {
                        feedback(Fx.TICK)
                        onQueryChange("")
                        focus.clearFocus()
                    }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Close, "Clear search", tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun CollectionChip(name: String, onClear: () -> Unit) {
    val accent = LocalVoidColorway.current.accent
    Row(
        modifier = Modifier
            .pressable(fx = null, pressedScale = 0.92f, onClick = onClear)
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.16f))
            .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(name, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = accent, maxLines = 1)
        Icon(Icons.Default.Close, "Clear collection", tint = accent, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun FloatingNav(selected: MainTab, stashCount: Int, onSelect: (MainTab) -> Unit) {
    val accent = LocalVoidColorway.current.accent
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .shadow(24.dp, RoundedCornerShape(33.dp), ambientColor = Color.Black, spotColor = Color.Black)
            .clip(RoundedCornerShape(33.dp))
            .background(Color(0xFF0E0F17))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.Transparent)))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(33.dp)),
    ) {
        val itemWidth = maxWidth / NAV.size
        val index = NAV.indexOfFirst { it.tab == selected }.coerceAtLeast(0)
        val indicatorX by animateDpAsState(
            targetValue = itemWidth * index,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
            label = "navIndicator",
        )
        Box(
            Modifier
                .offset(x = indicatorX)
                .width(itemWidth)
                .fillMaxHeight()
                .padding(6.dp)
                .clip(RoundedCornerShape(27.dp))
                .background(accent.copy(alpha = 0.16f)),
        )
        Row(Modifier.fillMaxSize()) {
            NAV.forEach { item ->
                val isSel = item.tab == selected
                val iconScale by animateFloatAsState(
                    targetValue = if (isSel) 1.08f else 1f,
                    animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
                    label = "navIcon",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressable(fx = null, pressedScale = 0.9f) { onSelect(item.tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box {
                        Icon(
                            imageVector = if (isSel) item.on else item.off,
                            contentDescription = item.tab.label,
                            tint = if (isSel) accent else Color.White.copy(alpha = 0.6f),
                            modifier = Modifier
                                .size(23.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        if (item.tab == MainTab.THE_STASH && stashCount > 0) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 9.dp, y = (-5).dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFFFF4D6D))
                                    .padding(horizontal = 4.dp, vertical = 0.5.dp),
                            ) {
                                Text(
                                    if (stashCount > 99) "99+" else "$stashCount",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        item.tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.5.sp,
                            letterSpacing = 0.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSel) accent else Color.White.copy(alpha = 0.55f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPlayer(radio: RadioUiState, pomo: PomodoroUiState, onClick: () -> Unit) {
    val accent = LocalVoidColorway.current.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .pressable(fx = Fx.TAP, pressedScale = 0.97f, onClick = onClick)
            .glass(RoundedCornerShape(26.dp), strong = true)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (radio.isLive) EqualizerBars(accent) else Icon(Icons.Default.Timer, null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (radio.isLive) (radio.currentTrack ?: radio.activeStationId.replaceFirstChar { it.uppercase() }) else "Focus session",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (radio.isLive) "Void radio · live" else "Pomodoro",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = Color.White.copy(alpha = 0.5f),
            )
        }
        if (pomo.isRunning) {
            Text(
                "%02d:%02d".format(pomo.secondsLeft / 60, pomo.secondsLeft % 60),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = accent,
            )
        }
    }
}

@Composable
private fun EqualizerBars(color: Color) {
    val t = rememberInfiniteTransition(label = "eq")
    Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(16.dp)) {
        listOf(420, 560, 360).forEachIndexed { i, ms ->
            val h by t.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(ms, delayMillis = i * 90), RepeatMode.Reverse),
                label = "bar$i",
            )
            Box(
                Modifier
                    .width(3.dp)
                    .fillMaxHeight(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun SpotlightCarousel(items: List<Wallpaper>, onOpen: (Wallpaper) -> Unit) {
    val accent = LocalVoidColorway.current.accent
    val context = LocalContext.current
    val pager = rememberPagerState(pageCount = { items.size })

    LaunchedEffect(pager.isScrollInProgress, items.size) {
        if (!pager.isScrollInProgress && items.size > 1) {
            delay(5000L)
            pager.animateScrollToPage((pager.currentPage + 1) % items.size, animationSpec = tween(650, easing = FastOutSlowInEasing))
        }
    }

    Column(Modifier.padding(bottom = 6.dp)) {
        HorizontalPager(state = pager, pageSpacing = 10.dp) { page ->
            val w = items[page]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .pressable(fx = null, pressedScale = 0.97f) { onOpen(w) }
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(w.thumbnailUrl).crossfade(true).build(),
                    contentDescription = w.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // Gentle parallax while the page is being swiped.
                            val off = (pager.currentPage - page) + pager.currentPageOffsetFraction
                            translationX = off * size.width * 0.18f
                        },
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))),
                )
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                ) {
                    Text(
                        "FEATURED",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp),
                        color = accent,
                    )
                    Text(
                        w.displayTitle(),
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        w.categoryLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                        color = Color.White.copy(alpha = 0.6f),
                    )
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(items.size) { i ->
                val active = pager.currentPage == i
                val w by animateDpAsState(if (active) 18.dp else 6.dp, spring(stiffness = 500f), label = "dot")
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = w, height = 6.dp)
                        .clip(CircleShape)
                        .background(if (active) accent else Color.White.copy(alpha = 0.22f)),
                )
            }
        }
    }
}

@Composable
private fun VaultCard(summary: CollectionSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (summary.count > 200) 220.dp else 170.dp)
            .pressable(fx = null, pressedScale = 0.96f, onClick = onClick)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0E0F18)),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(summary.coverWallpaper.thumbnailUrl).crossfade(true).build(),
            contentDescription = summary.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.88f))))
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
        ) {
            Text(
                summary.name,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "%,d wallpapers".format(summary.count),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.6f),
            )
        }
    }
}

@Composable
private fun LoadingState() {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            VoidLogoMark(size = 72.dp, reveal = reveal.value)
            Spacer(Modifier.height(16.dp))
            Text("Loading library", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun EmptyState(isStash: Boolean, padding: PaddingValues) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(padding),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 40.dp)) {
            VoidLogoMark(size = 64.dp, accent = Color.White.copy(alpha = 0.35f))
            Spacer(Modifier.height(18.dp))
            Text(
                if (isStash) "Your Stash is empty" else "Nothing here",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (isStash) "Tap the heart on any wallpaper, or long-press one and choose Save to Stash."
                else "Try a different filter or search term.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = Color.White.copy(alpha = 0.5f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
