package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.AshtakavargaReport
import com.nitinjugal.sutraveda.model.BhinnashtakavargaRow
import com.nitinjugal.sutraveda.model.PlanetPlacement

/**
 * Exact classical Brihat Parashara Hora Shastra (BPHS) Ashtakavarga calculator.
 * Computes 8-contributor Prastarashtakavarga binary grids, Bhinnashtakavarga (BAV)
 * tables for all 7 classical planets, Sarvashtakavarga (SAV) summing strictly to 337,
 * and Trikona Shodhana reductions completely offline.
 */
object AshtakavargaEngine {

    val SIGN_ABBR = listOf(
        "Ari", "Tau", "Gem", "Can", "Leo", "Vir",
        "Lib", "Sco", "Sag", "Cap", "Aqu", "Pis"
    )

    val SIGN_FULL = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )

    val CONTRIBUTOR_KEYS = listOf(
        "Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn", "Lagna"
    )

    val CONTRIBUTOR_SHORT = listOf("Su", "Mo", "Ma", "Me", "Ju", "Ve", "Sa", "Lg")

    private data class PlanetMeta(
        val name: String,
        val sanskrit: String,
        val symbol: String,
        val expectedTotal: Int,
        val beneficHousesFrom: Map<String, Set<Int>>
    )

    private val BPHS_TABLES: List<PlanetMeta> = listOf(
        PlanetMeta(
            name = "Sun",
            sanskrit = "Surya",
            symbol = "☉",
            expectedTotal = 48,
            beneficHousesFrom = mapOf(
                "Sun" to setOf(1, 2, 4, 7, 8, 9, 10, 11),
                "Moon" to setOf(3, 6, 10, 11),
                "Mars" to setOf(1, 2, 4, 7, 8, 9, 10, 11),
                "Mercury" to setOf(3, 5, 6, 9, 10, 11, 12),
                "Jupiter" to setOf(5, 6, 9, 11),
                "Venus" to setOf(6, 7, 12),
                "Saturn" to setOf(1, 2, 4, 7, 8, 9, 10, 11),
                "Lagna" to setOf(3, 4, 6, 10, 11, 12)
            )
        ),
        PlanetMeta(
            name = "Moon",
            sanskrit = "Chandra",
            symbol = "☽",
            expectedTotal = 49,
            beneficHousesFrom = mapOf(
                "Sun" to setOf(3, 6, 7, 8, 10, 11),
                "Moon" to setOf(1, 3, 6, 7, 10, 11),
                "Mars" to setOf(2, 3, 5, 6, 9, 10, 11),
                "Mercury" to setOf(1, 3, 4, 5, 7, 8, 10, 11),
                "Jupiter" to setOf(1, 4, 7, 8, 10, 11, 12),
                "Venus" to setOf(3, 4, 5, 7, 9, 10, 11),
                "Saturn" to setOf(3, 5, 6, 11),
                "Lagna" to setOf(3, 6, 10, 11)
            )
        ),
        PlanetMeta(
            name = "Mars",
            sanskrit = "Mangala",
            symbol = "♂",
            expectedTotal = 39,
            beneficHousesFrom = mapOf(
                "Sun" to setOf(3, 5, 6, 10, 11),
                "Moon" to setOf(3, 6, 11),
                "Mars" to setOf(1, 2, 4, 7, 8, 10, 11),
                "Mercury" to setOf(3, 5, 6, 11),
                "Jupiter" to setOf(6, 10, 11, 12),
                "Venus" to setOf(6, 8, 11, 12),
                "Saturn" to setOf(1, 4, 7, 8, 9, 10, 11),
                "Lagna" to setOf(1, 3, 6, 10, 11)
            )
        ),
        PlanetMeta(
            name = "Mercury",
            sanskrit = "Budha",
            symbol = "☿",
            expectedTotal = 54,
            beneficHousesFrom = mapOf(
                "Sun" to setOf(5, 6, 9, 11, 12),
                "Moon" to setOf(2, 4, 6, 8, 10, 11),
                "Mars" to setOf(1, 2, 4, 7, 8, 9, 10, 11),
                "Mercury" to setOf(1, 3, 5, 6, 9, 10, 11, 12),
                "Jupiter" to setOf(6, 8, 11, 12),
                "Venus" to setOf(1, 2, 3, 4, 5, 8, 9, 11),
                "Saturn" to setOf(1, 2, 4, 7, 8, 9, 10, 11),
                "Lagna" to setOf(1, 2, 4, 6, 8, 10, 11)
            )
        ),
        PlanetMeta(
            name = "Jupiter",
            sanskrit = "Guru",
            symbol = "♃",
            expectedTotal = 56,
            beneficHousesFrom = mapOf(
                "Sun" to setOf(1, 2, 3, 4, 7, 8, 9, 10, 11),
                "Moon" to setOf(2, 5, 7, 9, 11),
                "Mars" to setOf(1, 2, 4, 7, 8, 10, 11),
                "Mercury" to setOf(1, 2, 4, 5, 6, 9, 10, 11),
                "Jupiter" to setOf(1, 2, 3, 4, 7, 8, 10, 11),
                "Venus" to setOf(2, 5, 6, 9, 10, 11),
                "Saturn" to setOf(3, 5, 6, 12),
                "Lagna" to setOf(1, 2, 4, 5, 6, 7, 9, 10, 11)
            )
        ),
        PlanetMeta(
            name = "Venus",
            sanskrit = "Shukra",
            symbol = "♀",
            expectedTotal = 52,
            beneficHousesFrom = mapOf(
                "Sun" to setOf(8, 11, 12),
                "Moon" to setOf(1, 2, 3, 4, 5, 8, 9, 11, 12),
                "Mars" to setOf(3, 5, 6, 9, 11, 12),
                "Mercury" to setOf(3, 5, 6, 9, 11),
                "Jupiter" to setOf(5, 8, 9, 10, 11),
                "Venus" to setOf(1, 2, 3, 4, 5, 8, 9, 10, 11),
                "Saturn" to setOf(3, 4, 5, 8, 9, 10, 11),
                "Lagna" to setOf(1, 2, 3, 4, 5, 8, 9, 11)
            )
        ),
        PlanetMeta(
            name = "Saturn",
            sanskrit = "Shani",
            symbol = "♄",
            expectedTotal = 39,
            beneficHousesFrom = mapOf(
                "Sun" to setOf(1, 2, 4, 7, 8, 10, 11),
                "Moon" to setOf(3, 6, 11),
                "Mars" to setOf(3, 5, 6, 10, 11, 12),
                "Mercury" to setOf(6, 8, 9, 10, 11, 12),
                "Jupiter" to setOf(5, 6, 11, 12),
                "Venus" to setOf(6, 11, 12),
                "Saturn" to setOf(3, 5, 6, 11),
                "Lagna" to setOf(1, 3, 4, 6, 10, 11)
            )
        )
    )

    private val HOUSE_THEMES = listOf(
        "Tanu Bhava (Self)" to "Personal vitality, confidence, physical presence, and how smoothly new beginnings take shape.",
        "Dhana Bhava (Wealth)" to "Liquid wealth, speech power, savings stability, and family resource support.",
        "Sahaja Bhava (Effort)" to "Initiative, courage, communication, siblings, and returns on self-driven effort.",
        "Sukha Bhava (Home)" to "Emotional peace, domestic harmony, property, vehicles, and foundational security.",
        "Putra Bhava (Wisdom)" to "Creativity, learning, discernment, children, speculation, and intellectual radiance.",
        "Ari Bhava (Service)" to "Resilience against obstacles, health habits, daily work discipline, and competitive edge.",
        "Yuvati Bhava (Bonds)" to "Partnerships, marriage dynamics, contracts, and public collaboration.",
        "Randhra Bhava (Depth)" to "Transformation, research, longevity, hidden reserves, and sudden pivots.",
        "Dharma Bhava (Grace)" to "Fortune, mentors, higher philosophy, long journeys, and dharmic alignment.",
        "Karma Bhava (Career)" to "Vocation, authority, reputation, execution power, and visible achievement.",
        "Labha Bhava (Gains)" to "Income flow, networks, fulfillment of goals, and compounding rewards.",
        "Vyaya Bhava (Release)" to "Expenditure control, foreign links, solitude, rest, and spiritual liberation."
    )

    fun compute(placements: List<PlanetPlacement>, lagnaSignIdx: Int): AshtakavargaReport {
        val safeLagna = ((lagnaSignIdx % 12) + 12) % 12
        val signByKey = mutableMapOf<String, Int>()
        placements.forEach { p ->
            if (p.name in CONTRIBUTOR_KEYS) {
                signByKey[p.name] = ((p.signIndex % 12) + 12) % 12
            }
        }
        signByKey["Lagna"] = safeLagna

        val bavRows = BPHS_TABLES.map { meta ->
            val contributorGrid = Array(CONTRIBUTOR_KEYS.size) { IntArray(12) }
            val signBindus = IntArray(12)

            CONTRIBUTOR_KEYS.forEachIndexed { cIdx, contributorKey ->
                val refSign = signByKey[contributorKey] ?: safeLagna
                val beneficOffsets = meta.beneficHousesFrom[contributorKey].orEmpty()
                beneficOffsets.forEach { offsetHouse ->
                    val targetSign = (refSign + offsetHouse - 1) % 12
                    val targetHouseFromLagna = (targetSign - safeLagna + 12) % 12
                    contributorGrid[cIdx][targetHouseFromLagna] = 1
                    signBindus[targetSign] += 1
                }
            }

            val houseBindus = List(12) { h ->
                val s = (safeLagna + h) % 12
                signBindus[s]
            }
            val trikonaReduced = applyTrikonaShodhana(houseBindus)

            BhinnashtakavargaRow(
                planet = meta.name,
                sanskritName = meta.sanskrit,
                symbol = meta.symbol,
                houseBindus = houseBindus,
                signBindus = signBindus.toList(),
                total = houseBindus.sum(),
                expectedClassicalTotal = meta.expectedTotal,
                trikonaReducedHouseBindus = trikonaReduced,
                contributorGrid = contributorGrid.map { it.toList() }
            )
        }

        val savHouseBindus = List(12) { h -> bavRows.sumOf { it.houseBindus[h] } }
        val savSignBindus = List(12) { s -> bavRows.sumOf { it.signBindus[s] } }
        val savTrikonaReduced = List(12) { h -> bavRows.sumOf { it.trikonaReducedHouseBindus[h] } }

        val maxVal = savHouseBindus.maxOrNull() ?: 28
        val minVal = savHouseBindus.minOrNull() ?: 28
        val strongestHouse = savHouseBindus.indexOf(maxVal) + 1
        val weakestHouse = savHouseBindus.indexOf(minVal) + 1

        return AshtakavargaReport(
            bavRows = bavRows,
            savHouseBindus = savHouseBindus,
            savSignBindus = savSignBindus,
            savTrikonaReduced = savTrikonaReduced,
            grandTotal = savHouseBindus.sum(),
            strongestHouse = strongestHouse,
            weakestHouse = weakestHouse,
            contributorLabels = CONTRIBUTOR_KEYS
        )
    }

    /**
     * Classical Trikona Shodhana: within each elemental trine (Fire 1-5-9, Earth 2-6-10,
     * Air 3-7-11, Water 4-8-12), subtract the minimum bindu value of the trio from all three.
     */
    fun applyTrikonaShodhana(values: List<Int>): List<Int> {
        if (values.size != 12) return values
        val out = values.toMutableList()
        for (start in 0 until 4) {
            val idx1 = start
            val idx2 = start + 4
            val idx3 = start + 8
            val minVal = minOf(out[idx1], out[idx2], out[idx3])
            out[idx1] -= minVal
            out[idx2] -= minVal
            out[idx3] -= minVal
        }
        return out
    }

    fun savStrengthLabel(bindus: Int): String = when {
        bindus >= 33 -> "Highly Auspicious"
        bindus >= 30 -> "Strong"
        bindus >= 28 -> "Balanced"
        bindus >= 25 -> "Moderate"
        else -> "Sensitive"
    }

    fun bavStrengthLabel(bindus: Int): String = when {
        bindus >= 6 -> "Strong"
        bindus >= 4 -> "Balanced"
        bindus >= 2 -> "Moderate"
        else -> "Weak"
    }

    fun houseThemePair(house: Int): Pair<String, String> =
        HOUSE_THEMES.getOrElse((house - 1).coerceIn(0, 11)) { HOUSE_THEMES.first() }

    fun houseInsight(house: Int, savBindus: Int, lagnaSignIdx: Int): String {
        val signName = SIGN_FULL[(lagnaSignIdx + house - 1 + 12) % 12]
        val (title, meaning) = houseThemePair(house)
        val rating = savStrengthLabel(savBindus)
        val transitAdvice = when {
            savBindus >= 30 -> "Transits through $signName tend to yield supportive, tangible results."
            savBindus >= 28 -> "Transits through $signName operate reliably with steady effort."
            savBindus >= 25 -> "Transits through $signName benefit from pacing and clear priorities."
            else -> "Transits through $signName call for patience, mindful planning, and conserving energy."
        }
        return "$title ($signName) holds $savBindus SAV bindus — $rating. $meaning $transitAdvice"
    }
}
