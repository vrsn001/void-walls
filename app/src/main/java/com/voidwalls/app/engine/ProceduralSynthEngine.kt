package com.voidwalls.app.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class ProceduralSynthEngine(
    private val onSpectrumUpdate: (FloatArray) -> Unit,
) {
    @Volatile
    private var running = false
    private var workerThread: Thread? = null

    @Volatile
    var synthActive: Boolean = false

    @Volatile
    var stationId: String = "cyber_drone"

    @Volatile
    var masterVolume: Float = 0.55f

    @Volatile
    var rainVolume: Float = 0f

    @Volatile
    var vinylVolume: Float = 0f

    private val sampleRate = 22050

    fun updateSettings(
        synthActive: Boolean,
        stationId: String,
        masterVolume: Float,
        rainVolume: Float,
        vinylVolume: Float,
    ) {
        this.synthActive = synthActive
        this.stationId = stationId
        this.masterVolume = masterVolume.coerceIn(0f, 1f)
        this.rainVolume = rainVolume.coerceIn(0f, 1f)
        this.vinylVolume = vinylVolume.coerceIn(0f, 1f)

        val needsThread = synthActive || this.rainVolume > 0.01f || this.vinylVolume > 0.01f
        if (needsThread && !running) {
            startLoop()
        } else if (!needsThread && running) {
            stopLoop()
        }
    }

    fun stopAll() {
        synthActive = false
        rainVolume = 0f
        vinylVolume = 0f
        stopLoop()
    }

    private fun startLoop() {
        if (running) return
        running = true
        workerThread = thread(start = true, name = "VoidProceduralSynth") {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)
            val chunkSamples = 1024
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val pcm = ShortArray(chunkSamples)
            val spectrum = FloatArray(24)
            var sampleIndex = 0L
            var rainLp = 0f
            var vinylState = 0f

            runCatching { track.play() }

            while (running) {
                val vol = masterVolume
                val playSynth = synthActive
                val rain = rainVolume
                val vinyl = vinylVolume
                val mode = stationId

                for (i in 0 until chunkSamples) {
                    val t = sampleIndex.toDouble() / sampleRate
                    sampleIndex++
                    var sig = 0.0

                    if (playSynth) {
                        sig += synthesizeStation(mode, t) * vol * 0.42
                    }
                    if (rain > 0.01f) {
                        val white = Random.nextFloat() * 2f - 1f
                        rainLp = rainLp * 0.92f + white * 0.08f
                        sig += rainLp * rain * 0.55
                    }
                    if (vinyl > 0.01f) {
                        val pop = if (Random.nextFloat() < 0.0025f) (Random.nextFloat() * 2f - 1f) * 0.85f else 0f
                        vinylState = vinylState * 0.75f + (Random.nextFloat() * 2f - 1f) * 0.03f + pop
                        sig += vinylState * vinyl * 0.45
                    }

                    pcm[i] = (sig.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                }

                runCatching { track.write(pcm, 0, chunkSamples) }

                for (b in spectrum.indices) {
                    val sliceStart = (b * chunkSamples) / spectrum.size
                    val sliceEnd = ((b + 1) * chunkSamples) / spectrum.size
                    var peak = 0f
                    for (k in sliceStart until sliceEnd) {
                        val amp = abs(pcm[k].toFloat()) / Short.MAX_VALUE
                        if (amp > peak) peak = amp
                    }
                    spectrum[b] = (spectrum[b] * 0.55f + peak * 0.95f).coerceIn(0.04f, 1f)
                }
                onSpectrumUpdate(spectrum.copyOf())
            }

            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    private fun stopLoop() {
        running = false
        workerThread?.join(300)
        workerThread = null
        onSpectrumUpdate(FloatArray(24) { 0.05f })
    }

    private fun synthesizeStation(mode: String, t: Double): Double {
        return when (mode) {
            "cyber_drone" -> {
                val lfo = 0.65 + 0.35 * sin(2.0 * PI * 0.11 * t)
                (sin(2.0 * PI * 73.42 * t) * 0.45 +
                    sin(2.0 * PI * 110.0 * t) * 0.3 +
                    sin(2.0 * PI * 146.83 * t) * 0.25 +
                    sin(2.0 * PI * 174.61 * t) * 0.15) * lfo
            }
            "lofi_tape" -> {
                val flutter = 1.0 + 0.004 * sin(2.0 * PI * 0.7 * t)
                val bar = ((t / 2.0).toInt() % 2)
                val root = if (bar == 0) 174.61 else 164.81
                val beat = (t % 1.0)
                val env = kotlin.math.exp(-beat * 2.2)
                (sin(2.0 * PI * root * flutter * t) * 0.5 +
                    sin(2.0 * PI * root * 1.25 * flutter * t) * 0.3 +
                    sin(2.0 * PI * root * 1.5 * flutter * t) * 0.2) * env
            }
            "anime_dream" -> {
                val notes = doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1046.5)
                val step = (t * 1.25).toInt()
                val note = notes[step % notes.size]
                val local = (t * 1.25) - step
                val bellEnv = kotlin.math.exp(-local * 4.0)
                sin(2.0 * PI * 261.63 * t) * 0.25 + sin(2.0 * PI * note * t) * 0.55 * bellEnv
            }
            "dark_industrial" -> {
                val pulse = 0.5 + 0.5 * sin(2.0 * PI * 1.5 * t)
                val sub = sin(2.0 * PI * 55.0 * t) * 0.6
                val grit = kotlin.math.tanh(sin(2.0 * PI * 58.27 * t) * 2.4) * 0.3
                (sub + grit) * (0.65 + 0.35 * pulse)
            }
            else -> { // synthwave_outrun
                val arp = doubleArrayOf(110.0, 164.81, 220.0, 261.63, 220.0, 164.81)
                val idx = (t * 6.0).toInt() % arp.size
                val bass = arp[idx]
                val local = (t * 6.0) - (t * 6.0).toInt()
                val env = kotlin.math.exp(-local * 5.0)
                val pad = sin(2.0 * PI * 220.0 * t) * 0.2 + sin(2.0 * PI * 329.63 * t) * 0.15
                sin(2.0 * PI * bass * t) * 0.5 * env + pad
            }
        }
    }
}
