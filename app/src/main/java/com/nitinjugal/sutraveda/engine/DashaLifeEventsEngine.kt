package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.LifeEventCategory
import com.nitinjugal.sutraveda.model.LifeEventForecast
import com.nitinjugal.sutraveda.model.PlanetPlacement
import com.nitinjugal.sutraveda.model.YoginiAntardashaPeriod
import com.nitinjugal.sutraveda.model.YoginiDashaPeriod
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor

/**
 * Deterministic Yogini Dasha calculator (36-year cycle × 3 = 108-year timeline)
 * and chart-grounded Life Event Forecast engine for both Vimshottari & Yogini Dashas.
 */
object DashaLifeEventsEngine {

    data class YoginiDef(
        val name: String,
        val planet: String,
        val years: Double,
        val quality: String,
        val theme: String
    )

    val YOGINI_SEQUENCE: List<YoginiDef> = listOf(
        YoginiDef("Mangala", "Moon", 1.0, "Auspicious", "Emotional renewal, auspicious beginnings, calm domestic support, and mental clarity."),
        YoginiDef("Pingala", "Sun", 2.0, "Intense", "Heightened drive, leadership pressure, energy fluctuations, and decisive self-assertion."),
        YoginiDef("Dhanya", "Jupiter", 3.0, "Auspicious", "Prosperity, wise counsel, career goodwill, learning milestones, and steady fortune."),
        YoginiDef("Bhramari", "Mars", 4.0, "Intense", "Movement, relocations, bold initiatives, technical momentum, and spirited action."),
        YoginiDef("Bhadrika", "Mercury", 5.0, "Auspicious", "Skill acquisition, business communication, alliances, intellectual output, and travel."),
        YoginiDef("Ulka", "Saturn", 6.0, "Intense", "Karmic discipline, enduring effort, structural rebuilding, patience, and earned mastery."),
        YoginiDef("Siddha", "Venus", 7.0, "Auspicious", "Fulfillment of desires, harmonious relationships, creative recognition, and comfort."),
        YoginiDef("Sankata", "Rahu", 8.0, "Intense", "Unconventional breakthroughs, deep reinvention, foreign links, and strategic caution.")
    )

    private val BENEFICS = setOf("Jupiter", "Venus", "Moon", "Mercury")
    private val CAREER_HOUSES = setOf(1, 6, 10, 11)
    private val WEALTH_HOUSES = setOf(2, 5, 9, 11)
    private val LOVE_HOUSES = setOf(4, 5, 7, 11)
    private val STRAIN_HOUSES = setOf(6, 8, 12)

