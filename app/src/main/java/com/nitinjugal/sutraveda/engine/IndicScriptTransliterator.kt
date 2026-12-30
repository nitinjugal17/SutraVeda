package com.nitinjugal.sutraveda.engine

import java.util.Locale

/**
 * Deterministic Brahmic script transliterator & inline astro-term localizer for natural offline TTS.
 *
 * Solves 2 huge real-world Indian TTS failures:
 * 1) Missing regional TTS voice packs (especially Odia / Sambalpuri / Desiya / Ganjami / Baleshwari):
 *    Converts Odia, Bengali, Kannada, Telugu, and Tamil Unicode phonetically into clean Devanagari
 *    ONLY at playback time so a high-quality offline Hindi (hi-IN) neural voice reads the authentic
 *    dialect words aloud instead of falling back to English silence or gibberish!
 * 2) Mid-sentence voice chopping: converts common inline English astro terms ("Rahu", "D150",
 *    "SAV", "East") into native Devanagari inside Hindi/Marathi/Indic sentences so one single
 *    voice speaks the entire sentence in one natural breath with intact intonation.
 */
object IndicScriptTransliterator {

    private val INLINE_HINDI_TERMS: List<Pair<Regex, String>> = listOf(
        Regex("\\bSutraVeda\\b", RegexOption.IGNORE_CASE) to "सूत्र वेदा",
        Regex("\\bMahadasha\\b", RegexOption.IGNORE_CASE) to "महादशा",
        Regex("\\bAntardasha\\b", RegexOption.IGNORE_CASE) to "अंतर्दशा",
        Regex("\\bPratyantardasha\\b", RegexOption.IGNORE_CASE) to "प्रत्यंतर्दशा",
        Regex("\\bShadbala\\b", RegexOption.IGNORE_CASE) to "षड्बल",
        Regex("\\bBhavabala\\b", RegexOption.IGNORE_CASE) to "भावबल",
        Regex("\\bSarvashtakavarga\\b", RegexOption.IGNORE_CASE) to "सर्वाष्टकवर्ग",
        Regex("\\bAshtakavarga\\b", RegexOption.IGNORE_CASE) to "अष्टकवर्ग",
        Regex("\\bSAV\\b") to "सर्वाष्टकवर्ग",
        Regex("\\bBAV\\b") to "भिन्नाष्टकवर्ग",
        Regex("\\bBNN\\b") to "भृगु नंदी नाड़ी",
        Regex("\\bD150\\b", RegexOption.IGNORE_CASE) to "नाड़ी अंश",
        Regex("\\bD60\\b", RegexOption.IGNORE_CASE) to "षष्ट्यंश",
        Regex("\\bD10\\b", RegexOption.IGNORE_CASE) to "दशांश",
        Regex("\\bD9\\b", RegexOption.IGNORE_CASE) to "नवांश",
        Regex("\\bD1\\b", RegexOption.IGNORE_CASE) to "जन्म लग्न",
        Regex("\\bLal Kitab\\b", RegexOption.IGNORE_CASE) to "लाल किताब",
        Regex("\\bVarshphal\\b", RegexOption.IGNORE_CASE) to "वर्षफल",
        Regex("\\bSade Sati\\b", RegexOption.IGNORE_CASE) to "साढ़ेसाती",
        Regex("\\bSun\\b", RegexOption.IGNORE_CASE) to "सूर्य",
        Regex("\\bMoon\\b", RegexOption.IGNORE_CASE) to "चंद्र",
        Regex("\\bMars\\b", RegexOption.IGNORE_CASE) to "मंगल",
        Regex("\\bMercury\\b", RegexOption.IGNORE_CASE) to "बुध",
        Regex("\\bJupiter\\b", RegexOption.IGNORE_CASE) to "गुरु",
        Regex("\\bVenus\\b", RegexOption.IGNORE_CASE) to "शुक्र",
        Regex("\\bSaturn\\b", RegexOption.IGNORE_CASE) to "शनि",
        Regex("\\bRahu\\b", RegexOption.IGNORE_CASE) to "राहु",
        Regex("\\bKetu\\b", RegexOption.IGNORE_CASE) to "केतु",
        Regex("\\bAries\\b", RegexOption.IGNORE_CASE) to "मेष",
        Regex("\\bTaurus\\b", RegexOption.IGNORE_CASE) to "वृषभ",
        Regex("\\bGemini\\b", RegexOption.IGNORE_CASE) to "मिथुन",
        Regex("\\bCancer\\b", RegexOption.IGNORE_CASE) to "कर्क",
        Regex("\\bLeo\\b", RegexOption.IGNORE_CASE) to "सिंह",
        Regex("\\bVirgo\\b", RegexOption.IGNORE_CASE) to "कन्या",
        Regex("\\bLibra\\b", RegexOption.IGNORE_CASE) to "तुला",
        Regex("\\bScorpio\\b", RegexOption.IGNORE_CASE) to "वृश्चिक",
        Regex("\\bSagittarius\\b", RegexOption.IGNORE_CASE) to "धनु",
        Regex("\\bCapricorn\\b", RegexOption.IGNORE_CASE) to "मकर",
        Regex("\\bAquarius\\b", RegexOption.IGNORE_CASE) to "कुंभ",
        Regex("\\bPisces\\b", RegexOption.IGNORE_CASE) to "मीन",
        Regex("\\bAdi\\b") to "आदि",
        Regex("\\bMadhya\\b") to "मध्य",
        Regex("\\bAntya\\b") to "अंत्य",
        Regex("\\bNorth-East\\b", RegexOption.IGNORE_CASE) to "उत्तर पूर्व",
        Regex("\\bSouth-East\\b", RegexOption.IGNORE_CASE) to "दक्षिण पूर्व",
        Regex("\\bNorth-West\\b", RegexOption.IGNORE_CASE) to "उत्तर पश्चिम",
        Regex("\\bSouth-West\\b", RegexOption.IGNORE_CASE) to "दक्षिण पश्चिम",
        Regex("\\bEast\\b", RegexOption.IGNORE_CASE) to "पूर्व",
        Regex("\\bWest\\b", RegexOption.IGNORE_CASE) to "पश्चिम",
        Regex("\\bNorth\\b", RegexOption.IGNORE_CASE) to "उत्तर",
        Regex("\\bSouth\\b", RegexOption.IGNORE_CASE) to "दक्षिण",
        Regex("\\bNakshatra\\b", RegexOption.IGNORE_CASE) to "नक्षत्र",
        Regex("\\bLagna\\b", RegexOption.IGNORE_CASE) to "लग्न",
        Regex("\\bPada\\b", RegexOption.IGNORE_CASE) to "पाद",
        Regex("\\bExplore\\b", RegexOption.IGNORE_CASE) to "एक्सप्लोर",
        Regex("\\bNadi Studio\\b", RegexOption.IGNORE_CASE) to "नाड़ी स्टूडियो"
    )

