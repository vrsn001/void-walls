package com.voidwalls.app

import com.voidwalls.app.engine.BlackCrushParams
import com.voidwalls.app.engine.BlackCrusherEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class BlackCrusherEngineTest {
    @Test
    fun `dark pixels below luminance threshold crush to pure black while bright pixels survive`() {
        val darkGray = (0xFF shl 24) or (20 shl 16) or (20 shl 8) or 20
        val brightCyan = (0xFF shl 24) or (0 shl 16) or (240 shl 8) or 255
        val pixels = intArrayOf(darkGray, brightCyan)

        BlackCrusherEngine.crushPixels(
            pixels = pixels,
            width = 2,
            height = 1,
            params = BlackCrushParams(
                blackCrushPercent = 30,
                contrastPercent = 100,
                brightnessPercent = 100,
                vignettePercent = 0,
                scanlines = false,
            ),
        )

        assertEquals(0xFF000000.toInt(), pixels[0])
        assertEquals(brightCyan, pixels[1])
    }

    @Test
    fun `zero black crush preserves dark pixels when filters are neutral`() {
        val darkGray = (0xFF shl 24) or (20 shl 16) or (20 shl 8) or 20
        val pixels = intArrayOf(darkGray)

        BlackCrusherEngine.crushPixels(
            pixels = pixels,
            width = 1,
            height = 1,
            params = BlackCrushParams(
                blackCrushPercent = 0,
                contrastPercent = 100,
                brightnessPercent = 100,
                vignettePercent = 0,
                scanlines = false,
            ),
        )

        assertEquals(darkGray, pixels[0])
    }
}