    fun decimalYearToDateStr(decimalYear: Double): String {
        val yr = floor(decimalYear).toInt()
        val frac = (decimalYear - yr).coerceIn(0.0, 0.9999)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.YEAR, yr)
            set(Calendar.MONTH, 0)
            set(Calendar.DAY_OF_MONTH, 1)
            val daysInYear = getActualMaximum(Calendar.DAY_OF_YEAR)
            val dayOffset = (frac * daysInYear).toInt().coerceIn(0, daysInYear - 1)
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(cal.time)
    }

    /**
     * Computes 3 full 36-year Yogini Dasha cycles (24 Mahadashas = ~100–108 years),
     * each expanded into its 8 Antardashas with exact dd MMM yyyy dates and life events.
     */
    fun computeYoginiDashas(
        moonLon: Double,
        birthDecimalYear: Double,
        currentDecimalYear: Double,
        placements: List<PlanetPlacement>
    ): List<YoginiDashaPeriod> {
        val nakSpan = 360.0 / 27.0
        val nakIdx = floor(moonLon / nakSpan).toInt().coerceIn(0, 26) // 0..26 (Ashwini=0)
        val fracElapsed = (moonLon - nakIdx * nakSpan) / nakSpan
        // Classical formula: (Nakshatra_1_indexed + 3) mod 8, with remainder 0 mapping to Sankata (index 7)
        val startSeqIdx = ((nakIdx + 1 + 3 - 1) % 8 + 8) % 8

        val list = mutableListOf<YoginiDashaPeriod>()
        var cursor = birthDecimalYear
        for (i in 0 until 24) {
            val cycleNumber = (i / 8) + 1
            val defIdx = (startSeqIdx + i) % 8
            val def = YOGINI_SEQUENCE[defIdx]
            val dur = if (i == 0) def.years * (1.0 - fracElapsed) else def.years
            val end = cursor + dur
            val fullStart = if (i == 0) birthDecimalYear - (def.years * fracElapsed) else cursor
            val isCurr = currentDecimalYear >= cursor && currentDecimalYear < end

            var antarCursor = fullStart
            var activeAntar: String? = null
            val antars = mutableListOf<YoginiAntardashaPeriod>()
            for (j in 0 until 8) {
                val aDef = YOGINI_SEQUENCE[(defIdx + j) % 8]
                val aSpanYears = (def.years * aDef.years) / 36.0
                val aEnd = antarCursor + aSpanYears
                val isAntarCurr = isCurr && currentDecimalYear >= antarCursor && currentDecimalYear < aEnd
                if (isAntarCurr) activeAntar = aDef.name

                val events = generateLifeEventsForPair(
                    primaryPlanet = def.planet,
                    secondaryPlanet = aDef.planet,
                    placements = placements,
                    contextLabel = "${def.name}–${aDef.name}"
                )
                val pred = buildYoginiPrediction(def, aDef, placements)

                antars.add(
                    YoginiAntardashaPeriod(
                        yoginiName = aDef.name,
                        planetRuler = aDef.planet,
                        mahaYogini = def.name,
                        startYear = antarCursor,
                        endYear = aEnd,
                        startDateStr = decimalYearToDateStr(antarCursor),
                        endDateStr = decimalYearToDateStr(aEnd),
                        durationMonths = ((aSpanYears * 12.0) * 10.0).toInt() / 10.0,
                        isCurrent = isAntarCurr,
                        prediction = pred,
                        lifeEvents = events
                    )
                )
                antarCursor = aEnd
            }

            val mahaPlanet = placements.firstOrNull { it.name == def.planet }
            val mahaSummary = buildString {
                append("${def.name} (${def.planet}) cycle $cycleNumber: ${def.theme}")
                if (mahaPlanet != null) {
                    append(" Natal ${def.planet} sits in ${mahaPlanet.signName} (House ${mahaPlanet.house}, ${mahaPlanet.dignity}), coloring this span with H${mahaPlanet.house} outcomes.")
                }
            }

            list.add(
                YoginiDashaPeriod(
                    yoginiName = def.name,
                    planetRuler = def.planet,
                    cycleNumber = cycleNumber,
                    startYear = cursor,
                    endYear = end,
                    startDateStr = decimalYearToDateStr(cursor),
                    endDateStr = decimalYearToDateStr(end),
                    durationYears = dur,
                    isCurrent = isCurr,
                    activeAntardasha = activeAntar,
                    quality = def.quality,
                    prediction = mahaSummary,
                    antardashas = antars
                )
            )
            cursor = end
        }
        return list
    }

    private fun buildYoginiPrediction(
        maha: YoginiDef,
        antar: YoginiDef,
        placements: List<PlanetPlacement>
    ): String {
        val mP = placements.firstOrNull { it.name == maha.planet }
        val aP = placements.firstOrNull { it.name == antar.planet }
        val locNote = if (mP != null && aP != null) {
            "Activates House ${mP.house} (${mP.signName}) & House ${aP.house} (${aP.signName})."
        } else ""
        return if (maha.name == antar.name) {
            "Concentrated ${maha.name} (${maha.planet}) phase intensifies: ${maha.theme} $locNote".trim()
        } else {
            "${maha.name} (${maha.planet}) blends with ${antar.name} (${antar.planet}), combining ${maha.quality.lowercase()} momentum with ${antar.planet}-ruled shifts. $locNote".trim()
        }
    }

    /**
     * Generates chart-grounded life event forecasts across 5 life domains
     * based on the natal house placements and dignities of the two governing planets.
     */
    fun generateLifeEventsForPair(
        primaryPlanet: String,
        secondaryPlanet: String,
        placements: List<PlanetPlacement>,
        contextLabel: String = "$primaryPlanet–$secondaryPlanet"
    ): List<LifeEventForecast> {
        val byName = placements.associateBy { it.name }
        val p1 = byName[primaryPlanet]
        val p2 = byName[secondaryPlanet]
        val h1 = p1?.house ?: 1
        val h2 = p2?.house ?: 1
        val houses = setOf(h1, h2)
        val hasExalted = p1?.dignity == "Exalted" || p2?.dignity == "Exalted" || p1?.dignity == "Own Sign" || p2?.dignity == "Own Sign"
        val hasDebil = p1?.dignity == "Debilitated" || p2?.dignity == "Debilitated"
        val hasBenefic = primaryPlanet in BENEFICS || secondaryPlanet in BENEFICS

        val careerFav = when {
            (houses.any { it in CAREER_HOUSES } && hasExalted) || (10 in houses) -> "Favorable"
            hasDebil && houses.any { it in STRAIN_HOUSES } -> "Transformative"
            else -> "Steady"
        }
        val careerText = when (careerFav) {
            "Favorable" -> "Strong window for promotions, visibility, leadership scope, or decisive role pivots (H$h1/H$h2 activation)."
            "Transformative" -> "Work restructuring, added accountability, or skill upgrades reward calm persistence over haste."
            else -> "Consistent progress through craft refinement, reliable execution, and strategic mentorship."
        }

        val wealthFav = when {
            houses.any { it in WEALTH_HOUSES } && (hasBenefic || hasExalted) -> "Favorable"
            12 in houses || (8 in houses && !hasExalted) -> "Transformative"
            else -> "Steady"
        }
        val wealthText = when (wealthFav) {
            "Favorable" -> "Supports income growth, savings compounding, investments, or resource expansion via $primaryPlanet & $secondaryPlanet."
            "Transformative" -> "Prioritize disciplined budgeting, debt clearing, and long-term reserves over speculative risk."
            else -> "Balanced cash flow; focus on steady savings and value-driven commitments."
        }

        val loveFav = when {
            houses.any { it in LOVE_HOUSES } && (hasBenefic || "Venus" in setOf(primaryPlanet, secondaryPlanet)) -> "Favorable"
            houses.any { it in setOf(6, 8, 12) } && !hasBenefic -> "Transformative"
            else -> "Steady"
        }
        val loveText = when (loveFav) {
            "Favorable" -> "Auspicious timing for deepening bonds, family milestones, collaboration, or meaningful commitments."
            "Transformative" -> "Clear communication, empathy, and healthy boundaries turn emotional friction into deeper trust."
            else -> "Warm, measured relational pace centered on shared routines and mutual reliability."
        }

        val healthFav = when {
            houses.any { it in STRAIN_HOUSES } || hasDebil || "Saturn" in setOf(primaryPlanet, secondaryPlanet) && 8 in houses -> "Transformative"
            hasExalted && hasBenefic -> "Favorable"
            else -> "Steady"
        }
        val healthText = when (healthFav) {
            "Transformative" -> "Guard sleep, digestion, and stress pacing carefully; preventive check-ins pay high dividends."
            "Favorable" -> "Supportive vitality and recovery; an ideal cycle to build lasting fitness habits."
            else -> "Maintain steady daily movement, hydration, and restorative downtime."
        }

        val spiritFav = when {
            houses.any { it in setOf(5, 8, 9, 12) } || setOf("Jupiter", "Ketu").any { it in setOf(primaryPlanet, secondaryPlanet) } -> "Favorable"
            else -> "Steady"
        }
        val spiritText = when {
            spiritFav == "Favorable" -> "Heightened intuition, study depth, pilgrimage interest, or philosophical clarity during $contextLabel."
            else -> "Grounding mindfulness and reflective journaling keep ambitions aligned with core dharma."
        }

        return listOf(
            LifeEventForecast(LifeEventCategory.CAREER, "Career & Authority", careerText, careerFav),
            LifeEventForecast(LifeEventCategory.WEALTH, "Wealth & Resources", wealthText, wealthFav),
            LifeEventForecast(LifeEventCategory.RELATIONSHIPS, "Love & Alliances", loveText, loveFav),
            LifeEventForecast(LifeEventCategory.HEALTH, "Vitality & Pacing", healthText, healthFav),
            LifeEventForecast(LifeEventCategory.SPIRITUAL, "Wisdom & Growth", spiritText, spiritFav)
        )
    }

    /**
     * Computes elapsed fraction [0..1] and a friendly remaining/completed label.
     */
    fun progressInfo(startYear: Double, endYear: Double, currentYear: Double): Pair<Float, String> {
        val span = (endYear - startYear).coerceAtLeast(0.001)
        return when {
            currentYear < startYear -> {
                val yrsUntil = startYear - currentYear
                0f to "Starts in ${formatDurationYears(yrsUntil)}"
            }
            currentYear >= endYear -> 1f to "Completed"
            else -> {
                val frac = ((currentYear - startYear) / span).toFloat().coerceIn(0f, 1f)
                val pct = (frac * 100f).toInt()
                val rem = endYear - currentYear
                frac to "$pct% elapsed • ${formatDurationYears(rem)} left"
            }
        }
    }

    fun formatDurationYears(years: Double): String {
        val safe = abs(years)
        val totalMonths = (safe * 12.0).toInt().coerceAtLeast(1)
        val y = totalMonths / 12
        val m = totalMonths % 12
        return when {
            y == 0 -> "${m}m"
            m == 0 -> "${y}y"
            else -> "${y}y ${m}m"
        }
    }

    /**
     * Synthesizes convergence between active Vimshottari & Yogini periods.
     */
    fun synthesizeDualConvergence(
        vimMaha: String,
        vimAntar: String,
        yogMaha: String,
        yogMahaPlanet: String,
        yogAntar: String,
        yogAntarPlanet: String
    ): String {
        val sharedPlanet = setOf(vimMaha, vimAntar).intersect(setOf(yogMahaPlanet, yogAntarPlanet))
        return if (sharedPlanet.isNotEmpty()) {
            val planetList = sharedPlanet.joinToString(" & ")
            "Strong Double-Lock Convergence: $planetList activates BOTH Vimshottari ($vimMaha–$vimAntar) and Yogini ($yogMaha–$yogAntar) simultaneously. Expect accelerated, unmistakable life-event themes ruled by $planetList."
        } else {
            "Complementary Currents: Vimshottari ($vimMaha–$vimAntar) sets your macro karmic chapter, while Yogini ($yogMaha $yogMahaPlanet – $yogAntar $yogAntarPlanet) shapes the immediate situational rhythm. Pair long-term strategy with agile responsiveness."
        }
    }

    data class UpcomingShift(
        val system: String,
        val periodLabel: String,
        val dateStr: String,
        val yearValue: Double,
        val hint: String
    )

    fun upcomingShifts(
        vimDashas: List<com.nitinjugal.sutraveda.model.DashaPeriod>,
        yogDashas: List<YoginiDashaPeriod>,
        currentDecimalYear: Double,
        limit: Int = 6
    ): List<UpcomingShift> {
        val shifts = mutableListOf<UpcomingShift>()
        vimDashas.forEach { m ->
            m.antardashas.forEach { a ->
                if (a.startYear > currentDecimalYear) {
                    shifts.add(
                        UpcomingShift(
                            system = "Vimshottari",
                            periodLabel = "${m.lord}–${a.lord}",
                            dateStr = a.startDateStr,
                            yearValue = a.startYear,
                            hint = a.lifeEvents.firstOrNull { it.favorability == "Favorable" }?.title ?: "Phase transition"
                        )
                    )
                }
            }
        }
        yogDashas.forEach { m ->
            m.antardashas.forEach { a ->
                if (a.startYear > currentDecimalYear) {
                    shifts.add(
                        UpcomingShift(
                            system = "Yogini",
                            periodLabel = "${m.yoginiName}–${a.yoginiName} (${a.planetRuler})",
                            dateStr = a.startDateStr,
                            yearValue = a.startYear,
                            hint = a.lifeEvents.firstOrNull { it.favorability == "Favorable" }?.title ?: "Rhythm shift"
                        )
                    )
                }
            }
        }
        return shifts.sortedBy { it.yearValue }.take(limit)
    }
}
