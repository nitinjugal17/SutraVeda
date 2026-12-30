package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.model.PlanetPlacement
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.floor

/**
 * Authentic, mathematically reproducible Nadi Astrology engine collating:
 * 1. Deva Keralam / Chandra Kala Nadi 150 Nadi Amshas (D150 = 12' + Poorva/Uttara 6' halves)
 *    with exact Chara (forward 1->150), Sthira (reverse 150->1), & Dwiswabhava (76->150->1->75) ordering.
 * 2. Bhrigu Nandi Nadi (BNN — R.G. Rao classical method): 1-5-9 elemental trines ordered by degree,
 *    2nd/12th Kartari enclosure, retrograde backward-sign influence, Jeeva/Karma anchors,
 *    classical pairwise combinations & Jupiter (12y) / Saturn (30y) life-cycle progression.
 * 3. Nakshatra Nadi (Stellar 12-house event combinations): 2-7-11 Marriage, 2-6-10-11 Career,
 *    2-7-10-11 Business, 4-9-11 Education, 3-9-12 Travel, 4-11-12 Property, 2-6-11 Wealth, 1-5-11 Vitality.
 * 4. Traditional Vaitheeswaran Koil / Agastya 16 Kandams (Chapters 1–12 + Shanti, Diksha, Aushadha, Gnana).
 * 5. Classical 108-category Angushta Rekha thumbprint taxonomy (Right=Male/Surya, Left=Female/Chandra).
 * 6. Muhurtha Chintamani 27-Nakshatra Adi/Madhya/Antya Nadi table & Nadi Dosha cancellation (Parihara).
 */
object NadiAstrologyEngine {

