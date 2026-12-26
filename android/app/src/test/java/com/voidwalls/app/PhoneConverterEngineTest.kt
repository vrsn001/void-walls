package com.voidwalls.app

import com.voidwalls.app.engine.PhoneConverterEngine
import com.voidwalls.app.engine.PhoneRatioPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneConverterEngineTest {
    @Test
    fun `computeCropRect produces portrait crop centered and clamped for 4k landscape source`() {
        val centerCrop = PhoneConverterEngine.computeCropRect(
            srcWidth = 3840,
            srcHeight = 2160,
            targetAspect = 9f / 16f,
            panX = 0f,
            panY = 0f,
            zoom = 1f,
        )

        assertEquals(2160, centerCrop.height)
        assertEquals(1215, centerCrop.width)
        assertTrue(centerCrop.left > 0)
        assertTrue(centerCrop.right < 3840)

        val rightEdgeCrop = PhoneConverterEngine.computeCropRect(
            srcWidth = 3840,
            srcHeight = 2160,
            targetAspect = 9f / 16f,
            panX = 1f,
            panY = 0f,
            zoom = 1f,
        )
        assertEquals(3840, rightEdgeCrop.right)
    }

    @Test
    fun `targetDimensions produces portrait dimensions for all phone presets`() {
        PhoneRatioPreset.entries.forEach { preset ->
            val (w, h) = PhoneConverterEngine.targetDimensions(preset, 1440)
            assertEquals(1440, w)
            assertTrue("Expected portrait height > width for $preset", h > w)
        }
    }
}
