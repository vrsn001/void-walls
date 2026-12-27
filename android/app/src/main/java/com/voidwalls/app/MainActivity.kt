package com.voidwalls.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voidwalls.app.engine.Fx
import com.voidwalls.app.ui.components.ColorwaySheet
import com.voidwalls.app.ui.components.CommandPaletteSheet
import com.voidwalls.app.ui.components.ControlCenterSheet
import com.voidwalls.app.ui.components.LocalFeedback
import com.voidwalls.app.ui.components.CreditsSheet
import com.voidwalls.app.ui.components.CrtOverlay
import com.voidwalls.app.ui.components.LightboxSheet
import com.voidwalls.app.ui.components.PhoneConverterSheet
import com.voidwalls.app.ui.components.RadioPomodoroSheet
import com.voidwalls.app.ui.components.RiceForgeSheet
import com.voidwalls.app.ui.components.StashSyncSheet
import com.voidwalls.app.ui.components.StudioCrusherSheet
import com.voidwalls.app.ui.components.VoidToastBanner
import com.voidwalls.app.ui.screens.MainScreen
import com.voidwalls.app.ui.theme.VoidWallsTheme
import com.voidwalls.app.ui.viewmodel.ActiveModal
import com.voidwalls.app.ui.viewmodel.VoidViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            val vm: VoidViewModel = viewModel()
            val themeId by vm.themeId.collectAsStateWithLifecycle()
            val crtEnabled by vm.crtEnabled.collectAsStateWithLifecycle()
            val sfxEnabled by vm.sfxEnabled.collectAsStateWithLifecycle()
            val hapticsEnabled by vm.hapticsEnabled.collectAsStateWithLifecycle()
            val gridCols by vm.gridCols.collectAsStateWithLifecycle()
            val favorites by vm.favorites.collectAsStateWithLifecycle()
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            val wallpapers by vm.filteredWallpapers.collectAsStateWithLifecycle()
            val featuredWallpapers by vm.featuredWallpapers.collectAsStateWithLifecycle()
            val allCatalog by vm.catalog.collectAsStateWithLifecycle()
            val collections by vm.collections.collectAsStateWithLifecycle()
            val radioState by vm.radio.radioState.collectAsStateWithLifecycle()
            val pomoState by vm.radio.pomoState.collectAsStateWithLifecycle()
            val toastNotice by vm.toast.collectAsStateWithLifecycle()

            VoidWallsTheme(themeId = themeId) {
              val feedback = remember(vm) { { fx: Fx -> vm.feedback(fx) } }
              CompositionLocalProvider(LocalFeedback provides feedback) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MainScreen(
                        uiState = uiState,
                        wallpapers = wallpapers,
                        featuredWallpapers = featuredWallpapers,
                        collections = collections,
                        favorites = favorites,
                        gridCols = gridCols,
                        radioState = radioState,
                        pomoState = pomoState,
                        onSelectTab = vm::selectTab,
                        onSelectCollection = vm::selectCollection,
                        onSelectQuickTag = vm::selectQuickTag,
                        onQueryChange = vm::setQuery,
                        onOpenWallpaper = vm::openLightbox,
                        onToggleFavorite = vm::toggleFavorite,
                        onRandom = vm::openRandom,
                        onOpenModal = vm::openModal,
                    )

                    AnimatedVisibility(
                        visible = uiState.lightboxWallpaper != null,
                        enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.9f, animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f)),
                        exit = fadeOut(tween(180)) +
                            scaleOut(targetScale = 0.92f, animationSpec = tween(200, easing = FastOutSlowInEasing)),
                    ) {
                        uiState.lightboxWallpaper?.let { activeWallpaper ->
                            LightboxSheet(
                                wallpapers = wallpapers,
                                activeWallpaper = activeWallpaper,
                                favorites = favorites,
                                isBusy = uiState.isBusyAction,
                                transferProgress = uiState.transferProgress,
                                onWallpaperChanged = vm::setLightboxWallpaper,
                                onClose = vm::closeLightbox,
                                onToggleFavorite = vm::toggleFavorite,
                                onApplyStatic = { w, target -> vm.applyStaticWallpaper(w, target) },
                                onApplyLiveVideo = { w -> vm.applyLiveVideoWallpaper(w) },
                                onDownload = { w, format, preset -> vm.downloadWallpaper(w, format, preset) },
                                onShare = { w ->
                                    vm.shareWallpaper(w) { uri ->
                                        val mime = if (w.isVideo) "video/mp4" else "image/*"
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = mime
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        startActivity(Intent.createChooser(shareIntent, "Share ${w.title}"))
                                    }
                                },
                                onOpenCrusher = { vm.openModal(ActiveModal.STUDIO_CRUSHER) },
                                onOpenRiceForge = { vm.openModal(ActiveModal.RICE_FORGE) },
                                onOpenPhoneConverter = { vm.openModal(ActiveModal.PHONE_CONVERTER) },
                                onTagClick = { tag ->
                                    vm.closeLightbox()
                                    vm.selectQuickTag(tag)
                                },
                            )
                        }
                    }

                    // Modals close before the lightbox; both close before the app does.
                    BackHandler(enabled = uiState.activeModal != ActiveModal.NONE) { vm.closeModal() }

                    AnimatedContent(
                        targetState = uiState.activeModal,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically(spring(dampingRatio = 0.86f, stiffness = 420f)) { it / 4 }) togetherWith
                                (fadeOut(tween(140)) + slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 5 })
                        },
                        label = "modalTransition",
                    ) { modal ->
                        when (modal) {
                            ActiveModal.CONTROL_CENTER -> ControlCenterSheet(
                                totalCount = allCatalog.size,
                                favoritesCount = favorites.size,
                                sfxEnabled = sfxEnabled,
                                hapticsEnabled = hapticsEnabled,
                                crtEnabled = crtEnabled,
                                gridCols = gridCols,
                                radioLive = radioState.isLive,
                                onToggleSfx = vm::toggleSfx,
                                onToggleHaptics = vm::toggleHaptics,
                                onToggleCrt = vm::toggleCrt,
                                onCycleCols = vm::cycleGridCols,
                                onOpen = vm::openModal,
                                onClose = vm::closeModal,
                            )

                            ActiveModal.COMMAND_PALETTE -> CommandPaletteSheet(
                                wallpapers = allCatalog,
                                collections = collections,
                                onClose = vm::closeModal,
                                onSelectTab = {
                                    vm.selectTab(it)
                                    vm.closeModal()
                                },
                                onSelectCollection = {
                                    vm.selectCollection(it)
                                    vm.closeModal()
                                },
                                onSelectTheme = {
                                    vm.setTheme(it)
                                    vm.closeModal()
                                },
                                onOpenThemes = { vm.openModal(ActiveModal.COLORWAY) },
                                onRandom = {
                                    vm.closeModal()
                                    vm.openRandom()
                                },
                                onReset = {
                                    vm.resetFilters()
                                    vm.closeModal()
                                },
                                onPreviewWallpaper = {
                                    vm.closeModal()
                                    vm.openLightbox(it)
                                },
                            )

                            ActiveModal.RADIO_POMODORO -> RadioPomodoroSheet(
                                radioManager = vm.radio,
                                radioState = radioState,
                                pomoState = pomoState,
                                onClose = vm::closeModal,
                                onStatus = vm::setStatus,
                            )

                            ActiveModal.COLORWAY -> ColorwaySheet(
                                activeTheme = themeId,
                                crtEnabled = crtEnabled,
                                sfxEnabled = sfxEnabled,
                                onSelectTheme = vm::setTheme,
                                onToggleCrt = vm::toggleCrt,
                                onToggleSfx = vm::toggleSfx,
                                onClose = vm::closeModal,
                            )

                            ActiveModal.STASH_SYNC -> StashSyncSheet(
                                favoritesCount = favorites.size,
                                onExportJson = vm.prefs::exportStashJson,
                                onExportBase64 = vm.prefs::exportStashBase64,
                                onImport = { payload ->
                                    val res = vm.prefs.importStash(payload)
                                    if (res.success) {
                                        vm.sound.playCommand()
                                        vm.setStatus("STASH IMPORTED // +${res.importedCount} (${res.mergedIds.size} TOTAL)")
                                    }
                                    res
                                },
                                onClear = {
                                    vm.prefs.clearFavorites()
                                    vm.setStatus("STASH PURGED")
                                },
                                onClose = vm::closeModal,
                            )

                            ActiveModal.CREDITS -> CreditsSheet(
                                wallpapers = allCatalog,
                                onClose = vm::closeModal,
                            )

                            ActiveModal.STUDIO_CRUSHER -> uiState.lightboxWallpaper?.let { activeWallpaper ->
                                StudioCrusherSheet(
                                    wallpaper = activeWallpaper,
                                    applier = vm.applier,
                                    isBusy = uiState.isBusyAction,
                                    transferProgress = uiState.transferProgress,
                                    onApply = { bmp, target -> vm.applyCrushedBitmap(bmp, activeWallpaper.title, target) },
                                    onSave = { bmp -> vm.saveCrushedBitmap(bmp, activeWallpaper.title) },
                                    onClose = vm::closeModal,
                                )
                            }

                            ActiveModal.RICE_FORGE -> uiState.lightboxWallpaper?.let { activeWallpaper ->
                                RiceForgeSheet(
                                    wallpaper = activeWallpaper,
                                    applier = vm.applier,
                                    onStatus = vm::setStatus,
                                    onClose = vm::closeModal,
                                )
                            }

                            ActiveModal.PHONE_CONVERTER -> uiState.lightboxWallpaper?.let { activeWallpaper ->
                                PhoneConverterSheet(
                                    wallpaper = activeWallpaper,
                                    applier = vm.applier,
                                    isBusy = uiState.isBusyAction,
                                    transferProgress = uiState.transferProgress,
                                    onApply = { bmp, target -> vm.applyConvertedBitmap(bmp, activeWallpaper.title, target) },
                                    onSave = { bmp -> vm.saveConvertedBitmap(bmp, activeWallpaper.title) },
                                    onClose = vm::closeModal,
                                )
                            }

                            ActiveModal.NONE -> Unit
                        }
                    }

                    VoidToastBanner(
                        notice = toastNotice,
                        onDismiss = vm::dismissToast,
                    )

                    CrtOverlay(enabled = crtEnabled)
                }
              }
            }
        }
    }
}
