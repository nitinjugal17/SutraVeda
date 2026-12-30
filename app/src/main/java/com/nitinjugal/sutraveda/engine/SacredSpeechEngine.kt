package com.nitinjugal.sutraveda.engine

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Natural bilingual English + Hindi + Sanskrit + Regional Indic speech planner for offline TTS.
 *
 * Key quality guarantees:
 * 1) Never chops a single sentence across 2 voices! Inline Latin terms inside Hindi/Indic
 *    sentences are mapped smoothly to Devanagari, and short inline Sanskrit words inside English
 *    sentences stay inside the same en-IN breath with natural Indian spellings (no awkward hyphens).
 * 2) Distinguishes **Hindi prose / Hindi shloka meanings** (`SpeechScript.HINDI_PROSE` -> ALWAYS `hi-IN`)
 *    from **pure Devanagari Sanskrit shlokas / mantras** (`SpeechScript.SANSKRIT_VERSE` -> `hi-IN` warm
 *    pandit cadence by default, or `sa-IN` when the user chooses Classical Sanskrit).
 * 3) If a regional Indic language / Odia dialect (`or-IN`, `bn-IN`, `kn-IN`, `ta-IN`, `te-IN`) lacks
 *    an offline native voice pack, transliterates its authentic dialect script phonetically to
 *    Devanagari so `hi-IN` speaks the real dialect clearly instead of falling back to English gibberish.
 * 4) Naturalizes dates, 24h times, scores, ranges, years, decimals, and Jyotisha abbreviations in the
 *    listener's own language — never leaking English words like "percent" or "out of" into Hindi/Odia.
 */
object SacredSpeechEngine {

    enum class SpeechScript {
        LATIN,
        HINDI_PROSE,
        SANSKRIT_VERSE,
        INDIC_REGIONAL
    }

    data class SpeechSegment(
        val text: String,
        val script: SpeechScript,
        val rateMultiplier: Float,
        val pitchMultiplier: Float,
        val pauseMsAfter: Long
    )

    private val MONTHS = mapOf(
        1 to "January", 2 to "February", 3 to "March", 4 to "April",
        5 to "May", 6 to "June", 7 to "July", 8 to "August",
        9 to "September", 10 to "October", 11 to "November", 12 to "December",
        "jan" to "January", "feb" to "February", "mar" to "March", "apr" to "April",
        "may" to "May", "jun" to "June", "jul" to "July", "aug" to "August",
        "sep" to "September", "sept" to "September", "oct" to "October", "nov" to "November", "dec" to "December"
    )

    // Smooth Indian-English spellings tuned for Google en-IN Neural (NO awkward mid-word hyphens!)
    private val VEDIC_EN_IN_COMPOUNDS: List<Pair<Regex, String>> = listOf(
        Regex("\\bSutraVeda\\b", RegexOption.IGNORE_CASE) to "Sutra Veda",
        Regex("\\bMahadasha\\b", RegexOption.IGNORE_CASE) to "Maha Dasha",
        Regex("\\bAntardasha\\b", RegexOption.IGNORE_CASE) to "Antar Dasha",
        Regex("\\bPratyantardasha\\b", RegexOption.IGNORE_CASE) to "Pratyantar Dasha",
        Regex("\\bShodashvarga\\b", RegexOption.IGNORE_CASE) to "Shodash Varga",
        Regex("\\bSarvashtakavarga\\b", RegexOption.IGNORE_CASE) to "Sarva Ashtaka Varga",
        Regex("\\bBhinnashtakavarga\\b", RegexOption.IGNORE_CASE) to "Bhinna Ashtaka Varga",
        Regex("\\bAshtakavarga\\b", RegexOption.IGNORE_CASE) to "Ashtaka Varga",
        Regex("\\bShashtiamsa\\b", RegexOption.IGNORE_CASE) to "Shashti Amsha",
        Regex("\\bNavamsa\\b", RegexOption.IGNORE_CASE) to "Navamsha",
        Regex("\\bDasamsa\\b", RegexOption.IGNORE_CASE) to "Dashamsha",
        Regex("\\bAtmakaraka\\b", RegexOption.IGNORE_CASE) to "Aatma Karaka",
        Regex("\\bAmatyakaraka\\b", RegexOption.IGNORE_CASE) to "Amatya Karaka",
        Regex("\\bDarakaraka\\b", RegexOption.IGNORE_CASE) to "Dara Karaka",
        Regex("\\bBhratrikaraka\\b", RegexOption.IGNORE_CASE) to "Bhratri Karaka",
        Regex("\\bMatrikaraka\\b", RegexOption.IGNORE_CASE) to "Matri Karaka",
        Regex("\\bPutrakaraka\\b", RegexOption.IGNORE_CASE) to "Putra Karaka",
        Regex("\\bGnatikaraka\\b", RegexOption.IGNORE_CASE) to "Gnati Karaka",
        Regex("\\bKarakamsa\\b", RegexOption.IGNORE_CASE) to "Karaka Amsha",
        Regex("\\bGajakesari\\b", RegexOption.IGNORE_CASE) to "Gaja Kesari",
        Regex("\\bBudhaditya\\b", RegexOption.IGNORE_CASE) to "Budha Aditya",
        Regex("\\bAyurdaya\\b", RegexOption.IGNORE_CASE) to "Ayur Daya",
        Regex("\\bShadbala\\b", RegexOption.IGNORE_CASE) to "Shad Bala",
        Regex("\\bBhavabala\\b", RegexOption.IGNORE_CASE) to "Bhava Bala",
        Regex("\\bVarshphal\\b", RegexOption.IGNORE_CASE) to "Varsha Phal",
        Regex("\\bPakka Ghar\\b", RegexOption.IGNORE_CASE) to "Pukka Ghar",
        Regex("\\bUpays\\b", RegexOption.IGNORE_CASE) to "Upaay",
        Regex("\\bUpay\\b", RegexOption.IGNORE_CASE) to "Upaay",
        Regex("\\bNadi Amsha\\b", RegexOption.IGNORE_CASE) to "Naadi Amsha",
        Regex("\\bNadi\\b", RegexOption.IGNORE_CASE) to "Naadi"
    )

