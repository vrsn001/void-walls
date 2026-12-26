package com.voidwalls.app.engine

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PaletteColor(
    val hex: String,
    val rgb: String,
    val hsl: String,
    val label: String,
    val isDark: Boolean,
    val luminance: Float,
    val argb: Int,
)

data class ExtractedPalette(
    val colors: List<PaletteColor>,
    val dominantHex: String,
)

enum class DotfileFormat(val label: String, val ext: String) {
    HYPRLAND("HYPRLAND", "conf"),
    KITTY("KITTY", "conf"),
    ALACRITTY("ALACRITTY", "toml"),
    PYWAL("PYWAL", "json"),
    WAYBAR("WAYBAR", "css"),
    CSS("CSS", "css"),
    HEX("HEX", "txt"),
    JSON("JSON", "json"),
}

data class AsciiSpan(
    val char: Char,
    val argb: Int,
)

data class AsciiResult(
    val text: String,
    val ansiText: String,
    val coloredRows: List<List<AsciiSpan>>,
    val width: Int,
    val height: Int,
)

object RiceForgeEngine {
    private const val RAMP = " .:-=+*#%@"

    fun extractPalette(bitmap: Bitmap): ExtractedPalette {
        val size = 64
        val scaled = Bitmap.createScaledBitmap(bitmap, size, size, true)
        val pixels = IntArray(size * size)
        scaled.getPixels(pixels, 0, size, 0, 0, size, size)
        if (scaled !== bitmap) scaled.recycle()
        return extractPaletteFromPixels(pixels)
    }

    fun extractPaletteFromPixels(pixels: IntArray): ExtractedPalette {
        data class Bucket(
            var rSum: Long = 0,
            var gSum: Long = 0,
            var bSum: Long = 0,
            var count: Int = 0,
        )

        val buckets = HashMap<Int, Bucket>()
        var i = 0
        while (i < pixels.size) {
            val px = pixels[i]
            i += 4
            val a = (px ushr 24) and 0xFF
            if (a < 128) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF

            val key = ((r shr 5) shl 6) or ((g shr 5) shl 3) or (b shr 5)
            val bucket = buckets.getOrPut(key) { Bucket() }
            bucket.rSum += r
            bucket.gSum += g
            bucket.bSum += b
            bucket.count++
        }

        if (buckets.isEmpty()) return fallbackPalette()

        val candidates = buckets.values.map { b ->
            val r = (b.rSum / b.count).toInt()
            val g = (b.gSum / b.count).toInt()
            val bl = (b.bSum / b.count).toInt()
            val lum = (0.299f * r + 0.587f * g + 0.114f * bl) / 255f
            val mx = max(r, max(g, bl)) / 255f
            val mn = min(r, min(g, bl)) / 255f
            val sat = if (mx == mn) 0f else (mx - mn) / (1f - abs(mx + mn - 1f)).coerceAtLeast(0.001f)
            Triple(Triple(r, g, bl), b.count, sat to lum)
        }.sortedByDescending { (_, count, satLum) ->
            count * (1f + satLum.first * 2.5f)
        }

        val picked = mutableListOf<Triple<Int, Int, Int>>()
        for ((rgb, _, _) in candidates) {
            val tooClose = picked.any { existing ->
                abs(existing.first - rgb.first) +
                    abs(existing.second - rgb.second) +
                    abs(existing.third - rgb.third) < 75
            }
            if (!tooClose) {
                picked.add(rgb)
                if (picked.size == 5) break
            }
        }
        for ((rgb, _, _) in candidates) {
            if (picked.size >= 5) break
            if (!picked.contains(rgb)) picked.add(rgb)
        }

        val labels = listOf("PRIMARY", "ACCENT", "SECONDARY", "SURFACE", "HIGHLIGHT")
        val colors = picked.mapIndexed { idx, (r, g, b) ->
            toPaletteColor(r, g, b, labels.getOrElse(idx) { "TONE_${idx + 1}" })
        }

        return ExtractedPalette(
            colors = colors,
            dominantHex = colors.firstOrNull()?.hex ?: "#00f0ff",
        )
    }