    private val SIGNS = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )

    private val SIGN_LORDS = listOf(
        "Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury",
        "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter"
    )

    /**
     * Complete 150 Nadi Amsha names from Deva Keralam / Chandra Kala Nadi
     * (standard R. Santhanam / C.S. Patel recension). Index 0 = #1 Vasudha, 149 = #150 Parameshwari.
     */
    val NADI_AMSHA_NAMES_150: List<String> = listOf(
        "Vasudha", "Vaishnavi", "Brahmi", "Kalakoota", "Shankari",
        "Sadaakari", "Sama", "Saumya", "Sura", "Maya",
        "Manohara", "Madhavi", "Manjuswana", "Ghora", "Kumbhini",
        "Kutila", "Prabha", "Para", "Payaswini", "Mala",
        "Jagati", "Jarjhara", "Dhruva", "Musala", "Mudgara",
        "Pasa", "Champaka", "Damini", "Mahi", "Kalusha",
        "Kamala", "Kantha", "Kaala", "Karikara", "Kshama",
        "Durdhara", "Durbhaga", "Viswa", "Visirna", "Vihwala",
        "Vikata", "Anila", "Aavila", "Bhima", "Vidruma",
        "Sukhada", "Snigdha", "Sodara", "Surasundari", "Amrutaprasini",
        "Amrithaplavini", "Kamadrukkara-Veerini", "Gahwara", "Karaveerani", "Kundini",
        "Vishakhya", "Raudra", "Vishanaasini", "Nirmada", "Vishavinaasini",
        "Seethala", "Nimna", "Preeta", "Priyavivardhani", "Priyavaasini",
        "Manaadha", "Maanaghna", "Chitra", "Chitrini", "Chiranjeevani",
        "Virupa", "Gadahara", "Naala", "Nalini", "Nirmala",
        "Sadamritamsukala", "Chapala", "Saankura", "Trailokyamohanakari", "Mahaamaari",
        "Suseethala", "Sumatha", "Suprabha", "Sobha", "Sobhana",
        "Mahamaya", "Shivada", "Shiva", "Nishachari", "Kunjarakriti",
        "Nirvrthi", "Aindra", "Nigatha", "Swaaha", "Saara",
        "Swara", "Samaga", "Vahni", "Samada", "Preeta (II)",
        "Sama (II)", "Rakshajalaaplava", "Viswambhara", "Vaaruni", "Kumari",
        "Madira", "Kokila", "Maitri", "Kunjarakrithi (II)", "Haarini",
        "Indira", "Swaatha", "Marut", "Swadha", "Dhananjaya",
        "Dhanakari", "Preetha (II)", "Dhanada", "Yakshi", "Kachchapa",
        "Ambuja", "Achalaprabha", "Maamshaani", "Shoolini", "Madhura",
        "Raudri", "Maitri (II)", "Shiva (II)", "Shivakari", "Kala",
        "Kunda", "Mukunda", "Bharata", "Harita", "Kadalee",
        "Smara", "Kandala", "Kokila (II)", "Paapa", "Kaamini",
        "Kalashodbhava", "Veeraprasoo", "Sangara", "Shatayajna", "Shataavari",
        "Prahvi", "Paatalini", "Naaga", "Pankaja", "Parameshwari"
    )

    // Muhurtha Chintamani exact 27-Nakshatra Adi / Madhya / Antya mapping
    val ADI_NAKSHATRAS: Set<String> = setOf(
        "Ashwini", "Ardra", "Punarvasu", "Uttara Phalguni", "Hasta",
        "Jyeshtha", "Mula", "Shatabhisha", "Purva Bhadrapada"
    )
    val MADHYA_NAKSHATRAS: Set<String> = setOf(
        "Bharani", "Mrigashira", "Pushya", "Purva Phalguni", "Chitra",
        "Anuradha", "Purva Ashadha", "Dhanishta", "Uttara Bhadrapada"
    )
    val ANTYA_NAKSHATRAS: Set<String> = setOf(
        "Krittika", "Rohini", "Ashlesha", "Magha", "Swati",
        "Vishakha", "Uttara Ashadha", "Shravana", "Revati"
    )

    private val BNN_KARAKA_ROLES: Map<String, String> = mapOf(
        "Jupiter" to "Jeeva (Self / Life Force / Wisdom)",
        "Saturn" to "Karma (Career / Action / Craft)",
        "Sun" to "Father / Authority / Soul Spark",
        "Moon" to "Mother / Mind / Change & Travel",
        "Mars" to "Siblings / Land / Energy / Husband*",
        "Mercury" to "Education / Trade / Analytics / Speech",
        "Venus" to "Wife* / Wealth / Luxury / Harmony",
        "Rahu" to "Foreign / Tech / Scale / Ambition",
        "Ketu" to "Research / Detachment / Roots / Moksha"
    )

    private val BNN_PAIR_MEANINGS: Map<Pair<String, String>, String> = mapOf(
        ("Jupiter" to "Saturn") to "Dharma-Karma Yoga: advisory, finance, law, teaching, engineering leadership & steady career climb.",
        ("Jupiter" to "Mars") to "Energy meets wisdom: technical leadership, medical/engineering fields, courage & principled action.",
        ("Jupiter" to "Venus") to "Classic Dhana Yoga: material comfort, teaching/arts, gracious hospitality & supportive married life.",
        ("Jupiter" to "Mercury") to "Vidya-Budhi alignment: consulting, writing, accounting, research, analytics & sharp mentorship.",
        ("Jupiter" to "Rahu") to "Expansive global vision: multinational tech, big ambitions & unconventional wisdom — stay grounded.",
        ("Jupiter" to "Ketu") to "Intuitive sage signature: philosophy, astrology, deep research & peaceful inner clarity.",
        ("Saturn" to "Mars") to "Hands-on grit: machinery, real estate, construction, defense, hardware or athletic execution.",
        ("Saturn" to "Venus") to "Artisan prosperity: design, media, luxury goods, finance, beauty or working with creative teams.",
        ("Saturn" to "Mercury") to "Systems & commerce: software, accounting, data analysis, publishing & business operations.",
        ("Saturn" to "Rahu") to "Mega-scale industry: global corporations, software, aviation, innovation & rapid unconventional shifts.",
        ("Saturn" to "Ketu") to "Deep specialist: debugging, auditing, isolated focus, R&D & periodic desire for career freedom.",
        ("Mars" to "Mercury") to "Sharp logic & math: coding, engineering, surgical precision & brisk commercial decision-making.",
        ("Mars" to "Venus") to "Magnetic passion: design aesthetics, real-estate comfort, creativity & lively romance.",
        ("Mars" to "Rahu") to "High-voltage tech: electronics, robotics, fast invention — pause 5 breaths to avoid impulsiveness.",
        ("Mars" to "Ketu") to "Precision troubleshooter: surgery, deep debugging, martial focus & fierce problem solving.",
        ("Mercury" to "Venus") to "Persuasive artistry: marketing, UX/design, music, diplomacy, finance & charming communication.",
        ("Mercury" to "Rahu") to "Out-of-the-box mind: AI, internet ventures, multilingual trade & multiple study tracks.",
        ("Mercury" to "Ketu") to "Analytical investigator: statistics, cryptography, occult/shastra research & concise speech."
    )

    data class NadiAmshaEntry(
        val body: String,
        val signName: String,
        val degreeInSign: Double,
        val modality: String, // Chara / Sthira / Dwiswabhava
        val amshaNumber: Int, // 1..150
        val amshaName: String,
        val bhagaHalf: String, // "Poorva Bhaga (0–6')" or "Uttara Bhaga (6–12')"
        val subRangeLabel: String,
        val arcNote: String
    )

    data class BnnTrineAnalysis(
        val element: String,
        val signsLabel: String,
        val directionLabel: String,
        val orderedPlanets: List<String>, // strictly sorted by degreeInSign
        val retrogradeLinks: List<String>,
        val keyCombinations: List<String>
    )

    data class BnnPlanetEnclosure(
        val planet: String,
        val karakaRole: String,
        val signName: String,
        val degreeInSign: Double,
        val isRetrograde: Boolean,
        val behind12thPlanets: List<String>,
        val ahead2ndPlanets: List<String>,
        val retrogradePrevSignNote: String?
    )

    data class BnnCycleWindow(
        val ageRange: String,
        val cycleName: String,
        val activatedSign: String,
        val triggeredPlanets: List<String>,
        val theme: String,
        val isCurrent: Boolean
    )

    data class NakshatraNadiEvent(
        val eventName: String,
        val emoji: String,
        val requiredHouses: List<Int>,
        val obstacleHouses: List<Int>,
        val activeSupportHits: List<Int>,
        val activeObstacleHits: List<Int>,
        val score: Int,
        val verdict: String,
        val explanation: String
    )

    data class NadiKandam(
        val number: Int,
        val title: String,
        val tamilSanskritTag: String,
        val category: String, // "Core (1–12)" or "Special Remedial (13–16)"
        val traditionalScope: String,
        val liveInsight: String,
        val gentleRemedy: String
    )

    data class ThumbprintFamily(
        val id: String,
        val name: String,
        val englishPattern: String,
        val categoryRange: String,
        val countIn108: Int,
        val symbolicMeaning: String,
        val archiveGuidance: String
    )

    data class NadiDoshaResult(
        val primaryNakshatra: String,
        val primaryNadi: String, // Adi / Madhya / Antya
        val primaryDosha: String, // Vata / Pitta / Kapha
        val memberName: String,
        val memberNakshatra: String,
        val memberNadi: String,
        val pointsOutOf8: Int,
        val hasDosha: Boolean,
        val isCancelled: Boolean,
        val cancellationReason: String?,
        val verdictText: String
    )

    data class NadiFullReport(
        val lagnaAmsha: NadiAmshaEntry,
        val planetAmshas: List<NadiAmshaEntry>,
        val bnnTrines: List<BnnTrineAnalysis>,
        val bnnEnclosures: List<BnnPlanetEnclosure>,
        val bnnCycles: List<BnnCycleWindow>,
        val nakshatraNadiEvents: List<NakshatraNadiEvent>,
        val kandams16: List<NadiKandam>,
        val birthNadiGroup: String,
        val birthAyurvedicDosha: String,
        val thumbprintFamilies: List<ThumbprintFamily>,
        val transparencyNote: String
    ) {
        fun toJson(): JSONObject = JSONObject().apply {
            put("system", "Nadi Jyotisha (Deva Keralam D150 + Bhrigu Nandi Nadi + Nakshatra Nadi + 16 Kandams)")
            put("birth_nadi_group", "$birthNadiGroup ($birthAyurvedicDosha)")
            put("lagna_d150", JSONObject().apply {
                put("amsha_number", lagnaAmsha.amshaNumber)
                put("amsha_name", lagnaAmsha.amshaName)
                put("bhaga_half", lagnaAmsha.bhagaHalf)
                put("modality", lagnaAmsha.modality)
                put("sign", lagnaAmsha.signName)
                put("degree_in_sign", String.format(Locale.US, "%.3f", lagnaAmsha.degreeInSign).toDouble())
            })
            put("planet_d150", JSONArray().apply {
                planetAmshas.forEach { a ->
                    put(JSONObject().apply {
                        put("planet", a.body)
                        put("sign", a.signName)
                        put("amsha_number", a.amshaNumber)
                        put("amsha_name", a.amshaName)
                        put("bhaga_half", a.bhagaHalf)
                    })
                }
            })
            put("bnn_trines", JSONArray().apply {
                bnnTrines.forEach { t ->
                    put(JSONObject().apply {
                        put("element", t.element)
                        put("signs", t.signsLabel)
                        put("ordered_planets", JSONArray(t.orderedPlanets))
                        put("combinations", JSONArray(t.keyCombinations))
                    })
                }
            })
            put("nakshatra_nadi_events", JSONArray().apply {
                nakshatraNadiEvents.forEach { e ->
                    put(JSONObject().apply {
                        put("event", e.eventName)
                        put("formula", e.requiredHouses.joinToString("-"))
                        put("score", e.score)
                        put("verdict", e.verdict)
                    })
                }
            })
            put("kandams_count", kandams16.size)
            put("transparency_note", transparencyNote)
        }
    }

    val THUMBPRINT_FAMILIES: List<ThumbprintFamily> = listOf(
        ThumbprintFamily("chakra", "Chakra Rekha", "Concentric Whorl / Spiral", "Categories 1–24", 24, "Focused will, leadership, spiritual magnetism & self-directed karma.", "Traditionally mapped first inside Surya (right) / Chandra (left) whorl bundles."),
        ThumbprintFamily("shankha", "Shankha Rekha", "Conch / Ulnar & Radial Loops", "Categories 25–54", 30, "Expressive wisdom, adaptability, teaching & auspicious connections.", "Most common major Nadi family — refined using core count & tiny ridge forks."),
        ThumbprintFamily("padma", "Padma / Shukti", "Lotus / Tented Arch & Petal", "Categories 55–72", 18, "Intuitive grace, artistic refinement, protective ethics & calm resilience.", "Rare archive section; readers inspect base arch curvature closely."),
        ThumbprintFamily("matsya", "Matsya Rekha", "Fish / Composite Twin Loop", "Categories 73–88", 16, "Dual-talent versatility, travel, business acumen & emotional depth.", "Identified by two interlocking flow cores resembling twin fish."),
        ThumbprintFamily("villu", "Villu / Dhanusha", "Bow / Plain Low Arch", "Categories 89–98", 10, "Steady grounded builder, loyal heart, practical endurance & calm pacing.", "Categorized by smooth sweeping horizon lines without sharp central loops."),
        ThumbprintFamily("vajra", "Vajra / Dhwaja", "Peacock-Eye / Flag Mixed", "Categories 99–108", 10, "Sharp analytical mind, courage under tests & strong spiritual protection.", "Checked last via rare triradius / delta intersections near the thumb center.")
    )

    fun analyze(profile: BirthProfile?, report: JyotishReport): NadiFullReport {
        val lagnaDegInSign = ((report.lagnaDegree % 30.0) + 30.0) % 30.0
        val lagnaAmsha = computeNadiAmsha("Lagna", report.lagnaSignIndex, lagnaDegInSign)
        val planetAmshas = report.planets.map { p ->
            computeNadiAmsha(p.name, p.signIndex, p.degreeInSign)
        }

        val bnnTrines = buildBnnTrines(report.planets)
        val bnnEnclosures = buildBnnEnclosures(report.planets)
        val bnnCycles = buildBnnCycles(profile, report.planets)
        val events = computeNakshatraNadiEvents(report)
        val kandams = build16Kandams(report, bnnEnclosures, events)
        val (nadiGrp, dosha) = nakshatraToNadi(report.janmaNakshatra)

        return NadiFullReport(
            lagnaAmsha = lagnaAmsha,
            planetAmshas = planetAmshas,
            bnnTrines = bnnTrines,
            bnnEnclosures = bnnEnclosures,
            bnnCycles = bnnCycles,
            nakshatraNadiEvents = events,
            kandams16 = kandams,
            birthNadiGroup = nadiGrp,
            birthAyurvedicDosha = dosha,
            thumbprintFamilies = THUMBPRINT_FAMILIES,
            transparencyNote = "This engine computes authentic, reproducible mathematical Nadi systems (Deva Keralam D150, Bhrigu Nandi Nadi, Nakshatra Nadi, and Muhurtha Chintamani Adi/Madhya/Antya). Actual physical palm-leaf manuscripts (Olai Chuvadi) reside exclusively in physical libraries such as Vaitheeswaran Koil — no app can fabricate a genuine thumbprint-matched leaf from the cloud."
        )
    }

    /**
     * Exact Deva Keralam / Chandra Kala Nadi D150 calculation:
     * - Chara (Movable: Ari/Can/Lib/Cap): 1 -> 150 forward
     * - Sthira (Fixed: Tau/Leo/Sco/Aqu): 150 -> 1 reverse
     * - Dwiswabhava (Dual: Gem/Vir/Sag/Pis): 76 -> 150 (15°..30°), wrapping 1 -> 75 (0°..15°)
     * Each 12' (0.2°) Nadi Amsha splits into Poorva (0–6') and Uttara (6–12') Bhaga.
     */
    fun computeNadiAmsha(body: String, signIndex: Int, degInSignRaw: Double): NadiAmshaEntry {
        val safeSign = ((signIndex % 12) + 12) % 12
        val deg = degInSignRaw.coerceIn(0.0, 29.99999)
        val rawPart = floor(deg / 0.2).toInt().coerceIn(0, 149) // 0..149 (12' slots)
        val insidePart = deg - (rawPart * 0.2)
        val isPoorva = insidePart < 0.1 // < 6 arc-minutes

        val modality = when (safeSign % 3) {
            0 -> "Chara (Movable)"
            1 -> "Sthira (Fixed)"
            else -> "Dwiswabhava (Dual)"
        }

        // Exact Deva Keralam rule:
        // Chara (Movable): 1..150 forward; Sthira (Fixed): 150..1 reverse;
        // Dwiswabhava (Dual): 15°..30° runs 76..150, wrapping 0°..15° as 1..75.
        val correctedNum = when (safeSign % 3) {
            0 -> rawPart + 1
            1 -> 150 - rawPart
            else -> if (rawPart >= 75) (rawPart - 75) + 76 else rawPart + 1
        }
        val name = NADI_AMSHA_NAMES_150[(correctedNum - 1).coerceIn(0, 149)]
        val startMin = rawPart * 12
        val endMin = startMin + 12
        val subRange = "${startMin / 60}°${String.format(Locale.US, "%02d", startMin % 60)}'–${endMin / 60}°${String.format(Locale.US, "%02d", endMin % 60)}'"
        val bhagaHalf = if (isPoorva) "Poorva Bhaga (first 6')" else "Uttara Bhaga (second 6')"
        val arcNote = "12' slot #$correctedNum of 150 • ${if (safeSign % 3 == 0) "forward from 0°" else if (safeSign % 3 == 1) "reverse from 30°" else "starts at 15° (#76→150, then 1→75)"}"

        return NadiAmshaEntry(
            body = body,
            signName = SIGNS[safeSign],
            degreeInSign = deg,
            modality = modality,
            amshaNumber = correctedNum,
            amshaName = name,
            bhagaHalf = bhagaHalf,
            subRangeLabel = subRange,
            arcNote = arcNote
        )
    }

    fun nakshatraToNadi(nakshatraRaw: String): Pair<String, String> {
        val clean = nakshatraRaw.substringBefore(" P").trim()
        return when {
            ADI_NAKSHATRAS.any { clean.contains(it, ignoreCase = true) } -> "Adi Nadi" to "Vata"
            MADHYA_NAKSHATRAS.any { clean.contains(it, ignoreCase = true) } -> "Madhya Nadi" to "Pitta"
            ANTYA_NAKSHATRAS.any { clean.contains(it, ignoreCase = true) } -> "Antya Nadi" to "Kapha"
            else -> "Madhya Nadi" to "Pitta"
        }
    }

    /**
     * Exact Ashtakoota Nadi Koota & Muhurtha Chintamani Nadi Dosha cancellation check.
     */
    fun checkNadiCompatibility(
        primary: JyotishReport,
        memberName: String,
        member: JyotishReport
    ): NadiDoshaResult {
        val (pNadi, pDosha) = nakshatraToNadi(primary.janmaNakshatra)
        val (mNadi, mDosha) = nakshatraToNadi(member.janmaNakshatra)
        val pNak = primary.janmaNakshatra.substringBefore(" P").trim()
        val mNak = member.janmaNakshatra.substringBefore(" P").trim()

        if (pNadi != mNadi) {
            return NadiDoshaResult(
                primaryNakshatra = "${pNak} P${primary.janmaPada}",
                primaryNadi = pNadi,
                primaryDosha = pDosha,
                memberName = memberName,
                memberNakshatra = "${mNak} P${member.janmaPada}",
                memberNadi = mNadi,
                pointsOutOf8 = 8,
                hasDosha = false,
                isCancelled = false,
                cancellationReason = null,
                verdictText = "Full 8/8 Nadi Koota! Complementary constitutions ($pDosha + $mDosha)."
            )
        }

        // Same Nadi -> check classical Muhurtha Chintamani Parihara rules
        val pLord = SIGN_LORDS.getOrElse(signIdx(primary.moonSign)) { "Sun" }
        val mLord = SIGN_LORDS.getOrElse(signIdx(member.moonSign)) { "Moon" }
        val reason = when {
            primary.moonSign.equals(member.moonSign, ignoreCase = true) && !pNak.equals(mNak, ignoreCase = true) ->
                "Cancelled (Same Rashi ${primary.moonSign}, different Nakshatras $pNak vs $mNak)."
            pNak.equals(mNak, ignoreCase = true) && !primary.moonSign.equals(member.moonSign, ignoreCase = true) ->
                "Cancelled (Same Nakshatra $pNak, different Moon Rashis ${primary.moonSign} vs ${member.moonSign})."
            pNak.equals(mNak, ignoreCase = true) && primary.janmaPada != member.janmaPada ->
                "Mitigated/Cancelled (Same Nakshatra $pNak, different Padas P${primary.janmaPada} vs P${member.janmaPada})."
            pLord == mLord ->
                "Mitigated (Same Moon-sign lord $pLord harmonizes shared $pNadi)."
            else -> null
        }

        return NadiDoshaResult(
            primaryNakshatra = "${pNak} P${primary.janmaPada}",
            primaryNadi = pNadi,
            primaryDosha = pDosha,
            memberName = memberName,
            memberNakshatra = "${mNak} P${member.janmaPada}",
            memberNadi = mNadi,
            pointsOutOf8 = if (reason != null) 8 else 0,
            hasDosha = true,
            isCancelled = reason != null,
            cancellationReason = reason,
            verdictText = if (reason != null) {
                "Nadi Dosha neutralized — $reason"
            } else {
                "Same $pNadi ($pDosha + $mDosha) — balance via complementary lifestyle habits & chart-wide synastry."
            }
        )
    }

    private fun buildBnnTrines(planets: List<PlanetPlacement>): List<BnnTrineAnalysis> {
        val groups = listOf(
            Triple("Fire (Agni)", "Aries • Leo • Sagittarius", "East • Dharma & Initiative") to setOf(0, 4, 8),
            Triple("Earth (Prithvi)", "Taurus • Virgo • Capricorn", "South • Craft & Stability") to setOf(1, 5, 9),
            Triple("Air (Vayu)", "Gemini • Libra • Aquarius", "West • Ideas & Networks") to setOf(2, 6, 10),
            Triple("Water (Jala)", "Cancer • Scorpio • Pisces", "North • Emotion & Wisdom") to setOf(3, 7, 11)
        )
        return groups.map { (meta, signs) ->
            val inTrine = planets.filter { it.signIndex in signs }.sortedBy { it.degreeInSign }
            val orderedLabels = inTrine.map { p ->
                "${p.name} (${String.format(Locale.US, "%.1f", p.degreeInSign)}° ${p.signName.take(3)}${if (p.isRetrograde) " Rx" else ""})"
            }
            val combos = mutableListOf<String>()
            for (i in 0 until inTrine.size) {
                for (j in i + 1 until inTrine.size) {
                    val a = inTrine[i].name
                    val b = inTrine[j].name
                    val meaning = BNN_PAIR_MEANINGS[a to b] ?: BNN_PAIR_MEANINGS[b to a]
                    if (meaning != null) combos.add("$a + $b: $meaning")
                }
            }
            val retroLinks = inTrine.filter { it.isRetrograde }.map { p ->
                val prevSign = SIGNS[(p.signIndex + 11) % 12]
                val prevPlanets = planets.filter { it.signIndex == (p.signIndex + 11) % 12 }.map { it.name }
                "${p.name} (Rx) links backward to $prevSign" + if (prevPlanets.isNotEmpty()) " (${prevPlanets.joinToString(", ")})" else ""
            }
            BnnTrineAnalysis(meta.first, meta.second, meta.third, orderedLabels, retroLinks, combos)
        }
    }

    private fun buildBnnEnclosures(planets: List<PlanetPlacement>): List<BnnPlanetEnclosure> {
        val coreOrder = listOf("Jupiter", "Saturn", "Sun", "Moon", "Mars", "Mercury", "Venus", "Rahu", "Ketu")
        return coreOrder.mapNotNull { name ->
            val p = planets.firstOrNull { it.name == name } ?: return@mapNotNull null
            val behind = planets.filter { it.signIndex == (p.signIndex + 11) % 12 }.map { it.name }
            val ahead = planets.filter { it.signIndex == (p.signIndex + 1) % 12 }.map { it.name }
            val retroNote = if (p.isRetrograde) {
                "Retrograde (Vakri): casts 50% primary influence backward into ${SIGNS[(p.signIndex + 11) % 12]}."
            } else null
            BnnPlanetEnclosure(
                planet = p.name,
                karakaRole = BNN_KARAKA_ROLES[p.name] ?: p.name,
                signName = p.signName,
                degreeInSign = p.degreeInSign,
                isRetrograde = p.isRetrograde,
                behind12thPlanets = behind,
                ahead2ndPlanets = ahead,
                retrogradePrevSignNote = retroNote
            )
        }
    }

    private fun buildBnnCycles(profile: BirthProfile?, planets: List<PlanetPlacement>): List<BnnCycleWindow> {
        val birthYear = profile?.year ?: 1994
        val nowYear = Calendar.getInstance().get(Calendar.YEAR)
        val currentAge = (nowYear - birthYear).coerceIn(0, 95)
        val jupSign = planets.firstOrNull { it.name == "Jupiter" }?.signIndex ?: 0
        val satSign = planets.firstOrNull { it.name == "Saturn" }?.signIndex ?: 9

        // Build 6 key BNN Jupiter 12-year & Saturn 30-year life phases
        val spans = listOf(
            Triple(0, 12, "Jupiter Cycle 1 (Roots & Early Learning)"),
            Triple(12, 24, "Jupiter Cycle 2 (Education & Identity)"),
            Triple(24, 36, "Jupiter Cycle 3 + 1st Saturn Return (Career & Marriage)"),
            Triple(36, 48, "Jupiter Cycle 4 (Leadership & Assets)"),
            Triple(48, 60, "Jupiter Cycle 5 + 2nd Saturn Return (Mastery & Wisdom)"),
            Triple(60, 72, "Jupiter Cycle 6 (Mentorship & Legacy)")
        )
        return spans.mapIndexed { idx, (startAge, endAge, label) ->
            val activeSignIdx = (jupSign + (idx * 2)) % 12
            val trineSet = setOf(activeSignIdx, (activeSignIdx + 4) % 12, (activeSignIdx + 8) % 12)
            val trig = planets.filter { it.signIndex in trineSet }.map { it.name }
            val theme = when (idx) {
                0 -> "Family foundation, school curiosity & early habits around ${SIGNS[activeSignIdx]}."
                1 -> "Skill building, friendships & expanding worldview."
                2 -> "Career anchoring (Saturn near ${SIGNS[satSign]}), partnerships & major decisions."
                3 -> "Authority, teaching, financial structure & supporting family."
                4 -> "Refining legacy, calm priorities & mentoring younger builders."
                else -> "Wisdom, spiritual depth, storytelling & joyful contribution."
            }
            BnnCycleWindow(
                ageRange = "Age $startAge–$endAge",
                cycleName = label,
                activatedSign = SIGNS[activeSignIdx],
                triggeredPlanets = trig,
                theme = theme,
                isCurrent = currentAge in startAge until endAge
            )
        }
    }

    private fun computeNakshatraNadiEvents(report: JyotishReport): List<NakshatraNadiEvent> {
        val lagnaIdx = report.lagnaSignIndex
        // Map each planet to its signified houses: occupied house + owned houses
        fun ownedHouses(planetName: String): List<Int> =
            (1..12).filter { h -> SIGN_LORDS[(lagnaIdx + h - 1) % 12] == planetName }

        val activeLords = listOfNotNull(
            report.planets.firstOrNull { it.name == report.currentMahadasha },
            report.planets.firstOrNull { it.name == report.currentAntardasha }
        )

        val signifiedHouses = mutableSetOf<Int>()
        activeLords.forEach { p ->
            signifiedHouses.add(p.house)
            signifiedHouses.addAll(ownedHouses(p.name))
            val starLord = report.planets.firstOrNull { it.name == p.nakshatraLord }
            if (starLord != null) {
                signifiedHouses.add(starLord.house)
                signifiedHouses.addAll(ownedHouses(starLord.name))
            }
        }
        // Fallback if nodes lack lordship
        if (signifiedHouses.isEmpty()) signifiedHouses.addAll(listOf(1, 5, 9, 10))

        data class Spec(val name: String, val emoji: String, val req: List<Int>, val obs: List<Int>, val note: String)
        val specs = listOf(
            Spec("Marriage & Family Union", "💍", listOf(2, 7, 11), listOf(1, 6, 10), "2 (family), 7 (partner), 11 (harmony & fulfillment)."),
            Spec("Career (Salaried Job)", "💼", listOf(2, 6, 10, 11), listOf(5, 9, 12), "2 (income), 6 (service), 10 (status), 11 (gains)."),
            Spec("Business & Trade", "📈", listOf(2, 7, 10, 11), listOf(6, 8, 12), "2 (cash flow), 7 (clients/trade), 10 (brand), 11 (profit)."),
            Spec("Education & Degrees", "🎓", listOf(4, 9, 11), listOf(6, 8, 12), "4 (schooling), 9 (higher study), 11 (exam success)."),
            Spec("Foreign & Long Travel", "✈️", listOf(3, 9, 12), listOf(2, 4, 11), "3 (movement), 9 (long distance), 12 (distant lands)."),
            Spec("Property & Home Asset", "🏠", listOf(4, 11, 12), listOf(3, 8, 10), "4 (property), 11 (acquisition), 12 (registration/spend)."),
            Spec("Wealth Accumulation", "💰", listOf(2, 6, 11), listOf(5, 8, 12), "2 (savings), 6 (steady inflow), 11 (gains)."),
            Spec("Vitality & Recovery", "🌿", listOf(1, 5, 11), listOf(6, 8, 12), "1 (body), 5 (restoration), 11 (recovery energy).")
        )

        return specs.map { sp ->
            val supHits = sp.req.filter { it in signifiedHouses }
            val obsHits = sp.obs.filter { it in signifiedHouses }
            val raw = 48 + (supHits.size * 15) - (obsHits.size * 6)
            val score = raw.coerceIn(45, 96)
            val verdict = when {
                score >= 82 -> "Strongly Activated"
                score >= 68 -> "Supportive Window"
                else -> "Mixed / Steady Effort"
            }
            NakshatraNadiEvent(
                eventName = sp.name,
                emoji = sp.emoji,
                requiredHouses = sp.req,
                obstacleHouses = sp.obs,
                activeSupportHits = supHits,
                activeObstacleHits = obsHits,
                score = score,
                verdict = verdict,
                explanation = "${sp.note} Active ${report.currentMahadasha}–${report.currentAntardasha} stellar chain activates ${if (supHits.isEmpty()) "none directly yet" else "H${supHits.joinToString(", H")}"}."
            )
        }
    }

    private fun build16Kandams(
        report: JyotishReport,
        enclosures: List<BnnPlanetEnclosure>,
        events: List<NakshatraNadiEvent>
    ): List<NadiKandam> {
        fun houseSign(h: Int) = SIGNS[(report.lagnaSignIndex + h - 1) % 12]
        fun planetsIn(h: Int) = report.planets.filter { it.house == h }.map { it.name }.ifEmpty { listOf("lord ${SIGN_LORDS[(report.lagnaSignIndex + h - 1) % 12]}") }.joinToString(", ")
        val jup = enclosures.firstOrNull { it.planet == "Jupiter" }
        val sat = enclosures.firstOrNull { it.planet == "Saturn" }
        val marriageEv = events.firstOrNull { it.eventName.startsWith("Marriage") }
        val careerEv = events.firstOrNull { it.eventName.startsWith("Career") }

        return listOf(
            NadiKandam(1, "General Kandam", "Pothu Kandam", "Core (1–12)", "Starting overview of life path, identity & summary of all 12 houses.", "${report.lagnaSignName} Rising • ${report.moonSign} Moon • ${report.janmaNakshatra} P${report.janmaPada}. Jeeva (Jupiter) sits in ${jup?.signName ?: "your chart"}.", "Stay grounded in your core strengths during ${report.currentMahadasha} Dasha."),
            NadiKandam(2, "Family & Finance", "Dhana / Kutumba", "Core (1–12)", "Wealth, savings, speech, family roots & early schooling.", "H2 is ${houseSign(2)} (${planetsIn(2)}). Speech & money habits anchor long-term ease.", "Speak warmly & track one simple savings goal monthly."),
            NadiKandam(3, "Siblings & Courage", "Sahodara Kandam", "Core (1–12)", "Brothers/sisters, initiative, communication & short journeys.", "H3 is ${houseSign(3)} (${planetsIn(3)}).", "Share appreciation with a sibling, cousin or close teammate."),
            NadiKandam(4, "Mother, Assets & Comfort", "Mathru / Sukha", "Core (1–12)", "Mother, home peace, land, vehicles & academic base.", "H4 is ${houseSign(4)} (${planetsIn(4)}).", "Keep the home center tidy & bright; honor mothers/caregivers."),
            NadiKandam(5, "Children & Creativity", "Putra Kandam", "Core (1–12)", "Progeny, wisdom, playful creativity & smart intuition.", "H5 is ${houseSign(5)} (${planetsIn(5)}).", "Teach or encourage a child/junior learner gently."),
            NadiKandam(6, "Health, Service & Grit", "Roga / Rina / Shatru", "Core (1–12)", "Overcoming debts, daily service, wellness & resolving friction.", "H6 is ${houseSign(6)} (${planetsIn(6)}).", "Maintain steady hydration, sleep & clear written commitments."),
            NadiKandam(7, "Marriage & Partnership", "Kalatra Kandam", "Core (1–12)", "Marriage timing, spouse vibe, compatibility & business partners.", "H7 is ${houseSign(7)} (${planetsIn(7)}). Stellar event score: ${marriageEv?.score ?: 75}/100.", "Practice calm listening & check Nadi Dosha + full synastry."),
            NadiKandam(8, "Vitality & Resilience", "Ayur / Transformation", "Core (1–12)", "Constructive longevity habits, safety awareness & inner transformation.", "H8 is ${houseSign(8)} (${planetsIn(8)}). Focus on calm recovery & safe routines (NOT fear-based dates!).", "Prioritize restorative sleep, cautious driving & peaceful breathwork."),
            NadiKandam(9, "Father, Luck & Dharma", "Pitru / Bhagya", "Core (1–12)", "Father, mentors, ancestral blessings, pilgrimages & fortune.", "H9 is ${houseSign(9)} (${planetsIn(9)}).", "Express gratitude to elders/teachers & share useful knowledge."),
            NadiKandam(10, "Profession & Status", "Karma Kandam", "Core (1–12)", "Career growth, promotions, vocation & public contribution.", "H10 is ${houseSign(10)} (${planetsIn(10)}). Karma (Saturn) in ${sat?.signName ?: "chart"}. Event score: ${careerEv?.score ?: 78}/100.", "Deliver one small promise ahead of schedule this week."),
            NadiKandam(11, "Gains & Fulfillment", "Labha Kandam", "Core (1–12)", "Financial profits, supportive friends & realized goals.", "H11 is ${houseSign(11)} (${planetsIn(11)}).", "Stay generous and reliable within your trusted circle."),
            NadiKandam(12, "Travel & Liberation", "Vyaya / Moksha", "Core (1–12)", "Foreign connections, wise spending, rest & spiritual growth.", "H12 is ${houseSign(12)} (${planetsIn(12)}).", "Protect 10 quiet minutes daily for reflection & sleep hygiene."),
            NadiKandam(13, "Shanti Kandam", "Karma & Parihara", "Special Remedial (13–16)", "Classical chapter on softening old karmic friction through kind deeds & temple/charity acts.", "Active ${report.currentMahadasha} period benefits most from patience, charity & resolving unfinished promises.", "Donate food, books, or water kindly without expectation."),
            NadiKandam(14, "Diksha Kandam", "Mantra & Raksha Shield", "Special Remedial (13–16)", "Spiritual shielding through gentle mantra chanting & inner discipline.", "Anchor ${report.currentMahadasha} with steady daily sound/breath practice.", "Chant your ruling planet's mantra 11× calmly in the morning."),
            NadiKandam(15, "Aushadha Kandam", "Siddha & Wellness Care", "Special Remedial (13–16)", "Traditional Siddha/Ayurvedic lifestyle guidance for lasting vitality.", "Birth Nadi constitution: ${nakshatraToNadi(report.janmaNakshatra).second}. Balance warm food, water & movement.", "Pair traditional wellness habits with real qualified medical care."),
            NadiKandam(16, "Dasa Bhukti & Gnana", "Current Chapter & Wisdom", "Special Remedial (13–16)", "Deep dive into the active Dasha-Bhukti & life's higher philosophical lessons.", "Running ${report.currentMahadasha}–${report.currentAntardasha}–${report.currentPratyantardasha}.", "Reflect weekly: what is this chapter teaching me to master?")
        )
    }

    private fun signIdx(name: String): Int =
        SIGNS.indexOfFirst { it.equals(name, ignoreCase = true) }.coerceAtLeast(0)
}