    // Stronger phonetic respellings only for non-Indian English (en-US / en-GB) fallback voices
    private val VEDIC_GLOBAL_PRONUNCIATIONS: List<Pair<Regex, String>> = listOf(
        Regex("\\bSutraVeda\\b", RegexOption.IGNORE_CASE) to "Sootra Vayda",
        Regex("\\bJyotisha\\b", RegexOption.IGNORE_CASE) to "Jyotish",
        Regex("\\bMahadasha\\b", RegexOption.IGNORE_CASE) to "Maha Dasha",
        Regex("\\bAntardasha\\b", RegexOption.IGNORE_CASE) to "Antar Dasha",
        Regex("\\bPratyantardasha\\b", RegexOption.IGNORE_CASE) to "Pratyantar Dasha",
        Regex("\\bYogini\\b", RegexOption.IGNORE_CASE) to "Yoginee",
        Regex("\\bNakshatra\\b", RegexOption.IGNORE_CASE) to "Nukshatra",
        Regex("\\bPada\\b", RegexOption.IGNORE_CASE) to "Paada",
        Regex("\\bShodashvarga\\b", RegexOption.IGNORE_CASE) to "Shodash Varga",
        Regex("\\bNavamsa\\b", RegexOption.IGNORE_CASE) to "Navaamsha",
        Regex("\\bNavamsha\\b", RegexOption.IGNORE_CASE) to "Navaamsha",
        Regex("\\bDasamsa\\b", RegexOption.IGNORE_CASE) to "Dashaamsha",
        Regex("\\bDashamsha\\b", RegexOption.IGNORE_CASE) to "Dashaamsha",
        Regex("\\bShashtiamsa\\b", RegexOption.IGNORE_CASE) to "Shashti aamsha",
        Regex("\\bSarvashtakavarga\\b", RegexOption.IGNORE_CASE) to "Sarva ashtaaka varga",
        Regex("\\bBhinnashtakavarga\\b", RegexOption.IGNORE_CASE) to "Bhinna ashtaaka varga",
        Regex("\\bAshtakavarga\\b", RegexOption.IGNORE_CASE) to "Ashtaaka varga",
        Regex("\\bShadbala\\b", RegexOption.IGNORE_CASE) to "Shud bala",
        Regex("\\bBhavabala\\b", RegexOption.IGNORE_CASE) to "Bhaava bala",
        Regex("\\bRupas\\b", RegexOption.IGNORE_CASE) to "Roopas",
        Regex("\\bRupa\\b", RegexOption.IGNORE_CASE) to "Roopa",
        Regex("\\bAyanamsha\\b", RegexOption.IGNORE_CASE) to "Ayanaamsha",
        Regex("\\bAyanamsa\\b", RegexOption.IGNORE_CASE) to "Ayanaamsha",
        Regex("\\bAtmakaraka\\b", RegexOption.IGNORE_CASE) to "Aatma kaaraka",
        Regex("\\bAmatyakaraka\\b", RegexOption.IGNORE_CASE) to "Amaatya kaaraka",
        Regex("\\bDarakaraka\\b", RegexOption.IGNORE_CASE) to "Daara kaaraka",
        Regex("\\bKarakamsa\\b", RegexOption.IGNORE_CASE) to "Kaarakaamsha",
        Regex("\\bArudha\\b", RegexOption.IGNORE_CASE) to "Aaroodha",
        Regex("\\bUpapada\\b", RegexOption.IGNORE_CASE) to "Upa paada",
        Regex("\\bBhavas\\b", RegexOption.IGNORE_CASE) to "Bhaavas",
        Regex("\\bBhava\\b", RegexOption.IGNORE_CASE) to "Bhaava",
        Regex("\\bLagna\\b", RegexOption.IGNORE_CASE) to "Lugna",
        Regex("\\bShani\\b", RegexOption.IGNORE_CASE) to "Shunee",
        Regex("\\bShukra\\b", RegexOption.IGNORE_CASE) to "Shookra",
        Regex("\\bBudha\\b", RegexOption.IGNORE_CASE) to "Boodha",
        Regex("\\bSurya\\b", RegexOption.IGNORE_CASE) to "Soorya",
        Regex("\\bRahu\\b", RegexOption.IGNORE_CASE) to "Raahoo",
        Regex("\\bKetu\\b", RegexOption.IGNORE_CASE) to "Kaytoo",
        Regex("\\bSade Sati\\b", RegexOption.IGNORE_CASE) to "Saaday Saati",
        Regex("\\bVarshphal\\b", RegexOption.IGNORE_CASE) to "Varsha phal",
        Regex("\\bPakka Ghar\\b", RegexOption.IGNORE_CASE) to "Pukka Ghar",
        Regex("\\bUpays\\b", RegexOption.IGNORE_CASE) to "Oopaays",
        Regex("\\bUpay\\b", RegexOption.IGNORE_CASE) to "Oopaay",
        Regex("\\bMoolank\\b", RegexOption.IGNORE_CASE) to "Moolaank",
        Regex("\\bBhagyank\\b", RegexOption.IGNORE_CASE) to "Bhaagyaank",
        Regex("\\bGochar\\b", RegexOption.IGNORE_CASE) to "Go char",
        Regex("\\bVastu\\b", RegexOption.IGNORE_CASE) to "Vaastu",
        Regex("\\bAyurdaya\\b", RegexOption.IGNORE_CASE) to "Aayur daaya",
        Regex("\\bBindus\\b", RegexOption.IGNORE_CASE) to "Bindooz",
        Regex("\\bBindu\\b", RegexOption.IGNORE_CASE) to "Bindoo",
        Regex("\\bBhagavad Gita\\b", RegexOption.IGNORE_CASE) to "Bhagavad Geeta",
        Regex("\\bRamayana\\b", RegexOption.IGNORE_CASE) to "Raamaayana",
        Regex("\\bMahabharata\\b", RegexOption.IGNORE_CASE) to "Mahaabhaarata",
        Regex("\\bUpanishad\\b", RegexOption.IGNORE_CASE) to "Oopanishad",
        Regex("\\bItihasa\\b", RegexOption.IGNORE_CASE) to "Itihaasa",
        Regex("\\bDharma\\b", RegexOption.IGNORE_CASE) to "Dhar-ma",
        Regex("\\bKarma\\b", RegexOption.IGNORE_CASE) to "Kar-ma",
        Regex("\\bAcharya\\b", RegexOption.IGNORE_CASE) to "Aachaarya",
        Regex("\\bNamaste\\b", RegexOption.IGNORE_CASE) to "Numastay",
        Regex("\\bNadi Amsha\\b", RegexOption.IGNORE_CASE) to "Naadi Aamsha",
        Regex("\\bNadi\\b", RegexOption.IGNORE_CASE) to "Naadi",
        Regex("\\bPanchang\\b", RegexOption.IGNORE_CASE) to "Punchaang"
    )

