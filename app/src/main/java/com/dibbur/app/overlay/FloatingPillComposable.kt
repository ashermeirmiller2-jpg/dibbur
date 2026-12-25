package com.dibbur.app.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dibbur.app.ui.components.DibburNibLogo
import com.dibbur.app.ui.theme.DibburColors
import com.dibbur.app.ui.theme.DibburSerifFamily
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Animated Dibbur floating pill with automatic Light & Dark Mode support and seamless
 * continuous forward-flowing sinusoidal waveforms (integer 2π harmonics — zero jump, zero reverse).
 */
@Composable
fun DibburFloatingPill(
    state: PillState,
    onLogoTap: () -> Unit,
    onCheckTap: () -> Unit,
    onCancelTap: () -> Unit,
    onErrorTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = DibburColors.current
    val pillBg = if (palette.isDark) Color(0xFF2E2D29) else Color(0xFFFCFBF7)

    val targetWidth = when (state) {
        is PillState.Idle -> 58.dp
        is PillState.Recording -> 240.dp
        is PillState.Transcribing -> 238.dp
        is PillState.Inserted -> 58.dp
        is PillState.MicDenied -> 208.dp
    }

    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "pill_width",
    )

    val isError = state is PillState.MicDenied
    val ringColor = if (isError) palette.crimsonError else palette.antiqueGold
    val capsuleShape = RoundedCornerShape(percent = 50)

    Box(
        modifier = modifier
            .height(58.dp)
            .width(animatedWidth)
            .shadow(
                elevation = 10.dp,
                shape = capsuleShape,
                ambientColor = palette.pillShadow,
                spotColor = palette.pillShadow,
            )
            .clip(capsuleShape)
            .background(pillBg)
            .padding(4.dp)
            .clip(capsuleShape)
            .border(
                width = 1.4.dp,
                color = ringColor,
                shape = capsuleShape,
            )
            .semantics {
                contentDescription = when (state) {
                    is PillState.Idle -> "Start dibbur voice dictation"
                    is PillState.Recording -> "Recording voice, tap check to transcribe"
                    is PillState.Transcribing -> "Transcribing with Parakeet"
                    is PillState.Inserted -> "Transcript inserted"
                    is PillState.MicDenied -> state.reason
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = state::class,
            transitionSpec = {
                (fadeIn(tween(190)) + scaleIn(initialScale = 0.92f, animationSpec = tween(190)))
                    .togetherWith(fadeOut(tween(130)) + scaleOut(targetScale = 0.94f, animationSpec = tween(130)))
            },
            label = "pill_inner_content",
        ) { stateClass ->
            when (stateClass) {
                PillState.Idle::class -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onLogoTap,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        DibburNibLogo(
                            size = 31.dp,
                            animated = true,
                            amplitude = 0.05f,
                        )
                    }
                }

                PillState.Recording::class -> {
                    val recState = state as? PillState.Recording ?: PillState.Recording()
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Left: Dibbur logo (tap to cancel recording)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onCancelTap),
                            contentAlignment = Alignment.Center,
                        ) {
                            DibburNibLogo(
                                size = 27.dp,
                                animated = true,
                                amplitude = recState.amplitude,
                            )
                        }

                        // Center: Continuous forward-flowing voice-reactive golden waveform
                        LiveGoldWaveform(
                            amplitude = recState.amplitude,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 4.dp),
                        )

                        // Right: Check (✓) button to stop & trigger Transcribing
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.goldTint)
                                .border(1.dp, palette.antiqueGold.copy(alpha = 0.55f), CircleShape)
                                .clickable(onClick = onCheckTap),
                            contentAlignment = Alignment.Center,
                        ) {
                            GoldCheckmarkCanvas(
                                progress = 1f,
                                modifier = Modifier.size(20.dp),
                                strokeWidthDp = 2.2f,
                                color = palette.antiqueGold,
                            )
                        }
                    }
                }

                PillState.Transcribing::class -> {
                    val tranState = state as? PillState.Transcribing ?: PillState.Transcribing()
                    val infinite = rememberInfiniteTransition(label = "transcribing_flow")
                    val dotPhase by infinite.animateFloat(
                        initialValue = 0f,
                        targetValue = 4f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1200, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "dot_phase",
                    )
                    // Exact 0..2π linear loop with integer multiplier -> seamless continuous forward flow
                    val wavePhase by infinite.animateFloat(
                        initialValue = 0f,
                        targetValue = (2.0 * PI).toFloat(),
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1000, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "shimmer_continuous_phase",
                    )
                    val dots = ".".repeat(dotPhase.toInt().coerceIn(0, 3))

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        DibburNibLogo(
                            size = 24.dp,
                            animated = true,
                            amplitude = 0.22f,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${tranState.label}$dots",
                            fontFamily = DibburSerifFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.5.sp,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        // Continuous forward-flowing mini gold wave beside "Transcribing..."
                        Canvas(modifier = Modifier.width(34.dp).height(18.dp)) {
                            val cy = size.height * 0.5f
                            val path = Path()
                            val steps = 32
                            for (i in 0..steps) {
                                val t = i.toFloat() / steps
                                val x = size.width * t
                                val env = sin(t * PI).toFloat()
                                val y = cy + sin(t * 3.0f * PI.toFloat() - wavePhase) * (size.height * 0.34f) * env
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(
                                path = path,
                                color = palette.antiqueGold,
                                style = Stroke(width = 2.2f, cap = StrokeCap.Round),
                            )
                        }
                    }
                }

                PillState.Inserted::class -> {
                    val checkProgress by animateFloatAsState(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                        label = "inserted_check",
                    )
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        GoldCheckmarkCanvas(
                            progress = checkProgress,
                            modifier = Modifier.size(26.dp),
                            strokeWidthDp = 2.6f,
                            color = palette.antiqueGold,
                        )
                    }
                }

                PillState.MicDenied::class -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(onClick = onErrorTap)
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "!",
                            fontFamily = DibburSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = palette.crimsonError,
                        )
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp),
                        ) {
                            drawLine(
                                color = palette.crimsonLine,
                                start = Offset(0f, size.height / 2f),
                                end = Offset(size.width, size.height / 2f),
                                strokeWidth = 2.6f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Voice-reactive golden sinusoidal waveform that flows continuously forward forever without
 * reversing or jumping — every harmonic uses an exact integer multiple of the 2π phase cycle.
 */
@Composable
fun LiveGoldWaveform(
    amplitude: Float,
    modifier: Modifier = Modifier,
) {
    val palette = DibburColors.current
    val smoothedAmp by animateFloatAsState(
        targetValue = amplitude.coerceIn(0.06f, 1f),
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "waveform_amp",
    )

    val infinite = rememberInfiniteTransition(label = "waveform_continuous")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_continuous_phase",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f
        val maxAmp = h * 0.36f * (0.28f + 0.72f * smoothedAmp)
        val path = Path()
        val samples = 80

        for (i in 0..samples) {
            val t = i.toFloat() / samples
            val x = t * w
            val dist = (t - 0.50f) / 0.30f
            val env = exp(-(dist * dist).toDouble()).toFloat() * sin(t * PI).toFloat()
            // Exact integer phase multiples (1x, 2x, 3x) => mathematically identical at 0 and 2π!
            val primary = sin(t * 4.5f * PI.toFloat() - phase)
            val harmonic = 0.28f * sin(t * 8.0f * PI.toFloat() - 2f * phase)
            val overtone = 0.12f * sin(t * 11.5f * PI.toFloat() - 3f * phase)
            val y = cy + (primary + harmonic + overtone) * maxAmp * env
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    palette.antiqueGold.copy(alpha = 0.55f),
                    palette.antiqueGold,
                    palette.antiqueGoldBright,
                    palette.antiqueGold.copy(alpha = 0.6f),
                ),
            ),
            style = Stroke(
                width = 2.6.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
fun GoldCheckmarkCanvas(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.4f,
    color: Color = DibburColors.current.antiqueGold,
) {
    Canvas(modifier = modifier) {
        val p1 = Offset(size.width * 0.16f, size.height * 0.52f)
        val p2 = Offset(size.width * 0.42f, size.height * 0.78f)
        val p3 = Offset(size.width * 0.86f, size.height * 0.24f)

        val path = Path().apply {
            moveTo(p1.x, p1.y)
            val seg1 = (progress / 0.42f).coerceIn(0f, 1f)
            lineTo(
                p1.x + (p2.x - p1.x) * seg1,
                p1.y + (p2.y - p1.y) * seg1,
            )
            if (progress > 0.42f) {
                val seg2 = ((progress - 0.42f) / 0.58f).coerceIn(0f, 1f)
                lineTo(
                    p2.x + (p3.x - p2.x) * seg2,
                    p2.y + (p3.y - p2.y) * seg2,
                )
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = strokeWidthDp.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
