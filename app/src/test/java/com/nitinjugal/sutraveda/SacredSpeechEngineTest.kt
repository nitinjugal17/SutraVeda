package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.engine.SacredSpeechEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SacredSpeechEngineTest {

    @Test
    fun humanizesDatesTimesYearsScoresAndRanges() {
        val input = "Born 1993-12-16 at 20:20 (21.25°, 81.63°), UTC+05:30. " +
            "Shift on 26 Jul 2009 from 2026–2029. Score 94/100, rank #55/150, M7/B5, avg 7.99 and 91.0%."
        val out = SacredSpeechEngine.humanizeNumbersForEnglish(input)

        assertTrue("Expected spoken ISO date: $out", out.contains("sixteenth of December, nineteen ninety three"))
        assertTrue("Expected spoken 24h evening time: $out", out.contains("eight twenty in the evening"))
        assertFalse("Expected GPS coords stripped: $out", out.contains("21.25"))
        assertFalse("Expected no stray space before comma: $out", out.contains(" ,"))
        assertTrue("Expected spoken UTC offset: $out", out.contains("UTC plus 5 hours 30 minutes"))
        assertTrue("Expected spoken Day Mon Year: $out", out.contains("twenty-sixth of July, twenty oh nine"))
        assertTrue("Expected spoken year range: $out", out.contains("twenty twenty six to twenty twenty nine"))
        assertTrue("Expected spoken score: $out", out.contains("94 out of 100"))
        assertTrue("Expected ranked fraction: $out", out.contains("number 55 of 150"))
        assertTrue("Expected M7/B5 expansion: $out", out.contains("Moolank 7, Bhagyank 5"))
        assertTrue("Expected rounded 7.99 -> 8: $out", out.contains("avg 8 "))
        assertTrue("Expected dropped .0: $out", out.contains("91 percent"))
    }

    @Test
    fun handlesSpecialTimesAndPreservesEnglishHyphens() {
        assertEquals("twelve noon", SacredSpeechEngine.speakTime(12, 0))
        assertEquals("midnight", SacredSpeechEngine.speakTime(0, 0))
        assertEquals("six oh five in the morning", SacredSpeechEngine.speakTime(6, 5))
        assertEquals("two thousand", SacredSpeechEngine.speakYear(2000))
        assertEquals("nineteen hundred", SacredSpeechEngine.speakYear(1900))
        assertEquals("twenty twenty seven", SacredSpeechEngine.speakYear(2027))

        val out = SacredSpeechEngine.humanizeNumbersForEnglish(
            "Rahu–Mars supports long-term growth in H10, P1, D9, D150, SAV, AK and BNN."
        )
        assertTrue("Expected en-dash converted to 'and': $out", out.contains("Rahu and Mars"))
        assertTrue("Expected ASCII hyphen preserved: $out", out.contains("long-term"))
        assertTrue("Expected H10 expanded: $out", out.contains("tenth house"))
        assertTrue("Expected P1 expanded: $out", out.contains("Pada 1"))
        assertTrue("Expected D9 expanded: $out", out.contains("Navamsa chart"))
        assertTrue("Expected D150 expanded: $out", out.contains("Nadi Amsha"))
        assertTrue("Expected SAV expanded: $out", out.contains("Sarvashtakavarga"))
        assertTrue("Expected AK expanded: $out", out.contains("Atmakaraka"))
        assertTrue("Expected BNN expanded: $out", out.contains("Bhrigu Nandi Nadi"))
    }

    @Test
    fun tunesVedicPronunciationPerVoiceAccentAndFoldsIast() {
        val sample = "SutraVeda Mahadasha in Atmakaraka with Dharma, Karma, and Bhagavad Gītā Śānti."
        val enIn = SacredSpeechEngine.applyVedicPronunciations(sample, isIndianEnglishVoice = true)
        assertTrue("en-IN spaces compound: $enIn", enIn.contains("Sutra Veda"))
        assertTrue("en-IN keeps natural Dharma: $enIn", enIn.contains("Dharma"))
        assertTrue("en-IN keeps natural Karma: $enIn", enIn.contains("Karma"))
        assertTrue("en-IN folds IAST cleanly: $enIn", enIn.contains("Gita Shanti"))

        val enUs = SacredSpeechEngine.applyVedicPronunciations(sample, isIndianEnglishVoice = false)
        assertTrue("en-US respells SutraVeda: $enUs", enUs.contains("Sootra Vayda"))
        assertTrue("en-US respells Karma safely without tortoise 'Kurma': $enUs", enUs.contains("Kar-ma") && !enUs.contains("Kurma"))
        assertTrue("en-US respells Dharma cleanly: $enUs", enUs.contains("Dhar-ma"))
    }

    @Test
    fun splitsMixedEnglishSanskritAndHindiMeaningToCorrectVoiceSlots() {
        val text = "Namaste! Your Shadbala is 94/100.\n\nधर्मो हि परमो लोके। धर्मे सत्यं प्रतिष्ठितम्।\n\nइसका अर्थ है, संसार में धर्म ही सबसे बड़ा बल है।"
        val segments = SacredSpeechEngine.buildSpeechSegments(text, activeLocaleTag = "en-IN", isIndianEnglishVoice = true)

        assertTrue(segments.any { it.script == SacredSpeechEngine.SpeechScript.LATIN && it.text.contains("94 out of 100") })
        val verseSegs = segments.filter { it.script == SacredSpeechEngine.SpeechScript.SANSKRIT_VERSE }
        assertEquals(2, verseSegs.size)
        assertEquals(0.86f, verseSegs.first().rateMultiplier, 0.001f)
        assertEquals(0.96f, verseSegs.first().pitchMultiplier, 0.001f)
        val hindiMeaningSeg = segments.first { it.script == SacredSpeechEngine.SpeechScript.HINDI_PROSE }
        assertTrue(hindiMeaningSeg.text.contains("इसका अर्थ है"))
        assertEquals(0.97f, hindiMeaningSeg.rateMultiplier, 0.001f)
        assertEquals(0L, segments.last().pauseMsAfter)
    }

    @Test
    fun keepsHindiProseAtNaturalSpeedWhileSlowingShlokasAndFormattingIndicScores() {
        val hiText = "आपकी शक्ति 94/100 है (21.25°, 81.63°)।\n\nधर्मो हि परमो लोके॥ धर्मे सत्यं प्रतिष्ठितम्॥"
        val segs = SacredSpeechEngine.buildSpeechSegments(hiText, activeLocaleTag = "hi-IN")
        val proseSeg = segs.first()
        val verseSeg = segs.last()

        assertTrue("Expected Hindi score phrasing: ${proseSeg.text}", proseSeg.text.contains("100 में से 94"))
        assertFalse("Expected GPS coords stripped in Hindi: ${proseSeg.text}", proseSeg.text.contains("21.25"))
        assertEquals(SacredSpeechEngine.SpeechScript.HINDI_PROSE, proseSeg.script)
        assertEquals(0.97f, proseSeg.rateMultiplier, 0.001f)
        assertEquals(SacredSpeechEngine.SpeechScript.SANSKRIT_VERSE, verseSeg.script)
        assertEquals(0.86f, verseSeg.rateMultiplier, 0.001f)

        assertEquals("100 ରୁ 94", SacredSpeechEngine.humanizeNumbersForIndic("94/100", "or-IN"))
        assertEquals("100 এর মধ্যে 94", SacredSpeechEngine.humanizeNumbersForIndic("94/100", "bn-IN"))
        assertEquals("100 ರಲ್ಲಿ 94", SacredSpeechEngine.humanizeNumbersForIndic("94/100", "kn-IN"))
        assertTrue(SacredSpeechEngine.humanizeNumbersForIndic("91%", "hi-IN").contains("प्रतिशत"))
        assertFalse(SacredSpeechEngine.humanizeNumbersForIndic("91%", "hi-IN").contains("percent"))
    }

    @Test
    fun splitsLongSentenceOnWordBoundaries() {
        val longSentence = (1..120).joinToString(" ") { "word$it" } + "."
        val segs = SacredSpeechEngine.buildSpeechSegments(longSentence, maxSegmentLen = 300)
        assertTrue("Expected multiple chunks for long sentence", segs.size >= 3)
        assertTrue("Every chunk must respect maxSegmentLen", segs.all { it.text.length <= 300 })
    }
}