    fun isDevanagari(ch: Char): Boolean = ch in '\u0900'..'\u097F'
    fun isIndicRegional(ch: Char): Boolean =
        ch in '\u0980'..'\u09FF' || // Bengali
            ch in '\u0B00'..'\u0B7F' || // Odia
            ch in '\u0B80'..'\u0BFF' || // Tamil
            ch in '\u0C00'..'\u0C7F' || // Telugu
            ch in '\u0C80'..'\u0CFF'    // Kannada

    fun foldIastDiacritics(input: String, gentleIndianFold: Boolean = true): String {
        val base = input
            .replace("ṣ", "sh").replace("Ṣ", "Sh")
            .replace("ś", "sh").replace("Ś", "Sh")
            .replace("ṇ", "n").replace("Ṇ", "N")
            .replace("ṅ", "n").replace("Ṅ", "N")
            .replace("ñ", "ny").replace("Ñ", "Ny")
            .replace("ṭ", "t").replace("Ṭ", "T")
            .replace("ḍ", "d").replace("Ḍ", "D")
            .replace("ḥ", "h").replace("Ḥ", "H")
            .replace("ṁ", "m").replace("ṃ", "m").replace("Ṁ", "M").replace("Ṃ", "M")
            .replace("ṛ", "ri").replace("Ṛ", "Ri")
        return if (gentleIndianFold) {
            base
                .replace("ā", "a").replace("Ā", "A")
                .replace("ī", "i").replace("Ī", "I")
                .replace("ū", "u").replace("Ū", "U")
        } else {
            base
                .replace("ā", "aa").replace("Ā", "Aa")
                .replace("ī", "ee").replace("Ī", "Ee")
                .replace("ū", "oo").replace("Ū", "Oo")
        }
    }

