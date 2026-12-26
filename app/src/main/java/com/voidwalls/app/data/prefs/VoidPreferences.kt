package com.voidwalls.app.data.prefs

import android.content.Context
import com.voidwalls.app.data.model.ThemeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.util.Base64

@Serializable
data class StashBackupSchema(
    val version: Int = 1,
    val app: String = "void-walls",
    val exportedAt: String,
    val count: Int,
    val stash: List<String>,
)

data class StashImportResult(
    val success: Boolean,
    val importedCount: Int,
    val mergedIds: List<String>,
    val error: String? = null,
)

object StashCodec {
    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun exportJson(ids: List<String>): String {
        val unique = ids.distinct()
        val payload = StashBackupSchema(
            version = 1,
            app = "void-walls",
            exportedAt = Instant.now().toString(),
            count = unique.size,
            stash = unique,
        )
        return prettyJson.encodeToString(payload)
    }

    fun exportBase64(ids: List<String>): String {
        val raw = Json.encodeToString(ids.distinct())
        return Base64.getEncoder().encodeToString(raw.toByteArray(Charsets.UTF_8))
    }

    fun importAndMerge(rawInput: String, existingIds: List<String>): StashImportResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return StashImportResult(false, 0, existingIds, "Stash payload is empty")
        }

        val incoming: List<String> = runCatching {
            if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
                val decoded = runCatching {
                    String(Base64.getDecoder().decode(trimmed), Charsets.UTF_8)
                }.getOrNull()
                if (decoded != null && decoded.trim().startsWith("[")) {
                    parseIdArray(decoded)
                } else {
                    trimmed.split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !it.contains(" ") }
                }
            } else {
                val element = Json.parseToJsonElement(trimmed)
                when (element) {
                    is JsonArray -> element.mapNotNull { it.jsonPrimitive.takeIf { p -> p.isString }?.content }
                    is JsonObject -> {
                        val stashArr = element["stash"]?.jsonArray
                            ?: return StashImportResult(false, 0, existingIds, "Invalid stash JSON format")
                        stashArr.mapNotNull { it.jsonPrimitive.takeIf { p -> p.isString }?.content }
                    }
                    else -> return StashImportResult(false, 0, existingIds, "Unsupported stash format")
                }
            }
        }.getOrElse { err ->
            return StashImportResult(false, 0, existingIds, err.message ?: "Failed to parse stash payload")
        }

        val validIncoming = incoming.filter { it.isNotBlank() }
        if (validIncoming.isEmpty()) {
            return StashImportResult(false, 0, existingIds, "No valid wallpaper IDs found")
        }

        val merged = existingIds.toMutableList()
        val seen = existingIds.toHashSet()
        var added = 0
        for (id in validIncoming) {
            if (seen.add(id)) {
                merged.add(id)
                added++
            }
        }
        return StashImportResult(true, added, merged)
    }

    private fun parseIdArray(rawArray: String): List<String> =
        Json.parseToJsonElement(rawArray).jsonArray
            .mapNotNull { it.jsonPrimitive.takeIf { p -> p.isString }?.content }
}

class VoidPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("voidwalls_prefs", Context.MODE_PRIVATE)

    private val _favorites = MutableStateFlow(loadFavorites())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _themeId = MutableStateFlow(ThemeId.fromKey(prefs.getString(KEY_THEME, null)))
    val themeId: StateFlow<ThemeId> = _themeId.asStateFlow()

    private val _crtEnabled = MutableStateFlow(prefs.getBoolean(KEY_CRT, false))
    val crtEnabled: StateFlow<Boolean> = _crtEnabled.asStateFlow()

    private val _sfxEnabled = MutableStateFlow(prefs.getBoolean(KEY_SFX, true))
    val sfxEnabled: StateFlow<Boolean> = _sfxEnabled.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(prefs.getBoolean(KEY_HAPTICS, true))
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
        _hapticsEnabled.value = enabled
    }

    private val _gridCols = MutableStateFlow(prefs.getInt(KEY_GRID_COLS, 2).coerceIn(1, 3))
    val gridCols: StateFlow<Int> = _gridCols.asStateFlow()

    private val _pomoCycles = MutableStateFlow(prefs.getInt(KEY_POMO_CYCLES, 0))
    val pomoCycles: StateFlow<Int> = _pomoCycles.asStateFlow()

    private val _activeLiveVideoPath = MutableStateFlow(prefs.getString(KEY_LIVE_VIDEO_PATH, null))
    val activeLiveVideoPath: StateFlow<String?> = _activeLiveVideoPath.asStateFlow()

    private fun loadFavorites(): Set<String> {
        val raw = prefs.getString(KEY_FAVORITES, "[]") ?: "[]"
        return runCatching {
            Json.decodeFromString<List<String>>(raw).toSet()
        }.getOrDefault(emptySet())
    }

    private fun saveFavorites(set: Set<String>) {
        prefs.edit().putString(KEY_FAVORITES, Json.encodeToString(set.toList())).apply()
        _favorites.value = set
    }

    fun toggleFavorite(id: String): Boolean {
        val next = _favorites.value.toMutableSet()
        val added = if (next.contains(id)) {
            next.remove(id)
            false
        } else {
            next.add(id)
            true
        }
        saveFavorites(next)
        return added
    }

    fun importStash(rawInput: String): StashImportResult {
        val result = StashCodec.importAndMerge(rawInput, _favorites.value.toList())
        if (result.success) {
            saveFavorites(result.mergedIds.toSet())
        }
        return result
    }

    fun clearFavorites() {
        saveFavorites(emptySet())
    }

    fun exportStashJson(): String = StashCodec.exportJson(_favorites.value.toList())

    fun exportStashBase64(): String = StashCodec.exportBase64(_favorites.value.toList())

    fun setTheme(id: ThemeId) {
        prefs.edit().putString(KEY_THEME, id.storageKey).apply()
        _themeId.value = id
    }

    fun setCrtEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CRT, enabled).apply()
        _crtEnabled.value = enabled
    }

    fun setSfxEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SFX, enabled).apply()
        _sfxEnabled.value = enabled
    }

    fun setGridCols(cols: Int) {
        val clamped = cols.coerceIn(1, 3)
        prefs.edit().putInt(KEY_GRID_COLS, clamped).apply()
        _gridCols.value = clamped
    }

    fun incrementPomoCycles(): Int {
        val next = _pomoCycles.value + 1
        prefs.edit().putInt(KEY_POMO_CYCLES, next).apply()
        _pomoCycles.value = next
        return next
    }

    fun setActiveLiveVideoPath(localPath: String?) {
        prefs.edit().putString(KEY_LIVE_VIDEO_PATH, localPath).apply()
        _activeLiveVideoPath.value = localPath
    }

    companion object {
        private const val KEY_FAVORITES = "voidwalls_favorites"
        private const val KEY_THEME = "void_theme"
        private const val KEY_CRT = "void_crt_enabled"
        private const val KEY_SFX = "void_sfx_enabled"
        private const val KEY_HAPTICS = "void_haptics_enabled"
        private const val KEY_GRID_COLS = "void_grid_cols"
        private const val KEY_POMO_CYCLES = "voidwalls_pomo_cycles"
        private const val KEY_LIVE_VIDEO_PATH = "voidwalls_live_video_path"
    }
}
