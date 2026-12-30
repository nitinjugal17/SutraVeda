package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CircleOverviewReport
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.model.NumerologyReport
import com.nitinjugal.sutraveda.model.PlanetPlacement
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Deterministic holistic Vedic astrology engine covering:
 * - The 3 Skandhas (Siddhanta, Samhita, Hora)
 * - Parashari, Jaimini Chara Karakas, KP, Tajika/Varshaphal, Nadi & Bhrigu trines,
 *   Lal Kitab fixed-house Upays, Jataka, Muhurta, Live Prashna (Horary),
 *   Nashta Jataka, Kerala Jyotisha, Swara Shastra, Anka Jyotish
 * - 6 kid-friendly Life Scenarios (What • Why • How to Enhance via Mantra, Gem/Upa-ratna,
 *   Colors, Lal Kitab, Vastu, Daily Kind Habit)
 * - Constructive Ayurvedic/Ayurdaya Vitality & Wellness check (non-medical!)
 * - Nail Science (Nakha Samudrika), Body/Chakra Map, Vastu 8-Direction Compass & 7-Day Color Wheel
 */
object HolisticAstrologyEngine {

    enum class SkandhaPillar(val title: String, val sanskrit: String, val kidSummary: String, val colorHex: Long) {
        SIDDHANTA("Siddhanta", "Astronomy & Math", "The sky calculator — tracks where planets really are.", 0xFF4FB3AE),
        SAMHITA("Samhita", "Earth, Space & Vastu", "Looks at nature, weather, directions & your home.", 0xFFE3B867),
        HORA("Hora", "Life Story & Timing", "Reads your chart, life chapters & best times to act.", 0xFFE08C70)
    }

    data class RemedyBundle(
        val planetRuler: String,
        val mantraSanskrit: String,
        val mantraPronunciation: String,
        val mantraMeaning: String,
        val bestDayAndCount: String,
        val primaryGemstone: String,
        val budgetSubstitute: String,
        val gemWearingTip: String,
        val luckyColors: List<String>,
        val lalKitabUpay: String,
        val vastuTip: String,
        val dailyKindHabit: String
    )

    data class LifeScenarioNode(
        val id: String,
        val title: String,
        val shortTitle: String,
        val emoji: String,
        val score: Int,
        val band: String,
        val houseTag: String,
        val rulerPlanet: String,
        val kidLine: String,
        val whatWillHappen: String,
        val whyItIsSo: String,
        val remedy: RemedyBundle,
        val accentHex: Long
    )

    data class TraditionBranch(
        val id: String,
        val title: String,
        val subtitle: String,
        val pillar: SkandhaPillar,
        val emoji: String,
        val kidWhatIsIt: String,
        val liveChartInsight: String,
        val tryThisToday: String
    )

    data class JaiminiKaraka(
        val rankName: String,
        val meaning: String,
        val planet: String,
        val degreeInSign: Double,
        val signName: String
    )

    data class BhriguTrineGroup(
        val name: String,
        val housesLabel: String,
        val theme: String,
        val planetsInTrine: List<String>,
        val plainMeaning: String
    )

    data class LalKitabTip(
        val planet: String,
        val natalHouse: Int,
        val status: String,
        val practicalUpay: String
    )

    data class VastuZone(
        val direction: String,
        val sanskrit: String,
        val ruler: String,
        val roomOrUse: String,
        val colorHint: String,
        val tip: String,
        val isPowerDirection: Boolean
    )

    data class BodyChakraZone(
        val id: String,
        val zoneName: String,
        val chakra: String,
        val planet: String,
        val bodyArea: String,
        val wellnessTip: String,
        val colorHex: Long
    )

    data class DailyColorGuide(
        val day: String,
        val shortDay: String,
        val planet: String,
        val colors: String,
        val hex: Long,
        val miniMantra: String,
        val kindDeed: String
    )

    data class PrashnaAnswer(
        val question: String,
        val castTimestamp: String,
        val prashnaLagna: String,
        val moonSign: String,
        val moonNakshatra: String,
        val favorabilityScore: Int,
        val verdictLabel: String,
        val kidAnswer: String,
        val whyChartSaysSo: String,
        val simpleRemedy: String
    )

    data class NailReading(
        val element: String,
        val rulerPlanet: String,
        val headline: String,
        val personalityHint: String,
        val wellnessCareTip: String,
        val colorAndRemedy: String
    )

    data class SwaraGuide(
        val weekday: String,
        val activeSwara: String,
        val rulingPlanet: String,
        val bestFor: String,
        val nakshatraSyllable: String,
        val soundPractice: String
    )

    data class HolisticSnapshot(
        val firstName: String,
        val lagnaSign: String,
        val moonSign: String,
        val sunSign: String,
        val lifeScenarios: List<LifeScenarioNode>,
        val traditionBranches: List<TraditionBranch>,
        val jaiminiKarakas: List<JaiminiKaraka>,
        val bhriguTrines: List<BhriguTrineGroup>,
        val lalKitabTips: List<LalKitabTip>,
        val vastuZones: List<VastuZone>,
        val bodyZones: List<BodyChakraZone>,
        val weeklyColors: List<DailyColorGuide>,
        val swaraGuide: SwaraGuide,
        val powerDirection: String,
        val ayurdayaWellnessNote: String
    )

