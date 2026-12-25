package com.dibbur.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dibburDataStore: DataStore<Preferences> by preferencesDataStore(name = "dibbur_settings")

enum class LanguageMode(val displayName: String, val subtitle: String) {
    YESHIVISH_HEBREW_ENGLISH(
        displayName = "English, Hebrew & Yeshivish Code-Switching",
        subtitle = "Tuned for Parakeet B1.0 mixed-script dictation",
    ),
    ENGLISH_ONLY(
        displayName = "English Primary",
        subtitle = "Prefer Latin punctuation & capitalization",
    ),
    HEBREW_ONLY(
        displayName = "Hebrew Primary (עברית)",
        subtitle = "Prefer Hebrew script & RTL spacing",
    ),
}

data class DibburSettings(
    val onboardingCompleted: Boolean = false,
    val languageMode: LanguageMode = LanguageMode.YESHIVISH_HEBREW_ENGLISH,
    val autoPunctuation: Boolean = true,
    val hapticFeedback: Boolean = true,
    val showOnlyWithKeyboard: Boolean = true,
    val overlayEnabled: Boolean = true,
    val saveAudioClips: Boolean = false,
    val modelDownloadUrl: String = DEFAULT_PARAKEET_MODEL_URL,
    val activeModelLabel: String = DEFAULT_MODEL_LABEL,
    val updateUrl: String = DEFAULT_GITHUB_RELEASES_URL,
    val overlayXFraction: Int = 85, // 0..100 horizontal anchor percentage
    val overlayYOffsetDp: Int = 18, // vertical clearance above keyboard top
) {
    companion object {
        const val DEFAULT_MODEL_LABEL = "Parakeet Epoch 1.5 (Yeshivish/HE/EN)"
        const val DEFAULT_PARAKEET_MODEL_URL =
            "https://raw.githubusercontent.com/ashermeirmiller2-jpg/dibbur/main/releases/parakeet-epoch1.5.json"
        const val DEFAULT_GITHUB_RELEASES_URL =
            "https://raw.githubusercontent.com/ashermeirmiller2-jpg/dibbur/main/releases/latest.json"
    }
}

class SettingsStore(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val AUTO_PUNCTUATION = booleanPreferencesKey("auto_punctuation")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SHOW_ONLY_WITH_KEYBOARD = booleanPreferencesKey("show_only_with_keyboard")
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val SAVE_AUDIO_CLIPS = booleanPreferencesKey("save_audio_clips")
        val MODEL_DOWNLOAD_URL = stringPreferencesKey("model_download_url")
        val ACTIVE_MODEL_LABEL = stringPreferencesKey("active_model_label")
        val UPDATE_URL = stringPreferencesKey("update_url")
        val OVERLAY_X_FRACTION = intPreferencesKey("overlay_x_fraction")
        val OVERLAY_Y_OFFSET_DP = intPreferencesKey("overlay_y_offset_dp")
    }

    val settingsFlow: Flow<DibburSettings> = context.dibburDataStore.data.map { prefs ->
        val mode = prefs[Keys.LANGUAGE_MODE]?.let { name ->
            LanguageMode.entries.firstOrNull { it.name == name }
        } ?: LanguageMode.YESHIVISH_HEBREW_ENGLISH

        val storedModelUrl = prefs[Keys.MODEL_DOWNLOAD_URL]
        val effectiveModelUrl = if (
            storedModelUrl.isNullOrBlank() ||
            storedModelUrl.contains("k2-fsa/sherpa-onnx/releases/download/asr-models") ||
            storedModelUrl.contains("ashermeirmiller2-jpg/dibbur/releases/download/parakeet-epoch1.5")
        ) {
            DibburSettings.DEFAULT_PARAKEET_MODEL_URL
        } else {
            storedModelUrl
        }

        val storedUpdateUrl = prefs[Keys.UPDATE_URL]
        val effectiveUpdateUrl = if (
            storedUpdateUrl.isNullOrBlank() ||
            storedUpdateUrl.contains("api.github.com/repos/ashermeirmiller2-jpg/dibbur")
        ) {
            DibburSettings.DEFAULT_GITHUB_RELEASES_URL
        } else {
            storedUpdateUrl
        }

        DibburSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            languageMode = mode,
            autoPunctuation = prefs[Keys.AUTO_PUNCTUATION] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            showOnlyWithKeyboard = prefs[Keys.SHOW_ONLY_WITH_KEYBOARD] ?: true,
            overlayEnabled = prefs[Keys.OVERLAY_ENABLED] ?: true,
            saveAudioClips = prefs[Keys.SAVE_AUDIO_CLIPS] ?: false,
            modelDownloadUrl = effectiveModelUrl,
            activeModelLabel = prefs[Keys.ACTIVE_MODEL_LABEL] ?: DibburSettings.DEFAULT_MODEL_LABEL,
            updateUrl = effectiveUpdateUrl,
            overlayXFraction = prefs[Keys.OVERLAY_X_FRACTION] ?: 85,
            overlayYOffsetDp = prefs[Keys.OVERLAY_Y_OFFSET_DP] ?: 18,
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dibburDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        context.dibburDataStore.edit { it[Keys.LANGUAGE_MODE] = mode.name }
    }

    suspend fun setAutoPunctuation(enabled: Boolean) {
        context.dibburDataStore.edit { it[Keys.AUTO_PUNCTUATION] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dibburDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setShowOnlyWithKeyboard(onlyWithKeyboard: Boolean) {
        context.dibburDataStore.edit { it[Keys.SHOW_ONLY_WITH_KEYBOARD] = onlyWithKeyboard }
    }

    suspend fun setOverlayEnabled(enabled: Boolean) {
        context.dibburDataStore.edit { it[Keys.OVERLAY_ENABLED] = enabled }
    }

    suspend fun setSaveAudioClips(enabled: Boolean) {
        context.dibburDataStore.edit { it[Keys.SAVE_AUDIO_CLIPS] = enabled }
    }

    suspend fun setModelDownloadUrl(url: String, label: String? = null) {
        context.dibburDataStore.edit {
            it[Keys.MODEL_DOWNLOAD_URL] = url.trim()
            if (label != null) {
                it[Keys.ACTIVE_MODEL_LABEL] = label
            }
        }
    }

    suspend fun setActiveModelLabel(label: String) {
        context.dibburDataStore.edit { it[Keys.ACTIVE_MODEL_LABEL] = label }
    }

    suspend fun setUpdateUrl(url: String) {
        context.dibburDataStore.edit { it[Keys.UPDATE_URL] = url.trim() }
    }

    suspend fun setOverlayPosition(xFraction: Int, yOffsetDp: Int) {
        context.dibburDataStore.edit {
            it[Keys.OVERLAY_X_FRACTION] = xFraction.coerceIn(5, 95)
            it[Keys.OVERLAY_Y_OFFSET_DP] = yOffsetDp.coerceIn(4, 240)
        }
    }
}
