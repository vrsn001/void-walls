package com.voidwalls.app.data.repo

import android.content.Context
import com.voidwalls.app.data.model.Wallpaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

class WallpaperRepository(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val cacheFile: File
        get() = File(context.filesDir, "wallpapers_cache.json")

    suspend fun loadInitialCatalog(): List<Wallpaper> = withContext(Dispatchers.IO) {
        val raw = when {
            cacheFile.exists() && cacheFile.length() > 1024 -> cacheFile.readText()
            else -> context.assets.open("wallpapers.json").bufferedReader().use { it.readText() }
        }
        parseCatalog(raw)
    }

    suspend fun syncRemoteCatalog(): Result<List<Wallpaper>> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(REMOTE_CATALOG_URL)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "HTTP ${response.code}" }
                val body = response.body?.string()?.takeIf { it.isNotBlank() }
                    ?: error("Empty remote catalog")
                val parsed = parseCatalog(body)
                check(parsed.isNotEmpty()) { "Parsed empty catalog" }
                cacheFile.writeText(body)
                parsed
            }
        }
    }

    fun parseCatalog(rawJson: String): List<Wallpaper> =
        json.decodeFromString<List<Wallpaper>>(rawJson)

    companion object {
        const val REMOTE_CATALOG_URL =
            "https://raw.githubusercontent.com/vrsn001/void-walls/main/app/src/data/wallpapers.json"
    }
}
