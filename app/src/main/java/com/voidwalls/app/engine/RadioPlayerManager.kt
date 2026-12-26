package com.voidwalls.app.engine

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.voidwalls.app.data.model.RadioStation
import com.voidwalls.app.data.model.RadioStations
import com.voidwalls.app.data.model.StationType
import com.voidwalls.app.data.prefs.VoidPreferences
import com.voidwalls.app.service.VoidRadioService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.max
import kotlin.random.Random

enum class PomodoroMode(val label: String, val durationSeconds: Int) {
    WORK("FOCUS_CYCLE", 25 * 60),
    SHORT_BREAK("COOLING_DOWN", 5 * 60),
    LONG_BREAK("SYSTEM_REBOOT", 15 * 60),
}

data class PomodoroUiState(
    val mode: PomodoroMode = PomodoroMode.WORK,
    val secondsLeft: Int = PomodoroMode.WORK.durationSeconds,
    val totalDuration: Int = PomodoroMode.WORK.durationSeconds,
    val isRunning: Boolean = false,
    val cyclesCompleted: Int = 0,
)

data class RadioUiState(
    val isLive: Boolean = false,
    val activeStationId: String = RadioStations.all.first().id,
    val masterVolume: Float = 0.55f,
    val rainVolume: Float = 0f,
    val vinylVolume: Float = 0f,
    val currentTrack: String? = null,
    val spectrum: List<Float> = List(24) { 0.06f },
)

