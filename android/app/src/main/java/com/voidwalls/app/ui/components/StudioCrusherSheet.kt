package com.voidwalls.app.ui.components

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.voidwalls.app.data.model.Wallpaper
import com.voidwalls.app.engine.BlackCrushParams
import com.voidwalls.app.engine.BlackCrusherEngine
import com.voidwalls.app.engine.TransferProgressState
import com.voidwalls.app.engine.WallpaperApplier
import com.voidwalls.app.engine.WallpaperTarget
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.theme.VoidPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun StudioCrusherSheet(
    wallpaper: Wallpaper,
    applier: WallpaperApplier,
    isBusy: Boolean,
    transferProgress: TransferProgressState? = null,
    onApply: (Bitmap, WallpaperTarget) -> Unit,
    onSave: (Bitmap) -> Unit,
    onClose: () -> Unit,
) {
    val accent = LocalVoidColorway.current.accent

    var blackCrush by remember { mutableFloatStateOf(30f) }
    var contrast by remember { mutableFloatStateOf(120f) }
    var brightness by remember { mutableFloatStateOf(100f) }
    var vignette by remember { mutableFloatStateOf(40f) }
    var scanlines by remember { mutableStateOf(false) }
    var controlsExpanded by remember { mutableStateOf(true) }

    var fullBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewSource by remember { mutableStateOf<Bitmap?>(null) }
    var previewCrushed by remember { mutableStateOf<Bitmap?>(null) }
    var fetchProgress by remember { mutableStateOf<TransferProgressState?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(wallpaper.id) {
        fetchProgress = TransferProgressState("LOADING STUDIO SOURCE")
        runCatching {
            val bmp = applier.fetchBitmap(wallpaper) { p -> fetchProgress = p }
            fullBitmap = bmp
            val scale = minOf(1f, 960f / max(bmp.width, bmp.height))
            previewSource = if (scale < 1f) {
                Bitmap.createScaledBitmap(bmp, (bmp.width * scale).roundToInt(), (bmp.height * scale).roundToInt(), true)
            } else {
                bmp
            }
        }.onFailure { loadError = it.message }
        fetchProgress = null
    }

    val params = BlackCrushParams(
        blackCrushPercent = blackCrush.roundToInt(),
        contrastPercent = contrast.roundToInt(),
        brightnessPercent = brightness.roundToInt(),
        vignettePercent = vignette.roundToInt(),
        scanlines = scanlines,
    )

    LaunchedEffect(previewSource, params) {
        val src = previewSource ?: return@LaunchedEffect
        previewCrushed = withContext(Dispatchers.Default) {
            BlackCrusherEngine.processBitmap(src, params)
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
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF111219))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("AMOLED crush", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp), color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset",
                    tint = VoidPalette.VoidMuted,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable {
                            blackCrush = 0f
                            contrast = 100f
                            brightness = 100f
                            vignette = 0f
                            scanlines = false
                        },
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp).clickable(onClick = onClose),
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            when {
                loadError != null -> Text("ERR: $loadError", color = VoidPalette.VoidRose, style = MaterialTheme.typography.bodySmall)
                previewCrushed != null -> Image(
                    bitmap = previewCrushed!!.asImageBitmap(),
                    contentDescription = wallpaper.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> Column(
                    modifier = Modifier.padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = accent)
                    fetchProgress?.let { VoidProgressIndicator(progress = it) }
                }
            }
        }

        VoidBottomControlSheet(
            sheetTitle = "AMOLED STUDIO SHEET",
            expanded = controlsExpanded,
            onExpandedChange = { controlsExpanded = it },
            progress = transferProgress,
            footerActions = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    val btnShape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(btnShape)
                            .background(accent)
                            .clickable(enabled = fullBitmap != null && !isBusy) {
                                fullBitmap?.let { src ->
                                    val processed = BlackCrusherEngine.processBitmap(src, params)
                                    onApply(processed, WallpaperTarget.BOTH)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Wallpaper, null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Text("APPLY CRUSHED", style = MaterialTheme.typography.labelMedium, color = Color.Black)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(btnShape)
                            .background(VoidPalette.VoidCard, btnShape)
                            .border(1.dp, accent.copy(alpha = 0.65f), btnShape)
                            .clickable(enabled = fullBitmap != null && !isBusy) {
                                fullBitmap?.let { src ->
                                    val processed = BlackCrusherEngine.processBitmap(src, params)
                                    onSave(processed)
                                }
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Download, null, tint = accent, modifier = Modifier.size(16.dp))
                            Text("PNG", style = MaterialTheme.typography.labelMedium, color = accent)
                        }
                    }
                }
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CrusherSlider("PURE #000000 CRUSH", "${blackCrush.roundToInt()}%", blackCrush, 0f..60f, accent) { blackCrush = it }
                CrusherSlider("CONTRAST", "${contrast.roundToInt()}%", contrast, 60f..180f, accent) { contrast = it }
                CrusherSlider("BRIGHTNESS", "${brightness.roundToInt()}%", brightness, 50f..160f, accent) { brightness = it }
                CrusherSlider("OLED VIGNETTE", "${vignette.roundToInt()}%", vignette, 0f..100f, accent) { vignette = it }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VoidChip(
                        label = if (scanlines) "SCANLINES: ON" else "SCANLINES: OFF",
                        selected = scanlines,
                        accent = accent,
                        onClick = { scanlines = !scanlines },
                    )
                    Text(
                        text = "0-NIT OLED POWER SAVER",
                        style = MaterialTheme.typography.labelSmall,
                        color = VoidPalette.VoidMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun CrusherSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
            Text(valueLabel, style = MaterialTheme.typography.labelSmall, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = VoidPalette.VoidBorder,
            ),
        )
    }
}
