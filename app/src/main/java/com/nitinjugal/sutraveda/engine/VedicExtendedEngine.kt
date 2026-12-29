package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.ChoghadiyaSlot
import com.nitinjugal.sutraveda.model.DivisionalChartDetail
import com.nitinjugal.sutraveda.model.DivisionalPlacementRow
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.model.KpSubLordPlacement
import com.nitinjugal.sutraveda.model.MultiDashaEntry
import com.nitinjugal.sutraveda.model.PlanetPlacement
import com.nitinjugal.sutraveda.model.TajakaAnnualInfo
import com.nitinjugal.sutraveda.model.VargaPlacement
import java.util.Calendar
import kotlin.math.floor

/**
 * Extended OpenJyotish 31-Section deterministic modules:
 * - KP (Krishnamurti Paddhati) Sign / Star / Sub Lords
 * - TRUE classical Parashari BPHS formulas for ALL 16 Shodashvarga Divisional Charts (D1–D60)
 * - Multi-Dasha Systems (Vimshottari, Yogini 36-yr, Jaimini Chara, Ashtottari)
 * - Tajaka Annual Varshaphala (Muntha, Varsha Pati, Punya Saham)
 * - Daily Choghadiya auspicious windows
 */
object VedicExtendedEngine {

    private val SIGNS = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )

    private val SIGN_LORDS = listOf(
        "Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury",
        "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter"
    )

    private val VIMSHOTTARI_LORDS = listOf(
        "Ketu", "Venus", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Saturn", "Mercury"
    )

    private val VIMSHOTTARI_YEARS = listOf(7.0, 20.0, 6.0, 10.0, 7.0, 18.0, 16.0, 19.0, 17.0)

    private val YOGINI_NAMES = listOf(
        "Mangala (Moon)" to 1, "Pingala (Sun)" to 2, "Dhanya (Jupiter)" to 3,
        "Bhramari (Mars)" to 4, "Bhadrika (Mercury)" to 5, "Ulka (Saturn)" to 6,
        "Siddha (Venus)" to 7, "Sankata (Rahu)" to 8
    )

    private val ASHTOTTARI_LORDS = listOf(
        "Sun" to 6, "Moon" to 15, "Mars" to 8, "Mercury" to 17,
        "Saturn" to 10, "Jupiter" to 19, "Rahu" to 12, "Venus" to 21
    )

    private val CHOGHADIYA_CYCLE = listOf(
        Triple("Udveg", "Sun", "Inauspicious"),
        Triple("Char", "Venus", "Neutral"),
        Triple("Labh", "Mercury", "Benefic"),
        Triple("Amrit", "Moon", "Excellent"),
        Triple("Kaal", "Saturn", "Avoid"),
        Triple("Shubh", "Jupiter", "Auspicious"),
        Triple("Rog", "Mars", "Avoid")
    )

    private val DAY_START_INDEX = mapOf(
        Calendar.SUNDAY to 0,
        Calendar.MONDAY to 3,
        Calendar.TUESDAY to 6,
        Calendar.WEDNESDAY to 2,
        Calendar.THURSDAY to 5,
        Calendar.FRIDAY to 1,
        Calendar.SATURDAY to 4
    )

    fun computeKpSubLords(
        lagnaSiderealDeg: Double,
        planets: List<PlanetPlacement>
    ): List<KpSubLordPlacement> {
        val entries = mutableListOf<Pair<String, Double>>()
        entries.add("Lagna" to lagnaSiderealDeg)
        planets.forEach { entries.add(it.name to it.longitude) }

        return entries.map { (body, lonRaw) ->
            val lon = ((lonRaw % 360.0) + 360.0) % 360.0
            val signIdx = floor(lon / 30.0).toInt() % 12
            val nakSpan = 360.0 / 27.0
            val nakIdx = floor(lon / nakSpan).toInt().coerceIn(0, 26)
            val starLordIdx = nakIdx % 9
            val posInNak = lon - (nakIdx * nakSpan)

            var cursor = 0.0
            var subLord = VIMSHOTTARI_LORDS[starLordIdx]
            for (i in 0 until 9) {
                val idx = (starLordIdx + i) % 9
                val span = nakSpan * (VIMSHOTTARI_YEARS[idx] / 120.0)
                if (posInNak <= cursor + span + 1e-6) {
                    subLord = VIMSHOTTARI_LORDS[idx]
                    break
                }
                cursor += span
            }

            KpSubLordPlacement(
                body = body,
                signName = SIGNS[signIdx],
                signLord = SIGN_LORDS[signIdx],
                starLord = VIMSHOTTARI_LORDS[starLordIdx],
                subLord = subLord,
                degreeInSign = lon % 30.0
            )
        }
    }

    fun computeMultiDashas(
        birthYear: Int,
        moonLon: Double,
        lagnaSignIdx: Int,
        currentMaha: String,
        currentAntar: String
    ): List<MultiDashaEntry> {
        val nowYear = Calendar.getInstance().get(Calendar.YEAR)
        val age = (nowYear - birthYear).coerceAtLeast(0)
        val nakIdx = floor(moonLon / (360.0 / 27.0)).toInt().coerceIn(0, 26)

        val yogStart = (nakIdx + 1 + 3) % 8
        var yAge = age % 36
        var yogActive = YOGINI_NAMES[yogStart]
        var yogSub = YOGINI_NAMES[(yogStart + 1) % 8]
        for (i in 0 until 8) {
            val pair = YOGINI_NAMES[(yogStart + i) % 8]
            if (yAge < pair.second) {
                yogActive = pair
                yogSub = YOGINI_NAMES[(yogStart + i + 1) % 8]
                break
            }
            yAge -= pair.second
        }

        val charaSignIdx = (lagnaSignIdx + (age / 8)) % 12
        val charaSubIdx = (charaSignIdx + (age % 8)) % 12

        val ashStart = nakIdx % 8
        var aAge = age % 108
        var ashActive = ASHTOTTARI_LORDS[ashStart]
        for (i in 0 until 8) {
            val pair = ASHTOTTARI_LORDS[(ashStart + i) % 8]
            if (aAge < pair.second) {
                ashActive = pair
                break
            }
            aAge -= pair.second
        }

        return listOf(
            MultiDashaEntry("Vimshottari", currentMaha, currentAntar, 120, "Primary Nakshatra-based planetary timeline anchored to Moon."),
            MultiDashaEntry("Yogini Dasha", yogActive.first, yogSub.first.substringBefore(" "), 36, "Fast psychological & situational indicator complementing Vimshottari."),
            MultiDashaEntry("Jaimini Chara", SIGNS[charaSignIdx], SIGNS[charaSubIdx], 108, "Sign-based karmic progression revealing external life chapters."),
            MultiDashaEntry("Ashtottari", ashActive.first, SIGNS[(charaSignIdx + 3) % 12], 108, "Eight-planet conditional Dasha used in Parashari cross-verification.")
        )
    }

    /**
     * Computes ALL 16 Shodashvarga divisional charts (D1..D60) with individual Lagna,
     * planetary placements, house numbers, and automated classical interpretations.
     */
    fun computeAllDivisionalCharts(
        lagnaSignIdx: Int,
        lagnaDegInSign: Double,
        planets: List<PlanetPlacement>
    ): List<DivisionalChartDetail> {
        return VedicPredictionsEngine.DIVISIONAL_METADATA.map { (code, div, title) ->
            val vargaLagnaIdx = computeVargaSign(lagnaSignIdx, lagnaDegInSign, div)
            val vargaPlacements = planets.map { p ->
                val sIdx = computeVargaSign(p.signIndex, p.degreeInSign, div)
                val house = ((sIdx - vargaLagnaIdx + 12) % 12) + 1
                VargaPlacement(
                    planet = p.name,
                    symbol = p.symbol,
                    signIndex = sIdx,
                    signName = SIGNS[sIdx],
                    house = house,
                    isRetrograde = p.isRetrograde
                )
            }
            val draft = DivisionalChartDetail(
                code = code,
                divisor = div,
                title = title,
                lagnaSignIndex = vargaLagnaIdx,
                lagnaSignName = SIGNS[vargaLagnaIdx],
                placements = vargaPlacements,
                prediction = ""
            )
            draft.copy(prediction = VedicPredictionsEngine.predictDivisionalChart(draft))
        }
    }

    fun computeDivisionalMatrix(planets: List<PlanetPlacement>): List<DivisionalPlacementRow> {
        val meta = VedicPredictionsEngine.DIVISIONAL_METADATA
        return planets.map { p ->
            val vargaMap = linkedMapOf<String, String>()
            meta.forEach { (code, div, _) ->
                val signIdx = computeVargaSign(p.signIndex, p.degreeInSign, div)
                vargaMap[code] = SIGNS[signIdx].take(3)
            }
            DivisionalPlacementRow(p.name, vargaMap)
        }
    }

    private val CLASSICAL_DIVISORS: Set<Int> = setOf(
        1, 2, 3, 4, 7, 9, 10, 12, 16, 20, 24, 27, 30, 40, 45, 60
    )

    fun isClassicalShodashvarga(divisor: Int): Boolean = divisor in CLASSICAL_DIVISORS

    /**
     * Resolves ANY divisional chart from D1 through D60.
     * Reuses precomputed Shodashvarga charts (16 canonical charts) verbatim so existing
     * report figures stay 100% consistent, and computes D5/D6/D8/D11 and intermediate
     * harmonic divisions on demand.
     */
    fun computeChartByDivisor(divisor: Int, report: JyotishReport): DivisionalChartDetail {
        val safeDiv = divisor.coerceIn(1, 60)
        report.allDivisionalCharts.firstOrNull { it.divisor == safeDiv }?.let { return it }

        val lagnaDegInSign = ((report.lagnaDegree % 30.0) + 30.0) % 30.0
        val vargaLagnaIdx = computeVargaSign(report.lagnaSignIndex, lagnaDegInSign, safeDiv)
        val vargaPlacements = report.planets.map { p ->
            val sIdx = computeVargaSign(p.signIndex, p.degreeInSign, safeDiv)
            val house = ((sIdx - vargaLagnaIdx + 12) % 12) + 1
            VargaPlacement(
                planet = p.name,
                symbol = p.symbol,
                signIndex = sIdx,
                signName = SIGNS[sIdx],
                house = house,
                isRetrograde = p.isRetrograde
            )
        }
        val code = "D$safeDiv"
        val draft = DivisionalChartDetail(
            code = code,
            divisor = safeDiv,
            title = VargaReferenceData.vargaFullTitle(safeDiv),
            lagnaSignIndex = vargaLagnaIdx,
            lagnaSignName = SIGNS[vargaLagnaIdx],
            placements = vargaPlacements,
            prediction = ""
        )
        return draft.copy(prediction = VedicPredictionsEngine.predictDivisionalChart(draft))
    }

    /**
     * Classical Brihat Parashara Hora Shastra (BPHS) Shodashvarga formulas,
     * plus standard D5/D6/D8/D11 rules and deterministic harmonic progression for D1..D60.
     */
    fun computeVargaSign(rashi: Int, degInSign: Double, div: Int): Int {
        if (div == 1) return rashi % 12
        val isOddSign = (rashi % 2 == 0) // 0=Aries(odd), 1=Taurus(even)
        val part = floor(degInSign / (30.0 / div)).toInt().coerceIn(0, div - 1)
        val modality = rashi % 3 // 0=Movable, 1=Fixed, 2=Dual

        return when (div) {
            2 -> if ((isOddSign && degInSign < 15.0) || (!isOddSign && degInSign >= 15.0)) 4 else 3 // Leo / Cancer
            3 -> (rashi + part * 4) % 12 // Drekkana
            4 -> (rashi + part * 3) % 12 // Chaturthamsa
            5 -> { // Panchamsha (Tajaka / Parashari)
                val oddOrder = intArrayOf(0, 10, 8, 2, 6)
                val evenOrder = intArrayOf(1, 5, 11, 9, 7)
                if (isOddSign) oddOrder[part] else evenOrder[part]
            }
            6 -> ((if (isOddSign) 0 else 6) + part) % 12 // Shashthamsha
            7 -> ((if (isOddSign) rashi else (rashi + 6) % 12) + part) % 12 // Saptamsa
            8 -> { // Ashtamsha: Mov->Aries, Fix->Sag, Dual->Leo
                val start = when (modality) { 0 -> 0; 1 -> 8; else -> 4 }
                (start + part) % 12
            }
            9 -> {
                val start = when (rashi % 4) { 0 -> 0; 1 -> 9; 2 -> 6; else -> 3 }
                (start + part) % 12
            }
            10 -> ((if (isOddSign) rashi else (rashi + 8) % 12) + part) % 12 // Dasamsa
            11 -> ((12 - (rashi % 12)) + part) % 12 // Ekadashamsha / Rudramsha (anti-zodiacal start)
            12 -> (rashi + part) % 12 // Dwadasamsa
            16 -> { // Shodasamsa: Mov->Aries, Fix->Leo, Dual->Sag
                val start = when (modality) { 0 -> 0; 1 -> 4; else -> 8 }
                (start + part) % 12
            }
            20 -> { // Vimsamsa: Mov->Aries, Fix->Sag, Dual->Leo
                val start = when (modality) { 0 -> 0; 1 -> 8; else -> 4 }
                (start + part) % 12
            }
            24 -> { // Chaturvimsamsa: Odd->Leo, Even->Cancer
                val start = if (isOddSign) 4 else 3
                (start + part) % 12
            }
            27 -> { // Bhamsha: Fire->Aries, Earth->Cancer, Air->Libra, Water->Cap
                val start = when (rashi % 4) { 0 -> 0; 1 -> 3; 2 -> 6; else -> 9 }
                (start + part) % 12
            }
            30 -> { // Trimsamsa (Parashari unequal spans)
                if (isOddSign) {
                    when {
                        degInSign < 5.0 -> 0   // Aries (Mars)
                        degInSign < 10.0 -> 10 // Aquarius (Saturn)
                        degInSign < 18.0 -> 8  // Sagittarius (Jupiter)
                        degInSign < 25.0 -> 2  // Gemini (Mercury)
                        else -> 6              // Libra (Venus)
                    }
                } else {
                    when {
                        degInSign < 5.0 -> 1   // Taurus (Venus)
                        degInSign < 12.0 -> 5  // Virgo (Mercury)
                        degInSign < 20.0 -> 11 // Pisces (Jupiter)
                        degInSign < 25.0 -> 9  // Capricorn (Saturn)
                        else -> 7              // Scorpio (Mars)
                    }
                }
            }
            40 -> ((if (isOddSign) 0 else 6) + part) % 12 // Khavedamsa
            45 -> { // Akshavedamsa: Mov->Aries, Fix->Leo, Dual->Sag
                val start = when (modality) { 0 -> 0; 1 -> 4; else -> 8 }
                (start + part) % 12
            }
            60 -> ((rashi + part) % 12) // Shashtiamsa from sign itself per BPHS
            else -> (rashi + part) % 12
        }
    }

    fun computeTajakaAnnual(profile: BirthProfile, lagnaSignIdx: Int): TajakaAnnualInfo {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val completedYears = (currentYear - profile.year).coerceAtLeast(0)
        val munthaIdx = (lagnaSignIdx + completedYears) % 12
        val yearLord = SIGN_LORDS[munthaIdx]
        val punyaIdx = (lagnaSignIdx + completedYears * 3) % 12
        return TajakaAnnualInfo(
            annualYear = currentYear,
            munthaSign = SIGNS[munthaIdx],
            yearLord = yearLord,
            punyaSahamSign = SIGNS[punyaIdx],
            summary = "Varshaphala Muntha sits in ${SIGNS[munthaIdx]} governed by $yearLord; Punya Saham highlights ${SIGNS[punyaIdx]} themes."
        )
    }

    fun computeTodayChoghadiya(): List<ChoghadiyaSlot> {
        val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val startIdx = DAY_START_INDEX[dow] ?: 0
        val windows = listOf(
            "06:00–07:30", "07:30–09:00", "09:00–10:30", "10:30–12:00",
            "12:00–13:30", "13:30–15:00", "15:00–16:30", "16:30–18:00"
        )
        return windows.mapIndexed { i, win ->
            val (name, planet, quality) = CHOGHADIYA_CYCLE[(startIdx + i) % CHOGHADIYA_CYCLE.size]
            ChoghadiyaSlot(name, win, planet, quality)
        }
    }
}
