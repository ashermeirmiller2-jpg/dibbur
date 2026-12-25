package com.dibbur.app.asr

import com.dibbur.app.data.DictionaryEntryEntity
import com.dibbur.app.data.LanguageMode
import org.junit.Assert.assertEquals
import org.junit.Test

class TextPostProcessorTest {

    @Test
    fun appliesCustomYeshivishAndHebrewDictionary() {
        val dict = listOf(
            DictionaryEntryEntity(spokenForm = "tosafot", replacementForm = "Tosafos"),
            DictionaryEntryEntity(spokenForm = "sugia", replacementForm = "Sugya"),
            DictionaryEntryEntity(spokenForm = "רמבם", replacementForm = "רמב״ם"),
        )
        val raw = "b'ezras Hashem , we'll review the sugia and tosafot in רמבם ."
        val processed = TextPostProcessor.process(
            rawText = raw,
            dictionary = dict,
            languageMode = LanguageMode.YESHIVISH_HEBREW_ENGLISH,
            autoPunctuation = true,
        )
        assertEquals(
            "b'ezras Hashem, we'll review the Sugya and Tosafos in רמב״ם.",
            processed,
        )
    }

    @Test
    fun capitalizesStandardEnglishSentenceWhenAutoPunctuationEnabled() {
        val processed = TextPostProcessor.process(
            rawText = "  the Rosh Yeshiva mentioned the Rambam  ",
            dictionary = emptyList(),
            languageMode = LanguageMode.YESHIVISH_HEBREW_ENGLISH,
            autoPunctuation = true,
        )
        assertEquals("The Rosh Yeshiva mentioned the Rambam", processed)
    }
}
