package com.voidwalls.app

import com.voidwalls.app.engine.DotfileFormat
import com.voidwalls.app.engine.RiceForgeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiceForgeEngineTest {
    @Test
    fun `extractPaletteFromPixels picks dominant tones and formats hyprland config`() {
        val cyan = (0xFF shl 24) or (0 shl 16) or (240 shl 8) or 255
        val magenta = (0xFF shl 24) or (255 shl 16) or (0 shl 8) or 127
        val pixels = IntArray(64 * 64) { idx -> if (idx % 3 == 0) magenta else cyan }

        val palette = RiceForgeEngine.extractPaletteFromPixels(pixels)
        assertTrue(palette.colors.isNotEmpty())
        assertTrue(palette.dominantHex.startsWith("#"))

        val hypr = RiceForgeEngine.formatDotfile(palette, DotfileFormat.HYPRLAND, "Cyber Grid")
        assertTrue(hypr.contains("col.active_border"))
        assertTrue(hypr.contains("Cyber Grid"))
    }

    @Test
    fun `generateAsciiFromPixels builds expected grid dimensions and ANSI escape codes`() {
        val white = (0xFF shl 24) or (255 shl 16) or (255 shl 8) or 255
        val black = (0xFF shl 24)
        val pixels = intArrayOf(
            black, white, black, white,
            white, black, white, black,
        )

        val ascii = RiceForgeEngine.generateAsciiFromPixels(pixels, cols = 4, rows = 2)
        assertEquals(4, ascii.width)
        assertEquals(2, ascii.height)
        assertEquals(2, ascii.coloredRows.size)
        assertTrue(ascii.ansiText.contains("\u001B[38;2;255;255;255m"))
    }
}
