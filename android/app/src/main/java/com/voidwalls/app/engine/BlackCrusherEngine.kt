package com.voidwalls.app.engine

import android.graphics.Bitmap
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

data class BlackCrushParams(
    val blackCrushPercent: Int = 30,
    val contrastPercent: Int = 120,
    val brightnessPercent: Int = 100,
    val vignettePercent: Int = 40,
    val scanlines: Boolean = false,
)

object BlackCrusherEngine {
    fun processBitmap(source: Bitmap, params: BlackCrushParams): Bitmap {
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        val argbSource = if (source.config == Bitmap.Config.ARGB_8888) {
            source
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }
        argbSource.getPixels(pixels, 0, width, 0, 0, width, height)
        if (argbSource !== source) argbSource.recycle()

        crushPixels(pixels, width, height, params)

        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    fun crushPixels(
        pixels: IntArray,
        width: Int,
        height: Int,
        params: BlackCrushParams,
    ) {
        val contrast = params.contrastPercent / 100f
        val brightness = params.brightnessPercent / 100f
        val threshold = (params.blackCrushPercent.coerceIn(0, 100) / 100f) * 255f
        val vignetteStrength = params.vignettePercent.coerceIn(0, 100) / 100f

        val cx = width * 0.5f
        val cy = height * 0.5f
        val maxDist = max(1f, hypot(cx, cy))
        val innerR = maxDist * 0.30f

        for (y in 0 until height) {
            val scanlineDarken = if (params.scanlines && (y % 4 == 0)) 0.72f else 1f
            val rowOffset = y * width
            for (x in 0 until width) {
                val idx = rowOffset + x
                val px = pixels[idx]
                val a = (px ushr 24) and 0xFF
                var r = ((px ushr 16) and 0xFF).toFloat()
                var g = ((px ushr 8) and 0xFF).toFloat()
                var b = (px and 0xFF).toFloat()

                if (brightness != 1f) {
                    r *= brightness
                    g *= brightness
                    b *= brightness
                }
                if (contrast != 1f) {
                    r = (r - 128f) * contrast + 128f
                    g = (g - 128f) * contrast + 128f
                    b = (b - 128f) * contrast + 128f
                }

                r = r.coerceIn(0f, 255f)
                g = g.coerceIn(0f, 255f)
                b = b.coerceIn(0f, 255f)

                if (params.blackCrushPercent > 0) {
                    val lum = 0.299f * r + 0.587f * g + 0.114f * b
                    if (lum < threshold) {
                        pixels[idx] = (a shl 24)
                        continue
                    }
                }

                var factor = scanlineDarken
                if (vignetteStrength > 0f) {
                    val d = hypot(x - cx, y - cy)
                    if (d > innerR) {
                        val t = ((d - innerR) / (maxDist - innerR)).coerceIn(0f, 1f)
                        factor *= (1f - t * t * vignetteStrength * 0.85f)
                    }
                }

                val outR = (r * factor).roundToInt().coerceIn(0, 255)
                val outG = (g * factor).roundToInt().coerceIn(0, 255)
                val outB = (b * factor).roundToInt().coerceIn(0, 255)
                pixels[idx] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
            }
        }
    }
}
