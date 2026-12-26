package com.voidwalls.app.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.voidwalls.app.data.prefs.VoidPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Every UI sound the app makes, synthesised once at startup.
 *
 * Each sound is rendered to a small 16-bit WAV in the cache folder and loaded into a
 * [SoundPool], so playing one is a single low-latency call with no per-tap allocation.
 */
enum class Sfx(val volume: Float) {
    TAP(0.55f),
    TICK(0.35f),
    SWITCH(0.6f),
    OPEN(0.5f),
    CLOSE(0.45f),
    STASH(0.6f),
    UNSTASH(0.5f),
    SHUFFLE(0.55f),
    SUCCESS(0.6f),
    ERROR(0.55f),
    COMMAND(0.5f),
    PEEK(0.6f),
    TOGGLE_ON(0.5f),
    TOGGLE_OFF(0.45f),
}

class SoundEngine(
    private val context: Context,
    private val prefs: VoidPreferences,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 44100

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val soundIds = ConcurrentHashMap<Sfx, Int>()
    private val ready = ConcurrentHashMap.newKeySet<Int>()

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) ready.add(sampleId)
        }
        scope.launch {
            val dir = File(context.cacheDir, "sfx_v2").apply { mkdirs() }
            Sfx.entries.forEach { sfx ->
                runCatching {
                    val file = File(dir, "${sfx.name.lowercase()}.wav")
                    if (!file.exists() || file.length() < 64) writeWav(file, render(sfx))
                    soundIds[sfx] = pool.load(file.absolutePath, 1)
                }
            }
        }
    }

    fun play(sfx: Sfx) {
        if (!prefs.sfxEnabled.value) return
        val id = soundIds[sfx] ?: return
        if (id !in ready) return
        // Tiny pitch variation so repeated taps feel physical rather than looped.
        val rate = when (sfx) {
            Sfx.TAP, Sfx.TICK, Sfx.SWITCH -> 0.97f + Random.nextFloat() * 0.06f
            else -> 1f
        }
        pool.play(id, sfx.volume, sfx.volume, 1, 0, rate)
    }

    // ── Legacy entry points kept for the radio manager and older call sites ──
    fun playSwitch() = play(Sfx.SWITCH)
    fun playCommand() = play(Sfx.COMMAND)
    fun playStash(saved: Boolean) = play(if (saved) Sfx.STASH else Sfx.UNSTASH)
    fun playShuffle() = play(Sfx.SHUFFLE)
    fun playDownload() = play(Sfx.SUCCESS)

    // ─────────────────────────── Synthesis ───────────────────────────

    private fun render(sfx: Sfx): FloatArray = when (sfx) {
        Sfx.TAP -> glassTap()
        Sfx.TICK -> tick(3400.0, 0.006, 0.8)
        Sfx.SWITCH -> tock()
        Sfx.OPEN -> whoosh(rising = true)
        Sfx.CLOSE -> whoosh(rising = false)
        Sfx.STASH -> bells(listOf(1318.5 to 0.0, 1975.5 to 0.055), 0.42, decay = 14.0)
        Sfx.UNSTASH -> bells(listOf(987.8 to 0.0, 659.3 to 0.06), 0.3, decay = 18.0, level = 0.75)
        Sfx.SHUFFLE -> shuffle()
        Sfx.SUCCESS -> bells(listOf(1046.5 to 0.0, 1318.5 to 0.07, 1568.0 to 0.14, 2093.0 to 0.21), 0.7, decay = 9.0)
        Sfx.ERROR -> buzz()
        Sfx.COMMAND -> chirp(1700.0, 760.0, 0.034)
        Sfx.PEEK -> peek()
        Sfx.TOGGLE_ON -> twoTicks(1250.0, 1900.0)
        Sfx.TOGGLE_OFF -> twoTicks(1700.0, 1100.0)
    }

    private fun buffer(seconds: Double) = FloatArray((sampleRate * seconds).toInt())

    /** 1.2 ms linear attack (avoids clicks) into an exponential decay. */
    private fun env(t: Double, decay: Double, attack: Double = 0.0012): Double =
        if (t < attack) t / attack else exp(-(t - attack) * decay)

    private fun glassTap(): FloatArray {
        val out = buffer(0.03)
        var lp = 0.0
        for (i in out.indices) {
            val t = i.toDouble() / sampleRate
            val f = 1500.0 + 500.0 * exp(-t * 300)
            val tone = sin(2 * PI * f * t) * env(t, 220.0)
            val n = Random.nextDouble(-1.0, 1.0)
            lp += 0.35 * (n - lp)
            val noise = (n - lp) * env(t, 900.0, 0.0004)
            out[i] = (tone * 0.55 + noise * 0.35).toFloat()
        }
        return out
    }

    private fun tick(freq: Double, seconds: Double, level: Double): FloatArray {
        val out = buffer(seconds)
        for (i in out.indices) {
            val t = i.toDouble() / sampleRate
            out[i] = (sin(2 * PI * freq * t) * env(t, 700.0, 0.0003) * level).toFloat()
        }
        return out
    }

    private fun tock(): FloatArray {
        val out = buffer(0.06)
        for (i in out.indices) {
            val t = i.toDouble() / sampleRate
            val f = 260.0 + 240.0 * exp(-t * 90)
            val body = sin(2 * PI * f * t) * env(t, 75.0)
            val overtone = sin(2 * PI * f * 2.4 * t) * env(t, 160.0) * 0.3
            val click = if (t < 0.002) Random.nextDouble(-1.0, 1.0) * (1 - t / 0.002) * 0.4 else 0.0
            out[i] = (body * 0.7 + overtone + click).toFloat()
        }
        return out
    }

    private fun whoosh(rising: Boolean): FloatArray {
        val dur = 0.17
        val out = buffer(dur)
        var lp = 0.0
        for (i in out.indices) {
            val t = i.toDouble() / sampleRate
            val p = t / dur
            val sweep = if (rising) p else 1 - p
            // One-pole low-pass whose cutoff sweeps across the gesture.
            val alpha = 0.03 + 0.4 * sweep * sweep
            lp += alpha * (Random.nextDouble(-1.0, 1.0) - lp)
            val shape = sin(PI * p).let { it * it }
            val f = if (rising) 420.0 + 520.0 * p else 900.0 - 480.0 * p
            val tone = sin(2 * PI * f * t) * 0.18
            out[i] = ((lp * 1.6 + tone) * shape).toFloat()
        }
        return out
    }

    private fun bells(notes: List<Pair<Double, Double>>, seconds: Double, decay: Double, level: Double = 1.0): FloatArray {
        val out = buffer(seconds)
        for ((freq, start) in notes) {
            val startIdx = (start * sampleRate).toInt()
            for (i in startIdx until out.size) {
                val t = (i - startIdx).toDouble() / sampleRate
                val e = env(t, decay, 0.002)
                // Inharmonic partial at 2.76x gives a struck-glass bell colour.
                val v = sin(2 * PI * freq * t) * 0.5 + sin(2 * PI * freq * 2.76 * t) * 0.12 * exp(-t * 30)
                out[i] += (v * e * 0.55 * level).toFloat()
            }
        }
        return out
    }

    private fun shuffle(): FloatArray {
        val out = buffer(0.2)
        listOf(0.0 to 620.0, 0.038 to 780.0, 0.08 to 960.0, 0.128 to 1240.0).forEach { (start, f) ->
            val s = (start * sampleRate).toInt()
            for (i in s until minOf(out.size, s + (0.03 * sampleRate).toInt())) {
                val t = (i - s).toDouble() / sampleRate
                out[i] += (sin(2 * PI * f * t) * env(t, 160.0) * 0.55).toFloat()
            }
        }
        return out
    }

    private fun buzz(): FloatArray {
        val out = buffer(0.24)
        listOf(0.0 to 233.0, 0.11 to 196.0).forEach { (start, f) ->
            val s = (start * sampleRate).toInt()
            for (i in s until minOf(out.size, s + (0.11 * sampleRate).toInt())) {
                val t = (i - s).toDouble() / sampleRate
                val v = sin(2 * PI * f * t) + sin(2 * PI * f * 3 * t) * 0.22 + sin(2 * PI * f * 5 * t) * 0.08
                out[i] += (v * env(t, 26.0, 0.004) * 0.45).toFloat()
            }
        }
        return out
    }

    private fun chirp(from: Double, to: Double, seconds: Double): FloatArray {
        val out = buffer(seconds)
        var phase = 0.0
        for (i in out.indices) {
            val t = i.toDouble() / sampleRate
            val f = from * Math.pow(to / from, t / seconds)
            phase += 2 * PI * f / sampleRate
            out[i] = (sin(phase) * env(t, 90.0) * 0.6).toFloat()
        }
        return out
    }

    private fun peek(): FloatArray {
        val out = buffer(0.12)
        var lp = 0.0
        for (i in out.indices) {
            val t = i.toDouble() / sampleRate
            val f = 95.0 + 110.0 * exp(-t * 45)
            val thump = sin(2 * PI * f * t) * env(t, 32.0, 0.003)
            lp += 0.08 * (Random.nextDouble(-1.0, 1.0) - lp)
            val air = lp * env(t, 40.0, 0.01) * 0.9
            out[i] = (thump * 0.8 + air).toFloat()
        }
        return out
    }

    private fun twoTicks(a: Double, b: Double): FloatArray {
        val out = buffer(0.07)
        listOf(0.0 to a, 0.04 to b).forEach { (start, f) ->
            val s = (start * sampleRate).toInt()
            for (i in s until minOf(out.size, s + (0.025 * sampleRate).toInt())) {
                val t = (i - s).toDouble() / sampleRate
                out[i] += (sin(2 * PI * f * t) * env(t, 260.0) * 0.5).toFloat()
            }
        }
        return out
    }

    // ─────────────────────────── WAV I/O ───────────────────────────

    private fun writeWav(file: File, samples: FloatArray) {
        val dataBytes = samples.size * 2
        val buf = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray()).putInt(36 + dataBytes).put("WAVE".toByteArray())
        buf.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
            .putInt(sampleRate).putInt(sampleRate * 2).putShort(2).putShort(16)
        buf.put("data".toByteArray()).putInt(dataBytes)
        // Short fade-out on the final 4 ms so no sound ends on a click.
        val fade = (0.004 * sampleRate).toInt()
        samples.forEachIndexed { i, s ->
            val tail = (samples.size - i).coerceAtMost(fade).toDouble() / fade
            val v = tanh(s * 1.1) * tail
            buf.putShort((v * Short.MAX_VALUE * 0.92).toInt().toShort())
        }
        FileOutputStream(file).use { it.write(buf.array()) }
    }
}
