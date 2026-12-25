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
import com.dibbur.app.ui.theme.parchmentPaperBackground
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
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showDictionaryDialog by remember { mutableStateOf(false) }
    var showModelDialog by remember { mutableStateOf(false) }
    var showOverlayDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .parchmentPaperBackground()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Top bar: gold back arrow + centered "dibbur" & nib icon
        Box(modifier = Modifier.fillMaxWidth()) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = DibburColors.AntiqueGold,
                )
            }
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DibburWordmark(fontSize = 24.sp, isDark = false)
                DibburNibLogo(size = 24.dp, isDark = false, animated = false)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Settings",
            fontFamily = DibburSerifFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 36.sp,
            color = DibburColors.InkPrimary,
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Group 1: Transcription
        SettingsSectionCard(title = "Transcription") {
            SettingsNavRow(
                title = "Language Mode",
                subtitle = settings.languageMode.displayName,
                onClick = { showLanguageDialog = true },
            )
            HorizontalDivider(color = DibburColors.DividerSubtle)
            SettingsToggleRow(
                title = "Auto-Punctuation",
                subtitle = "Automatic punctuation & paragraphing",
                checked = settings.autoPunctuation,
                onCheckedChange = onAutoPunctuationChange,
            )
            HorizontalDivider(color = DibburColors.DividerSubtle)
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

        // Group 2: System
        SettingsSectionCard(title = "System") {
            SettingsToggleRow(
                title = "Haptic Feedback",
                subtitle = "Tactile feedback during recording",
                checked = settings.hapticFeedback,
                onCheckedChange = onHapticFeedbackChange,
            )
            HorizontalDivider(color = DibburColors.DividerSubtle)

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
            HorizontalDivider(color = DibburColors.DividerSubtle)

            val overlaySubtitle = when {
                hasOverlayPermission && isAccessibilityEnabled && isOverlayRunning ->
                    "Active • Floating above keyboard"
                hasOverlayPermission ->
                    "Overlay granted • Enable Accessibility for keyboard"
                else ->
                    "Floating dictation button settings"
            }
            SettingsNavRow(
                title = "Accessibility & Overlay",
                subtitle = overlaySubtitle,
                onClick = { showOverlayDialog = true },
            )
            HorizontalDivider(color = DibburColors.DividerSubtle)

            val updateSubtitle = when (updateStatus) {
                is UpdateStatus.UpdateAvailable -> "v${updateStatus.release.versionName} available on GitHub • Tap to install"
                is UpdateStatus.Downloading -> "Downloading update (${(updateStatus.progress * 100).roundToInt()}%)…"
                is UpdateStatus.ReadyToInstall -> "Ready to install (${updateStatus.versionLabel})"
                is UpdateStatus.UpToDate -> "v${BuildConfig.VERSION_NAME} • Up to date (GitHub)"
                is UpdateStatus.Checking -> "Checking GitHub Releases…"
                is UpdateStatus.Error -> "Error: ${updateStatus.message}"
                UpdateStatus.Idle -> "v${BuildConfig.VERSION_NAME} • Automatic via GitHub Releases"
            }
            SettingsNavRow(
                title = "App Updates",
                subtitle = updateSubtitle,
                onClick = { showUpdateDialog = true },
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Group 3: Data & Storage
        SettingsSectionCard(title = "Data & Storage") {
            SettingsNavRow(
                title = "Export Formats",
                subtitle = "Plain text, markdown, audio",
                onClick = { showExportDialog = true },
            )
            HorizontalDivider(color = DibburColors.DividerSubtle)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DibburColors.CrimsonBg)
                    .clickable { showClearConfirmDialog = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text(
                    text = "Clear History",
                    fontFamily = DibburSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.5.sp,
                    color = DibburColors.CrimsonError,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Permanently delete local transcriptions",
                    fontFamily = DibburSansFamily,
                    fontSize = 12.5.sp,
                    color = DibburColors.CrimsonError.copy(alpha = 0.8f),
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "dibbur v${BuildConfig.VERSION_NAME} • On-Device Transcriber",
            fontFamily = DibburSansFamily,
            fontSize = 12.5.sp,
            color = DibburColors.InkSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(modifier = Modifier.height(28.dp))
    }

    // --- Dialogs ---
    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = DibburColors.CardCream,
            title = {
                Text("Language Mode", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = DibburColors.InkPrimary)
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
                                colors = RadioButtonDefaults.colors(selectedColor = DibburColors.AntiqueGold),
                            )
                            Column {
                                Text(mode.displayName, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, color = DibburColors.InkPrimary)
                                Text(mode.subtitle, fontSize = 12.sp, color = DibburColors.InkSecondary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Close", color = DibburColors.AntiqueGold)
                }
            },
        )
    }

    if (showDictionaryDialog) {
        var spoken by remember { mutableStateOf("") }
        var replacement by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDictionaryDialog = false },
            containerColor = DibburColors.CardCream,
            title = {
                Text("Custom Dictionary", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = DibburColors.InkPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Map spoken words to your exact Yeshivish or Hebrew spellings (applied automatically after Parakeet transcribes).",
                        fontSize = 13.sp,
                        color = DibburColors.InkSecondary,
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
                            containerColor = DibburColors.InkPrimary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Term", color = Color.White)
                    }
                    if (dictionary.isNotEmpty()) {
                        HorizontalDivider(color = DibburColors.DividerSubtle)
                        dictionary.take(8).forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${entry.spokenForm} → ${entry.replacementForm}",
                                    fontSize = 13.5.sp,
                                    color = DibburColors.InkPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onDeleteDictionaryEntry(entry.id) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove",
                                        tint = DibburColors.CrimsonError,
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
                    Text("Done", color = DibburColors.AntiqueGold)
                }
            },
        )
    }

    if (showModelDialog) {
        var customUrl by remember(settings.modelDownloadUrl) { mutableStateOf(settings.modelDownloadUrl) }
        AlertDialog(
            onDismissRequest = { showModelDialog = false },
            containerColor = DibburColors.CardCream,
            title = {
                Text("On-Device Parakeet Model", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = DibburColors.InkPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Runs Parakeet TDT 0.6B v3 (INT8 ONNX via sherpa-onnx) completely offline. Download the default bundle, paste a URL to your fine-tuned Yeshivish/Hebrew Parakeet B1.0 .tar.bz2/.zip, or import a local archive from your phone.",
                        fontSize = 13.sp,
                        color = DibburColors.InkSecondary,
                    )
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it },
                        label = { Text("Model Archive URL (.tar.bz2 / .zip)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onDownloadModelFromUrl(customUrl)
                            showModelDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DibburColors.InkPrimary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Download & Install Model", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            showModelDialog = false
                            onImportLocalModel()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Import Local .zip / .tar.bz2 File", color = DibburColors.InkPrimary)
                    }
                    if (modelStatus is ModelStatus.Ready) {
                        TextButton(
                            onClick = {
                                onDeleteModel()
                                showModelDialog = false
                            },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Remove Installed Model", color = DibburColors.CrimsonError)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelDialog = false }) {
                    Text("Close", color = DibburColors.AntiqueGold)
                }
            },
        )
    }

    if (showOverlayDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayDialog = false },
            containerColor = DibburColors.CardCream,
            title = {
                Text("Accessibility & Overlay", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = DibburColors.InkPrimary)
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
                    HorizontalDivider(color = DibburColors.DividerSubtle)
                    Button(
                        onClick = onOpenOverlayPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DibburColors.InkPrimary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (hasOverlayPermission) "Display Over Apps: Granted ✓" else "1. Allow Display Over Other Apps",
                            color = Color.White,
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
                            color = DibburColors.InkPrimary,
                        )
                    }
                    if (!isAccessibilityEnabled) {
                        Text(
                            text = "Android 13–15 tip: if Accessibility says \"Restricted setting\", tap Open App Info below → top-right ⋮ menu → Allow restricted settings.",
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = DibburColors.InkSecondary,
                        )
                        TextButton(
                            onClick = onOpenAppInfo,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Open App Info", color = DibburColors.AntiqueGold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOverlayDialog = false }) {
                    Text("Done", color = DibburColors.AntiqueGold)
                }
            },
        )
    }

    if (showUpdateDialog) {
        var urlInput by remember(settings.updateUrl) { mutableStateOf(settings.updateUrl) }
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            containerColor = DibburColors.CardCream,
            title = {
                Text("GitHub Auto-Updates", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = DibburColors.InkPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Current version: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}). Dibbur automatically checks your GitHub Releases and installs updates in place while preserving your Parakeet Epoch 1.5 model and History.",
                        fontSize = 13.sp,
                        color = DibburColors.InkSecondary,
                    )

                    when (updateStatus) {
                        is UpdateStatus.Checking -> {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = DibburColors.AntiqueGold,
                                trackColor = DibburColors.GoldTrackBg,
                            )
                            Text("Checking GitHub Releases…", fontSize = 12.5.sp, color = DibburColors.InkSecondary)
                        }
                        is UpdateStatus.UpdateAvailable -> {
                            Text(
                                "New release available: v${updateStatus.release.versionName}",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DibburColors.AntiqueGold,
                            )
                            Button(
                                onClick = { onCheckUpdateFromUrl(updateStatus.release.apkUrl) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DibburColors.AntiqueGold,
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
                                color = DibburColors.AntiqueGold,
                                trackColor = DibburColors.GoldTrackBg,
                            )
                            val dlMb = (updateStatus.downloadedBytes / (1024f * 1024f)).roundToInt()
                            val totMb = (updateStatus.totalBytes / (1024f * 1024f)).roundToInt().coerceAtLeast(1)
                            Text("Downloading APK: $dlMb MB / $totMb MB", fontSize = 12.5.sp, color = DibburColors.InkSecondary)
                        }
                        is UpdateStatus.ReadyToInstall -> {
                            Button(
                                onClick = onInstallReadyApk,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DibburColors.AntiqueGold,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Install ${updateStatus.versionLabel} Now", color = Color.White)
                            }
                        }
                        is UpdateStatus.UpToDate -> {
                            Text(
                                "You already have the latest GitHub release (v${updateStatus.currentVersion}).",
                                fontSize = 13.sp,
                                color = DibburColors.AntiqueGold,
                            )
                        }
                        is UpdateStatus.Error -> {
                            Text(updateStatus.message, fontSize = 12.5.sp, color = DibburColors.CrimsonError)
                        }
                        UpdateStatus.Idle -> Unit
                    }

                    Button(
                        onClick = { onCheckUpdateFromUrl(urlInput) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DibburColors.InkPrimary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Check GitHub & Update Now", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = onOpenDriveUpdatesFolder,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Dibbur Folder in Drive", color = DibburColors.InkPrimary)
                    }

                    OutlinedButton(
                        onClick = onInstallLocalApk,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Install Local .apk File", color = DibburColors.InkPrimary)
                    }

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("GitHub Releases API URL") },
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
                    Text("Close", color = DibburColors.AntiqueGold)
                }
            },
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = DibburColors.CardCream,
            title = {
                Text("Export Transcripts", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = DibburColors.InkPrimary)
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
                            containerColor = DibburColors.InkPrimary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Export Plain Text (.txt)", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            onExportMarkdown()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Export Markdown (.md)", color = DibburColors.InkPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Close", color = DibburColors.AntiqueGold)
                }
            },
        )
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = DibburColors.CardCream,
            title = {
                Text("Clear all transcripts?", fontFamily = DibburSerifFamily, fontSize = 22.sp, color = DibburColors.InkPrimary)
            },
            text = {
                Text(
                    "This permanently deletes all locally stored transcriptions from your device.",
                    color = DibburColors.InkSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearHistory()
                    },
                ) {
                    Text("Clear History", color = DibburColors.CrimsonError, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel", color = DibburColors.InkSecondary)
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DibburColors.CardCream)
            .border(1.dp, DibburColors.CardBorder, RoundedCornerShape(16.dp)),
    ) {
        Text(
            text = title,
            fontFamily = DibburSansFamily,
            fontSize = 12.5.sp,
            color = DibburColors.InkSecondary,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 8.dp),
        )
        HorizontalDivider(color = DibburColors.DividerSubtle)
        content()
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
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
                color = DibburColors.InkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = DibburSansFamily,
                fontSize = 12.5.sp,
                color = DibburColors.InkSecondary,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = DibburColors.InkMuted,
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
                color = DibburColors.InkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = DibburSansFamily,
                fontSize = 12.5.sp,
                color = DibburColors.InkSecondary,
            )
        }
        if (isReady) {
            GoldCheckmarkCanvas(
                progress = 1f,
                modifier = Modifier.size(18.dp),
                strokeWidthDp = 2.2f,
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = DibburColors.InkMuted,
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
                color = DibburColors.InkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = DibburSansFamily,
                fontSize = 12.5.sp,
                color = DibburColors.InkSecondary,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = DibburColors.AntiqueGold,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = DibburColors.CardBorder,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}