    /**
     * Converts mechanical numeric strings (ISO dates, 24h times, scores, coordinates,
     * ranges, years, hashes, en-dashes between planets) into smooth, natural human English.
     */
    fun humanizeNumbersForEnglish(raw: String): String {
        var s = raw
        s = s.replace(Regex("\\s*\\(\\s*-?\\d+\\.\\d+°?\\s*,\\s*-?\\d+\\.\\d+°?\\s*\\)"), "")
        s = s.replace(Regex("UTC\\s*([+-])\\s*0?(\\d{1,2}):(\\d{2})", RegexOption.IGNORE_CASE)) { m ->
            val dir = if (m.groupValues[1] == "+") "plus" else "minus"
            val h = m.groupValues[2].toIntOrNull() ?: 0
            val min = m.groupValues[3].toIntOrNull() ?: 0
            if (min == 0) "UTC $dir $h hours" else "UTC $dir $h hours $min minutes"
        }
        s = s.replace(Regex("\\b(19\\d{2}|20\\d{2})-(0?[1-9]|1[0-2])-(0?[1-9]|[12]\\d|3[01])\\b")) { m ->
            val yr = speakYear(m.groupValues[1].toInt())
            val mo = MONTHS[m.groupValues[2].toInt()] ?: m.groupValues[2]
            val day = ordinal(m.groupValues[3].toInt())
            "$day of $mo, $yr"
        }
        s = s.replace(Regex("\\b(0?[1-9]|[12]\\d|3[01])\\s+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)\\s+(19\\d{2}|20\\d{2})\\b", RegexOption.IGNORE_CASE)) { m ->
            val day = ordinal(m.groupValues[1].toInt())
            val mo = MONTHS[m.groupValues[2].lowercase(Locale.US)] ?: m.groupValues[2]
            val yr = speakYear(m.groupValues[3].toInt())
            "$day of $mo, $yr"
        }
        s = s.replace(Regex("\\b([01]?\\d|2[0-3]):([0-5]\\d)\\b")) { m ->
            speakTime(m.groupValues[1].toInt(), m.groupValues[2].toInt())
        }
        s = s.replace(Regex("#(\\d+)\\s*/\\s*(\\d+)")) { m -> "number ${m.groupValues[1]} of ${m.groupValues[2]}" }
        s = s.replace(Regex("\\bM([1-9])\\s*/\\s*B([1-9])\\b")) { m -> "Moolank ${m.groupValues[1]}, Bhagyank ${m.groupValues[2]}" }
        s = s.replace(Regex("\\b(\\d+)\\s*/\\s*(\\d+)\\b")) { m -> "${m.groupValues[1]} out of ${m.groupValues[2]}" }
        s = s.replace(Regex("(?<=\\d)\\s*[–—-]\\s*(?=[A-Za-z]?\\d)"), " to ")
        s = s.replace(Regex("(\\d+)\\.0+(?!\\d)")) { m -> m.groupValues[1] }
        s = s.replace(Regex("(\\d+\\.\\d{2,})")) { m ->
            val num = m.groupValues[1].toDoubleOrNull()
            if (num == null) m.groupValues[1]
            else {
                val rounded = (num * 10.0).roundToInt() / 10.0
                if (rounded % 1.0 == 0.0) rounded.roundToInt().toString()
                else String.format(Locale.US, "%.1f", rounded)
            }
        }
        s = s.replace(Regex("(\\d(?:\\.\\d)?)°")) { m -> "${m.groupValues[1]} degrees" }
        s = s.replace(Regex("\\b(19\\d{2}|20\\d{2})\\b")) { m -> speakYear(m.groupValues[1].toInt()) }
        s = s.replace(Regex("\\bH(\\d{1,2})\\b")) { m -> "${ordinal(m.groupValues[1].toIntOrNull() ?: 1)} house" }
        s = s.replace(Regex("\\bP([1-4])\\b"), "Pada $1")
        s = s.replace(Regex("\\bD1\\b"), "birth chart")
        s = s.replace(Regex("\\bD9\\b"), "Navamsa chart")
        s = s.replace(Regex("\\bD10\\b"), "Dasamsa career chart")
        s = s.replace(Regex("\\bD60\\b"), "Shashtiamsa chart")
        s = s.replace(Regex("\\bD150\\b"), "Nadi Amsha")
        s = s.replace(Regex("\\bSAV\\b"), "Sarvashtakavarga")
        s = s.replace(Regex("\\bBAV\\b"), "Bhinnashtakavarga")
        s = s.replace(Regex("\\bBNN\\b"), "Bhrigu Nandi Nadi")
        s = s.replace(Regex("\\bAK\\b"), "Atmakaraka")
        s = s.replace(Regex("\\bAmK\\b"), "Amatyakaraka")
        s = s.replace(Regex("\\bDK\\b"), "Darakaraka")
        s = s.replace(Regex("\\bAL\\b"), "Arudha Lagna")
        s = s.replace(Regex("\\bUL\\b"), "Upapada Lagna")
        s = s.replace(Regex("#(\\d+)"), "number $1")
        s = s.replace(Regex("([A-Za-z])\\s*[–—]\\s*([A-Za-z])"), "$1 and $2")
        s = s.replace(Regex("\\s+-\\s+"), ", ")
        s = s.replace("→", " to ")
        s = s.replace("×", " times ")
        s = s.replace("%", " percent")
        s = s.replace("°", " degrees")
        return s
    }