    private val SIGNS = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )

    private val SIGN_LORDS = listOf(
        "Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury",
        "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter"
    )

    private val NAKSHATRA_SYLLABLES = mapOf(
        "Ashwini" to "Chu, Che, Cho, La", "Bharani" to "Li, Lu, Le, Lo", "Krittika" to "A, I, U, E",
        "Rohini" to "O, Va, Vi, Vu", "Mrigashira" to "Ve, Vo, Ka, Ki", "Ardra" to "Ku, Gha, Nga, Chha",
        "Punarvasu" to "Ke, Ko, Ha, Hi", "Pushya" to "Hu, He, Ho, Da", "Ashlesha" to "Di, Du, De, Do",
        "Magha" to "Ma, Mi, Mu, Me", "Purva Phalguni" to "Mo, Ta, Ti, Tu", "Uttara Phalguni" to "Te, To, Pa, Pi",
        "Hasta" to "Pu, Sha, Na, Tha", "Chitra" to "Pe, Po, Ra, Ri", "Swati" to "Ru, Re, Ro, Ta",
        "Vishakha" to "Ti, Tu, Te, To", "Anuradha" to "Na, Ni, Nu, Ne", "Jyeshtha" to "No, Ya, Yi, Yu",
        "Mula" to "Ye, Yo, Bha, Bhi", "Purva Ashadha" to "Bhu, Dha, Pha, Dha", "Uttara Ashadha" to "Bhe, Bho, Ja, Ji",
        "Shravana" to "Ju, Je, Jo, Gha", "Dhanishta" to "Ga, Gi, Gu, Ge", "Shatabhisha" to "Go, Sa, Si, Su",
        "Purva Bhadrapada" to "Se, So, Da, Di", "Uttara Bhadrapada" to "Du, Tha, Jha, Na", "Revati" to "De, Do, Cha, Chi"
    )

    private data class PlanetRemedyMeta(
        val mantra: String,
        val pronunciation: String,
        val meaning: String,
        val dayCount: String,
        val gem: String,
        val substitute: String,
        val wearingTip: String,
        val colors: List<String>,
        val lalKitab: String,
        val vastu: String,
        val habit: String
    )

    private val PLANET_REMEDIES: Map<String, PlanetRemedyMeta> = mapOf(
        "Sun" to PlanetRemedyMeta(
            "ॐ ह्रां ह्रीं ह्रौं सः सूर्याय नमः", "Om Hraam Hreem Hraum Sah Suryaya Namah",
            "Awakens confidence, warm leadership & clear energy.", "Sunday • 11 or 108 times at sunrise",
            "Ruby (Manikya)", "Red Garnet or Sunstone", "Gold/Copper, ring finger, Sunday morning (consult astrologer before wearing gems).",
            listOf("Saffron", "Warm Gold", "Light Orange"),
            "Offer plain water to the morning Sun in a copper cup & greet elders warmly.",
            "Keep the East window bright and clutter-free for morning sunlight.",
            "Wake 15 minutes earlier and stand in gentle morning sun."
        ),
        "Moon" to PlanetRemedyMeta(
            "ॐ श्रां श्रीं श्रौं सः चन्द्राय नमः", "Om Shraam Shreem Shraum Sah Chandraya Namah",
            "Brings calm feelings, sweet sleep & steady intuition.", "Monday • 11 or 108 times in evening",
            "Natural Pearl (Moti)", "Moonstone (Chandrakant)", "Silver, little finger, Monday evening (gentle & cooling).",
            listOf("Soft White", "Pearl Cream", "Sky Silver"),
            "Drink water from a silver glass or keep a small silver coin safely; respect mothers & caregivers.",
            "Place clean fresh drinking water in the North-East corner.",
            "Write 3 grateful things before bed and avoid screens 30 min prior."
        ),
        "Mars" to PlanetRemedyMeta(
            "ॐ क्रां क्रीं क्रौं सः भौमाय नमः", "Om Kraam Kreem Kraum Sah Bhaumaya Namah",
            "Turns restless energy into courage, fitness & focus.", "Tuesday • 11 or 27 times",
            "Red Coral (Moonga)", "Carnelian (Hakik)", "Copper/Gold, ring finger, Tuesday morning (test suitability first).",
            listOf("Coral Red", "Terracotta", "Warm Peach"),
            "Share sweet food or red lentils gently on Tuesdays; channel energy into sports.",
            "Keep the South side of your room tidy and energetic.",
            "Move your body 25 minutes daily and pause 5 breaths before reacting."
        ),
        "Mercury" to PlanetRemedyMeta(
            "ॐ ब्रां ब्रीं ब्रौं सः बुधाय नमः", "Om Braam Breem Braum Sah Budhaya Namah",
            "Sharpens learning, memory, coding, math & friendly speech.", "Wednesday • 11 or 108 times",
            "Emerald (Panna)", "Green Peridot or Jade", "Silver/Gold, little finger, Wednesday morning.",
            listOf("Leaf Green", "Mint", "Teal"),
            "Water a small green plant every Wednesday and keep your desk/books neatly organized.",
            "Set your study or work desk facing North for crisp thinking.",
            "Read 10 pages or practice explaining one idea simply to someone."
        ),
        "Jupiter" to PlanetRemedyMeta(
            "ॐ ग्रां ग्रीं ग्रौं सः गुरवे नमः", "Om Graam Greem Groum Sah Gurave Namah",
            "Expands wisdom, kindness, mentors & joyful luck.", "Thursday • 11 or 108 times",
            "Yellow Sapphire (Pukhraj)", "Citrine or Yellow Topaz", "Gold/Brass, index finger, Thursday morning.",
            listOf("Golden Yellow", "Turmeric", "Cream"),
            "Touch a pinch of turmeric/saffron on your forehead or donate books/stationery to kids.",
            "Keep a quiet, clean reading or prayer corner in the North-East.",
            "Thank a teacher or mentor and share something helpful you learned."
        ),
        "Venus" to PlanetRemedyMeta(
            "ॐ द्रां द्रीं द्रौं सः शुक्राय नमः", "Om Draam Dreem Draum Sah Shukraya Namah",
            "Grows love, art, harmony, beauty & teamwork.", "Friday • 11 or 108 times",
            "Diamond (Heera)", "White Opal or Clear Quartz", "Silver/Platinum, middle or ring finger, Friday.",
            listOf("Ivory", "Pastel Pink", "Soft Lavender"),
            "Keep shoes clean, wear neat ironed clothes, and gift something small with kindness on Fridays.",
            "Add fresh flowers or soft warm lighting in the South-East zone.",
            "Appreciate one person genuinely and create a little music/art."
        ),
        "Saturn" to PlanetRemedyMeta(
            "ॐ प्रां प्रीम प्रौं सः शनैश्चराय नमः", "Om Praam Preem Praum Sah Shanaishcharaya Namah",
            "Builds patience, discipline, reliability & lasting success.", "Saturday • 11 or 108 times",
            "Blue Sapphire (Neelam)", "Amethyst or Lapis Lazuli", "Never wear Neelam without a proper trial & expert check; Amethyst is gentle.",
            listOf("Deep Navy", "Slate Blue", "Charcoal"),
            "Keep your room swept, help an elder or worker kindly, and feed birds/ants grains on Saturdays.",
            "Keep the West wall neat with no broken or unused clutter.",
            "Finish one small boring promise today without procrastinating."
        ),
        "Rahu" to PlanetRemedyMeta(
            "ॐ भ्रां भ्रीं भ्रौं सः राहवे नमः", "Om Bhraam Bhreem Bhraum Sah Rahave Namah",
            "Balances big curiosity, tech skills & calm focus.", "Saturday evening • 11 or 27 times",
            "Hessonite (Gomed)", "Smoky Quartz (gentle)", "Silver, middle finger only after chart check; focus on grounded habits first.",
            listOf("Mist Grey", "Indigo", "Earthy Beige"),
            "Declutter old tangled wires/gadgets and keep your kitchen/dining table tidy.",
            "Maintain clean airflow in the South-West and avoid clutter under the bed.",
            "Take one digital-detox hour daily so big ideas stay calm and clear."
        ),
        "Ketu" to PlanetRemedyMeta(
            "ॐ स्रां स्रीं स्रौं सः केतवे नमः", "Om Sraam Sreem Sraum Sah Ketave Namah",
            "Deepens intuition, peaceful focus & smart research.", "Tuesday/Thursday • 11 or 27 times",
            "Cat's Eye (Lehsunia)", "Tiger's Eye (gentle)", "Silver, only if recommended; meditation & charity are safest.",
            listOf("Warm Taupe", "Saffron-Brown", "Off-White"),
            "Feed stray dogs or birds gently and donate warm blankets/socks to someone in need.",
            "Leave a tiny clean open floor patch in your study/meditation spot.",
            "Sit quietly for 3 minutes observing slow breaths."
        )
    )

    private val WEEKLY_COLORS = listOf(
        DailyColorGuide("Sunday", "Sun", "Sun (Surya)", "Saffron • Gold • Warm Peach", 0xFFE8A348, "Om Suryaya Namah", "Greet elders & soak gentle morning sunlight"),
        DailyColorGuide("Monday", "Mon", "Moon (Chandra)", "White • Silver • Sky Blue", 0xFFB8CFE0, "Om Chandraya Namah", "Drink plenty of water & speak softly"),
        DailyColorGuide("Tuesday", "Tue", "Mars (Mangal)", "Coral • Terracotta • Soft Red", 0xFFD96F56, "Om Bhaumaya Namah", "Do active play/exercise & share a snack"),
        DailyColorGuide("Wednesday", "Wed", "Mercury (Budha)", "Leaf Green • Mint • Teal", 0xFF4FB38E, "Om Budhaya Namah", "Water a plant & read something curious"),
        DailyColorGuide("Thursday", "Thu", "Jupiter (Guru)", "Golden Yellow • Cream", 0xFFE5C158, "Om Gurave Namah", "Share a helpful book, note or thank-you"),
        DailyColorGuide("Friday", "Fri", "Venus (Shukra)", "Ivory • Pastel Pink • Lavender", 0xFFDFA3BD, "Om Shukraya Namah", "Tidy your space & enjoy music or drawing"),
        DailyColorGuide("Saturday", "Sat", "Saturn (Shani)", "Navy • Slate Blue • Plum", 0xFF6B84B8, "Om Shanaishcharaya Namah", "Help someone working hard & keep a promise")
    )

    fun analyzeAll(
        profile: BirthProfile?,
        jyotish: JyotishReport,
        numerology: NumerologyReport,
        circleOverview: CircleOverviewReport? = null
    ): HolisticSnapshot {
        val firstName = profile?.fullName?.substringBefore(' ')?.ifBlank { "Friend" } ?: "Friend"
        val lagnaIdx = jyotish.lagnaSignIndex
        val av = jyotish.ashtakavargaReport ?: AshtakavargaEngine.compute(jyotish.planets, lagnaIdx)

        fun houseLord(house: Int): String = SIGN_LORDS[(lagnaIdx + house - 1) % 12]
        fun houseSign(house: Int): String = SIGNS[(lagnaIdx + house - 1) % 12]
        fun houseBindu(house: Int): Int = av.savHouseBindus.getOrElse(house - 1) { 28 }
        fun scoreFromBindu(b: Int, bonus: Int = 0): Int = ((b * 2.55) + 12 + bonus).roundToInt().coerceIn(52, 97)
        fun bandFor(score: Int): String = when {
            score >= 86 -> "Shining Bright"
            score >= 76 -> "Strong & Steady"
            score >= 66 -> "Growing Well"
            else -> "Needs Gentle Care"
        }

        val careerLord = houseLord(10)
        val marriageLord = houseLord(7)
        val friendLord = houseLord(11)
        val healthLord = houseLord(1)
        val wealthLord = houseLord(2)
        val studyLord = houseLord(5)

        val d9 = jyotish.allDivisionalCharts.firstOrNull { it.code == "D9" }
        val d10 = jyotish.allDivisionalCharts.firstOrNull { it.code == "D10" }

        val careerBonus = if (jyotish.currentMahadasha == careerLord || jyotish.currentAntardasha == careerLord) 8 else 2
        val marriageBonus = if (jyotish.currentMahadasha == marriageLord || jyotish.currentMahadasha == "Venus") 6 else 2
        val friendBonus = circleOverview?.familyHarmonyScore?.let { (it - 72) / 3 } ?: 3
        val lagnaBindu = houseBindu(1)
        val h8Bindu = houseBindu(8)
        val vitalityScore = (((lagnaBindu * 1.4) + (h8Bindu * 1.1)) + 16).roundToInt().coerceIn(58, 96)
        val wealthScore = scoreFromBindu((houseBindu(2) + houseBindu(11)) / 2, 4)
        val studyScore = scoreFromBindu((houseBindu(5) + houseBindu(9)) / 2, 4)
        val careerScore = scoreFromBindu(houseBindu(10), careerBonus)
        val marriageScore = scoreFromBindu(houseBindu(7), marriageBonus)
        val friendScore = scoreFromBindu((houseBindu(4) + houseBindu(11)) / 2, friendBonus)

        val dosha = when (lagnaIdx) {
            0, 4, 7, 8 -> "Pitta (warm fire energy — loves action, cooling water & calm breaks)"
            1, 5, 9 -> "Vata–Earth (thoughtful builder — thrives on warm meals & steady sleep)"
            2, 6, 10 -> "Vata (curious air energy — loves learning, grounding routines & hydration)"
            else -> "Kapha–Water (kind steady heart — shines with brisk morning movement)"
        }

        val lifeScenarios = listOf(
            LifeScenarioNode(
                id = "career", title = "Career & Work", shortTitle = "Career", emoji = "🚀",
                score = careerScore, band = bandFor(careerScore), houseTag = "10th House (${houseSign(10)}) • D10",
                rulerPlanet = careerLord,
                kidLine = "Your teamwork superpower shines brightest through $careerLord skills.",
                whatWillHappen = "During your ${jyotish.currentMahadasha}–${jyotish.currentAntardasha} chapter, ${houseSign(10)} shapes your public work. ${d10?.let { "D10 (${it.lagnaSignName} rising) adds polish to leadership and projects." }.orEmpty()} Clear promises bring steady respect.",
                whyItIsSo = "Your 10th house is ${houseSign(10)} ruled by $careerLord with ${houseBindu(10)} Sarvashtakavarga strength points (28+ is strong). Moolank ${numerology.moolank} and Bhagyank ${numerology.bhagyank} add your personal working rhythm.",
                remedy = toRemedy(careerLord), accentHex = 0xFFE3B867
            ),
            LifeScenarioNode(
                id = "marriage", title = "Love & Marriage", shortTitle = "Love", emoji = "💛",
                score = marriageScore, band = bandFor(marriageScore), houseTag = "7th House (${houseSign(7)}) • D9",
                rulerPlanet = marriageLord,
                kidLine = "Honest listening and gentle patience make your closest bond glow.",
                whatWillHappen = "${houseSign(7)} colors what makes you feel safe and appreciated in a partner. ${d9?.let { "Your Navamsa D9 (${it.lagnaSignName} rising) points to deepening trust as you mature." }.orEmpty()} Shared goals grow best with clear communication.",
                whyItIsSo = "7th house sign is ${houseSign(7)} ruled by $marriageLord (${houseBindu(7)} bindus). Venus guides affection while ${jyotish.moonSign} Moon shapes how you give and receive comfort.",
                remedy = toRemedy(marriageLord), accentHex = 0xFFE08C70
            ),
            LifeScenarioNode(
                id = "friends", title = "Friends & Family", shortTitle = "Circle", emoji = "🤝",
                score = friendScore, band = bandFor(friendScore), houseTag = "4th & 11th House • Circle",
                rulerPlanet = friendLord,
                kidLine = circleOverview?.takeIf { it.totalMembers > 0 }?.let {
                    "You have ${it.totalMembers} circle member${if (it.totalMembers > 1) "s" else ""} linked — strong warmth around you!"
                } ?: "Add family or friends in Profile to unlock live group compatibility!",
                whatWillHappen = "Home peace (${houseSign(4)}) and friendships (${houseSign(11)}) thrive when you balance helping others with quiet recharge time. ${circleOverview?.strongestAlly?.let { "Strongest saved ally: ${it.memberProfile.fullName} (${it.overallScore}/100)." }.orEmpty()}",
                whyItIsSo = "4th house (${houseSign(4)}, ${houseBindu(4)} pts) shows home comfort and 11th house (${houseSign(11)}, ${houseBindu(11)} pts) governs loyal friends & teammates, guided by $friendLord and ${jyotish.moonSign} Moon.",
                remedy = toRemedy(friendLord), accentHex = 0xFF4FB3AE
            ),
            LifeScenarioNode(
                id = "vitality", title = "Health & Vitality (Ayurdaya)", shortTitle = "Vitality", emoji = "🌿",
                score = vitalityScore, band = bandFor(vitalityScore), houseTag = "1st & 8th • Wellness Check",
                rulerPlanet = healthLord,
                kidLine = "Healthy sleep, water, play & calm breaths keep your battery bright!",
                whatWillHappen = "Classical Ayurdaya checks look at steady resilience—NOT scary dates! Your chart points to ${if (vitalityScore >= 78) "strong natural stamina and bounce-back energy" else "steady energy that loves consistent sleep and lighter routines"}. Focus on balanced constitution: $dosha.",
                whyItIsSo = "Lagna (${jyotish.lagnaSignName}, $lagnaBindu pts) + 8th house resilience ($h8Bindu pts) + Moon (${jyotish.moonSign}) reflect everyday vitality habits. This is traditional Ayurvedic wellness learning, NOT a medical diagnosis or lifespan prediction.",
                remedy = toRemedy(healthLord), accentHex = 0xFF7BC47F
            ),
            LifeScenarioNode(
                id = "wealth", title = "Wealth & Saving", shortTitle = "Wealth", emoji = "💎",
                score = wealthScore, band = bandFor(wealthScore), houseTag = "2nd & 11th • Resources",
                rulerPlanet = wealthLord,
                kidLine = "Steady saving + useful skills beat quick guesses every time.",
                whatWillHappen = "Income flows strongest through ${houseSign(2)} values and ${houseSign(11)} community/networks. Pair curiosity with a simple monthly savings habit during ${jyotish.currentMahadasha} Dasha.",
                whyItIsSo = "2nd house (${houseSign(2)}, ${houseBindu(2)} pts) tracks savings & voice, while 11th (${houseBindu(11)} pts) tracks gains. $wealthLord sets the pace and Jupiter shows long-term abundance.",
                remedy = toRemedy(wealthLord), accentHex = 0xFFD9AE4E
            ),
            LifeScenarioNode(
                id = "study", title = "Study, Mind & Spirit", shortTitle = "Mind", emoji = "✨",
                score = studyScore, band = bandFor(studyScore), houseTag = "5th & 9th • Dharma",
                rulerPlanet = studyLord,
                kidLine = "Your brain lights up when you mix fun curiosity with calm practice!",
                whatWillHappen = "${houseSign(5)} sparks creativity and fast learning, while ${houseSign(9)} attracts wise mentors and travel. Ideal window to master one skill deeply.",
                whyItIsSo = "5th house (${houseSign(5)}, ${houseBindu(5)} pts) + 9th house (${houseSign(9)}, ${houseBindu(9)} pts) ruled by $studyLord, echoed by ${jyotish.janmaNakshatra} Pada ${jyotish.janmaPada}.",
                remedy = toRemedy(studyLord), accentHex = 0xFF9E8CE0
            )
        )

        val karakas = computeJaiminiKarakas(jyotish.planets)
        val trines = computeBhriguTrines(jyotish.planets)
        val lalKitab = computeLalKitabTips(jyotish.planets)
        val strongestPlanet = jyotish.planets.maxByOrNull { it.shadbalaRupas }?.name ?: "Sun"
        val vastuZones = buildVastuZones(strongestPlanet)
        val powerDir = vastuZones.firstOrNull { it.isPowerDirection }?.direction ?: "North-East"
        val bodyZones = buildBodyZones()
        val swara = buildSwaraGuide(jyotish.janmaNakshatra)
        val topChoghadiya = jyotish.choghadiya.firstOrNull { it.quality == "Excellent" || it.quality == "Auspicious" || it.quality == "Benefic" }

        val traditions = listOf(
            TraditionBranch(
                "siddhanta", "Siddhanta (Ganita)", "Astronomy & Panchanga Math", SkandhaPillar.SIDDHANTA, "🔭",
                "The star-and-planet math engine behind eclipses, calendars, sunrise & exact angles.",
                "Lahiri Ayanamsha = ${String.format(java.util.Locale.US, "%.2f", jyotish.ayanamsaDeg)}° • Tithi: ${jyotish.panchang.tithi} • Vara: ${jyotish.panchang.vara}",
                "Open Charts → Birth-Time Sensitivity to see how 5–15 minutes move the sky."
            ),
            TraditionBranch(
                "samhita", "Samhita & Vastu", "Environment, Space & Home", SkandhaPillar.SAMHITA, "🧭",
                "Reads nature, weather, community cycles, omens & how to arrange your room happily (Vastu).",
                "Power direction for your chart ($strongestPlanet strongest): $powerDir.",
                "Tidy your $powerDir corner today and let fresh air + light flow through."
            ),
            TraditionBranch(
                "parashari", "Parashari (BPHS)", "Natal Houses, Yogas & Dashas", SkandhaPillar.HORA, "📜",
                "The most popular Vedic chart system using 12 houses, Yogas, D1–D60 charts & life chapters.",
                "${jyotish.lagnaSignName} Rising • ${jyotish.yogas.size} Yogas • Active: ${jyotish.currentMahadasha}–${jyotish.currentAntardasha}",
                "Tap any branch in 'My Life Map' to see which house powers it."
            ),
            TraditionBranch(
                "jaimini", "Jaimini System", "Sign Aspects & Chara Karakas", SkandhaPillar.HORA, "👑",
                "Uses whole-sign aspects and picks your 'Soul Planet' (Atmakaraka) by highest degree.",
                "Atmakaraka (Soul): ${karakas.firstOrNull()?.planet ?: "Sun"} • Darakaraka (Partner): ${karakas.lastOrNull()?.planet ?: "Venus"}",
                "Read the Jaimini Chara Karakas card below to see your top 7 soul roles."
            ),
            TraditionBranch(
                "kp", "KP System", "Nakshatra Star & Sub-Lords", SkandhaPillar.HORA, "🎯",
                "Fine-tunes exact event timing by checking the star lord & tiny sub-lord behind each planet.",
                jyotish.kpSubLords.firstOrNull()?.let { "Lagna Sub-Lord: ${it.subLord} (Star: ${it.starLord})" } ?: "Sub-Lord table active in Charts.",
                "Compare Lagna Sub-Lord with your 10th house planet for project timing."
            ),
            TraditionBranch(
                "tajika", "Tajika / Varshaphal", "Annual Solar-Return Chart", SkandhaPillar.HORA, "🎂",
                "A birthday-to-birthday yearly forecast using Muntha, Year Lord & lucky Saham points.",
                jyotish.tajaka?.let { "Muntha in ${it.munthaSign} • Year Lord: ${it.yearLord} • Punya Saham: ${it.punyaSahamSign}" } ?: "Computed live in Charts.",
                "Pick one yearly intention matching ${jyotish.tajaka?.yearLord ?: "your Year Lord"}."
            ),
            TraditionBranch(
                "nadi", "Nadi & Bhrigu", "Elemental Trines & Life Patterns", SkandhaPillar.HORA, "🍃",
                "Classic palm-leaf & Bhrigu tradition grouping planets in 1-5-9, 2-6-10, 3-7-11, 4-8-12 trines.",
                trines.maxByOrNull { it.planetsInTrine.size }?.let { "Strongest Trine: ${it.name} (${it.planetsInTrine.joinToString(", ")})" } ?: "Balanced trines.",
                "Check which Bhrigu Trine holds the most planets in the card below."
            ),
            TraditionBranch(
                "lalkitab", "Lal Kitab", "Simple Household Upays", SkandhaPillar.HORA, "📕",
                "Beloved North Indian book famous for super-simple, everyday kindness remedies (Upays).",
                "Focused on $careerLord & $healthLord with ${lalKitab.size} gentle, zero-cost Upays.",
                "Try one simple 1-minute Lal Kitab habit this week (no expensive ritual needed!)."
            ),
            TraditionBranch(
                "jataka", "Jataka (Natal)", "Your Birth Story Chart", SkandhaPillar.HORA, "🌟",
                "The classic birth map combining your date, exact time & birthplace into one sky snapshot.",
                "You are $firstName: ${jyotish.lagnaSignName} Rising, ${jyotish.moonSign} Moon, ${jyotish.sunSign} Sun.",
                "Change your birth date in Profile to watch this whole universe update live!"
            ),
            TraditionBranch(
                "muhurta", "Muhurta (Timing)", "Picking Good Windows Today", SkandhaPillar.HORA, "⏰",
                "Chooses happy, supportive clock windows for travel, study, weddings or starting something new.",
                topChoghadiya?.let { "Best slot today: ${it.name} (${it.timeWindow}) — ${it.quality}!" } ?: "Check today's Choghadiya slots.",
                "Start one important task inside today's auspicious window."
            ),
            TraditionBranch(
                "prashna", "Prashna (Horary)", "Ask a Question Right Now", SkandhaPillar.HORA, "❓",
                "Casts a fresh sky chart for the EXACT minute you ask a sincere question.",
                "Ready live below! Works anywhere, offline, using your current time & city.",
                "Use the Live Prashna box below to test a friendly yes/timing question."
            ),
            TraditionBranch(
                "nashta", "Nashta Jataka", "Rebuilding Missing Birth Time", SkandhaPillar.HORA, "🧩",
                "Helps double-check or narrow down a chart when exact birth minutes were forgotten or rounded.",
                "Check exact ±5m / ±15m / ±60m margins in Charts → Birth-Time Sensitivity.",
                "Verify hospital record minutes if D9 Navamsa sits near a cusp."
            ),
            TraditionBranch(
                "kerala", "Kerala Jyotisha", "Southern Panchanga & Prashna", SkandhaPillar.SAMHITA, "🥥",
                "Rich Kerala lineage combining local Panchanga, temple customs & careful Ashtamangala Prashna.",
                "Anchored to your ${jyotish.janmaNakshatra} Moon-star (${jyotish.panchang.yoga} Yoga).",
                "Notice how calm Moon-star routines boost daily focus."
            ),
            TraditionBranch(
                "swara", "Swara & Sound", "Breath, Mantra & Akshara", SkandhaPillar.SAMHITA, "🌬️",
                "Matches nostril breath rhythm (Moon/Ida vs Sun/Pingala) and lucky Nakshatra seed syllables.",
                "Seed syllables for ${jyotish.janmaNakshatra}: ${swara.nakshatraSyllable}.",
                "Practice 5 slow nose breaths before studying or speaking."
            ),
            TraditionBranch(
                "anka", "Anka Jyotish", "Numbers & Lo Shu Grid", SkandhaPillar.HORA, "🔢",
                "Your birth numbers: Driver (${numerology.moolank}), Life Path (${numerology.bhagyank}) & Year (${numerology.personalYear}).",
                "Moolank ${numerology.moolank} + Bhagyank ${numerology.bhagyank} • Chaldean ${numerology.chaldeanTotal}.",
                "Open Charts → Anka for the interactive Lo Shu 3×3 Grid."
            ),
            TraditionBranch(
                "nakha", "Nail Science", "Nakha Samudrika Wellness", SkandhaPillar.SAMHITA, "💅",
                "Traditional observation of nail shape, tint & half-moon as gentle elemental personality & care cues.",
                "Linked to your $healthLord Lagna ruler & elemental balance.",
                "Try the interactive Nail Science selector in 'Body, Nail & House Map'."
            )
        )

        val wellnessSummary = "Traditional Ayurdaya check blends Lagna ($lagnaBindu SAV pts), 8th house resilience ($h8Bindu pts), " +
            "and Moon (${jyotish.moonSign}) into a gentle wellness score ($vitalityScore/100 — ${bandFor(vitalityScore)}). " +
            "Constitution cue: $dosha. Always treat this as lifestyle & mindfulness guidance, never medical diagnosis or lifespan prediction."

        return HolisticSnapshot(
            firstName = firstName,
            lagnaSign = jyotish.lagnaSignName,
            moonSign = jyotish.moonSign,
            sunSign = jyotish.sunSign,
            lifeScenarios = lifeScenarios,
            traditionBranches = traditions,
            jaiminiKarakas = karakas,
            bhriguTrines = trines,
            lalKitabTips = lalKitab,
            vastuZones = vastuZones,
            bodyZones = bodyZones,
            weeklyColors = WEEKLY_COLORS,
            swaraGuide = swara,
            powerDirection = powerDir,
            ayurdayaWellnessNote = wellnessSummary
        )
    }

    private fun toRemedy(planet: String): RemedyBundle {
        val m = PLANET_REMEDIES[planet] ?: PLANET_REMEDIES.getValue("Jupiter")
        return RemedyBundle(
            planetRuler = planet,
            mantraSanskrit = m.mantra,
            mantraPronunciation = m.pronunciation,
            mantraMeaning = m.meaning,
            bestDayAndCount = m.dayCount,
            primaryGemstone = m.gem,
            budgetSubstitute = m.substitute,
            gemWearingTip = m.wearingTip,
            luckyColors = m.colors,
            lalKitabUpay = m.lalKitab,
            vastuTip = m.vastu,
            dailyKindHabit = m.habit
        )
    }

    private fun computeJaiminiKarakas(planets: List<PlanetPlacement>): List<JaiminiKaraka> {
        val seven = planets.filter { it.name in setOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn") }
            .sortedByDescending { it.degreeInSign }
        val labels = listOf(
            "Atmakaraka (AK)" to "Soul purpose & biggest life lesson",
            "Amatyakaraka (AmK)" to "Career, skill & trusted advisors",
            "Bhratrukaraka (BK)" to "Siblings, courage & mentors",
            "Matrukaraka (MK)" to "Mother, home & emotional peace",
            "Putrakaraka (PK)" to "Creativity, kids & joyful wisdom",
            "Gnatikaraka (GK)" to "Problem-solving & inner grit",
            "Darakaraka (DK)" to "Partner vibe & close teamwork"
        )
        return seven.zip(labels).map { (p, pair) ->
            JaiminiKaraka(pair.first, pair.second, p.name, p.degreeInSign, p.signName)
        }
    }

    private fun computeBhriguTrines(planets: List<PlanetPlacement>): List<BhriguTrineGroup> {
        fun inHouses(houses: Set<Int>) = planets.filter { it.house in houses }.map { it.name }
        return listOf(
            BhriguTrineGroup("Dharma Trine", "Houses 1 • 5 • 9", "Identity, purpose, learning & good luck", inHouses(setOf(1, 5, 9)), "Natural spark for leadership, creativity & learning by doing."),
            BhriguTrineGroup("Artha Trine", "Houses 2 • 6 • 10", "Career, craft, service & steady wealth", inHouses(setOf(2, 6, 10)), "Builds real-world mastery through practice, work & patience."),
            BhriguTrineGroup("Kama Trine", "Houses 3 • 7 • 11", "Friends, marriage, curiosity & goals", inHouses(setOf(3, 7, 11)), "Grows fastest through teamwork, kindness & shared adventures."),
            BhriguTrineGroup("Moksha Trine", "Houses 4 • 8 • 12", "Home peace, intuition, rest & spirit", inHouses(setOf(4, 8, 12)), "Deep inner wisdom shines when you protect calm quiet time.")
        )
    }

    private fun computeLalKitabTips(planets: List<PlanetPlacement>): List<LalKitabTip> {
        val core = listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn")
        return core.mapNotNull { name ->
            val p = planets.firstOrNull { it.name == name } ?: return@mapNotNull null
            val meta = PLANET_REMEDIES.getValue(name)
            val status = when {
                p.house in setOf(1, 4, 5, 9, 10, 11) -> "Awake & Supportive (H${p.house})"
                p.house in setOf(6, 8, 12) -> "Needs Gentle Care (H${p.house})"
                else -> "Steady & Balanced (H${p.house})"
            }
            LalKitabTip(name, p.house, status, meta.lalKitab)
        }
    }

    private fun buildVastuZones(strongestPlanet: String): List<VastuZone> {
        val bestDir = when (strongestPlanet) {
            "Sun" -> "East"
            "Moon" -> "North-West"
            "Mars" -> "South"
            "Mercury" -> "North"
            "Jupiter" -> "North-East"
            "Venus" -> "South-East"
            "Saturn" -> "West"
            else -> "North-East"
        }
        val list = listOf(
            VastuZone("North-East", "Ishanya", "Jupiter", "Study, Meditation & Clean Water", "Soft Yellow / White", "Keep bright, open & super tidy for peaceful clarity."),
            VastuZone("East", "Purva", "Sun", "Morning Window & Fresh Air", "Warm Gold / Cream", "Let morning sunlight enter; great for waking fresh."),
            VastuZone("South-East", "Agneya", "Venus", "Kitchen, Energy & Creativity", "Peach / Pastel Pink", "Warm light & clean surfaces boost joyful energy."),
            VastuZone("South", "Dakshina", "Mars", "Strength & Restful Support", "Terracotta / Earthy", "Keep heavier furniture balanced here."),
            VastuZone("South-West", "Nairutya", "Rahu", "Master Bedroom & Stability", "Sand / Warm Beige", "Grounded colors bring steady confidence & sleep."),
            VastuZone("West", "Paschima", "Saturn", "Storage & Discipline", "Slate / Soft Blue", "Avoid broken items or messy piles here."),
            VastuZone("North-West", "Vayavya", "Moon", "Guests, Movement & Air", "White / Silver", "Light, airy decor supports friendly connections."),
            VastuZone("North", "Uttara", "Mercury", "Desk, Learning & Savings", "Mint / Leaf Green", "Face North while studying, reading or planning.")
        )
        return list.map { z -> z.copy(isPowerDirection = z.direction == bestDir) }
    }

    private fun buildBodyZones(): List<BodyChakraZone> = listOf(
        BodyChakraZone("crown", "Crown & Forehead", "Sahasrara / Ajna", "Jupiter & Sun", "Focus, wisdom & calm thoughts", "Morning light + 3 slow breaths clear mental fog.", 0xFF9E8CE0),
        BodyChakraZone("throat", "Throat & Speech", "Vishuddha", "Mercury", "Communication, singing & learning", "Warm water & speaking gently sharpen clarity.", 0xFF4FB3AE),
        BodyChakraZone("heart", "Heart & Chest", "Anahata", "Moon & Venus", "Kindness, sleep & emotional warmth", "Gratitude journaling + green walks calm feelings.", 0xFF7BC47F),
        BodyChakraZone("solar", "Belly & Drive", "Manipura", "Sun & Mars", "Confidence, digestion & action", "Regular warm meals & play keep energy glowing.", 0xFFE3B867),
        BodyChakraZone("hands", "Hands & Nails", "Hasta / Nakha", "Mercury & Saturn", "Craft, writing & steady grit", "Keep nails clean, trimmed & hydrated (nail care!).", 0xFFE08C70),
        BodyChakraZone("root", "Legs & Foundation", "Muladhara", "Saturn", "Balance, patience & groundings", "Brisk walking + steady bedtime anchors vitality.", 0xFFD96F56)
    )

    private fun buildSwaraGuide(nakshatra: String): SwaraGuide {
        val cal = Calendar.getInstance()
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val dayMeta = when (dow) {
            Calendar.MONDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY ->
                Triple("Ida (Left Nostril • Moon)", "Moon / Jupiter / Venus", "Calm study, art, kindness, planning & friendships")
            else ->
                Triple("Pingala (Right Nostril • Sun)", "Sun / Mars / Saturn", "Active sports, hard tasks, bold steps & clearing clutter")
        }
        val dayName = WEEKLY_COLORS.getOrElse((dow + 5) % 7) { WEEKLY_COLORS.first() }.day
        val syll = NAKSHATRA_SYLLABLES[nakshatra] ?: "Om / Sa / Ga / Ma"
        return SwaraGuide(
            weekday = dayName,
            activeSwara = dayMeta.first,
            rulingPlanet = dayMeta.second,
            bestFor = dayMeta.third,
            nakshatraSyllable = syll,
            soundPractice = "Take 5 gentle nose breaths before starting. Hum softly on the exhale to calm your nervous system."
        )
    }

    /**
     * Casts a genuine Horary (Prashna) chart for the exact current moment & user location.
     */
    fun castLivePrashna(
        question: String,
        referenceProfile: BirthProfile?
    ): PrashnaAnswer {
        val now = Calendar.getInstance()
        val city = referenceProfile?.cityName ?: "New Delhi"
        val lat = referenceProfile?.latitude ?: 28.6139
        val lon = referenceProfile?.longitude ?: 77.2090
        val tz = referenceProfile?.timezoneOffsetHours ?: (now.timeZone.getOffset(now.timeInMillis) / 3_600_000.0)
        val nowProfile = BirthProfile(
            id = 0L,
            fullName = "Prashna Now",
            year = now.get(Calendar.YEAR),
            month = now.get(Calendar.MONTH) + 1,
            day = now.get(Calendar.DAY_OF_MONTH),
            hour = now.get(Calendar.HOUR_OF_DAY),
            minute = now.get(Calendar.MINUTE),
            timezoneOffsetHours = tz,
            latitude = lat,
            longitude = lon,
            cityName = city
        )
        val report = VedicAstrologyEngine.analyze(nowProfile)
        val lagnaLord = SIGN_LORDS[report.lagnaSignIndex]
        val av = report.ashtakavargaReport ?: AshtakavargaEngine.compute(report.planets, report.lagnaSignIndex)
        val h1 = av.savHouseBindus.getOrElse(0) { 28 }
        val h11 = av.savHouseBindus.getOrElse(10) { 28 }
        val score = (((h1 + h11) / 2.0) * 2.7 + 12).roundToInt().coerceIn(50, 96)
        val (verdict, advice) = when {
            score >= 82 -> "Bright Green Light" to "Momentum looks warm and supportive — take one confident step forward today!"
            score >= 70 -> "Steady Progress" to "Good energy with calm planning. Double-check details and ask a trusted helper."
            else -> "Pause & Prepare" to "Wait a little or gather one more fact before rushing — patience brings a cleaner win."
        }
        val ts = "${nowProfile.formattedDate()} ${nowProfile.formattedTime()} ($city)"
        return PrashnaAnswer(
            question = question.ifBlank { "What does the present moment favor?" },
            castTimestamp = ts,
            prashnaLagna = report.lagnaSignName,
            moonSign = report.moonSign,
            moonNakshatra = "${report.janmaNakshatra} P${report.janmaPada}",
            favorabilityScore = score,
            verdictLabel = verdict,
            kidAnswer = advice,
            whyChartSaysSo = "Prashna Lagna is ${report.lagnaSignName} (lord $lagnaLord, $h1 pts) with Moon in ${report.moonSign} (${report.janmaNakshatra} P${report.janmaPada}) and 11th house gains at $h11 pts.",
            simpleRemedy = PLANET_REMEDIES[lagnaLord]?.habit ?: "Take 5 slow breaths and act kindly."
        )
    }

    /**
     * Interactive Nail Science (Nakha Samudrika) analyzer — purely traditional
     * elemental/personality & gentle nail-hygiene reflection (non-medical!).
     */
    fun analyzeNails(shape: String, tint: String, halfMoon: String): NailReading {
        val (element, planet, hint) = when (shape) {
            "Square / Broad" -> Triple("Earth", "Saturn", "Steady, practical builder who finishes real projects reliably.")
            "Long / Oval" -> Triple("Air", "Mercury", "Curious thinker, creative communicator & quick learner.")
            "Round / Fan" -> Triple("Water", "Moon", "Warm-hearted listener, empathetic friend & imaginative artist.")
            else -> Triple("Fire", "Sun / Mars", "Energetic starter, brave explorer & natural motivator.")
        }
        val tintNote = when (tint) {
            "Soft Pink" -> "Traditionally linked with bright balanced energy."
            "Pale / Light" -> "Traditionally suggests resting well, warm meals & staying hydrated."
            else -> "Traditionally suggests gentle warmth, fresh greens & regular hydration."
        }
        val lunulaNote = when (halfMoon) {
            "Clear Half-Moons" -> "Visible lunulas traditionally pair with lively active curiosity."
            else -> "Subtle lunulas traditionally reflect calm pacing — prioritize great sleep."
        }
        val meta = PLANET_REMEDIES[planet.substringBefore(" /")] ?: PLANET_REMEDIES.getValue("Mercury")
        return NailReading(
            element = element,
            rulerPlanet = planet,
            headline = "$shape Nails • $element Element ($planet)",
            personalityHint = "$hint $tintNote $lunulaNote",
            wellnessCareTip = "Keep nails clean, trimmed gently, moisturize hands, drink water, and eat colorful fruits/veggies. (Traditional Samudrika observation — see a doctor for any sudden real health change.)",
            colorAndRemedy = "Lucky shades: ${meta.colors.joinToString(", ")} • Daily habit: ${meta.habit}"
        )
    }

    // Small helper to avoid importing AshtakavargaEngine redundantly
    private fun VastuZone(
        direction: String,
        sanskrit: String,
        ruler: String,
        roomOrUse: String,
        colorHint: String,
        tip: String
    ): VastuZone = VastuZone(direction, sanskrit, ruler, roomOrUse, colorHint, tip, false)
}
