package com.voidwalls.app

import com.voidwalls.app.data.model.Wallpaper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperModelTest {
    @Test
    fun `static wallpaper derives thumbnail and github raw fallback when rawUrl and cdnUrl are omitted`() {
        val w = Wallpaper(
            id = "wall-1",
            path = "abstract/sample_wall.png",
            filename = "sample_wall.png",
            title = "Sample Wall",
            category = "abstract",
            categoryLabel = "Abstract",
            type = "static",
            format = "PNG",
            width = 3840,
            height = 2160,
        )

        assertEquals(
            "https://voidwalls.vercel.app/thumbnails/abstract/sample_wall.webp",
            w.thumbnailUrl,
        )
        assertEquals(
            "https://raw.githubusercontent.com/vrsn001/void-walls/main/abstract/sample_wall.png",
            w.fullUrl,
        )
        assertFalse(w.isVertical)
        assertTrue(w.canConvert)
    }

    @Test
    fun `vertical wallpaper is detected by category, tag, or aspect ratio`() {
        val byAspect = Wallpaper(
            id = "v-1",
            path = "misc/tall.jpg",
            filename = "tall.jpg",
            title = "Tall",
            category = "misc",
            categoryLabel = "Misc",
            type = "static",
            format = "JPG",
            width = 1080,
            height = 1920,
        )
        val byTag = byAspect.copy(width = 1920, height = 1080, tags = listOf("vertical"))
        val byCategory = byAspect.copy(width = null, height = null, category = "vertical")

        assertTrue(byAspect.isVertical)
        assertTrue(byTag.isVertical)
        assertTrue(byCategory.isVertical)
    }

    @Test
    fun `video wallpaper derives preview mp4 and disables image format conversion`() {
        val video = Wallpaper(
            id = "wall-68",
            path = "animated/totoro.mp4",
            filename = "totoro.mp4",
            title = "Totoro",
            category = "animated",
            categoryLabel = "Animated",
            type = "animated",
            format = "MP4",
            isVideo = true,
            cdnUrl = "https://raw.githubusercontent.com/vrsn001/void-walls/main/animated/totoro.mp4",
        )

        assertEquals(
            "https://voidwalls.vercel.app/thumbnails/animated/totoro.preview.mp4",
            video.videoPreviewUrl,
        )
        assertTrue(video.isAnimated)
        assertFalse(video.canConvert)
    }
}