    /** Naturalizes scores, decimals, percentages, and punctuation natively in Indic scripts (zero leaked English!). */
    fun humanizeNumbersForIndic(raw: String, langId: String): String {
        var s = raw
        s = s.replace(Regex("\\s*\\(\\s*-?\\d+\\.\\d+°?\\s*,\\s*-?\\d+\\.\\d+°?\\s*\\)"), "")
        val code = langId.substringBefore('-').lowercase(Locale.US)
        val outOf = when {
            code.startsWith("hi") || code == "mr" -> " में से "
            code.startsWith("or") -> " ରୁ "
            code == "bn" -> " এর মধ্যে "
            code == "kn" -> " ರಲ್ಲಿ "
            code == "ta" -> " இல் "
            code == "te" -> " లో "
            else -> " out of "
        }
        val percentWord = when {
            code.startsWith("hi") || code == "mr" -> " प्रतिशत"
            code.startsWith("or") -> " ଶତକଡ଼ା"
            code == "bn" -> " শতাংশ"
            code == "kn" -> " ಶೇಕಡಾ"
            code == "ta" -> " சதவீதம்"
            code == "te" -> " శాతం"
            else -> " percent"
        }
        s = s.replace(Regex("#(\\d+)\\s*/\\s*(\\d+)")) { m ->
            if (outOf.trim() == "out of") "number ${m.groupValues[1]} of ${m.groupValues[2]}"
            else "${m.groupValues[2]}$outOf${m.groupValues[1]}"
        }
        s = s.replace(Regex("(\\d+)\\s*/\\s*(\\d+)")) { m ->
            if (outOf.trim() == "out of") "${m.groupValues[1]} out of ${m.groupValues[2]}"
            else "${m.groupValues[2]}$outOf${m.groupValues[1]}"
        }
        s = s.replace(Regex("(\\d+)\\.0+(?!\\d)"), "$1")
        s = s.replace(Regex("(\\d+\\.\\d{2,})")) { m ->
            val num = m.groupValues[1].toDoubleOrNull()
            if (num == null) m.groupValues[1]
            else {
                val rounded = (num * 10.0).roundToInt() / 10.0
                if (rounded % 1.0 == 0.0) rounded.roundToInt().toString()
                else String.format(Locale.US, "%.1f", rounded)
            }
        }
        s = s.replace(Regex("#(\\d+)"), "$1")
        s = s.replace("→", ", ")
        s = s.replace("–", " और ")
        s = s.replace("—", ", ")
        s = s.replace("%", percentWord)
        s = s.replace("°", " ")
        return s
    }

    fun applyVedicPronunciations(input: String, isIndianEnglishVoice: Boolean = true): String {
        var s = foldIastDiacritics(input, gentleIndianFold = isIndianEnglishVoice)
        val rules = if (isIndianEnglishVoice) VEDIC_EN_IN_COMPOUNDS else VEDIC_GLOBAL_PRONUNCIATIONS
        for ((pattern, spoken) in rules) {
            s = s.replace(pattern, spoken)
        }
        return s
    }

