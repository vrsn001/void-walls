package com.voidwalls.app.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.voidwalls.app.VoidWallsApplication
import com.voidwalls.app.data.model.ThemeId
import com.voidwalls.app.data.model.Wallpaper
import com.voidwalls.app.engine.Fx
import com.voidwalls.app.engine.OutputFormat
import com.voidwalls.app.engine.SizePreset
import com.voidwalls.app.engine.TransferProgressState
import com.voidwalls.app.engine.WallpaperTarget
import com.voidwalls.app.ui.components.VoidToastNotice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class MainTab(val id: String, val label: String, val shortLabel: String) {
    STATIC_4K("all", "Explore", "4K UHD"),
    LIVE_60FPS("live", "Live", "60FPS"),
    MOBILE_9_16("mobile", "Phone", "AMOLED"),
    THE_VAULTS("vaults", "Vaults", "ARCHIVES"),
    THE_STASH("saved", "Stash", "SAVED"),
}

data class CollectionSummary(
    val name: String,
    val count: Int,
    val coverWallpaper: Wallpaper,
)

enum class ActiveModal {
    NONE,
    CONTROL_CENTER,
    COMMAND_PALETTE,
    RADIO_POMODORO,
    COLORWAY,
    STASH_SYNC,
    CREDITS,
    STUDIO_CRUSHER,
    RICE_FORGE,
    PHONE_CONVERTER,
}

data class VoidUiState(
    val isLoading: Boolean = true,
    val statusMsg: String = "BOOTING VAULTS",
    val mainTab: MainTab = MainTab.STATIC_4K,
    val selectedCollection: String? = null,
    val quickTag: String? = null,
    val query: String = "",
    val lightboxWallpaper: Wallpaper? = null,
    val activeModal: ActiveModal = ActiveModal.NONE,
    val isBusyAction: Boolean = false,
    val transferProgress: TransferProgressState? = null,
)

