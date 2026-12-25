package com.dibbur.app.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dibbur.app.R

@Immutable
data class DibburPalette(
    val isDark: Boolean,
    val parchmentBg: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val dividerSubtle: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val antiqueGold: Color,
    val antiqueGoldBright: Color,
    val goldTrackBg: Color,
    val goldTint: Color,
    val crimsonError: Color,
    val crimsonLine: Color,
    val crimsonBg: Color,
    val primaryButtonBg: Color,
    val primaryButtonText: Color,
    val pillShadow: Color,
)

val LightDibburPalette = DibburPalette(
    isDark = false,
    parchmentBg = Color(0xFFF6F2E8),
    cardSurface = Color(0xE8FCFBF7), // Slightly translucent so parchment grain subtly breathes through
    cardBorder = Color(0xFFE3DDD0),
    dividerSubtle = Color(0xFFE8E2D4),
    inkPrimary = Color(0xFF1A1918),
    inkSecondary = Color(0xFF6B655D),
    inkMuted = Color(0xFF948D82),
    antiqueGold = Color(0xFFB8964D),
    antiqueGoldBright = Color(0xFFC9A75C),
    goldTrackBg = Color(0xFFE7DFCE),
    goldTint = Color(0xFFF5EFE0),
    crimsonError = Color(0xFF9E2A2B),
    crimsonLine = Color(0xFFD6A5A5),
    crimsonBg = Color(0xFFFDF2F2),
    primaryButtonBg = Color(0xFF1A1918),
    primaryButtonText = Color.White,
    pillShadow = Color(0x2B1A1918),
)

val DarkDibburPalette = DibburPalette(
    isDark = true,
    parchmentBg = Color(0xFF282724),
    cardSurface = Color(0xE033312D),
    cardBorder = Color(0xFF47443E),
    dividerSubtle = Color(0xFF3E3B36),
    inkPrimary = Color(0xFFEBE6DA),
    inkSecondary = Color(0xFFB0A99D),
    inkMuted = Color(0xFF837D73),
    antiqueGold = Color(0xFFC9A75C),
    antiqueGoldBright = Color(0xFFDFBE74),
    goldTrackBg = Color(0xFF454037),
    goldTint = Color(0xFF3A352A),
    crimsonError = Color(0xFFE06C6E),
    crimsonLine = Color(0xFF9E5A5B),
    crimsonBg = Color(0xFF3A2525),
    primaryButtonBg = Color(0xFFEBE6DA),
    primaryButtonText = Color(0xFF1A1918),
    pillShadow = Color(0x66000000),
)

val LocalDibburPalette = staticCompositionLocalOf { LightDibburPalette }

object DibburColors {
    val current: DibburPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalDibburPalette.current

    // Static reference tokens for non-composable contexts if needed
    val IvoryLight = Color(0xFFEBE6DA)
    val CharcoalDark = Color(0xFF2D2C29)
}

val DibburSerifFamily = FontFamily(
    Font(R.font.lora_regular, FontWeight.Normal),
    Font(R.font.lora_medium, FontWeight.Medium),
    Font(R.font.lora_medium, FontWeight.SemiBold),
    Font(R.font.lora_medium, FontWeight.Bold),
)

val DibburSansFamily = FontFamily.SansSerif

private val DibburLightScheme = lightColorScheme(
    primary = LightDibburPalette.primaryButtonBg,
    onPrimary = LightDibburPalette.primaryButtonText,
    secondary = LightDibburPalette.antiqueGold,
    onSecondary = Color.White,
    background = LightDibburPalette.parchmentBg,
    onBackground = LightDibburPalette.inkPrimary,
    surface = LightDibburPalette.cardSurface,
    onSurface = LightDibburPalette.inkPrimary,
    surfaceVariant = LightDibburPalette.parchmentBg,
    onSurfaceVariant = LightDibburPalette.inkSecondary,
    outline = LightDibburPalette.cardBorder,
    error = LightDibburPalette.crimsonError,
    onError = Color.White,
)

private val DibburDarkScheme = darkColorScheme(
    primary = DarkDibburPalette.primaryButtonBg,
    onPrimary = DarkDibburPalette.primaryButtonText,
    secondary = DarkDibburPalette.antiqueGold,
    onSecondary = Color(0xFF1A1918),
    background = DarkDibburPalette.parchmentBg,
    onBackground = DarkDibburPalette.inkPrimary,
    surface = DarkDibburPalette.cardSurface,
    onSurface = DarkDibburPalette.inkPrimary,
    surfaceVariant = DarkDibburPalette.parchmentBg,
    onSurfaceVariant = DarkDibburPalette.inkSecondary,
    outline = DarkDibburPalette.cardBorder,
    error = DarkDibburPalette.crimsonError,
    onError = Color.White,
)

private val DibburTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = DibburSerifFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = DibburSerifFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = DibburSerifFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = DibburSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = DibburSerifFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = DibburSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = DibburSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    ),
)

@Composable
fun DibburTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkDibburPalette else LightDibburPalette
    val scheme = if (darkTheme) DibburDarkScheme else DibburLightScheme
    CompositionLocalProvider(LocalDibburPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = DibburTypography,
            content = content,
        )
    }
}

/**
 * Full-bleed studio-rendered realistic handmade parchment paper canvas (switches automatically
 * between warm ivory cotton rag parchment in Light Mode and matte charcoal cotton paper in Dark Mode).
 */
@Composable
fun ParchmentCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = DibburColors.current
    val bgRes = if (palette.isDark) R.drawable.parchment_bg_dark else R.drawable.parchment_bg_light

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.parchmentBg),
    ) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        content()
    }
}