    fun localizeInlineTermsForDevanagari(input: String): String {
        var s = input
        for ((rx, replacement) in INLINE_HINDI_TERMS) {
            s = s.replace(rx, replacement)
        }
        return s
    }

    /**
     * Converts Odia, Bengali, Kannada, Telugu, or Tamil Unicode script phonetically
     * to Devanagari so hi-IN neural TTS reads authentic regional dialects cleanly
     * whenever the device lacks a native regional offline voice pack.
     */
    fun toDevanagari(input: String): String {
        val out = StringBuilder(input.length + 16)
        for (ch in input) {
            val mapped = when (ch.code) {
                // === Odia (0x0B00..0x0B7F) ===
                0x0B5C -> '\u095C' // ड़ (precomposed nukta dda)
                0x0B5D -> '\u095D' // ढ़ (precomposed nukta ddha)
                0x0B5F -> 'य'  // ୟ
                0x0B33 -> 'ळ'  // ଳ
                0x0B35, 0x0B71 -> 'व' // ଵ, ୱ
                0x0B56, 0x0B57, 0x0B70 -> ' '
                in 0x0B66..0x0B6F -> ('0' + (ch.code - 0x0B66))
                in 0x0B01..0x0B4D -> (ch.code - 0x0200).toChar()

                // === Bengali / Assamese (0x0980..0x09FF) ===
                0x09CE -> 'त'  // ৎ
                0x09DC -> '\u095C' // ড় (precomposed nukta dda)
                0x09DD -> '\u095D' // ঢ় (precomposed nukta ddha)
                0x09DF -> 'य'  // য়
                0x09F0 -> 'र'  // ৰ
                0x09F1 -> 'व'  // ৱ
                0x09D7 -> ' '
                in 0x09E6..0x09EF -> ('0' + (ch.code - 0x09E6))
                in 0x0981..0x09CD -> (ch.code - 0x0080).toChar()

                // === Kannada (0x0C80..0x0CFF) ===
                0x0C8E, 0x0C8F -> 'ए' // ಎ, ಏ
                0x0C92, 0x0C93 -> 'ओ' // ಒ, ಓ
                0x0CB1 -> 'र'         // ಱ
                0x0CB3 -> 'ळ'         // ಳ
                0x0CC6, 0x0CC7 -> 'े' // ೆ, ೇ
                0x0CCA, 0x0CCB -> 'ो' // ೊ, ೋ
                0x0CD5, 0x0CD6 -> ' '
                in 0x0CE6..0x0CEF -> ('0' + (ch.code - 0x0CE6))
                in 0x0C82..0x0CCD -> (ch.code - 0x0380).toChar()

                // === Telugu (0x0C00..0x0C7F) ===
                0x0C0E, 0x0C0F -> 'ए' // ఎ, ఏ
                0x0C12, 0x0C13 -> 'ओ' // ఒ, ఓ
                0x0C31 -> 'र'         // ఱ
                0x0C33 -> 'ळ'         // ళ
                0x0C46, 0x0C47 -> 'े' // ె, ే
                0x0C4A, 0x0C4B -> 'ो' // ొ, ో
                0x0C55, 0x0C56 -> ' '
                in 0x0C66..0x0C6F -> ('0' + (ch.code - 0x0C66))
                in 0x0C01..0x0C4D -> (ch.code - 0x0300).toChar()

                // === Tamil (0x0B80..0x0BFF) ===
                in 0x0BE6..0x0BEF -> ('0' + (ch.code - 0x0BE6))
                else -> mapTamilChar(ch)
            }
            if (mapped != null) {
                out.append(mapped)
            } else {
                out.append(ch)
            }
        }
        // Clean stray spaces around combining Devanagari vowel signs after transliteration
        return out.toString()
            .replace(Regex("([ािीुूृेैोौ्ंःँ])\\s+"), "$1 ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
    }

    private fun mapTamilChar(ch: Char): Char? = when (ch.code) {
        0x0B82 -> 'ं'
        0x0B83 -> 'ः'
        0x0B85 -> 'अ'
        0x0B86 -> 'आ'
        0x0B87 -> 'इ'
        0x0B88 -> 'ई'
        0x0B89 -> 'उ'
        0x0B8A -> 'ऊ'
        0x0B8E, 0x0B8F -> 'ए'
        0x0B90 -> 'ऐ'
        0x0B92, 0x0B93 -> 'ओ'
        0x0B94 -> 'औ'
        0x0B95 -> 'क'
        0x0B99 -> 'ङ'
        0x0B9A -> 'च'
        0x0B9C -> 'ज'
        0x0B9E -> 'ञ'
        0x0B9F -> 'ट'
        0x0BA3 -> 'ण'
        0x0BA4 -> 'त'
        0x0BA8, 0x0BA9 -> 'न'
        0x0BAA -> 'प'
        0x0BAE -> 'म'
        0x0BAF -> 'य'
        0x0BB0, 0x0BB1 -> 'र'
        0x0BB2 -> 'ल'
        0x0BB3, 0x0BB4 -> 'ळ'
        0x0BB5 -> 'व'
        0x0BB6 -> 'श'
        0x0BB7 -> 'ष'
        0x0BB8 -> 'स'
        0x0BB9 -> 'ह'
        0x0BBE -> 'ा'
        0x0BBF -> 'ि'
        0x0BC0 -> 'ी'
        0x0BC1 -> 'ु'
        0x0BC2 -> 'ू'
        0x0BC6, 0x0BC7 -> 'े'
        0x0BC8 -> 'ै'
        0x0BCA, 0x0BCB -> 'ो'
        0x0BCC -> 'ौ'
        0x0BCD -> '्'
        else -> null
    }

    /** True if the locale needs phonetic Devanagari transliteration because only hi-IN is available offline. */
    fun isNonDevanagariIndicTag(bcp47Tag: String): Boolean {
        val code = bcp47Tag.substringBefore('-').lowercase(Locale.US)
        return code in setOf("or", "bn", "kn", "ta", "te")
    }
}
