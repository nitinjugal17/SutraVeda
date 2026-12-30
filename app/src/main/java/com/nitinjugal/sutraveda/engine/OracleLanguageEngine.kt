package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.PipelineRunSummary

/**
 * 100% Offline Multilingual Oracle Localization Layer covering:
 * - English (en-IN)
 * - Hindi / हिन्दी (hi-IN)
 * - Odia / ଓଡ଼ିଆ — Standard Katakiya + ALL major regional Odisha dialects:
 *   • Sambalpuri / Kosli (West Odisha)
 *   • Desiya / Koraputia (South Odisha)
 *   • Ganjami / Berhampuri (Coastal South Odisha)
 *   • Baleshwari (North Odisha)
 * - Bengali / বাংলা (bn-IN)
 * - Kannada / ಕನ್ನಡ (kn-IN)
 * - Tamil / தமிழ் (ta-IN)
 * - Telugu / తెలుగు (te-IN)
 * - Marathi / मराठी (mr-IN)
 */
enum class OracleLanguage(
    val id: String,
    val nativeName: String,
    val englishName: String,
    val shortChip: String,
    val bcp47Tag: String,
    val group: String, // "Primary", "Odia Regional Dialects", "More Indian Languages"
    val regionNote: String
) {
    ENGLISH("en", "English", "English", "EN", "en-IN", "Primary", "India / Global"),
    HINDI("hi", "हिन्दी", "Hindi", "हिन्दी", "hi-IN", "Primary", "North & Central India"),
    ODIA_STANDARD("or", "ଓଡ଼ିଆ (କଟକୀୟା)", "Odia (Standard)", "ଓଡ଼ିଆ", "or-IN", "Odia Regional Dialects", "Cuttack / Puri / Bhubaneswar"),
    ODIA_SAMBALPURI("or_sbp", "ସମ୍ବଲପୁରୀ (କୋସଲି)", "Sambalpuri / Kosli", "ସମ୍ବଲପୁରୀ", "or-IN", "Odia Regional Dialects", "West Odisha (Sambalpur, Balangir, Bargarh)"),
    ODIA_DESIYA("or_des", "ଦେଶିଆ (କୋରାପୁଟିଆ)", "Desiya (Koraputia)", "ଦେଶିଆ", "or-IN", "Odia Regional Dialects", "South Odisha (Koraput, Rayagada, Nabarangpur)"),
    ODIA_GANJAMI("or_gnj", "ଗଞ୍ଜାମୀ (ବ୍ରହ୍ମପୁରୀ)", "Ganjami (Berhampuri)", "ଗଞ୍ଜାମୀ", "or-IN", "Odia Regional Dialects", "Coastal South (Ganjam, Berhampur, Gajapati)"),
    ODIA_BALESHWARI("or_bls", "ବାଲେଶ୍ୱରୀ", "Baleshwari (North Odia)", "ବାଲେଶ୍ୱରୀ", "or-IN", "Odia Regional Dialects", "North Odisha (Balasore, Bhadrak, Mayurbhanj)"),
    BENGALI("bn", "বাংলা", "Bengali", "বাংলা", "bn-IN", "Primary", "West Bengal, Tripura & Assam"),
    KANNADA("kn", "ಕನ್ನಡ", "Kannada (Kannadiga)", "ಕನ್ನಡ", "kn-IN", "Primary", "Karnataka"),
    TAMIL("ta", "தமிழ்", "Tamil", "தமிழ்", "ta-IN", "More Indian Languages", "Tamil Nadu & Sri Lanka"),
    TELUGU("te", "తెలుగు", "Telugu", "తెలుగు", "te-IN", "More Indian Languages", "Andhra Pradesh & Telangana"),
    MARATHI("mr", "मराठी", "Marathi", "मराठी", "mr-IN", "More Indian Languages", "Maharashtra");

    val isOdiaFamily: Boolean get() = id.startsWith("or")

    companion object {
        fun fromId(id: String?): OracleLanguage =
            entries.firstOrNull { it.id == id } ?: ENGLISH
    }
}

object OracleLanguageEngine {

