package com.dibbur.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dibbur.app.ui.theme.DibburColors
import com.dibbur.app.ui.theme.DibburSerifFamily
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Renders the signature Dibbur calligraphy pen-nib icon with a golden sinusoidal waveform center slit.
 * - The golden center slit terminates strictly inside the nib blades so it never protrudes at the tip.
 * - When [animated] is true, the wave flows continuously in one direction using an exact 2π-periodic
 *   harmonic phase (zero jump, zero reversal).
 */
@Composable
fun DibburNibLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    isDark: Boolean = DibburColors.current.isDark,
    animated: Boolean = false,
    amplitude: Float = 0f,
    strokeScale: Float = 1f,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dibbur_nib_flow")
    // Exact 0..2π linear cycle with integer multiplier (1 * phase) -> C∞ continuous forward flow
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "nib_phase_continuous",
    )

    val outlineColor = if (isDark) DibburColors.IvoryLight else Color(0xFF1A1918)
    val goldStart = if (isDark) Color(0xFFDFBE74) else Color(0xFFC5A355)
    val goldEnd = if (isDark) Color(0xFFB38E42) else Color(0xFF9F7D38)

    Canvas(modifier = modifier.size(width = size * 0.68f, height = size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val strokeW = (w * 0.068f).coerceAtLeast(1.4f) * strokeScale

        // Left nib outer contour (extends cleanly down to h * 0.96f)
        val leftNib = Path().apply {
            moveTo(w * 0.30f, h * 0.04f)
            cubicTo(
                w * 0.28f, h * 0.24f,
                w * 0.20f, h * 0.42f,
                w * 0.08f, h * 0.57f,
            )
            cubicTo(
                w * 0.25f, h * 0.70f,
                w * 0.375f, h * 0.83f,
                w * 0.435f, h * 0.96f,
            )
        }

        // Right nib outer contour (mirror symmetry)
        val rightNib = Path().apply {
            moveTo(w * 0.70f, h * 0.04f)
            cubicTo(
                w * 0.72f, h * 0.24f,
                w * 0.80f, h * 0.42f,
                w * 0.92f, h * 0.57f,
            )
            cubicTo(
                w * 0.75f, h * 0.70f,
                w * 0.625f, h * 0.83f,
                w * 0.565f, h * 0.96f,
            )
        }

        drawPath(
            path = leftNib,
            color = outlineColor,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt, join = StrokeJoin.Miter),
        )
        drawPath(
            path = rightNib,
            color = outlineColor,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt, join = StrokeJoin.Miter),
        )

        // Center golden waveform slit — strictly contained inside [0.06h .. 0.90h] with Butt cap so
        // it NEVER sticks out the bottom of the nib!
        val wavePath = Path()
        val topY = h * 0.06f
        val botY = h * 0.90f
        val samples = 72
        val activePhase = if (animated) phase else 0.4f
        val dynamicBoost = if (animated) (1.0f + amplitude * 0.34f) else 1.0f
        val maxSwing = w * 0.21f * dynamicBoost

        for (i in 0..samples) {
            val t = i.toFloat() / samples
            val y = topY + (botY - topY) * t
            // Smooth Gaussian window strictly damped to 0 near top and bottom straight stems
            val centered = (t - 0.50f) / 0.135f
            val rawEnv = exp(-(centered * centered).toDouble()).toFloat()
            val edgeTaper = sin(t * PI).toFloat().let { it * it }
            val envelope = if (t < 0.16f || t > 0.84f) 0f else rawEnv * edgeTaper
            // Exact integer multiplier (1 * activePhase) guarantees seamless infinite forward flow
            val oscillation = sin((t - 0.50f) * 22f - activePhase)
            val x = cx + maxSwing * envelope * oscillation
            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }

        drawPath(
            path = wavePath,
            brush = Brush.verticalGradient(listOf(goldStart, goldEnd, goldStart)),
            style = Stroke(width = strokeW * 1.0f, cap = StrokeCap.Butt, join = StrokeJoin.Round),
        )
    }
}

/**
 * Editorial serif "dibbur" wordmark with the signature antique-gold dot cleanly above the "i".
 */
@Composable
fun DibburWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 26.sp,
    isDark: Boolean = DibburColors.current.isDark,
) {
    val textColor = if (isDark) DibburColors.IvoryLight else Color(0xFF1A1918)
    val goldColor = if (isDark) Color(0xFFDFBE74) else Color(0xFFB8964D)
    val wordStyle = TextStyle(
        fontFamily = DibburSerifFamily,
        fontWeight = FontWeight.Medium,
        fontSize = fontSize,
        color = textColor,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "d", style = wordStyle)
        Box(contentAlignment = Alignment.TopCenter) {
            Text(text = "ı", style = wordStyle)
            Canvas(
                modifier = Modifier.size(
                    width = (fontSize.value * 0.28f).dp,
                    height = (fontSize.value * 0.36f).dp,
                ),
            ) {
                drawCircle(
                    color = goldColor,
                    radius = size.width * 0.27f,
                    center = Offset(size.width * 0.50f, size.height * 0.42f),
                )
            }
        }
        Text(text = "bbur", style = wordStyle)
    }
}