    fun generateAscii(bitmap: Bitmap, cols: Int = 60, invert: Boolean = false): AsciiResult {
        val aspect = bitmap.width.toFloat() / max(1, bitmap.height)
        val rows = max(12, ((cols / aspect) * 0.5f).roundToInt())
        val scaled = Bitmap.createScaledBitmap(bitmap, cols, rows, true)
        val pixels = IntArray(cols * rows)
        scaled.getPixels(pixels, 0, cols, 0, 0, cols, rows)
        if (scaled !== bitmap) scaled.recycle()
        return generateAsciiFromPixels(pixels, cols, rows, invert)
    }

    fun generateAsciiFromPixels(
        pixels: IntArray,
        cols: Int,
        rows: Int,
        invert: Boolean = false,
    ): AsciiResult {
        val ramp = if (invert) RAMP.reversed() else RAMP
        val rampLen = ramp.length
        val plain = StringBuilder()
        val ansi = StringBuilder()
        val coloredRows = ArrayList<List<AsciiSpan>>(rows)

        for (y in 0 until rows) {
            val spans = ArrayList<AsciiSpan>(cols)
            for (x in 0 until cols) {
                val px = pixels[y * cols + x]
                val a = (px ushr 24) and 0xFF
                if (a < 64) {
                    plain.append(' ')
                    ansi.append(' ')
                    spans.add(AsciiSpan(' ', 0xFF000000.toInt()))
                    continue
                }
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                val charIdx = ((lum / 255f) * (rampLen - 1)).toInt().coerceIn(0, rampLen - 1)
                val ch = ramp[charIdx]

                plain.append(ch)
                ansi.append("\u001B[38;2;").append(r).append(';').append(g).append(';').append(b).append('m').append(ch)
                spans.add(AsciiSpan(ch, (0xFF shl 24) or (r shl 16) or (g shl 8) or b))
            }
            plain.append('\n')
            ansi.append("\u001B[0m\n")
            coloredRows.add(spans)
        }

        return AsciiResult(
            text = plain.toString(),
            ansiText = ansi.toString(),
            coloredRows = coloredRows,
            width = cols,
            height = rows,
        )
    }

