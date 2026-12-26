package com.voidwalls.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.voidwalls.app.data.model.ThemeId
import com.voidwalls.app.data.model.VoidColorways
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.theme.VoidPalette

@Composable
fun ColorwaySheet(
    activeTheme: ThemeId,
    crtEnabled: Boolean,
    sfxEnabled: Boolean,
    onSelectTheme: (ThemeId) -> Unit,
    onToggleCrt: () -> Unit,
    onToggleSfx: () -> Unit,
    onClose: () -> Unit,
) {
    val accent = LocalVoidColorway.current.accent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface)
                .border(0.5.dp, VoidPalette.VoidBorder)
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("COLORWAY MATRIX // HARDWARE FX", style = MaterialTheme.typography.labelMedium, color = accent)
            Icon(Icons.Default.Close, "Close", tint = Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onClose))
        }

        VoidColorways.all.forEach { theme ->
            val selected = theme.id == activeTheme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (selected) theme.accent.copy(alpha = 0.14f) else VoidPalette.VoidSurface)
                    .border(1.dp, if (selected) theme.accent else VoidPalette.VoidBorder)
                    .clickable { onSelectTheme(theme.id) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(modifier = Modifier.size(28.dp).background(theme.accent).border(1.dp, Color.White.copy(alpha = 0.35f)))
                Column(modifier = Modifier.weight(1f)) {
                    Text("${theme.name} · ${theme.tag}", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    Text("${theme.desc} (${theme.code})", style = MaterialTheme.typography.bodySmall, color = VoidPalette.VoidMuted)
                }
                if (selected) Icon(Icons.Default.Check, null, tint = theme.accent)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface)
                .border(1.dp, VoidPalette.VoidBorder)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("CRT SCANLINE PHOSPHOR OVERLAY", style = MaterialTheme.typography.labelMedium, color = Color.White)
                Text("Global retro monitor vignette & scanlines", style = MaterialTheme.typography.bodySmall, color = VoidPalette.VoidMuted)
            }
            Switch(
                checked = crtEnabled,
                onCheckedChange = { onToggleCrt() },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface)
                .border(1.dp, VoidPalette.VoidBorder)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("TACTILE MECHANICAL SFX", style = MaterialTheme.typography.labelMedium, color = Color.White)
                Text("0 KB procedural PCM click & chime audio", style = MaterialTheme.typography.bodySmall, color = VoidPalette.VoidMuted)
            }
            Switch(
                checked = sfxEnabled,
                onCheckedChange = { onToggleSfx() },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent),
            )
        }
    }
}
