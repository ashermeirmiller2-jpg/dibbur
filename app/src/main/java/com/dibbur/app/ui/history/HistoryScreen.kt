package com.dibbur.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dibbur.app.data.TranscriptEntity
import com.dibbur.app.overlay.DibburFloatingPill
import com.dibbur.app.overlay.PillState
import com.dibbur.app.ui.components.DibburNibLogo
import com.dibbur.app.ui.components.DibburWordmark
import com.dibbur.app.ui.theme.DibburColors
import com.dibbur.app.ui.theme.DibburSansFamily
import com.dibbur.app.ui.theme.DibburSerifFamily
import com.dibbur.app.ui.theme.ParchmentCanvas
import com.dibbur.app.update.UpdateStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    transcripts: List<TranscriptEntity>,
    searchQuery: String,
    pillState: PillState,
    updateStatus: UpdateStatus = UpdateStatus.Idle,
    hasOverlayPermission: Boolean = true,
    isAccessibilityEnabled: Boolean = true,
    onSearchQueryChange: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateBannerClick: () -> Unit = {},
    onCopyTranscript: (TranscriptEntity) -> Unit,
    onDeleteTranscript: (TranscriptEntity) -> Unit,
    onPillLogoTap: () -> Unit,
    onPillCheckTap: () -> Unit,
    onPillCancelTap: () -> Unit,
    onPillErrorTap: () -> Unit,
) {
    val palette = DibburColors.current

    ParchmentCanvas {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp),
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DibburWordmark(fontSize = 24.sp)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center,
                    ) {
                        DibburNibLogo(size = 30.dp, animated = false)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "History",
                    fontFamily = DibburSerifFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 36.sp,
                    color = palette.inkPrimary,
                )

                // Automatic GitHub update banner when a newer release is detected
                val bannerText = when (updateStatus) {
                    is UpdateStatus.UpdateAvailable -> "dibbur v${updateStatus.release.versionName} available • Tap to update"
                    is UpdateStatus.Downloading -> "Downloading update (${(updateStatus.progress * 100).roundToInt()}%)…"
                    is UpdateStatus.ReadyToInstall -> "Update ready (${updateStatus.versionLabel}) • Tap to install"
                    else -> null
                }
                if (bannerText != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.goldTint)
                            .border(1.dp, palette.antiqueGold.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onUpdateBannerClick)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = bannerText,
                            fontFamily = DibburSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = palette.inkPrimary,
                        )
                    }
                } else if (!hasOverlayPermission || !isAccessibilityEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.cardSurface)
                            .border(1.dp, palette.antiqueGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (!hasOverlayPermission) {
                                "Tap Settings to allow floating button over your keyboard"
                            } else {
                                "Tap Settings → Accessibility to auto-type above your keyboard"
                            },
                            fontFamily = DibburSansFamily,
                            fontSize = 12.5.sp,
                            color = palette.inkSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (transcripts.isEmpty() && searchQuery.isBlank()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(bottom = 96.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            DibburNibLogo(size = 90.dp, animated = true)
                            Spacer(modifier = Modifier.height(22.dp))
                            Text(
                                text = "No transcripts yet",
                                fontFamily = DibburSerifFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 24.sp,
                                color = palette.inkPrimary,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tap the pen below to dictate your first note.",
                                fontFamily = DibburSansFamily,
                                fontSize = 14.5.sp,
                                color = palette.inkSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.cardSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search transcripts",
                                    fontFamily = DibburSansFamily,
                                    fontSize = 15.sp,
                                    color = palette.inkMuted,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = DibburSansFamily,
                                    fontSize = 15.sp,
                                    color = palette.inkPrimary,
                                ),
                                cursorBrush = SolidColor(palette.antiqueGold),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (transcripts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No matching transcripts",
                                fontFamily = DibburSansFamily,
                                fontSize = 15.sp,
                                color = palette.inkSecondary,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(bottom = 112.dp),
                        ) {
                            items(transcripts, key = { it.id }) { item ->
                                TranscriptCard(
                                    item = item,
                                    onCopy = { onCopyTranscript(item) },
                                    onDelete = { onDeleteTranscript(item) },
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp),
            ) {
                DibburFloatingPill(
                    state = pillState,
                    onLogoTap = onPillLogoTap,
                    onCheckTap = onPillCheckTap,
                    onCancelTap = onPillCancelTap,
                    onErrorTap = onPillErrorTap,
                )
            }
        }
    }
}

@Composable
private fun TranscriptCard(
    item: TranscriptEntity,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = DibburColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.cardSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
            .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatTimeLabel(item.createdAtMillis),
                fontFamily = DibburSansFamily,
                fontSize = 12.5.sp,
                letterSpacing = 0.6.sp,
                color = palette.inkSecondary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy transcript",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete transcript",
                        tint = palette.inkMuted.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Always render mixed English/Yeshivish/Hebrew Left-to-Right with right-side punctuation
        Text(
            text = com.dibbur.app.asr.TextPostProcessor.formatLtrBiDi(item.text),
            style = TextStyle(
                fontFamily = DibburSerifFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                lineHeight = 25.sp,
                color = palette.inkPrimary,
                textDirection = TextDirection.Ltr,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 6.dp),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = formatDayLabel(item.createdAtMillis),
            fontFamily = DibburSansFamily,
            fontSize = 12.5.sp,
            color = palette.inkSecondary,
        )
    }
}

private fun formatTimeLabel(epochMs: Long): String {
    val fmt = SimpleDateFormat("h:mm a", Locale.US)
    return fmt.format(Date(epochMs)).uppercase(Locale.US)
}

private fun formatDayLabel(epochMs: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = epochMs }

    val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Today"
        sameYear && dayDiff == 1 -> "Yesterday"
        sameYear && dayDiff in 2..6 -> SimpleDateFormat("EEEE", Locale.US).format(Date(epochMs))
        else -> SimpleDateFormat("MMM d", Locale.US).format(Date(epochMs))
    }
}
