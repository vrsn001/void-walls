package com.voidwalls.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voidwalls.app.data.model.RadioStations
import com.voidwalls.app.data.model.StationType
import com.voidwalls.app.engine.PomodoroMode
import com.voidwalls.app.engine.PomodoroUiState
import com.voidwalls.app.engine.RadioPlayerManager
import com.voidwalls.app.engine.RadioUiState
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.theme.VoidPalette
import kotlin.math.roundToInt

@Composable
fun RadioPomodoroSheet(
    radioManager: RadioPlayerManager,
    radioState: RadioUiState,
    pomoState: PomodoroUiState,
    onClose: () -> Unit,
    onStatus: (String) -> Unit,
) {
    val accent = LocalVoidColorway.current.accent
    var panelTab by remember { mutableStateOf("RADIO") }
    var stationFilter by remember { mutableStateOf<StationType?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidPalette.VoidBlack)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface)
                .border(0.5.dp, VoidPalette.VoidBorder)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Radio, null, tint = if (radioState.isLive) accent else VoidPalette.VoidMuted, modifier = Modifier.size(18.dp))
                Text("CYBER_AUDIO // ${if (panelTab == "RADIO") "10-STATION HUD" else "POMODORO"}", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
            Icon(Icons.Default.Close, "Close", tint = Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onClose))
        }

        Row(modifier = Modifier.fillMaxWidth().background(VoidPalette.VoidSurface)) {
            listOf("RADIO" to "10-STATION TUNER", "POMO" to "POMODORO_HUD").forEach { (id, title) ->
                val sel = panelTab == id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (sel) accent.copy(alpha = 0.14f) else Color.Transparent)
                        .border(0.5.dp, if (sel) accent else VoidPalette.VoidBorder)
                        .clickable { panelTab = id }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(title, style = MaterialTheme.typography.labelMedium, color = if (sel) accent else VoidPalette.VoidMuted)
                }
            }
        }

        if (panelTab == "POMO") {
            PomodoroTabContent(pomoState = pomoState, radioManager = radioManager, accent = accent)
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // ─── Power + Visualizer Card ───
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VoidPalette.VoidSurface)
                        .border(1.dp, if (radioState.isLive) accent.copy(alpha = 0.65f) else VoidPalette.VoidBorder)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (radioState.isLive) "ON AIR // ${RadioStations.byId(radioState.activeStationId).name}" else "OFFLINE // STANDBY",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (radioState.isLive) accent else VoidPalette.VoidMuted,
                            )
                            Text(
                                text = radioState.currentTrack ?: "Tap a station or Power to broadcast",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(if (radioState.isLive) accent else VoidPalette.VoidCard)
                                .border(1.dp, accent)
                                .clickable {
                                    val live = radioManager.toggleRadio()
                                    onStatus(if (live) "RADIO: ON AIR" else "RADIO: DISCONNECTED")
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.PowerSettingsNew, "Power", tint = if (radioState.isLive) Color.Black else accent)
                        }
                    }

                    // 24-Band Spectrum Visualizer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(Color.Black)
                            .border(0.5.dp, VoidPalette.VoidBorder)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        radioState.spectrum.forEach { mag ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(mag.coerceIn(0.06f, 1f))
                                    .background(if (radioState.isLive) accent else VoidPalette.VoidBorder),
                            )
                        }
                    }

                    // Master + Rain + Vinyl Mixer
                    AudioMixSlider("MASTER VOL", radioState.masterVolume, accent, radioManager::setMasterVolume)
                    AudioMixSlider("BROWNIAN RAIN FX", radioState.rainVolume, VoidPalette.VoidEmerald, radioManager::setRainVolume)
                    AudioMixSlider("VINYL CRACKLE FX", radioState.vinylVolume, VoidPalette.VoidAmber, radioManager::setVinylVolume)
                }

                // ─── Filter Chips ───
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VoidChip("ALL (10)", stationFilter == null, accent) { stationFilter = null }
                    VoidChip("LIVE STREAMS (5)", stationFilter == StationType.STREAM, accent) { stationFilter = StationType.STREAM }
                    VoidChip("OFFLINE SYNTHS (5)", stationFilter == StationType.PROCEDURAL, accent) { stationFilter = StationType.PROCEDURAL }
                }

                // ─── Station List ───
                RadioStations.all.filter { stationFilter == null || it.type == stationFilter }.forEach { station ->
                    val selected = radioState.activeStationId == station.id && radioState.isLive
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (selected) accent.copy(alpha = 0.14f) else VoidPalette.VoidSurface)
                            .border(1.dp, if (selected) accent else VoidPalette.VoidBorder)
                            .clickable {
                                radioManager.selectStation(station.id)
                                onStatus("RADIO // [${station.number}] ${station.name}")
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "[${station.number}] ${station.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) accent else Color.White,
                            )
                            Text(station.sublabel, style = MaterialTheme.typography.bodySmall, color = VoidPalette.VoidMuted)
                        }
                        Text(
                            text = if (station.type == StationType.STREAM) "LIVE" else "SYNTH",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (station.type == StationType.STREAM) accent else VoidPalette.VoidAmber,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PomodoroTabContent(
    pomoState: PomodoroUiState,
    radioManager: RadioPlayerManager,
    accent: Color,
) {
    val mins = pomoState.secondsLeft / 60
    val secs = pomoState.secondsLeft % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PomodoroMode.entries.forEach { mode ->
                VoidChip(mode.label, pomoState.mode == mode, accent) { radioManager.setPomodoroMode(mode) }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface)
                .border(1.dp, accent.copy(alpha = 0.55f))
                .padding(vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(pomoState.mode.label, style = MaterialTheme.typography.labelMedium, color = accent)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "%02d:%02d".format(mins, secs),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 54.sp, fontWeight = FontWeight.Bold),
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("CYCLES COMPLETED: ${pomoState.cyclesCompleted}", style = MaterialTheme.typography.labelSmall, color = VoidPalette.VoidMuted)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(accent)
                    .clickable { radioManager.togglePomodoro() },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(if (pomoState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.Black)
                    Text(if (pomoState.isRunning) "PAUSE" else "START", style = MaterialTheme.typography.labelMedium, color = Color.Black)
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(VoidPalette.VoidSurface)
                    .border(1.dp, VoidPalette.VoidBorder)
                    .clickable { radioManager.resetPomodoro() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Refresh, "Reset", tint = Color.White)
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(VoidPalette.VoidSurface)
                    .border(1.dp, VoidPalette.VoidBorder)
                    .clickable { radioManager.skipPomodoroCycle() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.SkipNext, "Skip", tint = Color.White)
            }
        }
    }
}

@Composable
private fun AudioMixSlider(
    label: String,
    value: Float,
    color: Color,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VoidPalette.VoidMuted)
            Text("${(value * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = color)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = VoidPalette.VoidBorder,
            ),
        )
    }
}