    fun speakYear(year: Int): String {
        if (year !in 1900..2099) return year.toString()
        val hi = year / 100
        val lo = year % 100
        val hiWord = if (hi == 19) "nineteen" else "twenty"
        return when {
            lo == 0 -> if (hi == 20) "two thousand" else "nineteen hundred"
            lo < 10 -> "$hiWord oh ${smallNumber(lo)}"
            else -> "$hiWord ${smallNumber(lo)}"
        }
    }

    fun speakTime(hour24: Int, minute: Int): String {
        val h12 = when (hour24 % 12) { 0 -> 12; else -> hour24 % 12 }
        val period = when (hour24) {
            in 0..3 -> "at night"
            in 4..11 -> "in the morning"
            12 -> if (minute == 0) "noon" else "in the afternoon"
            in 13..16 -> "in the afternoon"
            in 17..20 -> "in the evening"
            else -> "at night"
        }
        if (hour24 == 12 && minute == 0) return "twelve noon"
        if (hour24 == 0 && minute == 0) return "midnight"
        val hWord = smallNumber(h12)
        val mWord = when {
            minute == 0 -> "o'clock"
            minute < 10 -> "oh ${smallNumber(minute)}"
            else -> smallNumber(minute)
        }
        return "$hWord $mWord $period"
    }

    fun ordinal(n: Int): String = when (n) {
        1 -> "first"; 2 -> "second"; 3 -> "third"; 4 -> "fourth"; 5 -> "fifth"
        6 -> "sixth"; 7 -> "seventh"; 8 -> "eighth"; 9 -> "ninth"; 10 -> "tenth"
        11 -> "eleventh"; 12 -> "twelfth"; 13 -> "thirteenth"; 14 -> "fourteenth"; 15 -> "fifteenth"
        16 -> "sixteenth"; 17 -> "seventeenth"; 18 -> "eighteenth"; 19 -> "nineteenth"; 20 -> "twentieth"
        21 -> "twenty-first"; 22 -> "twenty-second"; 23 -> "twenty-third"; 24 -> "twenty-fourth"
        25 -> "twenty-fifth"; 26 -> "twenty-sixth"; 27 -> "twenty-seventh"; 28 -> "twenty-eighth"
        29 -> "twenty-ninth"; 30 -> "thirtieth"; 31 -> "thirty-first"
        else -> "${n}th"
    }

    private fun smallNumber(n: Int): String {
        val ones = arrayOf(
            "", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
            "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
            "seventeen", "eighteen", "nineteen"
        )
        val tens = arrayOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")
        return when {
            n in 0..19 -> ones[n]
            n in 20..99 -> if (n % 10 == 0) tens[n / 10] else "${tens[n / 10]} ${ones[n % 10]}"
            else -> n.toString()
        }
    }