    fun formatDotfile(palette: ExtractedPalette, format: DotfileFormat, title: String): String {
        val c = palette.colors
        fun hex(idx: Int) = c.getOrElse(idx) { c.first() }.hex
        fun bare(idx: Int) = hex(idx).removePrefix("#")

        return when (format) {
            DotfileFormat.HYPRLAND -> buildString {
                appendLine("# VOID//WALLS Hyprland Colorway — $title")
                appendLine("\$void_primary = rgb(${bare(0)})")
                appendLine("\$void_accent = rgb(${bare(1)})")
                appendLine("\$void_secondary = rgb(${bare(2)})")
                appendLine("\$void_surface = rgb(${bare(3)})")
                appendLine("\$void_highlight = rgb(${bare(4)})")
                appendLine("general {")
                appendLine("    col.active_border = \$void_primary \$void_accent 45deg")
                appendLine("    col.inactive_border = \$void_surface")
                append("}")
            }

            DotfileFormat.KITTY -> buildString {
                appendLine("# VOID//WALLS Kitty Theme — $title")
                appendLine("foreground ${hex(4)}")
                appendLine("background #050508")
                appendLine("cursor ${hex(0)}")
                appendLine("selection_background ${hex(1)}")
                appendLine("color1 ${hex(1)}")
                appendLine("color2 ${hex(2)}")
                appendLine("color4 ${hex(0)}")
                append("color5 ${hex(4)}")
            }

            DotfileFormat.ALACRITTY -> buildString {
                appendLine("# VOID//WALLS Alacritty Colors — $title")
                appendLine("[colors.primary]")
                appendLine("background = \"#050508\"")
                appendLine("foreground = \"${hex(4)}\"")
                appendLine("[colors.cursor]")
                appendLine("cursor = \"${hex(0)}\"")
                appendLine("[colors.normal]")
                appendLine("cyan = \"${hex(0)}\"")
                appendLine("magenta = \"${hex(1)}\"")
                append("blue = \"${hex(2)}\"")
            }

            DotfileFormat.PYWAL -> buildString {
                appendLine("{")
                appendLine("  \"wallpaper\": \"$title\",")
                appendLine("  \"special\": { \"background\": \"#050508\", \"foreground\": \"${hex(4)}\", \"cursor\": \"${hex(0)}\" },")
                appendLine("  \"colors\": {")
                appendLine("    \"color0\": \"${hex(3)}\",")
                appendLine("    \"color1\": \"${hex(1)}\",")
                appendLine("    \"color2\": \"${hex(2)}\",")
                appendLine("    \"color4\": \"${hex(0)}\",")
                appendLine("    \"color7\": \"${hex(4)}\"")
                appendLine("  }")
                append("}")
            }

            DotfileFormat.WAYBAR -> buildString {
                appendLine("/* VOID//WALLS Waybar — $title */")
                appendLine("@define-color void_bg #050508;")
                appendLine("@define-color void_primary ${hex(0)};")
                appendLine("@define-color void_accent ${hex(1)};")
                appendLine("@define-color void_secondary ${hex(2)};")
                append("@define-color void_fg ${hex(4)};")
            }

            DotfileFormat.CSS -> buildString {
                appendLine(":root {")
                c.forEachIndexed { idx, col ->
                    appendLine("  --void-${col.label.lowercase()}: ${col.hex}; /* tone-${idx + 1} */")
                }
                append("}")
            }

            DotfileFormat.HEX -> c.joinToString("\n") { "${it.label}: ${it.hex}" }

            DotfileFormat.JSON -> buildString {
                appendLine("{")
                appendLine("  \"title\": \"${title.replace("\"", "")}\",")
                appendLine("  \"dominant\": \"${palette.dominantHex}\",")
                appendLine("  \"palette\": [${c.joinToString(", ") { "\"${it.hex}\"" }}]")
                append("}")
            }
        }
    }

    private fun toPaletteColor(r: Int, g: Int, b: Int, label: String): PaletteColor {
        val hex = "#%02x%02x%02x".format(r, g, b)
        val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val mx = max(rf, max(gf, bf))
        val mn = min(rf, min(gf, bf))
        val l = (mx + mn) / 2f
        val s: Float
        var h = 0f
        if (mx == mn) {
            s = 0f
        } else {
            val d = mx - mn
            s = if (l > 0.5f) d / (2f - mx - mn) else d / (mx + mn)
            h = when (mx) {
                rf -> (gf - bf) / d + (if (gf < bf) 6f else 0f)
                gf -> (bf - rf) / d + 2f
                else -> (rf - gf) / d + 4f
            } / 6f
        }
        return PaletteColor(
            hex = hex,
            rgb = "rgb($r, $g, $b)",
            hsl = "hsl(${(h * 360).roundToInt()}, ${(s * 100).roundToInt()}%, ${(l * 100).roundToInt()}%)",
            label = label,
            isDark = lum < 0.5f,
            luminance = lum,
            argb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b,
        )
    }

    private fun fallbackPalette(): ExtractedPalette {
        val colors = listOf(
            toPaletteColor(0, 240, 255, "PRIMARY"),
            toPaletteColor(255, 0, 127, "ACCENT"),
            toPaletteColor(168, 85, 247, "SECONDARY"),
            toPaletteColor(18, 18, 28, "SURFACE"),
            toPaletteColor(244, 244, 245, "HIGHLIGHT"),
        )
        return ExtractedPalette(colors, "#00f0ff")
    }
}
