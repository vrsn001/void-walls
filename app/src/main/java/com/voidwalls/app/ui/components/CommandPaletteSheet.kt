package com.voidwalls.app.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.voidwalls.app.data.model.ThemeId
import com.voidwalls.app.data.model.Wallpaper
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.theme.VoidPalette
import com.voidwalls.app.ui.viewmodel.CollectionSummary
import com.voidwalls.app.ui.viewmodel.MainTab

private data class PaletteEntry(
    val title: String,
    val subtitle: String,
    val onExecute: () -> Unit,
)

@Composable
fun CommandPaletteSheet(
    wallpapers: List<Wallpaper>,
    collections: List<CollectionSummary>,
    onClose: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onSelectCollection: (String) -> Unit,
    onSelectTheme: (ThemeId) -> Unit,
    onOpenThemes: () -> Unit,
    onRandom: () -> Unit,
    onReset: () -> Unit,
    onPreviewWallpaper: (Wallpaper) -> Unit,
) {
    val accent = LocalVoidColorway.current.accent
    var input by remember { mutableStateOf("") }

    val baseCommands = remember(collections) {
        listOf(
            PaletteEntry("/all", "Show all static 4K/2K wallpapers") { onSelectTab(MainTab.STATIC_4K) },
            PaletteEntry("/live", "Show 60FPS motion loops") { onSelectTab(MainTab.LIVE_60FPS) },
            PaletteEntry("/mobile", "Show 9:16 vertical AMOLED wallpapers") { onSelectTab(MainTab.MOBILE_9_16) },
            PaletteEntry("/saved", "Show your saved stash") { onSelectTab(MainTab.THE_STASH) },
            PaletteEntry("/vaults", "Browse collection archives") { onSelectTab(MainTab.THE_VAULTS) },
            PaletteEntry("/random", "Open a random wallpaper") { onRandom() },
            PaletteEntry("/reset", "Clear filters and search") { onReset() },
            PaletteEntry("/themes", "Open Colorway Matrix") { onOpenThemes() },
            PaletteEntry("/cyan", "Switch to CYAN_2077 theme") { onSelectTheme(ThemeId.CYAN_2077) },
            PaletteEntry("/matrix", "Switch to MATRIX_GREEN theme") { onSelectTheme(ThemeId.MATRIX_GREEN) },
            PaletteEntry("/amber", "Switch to AMBER_1984 CRT theme") { onSelectTheme(ThemeId.AMBER_84) },
            PaletteEntry("/magenta", "Switch to OUTRUN_PINK theme") { onSelectTheme(ThemeId.OUTRUN_MAGENTA) },
            PaletteEntry("/red", "Switch to BLOOD_REKT theme") { onSelectTheme(ThemeId.BLOOD_REKT) },
        ) + collections.map { c ->
            PaletteEntry(c.name, "${c.count} wallpapers") { onSelectCollection(c.name) }
        }
    }

    val results = remember(input, baseCommands, wallpapers) {
        val q = input.trim().lowercase()
        when {
            q.isEmpty() -> baseCommands.take(14)
            q.startsWith("/") -> {
                val cmd = q.removePrefix("/")
                baseCommands.filter { it.title.lowercase().contains(cmd) || it.subtitle.lowercase().contains(cmd) }
            }
            else -> {
                val cmdMatches = baseCommands.filter { it.title.lowercase().contains(q) }.take(6)
                val wallMatches = wallpapers.filter {
                    it.title.lowercase().contains(q) ||
                        it.categoryLabel.lowercase().contains(q) ||
                        it.tags.any { t -> t.lowercase().contains(q) }
                }.take(10).map { w ->
                    PaletteEntry(w.title, "${w.categoryLabel} · ${w.resolution ?: w.format}") {
                        onPreviewWallpaper(w)
                    }
                }
                cmdMatches + wallMatches
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface, RoundedCornerShape(14.dp))
                .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Default.Terminal, null, tint = accent, modifier = Modifier.size(18.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (input.isEmpty()) {
                    Text("TYPE /COMMAND OR SEARCH WALLPAPER...", style = MaterialTheme.typography.bodySmall, color = VoidPalette.VoidMuted)
                }
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Icon(Icons.Default.Close, "Close", tint = Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onClose))
        }

        Spacer(modifier = Modifier.size(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            items(results) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF111219))
                        .clickable(onClick = item.onExecute)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.labelMedium, color = accent)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = VoidPalette.VoidMuted)
                    }
                    Text("EXEC ->", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                }
            }
        }
    }
}
