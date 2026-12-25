package com.dibbur.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dibbur.app.R
import kotlin.random.Random

object DibburColors {
    val ParchmentBg = Color(0xFFF7F4EC)
    val CardCream = Color(0xFFFCFBF7)
    val CardBorder = Color(0xFFE5DFD2)
    val DividerSubtle = Color(0xFFEBE5D8)
    val InkPrimary = Color(0xFF1A1918)
    val InkSecondary = Color(0xFF6B655D)
    val InkMuted = Color(0xFF948D82)
    val AntiqueGold = Color(0xFFB8964D)
    val AntiqueGoldBright = Color(0xFFC9A75C)
    val GoldTrackBg = Color(0xFFEAE3D2)
    val GoldTint = Color(0xFFF5EFE0)
    val CrimsonError = Color(0xFF9E2A2B)
    val CrimsonLine = Color(0xFFD6A5A5)
    val CrimsonBg = Color(0xFFFDF2F2)
    val CharcoalDark = Color(0xFF2D2C29)
    val IvoryLight = Color(0xFFEBE6DA)
    val PillShadow = Color(0x281A1918)
}

val DibburSerifFamily = FontFamily(
    Font(R.font.lora_regular, FontWeight.Normal),
    Font(R.font.lora_medium, FontWeight.Medium),
    Font(R.font.lora_medium, FontWeight.SemiBold),
    Font(R.font.lora_medium, FontWeight.Bold),
)

val DibburSansFamily = FontFamily.SansSerif

private val DibburColorScheme = lightColorScheme(
    primary = DibburColors.InkPrimary,
    onPrimary = Color.White,
    secondary = DibburColors.AntiqueGold,
    onSecondary = Color.White,
    background = DibburColors.ParchmentBg,
    onBackground = DibburColors.InkPrimary,
    surface = DibburColors.CardCream,
    onSurface = DibburColors.InkPrimary,
    surfaceVariant = DibburColors.ParchmentBg,
    onSurfaceVariant = DibburColors.InkSecondary,
    outline = DibburColors.CardBorder,
    error = DibburColors.CrimsonError,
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
fun DibburTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DibburColorScheme,
        typography = DibburTypography,
        content = content,
    )
}

/**
 * Draws the subtle organic handmade-paper grain seen across the Dibbur reference screens.
 */
fun Modifier.parchmentPaperBackground(): Modifier = this.drawBehind {
    drawRect(color = DibburColors.ParchmentBg)
    val rng = Random(420613)
    val fiberCount = 65
    for (i in 0 until fiberCount) {
        val x = rng.nextFloat() * size.width
        val y = rng.nextFloat() * size.height
        val len = 3f + rng.nextFloat() * 8f
        val angle = rng.nextFloat() * 3.14159f
        val dx = kotlin.math.cos(angle) * len
        val dy = kotlin.math.sin(angle) * len
        drawLine(
            color = Color(0x0D6B655D),
            start = Offset(x, y),
            end = Offset(x + dx, y + dy),
            strokeWidth = 1.1f,
        )
    }
}
