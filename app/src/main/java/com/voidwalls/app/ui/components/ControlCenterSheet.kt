package com.voidwalls.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voidwalls.app.engine.Fx
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.viewmodel.ActiveModal

@Composable
fun ControlCenterSheet(
    totalCount: Int,
    favoritesCount: Int,
    sfxEnabled: Boolean,
    hapticsEnabled: Boolean,
    crtEnabled: Boolean,
    gridCols: Int,
    radioLive: Boolean,
    onToggleSfx: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleCrt: () -> Unit,
    onCycleCols: () -> Unit,
    onOpen: (ActiveModal) -> Unit,
    onClose: () -> Unit,
) {
    val colorway = LocalVoidColorway.current
    val accent = colorway.accent

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(Color(0xFF0A0B12))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp),
        ) {
            // Grabber
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 16.dp)
                    .align(Alignment.CenterHorizontally)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                VoidLogoMark(size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "VOID//WALLS",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, letterSpacing = 0.sp),
                        color = Color.White,
                    )
                    Text(
                        "${"%,d".format(totalCount)} wallpapers · $favoritesCount saved",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                        color = Color.White.copy(alpha = 0.5f),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToggleTile(
                    icon = if (sfxEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    label = "Sounds",
                    state = if (sfxEnabled) "On" else "Off",
                    on = sfxEnabled,
                    onClick = onToggleSfx,
                    modifier = Modifier.weight(1f),
                )
                ToggleTile(
                    icon = Icons.Default.Vibration,
                    label = "Haptics",
                    state = if (hapticsEnabled) "On" else "Off",
                    on = hapticsEnabled,
                    onClick = onToggleHaptics,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToggleTile(
                    icon = Icons.Default.GridView,
                    label = "Grid",
                    state = "$gridCols column${if (gridCols > 1) "s" else ""}",
                    on = true,
                    onClick = onCycleCols,
                    modifier = Modifier.weight(1f),
                )
                ToggleTile(
                    icon = Icons.Default.Tv,
                    label = "CRT scanlines",
                    state = if (crtEnabled) "On" else "Off",
                    on = crtEnabled,
                    onClick = onToggleCrt,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(16.dp))

            Column(Modifier.glass(RoundedCornerShape(22.dp))) {
                NavRow(Icons.Default.Radio, "Radio & focus timer", if (radioLive) "Live" else "10 stations", radioLive) {
                    onOpen(ActiveModal.RADIO_POMODORO)
                }
                NavRow(Icons.Default.Palette, "Colour theme", colorway.name.replace('_', ' ').lowercase()
                    .replaceFirstChar { it.uppercase() }, false, swatch = accent) {
                    onOpen(ActiveModal.COLORWAY)
                }
                NavRow(Icons.Default.Terminal, "Command palette", "Jump anywhere", false) {
                    onOpen(ActiveModal.COMMAND_PALETTE)
                }
                NavRow(Icons.Default.CloudSync, "Stash backup & sync", "$favoritesCount saved", false) {
                    onOpen(ActiveModal.STASH_SYNC)
                }
                NavRow(Icons.Default.AutoAwesome, "Credits & sources", "Artists & repos", false, last = true) {
                    onOpen(ActiveModal.CREDITS)
                }
            }
        }
    }
}

@Composable
private fun ToggleTile(
    icon: ImageVector,
    label: String,
    state: String,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalVoidColorway.current.accent
    val bg by animateColorAsState(if (on) accent else Color(0xFF15161F), label = "tileBg")
    val fg by animateColorAsState(if (on) Color.Black else Color.White, label = "tileFg")
    Column(
        modifier = modifier
            .pressable(fx = null, pressedScale = 0.95f, onClick = onClick)
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .padding(16.dp),
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(14.dp))
        Text(label, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold), color = fg)
        Text(state, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = fg.copy(alpha = 0.65f))
    }
}

@Composable
private fun NavRow(
    icon: ImageVector,
    label: String,
    detail: String,
    highlight: Boolean,
    swatch: Color? = null,
    last: Boolean = false,
    onClick: () -> Unit,
) {
    val accent = LocalVoidColorway.current.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(fx = Fx.TAP, pressedScale = 0.97f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        if (swatch != null) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(swatch))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            detail,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal),
            color = if (highlight) accent else Color.White.copy(alpha = 0.45f),
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            null,
            tint = Color.White.copy(alpha = 0.3f),
            modifier = Modifier.size(20.dp),
        )
    }
    if (!last) {
        Box(
            Modifier
                .padding(start = 60.dp)
                .fillMaxWidth()
                .height(0.75.dp)
                .background(Glass.Stroke),
        )
    }
}
