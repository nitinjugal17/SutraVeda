package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.engine.IndicScriptTransliterator
import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.engine.OracleLanguage
import com.nitinjugal.sutraveda.engine.OracleLanguageEngine
import com.nitinjugal.sutraveda.engine.SacredSpeechEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class IndicTransliteratorAndNaturalTtsTest {

    private val profile = BirthProfile(
        id = 1L,
        fullName = "Jugal Kishore",
        year = 1993,
        month = 12,
        day = 16,
        hour = 20,
        minute = 20,
        timezoneOffsetHours = 5.5,
        latitude = 21.2514,
        longitude = 81.6296,
        cityName = "Raipur",
        isPrimary = true
    )

    @Test
    fun transliteratesAllRegionalIndicScriptsCleanlyToDevanagari() {
        val odia = IndicScriptTransliterator.toDevanagari("ଜୁହାର୍! ତୁମର୍ ଜାତକ୍ ଭଲ୍ ଅଛେ।")
        assertTrue("Odia should map to Devanagari: $odia", odia.contains("जुहार्") && odia.none { it in '\u0B00'..'\u0B7F' })

        val bengali = IndicScriptTransliterator.toDevanagari("নমস্কার আপনার জন্মকুণ্ডলী")
        assertTrue("Bengali should map to Devanagari: $bengali", bengali.contains("नमस्कार") && bengali.none { it in '\u0980'..'\u09FF' })

        val kannada = IndicScriptTransliterator.toDevanagari("ನಮಸ್ಕಾರ ನಿಮ್ಮ ಜಾತಕ")
        assertTrue("Kannada should map to Devanagari: $kannada", kannada.contains("नमस्कार") && kannada.none { it in '\u0C80'..'\u0CFF' })

        val telugu = IndicScriptTransliterator.toDevanagari("నమస్కారం మీ జాతకం")
        assertTrue("Telugu should map to Devanagari: $telugu", telugu.contains("नमस्कार") && telugu.none { it in '\u0C00'..'\u0C7F' })

        val tamil = IndicScriptTransliterator.toDevanagari("வணக்கம் உங்கள் ஜாதகம்")
        assertTrue("Tamil should map to Devanagari: $tamil", tamil.none { it in '\u0B80'..'\u0BFF' } && tamil.any { it in '\u0900'..'\u097F' })
    }

    @Test
    fun keepsHindiSentenceUnbrokenByLocalizingInlineAstroTerms() {
        val raw = "आज आपकी कुंडली में Rahu और Mars सक्रिय हैं और D150 व SAV संतुलित हैं।"
        val segs = SacredSpeechEngine.buildSpeechSegments(raw, activeLocaleTag = "hi-IN")
        assertEquals("Entire Hindi sentence must stay in 1 segment without mid-sentence chopping: $segs", 1, segs.size)
        val out = segs.first().text
        assertEquals(SacredSpeechEngine.SpeechScript.HINDI_PROSE, segs.first().script)
        assertTrue("Expected Rahu localized: $out", out.contains("राहु"))
        assertTrue("Expected Mars localized: $out", out.contains("मंगल"))
        assertTrue("Expected D150 localized: $out", out.contains("नाड़ी अंश"))
        assertTrue("Expected SAV localized: $out", out.contains("सर्वाष्टकवर्ग"))
        assertFalse("No raw D150 left: $out", out.contains("D150"))
    }

    @Test
    fun missingRegionalDialectPackTransliteratesOdiaDialectsToHindiVoice() {
        val sambalpuri = "ଜୁହାର୍ ଜୁଗଲ୍। ତୁମର୍ କାମଧନ୍ଦା ଭଲ୍ ଅଛେ।"
        val segs = SacredSpeechEngine.buildSpeechSegments(
            rawText = sambalpuri,
            activeLocaleTag = "or-IN",
            transliterateRegionalToDevanagari = true
        )
        assertTrue(segs.isNotEmpty())
        assertTrue(segs.all { it.script == SacredSpeechEngine.SpeechScript.HINDI_PROSE })
        assertTrue(segs.joinToString(" ") { it.text }.none { it in '\u0B00'..'\u0B7F' })
    }

    @Test
    fun allElevenNonEnglishSpokenRepliesAreNaturalSentencesWithoutEnglishLeaks() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(profile)
        val leakedTokens = listOf("Wake 15 minutes", "out of", "leading to", "D150", "•", "Saffron", "East", "West", "North", "South", ":")

        OracleLanguage.entries.filter { it != OracleLanguage.ENGLISH }.forEach { lang ->
            listOf("career", "marriage", "nadi", "overview").forEach { q ->
                val (_, spoken) = OracleLanguageEngine.buildLocalizedReply(lang, q, profile, sum)
                assertTrue("Empty spoken for ${lang.id}/$q", spoken.length > 60)
                leakedTokens.forEach { bad ->
                    assertFalse("Spoken leaked '$bad' in ${lang.id}/$q: $spoken", spoken.contains(bad))
                }
            }
        }
    }
}