class RadioPlayerManager(
    private val context: Context,
    private val prefs: VoidPreferences,
    private val sound: SoundEngine,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controller: MediaController? = null
    private var targetEndMs: Long? = null
    private var pomoJob: Job? = null
    private var streamSpectrumJob: Job? = null

    private val _radioState = MutableStateFlow(RadioUiState())
    val radioState: StateFlow<RadioUiState> = _radioState.asStateFlow()

    private val _pomoState = MutableStateFlow(
        PomodoroUiState(cyclesCompleted = prefs.pomoCycles.value),
    )
    val pomoState: StateFlow<PomodoroUiState> = _pomoState.asStateFlow()

    private val synthEngine = ProceduralSynthEngine { bars ->
        _radioState.update { state ->
            if (state.isLive && RadioStations.byId(state.activeStationId).type == StationType.PROCEDURAL ||
                state.rainVolume > 0.01f || state.vinylVolume > 0.01f
            ) {
                state.copy(spectrum = bars.toList())
            } else {
                state
            }
        }
    }

    private fun ensureController(onReady: (MediaController) -> Unit) {
        controller?.let {
            onReady(it)
            return
        }
        val intent = Intent(context, VoidRadioService::class.java)
        runCatching { ContextCompat.startForegroundService(context, intent) }
        val token = SessionToken(context, ComponentName(context, VoidRadioService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                runCatching {
                    val mc = future.get()
                    mc.addListener(object : Player.Listener {
                        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                            val title = mediaMetadata.title?.toString()
                            if (!title.isNullOrBlank()) {
                                _radioState.update { it.copy(currentTrack = title) }
                            }
                        }

                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            if (RadioStations.byId(_radioState.value.activeStationId).type == StationType.STREAM) {
                                _radioState.update { it.copy(isLive = isPlaying) }
                            }
                        }
                    })
                    controller = mc
                    onReady(mc)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun toggleRadio(): Boolean {
        val next = !_radioState.value.isLive
        if (next) startStation(_radioState.value.activeStationId) else stopRadio()
        return next
    }

    fun selectStation(stationId: String) {
        startStation(stationId)
    }

    private fun startStation(stationId: String) {
        val station = RadioStations.byId(stationId)
        _radioState.update {
            it.copy(
                isLive = true,
                activeStationId = station.id,
                currentTrack = station.tagline,
            )
        }

        if (station.type == StationType.STREAM && station.streamUrl != null) {
            synthEngine.updateSettings(
                synthActive = false,
                stationId = station.id,
                masterVolume = _radioState.value.masterVolume,
                rainVolume = _radioState.value.rainVolume,
                vinylVolume = _radioState.value.vinylVolume,
            )
            ensureController { mc ->
                val item = MediaItem.Builder()
                    .setUri(station.streamUrl)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(station.name)
                            .setArtist(station.tagline)
                            .build(),
                    )
                    .build()
                mc.setMediaItem(item)
                mc.volume = _radioState.value.masterVolume
                mc.prepare()
                mc.play()
            }
            startStreamSpectrumPulse()
        } else {
            controller?.pause()
            streamSpectrumJob?.cancel()
            synthEngine.updateSettings(
                synthActive = true,
                stationId = station.id,
                masterVolume = _radioState.value.masterVolume,
                rainVolume = _radioState.value.rainVolume,
                vinylVolume = _radioState.value.vinylVolume,
            )
        }
    }

    fun stopRadio() {
        _radioState.update { it.copy(isLive = false, spectrum = List(24) { 0.06f }) }
        controller?.pause()
        streamSpectrumJob?.cancel()
        synthEngine.updateSettings(
            synthActive = false,
            stationId = _radioState.value.activeStationId,
            masterVolume = _radioState.value.masterVolume,
            rainVolume = _radioState.value.rainVolume,
            vinylVolume = _radioState.value.vinylVolume,
        )
    }

    fun setMasterVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        _radioState.update { it.copy(masterVolume = clamped) }
        controller?.volume = clamped
        syncSynthSettings()
    }

    fun setRainVolume(vol: Float) {
        _radioState.update { it.copy(rainVolume = vol.coerceIn(0f, 1f)) }
        syncSynthSettings()
    }

    fun setVinylVolume(vol: Float) {
        _radioState.update { it.copy(vinylVolume = vol.coerceIn(0f, 1f)) }
        syncSynthSettings()
    }

    private fun syncSynthSettings() {
        val s = _radioState.value
        val station = RadioStations.byId(s.activeStationId)
        synthEngine.updateSettings(
            synthActive = s.isLive && station.type == StationType.PROCEDURAL,
            stationId = s.activeStationId,
            masterVolume = s.masterVolume,
            rainVolume = s.rainVolume,
            vinylVolume = s.vinylVolume,
        )
    }

    private fun startStreamSpectrumPulse() {
        streamSpectrumJob?.cancel()
        streamSpectrumJob = scope.launch {
            while (_radioState.value.isLive) {
                val vol = _radioState.value.masterVolume
                val bars = List(24) { idx ->
                    val centerBias = 1f - (kotlin.math.abs(idx - 11.5f) / 14f) * 0.45f
                    (Random.nextFloat() * 0.72f * centerBias * (0.4f + vol * 0.6f)).coerceIn(0.08f, 1f)
                }
                _radioState.update { it.copy(spectrum = bars) }
                delay(90L)
            }
        }
    }

    // ─── Pomodoro Engine ───

    fun togglePomodoro() {
        if (_pomoState.value.isRunning) pausePomodoro() else startPomodoro()
    }

    fun startPomodoro() {
        if (_pomoState.value.isRunning) return
        val remaining = _pomoState.value.secondsLeft
        targetEndMs = System.currentTimeMillis() + remaining * 1000L
        _pomoState.update { it.copy(isRunning = true) }
        sound.playCommand()
        pomoJob?.cancel()
        pomoJob = scope.launch {
            while (_pomoState.value.isRunning) {
                val end = targetEndMs ?: break
                val left = max(0, ceil((end - System.currentTimeMillis()) / 1000.0).toInt())
                if (left <= 0) {
                    completePomodoroCycle()
                    break
                } else {
                    _pomoState.update { it.copy(secondsLeft = left) }
                }
                delay(250L)
            }
        }
    }

    fun pausePomodoro() {
        pomoJob?.cancel()
        val end = targetEndMs
        val left = if (end != null) max(0, ceil((end - System.currentTimeMillis()) / 1000.0).toInt()) else _pomoState.value.secondsLeft
        targetEndMs = null
        _pomoState.update { it.copy(isRunning = false, secondsLeft = left) }
        sound.playSwitch()
    }

    fun resetPomodoro() {
        pomoJob?.cancel()
        targetEndMs = null
        val mode = _pomoState.value.mode
        _pomoState.update {
            it.copy(
                isRunning = false,
                secondsLeft = mode.durationSeconds,
                totalDuration = mode.durationSeconds,
            )
        }
        sound.playSwitch()
    }

    fun setPomodoroMode(mode: PomodoroMode) {
        pomoJob?.cancel()
        targetEndMs = null
        _pomoState.update {
            it.copy(
                mode = mode,
                isRunning = false,
                secondsLeft = mode.durationSeconds,
                totalDuration = mode.durationSeconds,
            )
        }
        sound.playSwitch()
    }

    fun skipPomodoroCycle() = completePomodoroCycle()

    private fun completePomodoroCycle() {
        pomoJob?.cancel()
        targetEndMs = null
        sound.playCommand()
        val currentMode = _pomoState.value.mode
        if (currentMode == PomodoroMode.WORK) {
            val nextCycles = prefs.incrementPomoCycles()
            val nextMode = if (nextCycles % 4 == 0) PomodoroMode.LONG_BREAK else PomodoroMode.SHORT_BREAK
            _pomoState.value = PomodoroUiState(
                mode = nextMode,
                secondsLeft = nextMode.durationSeconds,
                totalDuration = nextMode.durationSeconds,
                isRunning = false,
                cyclesCompleted = nextCycles,
            )
        } else {
            _pomoState.update {
                it.copy(
                    mode = PomodoroMode.WORK,
                    secondsLeft = PomodoroMode.WORK.durationSeconds,
                    totalDuration = PomodoroMode.WORK.durationSeconds,
                    isRunning = false,
                )
            }
        }
    }

    fun release() {
        synthEngine.stopAll()
        streamSpectrumJob?.cancel()
        pomoJob?.cancel()
        controller?.release()
        controller = null
    }
}
