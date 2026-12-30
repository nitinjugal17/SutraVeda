package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.DivisionalChartDetail
import com.nitinjugal.sutraveda.model.JyotishReport
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/**
 * Deterministic House × All-Divisional-Charts × Past/Present/Future Timeline + Mind-Graph Engine.
 *
 * Collates:
 * - All 12 houses (H1..H12) across D1 and every Shodashvarga chart in `allDivisionalCharts`
 * - Exact Parashari Graha Drishti (7th + Mars 4/8, Jupiter 5/9, Saturn 3/10, Rahu/Ketu 5/9)
 * - Exact Jaimini Rashi Drishti (Movable↔Fixed non-adjacent, Dual↔Dual)
 * - Rules, Regulations & Exceptions (Exaltation/Debility, Neechabhanga cancellation, Combustion,
 *   Retrograde Cheshta, Vargottama, Pushkara, Yogakaraka, Upachaya growth, Badhaka, Kuja
 *   cancellation, Sarvashtakavarga cushion, and Lal Kitab Pakka Ghar / Sleeping houses)
 * - Chronological Past • Present • Future Vimshottari + Yogini activation timeline
 * - Radial Mind-Graph nodes and labeled edges for beginner-friendly visual learning
 */
object HouseTraitTimelineEngine {

    val SIGN_NAMES = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )
    val SIGN_LORDS = listOf(
        "Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury",
        "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter"
    )
    private val EXALT_SIGN = mapOf(
        "Sun" to 0, "Moon" to 1, "Mars" to 9, "Mercury" to 5,
        "Jupiter" to 3, "Venus" to 11, "Saturn" to 6, "Rahu" to 2, "Ketu" to 8
    )
    private val DEBIL_SIGN = mapOf(
        "Sun" to 6, "Moon" to 7, "Mars" to 3, "Mercury" to 11,
        "Jupiter" to 9, "Venus" to 5, "Saturn" to 0, "Rahu" to 8, "Ketu" to 2
    )
    private val OWN_SIGNS = mapOf(
        "Sun" to setOf(4), "Moon" to setOf(3), "Mars" to setOf(0, 7),
        "Mercury" to setOf(2, 5), "Jupiter" to setOf(8, 11),
        "Venus" to setOf(1, 6), "Saturn" to setOf(9, 10)
    )
    private val HOUSE_META: List<Triple<String, String, String>> = listOf(
        Triple("Self & Body", "🌱", "Identity, health, appearance, and life energy"),
        Triple("Money & Speech", "💰", "Savings, family values, voice, and food"),
        Triple("Courage & Skills", "⚡", "Effort, siblings, writing, and short trips"),
        Triple("Home & Peace", "🏡", "Mother, inner comfort, property, and vehicles"),
        Triple("Mind & Joy", "✨", "Intelligence, creativity, romance, and children"),
        Triple("Work & Habits", "🛠️", "Daily service, routines, resilience, and problem-solving"),
        Triple("Love & Partners", "💛", "Marriage, business partnerships, and public ties"),
        Triple("Deep Change", "🔮", "Transformation, research, longevity, and hidden reserves"),
        Triple("Luck & Wisdom", "🧭", "Dharma, mentors, higher study, and long journeys"),
        Triple("Career & Fame", "🚀", "Profession, reputation, leadership, and impact"),
        Triple("Gains & Friends", "🤝", "Income, ambitions, communities, and big wins"),
        Triple("Rest & Foreign", "🌙", "Sleep, foreign lands, spirituality, and letting go")
    )

    data class AspectLink(
        val sourcePlanetOrSign: String,
        val fromHouse: Int,
        val aspectKind: String, // "Parashari" or "Jaimini Sign"
        val aspectLabel: String, // e.g. "9th Aspect (Blessing)", "3rd Aspect (Effort)"
        val nature: String,      // "Supportive", "Dynamic", "Balanced"
        val plainMeaning: String
    )

    data class RuleOrException(
        val tag: String,         // "Rule" or "Exception"
        val title: String,
        val detail: String,
        val isPositive: Boolean
    )

    enum class TimelineRange(val label: String) {
        FIVE_YEARS("5Y Zoom"),
        TWENTY_YEARS("20Y Window"),
        FULL_LIFETIME("Full Life")
    }

    private val VIM_ORDER = listOf("Ketu", "Venus", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Saturn", "Mercury")
    private val VIM_YEARS = mapOf(
        "Ketu" to 7.0, "Venus" to 20.0, "Sun" to 6.0, "Moon" to 10.0,
        "Mars" to 7.0, "Rahu" to 18.0, "Jupiter" to 16.0, "Saturn" to 19.0, "Mercury" to 17.0
    )
    private val PLANET_QUICK_REMEDY = mapOf(
        "Sun" to "Greet the morning Sun & keep promises clearly.",
        "Moon" to "Stay hydrated, honor calm sleep, and journal briefly at night.",
        "Mars" to "Channel energy into steady exercise and gentle speech.",
        "Mercury" to "Keep written notes tidy and read something curious daily.",
        "Jupiter" to "Share honest knowledge and thank a mentor or elder.",
        "Venus" to "Keep your living space neat, bright, and harmonious.",
        "Saturn" to "Help someone working hard and embrace patient routines.",
        "Rahu" to "Focus on one concrete project and avoid impulsive shortcuts.",
        "Ketu" to "Spend 5 quiet minutes breathing or reflecting each morning."
    )

    data class SubPeriodSlice(
        val lord: String,
        val shortLabel: String,
        val dateRange: String,
        val startDecYear: Double,
        val endDecYear: Double,
        val score: Int,
        val isActiveNow: Boolean
    )

    data class TimelinePoint(
        val id: String,
        val phase: String,       // "Past", "Present", "Future"
        val shortLabel: String,  // e.g. "Rah–Mar"
        val fullLabel: String,   // e.g. "Rahu–Mars"
        val dateRange: String,
        val ageRange: String,
        val startDecYear: Double,
        val endDecYear: Double,
        val score: Int,          // 20..98
        val driverReason: String,
        val activeRulesSummary: String,
        val yoginiCrossCheck: String,
        val clockAgreementCount: Int = 1, // 1..3 clocks (Vimshottari + Yogini + Lal Kitab)
        val lalKitabAgeNote: String = "",
        val transitNote: String = "",
        val remedyHint: String = "",
        val isPeakWindow: Boolean = false,
        val isGentleWindow: Boolean = false,
        val subPeriods: List<SubPeriodSlice> = emptyList()
    )

    enum class GraphNodeKind {
        CENTER_HOUSE, LORD, OCCUPANT, PARASHARI_ASPECT, JAIMINI_ASPECT, RULE_EXCEPTION, ACTIVE_CLOCK
    }

    data class MindGraphNode(
        val id: String,
        val label: String,
        val subLabel: String,
        val kind: GraphNodeKind,
        val relationToCenter: String,
        val explanation: String,
        val isPositive: Boolean = true
    )

    data class HouseSummaryPill(
        val house: Int,
        val emoji: String,
        val shortTitle: String,
        val signName: String,
        val lord: String,
        val score: Int,
        val occupantCount: Int
    )

    data class CrossChartHouseTrack(
        val chartCode: String,
        val chartTitle: String,
        val lordSign: String,
        val lordHouse: Int,
        val dignityShort: String
    )

    data class HouseTraitAnalysis(
        val chartCode: String,
        val chartTitle: String,
        val house: Int,
        val houseTitle: String,
        val houseEmoji: String,
        val houseMeaning: String,
        val signIndex: Int,
        val signName: String,
        val lord: String,
        val lordPlacedHouse: Int,
        val lordPlacedSign: String,
        val lordDignity: String,
        val occupants: List<String>,
        val savBindus: Int,
        val overallScore: Int,
        val housePills: List<HouseSummaryPill>,
        val parashariAspects: List<AspectLink>,
        val jaiminiAspects: List<AspectLink>,
        val rulesAndExceptions: List<RuleOrException>,
        val timeline: List<TimelinePoint>,
        val presentIndex: Int,
        val range: TimelineRange = TimelineRange.TWENTY_YEARS,
        val peakIndex: Int = 0,
        val compareHouse: Int? = null,
        val compareHouseLabel: String = "",
        val comparePoints: List<Int> = emptyList(),
        val mindGraphCenter: MindGraphNode,
        val mindGraphSatellites: List<MindGraphNode>,
        val crossChartTracks: List<CrossChartHouseTrack>,
        val plainSummary: String
    )

    fun availableCharts(report: JyotishReport): List<Pair<String, String>> {
        val preferred = listOf("D1", "D9", "D10", "D2", "D4", "D7", "D12", "D24", "D3", "D16", "D20", "D30", "D60")
        val existing = report.allDivisionalCharts.associateBy { it.code }
        val ordered = mutableListOf<Pair<String, String>>()
        preferred.forEach { code ->
            val chart = existing[code]
            if (chart != null) {
                ordered.add(code to friendlyChartTitle(code, chart.title))
            } else if (code == "D1") {
                ordered.add("D1" to "D1 Birth")
            }
        }
        report.allDivisionalCharts.forEach { c ->
            if (ordered.none { it.first == c.code }) {
                ordered.add(c.code to friendlyChartTitle(c.code, c.title))
            }
        }
        return ordered
    }

    fun analyzeHouse(
        profile: BirthProfile?,
        report: JyotishReport,
        houseNumber: Int,
        chartCode: String = "D1",
        range: TimelineRange = TimelineRange.TWENTY_YEARS,
        compareHouse: Int? = null
    ): HouseTraitAnalysis {
        val safeHouse = houseNumber.coerceIn(1, 12)
        val av = report.ashtakavargaReport ?: AshtakavargaEngine.compute(report.planets, report.lagnaSignIndex)
        val pro = ParasharaProEngine.analyze(profile, report)
        val lal = LalKitabEngine.analyze(profile, report)
        val birthYear = profile?.year ?: (Calendar.getInstance().get(Calendar.YEAR) - lal.currentAgeYears)

        // Resolve placements from chosen divisional chart (D1 or any D2..D60)
        val divDetail: DivisionalChartDetail? = report.allDivisionalCharts.firstOrNull { it.code.equals(chartCode, ignoreCase = true) }
        val effectiveCode = divDetail?.code ?: "D1"
        val effectiveTitle = friendlyChartTitle(effectiveCode, divDetail?.title ?: "Birth Chart (Rashi)")
        val lagnaSignIdx = divDetail?.lagnaSignIndex ?: report.lagnaSignIndex

        // Normalize planet -> (house 1..12, signIndex 0..11, signName, isRetro)
        data class ChartPos(val planet: String, val house: Int, val signIdx: Int, val signName: String, val isRetro: Boolean)
        val chartPositions: List<ChartPos> = if (divDetail != null && divDetail.placements.isNotEmpty()) {
            divDetail.placements.map { p ->
                ChartPos(p.planet, p.house.coerceIn(1, 12), p.signIndex.floorMod(12), p.signName, p.isRetrograde)
            }
        } else {
            report.planets.map { p ->
                ChartPos(p.name, p.house.coerceIn(1, 12), p.signIndex.floorMod(12), p.signName, p.isRetrograde)
            }
        }

        // Compute quick pills for ALL 12 houses in this selected chart
        val housePills = (1..12).map { h ->
            val hSignIdx = (lagnaSignIdx + h - 1) % 12
            val hLord = SIGN_LORDS[hSignIdx]
            val occ = chartPositions.filter { it.house == h }
            val lordPos = chartPositions.firstOrNull { it.planet == hLord }
            val bindu = av.savHouseBindus.getOrElse(h - 1) { 28 }
            val score = quickHouseScore(h, hSignIdx, hLord, lordPos?.signIdx, lordPos?.house, occ.map { it.planet }, bindu, chartPositions)
            val meta = HOUSE_META[h - 1]
            HouseSummaryPill(h, meta.second, meta.first, SIGN_NAMES[hSignIdx], hLord, score, occ.size)
        }

        val targetSignIdx = (lagnaSignIdx + safeHouse - 1) % 12
        val targetSignName = SIGN_NAMES[targetSignIdx]
        val lord = SIGN_LORDS[targetSignIdx]
        val lordPos = chartPositions.firstOrNull { it.planet == lord }
        val lordHouse = lordPos?.house ?: 1
        val lordSignIdx = lordPos?.signIdx ?: targetSignIdx
        val lordSignName = lordPos?.signName ?: targetSignName
        val lordDignity = dignityLabel(lord, lordSignIdx)
        val occupants = chartPositions.filter { it.house == safeHouse }
        val savBindus = av.savHouseBindus.getOrElse(safeHouse - 1) { 28 }

        // === 1. Exact Parashari Graha Drishti (Full Aspects into safeHouse) ===
        val parashariAspects = buildList {
            chartPositions.forEach { p ->
                val dist = ((safeHouse - p.house + 12) % 12) + 1 // 1..12 inclusive
                val hit = when {
                    dist == 7 -> "7th Aspect"
                    p.planet == "Mars" && (dist == 4 || dist == 8) -> "${ordinalShort(dist)} Special Aspect"
                    p.planet == "Jupiter" && (dist == 5 || dist == 9) -> "${ordinalShort(dist)} Blessing Aspect"
                    p.planet == "Saturn" && (dist == 3 || dist == 10) -> "${ordinalShort(dist)} Discipline Aspect"
                    (p.planet == "Rahu" || p.planet == "Ketu") && (dist == 5 || dist == 9) -> "${ordinalShort(dist)} Trinal Aspect (Classical)"
                    else -> null
                }
                if (hit != null) {
                    val isBenefic = p.planet in setOf("Jupiter", "Venus", "Mercury", "Moon")
                    val nature = when {
                        p.planet == "Jupiter" -> "Supportive"
                        isBenefic -> "Supportive"
                        p.planet == "Saturn" -> "Dynamic"
                        else -> "Balanced"
                    }
                    val meaning = when (p.planet) {
                        "Jupiter" -> "Expands, protects, and brings wise guidance into House $safeHouse."
                        "Saturn" -> "Tests patience early, then builds rock-solid lasting results in House $safeHouse."
                        "Mars" -> "Adds bold drive, quick action, and occasional friction — channel energy calmly."
                        "Venus" -> "Softens conflict and adds warmth, harmony, or artistic polish."
                        "Mercury" -> "Sharpens communication, curiosity, learning, and practical planning."
                        "Sun" -> "Illuminates visibility, dignity, and leadership responsibility."
                        "Moon" -> "Adds emotional care, sensitivity, and changing rhythms."
                        "Rahu" -> "Amplifies ambition, innovation, or unconventional paths."
                        else -> "Deepens intuition, focus, detachment, and spiritual insight."
                    }
                    add(AspectLink(p.planet, p.house, "Parashari", hit, nature, meaning))
                }
            }
        }

        // === 2. Exact Jaimini Rashi Drishti (Sign-to-Sign Aspects) ===
        val jaiminiAspects = buildList {
            for (s in 0..11) {
                if (s == targetSignIdx) continue
                if (jaiminiSignAspects(s, targetSignIdx)) {
                    val hFromLagna = ((s - lagnaSignIdx + 12) % 12) + 1
                    val residents = chartPositions.filter { it.signIdx == s }.map { it.planet }
                    val resNote = if (residents.isNotEmpty()) "Carrying ${residents.joinToString(", ")}." else "Pure sign energy."
                    add(
                        AspectLink(
                            sourcePlanetOrSign = SIGN_NAMES[s],
                            fromHouse = hFromLagna,
                            aspectKind = "Jaimini Sign",
                            aspectLabel = "${signModality(s)} → ${signModality(targetSignIdx)}",
                            nature = if (residents.any { it in setOf("Jupiter", "Venus") }) "Supportive" else "Balanced",
                            plainMeaning = "Jaimini rule: ${SIGN_NAMES[s]} (H$hFromLagna) gazes on $targetSignName. $resNote"
                        )
                    )
                }
            }
        }

        // === 3. Rules, Regulations & Classical Exceptions ===
        val rulesAndExceptions = buildList {
            // Lord dignity + Neechabhanga Exception
            when (lordDignity) {
                "Exalted" -> add(RuleOrException("Rule", "$lord Exalted (Uchcha)", "House lord sits at peak strength in $lordSignName — amplifies positive outcomes.", true))
                "Own Sign" -> add(RuleOrException("Rule", "$lord Own Sign (Swakshetra)", "House lord rules its own sign $lordSignName, creating steady self-reliance.", true))
                "Debilitated" -> {
                    val debLord = SIGN_LORDS[lordSignIdx]
                    val exaltLord = EXALT_SIGN[lord]?.let { SIGN_LORDS[it] }
                    val moonSignIdx = chartPositions.firstOrNull { it.planet == "Moon" }?.signIdx ?: lagnaSignIdx
                    val kendras = setOf(1, 4, 7, 10)
                    val debLordPos = chartPositions.firstOrNull { it.planet == debLord }
                    val exaltLordPos = exaltLord?.let { el -> chartPositions.firstOrNull { it.planet == el } }
                    val inKendraFromLagna = (debLordPos?.house in kendras) || (exaltLordPos?.house in kendras)
                    val inKendraFromMoon = debLordPos?.let { ((it.signIdx - moonSignIdx + 12) % 12) + 1 in kendras } == true
                    if (inKendraFromLagna || inKendraFromMoon) {
                        add(RuleOrException("Exception", "Neechabhanga (Debility Cancelled)", "$lord is debilitated in $lordSignName, BUT its dispositor ($debLord) anchors a Kendra — struggle turns into rising resilience!", true))
                    } else {
                        add(RuleOrException("Rule", "$lord Debilitated (Neecha)", "$lord sits in $lordSignName — asks for gentle patience, humility, and steady practice.", false))
                    }
                }
                else -> add(RuleOrException("Rule", "$lord in $lordSignName (H$lordHouse)", "Lord works with balanced everyday energy from the ${ordinalShort(lordHouse)} house.", true))
            }

            // Avastha exceptions (Combust, Retrograde, Vargottama, Pushkara)
            val lordAvastha = pro.avasthas.firstOrNull { it.planet == lord }
            val lordD1 = report.planets.firstOrNull { it.name == lord }
            if (lordAvastha != null) {
                if (lordAvastha.isVargottama) {
                    add(RuleOrException("Exception", "$lord Vargottama (D1 = D9)", "Same sign in both birth & Navamsa charts — doubles consistency and inner staying power.", true))
                }
                if (lordAvastha.isPushkaraNavamsa) {
                    add(RuleOrException("Exception", "$lord in Pushkara Navamsa", "Nourishing classical zone — softens setbacks and helps recovery.", true))
                }
                if (lordAvastha.isCombust) {
                    add(RuleOrException("Exception", "$lord Combust (Asta)", "Close to Sun — results turn inward or shine behind the scenes until patience matures.", false))
                }
                if (lordAvastha.isRetrograde && lord !in setOf("Rahu", "Ketu")) {
                    add(RuleOrException("Exception", "$lord Retrograde (Vakri)", "Higher Cheshta Bala — themes revisit, refine, and often grow stronger over time.", true))
                }
            } else if (lordD1?.isRetrograde == true && lord !in setOf("Rahu", "Ketu")) {
                add(RuleOrException("Exception", "$lord Retrograde (Vakri)", "Themes revisit and deepen before delivering durable results.", true))
            }

            // Yogakaraka Rule
            val yogakaraka = when (lagnaSignIdx) {
                1, 6 -> "Saturn"
                3, 4 -> "Mars"
                9, 10 -> "Venus"
                else -> null
            }
            if (yogakaraka != null && (lord == yogakaraka || occupants.any { it.planet == yogakaraka })) {
                add(RuleOrException("Exception", "Yogakaraka ($yogakaraka)", "For ${SIGN_NAMES[lagnaSignIdx]} rising, $yogakaraka rules both Kendra & Trikona — golden blessing when active!", true))
            }

            // Upachaya Growth Rule
            if (safeHouse in setOf(3, 6, 10, 11)) {
                add(RuleOrException("Rule", "Upachaya (Growth House)", "Houses 3, 6, 10, and 11 improve noticeably with age, courage, and steady effort.", true))
            }

            // Badhaka Regulation
            val badhakaHouse = when (lagnaSignIdx % 3) {
                0 -> 11 // Movable
                1 -> 9  // Fixed
                else -> 7 // Dual
            }
            if (safeHouse == badhakaHouse) {
                add(RuleOrException("Exception", "Badhaka House (H$badhakaHouse)", "Classical hurdle house for ${SIGN_NAMES[lagnaSignIdx]} rising — move thoughtfully with written clarity.", false))
            }

            // Kuja / Mars Exception (for H1, H2, H4, H7, H8, H12)
            val marsOcc = occupants.firstOrNull { it.planet == "Mars" }
            if (marsOcc != null && safeHouse in setOf(1, 2, 4, 7, 8, 12)) {
                val jupAspects = parashariAspects.any { it.sourcePlanetOrSign == "Jupiter" }
                val ownOrExalt = dignityLabel("Mars", marsOcc.signIdx) in setOf("Own Sign", "Exalted")
                if (jupAspects || ownOrExalt) {
                    add(RuleOrException("Exception", "Mars Intensity Softened", "Mars in H$safeHouse is balanced by ${if (jupAspects) "Jupiter's aspect" else "own/exalted dignity"} — energy turns protective!", true))
                }
            }

            // Sarvashtakavarga Cushion Rule
            val savMsg = when {
                savBindus >= 30 -> RuleOrException("Rule", "SAV Strong Cushion ($savBindus bindus)", "Above 28 classical mark — shields this house smoothly during tough transits.", true)
                savBindus >= 25 -> RuleOrException("Rule", "SAV Balanced ($savBindus bindus)", "Near classical average (28) — steady planning produces dependable results.", true)
                else -> RuleOrException("Rule", "SAV Sensitive ($savBindus bindus)", "Below 25 bindus — pace major decisions calmly and avoid rushing.", false)
            }
            add(savMsg)

            // Lal Kitab Pakka Ghar & Soya (Sleeping) check
            if (safeHouse in lal.sleepingHouses) {
                add(RuleOrException("Exception", "Lal Kitab Soya (Sleeping H$safeHouse)", "No occupant or planet waking this house directly — activates through steady habits & annual Varshphal shifts.", false))
            }
            val lkMatch = lal.planetEntries.firstOrNull { it.planet == lord }
            if (lkMatch != null && lkMatch.status.contains("Pakka", ignoreCase = true)) {
                add(RuleOrException("Rule", "Lal Kitab Pakka Ghar ($lord)", "$lord sits in its permanent home house (H${lkMatch.pakkaGhar}) — adds steady protection.", true))
            }
        }

        val overallScore = housePills[safeHouse - 1].score

        // === 4. Chronological Past • Present • Future Multi-Clock Timeline ===
        val allAntars = report.dashas.flatMap { m ->
            m.antardashas.map { a -> Triple(m.lord, a.lord, a) }
        }.sortedBy { it.third.startYear }

        val nowDec = report.currentDecimalYear
        val aspectingPlanetNames = parashariAspects.map { it.sourcePlanetOrSign }.toSet()
        val jaiminiAspectingResidents = jaiminiAspects.flatMap { asp ->
            val sIdx = SIGN_NAMES.indexOf(asp.sourcePlanetOrSign)
            if (sIdx >= 0) chartPositions.filter { it.signIdx == sIdx }.map { it.planet } else emptyList()
        }.toSet()
        val occNames = occupants.map { it.planet }.toSet()

        fun scorePlanetForHouse(pName: String, hNum: Int, hLord: String, hOcc: Set<String>, hPasp: Set<String>, hJasp: Set<String>, weight: Double): Int {
            var delta = 0
            val pPos = chartPositions.firstOrNull { it.planet == pName }
            val shad = pro.shadbala.firstOrNull { it.planet == pName }
            val dig = pPos?.let { dignityLabel(pName, it.signIdx) } ?: "Neutral"
            when {
                pName in hOcc -> delta += (20 * weight).toInt()
                pName == hLord -> delta += (18 * weight).toInt()
                pName in hPasp -> delta += (12 * weight).toInt()
                pName in hJasp -> delta += (7 * weight).toInt()
            }
            if (shad != null) {
                if (shad.ratioPct >= 115.0) delta += (5 * weight).toInt()
                else if (shad.ratioPct < 85.0) delta -= (5 * weight).toInt()
            }
            if (dig == "Exalted" || dig == "Own Sign") delta += (5 * weight).toInt()
            else if (dig == "Debilitated") delta -= (6 * weight).toInt()
            return delta
        }

        fun buildSubPeriods(mahaLord: String, antarLord: String, startY: Double, endY: Double): List<SubPeriodSlice> {
            val startIdx = VIM_ORDER.indexOf(antarLord).takeIf { it >= 0 } ?: 0
            val span = (endY - startY).coerceAtLeast(0.05)
            var cursor = startY
            return (0 until 9).map { step ->
                val pLord = VIM_ORDER[(startIdx + step) % 9]
                val pSpan = span * ((VIM_YEARS[pLord] ?: 13.33) / 120.0)
                val sEnd = if (step == 8) endY else cursor + pSpan
                var subScore = (savBindus * 2).coerceIn(36, 70)
                subScore += scorePlanetForHouse(mahaLord, safeHouse, lord, occNames, aspectingPlanetNames, jaiminiAspectingResidents, 0.35)
                subScore += scorePlanetForHouse(antarLord, safeHouse, lord, occNames, aspectingPlanetNames, jaiminiAspectingResidents, 0.65)
                subScore += scorePlanetForHouse(pLord, safeHouse, lord, occNames, aspectingPlanetNames, jaiminiAspectingResidents, 0.85)
                val slice = SubPeriodSlice(
                    lord = pLord,
                    shortLabel = pLord.take(3),
                    dateRange = "${formatDecMonthYear(cursor)} – ${formatDecMonthYear(sEnd)}",
                    startDecYear = cursor,
                    endDecYear = sEnd,
                    score = subScore.coerceIn(22, 98),
                    isActiveNow = nowDec >= cursor && nowDec < sEnd
                )
                cursor = sEnd
                slice
            }
        }

        fun buildTransitNote(startY: Double, endY: Double): String {
            if (abs((startY + endY) * 0.5 - nowDec) > 4.0) return ""
            val sat = report.transits.firstOrNull { it.planet == "Saturn" }
            val jup = report.transits.firstOrNull { it.planet == "Jupiter" }
            return listOfNotNull(
                sat?.let { "Saturn H${it.houseFromMoon} from Moon" },
                jup?.let { "Jupiter H${it.houseFromMoon} from Moon" }
            ).joinToString(" • ")
        }

        val rawTimeline: List<TimelinePoint> = when (range) {
            TimelineRange.FULL_LIFETIME -> {
                report.dashas.filter { it.endYear >= birthYear.toDouble() }.take(9).map { m ->
                    val phase = when {
                        m.endYear <= nowDec -> "Past"
                        nowDec in m.startYear..m.endYear -> "Present"
                        else -> "Future"
                    }
                    val midYr = (m.startYear + m.endYear) * 0.5
                    val yogini = report.yoginiDashas.firstOrNull { midYr >= it.startYear && midYr < it.endYear }
                    var score = (savBindus * 2).coerceIn(36, 72)
                    score += scorePlanetForHouse(m.lord, safeHouse, lord, occNames, aspectingPlanetNames, jaiminiAspectingResidents, 1.15)
                    if (safeHouse in setOf(3, 6, 10, 11) && phase == "Future") score += 5
                    val yogSupports = yogini != null && (yogini.planetRuler == lord || yogini.planetRuler in occNames || yogini.planetRuler in aspectingPlanetNames)
                    if (yogSupports) score += 5
                    val startAge = (m.startYear.toInt() - birthYear).coerceAtLeast(0)
                    val endAge = (m.endYear.toInt() - birthYear).coerceAtLeast(startAge)
                    val midAge = ((startAge + endAge) / 2).coerceAtLeast(1)
                    val lkOk = (midAge % 12 in setOf(0, 1, 4, 8, 10)) || m.lord == lord
                    val clocks = 1 + (if (yogSupports) 1 else 0) + (if (lkOk) 1 else 0)
                    val reason = when {
                        m.lord in occNames -> "${m.lord} Mahadasha occupies H$safeHouse directly — major defining life chapter."
                        m.lord == lord -> "${m.lord} Mahadasha rules H$safeHouse — headline decade for ${HOUSE_META[safeHouse - 1].first}."
                        m.lord in aspectingPlanetNames -> "${m.lord} Mahadasha casts a Parashari aspect into H$safeHouse."
                        else -> "${m.lord} Mahadasha guides background growth for ${HOUSE_META[safeHouse - 1].first}."
                    }
                    val activeAntar = m.antardashas.firstOrNull { nowDec in it.startYear..it.endYear } ?: m.antardashas.firstOrNull()
                    TimelinePoint(
                        id = "maha_${m.lord}_${m.startYear.toInt()}",
                        phase = phase,
                        shortLabel = m.lord.take(3) + " '${(m.startYear.toInt() % 100).toString().padStart(2, '0')}",
                        fullLabel = "${m.lord} Mahadasha",
                        dateRange = "${m.startDateStr} – ${m.endDateStr}",
                        ageRange = "Age $startAge–$endAge",
                        startDecYear = m.startYear,
                        endDecYear = m.endYear,
                        score = score.coerceIn(22, 98),
                        driverReason = reason,
                        activeRulesSummary = if (safeHouse in setOf(3, 6, 10, 11)) "Upachaya • $lordDignity" else "$lordDignity • SAV $savBindus",
                        yoginiCrossCheck = yogini?.let { "${it.yoginiName} (${it.planetRuler})" } ?: "Yogini Sync",
                        clockAgreementCount = clocks,
                        lalKitabAgeNote = "Lal Kitab cycle age ~$midAge (${if (lkOk) "Supportive" else "Steady"} Varshphal)",
                        transitNote = buildTransitNote(m.startYear, m.endYear),
                        remedyHint = PLANET_QUICK_REMEDY[m.lord].orEmpty(),
                        subPeriods = activeAntar?.let { buildSubPeriods(m.lord, it.lord, it.startYear, it.endYear) }.orEmpty()
                    )
                }
            }
            TimelineRange.FIVE_YEARS -> {
                // Sample a true ~5-year window (now - 2.0y .. now + 3.0y) at Pratyantardasha precision,
                // guaranteeing the active Present slice is always included & centered.
                val curIdx = allAntars.indexOfFirst { nowDec >= it.third.startYear && nowDec < it.third.endYear }.takeIf { it >= 0 } ?: 0
                val zoomAntars = allAntars.subList((curIdx - 2).coerceAtLeast(0), (curIdx + 4).coerceAtMost(allAntars.size))
                val expanded = zoomAntars.flatMap { (mLord, aLord, a) ->
                    buildSubPeriods(mLord, aLord, a.startYear, a.endYear).map { sp ->
                        Triple(mLord, aLord, sp)
                    }
                }
                val window = expanded.filter { it.third.endDecYear >= nowDec - 2.0 && it.third.startDecYear <= nowDec + 3.0 }
                    .ifEmpty { expanded }
                val activePos = window.indexOfFirst { it.third.isActiveNow }
                    .takeIf { it >= 0 }
                    ?: window.indices.minByOrNull { abs((window[it].third.startDecYear + window[it].third.endDecYear) * 0.5 - nowDec) }
                    ?: (window.size / 2)
                val selected = if (window.size <= 12) {
                    window
                } else {
                    val pastPool = window.subList(0, activePos)
                    val futurePool = window.subList((activePos + 1).coerceAtMost(window.size), window.size)
                    fun sampleEven(pool: List<Triple<String, String, SubPeriodSlice>>, count: Int): List<Triple<String, String, SubPeriodSlice>> {
                        if (pool.isEmpty() || count <= 0) return emptyList()
                        if (pool.size <= count) return pool
                        if (count == 1) return listOf(pool[pool.size / 2])
                        return (0 until count).map { k ->
                            val idx = ((k.toDouble() * (pool.size - 1)) / (count - 1)).toInt().coerceIn(0, pool.lastIndex)
                            pool[idx]
                        }.distinctBy { it.third.startDecYear }
                    }
                    val pastPick = sampleEven(pastPool, 5)
                    val futurePick = sampleEven(futurePool, 6)
                    pastPick + listOf(window[activePos]) + futurePick
                }
                selected.map { (mLord, aLord, sp) ->
                    val phase = when {
                        sp.isActiveNow -> "Present"
                        sp.endDecYear <= nowDec -> "Past"
                        else -> "Future"
                    }
                    val midYr = (sp.startDecYear + sp.endDecYear) * 0.5
                    val yogini = report.yoginiDashas.firstOrNull { midYr >= it.startYear && midYr < it.endYear }
                    val yogSupports = yogini != null && (yogini.planetRuler == sp.lord || yogini.planetRuler in occNames || yogini.planetRuler == lord)
                    val ageNow = (midYr.toInt() - birthYear).coerceAtLeast(1)
                    val lkSupport = sp.lord == lord || sp.lord in occNames || (ageNow % 12 in setOf(0, 1, 4, 8, 10))
                    val clocks = 1 + (if (yogSupports) 1 else 0) + (if (lkSupport) 1 else 0)
                    TimelinePoint(
                        id = "pd_${mLord}_${aLord}_${sp.lord}_${sp.startDecYear.toInt()}_${(sp.startDecYear * 12).toInt()}",
                        phase = phase,
                        shortLabel = "${aLord.take(2)}/${sp.lord.take(3)}",
                        fullLabel = "$mLord–$aLord–${sp.lord}",
                        dateRange = sp.dateRange,
                        ageRange = "Age $ageNow",
                        startDecYear = sp.startDecYear,
                        endDecYear = sp.endDecYear,
                        score = sp.score,
                        driverReason = when {
                            sp.lord in occNames -> "Pratyantar ${sp.lord} sits right inside H$safeHouse — immediate trigger!"
                            sp.lord == lord -> "Pratyantar ${sp.lord} rules H$safeHouse — sharp focus window."
                            sp.lord in aspectingPlanetNames -> "Pratyantar ${sp.lord} aspects H$safeHouse — notable movement."
                            else -> "Fine sub-window inside $mLord–$aLord steered by ${sp.lord}."
                        },
                        activeRulesSummary = "5Y Sub-Cycle • ${if (yogSupports) "Yogini Confirmed" else "Standard"}",
                        yoginiCrossCheck = yogini?.let { "${it.yoginiName} (${it.planetRuler})" } ?: "Yogini Sync",
                        clockAgreementCount = clocks,
                        lalKitabAgeNote = "Varshphal Age $ageNow (${if (lkSupport) "Aligned" else "Balanced"})",
                        transitNote = buildTransitNote(sp.startDecYear, sp.endDecYear),
                        remedyHint = PLANET_QUICK_REMEDY[sp.lord].orEmpty(),
                        subPeriods = emptyList()
                    )
                }
            }
            TimelineRange.TWENTY_YEARS -> {
                val currentIdx = allAntars.indexOfFirst { nowDec >= it.third.startYear && nowDec < it.third.endYear }
                    .takeIf { it >= 0 } ?: 0
                val startSlice = (currentIdx - 4).coerceAtLeast(0)
                val endSlice = (currentIdx + 6).coerceAtMost(allAntars.size)
                allAntars.subList(startSlice, endSlice).map { (mahaLord, antarLord, antar) ->
                    val phase = when {
                        antar.endYear <= nowDec -> "Past"
                        nowDec in antar.startYear..antar.endYear -> "Present"
                        else -> "Future"
                    }
                    val reasons = mutableListOf<String>()
                    var score = (savBindus * 2).coerceIn(36, 72)
                    listOf(Triple(mahaLord, 0.55, "Maha"), Triple(antarLord, 1.0, "Antar")).forEach { (pName, w, role) ->
                        score += scorePlanetForHouse(pName, safeHouse, lord, occNames, aspectingPlanetNames, jaiminiAspectingResidents, w)
                        when {
                            pName in occNames -> reasons.add("$role $pName sits inside H$safeHouse")
                            pName == lord -> reasons.add("$role $pName rules H$safeHouse")
                            pName in aspectingPlanetNames -> reasons.add("$role $pName aspects H$safeHouse")
                            pName in jaiminiAspectingResidents -> reasons.add("$role $pName sign-aspects H$safeHouse")
                        }
                    }
                    if (safeHouse in setOf(3, 6, 10, 11) && phase == "Future") score += 4

                    val midYr = (antar.startYear + antar.endYear) * 0.5
                    val yogini = report.yoginiDashas.firstOrNull { midYr >= it.startYear && midYr < it.endYear }
                    val yogSupports = yogini != null && (yogini.planetRuler == lord || yogini.planetRuler in occNames || yogini.planetRuler in aspectingPlanetNames)
                    if (yogSupports) score += 4
                    val startAge = (antar.startYear.toInt() - birthYear).coerceAtLeast(0)
                    val endAge = (antar.endYear.toInt() - birthYear).coerceAtLeast(startAge)
                    val midAge = ((startAge + endAge) / 2).coerceAtLeast(1)
                    val lkEntry = lal.planetEntries.firstOrNull { it.planet == antarLord }
                    val lkSupport = lkEntry?.status?.contains("Pakka", ignoreCase = true) == true || (midAge % 12 in setOf(0, 1, 4, 8, 10))
                    val clocks = 1 + (if (yogSupports) 1 else 0) + (if (lkSupport) 1 else 0)
                    val reasonText = if (reasons.isEmpty()) {
                        "Indirect background window via $mahaLord–$antarLord; steady effort sustains House $safeHouse."
                    } else {
                        reasons.take(2).joinToString(" • ") + "."
                    }
                    val rulesTag = buildList {
                        if (safeHouse in setOf(3, 6, 10, 11)) add("Upachaya")
                        if (lordDignity in setOf("Exalted", "Own Sign")) add(lordDignity)
                        if (rulesAndExceptions.any { it.title.contains("Neechabhanga") }) add("Neechabhanga")
                        if (rulesAndExceptions.any { it.title.contains("Vargottama") }) add("Vargottama")
                    }.joinToString(" • ").ifBlank { "Standard Parashari & SAV" }

                    TimelinePoint(
                        id = "${mahaLord}_${antarLord}_${antar.startYear.toInt()}",
                        phase = phase,
                        shortLabel = "${mahaLord.take(3)}–${antarLord.take(3)}",
                        fullLabel = "$mahaLord–$antarLord",
                        dateRange = "${antar.startDateStr} – ${antar.endDateStr}",
                        ageRange = "Age $startAge–$endAge",
                        startDecYear = antar.startYear,
                        endDecYear = antar.endYear,
                        score = score.coerceIn(22, 98),
                        driverReason = reasonText,
                        activeRulesSummary = rulesTag,
                        yoginiCrossCheck = yogini?.let { "${it.yoginiName} (${it.planetRuler})" } ?: "Yogini Sync",
                        clockAgreementCount = clocks,
                        lalKitabAgeNote = "Lal Kitab Age $midAge • ${lkEntry?.let { "${it.planet} → H${it.varshphalHouse}" } ?: "Balanced"}",
                        transitNote = buildTransitNote(antar.startYear, antar.endYear),
                        remedyHint = PLANET_QUICK_REMEDY[antarLord].orEmpty(),
                        subPeriods = buildSubPeriods(mahaLord, antarLord, antar.startYear, antar.endYear)
                    )
                }
            }
        }

        val maxScore = rawTimeline.maxOfOrNull { it.score } ?: 0
        val minScore = rawTimeline.minOfOrNull { it.score } ?: 0
        val timeline = rawTimeline.map { pt ->
            pt.copy(
                isPeakWindow = pt.score == maxScore && rawTimeline.size >= 2,
                isGentleWindow = pt.score == minScore && maxScore > minScore
            )
        }
        val peakIdx = timeline.indexOfFirst { it.isPeakWindow }.coerceAtLeast(0)
        val presentIdx = timeline.indexOfFirst { it.phase == "Present" }.takeIf { it >= 0 }
            ?: (timeline.size / 2).coerceIn(0, (timeline.size - 1).coerceAtLeast(0))

        // === 4b. Optional 2-Trait Compare Curve aligned point-for-point ===
        val safeCompare = compareHouse?.takeIf { it in 1..12 && it != safeHouse }
        val comparePoints: List<Int>
        val compareLabel: String
        if (safeCompare != null) {
            val cSignIdx = (lagnaSignIdx + safeCompare - 1) % 12
            val cLord = SIGN_LORDS[cSignIdx]
            val cBindus = av.savHouseBindus.getOrElse(safeCompare - 1) { 28 }
            val cOcc = chartPositions.filter { it.house == safeCompare }.map { it.planet }.toSet()
            val cPasp = chartPositions.filter { p ->
                val dist = ((safeCompare - p.house + 12) % 12) + 1
                dist == 7 || (p.planet == "Mars" && dist in setOf(4, 8)) ||
                    (p.planet == "Jupiter" && dist in setOf(5, 9)) ||
                    (p.planet == "Saturn" && dist in setOf(3, 10)) ||
                    ((p.planet == "Rahu" || p.planet == "Ketu") && dist in setOf(5, 9))
            }.map { it.planet }.toSet()
            val cJasp = (0..11).filter { it != cSignIdx && jaiminiSignAspects(it, cSignIdx) }
                .flatMap { sIdx -> chartPositions.filter { it.signIdx == sIdx }.map { it.planet } }.toSet()
            val cMeta = HOUSE_META[safeCompare - 1]
            compareLabel = "${cMeta.second} H$safeCompare ${cMeta.first.substringBefore(" ")}"
            comparePoints = timeline.map { tp ->
                val parts = tp.fullLabel.replace(" Mahadasha", "").split("–")
                var sc = (cBindus * 2).coerceIn(36, 72)
                if (parts.size == 1) {
                    sc += scorePlanetForHouse(parts[0], safeCompare, cLord, cOcc, cPasp, cJasp, 1.15)
                } else if (parts.size == 2) {
                    sc += scorePlanetForHouse(parts[0], safeCompare, cLord, cOcc, cPasp, cJasp, 0.55)
                    sc += scorePlanetForHouse(parts[1], safeCompare, cLord, cOcc, cPasp, cJasp, 1.0)
                } else {
                    sc += scorePlanetForHouse(parts[0], safeCompare, cLord, cOcc, cPasp, cJasp, 0.35)
                    sc += scorePlanetForHouse(parts[1], safeCompare, cLord, cOcc, cPasp, cJasp, 0.65)
                    sc += scorePlanetForHouse(parts[2], safeCompare, cLord, cOcc, cPasp, cJasp, 0.85)
                }
                sc.coerceIn(22, 98)
            }
        } else {
            comparePoints = emptyList()
            compareLabel = ""
        }

        // === 5. Radial Mind-Graph Nodes ===
        val meta = HOUSE_META[safeHouse - 1]
        val centerNode = MindGraphNode(
            id = "center_h$safeHouse",
            label = "H$safeHouse ${meta.first.substringBefore(" ")}",
            subLabel = "$targetSignName • $effectiveCode • $overallScore/100",
            kind = GraphNodeKind.CENTER_HOUSE,
            relationToCenter = "Selected Trait",
            explanation = "${meta.second} ${meta.first}: ${meta.third}. Ruled by $lord, carrying $savBindus Sarvashtakavarga bindus in $effectiveTitle."
        )

        val satellites = buildList {
            add(
                MindGraphNode(
                    id = "lord_$lord",
                    label = lord,
                    subLabel = "H$lordHouse • $lordDignity",
                    kind = GraphNodeKind.LORD,
                    relationToCenter = "Rules H$safeHouse",
                    explanation = "$lord owns $targetSignName (House $safeHouse) and sits in $lordSignName (House $lordHouse) with $lordDignity dignity.",
                    isPositive = lordDignity != "Debilitated"
                )
            )
            occupants.take(3).forEach { occ ->
                val dig = dignityLabel(occ.planet, occ.signIdx)
                add(
                    MindGraphNode(
                        id = "occ_${occ.planet}",
                        label = occ.planet,
                        subLabel = "Inside H$safeHouse • $dig",
                        kind = GraphNodeKind.OCCUPANT,
                        relationToCenter = "Lives Here",
                        explanation = "${occ.planet} directly occupies House $safeHouse ($targetSignName) in $effectiveCode, shaping this trait daily ($dig).",
                        isPositive = dig != "Debilitated"
                    )
                )
            }
            parashariAspects.filter { it.sourcePlanetOrSign != lord }.take(3).forEach { asp ->
                add(
                    MindGraphNode(
                        id = "pasp_${asp.sourcePlanetOrSign}",
                        label = asp.sourcePlanetOrSign,
                        subLabel = asp.aspectLabel.substringBefore(" "),
                        kind = GraphNodeKind.PARASHARI_ASPECT,
                        relationToCenter = asp.aspectLabel,
                        explanation = "${asp.sourcePlanetOrSign} from House ${asp.fromHouse}: ${asp.plainMeaning}",
                        isPositive = asp.nature != "Dynamic"
                    )
                )
            }
            jaiminiAspects.take(2).forEach { jAsp ->
                add(
                    MindGraphNode(
                        id = "jasp_${jAsp.sourcePlanetOrSign}",
                        label = jAsp.sourcePlanetOrSign,
                        subLabel = "Sign Aspect",
                        kind = GraphNodeKind.JAIMINI_ASPECT,
                        relationToCenter = "Jaimini Sign Aspect",
                        explanation = jAsp.plainMeaning,
                        isPositive = jAsp.nature != "Dynamic"
                    )
                )
            }
            rulesAndExceptions.firstOrNull { it.tag == "Exception" }?.let { ex ->
                add(
                    MindGraphNode(
                        id = "exc_${ex.title.hashCode()}",
                        label = ex.title.substringBefore(" (").take(14),
                        subLabel = if (ex.isPositive) "Exception +" else "Watch Rule",
                        kind = GraphNodeKind.RULE_EXCEPTION,
                        relationToCenter = ex.tag,
                        explanation = "${ex.title}: ${ex.detail}",
                        isPositive = ex.isPositive
                    )
                )
            }
            add(
                MindGraphNode(
                    id = "clock_now",
                    label = "${report.currentMahadasha.take(3)}–${report.currentAntardasha.take(3)}",
                    subLabel = "Active Clock",
                    kind = GraphNodeKind.ACTIVE_CLOCK,
                    relationToCenter = "Now Active",
                    explanation = timeline.getOrNull(presentIdx)?.let {
                        "Right now (${it.dateRange}): ${it.driverReason} Yogini cross-check: ${it.yoginiCrossCheck}."
                    } ?: "Active period: ${report.currentMahadasha}–${report.currentAntardasha}."
                )
            )
        }

        // === 6. Cross-Chart Journey of House Lord across key Vargas (D1, D2, D4, D9, D10, D12, D60) ===
        val crossChartTracks = listOf("D1", "D2", "D4", "D9", "D10", "D12", "D60").mapNotNull { c ->
            val d = report.allDivisionalCharts.firstOrNull { it.code == c } ?: return@mapNotNull null
            val lp = d.placements.firstOrNull { it.planet == lord } ?: return@mapNotNull null
            CrossChartHouseTrack(
                chartCode = c,
                chartTitle = friendlyChartTitle(c, d.title),
                lordSign = lp.signName,
                lordHouse = lp.house,
                dignityShort = dignityLabel(lord, lp.signIndex)
            )
        }

        val plainSummary = buildString {
            append("${meta.second} In $effectiveTitle, House $safeHouse (${meta.first}) is in $targetSignName, ruled by $lord ($lordDignity in H$lordHouse). ")
            if (occupants.isNotEmpty()) {
                append("${occupants.joinToString(", ") { it.planet }} sit directly inside it. ")
            }
            if (parashariAspects.isNotEmpty()) {
                val verb = if (parashariAspects.size == 1) "sends a Parashari aspect." else "send Parashari aspects."
                append("${parashariAspects.joinToString(", ") { "${it.sourcePlanetOrSign} (${it.aspectLabel.substringBefore(" ")})" }} $verb ")
            }
            val posEx = rulesAndExceptions.firstOrNull { it.tag == "Exception" && it.isPositive }
            if (posEx != null) append("Special exception: ${posEx.title}. ")
            append("Overall strength: $overallScore/100 (SAV $savBindus bindus).")
        }

        return HouseTraitAnalysis(
            chartCode = effectiveCode,
            chartTitle = effectiveTitle,
            house = safeHouse,
            houseTitle = meta.first,
            houseEmoji = meta.second,
            houseMeaning = meta.third,
            signIndex = targetSignIdx,
            signName = targetSignName,
            lord = lord,
            lordPlacedHouse = lordHouse,
            lordPlacedSign = lordSignName,
            lordDignity = lordDignity,
            occupants = occupants.map { "${it.planet} (${dignityLabel(it.planet, it.signIdx)})" },
            savBindus = savBindus,
            overallScore = overallScore,
            housePills = housePills,
            parashariAspects = parashariAspects,
            jaiminiAspects = jaiminiAspects,
            rulesAndExceptions = rulesAndExceptions,
            timeline = timeline,
            presentIndex = presentIdx,
            range = range,
            peakIndex = peakIdx,
            compareHouse = safeCompare,
            compareHouseLabel = compareLabel,
            comparePoints = comparePoints,
            mindGraphCenter = centerNode,
            mindGraphSatellites = satellites,
            crossChartTracks = crossChartTracks,
            plainSummary = plainSummary
        )
    }

    /** Exact Jaimini Rashi Drishti (sign-based aspect). */
    fun jaiminiSignAspects(fromSign: Int, toSign: Int): Boolean {
        val f = fromSign.floorMod(12)
        val t = toSign.floorMod(12)
        if (f == t) return false
        val fMod = f % 3 // 0=Movable, 1=Fixed, 2=Dual
        val tMod = t % 3
        return when (fMod) {
            0 -> tMod == 1 && abs(t - f) != 1 && abs(t - f) != 11
            1 -> tMod == 0 && abs(t - f) != 1 && abs(t - f) != 11
            else -> tMod == 2
        }
    }

    private fun signModality(signIdx: Int): String = when (signIdx.floorMod(12) % 3) {
        0 -> "Movable"
        1 -> "Fixed"
        else -> "Dual"
    }

    private fun dignityLabel(planet: String, signIdx: Int): String {
        val s = signIdx.floorMod(12)
        return when {
            EXALT_SIGN[planet] == s -> "Exalted"
            OWN_SIGNS[planet]?.contains(s) == true -> "Own Sign"
            DEBIL_SIGN[planet] == s -> "Debilitated"
            else -> "Neutral"
        }
    }

    private fun <T> quickHouseScore(
        house: Int,
        houseSignIdx: Int,
        lord: String,
        lordSignIdx: Int?,
        lordHouse: Int?,
        occupants: List<String>,
        bindus: Int,
        allPositions: List<T>
    ): Int {
        var score = 48 + ((bindus - 28) * 2).coerceIn(-16, 20)
        if (lordSignIdx != null) {
            when (dignityLabel(lord, lordSignIdx)) {
                "Exalted" -> score += 16
                "Own Sign" -> score += 12
                "Debilitated" -> score -= 10
            }
        }
        if (lordHouse != null) {
            when (lordHouse) {
                1, 4, 5, 7, 9, 10, 11 -> score += 8
                6, 8, 12 -> score -= 5
            }
        }
        occupants.forEach { p ->
            when (p) {
                "Jupiter", "Venus" -> score += 6
                "Mercury", "Moon" -> score += 3
                "Saturn", "Mars" -> score += if (house in setOf(3, 6, 10, 11)) 4 else -2
            }
        }
        // Subtle deterministic sign diversity bonus so empty houses still differentiate cleanly
        score += ((houseSignIdx + allPositions.size) % 3)
        return score.coerceIn(28, 97)
    }

    private fun friendlyChartTitle(code: String, fallback: String): String = when (code.uppercase(Locale.US)) {
        "D1" -> "D1 Birth"
        "D2" -> "D2 Wealth"
        "D3" -> "D3 Courage"
        "D4" -> "D4 Home"
        "D7" -> "D7 Children"
        "D9" -> "D9 Love/Dharma"
        "D10" -> "D10 Career"
        "D12" -> "D12 Parents"
        "D16" -> "D16 Comforts"
        "D20" -> "D20 Spiritual"
        "D24" -> "D24 Study"
        "D30" -> "D30 Resilience"
        "D60" -> "D60 Deep Roots"
        else -> "$code ${fallback.substringBefore(" ")}"
    }

    private fun ordinalShort(n: Int): String = when (n) {
        1 -> "1st"; 2 -> "2nd"; 3 -> "3rd"; else -> "${n}th"
    }

    private fun formatDecMonthYear(decYear: Double): String {
        val yr = decYear.toInt()
        val frac = (decYear - yr).coerceIn(0.0, 0.999)
        val monthIdx = (frac * 12.0).toInt().coerceIn(0, 11)
        val mons = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        return "${mons[monthIdx]} $yr"
    }

    private fun Int.floorMod(m: Int): Int = ((this % m) + m) % m
}