    private val SIGNS_EN = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )

    private val SIGNS_HI = listOf("मेष", "वृषभ", "मिथुन", "कर्क", "सिंह", "कन्या", "तुला", "वृश्चिक", "धनु", "मकर", "कुंभ", "मीन")
    private val SIGNS_OR = listOf("ମେଷ", "ବୃଷ", "ମିଥୁନ", "କର୍କଟ", "ସିଂହ", "କନ୍ୟା", "ତୁଳା", "ବିଛା", "ଧନୁ", "ମକର", "କୁମ୍ଭ", "ମୀନ")
    private val SIGNS_BN = listOf("মেষ", "বৃষ", "মিথুন", "কর্কট", "সিংহ", "কন্যা", "তুলা", "বৃশ্চিক", "ধনু", "মকর", "কুম্ভ", "মীন")
    private val SIGNS_KN = listOf("ಮೇಷ", "ವೃಷಭ", "ಮಿಥುನ", "ಕರ್ಕ", "ಸಿಂಹ", "ಕನ್ಯಾ", "ತುಲಾ", "ವೃಶ್ಚಿಕ", "ಧನು", "ಮಕರ", "ಕುಂಭ", "ಮೀನ")
    private val SIGNS_TA = listOf("மேஷம்", "ரிஷபம்", "மிதுனம்", "கடகம்", "சிம்மம்", "கன்னி", "துலாம்", "விருச்சிகம்", "தனுசு", "மகரம்", "கும்பம்", "மீனம்")
    private val SIGNS_TE = listOf("మేషం", "వృషభం", "మిథునం", "కర్కాటకం", "సింహం", "కన్య", "తుల", "వృశ్చికం", "ధనుస్సు", "మకరం", "కుంభం", "మీనం")
    private val SIGNS_MR = listOf("मेष", "वृषभ", "मिथुन", "कर्क", "सिंह", "कन्या", "तूळ", "वृश्चिक", "धनु", "मकर", "कुंभ", "मीन")

    private val PLANETS_HI = mapOf("Sun" to "सूर्य", "Moon" to "चंद्र", "Mars" to "मंगल", "Mercury" to "बुध", "Jupiter" to "गुरु", "Venus" to "शुक्र", "Saturn" to "शनि", "Rahu" to "राहु", "Ketu" to "केतु")
    private val PLANETS_OR = mapOf("Sun" to "ସୂର୍ଯ୍ୟ", "Moon" to "ଚନ୍ଦ୍ର", "Mars" to "ମଙ୍ଗଳ", "Mercury" to "ବୁଧ", "Jupiter" to "ଗୁରୁ", "Venus" to "ଶୁକ୍ର", "Saturn" to "ଶନି", "Rahu" to "ରାହୁ", "Ketu" to "କେତୁ")
    private val PLANETS_BN = mapOf("Sun" to "সূর্য", "Moon" to "চন্দ্র", "Mars" to "মঙ্গল", "Mercury" to "বুধ", "Jupiter" to "বৃহস্পতি", "Venus" to "শুক্র", "Saturn" to "শনি", "Rahu" to "রাহু", "Ketu" to "কেতু")
    private val PLANETS_KN = mapOf("Sun" to "ಸೂರ್ಯ", "Moon" to "ಚಂದ್ರ", "Mars" to "ಮಂಗಳ", "Mercury" to "ಬುಧ", "Jupiter" to "ಗುರು", "Venus" to "ಶುಕ್ರ", "Saturn" to "ಶನಿ", "Rahu" to "ರಾಹು", "Ketu" to "ಕೇತು")
    private val PLANETS_TA = mapOf("Sun" to "சூரியன்", "Moon" to "சந்திரன்", "Mars" to "செவ்வாய்", "Mercury" to "புதன்", "Jupiter" to "குரு", "Venus" to "சுக்கிரன்", "Saturn" to "சனி", "Rahu" to "ராகு", "Ketu" to "கேது")
    private val PLANETS_TE = mapOf("Sun" to "సూర్యుడు", "Moon" to "చంద్రుడు", "Mars" to "కుజుడు", "Mercury" to "బుధుడు", "Jupiter" to "గురువు", "Venus" to "శుక్రుడు", "Saturn" to "శని", "Rahu" to "రాహువు", "Ketu" to "కేతువు")
    private val PLANETS_MR = mapOf("Sun" to "सूर्य", "Moon" to "चंद्र", "Mars" to "मंगळ", "Mercury" to "बुध", "Jupiter" to "गुरू", "Venus" to "शुक्र", "Saturn" to "शनी", "Rahu" to "राहू", "Ketu" to "केतू")

    fun localizeSign(signEn: String, lang: OracleLanguage): String {
        val idx = SIGNS_EN.indexOfFirst { it.equals(signEn, ignoreCase = true) }
        if (idx < 0) return signEn
        return when {
            lang == OracleLanguage.ENGLISH -> signEn
            lang == OracleLanguage.HINDI -> SIGNS_HI[idx]
            lang.isOdiaFamily -> SIGNS_OR[idx]
            lang == OracleLanguage.BENGALI -> SIGNS_BN[idx]
            lang == OracleLanguage.KANNADA -> SIGNS_KN[idx]
            lang == OracleLanguage.TAMIL -> SIGNS_TA[idx]
            lang == OracleLanguage.TELUGU -> SIGNS_TE[idx]
            lang == OracleLanguage.MARATHI -> SIGNS_MR[idx]
            else -> signEn
        }
    }

    fun localizePlanet(planetEn: String, lang: OracleLanguage): String = when {
        lang == OracleLanguage.ENGLISH -> planetEn
        lang == OracleLanguage.HINDI -> PLANETS_HI[planetEn] ?: planetEn
        lang.isOdiaFamily -> PLANETS_OR[planetEn] ?: planetEn
        lang == OracleLanguage.BENGALI -> PLANETS_BN[planetEn] ?: planetEn
        lang == OracleLanguage.KANNADA -> PLANETS_KN[planetEn] ?: planetEn
        lang == OracleLanguage.TAMIL -> PLANETS_TA[planetEn] ?: planetEn
        lang == OracleLanguage.TELUGU -> PLANETS_TE[planetEn] ?: planetEn
        lang == OracleLanguage.MARATHI -> PLANETS_MR[planetEn] ?: planetEn
        else -> planetEn
    }

    fun composerPlaceholder(lang: OracleLanguage): String = when (lang) {
        OracleLanguage.ENGLISH -> "Ask across 4 sciences, family & colleagues..."
        OracleLanguage.HINDI -> "अपनी कुंडली, करियर, परिवार या नाड़ी पूछें..."
        OracleLanguage.ODIA_STANDARD -> "ଜାତକ, କ୍ୟାରିଅର, ପରିବାର କିମ୍ବା ନାଡ଼ୀ ପଚାରନ୍ତୁ..."
        OracleLanguage.ODIA_SAMBALPURI -> "ତୁମର୍ ଜାତକ୍, କାମଧନ୍ଦା, ଘର୍‌ପରିବାର୍ ପଚାର୍..."
        OracleLanguage.ODIA_DESIYA -> "ତମର୍ ଜନ୍ମଫଳ, ବିବାହ, କାମ ବିଷୟରେ ପଚାର..."
        OracleLanguage.ODIA_GANJAMI -> "ଆପଣଙ୍କ ଜାତକ, ଚାକିରି, ଘରକଥା ପଚାରନ୍ତୁ..."
        OracleLanguage.ODIA_BALESHWARI -> "ଆପଣଙ୍କ ଜାତକ, କାମ, ପରିବାର କଥା ପଚାରନ୍ତୁ..."
        OracleLanguage.BENGALI -> "কুণ্ডলী, ক্যারিয়ার, পরিবার বা নাড়ী জিজ্ঞাসা করুন..."
        OracleLanguage.KANNADA -> "ನಿಮ್ಮ ಜಾತಕ, ವೃತ್ತಿ, ಕುಟುಂಬ ಅಥವಾ ನಾಡಿ ಕೇಳಿ..."
        OracleLanguage.TAMIL -> "ஜாதகம், தொழில், குடும்பம், நாடி பற்றி கேளுங்கள்..."
        OracleLanguage.TELUGU -> "జాతకం, ఉద్యోగం, కుటుంబం, నాడి అడగండి..."
        OracleLanguage.MARATHI -> "कुंडली, करिअर, कुटुंब किंवा नाडी विचारा..."
    }

    fun quickPromptsFor(lang: OracleLanguage): List<String> = when (lang) {
        OracleLanguage.ENGLISH -> emptyList() // Caller uses standard English prompt set
        OracleLanguage.HINDI -> listOf("पूरा ज्योतिष फल", "करियर और नौकरी", "विवाह और प्रेम", "परिवार और मित्र", "धन और बचत", "नाड़ी ज्योतिष D150", "सक्रिय दशा व उपाय")
        OracleLanguage.ODIA_STANDARD -> listOf("ସମ୍ପୂର୍ଣ୍ଣ ଜାତକ ଫଳ", "କ୍ୟାରିଅର ଓ ଚାକିରି", "ବିବାହ ଓ ପ୍ରେମ", "ପରିବାର ଓ ବନ୍ଧୁ", "ଧନ ଓ ସଞ୍ଚୟ", "ନାଡ଼ୀ ଜ୍ୟୋତିଷ D150", "ଦଶା ଓ ସରଳ ଉପାୟ")
        OracleLanguage.ODIA_SAMBALPURI -> listOf("ପୁରା ଜାତକ୍ ଫଳ୍", "କାମଧନ୍ଦା ଆଉ ଚାକିରି", "ବିହା ଆଉ ପ୍ରେମ୍", "ଘର୍‌ପରିବାର୍ ଆଉ ସାଙ୍ଗ", "ଟଙ୍କା ଆଉ ସଞ୍ଚୟ୍", "ନାଡ଼ୀ ଜ୍ୟୋତିଷ୍ D150", "ଦଶା ଆଉ ଉପାୟ୍")
        OracleLanguage.ODIA_DESIYA -> listOf("ପୁରା ଜନ୍ମଫଳ", "କାମ ଓ ରୋଜଗାର", "ବିବାହ ଓ ସାଥୀ", "ପରିବାର ଓ ଭାଇଭଉଣୀ", "ଟଙ୍କା-ପଇସା", "ନାଡ଼ୀ ଜ୍ୟୋତିଷ", "ଦଶା ଓ ଉପାୟ")
        OracleLanguage.ODIA_GANJAMI -> listOf("ସମ୍ପୂର୍ଣ୍ଣ ଜାତକ", "ଚାକିରି ଓ ବ୍ୟବସାୟ", "ବିବାହ ଯୋଗ", "ପରିବାର ଶାନ୍ତି", "ଧନ ଓ ଲାଭ", "ନାଡ଼ୀ ଜ୍ୟୋତିଷ", "ଦଶା ଓ ମନ୍ତ୍ର ଉପାୟ")
        OracleLanguage.ODIA_BALESHWARI -> listOf("ସମ୍ପୂର୍ଣ୍ଣ ଜାତକ ଫଳ", "କାମ ଓ ଚାକିରି", "ବିବାହ ଓ ସମ୍ପର୍କ", "ପରିବାର ଓ ବନ୍ଧୁ", "ଧନ ଓ ସଞ୍ଚୟ", "ନାଡ଼ୀ ଜ୍ୟୋତିଷ", "ଦଶା ଓ ଉପାୟ")
        OracleLanguage.BENGALI -> listOf("সম্পূর্ণ কুণ্ডলী ফল", "ক্যারিয়ার ও চাকরি", "বিবাহ ও প্রেম", "পরিবার ও বন্ধু", "ধন ও সঞ্চয়", "নাড়ী জ্যোতিষ D150", "চলতি দশা ও প্রতিকার")
        OracleLanguage.KANNADA -> listOf("ಸಂಪೂರ್ಣ ಜಾತಕ ಫಲ", "ವೃತ್ತಿ ಮತ್ತು ಉದ್ಯೋಗ", "ವಿವಾಹ ಮತ್ತು ಪ್ರೀತಿ", "ಕುಟುಂಬ ಮತ್ತು ಸ್ನೇಹಿತರು", "ಧನ ಮತ್ತು ಉಳಿತಾಯ", "ನಾಡಿ ಜ್ಯೋತಿಷ್ಯ D150", "ಪ್ರಸ್ತುತ ದಶೆ ಮತ್ತು ಪರಿಹಾರ")
        OracleLanguage.TAMIL -> listOf("முழு ஜாதகப் பலன்", "தொழில் & வேலை", "திருமணம் & காதல்", "குடும்பம் & நண்பர்கள்", "செல்வம் & சேமிப்பு", "நாடி ஜோதிடம் D150", "தசை & எளிய பரிகாரம்")
        OracleLanguage.TELUGU -> listOf("పూర్తి జాతక ఫలితం", "ఉద్యోగం & వ్యాపారం", "వివాహం & ప్రేమ", "కుటుంబం & స్నేహితులు", "ధనం & ఆదాయం", "నాడి జ్యోతిష్యం D150", "దశ & పరిహారాలు")
        OracleLanguage.MARATHI -> listOf("संपूर्ण कुंडली फळ", "करिअर व नोकरी", "विवाह व प्रेम", "कुटुंब व मित्र", "धन व बचत", "नाडी ज्योतिष D150", "सध्याची दशा व उपाय")
    }

    /**
     * Maps both English AND native-script user questions into canonical topic keys
     * so offline answers match accurately regardless of script.
     */
    fun detectTopic(question: String): String {
        val q = question.lowercase(java.util.Locale.US)
        return when {
            listOf("palm", "hand", "mount", "heart line", "हस्त", "हथेली", "ହାତ", "হাত", "ಹಸ್ತ", "கை", "చేయి").any { q.contains(it) } -> "palmistry"
            listOf("face", "forehead", "symmetry", "चेहरा", "मुख", "ମୁହଁ", "মুখ", "ಮುಖ", "முகம்", "ముఖం").any { q.contains(it) } -> "face"
            listOf("numerology", "lo shu", "loshu", "moolank", "bhagyank", "अंक", "मूलांक", "भाग्यांक", "ଅଙ୍କ", "ମୂଳାଙ୍କ", "সংখ্যা", "ಸಂಖ್ಯೆ", "எண்", "సంఖ్య").any { q.contains(it) } -> "numerology"
            listOf("nadi", "d150", "bnn", "bhrigu", "kandam", "नाड़ी", "नाडी", "ନାଡ଼ୀ", "ନାଡି", "নাড়ী", "ನಾಡಿ", "நாடி", "నాడి").any { q.contains(it) } -> "nadi"
            listOf("career", "job", "work", "office", "business", "करियर", "नौकरी", "କ୍ୟାରିଅର", "ଚାକିରି", "କାମ", "କାମଧନ୍ଦା", "ରୋଜଗାର", "ক্যারিয়ার", "চাকরি", "ವೃತ್ತಿ", "ಉದ್ಯೋಗ", "தொழில்", "வேலை", "ఉద్యోగం", "వ్యాపారం", "करिअर", "नोकरी").any { q.contains(it) } -> "career"
            listOf("marriage", "marry", "married", "wedding", "love", "spouse", "wife", "husband", "विवाह", "प्रेम", "शादी", "ବିବାହ", "ବିହା", "ପ୍ରେମ", "ପ୍ରେମ୍", "ସାଥୀ", "ସମ୍ପର୍କ", "বিবাহ", "প্রেম", "ವಿವಾಹ", "ಪ್ರೀತಿ", "ಮದುವೆ", "திருமணம்", "காதல்", "వివాహం", "ప్రేమ", "लग्न").any { q.contains(it) } -> "marriage"
            listOf("family", "friend", "colleague", "team", "परिवार", "मित्र", "परिବାର", "ପରିବାର", "ଘର୍", "ସାଙ୍ଗ", "ବନ୍ଧୁ", "ଭାଇଭଉଣୀ", "পরিবার", "বন্ধু", "ಕುಟುಂಬ", "ಸ್ನೇಹಿತ", "குடும்பம்", "நண்பர்", "కుటుంబం", "స్నేహిత", "कुटुंब", "मित्र").any { q.contains(it) } -> "family"
            listOf("wealth", "money", "saving", "finance", "धन", "पैसा", "बचत", "ଧନ", "ଟଙ୍କା", "ସଞ୍ଚୟ", "ଲାଭ", "ধন", "টাকা", "সঞ্চয়", "ಧನ", "ಹಣ", "ಉಳಿತಾಯ", "செல்வம்", "பணம்", "ధనం", "డబ్బు").any { q.contains(it) } -> "wealth"
            listOf("dasha", "remedy", "mantra", "upay", "lal kitab", "दशा", "उपाय", "मंत्र", "ଦଶା", "ଉପାୟ", "ମନ୍ତ୍ର", "দশা", "প্রতিকার", "ದಶೆ", "ಪರಿಹಾರ", "தசை", "பரிகாரம்", "దశ", "పరిహార").any { q.contains(it) } -> "dasha"
            listOf("health", "vitality", "स्वास्थ्य", "ସ୍ୱାସ୍ଥ୍ୟ", "ସ୍ବାସ୍ଥ୍ୟ", "স্বাস্থ্য", "ಆರೋಗ್ಯ", "ஆரோக்கியம்", "ఆరోగ్యం", "आरोग्य").any { q.contains(it) } -> "health"
            else -> "overview"
        }
    }

    /**
     * Builds a warm, 100% offline, deterministic native-script Oracle reading + natural TTS summary
     * for any non-English language or Odia regional dialect.
     */
    fun buildLocalizedReply(
        lang: OracleLanguage,
        question: String,
        profile: BirthProfile?,
        summary: PipelineRunSummary
    ): Pair<String, String> {
        val j = summary.jyotish
        val n = summary.numerology
        val av = j.ashtakavargaReport ?: AshtakavargaEngine.compute(j.planets, j.lagnaSignIndex)
        val nadi = NadiAstrologyEngine.analyze(profile, j)
        val holistic = HolisticAstrologyEngine.analyzeAll(profile, j, n)
        val topic = detectTopic(question)

        val name = profile?.fullName ?: "Friend"
        val firstName = name.substringBefore(' ').ifBlank { name }
        val lagna = localizeSign(j.lagnaSignName, lang)
        val moon = localizeSign(j.moonSign, lang)
        val sun = localizeSign(j.sunSign, lang)
        val maha = localizePlanet(j.currentMahadasha, lang)
        val antar = localizePlanet(j.currentAntardasha, lang)
        val scenarioId = when (topic) {
            "career" -> "career"
            "marriage" -> "marriage"
            "family" -> "friends"
            "wealth" -> "wealth"
            "health" -> "vitality"
            else -> "study"
        }
        val sc = holistic.lifeScenarios.firstOrNull { it.id == scenarioId } ?: holistic.lifeScenarios.first()
        val ruler = localizePlanet(sc.rulerPlanet, lang)
        val powerColor = sc.remedy.luckyColors.firstOrNull().orEmpty()
        val mantra = sc.remedy.mantraSanskrit
        val nadiAmsha = "${nadi.lagnaAmsha.amshaName} (#${nadi.lagnaAmsha.amshaNumber}/150)"

        val display = when (lang) {
            OracleLanguage.ENGLISH -> ""
            OracleLanguage.HINDI -> buildString {
                appendLine("🙏 नमस्ते $firstName! आपकी कुंडली के अनुसार (${lang.nativeName})")
                appendLine("• लग्न: $lagna • चंद्र राशि: $moon • सूर्य राशि: $sun")
                appendLine("• सक्रिय दशा: $maha – $antar • मूलांक ${n.moolank} / भाग्यांक ${n.bhagyank}")
                appendLine("• सर्वाष्टकवर्ग: ${av.grandTotal} बिंदु • नाड़ी: ${nadi.birthNadiGroup} • D150: $nadiAmsha")
                appendLine()
                appendLine(when (topic) {
                    "palmistry" -> "हस्तरेखा (सामुद्रिक): ${summary.palmistry.handElement} हाथ, प्रमुख पर्वत ${summary.palmistry.dominantMount} और रेखा घनत्व ${(summary.palmistry.ridgeDensity * 100).toInt()}%। ${summary.palmistry.lines.firstOrNull()?.interpretation.orEmpty()}"
                    "face" -> "मुख सामुद्रिक: ${summary.faceReading.faceArchetype} • संतुलन ${String.format(java.util.Locale.US, "%.1f", summary.faceReading.symmetryScore)}% • प्रमुख भाग: ${summary.faceReading.dominantThird}।"
                    "numerology" -> "अंक ज्योतिष (लो शू): मूलांक ${n.moolank} (${n.moolankRuler}) • भाग्यांक ${n.bhagyank} (${n.bhagyankRuler}) • चाल्डियन नाम ${n.chaldeanTotal} → ${n.chaldeanSingle} • व्यक्तिगत वर्ष ${n.personalYear}।"
                    "career" -> "करियर व कार्य संकेत (${sc.score}/100): $ruler ग्रह आपके कर्म भाव को शक्ति देता है। धैर्य और साफ लक्ष्य से आगे बढ़ें।"
                    "marriage" -> "विवाह व प्रेम संकेत (${sc.score}/100): शांत संवाद और आपसी सम्मान आपके रिश्ते को मजबूत बनाते हैं। D9 और नाड़ी दोष जाँच भी देखें।"
                    "family" -> "परिवार व मित्र संकेत (${sc.score}/100): अपनों को समय देने और नम्र वाणी से घर में सुख-शांति बढ़ती है।"
                    "wealth" -> "धन व बचत संकेत (${sc.score}/100): नियमित बचत और अपनी मुख्य कला पर मेहनत से स्थिर समृद्धि मिलती है।"
                    "health" -> "स्वास्थ्य व ऊर्जा (आयुर्दाय ${sc.score}/100): अच्छी नींद, पानी, हल्का व्यायाम और शांत साँस आपकी ऊर्जा बढ़ाते हैं। (चिकित्सा निदान नहीं।)"
                    "nadi" -> "नाड़ी ज्योतिष (देव केरलम): आपका लग्न D150 $nadiAmsha है। भृगु नंदी नाड़ी व 16 कांडम के लिए 'Explore → Nadi Studio' खोलें।"
                    "dasha" -> "सक्रिय दशा: अभी $maha – $antar का समय है। छोटे-छोटे नियम बनाकर रोज़ आगे बढ़ना शुभ रहेगा।"
                    else -> "मुख्य सारांश: $lagna लग्न और $moon चंद्र राशि आपको संतुलित बुद्धि और सहनशक्ति देते हैं।"
                })
                appendLine()
                appendLine("सरल उपाय (${ruler}):")
                appendLine("• मंत्र: $mantra")
                appendLine("• शुभ रंग: $powerColor • मुख्य दिशा: ${holistic.powerDirection}")
                append("• दैनिक अभ्यास: ${sc.remedy.dailyKindHabit}")
            }

            OracleLanguage.ODIA_STANDARD -> buildOdiaReply(
                greeting = "🙏 ନମସ୍କାର $firstName! ଆପଣଙ୍କ ଜାତକ ଅନୁଯାୟୀ (କଟକୀୟା / ମାନକ ଓଡ଼ିଆ)",
                labelLine = "• ଲଗ୍ନ: $lagna • ଚନ୍ଦ୍ର ରାଶି: $moon • ସୂର୍ଯ୍ୟ: $sun\n• ଦଶା: $maha – $antar • ମୂଳାଙ୍କ ${n.moolank} / ଭାଗ୍ୟାଙ୍କ ${n.bhagyank}\n• ଅଷ୍ଟକବର୍ଗ: ${av.grandTotal} ବିନ୍ଦୁ • ନାଡ଼ୀ: ${nadi.birthNadiGroup} • D150: $nadiAmsha",
                body = when (topic) {
                    "career" -> "କ୍ୟାରିଅର ଓ ଚାକିରି (${sc.score}/100): $ruler ଆପଣଙ୍କ କର୍ମଭାବକୁ ଶକ୍ତି ଦେଉଛନ୍ତି। ସ୍ପଷ୍ଟ ଯୋଜନା ଓ ପରିଶ୍ରମରେ ଭଲ ଉନ୍ନତି ମିଳିବ।"
                    "marriage" -> "ବିବାହ ଓ ପ୍ରେମ (${sc.score}/100): ପରସ୍ପର ପ୍ରତି ବିଶ୍ୱାସ ଓ ଶାନ୍ତ କଥାବାର୍ତ୍ତାରେ ସମ୍ପର୍କ ମଧୁର ରହିବ। D9 ଓ ନାଡ଼ୀ ଦୋଷ ମଧ୍ୟ ଦେଖନ୍ତୁ।"
                    "family" -> "ପରିବାର ଓ ବନ୍ଧୁ (${sc.score}/100): ପରିବାର ସହ ସମୟ ବିତାଇଲେ ଘରେ ଶାନ୍ତି ଓ ଖୁସି ବଢ଼ିବ।"
                    "wealth" -> "ଧନ ଓ ସଞ୍ଚୟ (${sc.score}/100): ନିୟମିତ ସଞ୍ଚୟ ଓ ନିଜ ଦକ୍ଷତା ଉପରେ ଧ୍ୟାନ ଦେଲେ ଆର୍ଥିକ ସ୍ଥିତି ଦୃଢ଼ ହେବ।"
                    "health" -> "ସ୍ୱାସ୍ଥ୍ୟ ଓ ଶକ୍ତି (${sc.score}/100): ଭଲ ନିଦ, ପର୍ଯ୍ୟାପ୍ତ ପାଣି ଓ ଚାଲିବା ଅଭ୍ୟାସ ଆପଣଙ୍କୁ ସତେଜ ରଖିବ।"
                    "nadi" -> "ନାଡ଼ୀ ଜ୍ୟୋତିଷ (D150): ଆପଣଙ୍କ ଲଗ୍ନ ନାଡ଼ୀ ଅଂଶ $nadiAmsha ଅଟେ। ୧୬ କାଣ୍ଡମ ଓ ଭୃଗୁ ନନ୍ଦୀ ନାଡ଼ୀ ପାଇଁ 'Explore → Nadi Studio' ଖୋଲନ୍ତୁ।"
                    "dasha" -> "ଚାଲିଥିବା ଦଶା: ବର୍ତ୍ତମାନ $maha – $antar ଚାଲିଛି। ଧୈର୍ଯ୍ୟ ରଖି କାମ କଲେ ଶୁଭ ଫଳ ମିଳିବ।"
                    else -> "ସାରାଂଶ: $lagna ଲଗ୍ନ ଓ $moon ଚନ୍ଦ୍ର ଆପଣଙ୍କୁ ସୁନ୍ଦର ବୁଦ୍ଧି ଓ ଆତ୍ମବିଶ୍ୱାସ ଦେଉଛନ୍ତି।"
                },
                remedyHeader = "ସରଳ ଉପାୟ ($ruler):",
                mantra = mantra,
                powerColor = powerColor,
                powerDir = holistic.powerDirection,
                habit = sc.remedy.dailyKindHabit
            )

            OracleLanguage.ODIA_SAMBALPURI -> buildOdiaReply(
                greeting = "🙏 ଜୁହାର୍ $firstName! ତୁମର୍ ଜାତକ୍ ହିସାବେ (ସମ୍ବଲପୁରୀ / କୋସଲି)",
                labelLine = "• ଲଗ୍ନ: $lagna • ଚନ୍ଦ୍ର: $moon • ସୂର୍ଯ୍ୟ: $sun\n• ଦଶା: $maha – $antar • ମୂଳାଙ୍କ ${n.moolank} / ଭାଗ୍ୟାଙ୍କ ${n.bhagyank}\n• ଅଷ୍ଟକବର୍ଗ: ${av.grandTotal} ବିନ୍ଦୁ • ନାଡ଼ୀ: ${nadi.birthNadiGroup} • D150: $nadiAmsha",
                body = when (topic) {
                    "career" -> "କାମଧନ୍ଦା ଆଉ ଚାକିରି (${sc.score}/100): $ruler ତୁମର୍ କାମଭାବ୍‌କେ ବଲ୍ ଦେଉଛନ୍। ଠିକ୍ ଯୋଜନା କରି କାମ କଲେ ବଢ଼ିଆ ଉନ୍ନତି ହେବା।"
                    "marriage" -> "ବିହା ଆଉ ପ୍ରେମ୍ (${sc.score}/100): ମନ୍‌ଖୋଲି କଥାବାର୍ତା ଆଉ ବିଶ୍ୱାସ୍‌ନୁ ଘର୍‌ସଂସାର୍ ଭଲ୍ ରହେବା। D9 ଆଉ ନାଡ଼ୀ ମିଲାନ୍ ଭି ଦେଖ।"
                    "family" -> "ଘର୍‌ପରିବାର୍ ଆଉ ସାଙ୍ଗ (${sc.score}/100): ନିଜର୍ ଲୋକ୍‌କୁ ସମିଆ ଦେଲେ ଘରେ ଖୁସି ଆଉ ଶାନ୍ତି ବଢ଼୍‌ବା।"
                    "wealth" -> "ଟଙ୍କା ଆଉ ସଞ୍ଚୟ୍ (${sc.score}/100): ଟିକେ ଟିକେ ସଞ୍ଚୟ୍ ଆଉ ଭଲ୍ କାମେ ଲାଗି ରହେଲେ ଧନ୍‌ସମ୍ପତ୍ତି ବଢ଼୍‌ବା।"
                    "health" -> "ଦେହ ଆଉ ବଲ୍ (${sc.score}/100): ଠିକ୍ ନିଦ୍, ପାଏନ୍ ଆଉ ସକାଲ୍‌ର ବୁଲାବୁଲିନୁ ଦେହ୍ ଭଲ୍ ରହେବା।"
                    "nadi" -> "ନାଡ଼ୀ ଜ୍ୟୋତିଷ୍ (D150): ତୁମର୍ ଲଗ୍ନ ନାଡ଼ୀ ଅଂଶ $nadiAmsha ଆଏ। ପୁରା ୧୬ କାଣ୍ଡମ୍ ଦେଖ୍‌ବାର୍ ଲାଗି 'Explore → Nadi Studio' ଖୋଲ୍।"
                    "dasha" -> "ଚଲ୍‌ଥିବାର୍ ଦଶା: ଇହାଦେ $maha – $antar ଚାଲିଛେ। ଧୈର୍ଯ୍ୟ ଧରି କାମ କର୍, ଭଲ୍ ଫଲ୍ ମିଲ୍‌ବା।"
                    else -> "ମୂଲ୍ କଥା: $lagna ଲଗ୍ନ ଆଉ $moon ଚନ୍ଦ୍ର ତୁମ୍‌କୁ ବଢ଼ିଆ ବୁଦ୍ଧି ଆଉ ସାହସ୍ ଦେଉଛନ୍।"
                },
                remedyHeader = "ସହଜ୍ ଉପାୟ୍ ($ruler):",
                mantra = mantra,
                powerColor = powerColor,
                powerDir = holistic.powerDirection,
                habit = sc.remedy.dailyKindHabit
            )

            OracleLanguage.ODIA_DESIYA -> buildOdiaReply(
                greeting = "🙏 ଜୁହାର୍ $firstName! ତମର୍ ଜନ୍ମଫଳ ହିସାବେ (ଦେଶିଆ / କୋରାପୁଟିଆ)",
                labelLine = "• ଲଗ୍ନ: $lagna • ଚନ୍ଦ୍ର: $moon • ସୂର୍ଯ୍ୟ: $sun\n• ଦଶା: $maha – $antar • ମୂଳାଙ୍କ ${n.moolank} / ଭାଗ୍ୟାଙ୍କ ${n.bhagyank}\n• ଅଷ୍ଟକବର୍ଗ: ${av.grandTotal} • ନାଡ଼ୀ: ${nadi.birthNadiGroup} • D150: $nadiAmsha",
                body = when (topic) {
                    "career" -> "କାମ ଆଉ ରୋଜଗାର (${sc.score}/100): $ruler ତମର୍ କାମର ସାହା ଅଛି। ସତ୍ୟ ଆଉ ମେହନତ କଲେ ଭଲ ଫଳ ମିଳ୍‌ବା।"
                    "marriage" -> "ବିବାହ ଆଉ ସାଥୀ (${sc.score}/100): ମିଶିମିଶି ଚାଲିଲେ ଆଉ ଭଲ କଥା କଲେ ସମ୍ପର୍କ ଖୁବ୍ ସୁନ୍ଦର ରହିବା।"
                    "family" -> "ପରିବାର ଆଉ ଭାଇଭଉଣୀ (${sc.score}/100): ଘରେ ବଡ଼ମାନଙ୍କୁ ମାନି ଚଳିଲେ ଆଉ ମିଶିକି ରହିଲେ ଶାନ୍ତି ମିଳ୍‌ବା।"
                    "wealth" -> "ଟଙ୍କା-ପଇସା (${sc.score}/100): କମ୍ ଖର୍ଚ୍ଚ କରି ସଞ୍ଚୟ କଲେ ଆଗକୁ ଭଲ ହବ।"
                    "health" -> "ଦେହ-ପାଣି (${sc.score}/100): ସଫା ପାଣି, ଭଲ ଖାଦ୍ୟ ଆଉ ଟିକେ ବିଶ୍ରାମ ନେଲେ ଦେହ ଭଲ ରହିବା।"
                    "nadi" -> "ନାଡ଼ୀ ଜ୍ୟୋତିଷ: ତମର୍ ଲଗ୍ନ D150 $nadiAmsha ଆଛେ। 'Explore → Nadi Studio' ଖୋଲି ସବୁ ଦେଖ।"
                    else -> "ମୂଳ କଥା: $lagna ଲଗ୍ନ ଆଉ $moon ଚନ୍ଦ୍ର ତମ୍‌କୁ ଶାନ୍ତ ମନ ଆଉ ଭଲ ବୁଦ୍ଧି ଦେଉଛନ୍।"
                },
                remedyHeader = "ସହଜ ଉପାୟ ($ruler):",
                mantra = mantra,
                powerColor = powerColor,
                powerDir = holistic.powerDirection,
                habit = sc.remedy.dailyKindHabit
            )

            OracleLanguage.ODIA_GANJAMI -> buildOdiaReply(
                greeting = "🙏 ନମସ୍କାର $firstName! ଆପଣଙ୍କ ଜାତକ କଥା (ଗଞ୍ଜାମୀ / ବ୍ରହ୍ମପୁରୀ)",
                labelLine = "• ଲଗ୍ନ: $lagna • ଚନ୍ଦ୍ର: $moon • ସୂର୍ଯ୍ୟ: $sun\n• ଦଶା: $maha – $antar • ମୂଳାଙ୍କ ${n.moolank} / ଭାଗ୍ୟାଙ୍କ ${n.bhagyank}\n• ଅଷ୍ଟକବର୍ଗ: ${av.grandTotal} • ନାଡ଼ୀ: ${nadi.birthNadiGroup} • D150: $nadiAmsha",
                body = when (topic) {
                    "career" -> "ଚାକିରି ଓ ବ୍ୟବସାୟ (${sc.score}/100): $ruler ଆପଣଙ୍କ କର୍ମସ୍ଥାନକୁ ବହୁତ ଭଲ ବଳ ଦେଉଛନ୍ତି। କାମରେ ସ୍ଥିରତା ରଖିଲେ ବଢ଼ିଆ ଉନ୍ନତି ହବ।"
                    "marriage" -> "ବିବାହ ଓ ସାଂସାରିକ ସୁଖ (${sc.score}/100): ଶାନ୍ତ ଭାବ ଓ ଭଲ ବୁଝାମଣାରେ ଘରସଂସାର ବହୁତ ଆନନ୍ଦରେ ଚାଲିବ।"
                    "family" -> "ପରିବାର ଶାନ୍ତି (${sc.score}/100): ଆପଣଙ୍କ ପରିବାର ଓ ବନ୍ଧୁମାନଙ୍କ ସାହାଯ୍ୟରେ ମନ ଖୁସି ରହିବ।"
                    "wealth" -> "ଧନ ଓ ଲାଭ (${sc.score}/100): ଭାବିଚିନ୍ତି ଖର୍ଚ୍ଚ ଓ ସଞ୍ଚୟ କଲେ ଆଗକୁ ଭଲ ଲାଭ ହବ।"
                    "nadi" -> "ନାଡ଼ୀ ଜ୍ୟୋତିଷ (D150): ଆପଣଙ୍କ ଲଗ୍ନ ଅଂଶ $nadiAmsha। ସବୁ ୧୬ କାଣ୍ଡମ 'Explore → Nadi Studio' ରେ ଅଛି।"
                    else -> "ମୂଳ ସାରାଂଶ: $lagna ଲଗ୍ନ ଓ $moon ଚନ୍ଦ୍ର ଆପଣଙ୍କ ଜୀବନରେ ବଢ଼ିଆ ସନ୍ତୁଳନ ଦେଉଛନ୍ତି।"
                },
                remedyHeader = "ସରଳ ଉପାୟ ($ruler):",
                mantra = mantra,
                powerColor = powerColor,
                powerDir = holistic.powerDirection,
                habit = sc.remedy.dailyKindHabit
            )

            OracleLanguage.ODIA_BALESHWARI -> buildOdiaReply(
                greeting = "🙏 ନମସ୍କାର $firstName! ଆପଣଙ୍କ ଜାତକ ହିସାବ (ବାଲେଶ୍ୱରୀ / ଉତ୍ତର ଓଡ଼ିଆ)",
                labelLine = "• ଲଗ୍ନ: $lagna • ଚନ୍ଦ୍ର: $moon • ସୂର୍ଯ୍ୟ: $sun\n• ଦଶା: $maha – $antar • ମୂଳାଙ୍କ ${n.moolank} / ଭାଗ୍ୟାଙ୍କ ${n.bhagyank}\n• ଅଷ୍ଟକବର୍ଗ: ${av.grandTotal} • ନାଡ଼ୀ: ${nadi.birthNadiGroup} • D150: $nadiAmsha",
                body = when (topic) {
                    "career" -> "କାମ ଓ ଚାକିରି (${sc.score}/100): $ruler ଆପଣଙ୍କ କର୍ମଭାବକୁ ଶକ୍ତି ଦେଉଛନ୍ତି। ଧୈର୍ଯ୍ୟ ଓ ଠିକ୍ ସମୟରେ କାମ ସାରିଲେ ଉନ୍ନତି ହବ।"
                    "marriage" -> "ବିବାହ ଓ ସମ୍ପର୍କ (${sc.score}/100): ଭଲ କଥାବାର୍ତ୍ତା ଓ ପରସ୍ପର ପ୍ରତି ଯତ୍ନରେ ସମ୍ପର୍କ ଦୃଢ଼ ହବ।"
                    "family" -> "ପରିବାର ଓ ବନ୍ଧୁ (${sc.score}/100): ନିଜ ପରିବାର ଓ ସାଙ୍ଗମାନଙ୍କ ସହ ସୁସମ୍ପର୍କ ବଜାୟ ରଖିଲେ ଶାନ୍ତି ମିଳିବ।"
                    "wealth" -> "ଧନ ଓ ସଞ୍ଚୟ (${sc.score}/100): ନିୟମିତ ସଞ୍ଚୟ କଲେ ଆର୍ଥିକ ଉନ୍ନତି ନିଶ୍ଚିତ ହବ।"
                    "nadi" -> "ନାଡ଼ୀ ଜ୍ୟୋତିଷ (D150): ଆପଣଙ୍କ ଲଗ୍ନ ଅଂଶ $nadiAmsha ଅଟେ। 'Explore → Nadi Studio' ରେ ସବୁ ବିସ୍ତୃତ ଅଛି।"
                    else -> "ମୂଳ କଥା: $lagna ଲଗ୍ନ ଓ $moon ଚନ୍ଦ୍ର ଆପଣଙ୍କୁ ଶାନ୍ତ ମନ ଓ ଭଲ ଚିନ୍ତାଶକ୍ତି ଦେଉଛନ୍ତି।"
                },
                remedyHeader = "ସହଜ ଉପାୟ ($ruler):",
                mantra = mantra,
                powerColor = powerColor,
                powerDir = holistic.powerDirection,
                habit = sc.remedy.dailyKindHabit
            )

            OracleLanguage.BENGALI -> buildString {
                appendLine("🙏 নমস্কার $firstName! আপনার জন্মকুণ্ডলী অনুযায়ী (বাংলা)")
                appendLine("• লগ্ন: $lagna • চন্দ্র রাশি: $moon • সূর্য: $sun")
                appendLine("• চলতি দশা: $maha – $antar • মূলাঙ্ক ${n.moolank} / ভাগ্যাঙ্ক ${n.bhagyank}")
                appendLine("• সর্বাষ্টকবর্গ: ${av.grandTotal} বিন্দু • নাড়ী: ${nadi.birthNadiGroup} • D150: $nadiAmsha")
                appendLine()
                appendLine(when (topic) {
                    "career" -> "ক্যারিয়ার ও চাকরি (${sc.score}/100): $ruler গ্রহ আপনার কর্মভাবে শক্তি দিচ্ছে। ধৈর্য ও স্পষ্ট পরিকল্পনায় উন্নতি আসবে।"
                    "marriage" -> "বিবাহ ও প্রেম (${sc.score}/100): শান্ত কথাবার্তা ও পারস্পরিক শ্রদ্ধা সম্পর্ককে সুন্দর রাখবে। D9 ও নাড়ী দোষও দেখে নিন।"
                    "family" -> "পরিবার ও বন্ধু (${sc.score}/100): প্রিয়জনদের সময় দিলে মনে শান্তি ও আনন্দ বাড়বে।"
                    "wealth" -> "ধন ও সঞ্চয় (${sc.score}/100): নিয়মিত সঞ্চয় এবং নিজ দক্ষতায় মন দিলে আর্থিক স্থিতি মজবুত হবে।"
                    "health" -> "স্বাস্থ্য ও শক্তি (${sc.score}/100): পর্যাপ্ত ঘুম, জল ও হালকা হাঁটাচলা আপনার শক্তি ধরে রাখবে। (চিকিৎসা পরামর্শ নয়।)"
                    "nadi" -> "নাড়ী জ্যোতিষ (D150): আপনার লগ্ন নাড়ী অংশ $nadiAmsha। ১৬ কাণ্ডম ও ভৃগু নন্দী নাড়ী দেখতে 'Explore → Nadi Studio' খুলুন।"
                    else -> "মূল সারাংশ: $lagna লগ্ন ও $moon চন্দ্র আপনাকে স্থির বুদ্ধি ও সহনশীলতা দিচ্ছে।"
                })
                appendLine()
                appendLine("সহজ প্রতিকার ($ruler):")
                appendLine("• মন্ত্র: $mantra")
                appendLine("• শুভ রং: $powerColor • শুভ দিক: ${holistic.powerDirection}")
                append("• প্রতিদিনের অভ্যাস: ${sc.remedy.dailyKindHabit}")
            }

            OracleLanguage.KANNADA -> buildString {
                appendLine("🙏 ನಮಸ್ಕಾರ $firstName! ನಿಮ್ಮ ಜಾತಕದ ಪ್ರಕಾರ (ಕನ್ನಡ)")
                appendLine("• ಲಗ್ನ: $lagna • ಚಂದ್ರ ರಾಶಿ: $moon • ಸೂರ್ಯ: $sun")
                appendLine("• ಪ್ರಸ್ತುತ ದಶೆ: $maha – $antar • ಮೂಲಾಂಕ ${n.moolank} / ಭಾಗ್ಯಾಂಕ ${n.bhagyank}")
                appendLine("• ಸರ್ವಾಷ್ಟಕವರ್ಗ: ${av.grandTotal} ಬಿಂದು • ನಾಡಿ: ${nadi.birthNadiGroup} • D150: $nadiAmsha")
                appendLine()
                appendLine(when (topic) {
                    "career" -> "ವೃತ್ತಿ ಮತ್ತು ಉದ್ಯೋಗ (${sc.score}/100): $ruler ಗ್ರಹ ನಿಮ್ಮ ಕರ್ಮ ಭಾವಕ್ಕೆ ಬಲ ನೀಡುತ್ತಿದೆ. ಸ್ಪಷ್ಟ ಗುರಿ ಮತ್ತು ಶ್ರಮದಿಂದ ಉತ್ತಮ ಪ್ರಗತಿ ಸಿಗಲಿದೆ."
                    "marriage" -> "ವಿವಾಹ ಮತ್ತು ಪ್ರೀತಿ (${sc.score}/100): ಪ್ರೀತಿಯ ಮಾತು ಮತ್ತು ಪರಸ್ಪರ ಗೌರವ ಸಂಬಂಧವನ್ನು ಗಟ್ಟಿಯಾಗಿಸುತ್ತದೆ. D9 ಮತ್ತು ನಾಡಿ ದೋಷ ಪರೀಕ್ಷಿಸಿ."
                    "family" -> "ಕುಟುಂಬ ಮತ್ತು ಸ್ನೇಹಿತರು (${sc.score}/100): ಮನೆಯವರಿಗೆ ಸಮಯ ನೀಡಿದರೆ ಶಾಂತಿ ಮತ್ತು ಸಂತೋಷ ಹೆಚ್ಚುತ್ತದೆ."
                    "wealth" -> "ಧನ ಮತ್ತು ಉಳಿತಾಯ (${sc.score}/100): ನಿಯಮಿತ ಉಳಿತಾಯ ಮತ್ತು ಕೌಶಲ್ಯದ ಬೆಳವಣಿಗೆಯಿಂದ ಸ್ಥಿರ ಸಂಪತ್ತು ದೊರೆಯಲಿದೆ."
                    "health" -> "ಆರೋಗ್ಯ ಮತ್ತು ಚೈತನ್ಯ (${sc.score}/100): ಒಳ್ಳೆಯ ನಿದ್ದೆ, ನೀರು ಮತ್ತು ದಿನನಿತ್ಯದ ನಡಿಗೆ ಶಕ್ತಿಯನ್ನು ಹೆಚ್ಚಿಸುತ್ತದೆ. (ವೈದ್ಯಕೀಯ ರೋಗನಿರ್ಣಯವಲ್ಲ.)"
                    "nadi" -> "ನಾಡಿ ಜ್ಯೋತಿಷ್ಯ (D150): ನಿಮ್ಮ ಲಗ್ನ ನಾಡಿ ಅಂಶ $nadiAmsha. 16 ಕಾಂಡಗಳು ಮತ್ತು ಭೃಗು ನಂದಿ ನಾಡಿಗೆ 'Explore → Nadi Studio' ತೆರೆಯಿರಿ."
                    else -> "ಮುಖ್ಯ ಸಾರಾಂಶ: $lagna ಲಗ್ನ ಮತ್ತು $moon ಚಂದ್ರ ನಿಮಗೆ ಉತ್ತಮ ಬುದ್ಧಿ ಮತ್ತು ಧೈರ್ಯ ನೀಡುತ್ತವೆ."
                })
                appendLine()
                appendLine("ಸರಳ ಪರಿಹಾರ ($ruler):")
                appendLine("• ಮಂತ್ರ: $mantra")
                appendLine("• ಶುಭ ಬಣ್ಣ: $powerColor • ಶುಭ ದಿಕ್ಕು: ${holistic.powerDirection}")
                append("• ದಿನನಿತ್ಯದ ಅಭ್ಯಾಸ: ${sc.remedy.dailyKindHabit}")
            }

            OracleLanguage.TAMIL -> buildString {
                appendLine("🙏 வணக்கம் $firstName! உங்கள் ஜாதகத்தின்படி (தமிழ்)")
                appendLine("• லக்னம்: $lagna • சந்திரன்: $moon • சூரியன்: $sun")
                appendLine("• தசை: $maha – $antar • எண்: ${n.moolank}/${n.bhagyank} • SAV: ${av.grandTotal}")
                appendLine("• நாடி: ${nadi.birthNadiGroup} • D150: $nadiAmsha")
                appendLine()
                appendLine(when (topic) {
                    "palmistry" -> "கைரேகை: ${summary.palmistry.handElement} கை, முதன்மை மேடு ${summary.palmistry.dominantMount}."
                    "face" -> "முக அமைப்பு: ${summary.faceReading.faceArchetype} • சமநிலை ${String.format(java.util.Locale.US, "%.1f", summary.faceReading.symmetryScore)}%."
                    "numerology" -> "எண் கணிதம்: மூலாங்கம் ${n.moolank} / பாக்யாங்கம் ${n.bhagyank} • தனிப்பட்ட ஆண்டு ${n.personalYear}."
                    "career" -> "தொழில் வழிகாட்டுதல் (${sc.score}/100): $ruler கிரகம் பணியில் முன்னேற்றம் தரும். தெளிவான திட்டத்துடன் செயல்படுங்கள்."
                    "marriage" -> "திருமணம் & அன்பு (${sc.score}/100): அமைதியான உரையாடல் மற்றும் மரியாதை உறவை வலுப்படுத்தும். D9 & நாடி பொருத்தம் பார்க்கவும்."
                    "wealth" -> "செல்வம் & சேமிப்பு (${sc.score}/100): தொடர்ச்சியான சேமிப்பு நிலையான வளர்ச்சியைத் தரும்."
                    "family" -> "குடும்பம் & நட்பு (${sc.score}/100): அன்பான பேச்சும் நேர ஒதுக்கலும் அமைதியை அதிகரிக்கும்."
                    "health" -> "ஆரோக்கியம் (${sc.score}/100): நல்ல தூக்கம், நீர், நடைப்பயிற்சி ஆற்றலை மேம்படுத்தும். (மருத்துவ ஆலோசனை அல்ல.)"
                    "nadi" -> "நாடி ஜோதிடம்: உங்கள் லக்ன D150 $nadiAmsha. முழு 16 காண்டங்களுக்கு 'Explore → Nadi Studio' திறக்கவும்."
                    else -> "முக்கிய சுருக்கம் (${sc.score}/100): $ruler கிரகம் வலுவாக உள்ளது. பொறுமை மற்றும் தெளிவான முயற்சியால் நல்ல முன்னேற்றம் கிடைக்கும்."
                })
                appendLine("• மந்திரம்: $mantra")
                append("• அதிர்ஷ்ட நிறம்: $powerColor • திசை: ${holistic.powerDirection}")
            }

            OracleLanguage.TELUGU -> buildString {
                appendLine("🙏 నమస్కారం $firstName! మీ జాతకం ప్రకారం (తెలుగు)")
                appendLine("• లగ్నం: $lagna • చంద్ర రాశి: $moon • సూర్యుడు: $sun")
                appendLine("• దశ: $maha – $antar • సంఖ్య: ${n.moolank}/${n.bhagyank} • SAV: ${av.grandTotal}")
                appendLine("• నాడి: ${nadi.birthNadiGroup} • D150: $nadiAmsha")
                appendLine()
                appendLine(when (topic) {
                    "palmistry" -> "హస్తసాముద్రికం: ${summary.palmistry.handElement} హస్తం, ప్రధాన పర్వతం ${summary.palmistry.dominantMount}."
                    "face" -> "ముఖ సాముద్రికం: ${summary.faceReading.faceArchetype} • సమతుల్యత ${String.format(java.util.Locale.US, "%.1f", summary.faceReading.symmetryScore)}%."
                    "numerology" -> "సంఖ్యాశాస్త్రం: మూలాంక్ ${n.moolank} / భాగ్యాంక్ ${n.bhagyank} • వ్యక్తిగత సంవత్సరం ${n.personalYear}."
                    "career" -> "ఉద్యోగం & వ్యాపారం (${sc.score}/100): $ruler గ్రహం మీ కర్మ భావానికి బలం ఇస్తుంది. స్పష్టమైన లక్ష్యంతో ముందుకు సాగండి."
                    "marriage" -> "వివాహం & ప్రేమ (${sc.score}/100): ప్రశాంతమైన సంభాషణ, గౌరవం సంబంధాన్ని బలపరుస్తాయి. D9 & నాడి దోషం చూడండి."
                    "wealth" -> "ధనం & పొదుపు (${sc.score}/100): నిరంతర పొదుపు స్థిరమైన ఆర్థిక వృద్ధిని ఇస్తుంది."
                    "family" -> "కుటుంబం & స్నేహం (${sc.score}/100): ఆత్మీయులతో సమయం గడపడం శాంతిని పెంచుతుంది."
                    "health" -> "ఆరోగ్యం (${sc.score}/100): మంచి నిద్ర, నీరు, నడక శక్తిని ఇస్తాయి. (వైద్య సలహా కాదు.)"
                    "nadi" -> "నాడి జ్యోతిష్యం: మీ లగ్న D150 $nadiAmsha. 16 కాండాల కోసం 'Explore → Nadi Studio' తెరవండి."
                    else -> "మార్గదర్శకం (${sc.score}/100): $ruler గ్రహం మీకు అనుకూలంగా ఉంది. సహనం మరియు స్పష్టమైన ప్రణాళికతో మంచి ఫలితాలు వస్తాయి."
                })
                appendLine("• మంత్రం: $mantra")
                append("• శుభ రంగు: $powerColor • దిశ: ${holistic.powerDirection}")
            }

            OracleLanguage.MARATHI -> buildString {
                appendLine("🙏 नमस्कार $firstName! आपल्या जन्मकुंडलीनुसार (मराठी)")
                appendLine("• लग्न: $lagna • चंद्र रास: $moon • सूर्य: $sun")
                appendLine("• दशा: $maha – $antar • मूलांक ${n.moolank} / भाग्यांक ${n.bhagyank} • SAV: ${av.grandTotal}")
                appendLine("• नाडी: ${nadi.birthNadiGroup} • D150: $nadiAmsha")
                appendLine()
                appendLine(when (topic) {
                    "palmistry" -> "हस्तसामुद्रिक: ${summary.palmistry.handElement} हात, मुख्य पर्वत ${summary.palmistry.dominantMount}."
                    "face" -> "मुखसामुद्रिक: ${summary.faceReading.faceArchetype} • समतोल ${String.format(java.util.Locale.US, "%.1f", summary.faceReading.symmetryScore)}%."
                    "numerology" -> "अंकशास्त्र: मूलांक ${n.moolank} / भाग्यांक ${n.bhagyank} • वैयक्तिक वर्ष ${n.personalYear}."
                    "career" -> "करिअर व नोकरी (${sc.score}/100): $ruler ग्रह कर्मस्थानास बळ देतो. स्पष्ट ध्येयाने प्रगती होईल."
                    "marriage" -> "विवाह व प्रेम (${sc.score}/100): शांत संवाद व आदर नाते दृढ करतात. D9 आणि नाडी दोष पहा."
                    "wealth" -> "धन व बचत (${sc.score}/100): नियमित बचतीने आर्थिक स्थैर्य वाढेल."
                    "family" -> "कुटुंब व मित्र (${sc.score}/100): आपुलकीच्या वेळेने घरात शांतता राहील."
                    "health" -> "आरोग्य (${sc.score}/100): शांत झोप, पाणी आणि चालणे ऊर्जा वाढवते. (वैद्यकीय सल्ला नाही.)"
                    "nadi" -> "नाडी ज्योतिष: आपले लग्न D150 $nadiAmsha आहे. 16 कांडमासाठी 'Explore → Nadi Studio' उघडा."
                    else -> "मार्गदर्शन (${sc.score}/100): $ruler ग्रह आपल्याला पाठबळ देतो. संयम आणि सातत्याने चांगली प्रगती होईल."
                })
                appendLine("• मंत्र: $mantra")
                append("• शुभ रंग: $powerColor • दिशा: ${holistic.powerDirection}")
            }
        }.trim()

        val pro = ParasharaProEngine.analyze(profile, j)
        val lal = LalKitabEngine.analyze(profile, j)
        val topPast = pro.pastChapters.lastOrNull()
        val topFuture = pro.futureChapters.firstOrNull()
        val strongPl = localizePlanet(pro.strongestPlanet, lang)
        val strongRupa = String.format(java.util.Locale.US, "%.1f", pro.shadbala.firstOrNull()?.rupas ?: 6.0)
        val yoginiNow = j.yoginiDashas.firstOrNull { it.isCurrent }?.yoginiName ?: ""
        val topRin = lal.debtsRin.firstOrNull()
        val topUpay = lal.topThreeUpays.firstOrNull().orEmpty()

        val showFullTimeline = topic in setOf("overview", "career", "marriage", "wealth", "dasha")
        val timeBridgeBlock = if (lang == OracleLanguage.ENGLISH || !showFullTimeline) "" else when {
            lang == OracleLanguage.HINDI || lang == OracleLanguage.MARATHI -> buildString {
                appendLine()
                appendLine("🕰️ भूत • वर्तमान • भविष्य एवं लाल किताब:")
                topPast?.let { appendLine("• अतीत (${it.label}): ${it.theme}") }
                appendLine("• वर्तमान: ${if (yoginiNow.isNotBlank()) "योगिनी $yoginiNow • " else ""}षड्बल सर्वश्रेष्ठ $strongPl ($strongRupa रूप) • ${pro.sadeSatiStatus.substringBefore("(").trim()}")
                topFuture?.let { appendLine("• भविष्य (${it.label}, ${it.dateRange}): ${it.theme}") }
                append("• लाल किताब वर्षफल (आयु ${lal.currentAgeYears}): ${topRin?.name ?: "संतुलित"}${if (topUpay.isNotBlank()) " — $topUpay" else ""}")
            }
            lang.isOdiaFamily -> buildString {
                appendLine()
                appendLine("🕰️ ଅତୀତ • ବର୍ତ୍ତମାନ • ଭବିଷ୍ୟତ ଓ ଲାଲ୍ କିତାବ:")
                topPast?.let { appendLine("• ଅତୀତ (${it.label}): ${it.theme}") }
                appendLine("• ବର୍ତ୍ତମାନ: ${if (yoginiNow.isNotBlank()) "ଯୋଗିନୀ $yoginiNow • " else ""}ଷଡ଼୍‌ବଳ ଶ୍ରେଷ୍ଠ $strongPl ($strongRupa ରୂପ) • ${pro.sadeSatiStatus.substringBefore("(").trim()}")
                topFuture?.let { appendLine("• ଭବିଷ୍ୟତ (${it.label}, ${it.dateRange}): ${it.theme}") }
                append("• ଲାଲ୍ କିତାବ ବର୍ଷଫଳ (ବୟସ ${lal.currentAgeYears}): ${topRin?.name ?: "ସନ୍ତୁଳିତ"}${if (topUpay.isNotBlank()) " — $topUpay" else ""}")
            }
            lang == OracleLanguage.BENGALI -> buildString {
                appendLine()
                appendLine("🕰️ অতীত • বর্তমান • ভবিষ্যৎ ও লাল কিতাব:")
                topPast?.let { appendLine("• অতীত (${it.label}): ${it.theme}") }
                appendLine("• বর্তমান: ${if (yoginiNow.isNotBlank()) "যোগিনী $yoginiNow • " else ""}ষড়বলে সেরা $strongPl ($strongRupa রূপ) • ${pro.sadeSatiStatus.substringBefore("(").trim()}")
                topFuture?.let { appendLine("• ভবিষ্যৎ (${it.label}, ${it.dateRange}): ${it.theme}") }
                append("• লাল কিতাব বর্ষফল (বয়স ${lal.currentAgeYears}): ${topRin?.name ?: "সুষম"}${if (topUpay.isNotBlank()) " — $topUpay" else ""}")
            }
            lang == OracleLanguage.KANNADA -> buildString {
                appendLine()
                appendLine("🕰️ ಭೂತ • ವರ್ತಮಾನ • ಭವಿಷ್ಯ & ಲಾಲ್ ಕಿತಾಬ್:")
                topPast?.let { appendLine("• ಭೂತ (${it.label}): ${it.theme}") }
                appendLine("• ವರ್ತಮಾನ: ಷಡ್ಬಲದಲ್ಲಿ ಶ್ರೇಷ್ಠ $strongPl ($strongRupa ರೂಪ) • ${pro.sadeSatiStatus.substringBefore("(").trim()}")
                topFuture?.let { appendLine("• ಭವಿಷ್ಯ (${it.label}, ${it.dateRange}): ${it.theme}") }
                append("• ಲಾಲ್ ಕಿತಾಬ್ ವರ್ಷಫಲ (ವಯಸ್ಸು ${lal.currentAgeYears}): ${topRin?.name ?: "ಸಮತೋಲನ"}")
            }
            lang == OracleLanguage.TAMIL -> buildString {
                appendLine()
                appendLine("🕰️ கடந்த • நிகழ்கால • எதிர்காலம் & லால் கிதாப்:")
                topPast?.let { appendLine("• கடந்த காலம் (${it.label}): ${it.theme}") }
                appendLine("• நிகழ்காலம்: ஷட்பலத்தில் சிறந்த $strongPl ($strongRupa ரூபம்) • ${pro.sadeSatiStatus.substringBefore("(").trim()}")
                topFuture?.let { appendLine("• எதிர்காலம் (${it.label}, ${it.dateRange}): ${it.theme}") }
                append("• லால் கிதாப் (வயது ${lal.currentAgeYears}): ${topRin?.name ?: "சமநிலை"}")
            }
            lang == OracleLanguage.TELUGU -> buildString {
                appendLine()
                appendLine("🕰️ భూత • వర్తమాన • భవిష్యత్ & లాల్ కితాబ్:")
                topPast?.let { appendLine("• గత కాలం (${it.label}): ${it.theme}") }
                appendLine("• ప్రస్తుతం: షడ్బలంలో శ్రేష్ఠం $strongPl ($strongRupa రూపం) • ${pro.sadeSatiStatus.substringBefore("(").trim()}")
                topFuture?.let { appendLine("• భవిష్యత్తు (${it.label}, ${it.dateRange}): ${it.theme}") }
                append("• లాల్ కితాబ్ (వయస్సు ${lal.currentAgeYears}): ${topRin?.name ?: "సమతుల్యం"}")
            }
            else -> ""
        }

        val fullDisplay = (display + "\n" + timeBridgeBlock).trim()
        val spoken = buildNaturalSpokenReply(
            lang = lang,
            topic = topic,
            firstName = firstName,
            lagna = lagna,
            moon = moon,
            sun = sun,
            maha = maha,
            antar = antar,
            ruler = ruler,
            score = sc.score,
            moolank = n.moolank,
            bhagyank = n.bhagyank,
            savTotal = av.grandTotal,
            nadiGroup = localizeNadiGroup(nadi.birthNadiGroup, lang),
            nadiAmshaNum = nadi.lagnaAmsha.amshaNumber,
            strongPl = strongPl,
            powerColor = localizeColor(powerColor, lang),
            powerDir = localizeDirection(holistic.powerDirection, lang),
            ageYears = lal.currentAgeYears,
            habit = localizeHabit(topic, lang),
            handElement = localizeElement(summary.palmistry.handElement, lang),
            dominantMount = localizePlanet(summary.palmistry.dominantMount, lang),
            faceSymmetry = summary.faceReading.symmetryScore.toInt()
        )
        return fullDisplay to spoken
    }

    private fun buildNaturalSpokenReply(
        lang: OracleLanguage,
        topic: String,
        firstName: String,
        lagna: String,
        moon: String,
        sun: String,
        maha: String,
        antar: String,
        ruler: String,
        score: Int,
        moolank: Int,
        bhagyank: Int,
        savTotal: Int,
        nadiGroup: String,
        nadiAmshaNum: Int,
        strongPl: String,
        powerColor: String,
        powerDir: String,
        ageYears: Int,
        habit: String,
        handElement: String,
        dominantMount: String,
        faceSymmetry: Int
    ): String = when (lang) {
        OracleLanguage.HINDI -> buildString {
            append("नमस्ते $firstName। आपकी कुंडली के अनुसार आपका लग्न $lagna है, चंद्र राशि $moon है, और सूर्य $sun में स्थित हैं। ")
            append("इस समय आपकी $maha महादशा और $antar अंतर्दशा चल रही है। ")
            append(when (topic) {
                "palmistry" -> "हस्तरेखा के अनुसार आपका हाथ $handElement तत्व का है और $dominantMount पर्वत सबसे प्रबल है। "
                "face" -> "मुख सामुद्रिक में आपका संतुलन एक सौ में से $faceSymmetry प्रतिशत है। "
                "numerology" -> "अंक ज्योतिष में आपका मूलांक $moolank और भाग्यांक $bhagyank है। "
                "career" -> "करियर के क्षेत्र में $ruler ग्रह आपको शक्ति दे रहे हैं और आपका बल एक सौ में से $score है। शांत मन और स्पष्ट लक्ष्य से अच्छी उन्नति होगी। "
                "marriage" -> "विवाह और रिश्तों में आपका बल एक सौ में से $score है। प्रेम, धैर्य और मधुर वाणी से आपसी तालमेल और मजबूत होगा। "
                "family" -> "परिवार और मित्रों के साथ आपका सामंजस्य एक सौ में से $score है। अपनों को समय देने से घर में सुख और शांति बढ़ेगी। "
                "wealth" -> "धन और बचत में आपका योग एक सौ में से $score है। नियमित बचत और संतुलित मेहनत से आर्थिक स्थिति मजबूत होगी। "
                "health" -> "स्वास्थ्य और ऊर्जा के लिए आपका संतुलन एक सौ में से $score है। अच्छी नींद और नियमित दिनचर्या आपको स्फूर्ति देगी। "
                "nadi" -> "नाड़ी ज्योतिष के अनुसार आपका लग्न नाड़ी अंश संख्या $nadiAmshaNum है और जन्म नाड़ी $nadiGroup है। "
                "dasha" -> "अभी $maha और $antar का समय है, और लाल किताब के अनुसार यह आपकी आयु $ageYears का वर्ष है। "
                else -> "षड्बल में आपका सबसे बलवान ग्रह $strongPl है और सर्वाष्टकवर्ग का कुल योग $savTotal बिंदु है। "
            })
            append("आपके लिए शुभ रंग $powerColor और शुभ दिशा $powerDir है। $habit")
        }

        OracleLanguage.ODIA_SAMBALPURI -> buildString {
            append("ଜୁହାର୍ $firstName। ତୁମର୍ ଜାତକ୍ ହିସାବେ ତୁମର୍ ଲଗ୍ନ $lagna, ଚନ୍ଦ୍ର $moon ଆଉ ସୂର୍ଯ୍ୟ $sun ନେ ଅଛନ୍। ")
            append("ଇହାଦେ $maha ମହାଦଶା ଆଉ $antar ଅନ୍ତର୍ଦଶା ଚାଲିଛେ। ")
            append(when (topic) {
                "career" -> "କାମଧନ୍ଦା ନେ $ruler ତୁମ୍‌କୁ ବଲ୍ ଦେଉଛନ୍, ଶହେରୁ $score ବଲ୍ ଅଛେ। ଠିକ୍ ଯୋଜନା କରି କାମ କଲେ ଭଲ୍ ଉନ୍ନତି ହେବା। "
                "marriage" -> "ବିହା ଆଉ ସମ୍ପର୍କ୍ ନେ ଶହେରୁ $score ବଲ୍ ଅଛେ। ମନ୍‌ଖୋଲି କଥା ଆଉ ବିଶ୍ୱାସ୍‌ନୁ ଘର୍ ଭଲ୍ ରହେବା। "
                "family" -> "ଘର୍‌ପରିବାର୍ ସାଙ୍ଗେ ଶହେରୁ $score ବଲ୍ ଅଛେ। ନିଜର୍ ଲୋକ୍‌କୁ ସମିଆ ଦେଲେ ଶାନ୍ତି ବଢ଼୍‌ବା। "
                "wealth" -> "ଟଙ୍କା ଆଉ ସଞ୍ଚୟ୍ ନେ ଶହେରୁ $score ବଲ୍ ଅଛେ। ଟିକେ ଟିକେ ସଞ୍ଚୟ୍ କଲେ ଆଗ୍‌କୁ ଭଲ୍ ହେବା। "
                "nadi" -> "ନାଡ଼ୀ ଜ୍ୟୋତିଷ୍ ହିସାବେ ତୁମର୍ ନାଡ଼ୀ ଅଂଶ $nadiAmshaNum ଆଉ ଜନ୍ମ ନାଡ଼ୀ $nadiGroup ଆଏ। "
                else -> "ତୁମର୍ ସବୁଠାନୁ ବଳିଆ ଗ୍ରହ $strongPl ଆଉ ମୂଳାଙ୍କ $moolank, ଭାଗ୍ୟାଙ୍କ $bhagyank ଆଏ। "
            })
            append("ଶୁଭ ରଙ୍ଗ $powerColor ଆଉ ଶୁଭ ଦିଗ $powerDir ଆଏ। $habit")
        }

        OracleLanguage.ODIA_DESIYA -> buildString {
            append("ଜୁହାର୍ $firstName। ତମର୍ ଜନ୍ମଫଳ ହିସାବେ ଲଗ୍ନ $lagna, ଚନ୍ଦ୍ର $moon ଆଉ ସୂର୍ଯ୍ୟ $sun ନେ ଅଛନ୍। ")
            append("ଇବେ $maha ଦଶା ଆଉ $antar ଅନ୍ତର୍ଦଶା ଚାଲିଛେ। ")
            append(when (topic) {
                "career" -> "କାମ ଆଉ ରୋଜଗାର ନେ $ruler ସାହା ଅଛନ୍ତି, ଶହେରୁ $score ବଳ ଅଛି। ମେହନତ କଲେ ଭଲ ଫଳ ମିଳ୍‌ବା। "
                "marriage" -> "ବିବାହ ଆଉ ସାଥୀ ସାଙ୍ଗେ ଶହେରୁ $score ବଳ ଅଛି। ମିଶିମିଶି ଚାଲିଲେ ସମ୍ପର୍କ ଭଲ ରହିବା। "
                "family" -> "ପରିବାର ନେ ଶହେରୁ $score ବଳ ଅଛି। ବଡ଼ମାନଙ୍କୁ ମାନି ଚଳିଲେ ଘରେ ଶାନ୍ତି ମିଳ୍‌ବା। "
                "wealth" -> "ଟଙ୍କା-ପଇସା ନେ ଶହେରୁ $score ବଳ ଅଛି। ସଞ୍ଚୟ କଲେ ଆଗକୁ ଭଲ ହବ। "
                "nadi" -> "ନାଡ଼ୀ ଅଂଶ $nadiAmshaNum ଆଉ ଜନ୍ମ ନାଡ଼ୀ $nadiGroup ଆଛେ। "
                else -> "ତମର୍ ସବୁଠାରୁ ବଳବାନ ଗ୍ରହ $strongPl ଆଉ ମୂଳାଙ୍କ $moolank। "
            })
            append("ଶୁଭ ରଙ୍ଗ $powerColor ଆଉ ଦିଗ $powerDir। $habit")
        }

        OracleLanguage.ODIA_GANJAMI -> buildString {
            append("ନମସ୍କାର $firstName। ଆପଣଙ୍କ ଜାତକ ଅନୁସାରେ ଲଗ୍ନ $lagna, ଚନ୍ଦ୍ର $moon ଓ ସୂର୍ଯ୍ୟ $sun ଅଛନ୍ତି। ")
            append("ବର୍ତ୍ତମାନ $maha ମହାଦଶା ଓ $antar ଅନ୍ତର୍ଦଶା ଚାଲିଛି। ")
            append(when (topic) {
                "career" -> "ଚାକିରି ଓ ବ୍ୟବସାୟରେ $ruler ଶକ୍ତି ଦେଉଛନ୍ତି, ଶହେରୁ $score ବଳ ଅଛି। "
                "marriage" -> "ବିବାହ ଓ ସାଂସାରିକ ସୁଖରେ ଶହେରୁ $score ବଳ ଅଛି। "
                "wealth" -> "ଧନ ଓ ଲାଭରେ ଶହେରୁ $score ବଳ ଅଛି। "
                "nadi" -> "ଆପଣଙ୍କ ନାଡ଼ୀ ଅଂଶ $nadiAmshaNum ଓ ନାଡ଼ୀ $nadiGroup ଅଟେ। "
                else -> "ଷଡ଼୍‌ବଳରେ ଶ୍ରେଷ୍ଠ ଗ୍ରହ $strongPl ଓ ଅଷ୍ଟକବର୍ଗ $savTotal ବିନ୍ଦୁ ଅଛି। "
            })
            append("ଶୁଭ ରଙ୍ଗ $powerColor ଓ ଦିଗ $powerDir। $habit")
        }

        OracleLanguage.ODIA_BALESHWARI, OracleLanguage.ODIA_STANDARD -> buildString {
            append("ନମସ୍କାର $firstName। ଆପଣଙ୍କ ଜାତକ ଅନୁଯାୟୀ ଆପଣଙ୍କ ଲଗ୍ନ $lagna, ଚନ୍ଦ୍ର ରାଶି $moon, ଏବଂ ସୂର୍ଯ୍ୟ $sun ଅଟନ୍ତି। ")
            append("ବର୍ତ୍ତମାନ ଆପଣଙ୍କର $maha ମହାଦଶା ଓ $antar ଅନ୍ତର୍ଦଶା ଚାଲିଛି। ")
            append(when (topic) {
                "palmistry" -> "ହସ୍ତରେଖା ଅନୁଯାୟୀ ଆପଣଙ୍କ ହାତ $handElement ତତ୍ତ୍ୱର ଏବଂ $dominantMount ପର୍ବତ ପ୍ରବଳ ଅଟେ। "
                "face" -> "ମୁଖ ସାମୁଦ୍ରିକରେ ଆପଣଙ୍କ ସନ୍ତୁଳନ ଶହେରୁ $faceSymmetry ପ୍ରତିଶତ ଅଟେ। "
                "numerology" -> "ଅଙ୍କ ଜ୍ୟୋତିଷରେ ଆପଣଙ୍କ ମୂଳାଙ୍କ $moolank ଏବଂ ଭାଗ୍ୟାଙ୍କ $bhagyank ଅଟେ। "
                "career" -> "କ୍ୟାରିଅର କ୍ଷେତ୍ରରେ $ruler ଗ୍ରହ ଶକ୍ତି ଦେଉଛନ୍ତି, ଏବଂ ଶହେରୁ $score ବଳ ଅଛି। ଧୈର୍ଯ୍ୟ ଓ ସ୍ପଷ୍ଟ ଯୋଜନାରେ ଭଲ ଉନ୍ନତି ମିଳିବ। "
                "marriage" -> "ବିବାହ ଓ ସମ୍ପର୍କରେ ଶହେରୁ $score ବଳ ଅଛି। ଶାନ୍ତ କଥାବାର୍ତ୍ତା ଓ ବିଶ୍ୱାସରେ ସମ୍ପର୍କ ମଧୁର ରହିବ। "
                "family" -> "ପରିବାର ଓ ବନ୍ଧୁମାନଙ୍କ ସହ ଶହେରୁ $score ବଳ ଅଛି। "
                "wealth" -> "ଧନ ଓ ସଞ୍ଚୟରେ ଶହେରୁ $score ବଳ ଅଛି। ନିୟମିତ ସଞ୍ଚୟରେ ଆର୍ଥିକ ସ୍ଥିତି ଦୃଢ଼ ହେବ। "
                "nadi" -> "ନାଡ଼ୀ ଜ୍ୟୋତିଷ ଅନୁଯାୟୀ ଆପଣଙ୍କ ନାଡ଼ୀ ଅଂଶ $nadiAmshaNum ଏବଂ ଜନ୍ମ ନାଡ଼ୀ $nadiGroup ଅଟେ। "
                else -> "ଷଡ଼୍‌ବଳରେ ସବୁଠାରୁ ବଳବାନ ଗ୍ରହ $strongPl ଏବଂ ସର୍ବାଷ୍ଟକବର୍ଗ $savTotal ବିନ୍ଦୁ ଅଟେ। "
            })
            append("ଆପଣଙ୍କ ଶୁଭ ରଙ୍ଗ $powerColor ଏବଂ ଶୁଭ ଦିଗ $powerDir ଅଟେ। $habit")
        }

        OracleLanguage.BENGALI -> buildString {
            append("নমস্কার $firstName। আপনার জন্মকুণ্ডলী অনুযায়ী আপনার লগ্ন $lagna, চন্দ্র রাশি $moon এবং সূর্য $sun। ")
            append("বর্তমানে আপনার $maha মহাদশা ও $antar অন্তর্দশা চলছে। ")
            append(when (topic) {
                "career" -> "ক্যারিয়ারে $ruler গ্রহ শক্তি দিচ্ছে এবং একশোর মধ্যে আপনার স্কোর $score। ধৈর্য ও পরিকল্পনায় উন্নতি আসবে। "
                "marriage" -> "বিবাহ ও সম্পর্কে একশোর মধ্যে আপনার স্কোর $score। শান্ত কথাবার্তা ও শ্রদ্ধা সম্পর্ককে সুন্দর রাখবে। "
                "wealth" -> "ধন ও সঞ্চয়ে একশোর মধ্যে আপনার স্কোর $score। নিয়মিত সঞ্চয়ে আর্থিক স্থিতি বাড়বে। "
                "nadi" -> "নাড়ী জ্যোতিষ অনুযায়ী আপনার নাড়ী অংশ $nadiAmshaNum এবং জন্ম নাড়ী $nadiGroup। "
                else -> "ষড়বলে সেরা গ্রহ $strongPl এবং আপনার মূলাঙ্ক $moolank, ভাগ্যাঙ্ক $bhagyank। "
            })
            append("শুভ রং $powerColor এবং শুভ দিক $powerDir। $habit")
        }

        OracleLanguage.KANNADA -> buildString {
            append("ನಮಸ್ಕಾರ $firstName. ನಿಮ್ಮ ಜಾತಕದ ಪ್ರಕಾರ ಲಗ್ನ $lagna, ಚಂದ್ರ ರಾಶಿ $moon ಮತ್ತು ಸೂರ್ಯ $sun. ")
            append("ಈಗ $maha ಮಹಾದಶೆ ಮತ್ತು $antar ಅಂತರ್ದಶೆ ನಡೆಯುತ್ತಿದೆ. ")
            append(when (topic) {
                "career" -> "ವೃತ್ತಿ ಕ್ಷೇತ್ರದಲ್ಲಿ $ruler ಗ್ರಹ ಬಲ ನೀಡುತ್ತಿದೆ, ನೂರರಲ್ಲಿ $score ಅಂಕ ಇದೆ. "
                "marriage" -> "ವಿವಾಹ ಮತ್ತು ಸಂಬಂಧಗಳಲ್ಲಿ ನೂರರಲ್ಲಿ $score ಅಂಕ ಇದೆ. ಪ್ರೀತಿಯ ಮಾತು ಸಂಬಂಧವನ್ನು ಗಟ್ಟಿಯಾಗಿಸುತ್ತದೆ. "
                "wealth" -> "ಧನ ಮತ್ತು ಉಳಿತಾಯದಲ್ಲಿ ನೂರರಲ್ಲಿ $score ಅಂಕ ಇದೆ. "
                "nadi" -> "ನಾಡಿ ಜ್ಯೋತಿಷ್ಯದ ಪ್ರಕಾರ ನಿಮ್ಮ ನಾಡಿ ಅಂಶ $nadiAmshaNum ಮತ್ತು ನಾಡಿ $nadiGroup. "
                else -> "ಷಡ್ಬಲದಲ್ಲಿ ಶ್ರೇಷ್ಠ ಗ್ರಹ $strongPl ಮತ್ತು ಮೂಲಾಂಕ $moolank, ಭಾಗ್ಯಾಂಕ $bhagyank. "
            })
            append("ಶುಭ ಬಣ್ಣ $powerColor ಮತ್ತು ಶುಭ ದಿಕ್ಕು $powerDir. $habit")
        }

        OracleLanguage.TAMIL -> buildString {
            append("வணக்கம் $firstName. உங்கள் ஜாதகப்படி லக்னம் $lagna, சந்திரன் $moon, சூரியன் $sun. ")
            append("தற்போது $maha தசை மற்றும் $antar புத்தி நடக்கிறது. ")
            append("தொழில் மற்றும் வாழ்க்கை பலம் நூறில் $score. உங்கள் அதிர்ஷ்ட நிறம் $powerColor, திசை $powerDir. $habit")
        }

        OracleLanguage.TELUGU -> buildString {
            append("నమస్కారం $firstName. మీ జాతకం ప్రకారం లగ్నం $lagna, చంద్ర రాశి $moon, సూర్యుడు $sun. ")
            append("ప్రస్తుతం $maha దశ మరియు $antar అంతర్దశ నడుస్తోంది. ")
            append("మీ బలం నూటికి $score. శుభ రంగు $powerColor, శుభ దిశ $powerDir. $habit")
        }

        OracleLanguage.MARATHI -> buildString {
            append("नमस्कार $firstName. आपल्या जन्मकुंडलीनुसार लग्न $lagna, चंद्र रास $moon आणि सूर्य $sun आहे. ")
            append("सध्या $maha महादशा आणि $antar अंतर्दशा सुरू आहे. ")
            append(when (topic) {
                "career" -> "करिअरमध्ये $ruler ग्रह बळ देतो आणि शंभरापैकी आपले गुण $score आहेत. "
                "marriage" -> "विवाह आणि नात्यांमध्ये शंभरापैकी आपले गुण $score आहेत. शांत संवाद नाते मजबूत करेल. "
                "wealth" -> "धन आणि बचतीमध्ये शंभरापैकी आपले गुण $score आहेत. "
                else -> "षड्बलात सर्वात बलवान ग्रह $strongPl असून मूलांक $moolank व भाग्यांक $bhagyank आहे. "
            })
            append("शुभ रंग $powerColor आणि शुभ दिशा $powerDir आहे. $habit")
        }

        OracleLanguage.ENGLISH -> ""
    }

    private fun localizeDirection(dirEn: String, lang: OracleLanguage): String {
        val d = dirEn.lowercase(java.util.Locale.US)
        val idx = when {
            d.contains("north") && d.contains("east") -> 0
            d.contains("south") && d.contains("east") -> 1
            d.contains("north") && d.contains("west") -> 2
            d.contains("south") && d.contains("west") -> 3
            d.contains("east") -> 4
            d.contains("west") -> 5
            d.contains("north") -> 6
            d.contains("south") -> 7
            else -> 4
        }
        return when {
            lang == OracleLanguage.HINDI || lang == OracleLanguage.MARATHI ->
                listOf("उत्तर पूर्व", "दक्षिण पूर्व", "उत्तर पश्चिम", "दक्षिण पश्चिम", "पूर्व", "पश्चिम", "उत्तर", "दक्षिण")[idx]
            lang.isOdiaFamily ->
                listOf("ଉତ୍ତର ପୂର୍ବ", "ଦକ୍ଷିଣ ପୂର୍ବ", "ଉତ୍ତର ପଶ୍ଚିମ", "ଦକ୍ଷିଣ ପଶ୍ଚିମ", "ପୂର୍ବ", "ପଶ୍ଚିମ", "ଉତ୍ତର", "ଦକ୍ଷିଣ")[idx]
            lang == OracleLanguage.BENGALI ->
                listOf("উত্তর পূর্ব", "দক্ষিণ পূর্ব", "উত্তর পশ্চিম", "দক্ষিণ পশ্চিম", "পূর্ব", "পশ্চিম", "উত্তর", "দক্ষিণ")[idx]
            lang == OracleLanguage.KANNADA ->
                listOf("ಈಶಾನ್ಯ", "ಆಗ್ನೇಯ", "ವಾಯುವ್ಯ", "ನೈಋತ್ಯ", "ಪೂರ್ವ", "ಪಶ್ಚಿಮ", "ಉತ್ತರ", "ದಕ್ಷಿಣ")[idx]
            lang == OracleLanguage.TAMIL ->
                listOf("வடகிழக்கு", "தென்கிழக்கு", "வடமேற்கு", "தென்மேற்கு", "கிழக்கு", "மேற்கு", "வடக்கு", "தெற்கு")[idx]
            lang == OracleLanguage.TELUGU ->
                listOf("ఈశాన్యం", "ఆగ్నేయం", "వాయువ్యం", "నైరుతి", "తూర్పు", "పడమర", "ఉత్తరం", "దక్షిణం")[idx]
            else -> dirEn
        }
    }

    private fun localizeColor(colorEn: String, lang: OracleLanguage): String {
        val c = colorEn.lowercase(java.util.Locale.US)
        val key = when {
            c.contains("saffron") || c.contains("orange") -> "orange"
            c.contains("gold") || c.contains("yellow") || c.contains("cream") -> "yellow"
            c.contains("green") || c.contains("mint") || c.contains("teal") -> "green"
            c.contains("blue") || c.contains("navy") || c.contains("slate") -> "blue"
            c.contains("pink") || c.contains("rose") || c.contains("red") || c.contains("coral") -> "red"
            c.contains("white") || c.contains("ivory") || c.contains("silver") -> "white"
            c.contains("purple") || c.contains("lavender") || c.contains("plum") -> "purple"
            else -> "yellow"
        }
        return when {
            lang == OracleLanguage.HINDI || lang == OracleLanguage.MARATHI -> mapOf("orange" to "केसरिया", "yellow" to "सुनहरा पीला", "green" to "हरा", "blue" to "नीला", "red" to "गुलाबी", "white" to "सफेद", "purple" to "बैंगनी")[key] ?: "पीला"
            lang.isOdiaFamily -> mapOf("orange" to "ଗେରୁଆ", "yellow" to "ହଳଦିଆ", "green" to "ସବୁଜ", "blue" to "ନୀଳ", "red" to "ଗୋଲାପି", "white" to "ଧଳା", "purple" to "ବାଇଗଣି")[key] ?: "ହଳଦିଆ"
            lang == OracleLanguage.BENGALI -> mapOf("orange" to "গেরুয়া", "yellow" to "সোনালি হলুদ", "green" to "সবুজ", "blue" to "নীল", "red" to "গোলাপি", "white" to "সাদা", "purple" to "বেগুনি")[key] ?: "হলুদ"
            lang == OracleLanguage.KANNADA -> mapOf("orange" to "ಕೇಸರಿ", "yellow" to "ಹಳದಿ", "green" to "ಹಸಿರು", "blue" to "ನೀಲಿ", "red" to "ಗುಲಾಬಿ", "white" to "ಬಿಳಿ", "purple" to "ನೇರಳೆ")[key] ?: "ಹಳದಿ"
            lang == OracleLanguage.TAMIL -> mapOf("orange" to "காவி", "yellow" to "மஞ்சள்", "green" to "பச்சை", "blue" to "நீலம்", "red" to "இளஞ்சிவப்பு", "white" to "வெள்ளை", "purple" to "ஊதா")[key] ?: "மஞ்சள்"
            lang == OracleLanguage.TELUGU -> mapOf("orange" to "కాషాయం", "yellow" to "పసుపు", "green" to "ఆకుపచ్చ", "blue" to "నీలం", "red" to "గులాబీ", "white" to "తెలుపు", "purple" to "ఊదా")[key] ?: "పసుపు"
            else -> colorEn
        }
    }

    private fun localizeNadiGroup(group: String, lang: OracleLanguage): String {
        val g = group.lowercase(java.util.Locale.US)
        val idx = when {
            g.contains("adi") || g.contains("aadi") -> 0
            g.contains("madhya") -> 1
            else -> 2
        }
        return when {
            lang == OracleLanguage.HINDI || lang == OracleLanguage.MARATHI -> listOf("आदि नाड़ी", "मध्य नाड़ी", "अंत्य नाड़ी")[idx]
            lang.isOdiaFamily -> listOf("ଆଦି ନାଡ଼ୀ", "ମଧ୍ୟ ନାଡ଼ୀ", "ଅନ୍ତ୍ୟ ନାଡ଼ୀ")[idx]
            lang == OracleLanguage.BENGALI -> listOf("আদি নাড়ী", "মধ্য নাড়ী", "অন্ত্য নাড়ী")[idx]
            lang == OracleLanguage.KANNADA -> listOf("ಆದಿ ನಾಡಿ", "ಮಧ್ಯ ನಾಡಿ", "ಅಂತ್ಯ ನಾಡಿ")[idx]
            lang == OracleLanguage.TAMIL -> listOf("ஆதி நாடி", "மத்திய நாடி", "அந்திய நாடி")[idx]
            lang == OracleLanguage.TELUGU -> listOf("ఆది నాడి", "మధ్య నాడి", "అంత్య నాడి")[idx]
            else -> group
        }
    }

    private fun localizeElement(elementEn: String, lang: OracleLanguage): String {
        val e = elementEn.lowercase(java.util.Locale.US)
        val idx = when {
            e.contains("fire") -> 0; e.contains("earth") -> 1; e.contains("air") -> 2; else -> 3
        }
        return when {
            lang == OracleLanguage.HINDI || lang == OracleLanguage.MARATHI -> listOf("अग्नि", "पृथ्वी", "वायु", "जल")[idx]
            lang.isOdiaFamily -> listOf("ଅଗ୍ନି", "ପୃଥିବୀ", "ବାୟୁ", "ଜଳ")[idx]
            lang == OracleLanguage.BENGALI -> listOf("অগ্নি", "পৃথিবী", "বায়ু", "জল")[idx]
            else -> elementEn
        }
    }

    private fun localizeHabit(topic: String, lang: OracleLanguage): String = when {
        lang == OracleLanguage.HINDI -> "रोज़ सुबह शांत मन से गहरी साँस लें और छोटे अच्छे संकल्प के साथ दिन की शुरुआत करें।"
        lang == OracleLanguage.MARATHI -> "दररोज सकाळी शांत मनाने दीर्घ श्वास घ्या आणि सकारात्मक संकल्पाने दिवसाची सुरुवात करा."
        lang == OracleLanguage.ODIA_SAMBALPURI -> "ସକାଳୁ ଶାନ୍ତ ମନ୍‌ନେ ବଡ଼୍ ଶ୍ବାସ୍ ନିଅ ଆଉ ଭଲ୍ ବିଚାର୍ ସାଙ୍ଗେ ଦିନ୍‌ଟା ଆରମ୍ଭ କର୍।"
        lang == OracleLanguage.ODIA_DESIYA -> "ସକାଳୁ ଶାନ୍ତ ମନରେ ଟିକେ ବସି ଭଲ କଥା ଭାବି ଦିନ ଆରମ୍ଭ କର।"
        lang.isOdiaFamily -> "ପ୍ରତିଦିନ ସକାଳେ ଶାନ୍ତ ମନରେ ଗଭୀର ଶ୍ୱାସ ନିଅନ୍ତୁ ଏବଂ ଭଲ ସଙ୍କଳ୍ପ ସହ ଦିନ ଆରମ୍ଭ କରନ୍ତୁ।"
        lang == OracleLanguage.BENGALI -> "প্রতিদিন সকালে শান্ত মনে গভীর শ্বাস নিন এবং ভালো চিন্তা দিয়ে দিন শুরু করুন।"
        lang == OracleLanguage.KANNADA -> "ಪ್ರತಿದಿನ ಬೆಳಿಗ್ಗೆ ಶಾಂತ ಮನಸ್ಸಿನಿಂದ ಆಳವಾದ ಉಸಿರಾಟ ಮಾಡಿ ಒಳ್ಳೆಯ ಸಂಕಲ್ಪದಿಂದ ದಿನ ಪ್ರಾರಂಭಿಸಿ."
        lang == OracleLanguage.TAMIL -> "தினமும் காலையில் அமைதியான மனதுடன் ஆழ்ந்த மூச்சு எடுத்து நல்ல எண்ணத்துடன் நாளைத் தொடங்குங்கள்."
        lang == OracleLanguage.TELUGU -> "రోజూ ఉదయం ప్రశాంత మనస్సుతో లోతైన శ్వాస తీసుకుని మంచి సంకల్పంతో రోజును ప్రారంభించండి."
        else -> "Begin each morning with a calm breath and one steady intention."
    }

    private fun buildOdiaReply(
        greeting: String,
        labelLine: String,
        body: String,
        remedyHeader: String,
        mantra: String,
        powerColor: String,
        powerDir: String,
        habit: String
    ): String = buildString {
        appendLine(greeting)
        appendLine(labelLine)
        appendLine()
        appendLine(body)
        appendLine()
        appendLine(remedyHeader)
        appendLine("• ମନ୍ତ୍ର: $mantra")
        appendLine("• ଶୁଭ ରଙ୍ଗ: $powerColor • ଶୁଭ ଦିଗ: $powerDir")
        append("• ଦୈନିକ ଅଭ୍ୟାସ: $habit")
    }
}
