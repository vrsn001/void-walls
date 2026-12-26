package com.voidwalls.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voidwalls.app.R
import com.voidwalls.app.data.model.ColorwayTheme
import com.voidwalls.app.data.model.ThemeId
import com.voidwalls.app.data.model.VoidColorways

object VoidPalette {
    val VoidBlack = Color(0xFF000000)
    val VoidSurface = Color(0xFF08080D)
    val VoidCard = Color(0xFF0F1017)
    val VoidElevated = Color(0xFF161823)
    val VoidBorder = Color(0x1CFFFFFF)
    val VoidBorderStrong = Color(0x36FFFFFF)
    val VoidMuted = Color(0xFF838CA3)
    val VoidAmber = Color(0xFFFBBF24)
    val VoidRose = Color(0xFFF43F5E)
    val VoidEmerald = Color(0xFF4ADE80)
}

object VoidDimens {
    val CardRadius = 12.dp
    val ControlRadius = 10.dp
    val PillRadius = 8.dp
}

@OptIn(ExperimentalTextApi::class)
val JetBrainsMonoFamily = FontFamily(
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

@OptIn(ExperimentalTextApi::class)
val PlusJakartaFamily = FontFamily(
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(800)),
    ),
)

val LocalVoidColorway = staticCompositionLocalOf { VoidColorways.byId(ThemeId.CYAN_2077) }

private val VoidTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 17.sp,
        letterSpacing = 0.4.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = (-0.1).sp,
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.2.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
    ),
)

@Composable
fun VoidWallsTheme(
    themeId: ThemeId,
    content: @Composable () -> Unit,
) {
    val colorway: ColorwayTheme = VoidColorways.byId(themeId)
    val scheme = darkColorScheme(
        primary = colorway.accent,
        onPrimary = VoidPalette.VoidBlack,
        secondary = colorway.accent,
        background = VoidPalette.VoidBlack,
        onBackground = Color.White,
        surface = VoidPalette.VoidSurface,
        onSurface = Color.White,
        surfaceVariant = VoidPalette.VoidCard,
        onSurfaceVariant = VoidPalette.VoidMuted,
        outline = VoidPalette.VoidBorder,
    )

    CompositionLocalProvider(LocalVoidColorway provides colorway) {
        MaterialTheme(
            colorScheme = scheme,
            typography = VoidTypography,
            content = content,
        )
    }
}
