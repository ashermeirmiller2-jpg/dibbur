package com.dibbur.app.asr

import com.dibbur.app.data.DictionaryEntryEntity
import com.dibbur.app.data.LanguageMode

/**
 * Post-processes raw Parakeet TDT output for clean Yeshivish, Hebrew, and English code-switching:
 * - Applies user's Custom Dictionary spellings (e.g. "b'ezras Hashem", "Sugya", "Tosafos", "רמב״ם")
 * - Normalizes whitespace around mixed RTL Hebrew + LTR Latin boundaries
 * - Optionally tidies capitalization & trailing punctuation when auto-punctuation is enabled
 */
object TextPostProcessor {
    private val hebrewCharRegex = Regex("[\\u0590-\\u05FF]")
    private val multiSpaceRegex = Regex("\\s+")
    private val spaceBeforePunctRegex = Regex("\\s+([,.!?;:])")

    fun process(
        rawText: String,
        dictionary: List<DictionaryEntryEntity>,
        languageMode: LanguageMode,
        autoPunctuation: Boolean,
    ): String {
        var text = rawText.trim()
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
            // Capitalize first Latin character if sentence starts with Latin script
            val firstChar = text.firstOrNull()
            if (firstChar != null && firstChar in 'a'..'z' && languageMode != LanguageMode.HEBREW_ONLY) {
                // Preserve intentional lowercase Yeshivish prefixes like "b'ezras"
                val startsWithLowercasePrefix = text.startsWith("b'", ignoreCase = true) ||
                    text.startsWith("l'", ignoreCase = true) ||
                    text.startsWith("m'", ignoreCase = true)
                if (!startsWithLowercasePrefix) {
                    text = firstChar.uppercaseChar() + text.substring(1)
                }
            }
        }

        return text.trim()
    }
}
