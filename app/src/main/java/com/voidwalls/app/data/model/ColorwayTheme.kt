package com.voidwalls.app.data.model

import androidx.compose.ui.graphics.Color

enum class ThemeId(val storageKey: String) {
    CYAN_2077("cyan_2077"),
    MATRIX_GREEN("matrix_green"),
    AMBER_84("amber_84"),
    OUTRUN_MAGENTA("outrun_magenta"),
    BLOOD_REKT("blood_rekt");

    companion object {
        fun fromKey(key: String?): ThemeId =
            entries.firstOrNull { it.storageKey == key } ?: CYAN_2077
    }
}

data class ColorwayTheme(
    val id: ThemeId,
    val name: String,
    val code: String,
    val accent: Color,
    val dim: Color,
    val glow: Color,
    val tag: String,
    val desc: String,
)

object VoidColorways {
    val all: List<ColorwayTheme> = listOf(
        ColorwayTheme(
            id = ThemeId.CYAN_2077,
            name = "CYAN_2077",
            code = "#00f0ff",
            accent = Color(0xFF00F0FF),
            dim = Color(0x2600F0FF),
            glow = Color(0x7300F0FF),
            tag = "NEON_CYBER",
            desc = "Default Night City neon cyan",
        ),
        ColorwayTheme(
            id = ThemeId.MATRIX_GREEN,
            name = "MATRIX_GREEN",
            code = "#00ff66",
            accent = Color(0xFF00FF66),
            dim = Color(0x2600FF66),
            glow = Color(0x7300FF66),
            tag = "HACKER_VT",
            desc = "Phosphor terminal operator green",
        ),
        ColorwayTheme(
            id = ThemeId.AMBER_84,
            name = "AMBER_1984",
            code = "#ffb000",
            accent = Color(0xFFFFB000),
            dim = Color(0x26FFB000),
            glow = Color(0x73FFB000),
            tag = "RETRO_CRT",
            desc = "DEC VT220 mainframe amber",
        ),
        ColorwayTheme(
            id = ThemeId.OUTRUN_MAGENTA,
            name = "OUTRUN_PINK",
            code = "#ff007f",
            accent = Color(0xFFFF007F),
            dim = Color(0x26FF007F),
            glow = Color(0x73FF007F),
            tag = "SYNTHWAVE",
            desc = "Radical 80s arcade hot magenta",
        ),
        ColorwayTheme(
            id = ThemeId.BLOOD_REKT,
            name = "BLOOD_REKT",
            code = "#ff2a40",
            accent = Color(0xFFFF2A40),
            dim = Color(0x26FF2A40),
            glow = Color(0x73FF2A40),
            tag = "RED_ALERT",
            desc = "Hostile combat protocol red",
        ),
    )

    fun byId(id: ThemeId): ColorwayTheme = all.firstOrNull { it.id == id } ?: all.first()
}
