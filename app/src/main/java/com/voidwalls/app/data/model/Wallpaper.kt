package com.voidwalls.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Wallpaper(
    val id: String,
    val path: String,
    val filename: String,
    val title: String,
    val category: String,
    val categoryLabel: String,
    val type: String,
    val format: String,
    val isVideo: Boolean = false,
    val sizeBytes: Long = 0L,
    val sizeFormatted: String = "",
    val width: Int? = null,
    val height: Int? = null,
    val resolution: String? = null,
    val resolutionBadge: String? = null,
    val rawUrl: String? = null,
    val cdnUrl: String? = null,
    val githubUrl: String? = null,
    val tags: List<String> = emptyList(),
    val source: String? = null,
    val sourceRepo: String? = null,
) {
    private val baseThumbPath: String
        get() = path.replace(Regex("\\.[^.]+$"), "")

    val thumbnailUrl: String
        get() = "https://voidwalls.vercel.app/thumbnails/$baseThumbPath.webp"

    val videoPreviewUrl: String
        get() = "https://voidwalls.vercel.app/thumbnails/$baseThumbPath.preview.mp4"

    val fullUrl: String
        get() = cdnUrl?.takeIf { it.isNotBlank() }
            ?: rawUrl?.takeIf { it.isNotBlank() }
            ?: "https://raw.githubusercontent.com/vrsn001/void-walls/main/$path"

    val githubBrowseUrl: String
        get() = githubUrl?.takeIf { it.isNotBlank() }
            ?: "https://github.com/vrsn001/void-walls/blob/main/$path"

    val isAnimated: Boolean
        get() = type == "animated"

    val isGif: Boolean
        get() = !isVideo && format.equals("GIF", ignoreCase = true)

    val isVertical: Boolean
        get() = category == "phone-vertical" ||
            category == "vertical" ||
            tags.any { it.equals("vertical", ignoreCase = true) } ||
            ((width ?: 0) > 0 && (height ?: 0) > (width ?: 0) * 1.3f)

    val canConvert: Boolean
        get() = !isVideo && !isGif
}