@OptIn(FlowPreview::class)
class VoidViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as VoidWallsApplication
    val prefs = app.preferences
    val sound = app.soundEngine
    val feedback = app.feedback
    val radio = app.radioManager
    val applier = app.wallpaperApplier

    private val _catalog = MutableStateFlow<List<Wallpaper>>(emptyList())
    val catalog: StateFlow<List<Wallpaper>> = _catalog.asStateFlow()

    private val _uiState = MutableStateFlow(VoidUiState())
    val uiState: StateFlow<VoidUiState> = _uiState.asStateFlow()

    private val _debouncedQuery = MutableStateFlow("")
    private var toastJob: Job? = null

    private val _toast = MutableStateFlow<VoidToastNotice?>(null)
    val toast: StateFlow<VoidToastNotice?> = _toast.asStateFlow()

    val favorites = prefs.favorites
    val themeId = prefs.themeId
    val crtEnabled = prefs.crtEnabled
    val sfxEnabled = prefs.sfxEnabled
    val hapticsEnabled = prefs.hapticsEnabled
    val gridCols = prefs.gridCols

    val featuredWallpapers: StateFlow<List<Wallpaper>> = _catalog.map { all ->
        if (all.isEmpty()) return@map emptyList()
        val preferredCats = listOf("cyberpunk", "anime", "space", "cars", "japanese", "minimal")
        val picks = preferredCats.mapNotNull { cat ->
            all.firstOrNull { !it.isAnimated && it.category.equals(cat, ignoreCase = true) && (it.width ?: 0) >= 2560 }
                ?: all.firstOrNull { !it.isAnimated && it.category.equals(cat, ignoreCase = true) }
        }
        if (picks.size >= 4) picks else all.filter { !it.isAnimated && (it.width ?: 0) >= 3840 }.take(6)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredWallpapers: StateFlow<List<Wallpaper>> = combine(
        _catalog,
        _uiState.map { Triple(it.mainTab, it.selectedCollection, it.quickTag) },
        _debouncedQuery.debounce(110),
        favorites,
    ) { all, (mainTab, selectedCollection, quickTag), debouncedQ, favs ->
        val tabFiltered = when (mainTab) {
            MainTab.LIVE_60FPS -> all.filter { it.isAnimated }
            MainTab.MOBILE_9_16 -> all.filter { it.isVertical }
            MainTab.THE_STASH -> all.filter { favs.contains(it.id) }
            MainTab.STATIC_4K, MainTab.THE_VAULTS -> all.filter { !it.isAnimated }
        }
        val colFiltered = if (selectedCollection != null) {
            tabFiltered.filter { it.categoryLabel == selectedCollection }
        } else {
            tabFiltered
        }
        val tagFiltered = when (val tag = quickTag?.lowercase()) {
            null -> colFiltered
            "4k" -> colFiltered.filter { (it.width ?: 0) >= 3800 || it.resolutionBadge == "4K UHD" }
            "amoled" -> colFiltered.filter {
                it.category.contains("purple", true) ||
                    it.category.contains("vertical", true) ||
                    it.category.contains("monochrome", true) ||
                    it.tags.any { t -> t.equals("amoled", true) }
            }
            else -> colFiltered.filter { w ->
                w.category.equals(tag, ignoreCase = true) ||
                    w.categoryLabel.lowercase().contains(tag) ||
                    w.tags.any { it.equals(tag, ignoreCase = true) }
            }
        }
        val q = debouncedQ.trim().lowercase()
        val finalList = if (q.isEmpty()) {
            tagFiltered
        } else {
            tagFiltered.filter { w ->
                w.title.lowercase().contains(q) ||
                    w.category.lowercase().contains(q) ||
                    w.categoryLabel.lowercase().contains(q) ||
                    w.format.lowercase().contains(q) ||
                    w.tags.any { it.lowercase().contains(q) }
            }
        }
        if (mainTab == MainTab.STATIC_4K && selectedCollection == null && quickTag == null && q.isEmpty()) {
            val priorityCats = setOf("cyberpunk", "anime", "japanese", "cars", "space", "awesome", "minimal")
            val top = finalList.filter { priorityCats.contains(it.category.lowercase()) && (it.width ?: 0) >= 2560 }
            val rest = finalList.filterNot { priorityCats.contains(it.category.lowercase()) && (it.width ?: 0) >= 2560 }
            top + rest
        } else {
            finalList
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val collections: StateFlow<List<CollectionSummary>> = combine(
        _catalog,
        _uiState.map { it.mainTab },
        favorites,
    ) { all, mainTab, favs ->
        val source = when (mainTab) {
            MainTab.LIVE_60FPS -> all.filter { it.isAnimated }
            MainTab.MOBILE_9_16 -> all.filter { it.isVertical }
            MainTab.THE_STASH -> all.filter { favs.contains(it.id) }
            else -> all.filter { !it.isAnimated }
        }
        val grouped = source.groupBy { it.categoryLabel }
        val ordered = COLLECTION_ORDER.filter { grouped.containsKey(it) }
        val rest = grouped.keys.filter { !COLLECTION_ORDER.contains(it) }
            .sortedByDescending { grouped[it]?.size ?: 0 }
        (ordered + rest).mapNotNull { label ->
            val items = grouped[label] ?: return@mapNotNull null
            CollectionSummary(label, items.size, items.first())
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadCatalog()
    }

    private fun loadCatalog() {
        viewModelScope.launch {
            runCatching {
                val initial = app.repository.loadInitialCatalog()
                _catalog.value = initial
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMsg = "ONLINE // ${"%,d".format(initial.size)} ASSETS",
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoading = false, statusMsg = "LOAD ERR: ${err.message}")
                }
            }

            app.repository.syncRemoteCatalog().onSuccess { remote ->
                if (remote.size != _catalog.value.size) {
                    _catalog.value = remote
                    setStatus("Library updated · ${"%,d".format(remote.size)} wallpapers")
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        feedback(Fx.SWITCH)
        _uiState.update {
            it.copy(
                mainTab = tab,
                selectedCollection = null,
                quickTag = null,
                statusMsg = "VIEW // ${tab.label}",
            )
        }
    }

    fun selectCollection(label: String?) {
        feedback(Fx.TAP)
        _uiState.update {
            it.copy(
                mainTab = if (it.mainTab == MainTab.THE_VAULTS && label != null) MainTab.STATIC_4K else it.mainTab,
                selectedCollection = label,
                quickTag = null,
                statusMsg = label?.let { c -> "VAULT // ${c.uppercase()}" } ?: "ALL VAULTS",
            )
        }
    }

    fun selectQuickTag(tag: String?) {
        feedback(Fx.TAP)
        _uiState.update {
            val next = if (it.quickTag == tag) null else tag
            it.copy(
                quickTag = next,
                statusMsg = next?.let { t -> "FILTER // ${t.uppercase()}" } ?: "ONLINE // ${"%,d".format(_catalog.value.size)} ASSETS",
            )
        }
    }

    fun setQuery(q: String) {
        _debouncedQuery.value = q
        _uiState.update { it.copy(query = q) }
    }

    fun resetFilters() {
        feedback(Fx.SWITCH)
        _debouncedQuery.value = ""
        _uiState.update {
            it.copy(
                mainTab = MainTab.STATIC_4K,
                selectedCollection = null,
                quickTag = null,
                query = "",
                statusMsg = "ONLINE // ${"%,d".format(_catalog.value.size)} ASSETS",
            )
        }
    }

    fun openLightbox(w: Wallpaper) {
        feedback(Fx.OPEN)
        _uiState.update { it.copy(lightboxWallpaper = w) }
    }

    fun setLightboxWallpaper(w: Wallpaper) {
        _uiState.update { it.copy(lightboxWallpaper = w) }
    }

    fun closeLightbox() {
        feedback(Fx.CLOSE)
        _uiState.update { it.copy(lightboxWallpaper = null, activeModal = ActiveModal.NONE) }
    }

    fun openRandom() {
        val list = filteredWallpapers.value.ifEmpty { _catalog.value }
        if (list.isEmpty()) return
        feedback(Fx.SHUFFLE)
        val picked = list[Random.nextInt(list.size)]
        _uiState.update {
            it.copy(
                lightboxWallpaper = picked,
                statusMsg = "SHUFFLE // ${picked.title.uppercase()}",
            )
        }
    }

    fun toggleFavorite(w: Wallpaper) {
        val saved = prefs.toggleFavorite(w.id)
        feedback(if (saved) Fx.STASH else Fx.UNSTASH)
        _uiState.update { it.copy(statusMsg = if (saved) "Saved to Stash" else "Removed from Stash") }
    }

    fun openModal(modal: ActiveModal) {
        feedback(Fx.OPEN)
        _uiState.update { it.copy(activeModal = modal) }
    }

    fun closeModal() {
        feedback(Fx.CLOSE)
        _uiState.update { it.copy(activeModal = ActiveModal.NONE) }
    }

    fun setTheme(id: ThemeId) {
        feedback(Fx.COMMAND)
        prefs.setTheme(id)
    }

    fun toggleCrt() {
        val next = !crtEnabled.value
        prefs.setCrtEnabled(next)
        feedback(if (next) Fx.TOGGLE_ON else Fx.TOGGLE_OFF)
    }

    fun toggleSfx() {
        val next = !sfxEnabled.value
        prefs.setSfxEnabled(next)
        feedback(if (next) Fx.TOGGLE_ON else Fx.TOGGLE_OFF)
    }

    fun toggleHaptics() {
        val next = !hapticsEnabled.value
        prefs.setHapticsEnabled(next)
        feedback(if (next) Fx.TOGGLE_ON else Fx.TOGGLE_OFF)
    }

    fun cycleGridCols() {
        feedback(Fx.TAP)
        val next = when (gridCols.value) {
            1 -> 2
            2 -> 3
            else -> 1
        }
        prefs.setGridCols(next)
    }

    fun applyStaticWallpaper(w: Wallpaper, target: WallpaperTarget) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusyAction = true,
                    transferProgress = TransferProgressState("FETCHING IMAGE"),
                )
            }
            val result = runCatching {
                val bmp = applier.fetchBitmap(w) { p ->
                    _uiState.update { it.copy(transferProgress = p) }
                }
                _uiState.update {
                    it.copy(
                        transferProgress = TransferProgressState(
                            "SETTING ${target.label}",
                            percent = 1f,
                        ),
                    )
                }
                applier.applyStaticWallpaper(bmp, target).getOrThrow()
                bmp.recycle()
            }
            _uiState.update { it.copy(isBusyAction = false, transferProgress = null) }
            if (result.isSuccess) {
                feedback(Fx.SUCCESS)
                setStatus("Wallpaper set · ${target.label.lowercase().replaceFirstChar { it.uppercase() }}")
            } else {
                setStatus("Couldn't set wallpaper", isError = true)
            }
        }
    }

    fun applyCrushedBitmap(bitmap: Bitmap, title: String, target: WallpaperTarget) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusyAction = true,
                    transferProgress = TransferProgressState("APPLYING AMOLED WALLPAPER", percent = 1f),
                )
            }
            val res = applier.applyStaticWallpaper(bitmap, target)
            _uiState.update { it.copy(isBusyAction = false, transferProgress = null) }
            if (res.isSuccess) {
                feedback(Fx.SUCCESS)
                setStatus("AMOLED wallpaper set")
            } else {
                setStatus("Couldn't set wallpaper", isError = true)
            }
        }
    }

    fun saveCrushedBitmap(bitmap: Bitmap, title: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusyAction = true,
                    transferProgress = TransferProgressState("SAVING CRUSHED PNG", percent = 1f),
                )
            }
            val res = applier.saveBitmapToGallery(bitmap, "${title}_AMOLED", OutputFormat.PNG, SizePreset.ORIGINAL)
            _uiState.update { it.copy(isBusyAction = false, transferProgress = null) }
            res.fold(
                onSuccess = { _ ->
                    feedback(Fx.SUCCESS)
                    setStatus("Saved to gallery")
                },
                onFailure = { _ -> setStatus("Couldn't save image", isError = true) },
            )
        }
    }

    fun applyConvertedBitmap(bitmap: Bitmap, title: String, target: WallpaperTarget) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusyAction = true,
                    transferProgress = TransferProgressState("SETTING PHONE WALLPAPER", percent = 1f),
                )
            }
            val res = applier.applyStaticWallpaper(bitmap, target)
            _uiState.update { it.copy(isBusyAction = false, transferProgress = null) }
            if (res.isSuccess) {
                feedback(Fx.SUCCESS)
                setStatus("Phone wallpaper set")
            } else {
                setStatus("Couldn't set wallpaper", isError = true)
            }
        }
    }

    fun saveConvertedBitmap(bitmap: Bitmap, title: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusyAction = true,
                    transferProgress = TransferProgressState("EXPORTING 9:16 PNG", percent = 1f),
                )
            }
            val res = applier.saveBitmapToGallery(bitmap, "${title}_PHONE_9x16", OutputFormat.PNG, SizePreset.ORIGINAL)
            _uiState.update { it.copy(isBusyAction = false, transferProgress = null) }
            res.fold(
                onSuccess = { _ ->
                    feedback(Fx.SUCCESS)
                    setStatus("Saved 9:16 to gallery")
                },
                onFailure = { _ -> setStatus("Couldn't save image", isError = true) },
            )
        }
    }

    fun downloadWallpaper(w: Wallpaper, format: OutputFormat, preset: SizePreset) {
        viewModelScope.launch {
            feedback(Fx.COMMAND)
            _uiState.update {
                it.copy(
                    isBusyAction = true,
                    transferProgress = TransferProgressState("DOWNLOADING"),
                )
            }
            val res = applier.saveWallpaperToGallery(w, format, preset) { p ->
                _uiState.update { it.copy(transferProgress = p) }
            }
            _uiState.update { it.copy(isBusyAction = false, transferProgress = null) }
            res.fold(
                onSuccess = { _ ->
                    feedback(Fx.SUCCESS)
                    setStatus("Saved to gallery")
                },
                onFailure = { _ -> setStatus("Couldn't save · check your connection", isError = true) },
            )
        }
    }

    fun shareWallpaper(w: Wallpaper, onUriReady: (Uri) -> Unit) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusyAction = true,
                    transferProgress = TransferProgressState("PREPARING SHARE"),
                )
            }
            val res = applier.prepareShareUri(w) { p ->
                _uiState.update { it.copy(transferProgress = p) }
            }
            _uiState.update { it.copy(isBusyAction = false, transferProgress = null) }
            res.fold(
                onSuccess = { uri -> onUriReady(uri) },
                onFailure = { _ -> setStatus("Couldn't prepare share", isError = true) },
            )
        }
    }

    fun applyLiveVideoWallpaper(w: Wallpaper) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusyAction = true,
                    transferProgress = TransferProgressState("DOWNLOADING VIDEO LOOP"),
                )
            }
            val res = applier.stageLiveVideoAndLaunchChooser(w) { p ->
                _uiState.update { it.copy(transferProgress = p) }
            }
            _uiState.update { it.copy(isBusyAction = false, transferProgress = null) }
            if (res.isSuccess) {
                setStatus("Tap \"Set wallpaper\" to finish")
            } else {
                setStatus("Couldn't start live wallpaper", isError = true)
            }
        }
    }

    fun setStatus(msg: String, isError: Boolean = false) {
        if (isError) feedback(Fx.ERROR)
        _uiState.update { it.copy(statusMsg = msg) }
        toastJob?.cancel()
        _toast.value = VoidToastNotice(System.currentTimeMillis(), msg, isError)
        toastJob = viewModelScope.launch {
            delay(2400L)
            _toast.value = null
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _toast.value = null
    }

    override fun onCleared() {
        radio.release()
        super.onCleared()
    }

    companion object {
        private val COLLECTION_ORDER = listOf(
            "Awesome Curated Web Gallery",
            "Minimalist Collection",
            "Others",
            "Anime",
            "Linux Desktop Workstations",
            "Nord",
            "Flowers",
            "Unsorted",
            "Gruvbox",
        )
    }
}
