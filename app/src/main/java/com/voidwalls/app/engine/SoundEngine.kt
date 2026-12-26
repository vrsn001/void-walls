package com.voidwalls.app.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.voidwalls.app.data.prefs.VoidPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine(private val prefs: VoidPreferences) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    private val switchBuffer by lazy { buildSwitchThock() }
    private val commandBuffer by lazy { buildChime(880f, 1320f, 110) }
    private val stashSaveBuffer by lazy { buildChime(660f, 990f, 95) }
    private val stashRemoveBuffer by lazy { buildChime(520f, 340f, 90) }
    private val shuffleBuffer by lazy { buildChime(740f, 1180f, 80) }
    private val downloadBuffer by lazy { buildChime(587f, 1175f, 140) }

    fun playSwitch() = playIfEnabled(switchBuffer)
    fun playCommand() = playIfEnabled(commandBuffer)
    fun playStash(saved: Boolean) = playIfEnabled(if (saved) stashSaveBuffer else stashRemoveBuffer)
    fun playShuffle() = playIfEnabled(shuffleBuffer)
    fun playDownload() = playIfEnabled(downloadBuffer)

    private fun playIfEnabled(pcm: ShortArray) {
        if (!prefs.sfxEnabled.value) return
        scope.launch {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay((pcm.size * 1000L / sampleRate) + 40L)
                track.stop()
                track.release()
            }
        }
    }

    private fun buildSwitchThock(): ShortArray {
        val count = (sampleRate * 0.045f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 95f)
            val thump = sin(2.0 * PI * (190.0 - t * 900.0) * t)
            val click = if (i < count / 5) (Random.nextFloat() * 2f - 1f) * 0.35f else 0f
            val sample = (thump * 0.65 + click) * env * 0.45
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildChime(startHz: Float, endHz: Float, durationMs: Int): ShortArray {
        val count = (sampleRate * (durationMs / 1000f)).toInt()
        val out = ShortArray(count)
        val half = count / 2
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val freq = if (i < half) startHz else endHz
            val env = exp(-t * 24f)
            val wave = sin(2.0 * PI * freq * t) * 0.6 + sin(4.0 * PI * freq * t) * 0.2
            out[i] = ((wave * env * 0.35).coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
