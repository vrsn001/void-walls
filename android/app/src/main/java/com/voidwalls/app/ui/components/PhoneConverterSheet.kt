package com.voidwalls.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voidwalls.app.data.model.Wallpaper
import com.voidwalls.app.engine.BlackCrushParams
import com.voidwalls.app.engine.BlackCrusherEngine
import com.voidwalls.app.engine.PhoneConvertParams
import com.voidwalls.app.engine.PhoneConverterEngine
import com.voidwalls.app.engine.PhoneFitMode
import com.voidwalls.app.engine.PhoneRatioPreset
import com.voidwalls.app.engine.TransferProgressState
import com.voidwalls.app.engine.WallpaperApplier
import com.voidwalls.app.engine.WallpaperTarget
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.theme.PlusJakartaFamily
import com.voidwalls.app.ui.theme.VoidDimens
import com.voidwalls.app.ui.theme.VoidPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun PhoneConverterSheet(
    wallpaper: Wallpaper,
    applier: WallpaperApplier,
    isBusy: Boolean,
    transferProgress: TransferProgressState? = null,
    onApply: (Bitmap, WallpaperTarget) -> Unit,
    onSave: (Bitmap) -> Unit,
    onClose: () -> Unit,
) {
    val accent = LocalVoidColorway.current.accent

    var mode by remember { mutableStateOf(PhoneFitMode.SMART_CROP) }
    var preset by remember { mutableStateOf(PhoneRatioPreset.TALL_9_20) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var blurIntensity by remember { mutableFloatStateOf(28f) }
    var crushBlacks by remember { mutableStateOf(false) }
    var showClockGuide by remember { mutableStateOf(true) }
    var showApplyTargets by remember { mutableStateOf(false) }
    var controlsExpanded by remember { mutableStateOf(true) }

    var fullBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewSource by remember { mutableStateOf<Bitmap?>(null) }
    var previewConverted by remember { mutableStateOf<Bitmap?>(null) }
    var fetchProgress by remember { mutableStateOf<TransferProgressState?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(wallpaper.id) {
        fetchProgress = TransferProgressState("LOADING DESKTOP SOURCE")
        runCatching {
            val bmp = applier.fetchBitmap(wallpaper) { p -> fetchProgress = p }
            fullBitmap = bmp
            val scale = minOf(1f, 1080f / max(bmp.width, bmp.height))
            previewSource = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).roundToInt(),
                    (bmp.height * scale).roundToInt(),
                    true,
                )
            } else {
                bmp
            }
        }.onFailure { loadError = it.message }
        fetchProgress = null
    }

    val previewParams = PhoneConvertParams(
        mode = mode,
        ratioPreset = preset,
        panX = panX,
        panY = panY,
        zoom = zoom,
        blurIntensity = blurIntensity.roundToInt(),
        targetWidth = 720,
    )

    LaunchedEffect(previewSource, previewParams, crushBlacks) {
        val src = previewSource ?: return@LaunchedEffect
        previewConverted = withContext(Dispatchers.Default) {
            val base = PhoneConverterEngine.convertToPhone(src, previewParams)
            if (!crushBlacks) base
            else {
                val crushed = BlackCrusherEngine.processBitmap(
                    base,
                    BlackCrushParams(blackCrushPercent = 28, contrastPercent = 115, brightnessPercent = 100, vignettePercent = 25),
                )
                if (crushed !== base) base.recycle()
                crushed
            }
        }
    }

    val exportParams = PhoneConvertParams(
        mode = mode,
        ratioPreset = preset,
        panX = panX,
        panY = panY,
        zoom = zoom,
        blurIntensity = blurIntensity.roundToInt(),
        targetWidth = 1440,
    )
    val (exportW, exportH) = remember(preset) {
        PhoneConverterEngine.targetDimensions(preset, 1440)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidPalette.VoidBlack)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // ─── Top Bar ───
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF111219))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Smartphone, null, tint = accent, modifier = Modifier.size(18.dp))
                Column {
                    Text("PC → Phone", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp), color = Color.White)
                    Text(
                        text = "${wallpaper.resolution ?: "DESKTOP"} -> ${exportW}×${exportH} (${preset.label})",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = accent,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Toggle Lockscreen Guide",
                    tint = if (showClockGuide) accent else VoidPalette.VoidMuted,
                    modifier = Modifier.size(20.dp).clickable { showClockGuide = !showClockGuide },
                )
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset Framing",
                    tint = VoidPalette.VoidMuted,
                    modifier = Modifier.size(20.dp).clickable {
                        panX = 0f
                        panY = 0f
                        zoom = 1f
                        blurIntensity = 28f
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

        // ─── Live Phone Frame Preview (Drag & Pinch to Frame!) ───
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF040407))
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            when {
                loadError != null -> Text("ERR: $loadError", color = VoidPalette.VoidRose, style = MaterialTheme.typography.bodySmall)
                previewConverted != null -> {
                    val phoneShape = RoundedCornerShape(24.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(preset.widthRatio / preset.heightRatio)
                            .clip(phoneShape)
                            .border(2.dp, accent.copy(alpha = 0.7f), phoneShape)
                            .pointerInput(mode) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    if (mode == PhoneFitMode.SMART_CROP) {
                                        zoom = (zoom * gestureZoom).coerceIn(1f, 2.5f)
                                    } else {
                                        zoom = (zoom * gestureZoom).coerceIn(0.85f, 1.8f)
                                    }
                                    panX = (panX - pan.x / 220f).coerceIn(-1f, 1f)
                                    panY = (panY - pan.y / 220f).coerceIn(-1f, 1f)
                                }
                            },
                    ) {
                        Image(
                            bitmap = previewConverted!!.asImageBitmap(),
                            contentDescription = "Phone Converted Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )

                        if (showClockGuide) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "18:30",
                                    fontFamily = PlusJakartaFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 36.sp,
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                                Text(
                                    text = "LOCKSCREEN GUIDE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    color = accent,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.7f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "DRAG / PINCH TO FRAME",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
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

        // ─── Collapsible LDSG Bottom Sheet ───
        VoidBottomControlSheet(
            sheetTitle = "PC → PHONE CROP SHEET",
            expanded = controlsExpanded,
            onExpandedChange = { controlsExpanded = it },
            progress = transferProgress,
            footerActions = {
                if (showApplyTargets) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        WallpaperTarget.entries.forEach { target ->
                            val shape = RoundedCornerShape(VoidDimens.ControlRadius)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(shape)
                                    .background(accent.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                                    .border(1.dp, accent.copy(alpha = 0.75f), shape)
                                    .clickable(enabled = fullBitmap != null && !isBusy) {
                                        showApplyTargets = false
                                        fullBitmap?.let { src ->
                                            val base = PhoneConverterEngine.convertToPhone(src, exportParams)
                                            val finalBmp = if (!crushBlacks) base else {
                                                BlackCrusherEngine.processBitmap(
                                                    base,
                                                    BlackCrushParams(blackCrushPercent = 28, contrastPercent = 115, brightnessPercent = 100, vignettePercent = 25),
                                                ).also { if (it !== base) base.recycle() }
                                            }
                                            onApply(finalBmp, target)
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(target.label, style = MaterialTheme.typography.labelSmall, color = accent)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    val shape = RoundedCornerShape(VoidDimens.ControlRadius)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(shape)
                            .background(accent)
                            .clickable(enabled = fullBitmap != null && !isBusy) {
                                showApplyTargets = !showApplyTargets
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Wallpaper, null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Text("Set on phone", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.Black)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(shape)
                            .background(VoidPalette.VoidCard, RoundedCornerShape(14.dp))
                            .border(1.dp, accent.copy(alpha = 0.65f), shape)
                            .clickable(enabled = fullBitmap != null && !isBusy) {
                                fullBitmap?.let { src ->
                                    val base = PhoneConverterEngine.convertToPhone(src, exportParams)
                                    val finalBmp = if (!crushBlacks) base else {
                                        BlackCrusherEngine.processBitmap(
                                            base,
                                            BlackCrushParams(blackCrushPercent = 28, contrastPercent = 115, brightnessPercent = 100, vignettePercent = 25),
                                        ).also { if (it !== base) base.recycle() }
                                    }
                                    onSave(finalBmp)
                                }
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Download, null, tint = accent, modifier = Modifier.size(16.dp))
                            Text("SAVE 9:16", style = MaterialTheme.typography.labelMedium, color = accent)
                        }
                    }
                }
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PhoneFitMode.entries.forEach { m ->
                        VoidChip(m.label, mode == m, accent) { mode = m }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PhoneRatioPreset.entries.forEach { p ->
                        VoidChip(p.label, preset == p, accent) { preset = p }
                    }
                    VoidChip(
                        label = if (crushBlacks) "AMOLED CRUSH: ON" else "AMOLED CRUSH",
                        selected = crushBlacks,
                        accent = accent,
                        onClick = { crushBlacks = !crushBlacks },
                    )
                }

                if (mode == PhoneFitMode.SMART_CROP) {
                    ConverterSlider(
                        label = "HORIZONTAL FRAME (L <-> R)",
                        valueLabel = "${(panX * 100).roundToInt()}%",
                        value = panX,
                        range = -1f..1f,
                        accent = accent,
                        onChange = { panX = it },
                    )
                }

                ConverterSlider(
                    label = "ZOOM",
                    valueLabel = String.format(Locale.US, "%.2fx", zoom),
                    value = zoom,
                    range = if (mode == PhoneFitMode.SMART_CROP) 1f..2.5f else 0.85f..1.8f,
                    accent = accent,
                    onChange = { zoom = it },
                )

                if (mode == PhoneFitMode.BLUR_CANVAS) {
                    ConverterSlider(
                        label = "AMBIENT BLUR",
                        valueLabel = "${blurIntensity.roundToInt()}",
                        value = blurIntensity,
                        range = 8f..48f,
                        accent = accent,
                        onChange = { blurIntensity = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun ConverterSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VoidPalette.VoidMuted)
            Text(valueLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = accent)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = VoidPalette.VoidBorder,
            ),
        )
    }
}
