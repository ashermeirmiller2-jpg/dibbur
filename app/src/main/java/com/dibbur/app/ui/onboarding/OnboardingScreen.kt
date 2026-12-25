package com.dibbur.app.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dibbur.app.asr.ModelStatus
import com.dibbur.app.overlay.GoldCheckmarkCanvas
import com.dibbur.app.ui.components.DibburNibLogo
import com.dibbur.app.ui.components.DibburWordmark
import com.dibbur.app.ui.theme.DibburColors
import com.dibbur.app.ui.theme.DibburSansFamily
import com.dibbur.app.ui.theme.DibburSerifFamily
import com.dibbur.app.ui.theme.parchmentPaperBackground
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    hasMicPermission: Boolean,
    hasOverlayPermission: Boolean,
    isAccessibilityEnabled: Boolean,
    modelStatus: ModelStatus,
    onRequestMic: () -> Unit,
    onConfigureKeyboardOverlay: () -> Unit,
    onDownloadModel: () -> Unit,
    onImportLocalModel: () -> Unit,
    onContinue: () -> Unit,
) {
    val keyboardOverlayReady = hasOverlayPermission && isAccessibilityEnabled

    Column(
        modifier = Modifier
            .fillMaxSize()
            .parchmentPaperBackground()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        DibburNibLogo(size = 64.dp, isDark = false, animated = true)
        Spacer(modifier = Modifier.height(8.dp))
        DibburWordmark(fontSize = 32.sp, isDark = false)

        Spacer(modifier = Modifier.height(18.dp))
        HorizontalDivider(color = DibburColors.DividerSubtle, thickness = 1.dp)
        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Welcome to dibbur",
            fontFamily = DibburSerifFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 31.sp,
            color = DibburColors.InkPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "A private, on-device voice transcription studio\nfor Yeshivish, Hebrew, and English.",
            fontFamily = DibburSansFamily,
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
            color = DibburColors.InkSecondary,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Card 1: Microphone Access
        OnboardingActionCard(
            icon = Icons.Outlined.Mic,
            title = "Microphone Access",
            subtitle = "Allow secure audio recording to transcribe your voice instantly",
            completed = hasMicPermission,
            onClick = onRequestMic,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Card 2: Keyboard Overlay & Accessibility Extension
        val kbSubtitle = when {
            keyboardOverlayReady -> "Floating button & direct dictation active above any keyboard"
            hasOverlayPermission -> "Overlay granted — tap to enable dibbur Accessibility for keyboard injection"
            else -> "Enable floating dictation directly above your keyboard in any app"
        }
        OnboardingActionCard(
            icon = Icons.Outlined.Keyboard,
            title = "Keyboard Extension",
            subtitle = kbSubtitle,
            completed = keyboardOverlayReady,
            onClick = onConfigureKeyboardOverlay,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Card 3: Download / Import Parakeet Model
        OnboardingModelCard(
            status = modelStatus,
            onDownload = onDownloadModel,
            onImportLocal = onImportLocalModel,
        )

        Spacer(modifier = Modifier.height(26.dp))

        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = DibburColors.InkPrimary,
                contentColor = Color.White,
            ),
        ) {
            Text(
                text = "Continue",
                fontFamily = DibburSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = Color.White,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "All voice data stays strictly on your device.",
            fontFamily = DibburSansFamily,
            fontSize = 12.5.sp,
            color = DibburColors.InkSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun OnboardingActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    completed: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DibburColors.CardCream)
            .border(1.dp, DibburColors.CardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(DibburColors.GoldTint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = DibburColors.AntiqueGold,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = DibburSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = DibburColors.InkPrimary,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                fontFamily = DibburSansFamily,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = DibburColors.InkSecondary,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        StatusRingIndicator(completed = completed)
    }
}

@Composable
private fun OnboardingModelCard(
    status: ModelStatus,
    onDownload: () -> Unit,
    onImportLocal: () -> Unit,
) {
    val isReady = status is ModelStatus.Ready
    val isDownloading = status is ModelStatus.Downloading

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DibburColors.CardCream)
            .border(1.dp, DibburColors.CardBorder, RoundedCornerShape(16.dp))
            .clickable(enabled = !isDownloading, onClick = onDownload)
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DibburColors.GoldTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = "Download Model",
                    tint = DibburColors.AntiqueGold,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Download Model",
                    fontFamily = DibburSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = DibburColors.InkPrimary,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Store the Parakeet model directly on your phone for offline privacy",
                    fontFamily = DibburSansFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = DibburColors.InkSecondary,
                )
            }
            if (isReady) {
                Spacer(modifier = Modifier.width(10.dp))
                StatusRingIndicator(completed = true)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (status) {
            is ModelStatus.Downloading -> {
                val dlMb = (status.downloadedBytes / (1024f * 1024f)).roundToInt()
                val totalMb = (status.totalBytes / (1024f * 1024f)).roundToInt().coerceAtLeast(1)
                GoldProgressBar(progress = status.progress)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (status.totalBytes > 1024L * 1024L) "$dlMb MB / $totalMb MB" else status.stage,
                        fontFamily = DibburSansFamily,
                        fontSize = 12.sp,
                        color = DibburColors.InkSecondary,
                    )
                    Text(
                        text = "${(status.progress * 100).roundToInt()}%",
                        fontFamily = DibburSansFamily,
                        fontSize = 12.sp,
                        color = DibburColors.AntiqueGold,
                    )
                }
            }

            is ModelStatus.Ready -> {
                val mb = (status.files.totalSizeBytes / (1024f * 1024f)).roundToInt()
                GoldProgressBar(progress = 1f)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${status.modelLabel} • ${mb} MB installed",
                    fontFamily = DibburSansFamily,
                    fontSize = 12.sp,
                    color = DibburColors.AntiqueGold,
                )
            }

            is ModelStatus.Error -> {
                GoldProgressBar(progress = 0f)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${status.message} — tap to retry",
                    fontFamily = DibburSansFamily,
                    fontSize = 12.sp,
                    color = DibburColors.CrimsonError,
                )
            }

            ModelStatus.NotInstalled -> {
                GoldProgressBar(progress = 0f)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Parakeet Epoch 1.5 • Tap to install",
                        fontFamily = DibburSansFamily,
                        fontSize = 12.sp,
                        color = DibburColors.InkSecondary,
                    )
                    Text(
                        text = "Import local file",
                        fontFamily = DibburSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = DibburColors.AntiqueGold,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable(onClick = onImportLocal),
                    )
                }
            }
        }
    }
}

@Composable
private fun GoldProgressBar(progress: Float) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = DibburColors.GoldTrackBg,
            size = size,
            cornerRadius = radius,
        )
        if (progress > 0f) {
            drawRoundRect(
                color = DibburColors.AntiqueGold,
                size = Size(size.width * progress.coerceIn(0f, 1f), size.height),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun StatusRingIndicator(completed: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (completed) DibburColors.GoldTint else Color.Transparent)
            .border(
                width = 1.5.dp,
                color = if (completed) DibburColors.AntiqueGold else DibburColors.CardBorder,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (completed) {
            GoldCheckmarkCanvas(
                progress = 1f,
                modifier = Modifier.size(13.dp),
                strokeWidthDp = 2f,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .border(1.2.dp, DibburColors.AntiqueGold.copy(alpha = 0.6f), CircleShape),
            )
        }
    }
}
