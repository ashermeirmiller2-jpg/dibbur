package com.dibbur.app.asr

import com.dibbur.app.data.DictionaryEntryEntity
import com.dibbur.app.data.LanguageMode

/**
 * Post-processes raw Parakeet TDT output for clean Yeshivish, Hebrew, and English code-switching:
 * - Applies user's Custom Dictionary spellings (e.g. "b'ezras Hashem", "Sugya", "Tosafos", "רמב״ם")
 * - Anchors mixed Hebrew + English text to Left-to-Right (LTR) using Unicode LRM (\u200E) so
 *   Hebrew words stay natural inline while sentence order and punctuation always flow left-to-right
 *   across Dibbur History, WhatsApp, Messages, Notes, and Gmail.
 * - Optionally tidies capitalization when auto-punctuation is enabled.
 */
object TextPostProcessor {
    const val LRM = "\u200E"
    private val hebrewCharRegex = Regex("[\\u0590-\\u05FF]")
    private val latinCharRegex = Regex("[A-Za-z]")
    private val hebrewBeforePunctRegex = Regex("([\\u0590-\\u05FF])([,.!?;:)])")
    private val multiSpaceRegex = Regex("\\s+")
    private val spaceBeforePunctRegex = Regex("\\s+([,.!?;:])")

    fun process(
        rawText: String,
        dictionary: List<DictionaryEntryEntity>,
        languageMode: LanguageMode,
        autoPunctuation: Boolean,
    ): String {
        var text = rawText.replace(LRM, "").trim()
        if (text.isEmpty()) return ""

        // Normalize repeated whitespace and space before punctuation
        text = multiSpaceRegex.replace(text, " ")
        text = spaceBeforePunctRegex.replace(text, "$1")

        // Apply custom dictionary replacements (longest spoken forms first)
        val sortedDict = dictionary
            .filter { it.spokenForm.isNotBlank() && it.replacementForm.isNotBlank() }
            .sortedByDescending { it.spokenForm.length }

        for (entry in sortedDict) {
            val spoken = entry.spokenForm.trim()
            val replacement = entry.replacementForm.trim()
            val isHebrew = hebrewCharRegex.containsMatchIn(spoken)
            val pattern = if (isHebrew) {
                Regex(Regex.escape(spoken))
            } else {
                Regex("(?i)\\b${Regex.escape(spoken)}\\b")
            }
            text = pattern.replace(text, Regex.escapeReplacement(replacement))
        }

        if (autoPunctuation) {
            val firstChar = text.firstOrNull()
            if (firstChar != null && firstChar in 'a'..'z' && languageMode != LanguageMode.HEBREW_ONLY) {
                val startsWithLowercasePrefix = text.startsWith("b'", ignoreCase = true) ||
                    text.startsWith("l'", ignoreCase = true) ||
                    text.startsWith("m'", ignoreCase = true)
                if (!startsWithLowercasePrefix) {
                    text = firstChar.uppercaseChar() + text.substring(1)
                }
            }
        }

        return formatLtrBiDi(text.trim(), languageMode)
    }

    /**
     * Ensures mixed Hebrew/English (Yeshivish) text always flows left-to-right with punctuation
     * anchored on the right side of Hebrew words — even when the sentence begins with a Hebrew word.
     */
    fun formatLtrBiDi(
        text: String,
        languageMode: LanguageMode = LanguageMode.YESHIVISH_HEBREW_ENGLISH,
    ): String {
        val cleaned = text.replace(LRM, "").trim()
        if (cleaned.isEmpty()) return ""
        if (languageMode == LanguageMode.HEBREW_ONLY) return cleaned

        val hasHebrew = hebrewCharRegex.containsMatchIn(cleaned)
        if (!hasHebrew) return cleaned

        // Place an LRM between any Hebrew letter and trailing punctuation so commas/question marks/periods
        // stay cleanly on the right side of the Hebrew word in LTR flow.
        var anchored = hebrewBeforePunctRegex.replace(cleaned, "$1$LRM$2")

        // If the sentence starts with Hebrew (or non-Latin + Hebrew), prepend LRM so external Android
        // apps (WhatsApp, Messages, Notes, Gmail) lock the paragraph base direction to LTR.
        val firstStrongIsHebrew = anchored.firstOrNull { ch ->
            ch in '\u0590'..'\u05FF' || ch in 'A'..'Z' || ch in 'a'..'z'
        }?.let { it in '\u0590'..'\u05FF' } == true

        if (firstStrongIsHebrew) {
            anchored = "$LRM$anchored"
        }
        return anchored
    }
}
