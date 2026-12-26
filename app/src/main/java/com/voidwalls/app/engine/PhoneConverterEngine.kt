package com.voidwalls.app.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PhoneFitMode(val label: String, val subtitle: String) {
    SMART_CROP("CROP 9:16", "Drag & zoom to frame subject"),
    BLUR_CANVAS("BLUR FILL", "Full PC art + ambient blur"),
    AMOLED_FIT("AMOLED FIT", "Full PC art + pure #000000"),
}

enum class PhoneRatioPreset(val label: String, val widthRatio: Float, val heightRatio: Float) {
    STANDARD_9_16("9:16", 9f, 16f),
    MODERN_9_195("9:19.5", 9f, 19.5f),
    TALL_9_20("9:20", 9f, 20f),
}

data class CropRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
    fun toAndroidRect(): Rect = Rect(left, top, right, bottom)
}

data class PhoneConvertParams(
    val mode: PhoneFitMode = PhoneFitMode.SMART_CROP,
    val ratioPreset: PhoneRatioPreset = PhoneRatioPreset.TALL_9_20,
    val panX: Float = 0f, // -1f (left) .. +1f (right)
    val panY: Float = 0f, // -1f (top) .. +1f (bottom)
    val zoom: Float = 1f, // 1f .. 2.5f
    val blurIntensity: Int = 28, // 8 .. 50
    val targetWidth: Int = 1440,
)

object PhoneConverterEngine {
    fun targetDimensions(preset: PhoneRatioPreset, targetWidth: Int): Pair<Int, Int> {
        val w = targetWidth.coerceIn(720, 2160)
        val h = ((w * preset.heightRatio) / preset.widthRatio).roundToInt()
        return w to h
    }

    fun computeCropRect(
        srcWidth: Int,
        srcHeight: Int,
        targetAspect: Float, // width / height, e.g. 9 / 20 = 0.45
        panX: Float,
        panY: Float,
        zoom: Float,
    ): CropRect {
        val safeZoom = zoom.coerceIn(1f, 3f)
        val srcAspect = srcWidth.toFloat() / max(1, srcHeight)

        val baseCropW: Float
        val baseCropH: Float
        if (srcAspect > targetAspect) {
            baseCropH = srcHeight.toFloat()
            baseCropW = baseCropH * targetAspect
        } else {
            baseCropW = srcWidth.toFloat()
            baseCropH = baseCropW / targetAspect
        }

        val cropW = (baseCropW / safeZoom).roundToInt().coerceIn(1, srcWidth)
        val cropH = (baseCropH / safeZoom).roundToInt().coerceIn(1, srcHeight)

        val maxShiftX = ((srcWidth - cropW) * 0.5f).coerceAtLeast(0f)
        val maxShiftY = ((srcHeight - cropH) * 0.5f).coerceAtLeast(0f)

        val centerX = srcWidth * 0.5f + panX.coerceIn(-1f, 1f) * maxShiftX
        val centerY = srcHeight * 0.5f + panY.coerceIn(-1f, 1f) * maxShiftY

        val left = (centerX - cropW * 0.5f).roundToInt().coerceIn(0, max(0, srcWidth - cropW))
        val top = (centerY - cropH * 0.5f).roundToInt().coerceIn(0, max(0, srcHeight - cropH))

        return CropRect(left, top, left + cropW, top + cropH)
    }

