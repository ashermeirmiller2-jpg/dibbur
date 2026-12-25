package com.dibbur.app.ui.components

import androidx.compose.animation.core.Easing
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
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

private val SmoothSineEasing = Easing { t ->
    (0.5 - 0.5 * cos(t * PI)).toFloat()
}

/**
 * Renders the signature Dibbur calligraphy pen-nib icon with a golden sinusoidal waveform center slit.
 * When [animated] is true, the golden waveform flows forward and seamlessly reverses back to its
 * exact starting position with zero jump or reset.
 */
@Composable
fun DibburNibLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    isDark: Boolean = false,
    animated: Boolean = false,
    amplitude: Float = 0f,
    strokeScale: Float = 1f,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dibbur_nib_wave")
    // Ping-pong smoothly from -1.35 to +1.35 and reverse back so motion ends seamlessly where it starts
    val waveSwing by infiniteTransition.animateFloat(
        initialValue = -1.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = SmoothSineEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "nib_phase_reverse",
    )

    val breath by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = SmoothSineEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "nib_breath_reverse",
    )

    val outlineColor = if (isDark) DibburColors.IvoryLight else DibburColors.InkPrimary
    val goldStart = if (isDark) Color(0xFFD8B86A) else Color(0xFFC5A355)
    val goldEnd = if (isDark) Color(0xFFAE8A3E) else Color(0xFF9F7D38)

    Canvas(modifier = modifier.size(width = size * 0.68f, height = size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val strokeW = (w * 0.068f).coerceAtLeast(1.4f) * strokeScale

        // Left nib outer contour
        val leftNib = Path().apply {
            moveTo(w * 0.30f, h * 0.04f)
            cubicTo(
                w * 0.28f, h * 0.24f,
                w * 0.20f, h * 0.42f,
                w * 0.08f, h * 0.57f,
            )
            cubicTo(
                w * 0.25f, h * 0.70f,
                w * 0.38f, h * 0.83f,
                w * 0.44f, h * 0.96f,
            )
        }

        // Right nib outer contour
        val rightNib = Path().apply {
            moveTo(w * 0.70f, h * 0.04f)
            cubicTo(
                w * 0.72f, h * 0.24f,
                w * 0.80f, h * 0.42f,
                w * 0.92f, h * 0.57f,
            )
            cubicTo(
                w * 0.75f, h * 0.70f,
                w * 0.62f, h * 0.83f,
                w * 0.56f, h * 0.96f,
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

        // Center golden sinusoidal waveform slit (smoothly flowing forward & reversing)
        val wavePath = Path()
        val topY = h * 0.04f
        val botY = h * 0.96f
        val samples = 64
        val phaseShift = if (animated) waveSwing else 0.4f
        val dynamicBoost = if (animated) (breath + amplitude * 0.38f) else 1f
        val maxSwing = w * 0.22f * dynamicBoost

        for (i in 0..samples) {
            val t = i.toFloat() / samples
            val y = topY + (botY - topY) * t
            val centered = (t - 0.52f) / 0.145f
            val envelope = exp(-(centered * centered).toDouble()).toFloat()
            val oscillation = sin((t - 0.52f) * 24f + phaseShift)
            val x = cx + maxSwing * envelope * oscillation
            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }

        drawPath(
            path = wavePath,
            brush = Brush.verticalGradient(listOf(goldStart, goldEnd, goldStart)),
            style = Stroke(width = strokeW * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Editorial serif "dibbur" wordmark with the signature gold dot floating cleanly above the "i".
 */
@Composable
fun DibburWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 26.sp,
    isDark: Boolean = false,
) {
    val textColor = if (isDark) DibburColors.IvoryLight else DibburColors.InkPrimary
    val goldColor = if (isDark) DibburColors.AntiqueGoldBright else DibburColors.AntiqueGold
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