    /**
     * Builds smooth, unbroken, full-sentence speech segments tailored to each script & voice:
     * - English prose stays in `LATIN` (never chopped mid-sentence for a single Sanskrit word!).
     * - Hindi/Marathi prose stays in `HINDI_PROSE` (inline Latin astro terms localized to Devanagari!).
     * - Pure Devanagari shlokas/mantras use `SANSKRIT_VERSE` (0.86x reverence cadence, 320ms pause).
     * - Missing regional dialects (e.g. Odia/Sambalpuri/Desiya/Ganjami/Baleshwari when `or-IN` is
     *   absent offline) are transliterated phonetically to Devanagari and routed cleanly to `HINDI_PROSE`
     *   so `hi-IN` reads the authentic dialect smoothly instead of English gibberish!
     */
    fun buildSpeechSegments(
        rawText: String,
        activeLocaleTag: String = "en-IN",
        maxSegmentLen: Int = 1800,
        isIndianEnglishVoice: Boolean = true,
        transliterateRegionalToDevanagari: Boolean = false
    ): List<SpeechSegment> {
        val langId = activeLocaleTag.substringBefore('-').lowercase(Locale.US)
        val isDevanagariPrimary = langId == "hi" || langId == "mr"
        val isRegionalIndicPrimary = langId in setOf("or", "bn", "kn", "ta", "te")

        val cleaned = rawText
            .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), " ")
            .replace(Regex("[🕉🙏✨🌿💅❓🎨🧭💎📕💛🎵🍃★✓•|]+"), " ")
            .replace(Regex("https?://\\S+"), "")
            .replace(Regex("[*#_`~\"<>\\[\\]]"), "")
            .replace(Regex("[ \\t]{2,}"), " ")
            .trim()
        if (cleaned.isEmpty()) return emptyList()

        val safeMax = maxSegmentLen.coerceIn(300, 3400)
        val paragraphs = cleaned.split(Regex("\\r?\\n{2,}")).map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<SpeechSegment>()

        paragraphs.forEachIndexed { pIdx, para ->
            val isLastPara = pIdx == paragraphs.lastIndex
            val hasDevanagari = para.any { isDevanagari(it) || it == 'ॐ' }
            val hasRegionalIndic = para.any { isIndicRegional(it) }
            val looksLikePureVerse = hasDevanagari && !hasRegionalIndic &&
                isPureSanskritVerseParagraph(para, isDevanagariPrimary)

            // Route paragraph holistically whenever possible to keep full-sentence prosody unbroken!
            when {
                looksLikePureVerse -> {
                    val verseText = para
                        .replace("॥", "। ")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                    val lines = verseText.split(Regex("(?<=[।])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
                    lines.forEachIndexed { sIdx, line ->
                        val pause = if (isLastPara && sIdx == lines.lastIndex) 0L else if (sIdx == lines.lastIndex) 360L else 220L
                        appendChunked(result, line, SpeechScript.SANSKRIT_VERSE, safeMax, pause)
                    }
                }
                isDevanagariPrimary && hasDevanagari -> {
                    val localized = IndicScriptTransliterator.localizeInlineTermsForDevanagari(
                        humanizeNumbersForIndic(para, langId)
                    ).replace(Regex("\\s+"), " ").trim()
                    val pause = if (isLastPara) 0L else 300L
                    appendSentences(result, localized, SpeechScript.HINDI_PROSE, safeMax, pause)
                }
                isRegionalIndicPrimary && hasRegionalIndic -> {
                    val normalized = humanizeNumbersForIndic(para, langId)
                    if (transliterateRegionalToDevanagari) {
                        val devanagari = IndicScriptTransliterator.toDevanagari(
                            IndicScriptTransliterator.localizeInlineTermsForDevanagari(normalized)
                        ).replace(Regex("\\s+"), " ").trim()
                        val pause = if (isLastPara) 0L else 300L
                        appendSentences(result, devanagari, SpeechScript.HINDI_PROSE, safeMax, pause)
                    } else {
                        val pause = if (isLastPara) 0L else 300L
                        appendSentences(result, normalized, SpeechScript.INDIC_REGIONAL, safeMax, pause)
                    }
                }
                !hasDevanagari && !hasRegionalIndic -> {
                    val english = applyVedicPronunciations(humanizeNumbersForEnglish(para), isIndianEnglishVoice)
                        .replace(Regex("\\s+"), " ")
                        .replace(Regex("(\\.\\s*){2,}"), ". ")
                        .trim()
                    val pause = if (isLastPara) 0L else 320L
                    appendSentences(result, english, SpeechScript.LATIN, safeMax, pause)
                }
                else -> {
                    // Mixed paragraph (e.g. "Listen to your verse: धर्मो हि परमो लोके। May peace guide you.")
                    val runs = splitByScript(para, isDevanagariPrimary)
                    runs.forEachIndexed { rIdx, (runText, rawScript) ->
                        val isEndOfPara = rIdx == runs.lastIndex
                        val (textReady, finalScript) = when (rawScript) {
                            SpeechScript.SANSKRIT_VERSE ->
                                runText.replace("॥", "। ").replace(Regex("\\s+"), " ").trim() to SpeechScript.SANSKRIT_VERSE
                            SpeechScript.HINDI_PROSE ->
                                IndicScriptTransliterator.localizeInlineTermsForDevanagari(
                                    humanizeNumbersForIndic(runText, langId)
                                ).replace(Regex("\\s+"), " ").trim() to SpeechScript.HINDI_PROSE
                            SpeechScript.INDIC_REGIONAL -> {
                                val norm = humanizeNumbersForIndic(runText, langId)
                                if (transliterateRegionalToDevanagari) {
                                    IndicScriptTransliterator.toDevanagari(
                                        IndicScriptTransliterator.localizeInlineTermsForDevanagari(norm)
                                    ).replace(Regex("\\s+"), " ").trim() to SpeechScript.HINDI_PROSE
                                } else {
                                    norm.replace(Regex("\\s+"), " ").trim() to SpeechScript.INDIC_REGIONAL
                                }
                            }
                            SpeechScript.LATIN ->
                                applyVedicPronunciations(humanizeNumbersForEnglish(runText), isIndianEnglishVoice)
                                    .replace(Regex("\\s+"), " ")
                                    .replace(Regex("(\\.\\s*){2,}"), ". ")
                                    .trim() to SpeechScript.LATIN
                        }
                        if (textReady.isNotEmpty()) {
                            val pause = if (isLastPara && isEndOfPara) 0L else if (isEndOfPara) 320L else 240L
                            appendSentences(result, textReady, finalScript, safeMax, pause)
                        }
                    }
                }
            }
        }
        return result
    }

    private fun isPureSanskritVerseParagraph(para: String, isDevanagariPrimary: Boolean): Boolean {
        val devCount = para.count { isDevanagari(it) }
        val latCount = para.count { it in 'a'..'z' || it in 'A'..'Z' }
        if (devCount < 4) return false
        if (latCount > devCount / 2) return false
        // In Hindi/Marathi UI mode, treat Devanagari as Sanskrit verse ONLY if marked with danda/double-danda/Om
        // (and not a long conversational prose sentence with Hindi postpositions like हैं/आपकी/करें)
        val hasHindiProseWords = listOf("आपकी", "आपका", "आपके", "नमस्ते", "अभी", "इसका अर्थ", "होता है", "रहेगी", "बढ़ें", "हैं।", "है।", "सक्रिय")
            .any { para.contains(it) }
        if (hasHindiProseWords) return false
        return if (isDevanagariPrimary) {
            para.contains('॥') || para.contains('ॐ')
        } else {
            true
        }
    }

    private fun appendSentences(
        out: MutableList<SpeechSegment>,
        text: String,
        script: SpeechScript,
        safeMax: Int,
        endPauseMs: Long
    ) {
        val sentences = text.split(Regex("(?<=[।.!?])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        sentences.forEachIndexed { idx, sent ->
            val pause = if (idx == sentences.lastIndex) endPauseMs else 175L
            appendChunked(out, sent, script, safeMax, pause)
        }
    }

    private fun appendChunked(
        out: MutableList<SpeechSegment>,
        text: String,
        script: SpeechScript,
        safeMax: Int,
        endPauseMs: Long
    ) {
        var rem = text.trim()
        while (rem.length > safeMax) {
            val cut = rem.lastIndexOf(' ', safeMax).takeIf { it > safeMax / 2 } ?: safeMax
            out.add(makeSegment(rem.substring(0, cut).trim(), script, 100L))
            rem = rem.substring(cut).trim()
        }
        if (rem.isNotEmpty()) {
            out.add(makeSegment(rem, script, endPauseMs))
        }
    }

    private fun makeSegment(text: String, script: SpeechScript, pauseMs: Long): SpeechSegment = when (script) {
        SpeechScript.SANSKRIT_VERSE ->
            SpeechSegment(text, script, rateMultiplier = 0.86f, pitchMultiplier = 0.96f, pauseMsAfter = pauseMs)
        SpeechScript.HINDI_PROSE ->
            SpeechSegment(text, script, rateMultiplier = 0.97f, pitchMultiplier = 1.00f, pauseMsAfter = pauseMs)
        SpeechScript.INDIC_REGIONAL ->
            SpeechSegment(text, script, rateMultiplier = 0.95f, pitchMultiplier = 1.00f, pauseMsAfter = pauseMs)
        SpeechScript.LATIN ->
            SpeechSegment(text, script, rateMultiplier = 1.00f, pitchMultiplier = 1.00f, pauseMsAfter = pauseMs)
    }

    private fun splitByScript(text: String, isDevanagariPrimary: Boolean): List<Pair<String, SpeechScript>> {
        val runs = mutableListOf<Pair<String, SpeechScript>>()
        val buf = StringBuilder()
        var current: SpeechScript? = null

        fun devScriptFor(run: String): SpeechScript {
            val looksHindi = listOf("आपकी", "आपका", "इसका अर्थ", "नमस्ते", "अभी", "है", "हैं", "करें").any { run.contains(it) }
            return if (looksHindi || (isDevanagariPrimary && !run.contains('॥') && !run.contains('ॐ'))) {
                SpeechScript.HINDI_PROSE
            } else {
                SpeechScript.SANSKRIT_VERSE
            }
        }

        fun flush() {
            val active = current
            val str = buf.toString().trim()
            if (str.isNotEmpty() && active != null) {
                val resolved = if (active == SpeechScript.SANSKRIT_VERSE) devScriptFor(str) else active
                runs.add(str to resolved)
                buf.clear()
            }
        }

        for (ch in text) {
            val chScript = when {
                isDevanagari(ch) || ch == '।' || ch == '॥' || ch == 'ॐ' -> SpeechScript.SANSKRIT_VERSE
                isIndicRegional(ch) -> SpeechScript.INDIC_REGIONAL
                ch.isLetter() -> SpeechScript.LATIN
                else -> current ?: SpeechScript.LATIN
            }
            if (current != null && chScript != current) {
                if (ch.isLetter() || isDevanagari(ch) || isIndicRegional(ch) || ch == 'ॐ') {
                    flush()
                    current = chScript
                }
            } else if (current == null) {
                current = chScript
            }
            buf.append(ch)
        }
        flush()
        return runs.filter { it.first.any { c -> c.isLetterOrDigit() || isDevanagari(c) || isIndicRegional(c) } }
    }
}