    fun convertToPhone(source: Bitmap, params: PhoneConvertParams): Bitmap {
        val (outW, outH) = targetDimensions(params.ratioPreset, params.targetWidth)
        val targetAspect = outW.toFloat() / outH.toFloat()

        val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        when (params.mode) {
            PhoneFitMode.SMART_CROP -> {
                val srcRect = computeCropRect(
                    srcWidth = source.width,
                    srcHeight = source.height,
                    targetAspect = targetAspect,
                    panX = params.panX,
                    panY = params.panY,
                    zoom = params.zoom,
                ).toAndroidRect()
                canvas.drawBitmap(source, srcRect, Rect(0, 0, outW, outH), paint)
            }

            PhoneFitMode.BLUR_CANVAS -> {
                val bgCrop = computeCropRect(
                    srcWidth = source.width,
                    srcHeight = source.height,
                    targetAspect = targetAspect,
                    panX = params.panX,
                    panY = params.panY,
                    zoom = 1f,
                ).toAndroidRect()
                val blurredBg = createBlurredBackdrop(source, bgCrop, outW, outH, params.blurIntensity)
                canvas.drawBitmap(blurredBg, 0f, 0f, paint)
                blurredBg.recycle()

                // Subtle dark tint so foreground PC artwork pops cleanly
                canvas.drawColor(Color.argb(115, 0, 0, 0))
                drawContainedForeground(canvas, source, outW, outH, params.panY, params.zoom, paint)
            }

            PhoneFitMode.AMOLED_FIT -> {
                canvas.drawColor(Color.BLACK)
                drawContainedForeground(canvas, source, outW, outH, params.panY, params.zoom, paint)
            }
        }

        return result
    }

    private fun drawContainedForeground(
        canvas: Canvas,
        source: Bitmap,
        outW: Int,
        outH: Int,
        panY: Float,
        zoom: Float,
        paint: Paint,
    ) {
        val scale = (outW.toFloat() / max(1, source.width)) * zoom.coerceIn(0.85f, 1.8f)
        val drawW = source.width * scale
        val drawH = source.height * scale
        val left = (outW - drawW) * 0.5f
        val availableY = (outH - drawH) * 0.5f
        val top = availableY + panY.coerceIn(-1f, 1f) * availableY.coerceAtLeast(0f) * 0.65f
        canvas.drawBitmap(source, null, RectF(left, top, left + drawW, top + drawH), paint)
    }

    private fun createBlurredBackdrop(
        source: Bitmap,
        crop: Rect,
        outW: Int,
        outH: Int,
        radius: Int,
    ): Bitmap {
        val tinyW = 144
        val tinyH = max(144, (tinyW.toFloat() * outH / outW).roundToInt())
        val tiny = Bitmap.createBitmap(tinyW, tinyH, Bitmap.Config.ARGB_8888)
        val tinyCanvas = Canvas(tiny)
        tinyCanvas.drawBitmap(source, crop, Rect(0, 0, tinyW, tinyH), Paint(Paint.FILTER_BITMAP_FLAG))

        val blurredTiny = fastBoxBlur(tiny, radius.coerceIn(4, 36) / 2)
        if (blurredTiny !== tiny) tiny.recycle()

        val scaled = Bitmap.createScaledBitmap(blurredTiny, outW, outH, true)
        if (scaled !== blurredTiny) blurredTiny.recycle()
        return scaled
    }

    private fun fastBoxBlur(bitmap: Bitmap, radius: Int): Bitmap {
        if (radius < 1) return bitmap
        val w = bitmap.width
        val h = bitmap.height
        val src = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)
        val temp = IntArray(w * h)
        val dst = IntArray(w * h)
        val div = radius * 2 + 1

        // Horizontal pass
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (k in -radius..radius) {
                    val sx = (x + k).coerceIn(0, w - 1)
                    val px = src[row + sx]
                    rSum += (px ushr 16) and 0xFF
                    gSum += (px ushr 8) and 0xFF
                    bSum += px and 0xFF
                }
                temp[row + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
            }
        }

        // Vertical pass
        for (x in 0 until w) {
            for (y in 0 until h) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (k in -radius..radius) {
                    val sy = (y + k).coerceIn(0, h - 1)
                    val px = temp[sy * w + x]
                    rSum += (px ushr 16) and 0xFF
                    gSum += (px ushr 8) and 0xFF
                    bSum += px and 0xFF
                }
                dst[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(dst, 0, w, 0, 0, w, h)
        }
    }
}
