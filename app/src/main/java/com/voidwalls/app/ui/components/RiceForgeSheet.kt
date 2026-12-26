package com.voidwalls.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voidwalls.app.data.model.Wallpaper
import com.voidwalls.app.engine.AsciiResult
import com.voidwalls.app.engine.DotfileFormat
import com.voidwalls.app.engine.ExtractedPalette
import com.voidwalls.app.engine.RiceForgeEngine
import com.voidwalls.app.engine.WallpaperApplier
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.theme.VoidPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun RiceForgeSheet(
    wallpaper: Wallpaper,
    applier: WallpaperApplier,
    onStatus: (String) -> Unit,
    onClose: () -> Unit,
) {
    val accent = LocalVoidColorway.current.accent
    val context = LocalContext.current
    val copyText: (String) -> Unit = { text ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("VOID//WALLS", text))
    }

    var activeTab by remember { mutableStateOf("ASCII") }
    var asciiCols by remember { mutableIntStateOf(60) }
    var phosphor by remember { mutableStateOf("RGB") }
    var dotfileFormat by remember { mutableStateOf(DotfileFormat.HYPRLAND) }

    var palette by remember { mutableStateOf<ExtractedPalette?>(null) }
    var ascii by remember { mutableStateOf<AsciiResult?>(null) }

    LaunchedEffect(wallpaper.id, asciiCols) {
        withContext(Dispatchers.Default) {
            runCatching {
                val bmp = applier.fetchBitmap(wallpaper)
                if (palette == null) palette = RiceForgeEngine.extractPalette(bmp)
                ascii = RiceForgeEngine.generateAscii(bmp, cols = asciiCols)
                bmp.recycle()
            }
        }
    }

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
            Text("UNIX RICE FORGE // ${wallpaper.title}", style = MaterialTheme.typography.labelMedium, color = accent, maxLines = 1)
            Icon(Icons.Default.Close, "Close", tint = Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onClose))
        }

        Row(modifier = Modifier.fillMaxWidth().background(VoidPalette.VoidSurface)) {
            listOf("ASCII", "DOTFILES").forEach { tab ->
                val sel = activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (sel) accent.copy(alpha = 0.14f) else Color.Transparent)
                        .border(0.5.dp, if (sel) accent else VoidPalette.VoidBorder)
                        .clickable { activeTab = tab }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (tab == "ASCII") "ANSI / ASCII" else "DOTFILES & PALETTE",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sel) accent else VoidPalette.VoidMuted,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (activeTab == "ASCII") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(40, 60, 80).forEach { cols ->
                        VoidChip("${cols} COLS", asciiCols == cols, accent) { asciiCols = cols }
                    }
                    listOf("RGB", "CYAN", "GREEN", "AMBER").forEach { mode ->
                        VoidChip(mode, phosphor == mode, accent) { phosphor = mode }
                    }
                }

                val res = ascii
                if (res == null) {
                    Box(modifier = Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent)
                    }
                } else {
                    val annotated = remember(res, phosphor) {
                        buildAnnotatedString {
                            res.coloredRows.forEach { row ->
                                row.forEach { span ->
                                    val c = when (phosphor) {
                                        "CYAN" -> Color(0xFF00F0FF)
                                        "GREEN" -> Color(0xFF00FF66)
                                        "AMBER" -> Color(0xFFFFB000)
                                        else -> Color(span.argb)
                                    }
                                    withStyle(SpanStyle(color = c)) { append(span.char) }
                                }
                                append('\n')
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(VoidPalette.VoidSurface)
                            .border(1.dp, VoidPalette.VoidBorder)
                            .horizontalScroll(rememberScrollState())
                            .padding(10.dp),
                    ) {
                        Text(
                            text = annotated,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 6.sp,
                            lineHeight = 7.sp,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CopyBar("COPY PLAIN ASCII", accent, Modifier.weight(1f)) {
                            copyText(res.text)
                            onStatus("COPIED PLAIN ASCII (${res.width}x${res.height})")
                        }
                        CopyBar("COPY 24-BIT ANSI", accent, Modifier.weight(1f)) {
                            copyText(res.ansiText)
                            onStatus("COPIED 24-BIT ANSI ESCAPE CODES")
                        }
                    }
                }
            } else {
                val pal = palette
                if (pal == null) {
                    Box(modifier = Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        pal.colors.forEach { swatch ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(VoidPalette.VoidSurface)
                                    .border(1.dp, VoidPalette.VoidBorder)
                                    .clickable {
                                        copyText(swatch.hex)
                                        onStatus("COPIED ${swatch.hex}")
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(modifier = Modifier.fillMaxWidth().height(42.dp).background(Color(swatch.argb)))
                                Text(swatch.hex, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = Color.White, modifier = Modifier.padding(4.dp))
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        DotfileFormat.entries.forEach { fmt ->
                            VoidChip(fmt.label, dotfileFormat == fmt, accent) { dotfileFormat = fmt }
                        }
                    }

                    val code = remember(pal, dotfileFormat) {
                        RiceForgeEngine.formatDotfile(pal, dotfileFormat, wallpaper.title)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(VoidPalette.VoidSurface)
                            .border(1.dp, VoidPalette.VoidBorder)
                            .padding(12.dp),
                    ) {
                        Text(code, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color.White)
                    }

                    CopyBar("COPY ${dotfileFormat.label} CONFIG", accent, Modifier.fillMaxWidth()) {
                        copyText(code)
                        onStatus("COPIED ${dotfileFormat.label} DOTFILE")
                    }
                }
            }
        }
    }
}

@Composable
private fun CopyBar(label: String, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.ContentCopy, null, tint = accent, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.size(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
    }
}
