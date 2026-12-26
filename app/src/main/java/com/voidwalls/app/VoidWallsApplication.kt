package com.voidwalls.app

import android.app.Application
import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.voidwalls.app.data.prefs.VoidPreferences
import com.voidwalls.app.data.repo.WallpaperRepository
import com.voidwalls.app.engine.RadioPlayerManager
import com.voidwalls.app.engine.Feedback
import com.voidwalls.app.engine.HapticEngine
import com.voidwalls.app.engine.SoundEngine
import com.voidwalls.app.engine.WallpaperApplier
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import java.util.concurrent.TimeUnit

class VoidWallsApplication : Application(), SingletonImageLoader.Factory {
    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val preferences: VoidPreferences by lazy { VoidPreferences(this) }
    val repository: WallpaperRepository by lazy { WallpaperRepository(this, okHttpClient) }
    val soundEngine: SoundEngine by lazy { SoundEngine(this, preferences) }
    val hapticEngine: HapticEngine by lazy { HapticEngine(this, preferences) }
    val feedback: Feedback by lazy { Feedback(soundEngine, hapticEngine) }
    val wallpaperApplier: WallpaperApplier by lazy { WallpaperApplier(this, preferences, okHttpClient) }
    val radioManager: RadioPlayerManager by lazy { RadioPlayerManager(this, preferences, soundEngine) }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { okHttpClient }))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_webp_cache").toOkioPath())
                    .maxSizeBytes(250L * 1024L * 1024L)
                    .build()
            }
            .crossfade(160)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        // Warm the sound pool so the very first tap already has its sample loaded.
        soundEngine
    }
}
