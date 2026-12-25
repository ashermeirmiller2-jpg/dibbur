package com.dibbur.app.ui.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dibbur.app.BuildConfig
import com.dibbur.app.asr.ModelStatus
import com.dibbur.app.data.DibburSettings
import com.dibbur.app.data.DictionaryEntryEntity
import com.dibbur.app.data.LanguageMode
import com.dibbur.app.overlay.GoldCheckmarkCanvas
import com.dibbur.app.ui.components.DibburNibLogo
import com.dibbur.app.ui.components.DibburWordmark
import com.dibbur.app.ui.theme.DibburColors
import com.dibbur.app.ui.theme.DibburSansFamily
import com.dibbur.app.ui.theme.DibburSerifFamily
import com.dibbur.app.ui.theme.ParchmentCanvas
import com.dibbur.app.update.UpdateStatus
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: DibburSettings,
    dictionary: List<DictionaryEntryEntity>,
    modelStatus: ModelStatus,
    updateStatus: UpdateStatus,
    hasOverlayPermission: Boolean,
    isAccessibilityEnabled: Boolean,
    isOverlayRunning: Boolean,
    onBack: () -> Unit,
    onLanguageModeChange: (LanguageMode) -> Unit,
    onAutoPunctuationChange: (Boolean) -> Unit,
    onHapticFeedbackChange: (Boolean) -> Unit,
    onAddDictionaryEntry: (String, String) -> Unit,
    onDeleteDictionaryEntry: (Long) -> Unit,
    onDownloadModelFromUrl: (String) -> Unit,
    onImportLocalModel: () -> Unit,
    onDeleteModel: () -> Unit,
    onToggleOverlayEnabled: (Boolean) -> Unit,
    onToggleShowOnlyWithKeyboard: (Boolean) -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenDriveUpdatesFolder: () -> Unit,
    onCheckUpdateFromUrl: (String) -> Unit,
    onInstallLocalApk: () -> Unit,
    onInstallReadyApk: () -> Unit,
    onResetUpdateStatus: () -> Unit,
    onToggleSaveAudio: (Boolean) -> Unit,
    onExportPlainText: () -> Unit,
    onExportMarkdown: () -> Unit,
    onClearHistory: () -> Unit,
) {
    val palette = DibburColors.current
    val dialogSurface = if (palette.isDark) Color(0xFF32302C) else Color(0xFFFCFBF7)

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showDictionaryDialog by remember { mutableStateOf(false) }
    var showModelDialog by remember { mutableStateOf(false) }
    var showOverlayDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    ParchmentCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.antiqueGold,
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DibburWordmark(fontSize = 24.sp)
                    DibburNibLogo(size = 24.dp, animated = false)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Settings",
                fontFamily = DibburSerifFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 36.sp,
                color = palette.inkPrimary,
            )

            Spacer(modifier = Modifier.height(18.dp))

            SettingsSectionCard(title = "Transcription") {
                SettingsNavRow(
                    title = "Language Mode",
                    subtitle = settings.languageMode.displayName,
                    onClick = { showLanguageDialog = true },
                )
                HorizontalDivider(color = palette.dividerSubtle)
                SettingsToggleRow(
                    title = "Auto-Punctuation",
                    subtitle = "Automatic punctuation & paragraphing",
                    checked = settings.autoPunctuation,
                    onCheckedChange = onAutoPunctuationChange,
                )
                HorizontalDivider(color = palette.dividerSubtle)
                SettingsNavRow(
                    title = "Custom Dictionary",
                    subtitle = if (dictionary.isEmpty()) {
                        "Names, terms & custom spellings"
                    } else {
                        "${dictionary.size} custom Yeshivish/Hebrew terms"
                    },
                    onClick = { showDictionaryDialog = true },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsSectionCard(title = "System") {
                SettingsToggleRow(
                    title = "Haptic Feedback",
                    subtitle = "Tactile feedback during recording",
                    checked = settings.hapticFeedback,
                    onCheckedChange = onHapticFeedbackChange,
                )
                HorizontalDivider(color = palette.dividerSubtle)

                val modelSubtitle = when (modelStatus) {
                    is ModelStatus.Ready -> {
                        val mb = (modelStatus.files.totalSizeBytes / (1024f * 1024f)).roundToInt()
                        "${mb}MB • Up to date"
                    }
                    is ModelStatus.Downloading -> {
                        val pct = (modelStatus.progress * 100).roundToInt()
                        "${modelStatus.stage} ($pct%)"
                    }
                    is ModelStatus.Error -> "Error: ${modelStatus.message}"
                    ModelStatus.NotInstalled -> "Not installed • Tap to download or import"
                }
                SettingsModelRow(
                    title = "On-Device Model",
                    subtitle = modelSubtitle,
                    isReady = modelStatus is ModelStatus.Ready,
                    onClick = { showModelDialog = true },
                )
                HorizontalDivider(color = palette.dividerSubtle)

                val overlaySubtitle = when {
                    hasOverlayPermission && isAccessibilityEnabled && isOverlayRunning ->
                        "Active • Floating above keyboard"
                    hasOverlayPermission ->
                        "Overlay granted • Enable Accessibility for auto-typing"
                    else ->
                        "Floating dictation button settings"
                }
                SettingsNavRow(
                    title = "Accessibility & Overlay",
                    subtitle = overlaySubtitle,
                    onClick = { showOverlayDialog = true },
                )
                HorizontalDivider(color = palette.dividerSubtle)

                val updateSubtitle = when (updateStatus) {
                    is UpdateStatus.UpdateAvailable -> "v${updateStatus.release.versionName} available on GitHub • Tap to install"
                    is UpdateStatus.Downloading -> "Downloading update (${(updateStatus.progress * 100).roundToInt()}%)…"
                    is UpdateStatus.ReadyToInstall -> "Ready to install (${updateStatus.versionLabel})"
                    is UpdateStatus.UpToDate -> "v${BuildConfig.VERSION_NAME} • Up to date (GitHub)"
                    is UpdateStatus.Checking -> "Checking GitHub Releases…"
                    is UpdateStatus.Error -> "Error: ${updateStatus.message}"
                    UpdateStatus.Idle -> "v${BuildConfig.VERSION_NAME} • Automatic via GitHub"
                }
                SettingsNavRow(
                    title = "App Updates",
                    subtitle = updateSubtitle,
                    onClick = { showUpdateDialog = true },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsSectionCard(title = "Data & Storage") {
                SettingsNavRow(
                    title = "Export Formats",
                    subtitle = "Plain text, markdown, audio",
                    onClick = { showExportDialog = true },
                )
                HorizontalDivider(color = palette.dividerSubtle)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.crimsonBg)
                        .clickable { showClearConfirmDialog = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = "Clear History",
                        fontFamily = DibburSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.5.sp,
                        color = palette.crimsonError,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Permanently delete local transcriptions",
                        fontFamily = DibburSansFamily,
                        fontSize = 12.5.sp,
                        color = palette.crimsonError.copy(alpha = 0.85f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "dibbur v${BuildConfig.VERSION_NAME} • On-Device Transcriber",
                fontFamily = DibburSansFamily,
                fontSize = 12.5.sp,
                color = palette.inkSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    // --- Dialogs ---
    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = dialogSurface,
            title = {
                Text("Language Mode", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = palette.inkPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LanguageMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onLanguageModeChange(mode)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = settings.languageMode == mode,
                                onClick = {
                                    onLanguageModeChange(mode)
                                    showLanguageDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = palette.antiqueGold),
                            )
                            Column {
                                Text(mode.displayName, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, color = palette.inkPrimary)
                                Text(mode.subtitle, fontSize = 12.sp, color = palette.inkSecondary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Close", color = palette.antiqueGold)
                }
            },
        )
    }

    if (showDictionaryDialog) {
        var spoken by remember { mutableStateOf("") }
        var replacement by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDictionaryDialog = false },
            containerColor = dialogSurface,
            title = {
                Text("Custom Dictionary", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = palette.inkPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Map spoken words to your exact Yeshivish or Hebrew spellings (applied automatically after Parakeet transcribes).",
                        fontSize = 13.sp,
                        color = palette.inkSecondary,
                    )
                    OutlinedTextField(
                        value = spoken,
                        onValueChange = { spoken = it },
                        label = { Text("Recognized word (e.g. tosafot)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = replacement,
                        onValueChange = { replacement = it },
                        label = { Text("Replace with (e.g. Tosafos / תוספות)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            if (spoken.isNotBlank() && replacement.isNotBlank()) {
                                onAddDictionaryEntry(spoken.trim(), replacement.trim())
                                spoken = ""
                                replacement = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryButtonBg,
                            contentColor = palette.primaryButtonText,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.primaryButtonText)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Term", color = palette.primaryButtonText)
                    }
                    if (dictionary.isNotEmpty()) {
                        HorizontalDivider(color = palette.dividerSubtle)
                        dictionary.take(8).forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${entry.spokenForm} → ${entry.replacementForm}",
                                    fontSize = 13.5.sp,
                                    color = palette.inkPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onDeleteDictionaryEntry(entry.id) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove",
                                        tint = palette.crimsonError,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDictionaryDialog = false }) {
                    Text("Done", color = palette.antiqueGold)
                }
            },
        )
    }

    if (showModelDialog) {
        var customUrl by remember(settings.modelDownloadUrl) { mutableStateOf(settings.modelDownloadUrl) }
        AlertDialog(
            onDismissRequest = { showModelDialog = false },
            containerColor = dialogSurface,
            title = {
                Text("On-Device Parakeet Model", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = palette.inkPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Runs Parakeet Epoch 1.5 (Yeshivish/Hebrew/English INT8 ONNX via sherpa-onnx) completely offline.",
                        fontSize = 13.sp,
                        color = palette.inkSecondary,
                    )
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it },
                        label = { Text("Model Manifest / Archive URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onDownloadModelFromUrl(customUrl)
                            showModelDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryButtonBg,
                            contentColor = palette.primaryButtonText,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Download & Install Model", color = palette.primaryButtonText)
                    }
                    OutlinedButton(
                        onClick = {
                            showModelDialog = false
                            onImportLocalModel()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Import Local .zip / .tar.bz2 File", color = palette.inkPrimary)
                    }
                    if (modelStatus is ModelStatus.Ready) {
                        TextButton(
                            onClick = {
                                onDeleteModel()
                                showModelDialog = false
                            },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Remove Installed Model", color = palette.crimsonError)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelDialog = false }) {
                    Text("Close", color = palette.antiqueGold)
                }
            },
        )
    }

    if (showOverlayDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayDialog = false },
            containerColor = dialogSurface,
            title = {
                Text("Accessibility & Overlay", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = palette.inkPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsToggleRow(
                        title = "Floating Dictation Pill",
                        subtitle = if (isOverlayRunning) "Running above apps" else "Paused",
                        checked = settings.overlayEnabled,
                        onCheckedChange = onToggleOverlayEnabled,
                    )
                    SettingsToggleRow(
                        title = "Only Show With Keyboard",
                        subtitle = "Auto-appear right above Gboard / Samsung Keyboard",
                        checked = settings.showOnlyWithKeyboard,
                        onCheckedChange = onToggleShowOnlyWithKeyboard,
                    )
                    HorizontalDivider(color = palette.dividerSubtle)
                    Button(
                        onClick = onOpenOverlayPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryButtonBg,
                            contentColor = palette.primaryButtonText,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (hasOverlayPermission) "Display Over Apps: Granted ✓" else "1. Allow Display Over Other Apps",
                            color = palette.primaryButtonText,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (isAccessibilityEnabled) {
                                "dibbur Accessibility: Active ✓"
                            } else {
                                "2. Enable dibbur Accessibility Service"
                            },
                            color = palette.inkPrimary,
                        )
                    }
                    if (!isAccessibilityEnabled) {
                        Text(
                            text = "Samsung / Android 13–15 tip: if Accessibility says \"Restricted setting\", tap Open App Info below → top-right ⋮ menu → Allow restricted settings.",
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = palette.inkSecondary,
                        )
                        TextButton(
                            onClick = onOpenAppInfo,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Open App Info", color = palette.antiqueGold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOverlayDialog = false }) {
                    Text("Done", color = palette.antiqueGold)
                }
            },
        )
    }

    if (showUpdateDialog) {
        var urlInput by remember(settings.updateUrl) { mutableStateOf(settings.updateUrl) }
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            containerColor = dialogSurface,
            title = {
                Text("GitHub Auto-Updates", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = palette.inkPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Current version: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}). Dibbur automatically checks GitHub and updates in place without wiping your Parakeet Epoch 1.5 model or History.",
                        fontSize = 13.sp,
                        color = palette.inkSecondary,
                    )

                    when (updateStatus) {
                        is UpdateStatus.Checking -> {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = palette.antiqueGold,
                                trackColor = palette.goldTrackBg,
                            )
                            Text("Checking GitHub…", fontSize = 12.5.sp, color = palette.inkSecondary)
                        }
                        is UpdateStatus.UpdateAvailable -> {
                            Text(
                                "New release available: v${updateStatus.release.versionName}",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.antiqueGold,
                            )
                            Button(
                                onClick = { onCheckUpdateFromUrl(updateStatus.release.apkUrl) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.antiqueGold,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Download & Install v${updateStatus.release.versionName}", color = Color.White)
                            }
                        }
                        is UpdateStatus.Downloading -> {
                            LinearProgressIndicator(
                                progress = { updateStatus.progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = palette.antiqueGold,
                                trackColor = palette.goldTrackBg,
                            )
                            val dlMb = (updateStatus.downloadedBytes / (1024f * 1024f)).roundToInt()
                            val totMb = (updateStatus.totalBytes / (1024f * 1024f)).roundToInt().coerceAtLeast(1)
                            Text("Downloading APK: $dlMb MB / $totMb MB", fontSize = 12.5.sp, color = palette.inkSecondary)
                        }
                        is UpdateStatus.ReadyToInstall -> {
                            Button(
                                onClick = onInstallReadyApk,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.antiqueGold,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Install ${updateStatus.versionLabel} Now", color = Color.White)
                            }
                        }
                        is UpdateStatus.UpToDate -> {
                            Text(
                                "You already have the latest release (v${updateStatus.currentVersion}).",
                                fontSize = 13.sp,
                                color = palette.antiqueGold,
                            )
                        }
                        is UpdateStatus.Error -> {
                            Text(updateStatus.message, fontSize = 12.5.sp, color = palette.crimsonError)
                        }
                        UpdateStatus.Idle -> Unit
                    }

                    Button(
                        onClick = { onCheckUpdateFromUrl(urlInput) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryButtonBg,
                            contentColor = palette.primaryButtonText,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Check GitHub & Update Now", color = palette.primaryButtonText)
                    }

                    OutlinedButton(
                        onClick = onOpenDriveUpdatesFolder,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Dibbur Folder in Drive", color = palette.inkPrimary)
                    }

                    OutlinedButton(
                        onClick = onInstallLocalApk,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Install Local .apk File", color = palette.inkPrimary)
                    }

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("GitHub Update Manifest URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onResetUpdateStatus()
                    showUpdateDialog = false
                }) {
                    Text("Close", color = palette.antiqueGold)
                }
            },
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = dialogSurface,
            title = {
                Text("Export Transcripts", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = palette.inkPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsToggleRow(
                        title = "Save Audio Clips (.wav)",
                        subtitle = "Keep 16 kHz audio alongside each transcript",
                        checked = settings.saveAudioClips,
                        onCheckedChange = onToggleSaveAudio,
                    )
                    Button(
                        onClick = {
                            showExportDialog = false
                            onExportPlainText()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryButtonBg,
                            contentColor = palette.primaryButtonText,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Export Plain Text (.txt)", color = palette.primaryButtonText)
                    }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            onExportMarkdown()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Export Markdown (.md)", color = palette.inkPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Close", color = palette.antiqueGold)
                }
            },
        )
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = dialogSurface,
            title = {
                Text("Clear all transcripts?", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = palette.inkPrimary)
            },
            text = {
                Text(
                    "This permanently deletes all locally stored transcriptions from your device.",
                    color = palette.inkSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearHistory()
                    },
                ) {
                    Text("Clear History", color = palette.crimsonError, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel", color = palette.inkSecondary)
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = DibburColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.cardSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp)),
    ) {
        Text(
            text = title,
            fontFamily = DibburSansFamily,
            fontSize = 12.5.sp,
            color = palette.inkSecondary,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 8.dp),
        )
        HorizontalDivider(color = palette.dividerSubtle)
        content()
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val palette = DibburColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = DibburSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.5.sp,
                color = palette.inkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = DibburSansFamily,
                fontSize = 12.5.sp,
                color = palette.inkSecondary,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.inkMuted,
        )
    }
}

@Composable
private fun SettingsModelRow(
    title: String,
    subtitle: String,
    isReady: Boolean,
    onClick: () -> Unit,
) {
    val palette = DibburColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = DibburSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.5.sp,
                color = palette.inkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = DibburSansFamily,
                fontSize = 12.5.sp,
                color = palette.inkSecondary,
            )
        }
        if (isReady) {
            GoldCheckmarkCanvas(
                progress = 1f,
                modifier = Modifier.size(18.dp),
                strokeWidthDp = 2.2f,
                color = palette.antiqueGold,
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.inkMuted,
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = DibburColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = DibburSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.5.sp,
                color = palette.inkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = DibburSansFamily,
                fontSize = 12.5.sp,
                color = palette.inkSecondary,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.antiqueGold,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = palette.cardBorder,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}
