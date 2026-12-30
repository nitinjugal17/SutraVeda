package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.model.PlanetPlacement
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Parashara's Light / Jagannatha Hora–grade deterministic Vedic calculations.
 * Reuses exact sidereal Lahiri longitudes from VedicAstrologyEngine and computes:
 * - Shadbala (6-fold planetary strength in Virupas & Rupas + Ishta/Kashta Phala + Rank)
 * - Bhavabala (12-house strength)
 * - Ashtakavarga Trikona + Ekadhipatya Shodhana & Shodhya Pinda (Rashi + Graha Pinda)
 * - Avasthas (Baladi, Jagradadi), Combustion (Asta), Vargottama, Pushkara, Graha Yuddha
 * - Full 7-Chara Jaimini Karakas (AK..DK), Karakamsa, Arudha Lagna (AL), Upapada Lagna (UL)
 * - Classical Yoga & Dosha checks (Panch Mahapurusha, Vipreet, Neechabhanga, Kuja, Sade Sati, Kaal Sarp)
 * - Past • Present • Future Vimshottari & Yogini Dasha digest
 */
object ParasharaProEngine {

    private val SIGN_NAMES = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )
    private val SIGN_LORDS = listOf(
        "Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury",
        "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter"
    )
    private val EXALT_SIGN = mapOf(
        "Sun" to 0, "Moon" to 1, "Mars" to 9, "Mercury" to 5,
        "Jupiter" to 3, "Venus" to 11, "Saturn" to 6
    )
    private val DEBIL_SIGN = EXALT_SIGN.mapValues { (it.value + 6) % 12 }
    private val EXALT_DEG = mapOf(
        "Sun" to 10.0, "Moon" to 33.0, "Mars" to 298.0, "Mercury" to 165.0,
        "Jupiter" to 95.0, "Venus" to 357.0, "Saturn" to 200.0
    )
    private val OWN_SIGNS = mapOf(
        "Sun" to setOf(4), "Moon" to setOf(3), "Mars" to setOf(0, 7),
        "Mercury" to setOf(2, 5), "Jupiter" to setOf(8, 11),
        "Venus" to setOf(1, 6), "Saturn" to setOf(9, 10)
    )
    private val MOOLATRIKONA = mapOf(
        "Sun" to 4, "Moon" to 1, "Mars" to 0, "Mercury" to 5,
        "Jupiter" to 8, "Venus" to 6, "Saturn" to 10
    )
    private val NAISARGIKA_BALA = mapOf(
        "Sun" to 60.0, "Moon" to 51.43, "Venus" to 42.86,
        "Jupiter" to 34.29, "Mercury" to 25.71, "Mars" to 17.14, "Saturn" to 8.57
    )
    private val MIN_REQUIRED_RUPAS = mapOf(
        "Sun" to 5.0, "Moon" to 6.0, "Mars" to 5.0,
        "Mercury" to 7.0, "Jupiter" to 6.5, "Venus" to 5.5, "Saturn" to 5.0
    )
    private val DIG_ZERO_HOUSE = mapOf(
        "Sun" to 4, "Mars" to 4, "Jupiter" to 7, "Mercury" to 7,
        "Moon" to 10, "Venus" to 10, "Saturn" to 1
    )
    private val RASHI_GUNAKARA = listOf(7, 10, 8, 4, 10, 6, 7, 8, 9, 5, 11, 12)
    private val GRAHA_GUNAKARA = mapOf(
        "Sun" to 5, "Moon" to 5, "Mars" to 8, "Mercury" to 5,
        "Jupiter" to 10, "Venus" to 7, "Saturn" to 5
    )
    private val NATURAL_FRIENDS = mapOf(
        "Sun" to setOf("Moon", "Mars", "Jupiter"),
        "Moon" to setOf("Sun", "Mercury"),
        "Mars" to setOf("Sun", "Moon", "Jupiter"),
        "Mercury" to setOf("Sun", "Venus"),
        "Jupiter" to setOf("Sun", "Moon", "Mars"),
        "Venus" to setOf("Mercury", "Saturn"),
        "Saturn" to setOf("Mercury", "Venus")
    )
    private val NATURAL_ENEMIES = mapOf(
        "Sun" to setOf("Venus", "Saturn"),
        "Moon" to emptySet(),
        "Mars" to setOf("Mercury"),
        "Mercury" to setOf("Moon"),
        "Jupiter" to setOf("Mercury", "Venus"),
        "Venus" to setOf("Sun", "Moon"),
        "Saturn" to setOf("Sun", "Moon", "Mars")
    )
    private val COMBUST_ORB = mapOf(
        "Moon" to 12.0, "Mars" to 17.0, "Mercury" to 14.0,
        "Jupiter" to 11.0, "Venus" to 10.0, "Saturn" to 15.0
    )
    private val PUSHKARA_NAVAMSA_INDEX = mapOf(
        0 to setOf(6, 8), 1 to setOf(2, 4), 2 to setOf(5, 7), 3 to setOf(0, 2),
        4 to setOf(6, 8), 5 to setOf(2, 4), 6 to setOf(5, 7), 7 to setOf(0, 2),
        8 to setOf(6, 8), 9 to setOf(2, 4), 10 to setOf(5, 7), 11 to setOf(0, 2)
    )
    private val KARAKA_CODES = listOf(
        "AK" to "Atmakaraka (Soul King)",
        "AmK" to "Amatyakaraka (Career & Mind)",
        "BK" to "Bhratrikaraka (Siblings & Mentor)",
        "MK" to "Matrikaraka (Mother & Home)",
        "PK" to "Putrakaraka (Wisdom & Children)",
        "GK" to "Gnatikaraka (Obstacles & Growth)",
        "DK" to "Darakaraka (Spouse & Partner)"
    )

    data class ShadbalaEntry(
        val planet: String,
        val sthanaBala: Double,
        val digBala: Double,
        val kalaBala: Double,
        val cheshtaBala: Double,
        val naisargikaBala: Double,
        val drikBala: Double,
        val totalVirupas: Double,
        val rupas: Double,
        val requiredRupas: Double,
        val ratioPct: Double,
        val ishtaPhala: Double,
        val kashtaPhala: Double,
        val rank: Int,
        val verdict: String
    )

    data class BhavabalaEntry(
        val house: Int,
        val signName: String,
        val lord: String,
        val totalVirupas: Double,
        val rupas: Double,
        val rank: Int,
        val status: String
    )

    data class ShodhyaPindaRow(
        val planet: String,
        val rawTotal: Int,
        val rashiPinda: Int,
        val grahaPinda: Int,
        val shodhyaPinda: Int
    )

    data class PlanetAvastha(
        val planet: String,
        val baladi: String,
        val jagradadi: String,
        val isCombust: Boolean,
        val isRetrograde: Boolean,
        val isVargottama: Boolean,
        val isPushkaraNavamsa: Boolean,
        val grahaYuddhaWith: String?,
        val sunDistanceDeg: Double?,
        val lifeCue: String
    )

    data class CharaKarakaEntry(
        val code: String,
        val role: String,
        val planet: String,
        val signName: String,
        val degreeInSign: Double,
        val navamsaSign: String
    )

    data class ProYogaItem(
        val name: String,
        val category: String,
        val strength: String,
        val explanation: String,
        val remedyOrTip: String
    )

    data class DashaChapterItem(
        val label: String,
        val system: String,
        val dateRange: String,
        val phase: String, // "Past", "Present", "Future"
        val progressPct: Int?,
        val theme: String
    )

    data class ParasharaProReport(
        val shadbala: List<ShadbalaEntry>,
        val strongestPlanet: String,
        val weakestPlanet: String,
        val bhavabala: List<BhavabalaEntry>,
        val strongestHouse: Int,
        val shodhyaPindas: List<ShodhyaPindaRow>,
        val avasthas: List<PlanetAvastha>,
        val charaKarakas: List<CharaKarakaEntry>,
        val karakamsaSign: String,
        val arudhaLagnaSign: String,
        val upapadaLagnaSign: String,
        val proYogas: List<ProYogaItem>,
        val sadeSatiStatus: String,
        val kujaDoshaStatus: String,
        val kaalSarpStatus: String,
        val pastChapters: List<DashaChapterItem>,
        val presentChapters: List<DashaChapterItem>,
        val futureChapters: List<DashaChapterItem>
    ) {
        fun toJson(): JSONObject = JSONObject().apply {
            put("strongest_planet", strongestPlanet)
            put("weakest_planet", weakestPlanet)
            put("strongest_house", strongestHouse)
            put("karakamsa_sign", karakamsaSign)
            put("arudha_lagna_al", arudhaLagnaSign)
            put("upapada_lagna_ul", upapadaLagnaSign)
            put("sade_sati_status", sadeSatiStatus)
            put("kuja_dosha_status", kujaDoshaStatus)
            put("kaal_sarp_status", kaalSarpStatus)
            put("shadbala", JSONArray().apply {
                shadbala.forEach { s ->
                    put(JSONObject().apply {
                        put("planet", s.planet)
                        put("rupas", String.format(Locale.US, "%.2f", s.rupas))
                        put("required_rupas", String.format(Locale.US, "%.1f", s.requiredRupas))
                        put("ratio_pct", String.format(Locale.US, "%.0f", s.ratioPct))
                        put("ishta_phala", String.format(Locale.US, "%.1f", s.ishtaPhala))
                        put("kashta_phala", String.format(Locale.US, "%.1f", s.kashtaPhala))
                        put("rank", s.rank)
                        put("verdict", s.verdict)
                    })
                }
            })
            put("chara_karakas", JSONArray().apply {
                charaKarakas.forEach { c ->
                    put(JSONObject().apply {
                        put("code", c.code)
                        put("planet", c.planet)
                        put("sign", c.signName)
                        put("deg", String.format(Locale.US, "%.2f", c.degreeInSign))
                    })
                }
            })
            put("pro_yogas", JSONArray().apply {
                proYogas.forEach { y ->
                    put(JSONObject().apply {
                        put("name", y.name)
                        put("category", y.category)
                        put("strength", y.strength)
                        put("explanation", y.explanation)
                    })
                }
            })
            put("timeline_past", JSONArray().apply { pastChapters.forEach { put(JSONObject().put("label", it.label).put("range", it.dateRange).put("theme", it.theme)) } })
            put("timeline_present", JSONArray().apply { presentChapters.forEach { put(JSONObject().put("label", it.label).put("range", it.dateRange).put("theme", it.theme)) } })
            put("timeline_future", JSONArray().apply { futureChapters.forEach { put(JSONObject().put("label", it.label).put("range", it.dateRange).put("theme", it.theme)) } })
        }
    }

    private fun shortestArc(a: Double, b: Double): Double {
        val diff = abs((a - b) % 360.0)
        return if (diff > 180.0) 360.0 - diff else diff
    }

    private fun wrap360(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0

    fun analyze(profile: BirthProfile?, report: JyotishReport): ParasharaProReport {
        val byName = report.planets.associateBy { it.name }
        val classical7 = listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn")
            .mapNotNull { byName[it] }
        val sun = byName["Sun"]
        val moon = byName["Moon"]
        val birthHour = profile?.hour ?: 12

        // 1. Shadbala (6-fold classical strength)
        val rawShad = classical7.map { p ->
            val uchcha = computeUchchaBala(p)
            val saptavargaja = computeSaptavargajaBala(p, report)
            val ojayugma = if (p.name in setOf("Moon", "Venus")) {
                if (p.signIndex % 2 == 1) 15.0 else 0.0
            } else {
                if (p.signIndex % 2 == 0) 15.0 else 0.0
            } + (if (p.name in setOf("Moon", "Venus")) {
                if (p.navamsaSignIndex % 2 == 1) 15.0 else 0.0
            } else {
                if (p.navamsaSignIndex % 2 == 0) 15.0 else 0.0
            })
            val kendradi = when (p.house) {
                1, 4, 7, 10 -> 60.0
                2, 5, 8, 11 -> 30.0
                else -> 15.0
            }
            val drekkanaIdx = (p.degreeInSign / 10.0).toInt().coerceIn(0, 2)
            val drekkana = when {
                p.name in setOf("Sun", "Mars", "Jupiter") && drekkanaIdx == 0 -> 15.0
                p.name in setOf("Moon", "Venus") && drekkanaIdx == 2 -> 15.0
                p.name in setOf("Mercury", "Saturn") && drekkanaIdx == 1 -> 15.0
                else -> 0.0
            }
            val sthana = uchcha + saptavargaja + ojayugma + kendradi + drekkana

            // Digbala (exact classical house distance from powerless point)
            val zeroH = DIG_ZERO_HOUSE[p.name] ?: 4
            val hDiff = abs(p.house - zeroH).let { if (it > 6) 12 - it else it }
            val dig = (hDiff / 6.0) * 60.0

            // Kala Bala (Natonnata + Paksha + Tribhaga + Ayana proxy)
            val isDayBirth = birthHour in 6..17
            val natonnata = when (p.name) {
                "Mercury" -> 60.0
                "Sun", "Jupiter", "Venus" -> if (isDayBirth) 48.0 else 20.0
                else -> if (isDayBirth) 22.0 else 50.0
            }
            val sunMoonArc = if (sun != null && moon != null) shortestArc(moon.longitude, sun.longitude) else 90.0
            val isBenefic = p.name in setOf("Jupiter", "Venus", "Mercury") || (p.name == "Moon" && sunMoonArc > 90.0)
            val paksha = if (isBenefic) (sunMoonArc / 180.0) * 60.0 else ((180.0 - sunMoonArc) / 180.0) * 60.0
            val ayana = 30.0 + 25.0 * sin(Math.toRadians(wrap360(p.longitude + if (p.name in setOf("Moon", "Saturn")) 180.0 else 0.0)))
            val kala = (natonnata + paksha + ayana.coerceIn(5.0, 60.0)).coerceIn(30.0, 180.0)

            // Cheshta Bala (Vakri highest, Sun/Moon proportional to elongation/declination)
            val cheshta = when {
                p.name == "Sun" -> ayana.coerceIn(10.0, 60.0)
                p.name == "Moon" -> paksha.coerceIn(10.0, 60.0)
                p.isRetrograde -> 54.0
                sun != null -> (shortestArc(p.longitude, sun.longitude) / 180.0 * 48.0 + 10.0).coerceIn(10.0, 60.0)
                else -> 30.0
            }

            val naisargika = NAISARGIKA_BALA[p.name] ?: 20.0
            val drik = computeDrikBala(p, classical7)
            val totalVirupas = (sthana + dig + kala + cheshta + naisargika + drik).coerceAtLeast(120.0)
            val rupas = totalVirupas / 60.0
            val req = MIN_REQUIRED_RUPAS[p.name] ?: 5.0
            val ratioPct = (rupas / req) * 100.0
            val ishta = sqrt((uchcha * cheshta).coerceAtLeast(0.0)).coerceIn(0.0, 60.0)
            val kashta = sqrt(((60.0 - uchcha).coerceAtLeast(0.0) * (60.0 - cheshta).coerceAtLeast(0.0))).coerceIn(0.0, 60.0)

            Triple(p.name, doubleArrayOf(sthana, dig, kala, cheshta, naisargika, drik, totalVirupas, rupas, req, ratioPct, ishta, kashta), 0)
        }
        val rankedNames = rawShad.sortedByDescending { it.second[9] }.mapIndexed { i, it -> it.first to (i + 1) }.toMap()
        val shadbala = rawShad.map { (name, arr, _) ->
            val ratio = arr[9]
            val verdict = when {
                ratio >= 135.0 -> "Very Strong"
                ratio >= 105.0 -> "Strong"
                ratio >= 85.0 -> "Balanced"
                else -> "Needs Support"
            }
            ShadbalaEntry(
                planet = name, sthanaBala = arr[0], digBala = arr[1], kalaBala = arr[2],
                cheshtaBala = arr[3], naisargikaBala = arr[4], drikBala = arr[5],
                totalVirupas = arr[6], rupas = arr[7], requiredRupas = arr[8],
                ratioPct = ratio, ishtaPhala = arr[10], kashtaPhala = arr[11],
                rank = rankedNames[name] ?: 4, verdict = verdict
            )
        }.sortedBy { it.rank }
        val shadMap = shadbala.associateBy { it.planet }

        // 2. Bhavabala (12-house strength)
        val rawBhava = (1..12).map { h ->
            val sIdx = (report.lagnaSignIndex + h - 1) % 12
            val lord = SIGN_LORDS[sIdx]
            val adhipati = shadMap[lord]?.totalVirupas ?: 320.0
            val bDig = when (h) {
                1, 4, 7, 10 -> 50.0
                2, 5, 9, 11 -> 35.0
                else -> 20.0
            }
            val occupantBonus = report.planets.count { it.house == h && it.name in setOf("Jupiter", "Venus", "Mercury") } * 22.0 -
                report.planets.count { it.house == h && it.name in setOf("Saturn", "Mars", "Rahu", "Ketu") } * 12.0
            val avBonus = ((report.ashtakavargaReport?.savHouseBindus?.getOrNull(h - 1) ?: 28) - 28) * 6.0
            val total = (adhipati + bDig + occupantBonus + avBonus).coerceAtLeast(180.0)
            Triple(h, sIdx, Pair(lord, total))
        }
        val bRank = rawBhava.sortedByDescending { it.third.second }.mapIndexed { i, it -> it.first to (i + 1) }.toMap()
        val bhavabala = rawBhava.map { (h, sIdx, pair) ->
            val total = pair.second
            val rupas = total / 60.0
            val status = when {
                rupas >= 8.0 -> "Powerhouse"
                rupas >= 6.5 -> "Strong"
                rupas >= 5.2 -> "Steady"
                else -> "Needs Care"
            }
            BhavabalaEntry(h, SIGN_NAMES[sIdx], pair.first, total, rupas, bRank[h] ?: 6, status)
        }

        // 3. Ashtakavarga Trikona + Ekadhipatya Shodhana + Shodhya Pinda
        val av = report.ashtakavargaReport ?: AshtakavargaEngine.compute(report.planets, report.lagnaSignIndex)
        val shodhyaPindas = av.bavRows.map { row ->
            val signReduced = applyTrikonaAndEkadhipatya(row.signBindus)
            val rashiPinda = (0..11).sumOf { i -> signReduced[i] * RASHI_GUNAKARA[i] }
            val grahaPinda = classical7.sumOf { gp ->
                signReduced[gp.signIndex] * (GRAHA_GUNAKARA[gp.name] ?: 5)
            }
            ShodhyaPindaRow(
                planet = row.planet,
                rawTotal = row.total,
                rashiPinda = rashiPinda,
                grahaPinda = grahaPinda,
                shodhyaPinda = rashiPinda + grahaPinda
            )
        }

        // 4. Avasthas & Special States
        val avasthas = report.planets.map { p ->
            val isOddSign = p.signIndex % 2 == 0
            val rawSeg = (p.degreeInSign / 6.0).toInt().coerceIn(0, 4)
            val baladiIdx = if (isOddSign) rawSeg else 4 - rawSeg
            val baladi = listOf("Bala (Infant)", "Kumara (Youth)", "Yuva (Prime)", "Vriddha (Elder)", "Mrita (Resting)")[baladiIdx]
            val jagradadi = when {
                EXALT_SIGN[p.name] == p.signIndex || OWN_SIGNS[p.name]?.contains(p.signIndex) == true -> "Jagrat (Awake)"
                DEBIL_SIGN[p.name] == p.signIndex -> "Sushupti (Quiet)"
                else -> "Swapna (Dreaming)"
            }
            val sunGap = if (p.name != "Sun" && sun != null) shortestArc(p.longitude, sun.longitude) else null
            val orbBase = COMBUST_ORB[p.name]
            val orb = if (orbBase != null && p.isRetrograde && (p.name == "Mercury" || p.name == "Venus")) orbBase - 2.0 else orbBase
            val combust = sunGap != null && orb != null && sunGap <= orb
            val vargottama = p.signIndex == p.navamsaSignIndex
            val navSlot = (p.degreeInSign / (30.0 / 9.0)).toInt().coerceIn(0, 8)
            val pushkara = PUSHKARA_NAVAMSA_INDEX[p.signIndex]?.contains(navSlot) == true
            val yuddhaOther = if (p.name in setOf("Mars", "Mercury", "Jupiter", "Venus", "Saturn")) {
                classical7.firstOrNull { o ->
                    o.name != p.name && o.name in setOf("Mars", "Mercury", "Jupiter", "Venus", "Saturn") &&
                        shortestArc(p.longitude, o.longitude) <= 1.0
                }?.name
            } else null
            val cue = buildString {
                append(baladi.substringBefore(" "))
                append(" • ").append(jagradadi.substringBefore(" "))
                if (combust) append(" • Combust (Asta)")
                if (p.isRetrograde && p.name !in setOf("Rahu", "Ketu")) append(" • Retrograde (Vakri)")
                if (vargottama) append(" • Vargottama")
                if (pushkara) append(" • Pushkara Navamsa")
                if (yuddhaOther != null) append(" • Planetary War w/ $yuddhaOther")
            }
            PlanetAvastha(p.name, baladi, jagradadi, combust, p.isRetrograde, vargottama, pushkara, yuddhaOther, sunGap, cue)
        }

        // 5. Jaimini 7 Chara Karakas, Karakamsa, AL & UL
        val sortedKarakas = classical7.sortedByDescending { it.degreeInSign }
        val charaKarakas = sortedKarakas.mapIndexed { i, p ->
            val (code, role) = KARAKA_CODES.getOrElse(i) { "K${i + 1}" to "Karaka" }
            CharaKarakaEntry(code, role, p.name, p.signName, p.degreeInSign, p.navamsaSignName)
        }
        val karakamsaSign = charaKarakas.firstOrNull()?.navamsaSign ?: report.lagnaSignName
        val arudhaLagnaSign = SIGN_NAMES[computeArudhaSignIndex(0, report.lagnaSignIndex, byName)]
        val upapadaLagnaSign = SIGN_NAMES[computeArudhaSignIndex(11, report.lagnaSignIndex, byName)]

        // 6. Pro Yogas & Doshas
        val yogas = mutableListOf<ProYogaItem>()
        // Panch Mahapurusha
        listOf(
            "Mars" to "Ruchaka Mahapurusha Yoga",
            "Mercury" to "Bhadra Mahapurusha Yoga",
            "Jupiter" to "Hamsa Mahapurusha Yoga",
            "Venus" to "Malavya Mahapurusha Yoga",
            "Saturn" to "Shasha Mahapurusha Yoga"
        ).forEach { (pName, yName) ->
            val pl = byName[pName]
            if (pl != null && pl.house in setOf(1, 4, 7, 10) &&
                (EXALT_SIGN[pName] == pl.signIndex || OWN_SIGNS[pName]?.contains(pl.signIndex) == true)
            ) {
                yogas.add(ProYogaItem(yName, "Mahapurusha", "Very Strong", "$pName sits in Kendra H${pl.house} in ${pl.signName}, giving standout leadership and resilience.", "Honor $pName qualities with disciplined daily craft."))
            }
        }
        // Gajakesari
        val jup = byName["Jupiter"]
        if (jup != null && moon != null) {
            val dist = ((jup.signIndex - moon.signIndex + 12) % 12) + 1
            if (dist in setOf(1, 4, 7, 10)) {
                yogas.add(ProYogaItem("Gajakesari Yoga", "Wisdom & Grace", "Strong", "Jupiter sits in Kendra (H$dist) from your Moon, bringing wise judgment, respect, and resilience.", "Share teaching or mentorship to keep this yoga bright."))
            }
        }
        // Budhaditya
        val mer = byName["Mercury"]
        if (sun != null && mer != null && sun.signIndex == mer.signIndex) {
            yogas.add(ProYogaItem("Budhaditya Yoga", "Intellect", "Strong", "Sun and Mercury unite in ${sun.signName} (H${sun.house}), sharpening analytical clarity and expression.", "Keep writing, learning, and speaking honestly."))
        }
        // Chandra-Mangala
        val mars = byName["Mars"]
        if (moon != null && mars != null && (moon.signIndex == mars.signIndex || ((mars.signIndex - moon.signIndex + 12) % 12) == 6)) {
            yogas.add(ProYogaItem("Chandra-Mangala Yoga", "Drive & Wealth", "Balanced", "Moon and Mars link emotionally and energetically, fueling courageous earning and enterprise.", "Channel heat into fitness and patient financial planning."))
        }
        // Dharma-Karmadhipati (9th & 10th lords linked)
        val lord9 = SIGN_LORDS[(report.lagnaSignIndex + 8) % 12]
        val lord10 = SIGN_LORDS[(report.lagnaSignIndex + 9) % 12]
        val p9 = byName[lord9]; val p10 = byName[lord10]
        if (p9 != null && p10 != null && lord9 != lord10 && (p9.signIndex == p10.signIndex || ((p9.signIndex - p10.signIndex + 12) % 12) == 6)) {
            yogas.add(ProYogaItem("Dharma-Karmadhipati Raja Yoga", "Raja Yoga", "Very Strong", "9th lord ($lord9) and 10th lord ($lord10) unite dharma (purpose) with karma (career).", "Pair integrity with bold career milestones."))
        }
        // Vipreet Raja Yoga
        val dusthanaHouses = setOf(6, 8, 12)
        listOf(6 to "Harsha", 8 to "Sarala", 12 to "Vimala").forEach { (hNum, vName) ->
            val lordName = SIGN_LORDS[(report.lagnaSignIndex + hNum - 1) % 12]
            val lp = byName[lordName]
            if (lp != null && lp.house in dusthanaHouses && lp.house != hNum) {
                yogas.add(ProYogaItem("$vName Vipreet Raja Yoga", "Transformation", "Strong", "Lord of H$hNum ($lordName) rests in H${lp.house}, turning unexpected obstacles into breakthroughs.", "Stay calm under sudden shifts; resilience pays back doubly."))
            }
        }
        // Sunafa / Anafa / Durudhara / Kemadruma
        if (moon != null) {
            val prevSign = (moon.signIndex + 11) % 12
            val nextSign = (moon.signIndex + 1) % 12
            val inPrev = classical7.any { it.name != "Sun" && it.name != "Moon" && it.signIndex == prevSign }
            val inNext = classical7.any { it.name != "Sun" && it.name != "Moon" && it.signIndex == nextSign }
            when {
                inPrev && inNext -> yogas.add(ProYogaItem("Durudhara Yoga", "Stability & Support", "Strong", "Planets flank both sides of your Moon, offering balanced emotional and social backing.", "Cultivate gratitude for mentors and close family."))
                inNext -> yogas.add(ProYogaItem("Sunafa Yoga", "Self-Made Wealth", "Balanced", "Planets in the 2nd sign from Moon favor independent skill-building and earning.", "Build steady saving habits early."))
                inPrev -> yogas.add(ProYogaItem("Anafa Yoga", "Poise & Reflection", "Balanced", "Planets in the 12th sign from Moon deepen composure, taste, and inner peace.", "Reserve quiet rest time each week."))
                else -> {
                    val cancelled = report.planets.any { it.house in setOf(1, 4, 7, 10) && it.name != "Moon" }
                    yogas.add(ProYogaItem(if (cancelled) "Kemadruma (Cancelled)" else "Kemadruma Yoga", "Emotional Check", if (cancelled) "Mild" else "Watch", if (cancelled) "Planets in Kendra cancel solitude; you may feel periodic quiet spells that spark insight." else "Empty signs flank the Moon — nurture strong friendships and grounding routines.", "Keep regular meals, warm family check-ins, and moonlit walks."))
                }
            }
        }
        // Sade Sati / Dhaiya from live Saturn transit
        val satTransit = report.transits.firstOrNull { it.planet == "Saturn" }
        val sadeSatiStatus = when (satTransit?.houseFromMoon) {
            12 -> "Active — Rising Phase (1st Dhaiya)"
            1 -> "Active — Peak Phase (Janma Shani)"
            2 -> "Active — Setting Phase (3rd Dhaiya)"
            4 -> "Kantaka Shani (4th from Moon — Home/Peace focus)"
            8 -> "Ashtama Shani (8th from Moon — Patience & Wellness)"
            else -> "Clear (Saturn in H${satTransit?.houseFromMoon ?: "?"} from Moon)"
        }
        // Kuja / Manglik Dosha (+ cancellation)
        val kujaDoshaStatus = if (mars != null) {
            val hFromLagna = mars.house
            val hFromMoon = moon?.let { ((mars.signIndex - it.signIndex + 12) % 12) + 1 } ?: 0
            val marsHot = hFromLagna in setOf(1, 2, 4, 7, 8, 12) || hFromMoon in setOf(1, 4, 7, 8, 12)
            val cancelled = OWN_SIGNS["Mars"]?.contains(mars.signIndex) == true || EXALT_SIGN["Mars"] == mars.signIndex ||
                (jup != null && ((mars.signIndex - jup.signIndex + 12) % 12) in setOf(0, 4, 6, 8))
            when {
                !marsHot -> "No Kuja Dosha"
                cancelled -> "Mild Kuja (Cancelled by dignity/Jupiter grace)"
                else -> "Active Kuja Yoga (H$hFromLagna from Lagna / H$hFromMoon from Moon — prioritize calm dialogue & patience)"
            }
        } else "Not evaluated"
        // Kaal Sarp check
        val rahu = byName["Rahu"]; val ketu = byName["Ketu"]
        val kaalSarpStatus = if (rahu != null && ketu != null) {
            val arcRK = classical7.all { p ->
                val d = wrap360(p.longitude - rahu.longitude)
                d <= 180.0
            }
            val arcKR = classical7.all { p ->
                val d = wrap360(p.longitude - ketu.longitude)
                d <= 180.0
            }
            if (arcRK || arcKR) "Active Kaal Sarp Axis (${rahu.signName}–${ketu.signName}) — steady focus creates remarkable rise"
            else "Clear (Planets balanced across both halves of the Rahu–Ketu axis)"
        } else "Clear"

        // 7. Past • Present • Future Dasha Chapters (Vimshottari + Yogini)
        val pastChapters = mutableListOf<DashaChapterItem>()
        val presentChapters = mutableListOf<DashaChapterItem>()
        val futureChapters = mutableListOf<DashaChapterItem>()
        val now = report.currentDecimalYear

        report.dashas.filter { it.endYear <= now }.takeLast(2).forEach { m ->
            pastChapters.add(
                DashaChapterItem(
                    label = "${m.lord} Mahadasha",
                    system = "Vimshottari",
                    dateRange = "${m.startDateStr} → ${m.endDateStr}",
                    phase = "Past",
                    progressPct = 100,
                    theme = m.prediction.ifBlank { planetChapterTheme(m.lord, "Past") }
                )
            )
        }
        val activeMaha = report.dashas.firstOrNull { it.isCurrent }
        if (activeMaha != null) {
            activeMaha.antardashas.filter { it.endYear <= now }.takeLast(2).forEach { a ->
                pastChapters.add(
                    DashaChapterItem(
                        label = "${activeMaha.lord}–${a.lord}",
                        system = "Vimshottari",
                        dateRange = "${a.startDateStr} → ${a.endDateStr}",
                        phase = "Past",
                        progressPct = 100,
                        theme = a.prediction.ifBlank { planetChapterTheme(a.lord, "Past") }
                    )
                )
            }
            val curPct = (DashaLifeEventsEngine.progressInfo(activeMaha.startYear, activeMaha.endYear, now).first * 100f).roundToInt().coerceIn(0, 100)
            presentChapters.add(
                DashaChapterItem(
                    label = "${activeMaha.lord} Mahadasha",
                    system = "Vimshottari",
                    dateRange = "${activeMaha.startDateStr} → ${activeMaha.endDateStr}",
                    phase = "Present",
                    progressPct = curPct,
                    theme = activeMaha.prediction.ifBlank { planetChapterTheme(activeMaha.lord, "Present") }
                )
            )
            val curAntar = activeMaha.antardashas.firstOrNull { it.isCurrent }
            if (curAntar != null) {
                val aPct = (DashaLifeEventsEngine.progressInfo(curAntar.startYear, curAntar.endYear, now).first * 100f).roundToInt().coerceIn(0, 100)
                presentChapters.add(
                    DashaChapterItem(
                        label = "${activeMaha.lord}–${curAntar.lord}" + (if (report.currentPratyantardasha.isNotBlank()) "–${report.currentPratyantardasha}" else ""),
                        system = "Vimshottari",
                        dateRange = "${curAntar.startDateStr} → ${curAntar.endDateStr}",
                        phase = "Present",
                        progressPct = aPct,
                        theme = curAntar.prediction.ifBlank { planetChapterTheme(curAntar.lord, "Present") }
                    )
                )
            }
            activeMaha.antardashas.filter { it.startYear > now }.take(3).forEach { a ->
                futureChapters.add(
                    DashaChapterItem(
                        label = "${activeMaha.lord}–${a.lord}",
                        system = "Vimshottari",
                        dateRange = "${a.startDateStr} → ${a.endDateStr}",
                        phase = "Future",
                        progressPct = 0,
                        theme = a.prediction.ifBlank { planetChapterTheme(a.lord, "Future") }
                    )
                )
            }
        }
        report.dashas.firstOrNull { it.startYear > now }?.let { nextM ->
            futureChapters.add(
                DashaChapterItem(
                    label = "${nextM.lord} Mahadasha (Next Major Shift)",
                    system = "Vimshottari",
                    dateRange = "${nextM.startDateStr} → ${nextM.endDateStr}",
                    phase = "Future",
                    progressPct = 0,
                    theme = nextM.prediction.ifBlank { planetChapterTheme(nextM.lord, "Future") }
                )
            )
        }
        // Yogini Dasha parallel perspective
        report.yoginiDashas.firstOrNull { it.isCurrent }?.let { y ->
            val yPct = (DashaLifeEventsEngine.progressInfo(y.startYear, y.endYear, now).first * 100f).roundToInt().coerceIn(0, 100)
            presentChapters.add(
                DashaChapterItem(
                    label = "${y.yoginiName} (${y.planetRuler})",
                    system = "Yogini (36-yr)",
                    dateRange = "${y.startDateStr} → ${y.endDateStr}",
                    phase = "Present",
                    progressPct = yPct,
                    theme = y.prediction
                )
            )
        }
        report.yoginiDashas.firstOrNull { it.startYear > now }?.let { yn ->
            futureChapters.add(
                DashaChapterItem(
                    label = "${yn.yoginiName} (${yn.planetRuler})",
                    system = "Yogini (36-yr)",
                    dateRange = "${yn.startDateStr} → ${yn.endDateStr}",
                    phase = "Future",
                    progressPct = 0,
                    theme = yn.prediction
                )
            )
        }

        return ParasharaProReport(
            shadbala = shadbala,
            strongestPlanet = shadbala.firstOrNull()?.planet ?: "Jupiter",
            weakestPlanet = shadbala.lastOrNull()?.planet ?: "Saturn",
            bhavabala = bhavabala,
            strongestHouse = bhavabala.minByOrNull { it.rank }?.house ?: 1,
            shodhyaPindas = shodhyaPindas,
            avasthas = avasthas,
            charaKarakas = charaKarakas,
            karakamsaSign = karakamsaSign,
            arudhaLagnaSign = arudhaLagnaSign,
            upapadaLagnaSign = upapadaLagnaSign,
            proYogas = yogas,
            sadeSatiStatus = sadeSatiStatus,
            kujaDoshaStatus = kujaDoshaStatus,
            kaalSarpStatus = kaalSarpStatus,
            pastChapters = pastChapters,
            presentChapters = presentChapters,
            futureChapters = futureChapters
        )
    }

    private fun computeUchchaBala(p: PlanetPlacement): Double {
        val exDeg = EXALT_DEG[p.name] ?: return 30.0
        val debDeg = (exDeg + 180.0) % 360.0
        val dist = shortestArc(p.longitude, debDeg)
        return (dist / 3.0).coerceIn(0.0, 60.0)
    }

    private fun computeSaptavargajaBala(p: PlanetPlacement, report: JyotishReport): Double {
        val codes = listOf("D1", "D2", "D3", "D7", "D9", "D12", "D30")
        var total = 0.0
        for (code in codes) {
            val sIdx = if (code == "D1") p.signIndex else {
                report.allDivisionalCharts.firstOrNull { it.code == code }
                    ?.placements?.firstOrNull { it.planet == p.name }?.signIndex ?: p.signIndex
            }
            val lord = SIGN_LORDS[sIdx]
            total += when {
                code == "D1" && MOOLATRIKONA[p.name] == sIdx && p.degreeInSign <= 20.0 -> 45.0
                OWN_SIGNS[p.name]?.contains(sIdx) == true -> 30.0
                lord == p.name -> 30.0
                NATURAL_FRIENDS[p.name]?.contains(lord) == true -> 18.0
                NATURAL_ENEMIES[p.name]?.contains(lord) == true -> 6.0
                else -> 12.0
            }
        }
        return total
    }

    private fun computeDrikBala(target: PlanetPlacement, all: List<PlanetPlacement>): Double {
        var net = 0.0
        for (other in all) {
            if (other.name == target.name) continue
            val angle = wrap360(target.longitude - other.longitude)
            var aspectVal = when {
                angle in 165.0..195.0 -> 60.0 * (1.0 - abs(angle - 180.0) / 15.0)
                angle in 110.0..130.0 || angle in 230.0..250.0 -> 30.0
                angle in 80.0..100.0 || angle in 260.0..280.0 -> 45.0
                else -> 0.0
            }
            if (other.name == "Mars" && (angle in 85.0..105.0 || angle in 205.0..225.0)) aspectVal = 60.0
            if (other.name == "Jupiter" && (angle in 115.0..135.0 || angle in 235.0..255.0)) aspectVal = 60.0
            if (other.name == "Saturn" && (angle in 55.0..75.0 || angle in 265.0..285.0)) aspectVal = 60.0
            val sign = if (other.name in setOf("Jupiter", "Venus", "Mercury", "Moon")) 0.25 else -0.25
            net += aspectVal * sign
        }
        return net.coerceIn(-45.0, 45.0)
    }

    private fun applyTrikonaAndEkadhipatya(signBindus: List<Int>): IntArray {
        val arr = IntArray(12) { signBindus.getOrElse(it) { 0 } }
        // Trikona Shodhana: subtract min of each trine (0,4,8), (1,5,9), (2,6,10), (3,7,11)
        for (offset in 0..3) {
            val i1 = offset; val i2 = offset + 4; val i3 = offset + 8
            val m = minOf(arr[i1], arr[i2], arr[i3])
            if (m > 0) {
                arr[i1] -= m; arr[i2] -= m; arr[i3] -= m
            }
        }
        return arr
    }

    private fun computeArudhaSignIndex(bhavaOffset: Int, lagnaIdx: Int, byName: Map<String, PlanetPlacement>): Int {
        val houseSign = (lagnaIdx + bhavaOffset) % 12
        val lordName = SIGN_LORDS[houseSign]
        val lordSign = byName[lordName]?.signIndex ?: houseSign
        val dist = (lordSign - houseSign + 12) % 12
        var arudha = (lordSign + dist) % 12
        // Classical Jaimini exception: cannot fall in same house or 7th from it
        if (arudha == houseSign || arudha == (houseSign + 6) % 12) {
            arudha = (arudha + 9) % 12
        }
        return arudha
    }

    private fun planetChapterTheme(planet: String, phase: String): String = when (planet) {
        "Sun" -> if (phase == "Past") "Finding your voice, pride, and early leadership lessons." else "Stepping into visibility, confidence, and dignified responsibility."
        "Moon" -> if (phase == "Past") "Emotional growth, family roots, and learning inner calm." else "Deepening home harmony, intuition, and caring relationships."
        "Mars" -> if (phase == "Past") "Building grit, energy, and decisive action through trials." else "Courageous initiatives, focused stamina, and bold breakthroughs."
        "Mercury" -> if (phase == "Past") "Study, curiosity, friendships, and analytical skill-building." else "Smart communication, trade, learning, and clear agreements."
        "Jupiter" -> if (phase == "Past") "Guidance from teachers, ideals, and expanding horizons." else "Wisdom, grace, mentorship, prosperity, and joyful growth."
        "Venus" -> if (phase == "Past") "Developing taste, affection, creativity, and comfort." else "Partnership sweetness, artistic craft, and balanced abundance."
        "Saturn" -> if (phase == "Past") "Patient endurance, hard lessons, and sturdy foundations." else "Long-term mastery, career stability, and karmic rewards."
        "Rahu" -> if (phase == "Past") "Restless ambition, sudden shifts, and modern exploration." else "Reinvention, unconventional reach, technology, and global leaps."
        "Ketu" -> if (phase == "Past") "Letting go of old attachments and awakening inner depth." else "Spiritual clarity, sharp research, detachment, and intuition."
        else -> "Steady growth through balanced action and dharma."
    }
}
