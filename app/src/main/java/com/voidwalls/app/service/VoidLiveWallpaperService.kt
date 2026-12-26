package com.voidwalls.app.service

import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.voidwalls.app.data.prefs.VoidPreferences
import java.io.File

class VoidLiveWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = VideoWallpaperEngine()

    inner class VideoWallpaperEngine : Engine() {
        private var player: ExoPlayer? = null

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            val videoPath = VoidPreferences(applicationContext).activeLiveVideoPath.value
            val file = videoPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L } ?: return

            val exo = ExoPlayer.Builder(applicationContext).build().apply {
                repeatMode = Player.REPEAT_MODE_ALL
                volume = 0f
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                setVideoSurfaceHolder(holder)
                setMediaItem(MediaItem.fromUri(file.toURI().toString()))
                prepare()
                playWhenReady = true
            }
            player = exo
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            player?.playWhenReady = visible
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            player?.release()
            player = null
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            player?.release()
            player = null
            super.onDestroy()
        }
    }
}
