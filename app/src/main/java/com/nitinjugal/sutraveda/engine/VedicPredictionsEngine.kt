package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.DashaPrediction
import com.nitinjugal.sutraveda.model.DivisionalChartDetail
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.model.PredictionSection

/**
 * Fully automated classical Jyotish prediction engine synthesizing Lagna, Moon/Nakshatra,
 * D1–D60 Shodashvarga themes, Mahadasha/Antardasha pairs, Yogas, Gochar transits, and remedies.
 */
object VedicPredictionsEngine {

    private val LAGNA_TRAITS = mapOf(
        "Aries" to "Dynamic pioneer with decisive initiative, courage, and direct leadership style. Best results come from channeling energy into structured long-term missions.",
        "Taurus" to "Grounded builder with refined aesthetic sense, steady persistence, and strong financial instincts. Patience turns slow starts into lasting abundance.",
        "Gemini" to "Articulate thinker with quick synthesis, curiosity, and versatile communication gifts. Writing, media, commerce, and technology multiply your influence.",
        "Cancer" to "Deeply intuitive nurturer guided by emotional intelligence, memory, and protective loyalty. Thrives when home and mental peace are consciously anchored.",
        "Leo" to "Radiant organizer carrying natural authority, creative dignity, and generous conviction. Leadership arrives when purpose serves the larger collective.",
        "Virgo" to "Precision analyst with discerning judgment, craftsmanship, and problem-solving clarity. Excels in medicine, finance, engineering, and structured advisory roles.",
        "Libra" to "Diplomatic harmonizer drawn to beauty, fairness, and balanced partnerships. Collaboration and aesthetic strategy unlock peak opportunity.",
        "Scorpio" to "Intense investigator blessed with resilience, psychological depth, and transformative willpower. Research, healing, and strategic risk mastery are strong suits.",
        "Sagittarius" to "Philosophical visionary motivated by dharma, higher knowledge, and expansive horizons. Teaching, travel, law, and mentorship amplify good fortune.",
        "Capricorn" to "Disciplined strategist endowed with executive endurance, integrity, and architectural thinking. Authority and recognition grow steadily across time.",
        "Aquarius" to "Inventive systems-builder championing originality, community progress, and impartial reasoning. Technology, networks, and humanitarian science align well.",
        "Pisces" to "Compassionate sage attuned to symbolism, imagination, and healing wisdom. Creative, spiritual, and advisory vocations bring deep fulfillment."
    )

    private val PLANET_MEANING = mapOf(
        "Sun" to "authority, vitality, career recognition, and self-mastery",
        "Moon" to "emotional clarity, intuition, domestic harmony, and public connection",
        "Mars" to "courage, technical execution, property, and decisive drive",
        "Mercury" to "intellect, business communication, analytics, and skill growth",
        "Jupiter" to "wisdom, expansion, wealth dharma, mentors, and good fortune",
        "Venus" to "relationships, creative grace, luxury, diplomacy, and comfort",
        "Saturn" to "discipline, structural rewards, perseverance, and karmic maturity",
        "Rahu" to "ambition, innovation, foreign links, and unconventional breakthroughs",
        "Ketu" to "spiritual insight, research depth, detachment, and intuitive mastery"
    )

    val DIVISIONAL_METADATA: List<Triple<String, Int, String>> = listOf(
        Triple("D1", 1, "Rashi • Physical self, core destiny & life overview"),
        Triple("D2", 2, "Hora • Wealth accumulation, liquidity & resources"),
        Triple("D3", 3, "Drekkana • Courage, initiative, siblings & effort"),
        Triple("D4", 4, "Chaturthamsa • Property, home, vehicles & fortune"),
        Triple("D7", 7, "Saptamsa • Creativity, legacy & progeny"),
        Triple("D9", 9, "Navamsa • Marriage, dharma & hidden planetary strength"),
        Triple("D10", 10, "Dasamsa • Career authority, profession & reputation"),
        Triple("D12", 12, "Dwadasamsa • Parents, lineage & ancestral blessings"),
        Triple("D16", 16, "Shodasamsa • Vehicles, comforts & inner happiness"),
        Triple("D20", 20, "Vimsamsa • Spiritual practice, devotion & grace"),
        Triple("D24", 24, "Chaturvimsamsa • Higher education, study & scholarship"),
        Triple("D27", 27, "Bhamsha • Physical stamina & intrinsic resilience"),
        Triple("D30", 30, "Trimsamsa • Challenges, protection & inner fortitude"),
        Triple("D40", 40, "Khavedamsa • Maternal heritage & auspicious conduct"),
        Triple("D45", 45, "Akshavedamsa • Paternal heritage & moral compass"),
        Triple("D60", 60, "Shashtiamsa • Deep karmic patterns & soul blueprint")
    )

    fun predictDivisionalChart(chart: DivisionalChartDetail): String {
        val lagnaTrait = LAGNA_TRAITS[chart.lagnaSignName] ?: "Balanced karmic focus."
        val strongPlanets = chart.placements.filter { it.house in setOf(1, 4, 5, 7, 9, 10, 11) }
            .take(3)
            .joinToString(", ") { "${it.planet} in ${it.signName} (H${it.house})" }
        return when (chart.code) {
            "D1" -> "${chart.lagnaSignName} Lagna anchors the natal path: $lagnaTrait Key luminaries: $strongPlanets."
            "D2" -> "Hora Lagna in ${chart.lagnaSignName} guides wealth rhythm. Benefic placements ($strongPlanets) favor steady savings alongside earned authority."
            "D3" -> "Drekkana Lagna in ${chart.lagnaSignName} highlights how effort translates to victory. Active drive planets: $strongPlanets."
            "D4" -> "Chaturthamsa Lagna in ${chart.lagnaSignName} governs property and contentment. Foundations strengthen through $strongPlanets."
            "D7" -> "Saptamsa Lagna in ${chart.lagnaSignName} reveals creative output and family expansion. Supportive influences: $strongPlanets."
            "D9" -> "Navamsa Lagna in ${chart.lagnaSignName} unveils inner dharma and partnership maturity. Core strength pillars: $strongPlanets."
            "D10" -> "Dasamsa Lagna in ${chart.lagnaSignName} steers career stature and public impact. Key vocational drivers: $strongPlanets."
            "D12" -> "Dwadasamsa Lagna in ${chart.lagnaSignName} reflects inherited support and ancestral wisdom through $strongPlanets."
            "D20" -> "Vimsamsa Lagna in ${chart.lagnaSignName} shapes contemplative growth and devotional focus via $strongPlanets."
            "D24" -> "Chaturvimsamsa Lagna in ${chart.lagnaSignName} sharpens academic and technical mastery through $strongPlanets."
            "D60" -> "Shashtiamsa Lagna in ${chart.lagnaSignName} illuminates subtle karmic gifts culminating in $strongPlanets."
            else -> "${chart.code} (${chart.title}) activates ${chart.lagnaSignName} themes supported by $strongPlanets."
        }
    }

    fun predictDashaPair(mahaLord: String, antarLord: String): String {
        val mText = PLANET_MEANING[mahaLord] ?: "steady personal growth"
        val aText = PLANET_MEANING[antarLord] ?: "focused learning"
        return if (mahaLord == antarLord) {
            "Swadasha of $mahaLord magnifies $mText. Set clear foundational routines early in this sub-period for compounding benefits."
        } else {
            "$mahaLord Mahadasha blends $mText with $antarLord Antardasha themes of $aText. Align major decisions with patience, ethical clarity, and deliberate follow-through."
        }
    }

    fun generateFullPredictions(report: JyotishReport): List<PredictionSection> {
        val byName = report.planets.associateBy { it.name }
        val h10Lord = findHousePlanet(report, 10)
        val h7Lord = findHousePlanet(report, 7)
        val h2Or11 = listOfNotNull(findHousePlanet(report, 2), findHousePlanet(report, 11)).joinToString(" & ").ifBlank { "Jupiter" }
        val d10 = report.allDivisionalCharts.firstOrNull { it.code == "D10" }
        val d9 = report.allDivisionalCharts.firstOrNull { it.code == "D9" }
        val d2 = report.allDivisionalCharts.firstOrNull { it.code == "D2" }
        val saturnTransit = report.transits.firstOrNull { it.planet == "Saturn" }
        val jupTransit = report.transits.firstOrNull { it.planet == "Jupiter" }

        val lagnaText = LAGNA_TRAITS[report.lagnaSignName] ?: "Balanced temperament."
        val sun = byName["Sun"]
        val venus = byName["Venus"]
        val jupiter = byName["Jupiter"]

        val remedies = buildList {
            when (report.currentMahadasha) {
                "Saturn" -> add("Honor Saturday discipline: organize tasks, assist elders, and keep consistent sleep hours.")
                "Rahu", "Ketu" -> add("Anchor daily grounding through quiet meditation, clear boundaries, and simplified commitments.")
                "Mars" -> add("Channel Tuesday energy into brisk exercise, calm speech, and constructive physical discipline.")
                "Mercury" -> add("Keep structured journals and practice truthful, concise communication every Wednesday.")
                "Jupiter" -> add("Share knowledge freely, respect mentors, and invest in purposeful Thursday study.")
                "Venus" -> add("Cultivate clean, harmonious living spaces and sincere appreciation in close partnerships.")
                "Moon" -> add("Hydrate well, spend calm evenings near water or moonlight, and protect emotional rest.")
                else -> add("Greet morning sunlight briefly and lead commitments with steady integrity.")
            }
            if (saturnTransit?.isSadeSatiActive == true) {
                add("Sade Sati active (${saturnTransit.houseFromMoon} from Moon): favor patience over shortcuts and long-term masonry.")
            }
            add("Choghadiya focus: schedule key initiatives during today's Amrit, Shubh, or Labh windows.")
        }

        return listOf(
            PredictionSection(
                title = "Core Identity & Lagna",
                badge = "${report.lagnaSignName} Ascendant",
                body = "$lagnaText With ${report.lagnaNakshatra} Pada ${report.lagnaPada} rising, your outward style carries distinct ${sun?.signName ?: ""} solar poise."
            ),
            PredictionSection(
                title = "Mind & Janma Nakshatra",
                badge = "${report.moonSign} Moon",
                body = "Moon occupies ${report.janmaNakshatra} Pada ${report.janmaPada} in ${report.moonSign}. Emotional resilience flourishes when intuition is paired with structured reflection and balanced rest."
            ),
            PredictionSection(
                title = "Career, Authority & D10",
                badge = "D10 ${d10?.lagnaSignName ?: report.lagnaSignName}",
                body = "10th house activity (${h10Lord ?: "Sun/Saturn"}) combined with D10 Dasamsa Lagna in ${d10?.lagnaSignName ?: report.lagnaSignName} favors roles blending expertise, leadership, and measurable craft. ${d10?.prediction.orEmpty()}"
            ),
            PredictionSection(
                title = "Wealth & Resources (D2 Hora)",
                badge = "D2 ${d2?.lagnaSignName ?: "Cancer"}",
                body = "Financial houses highlight $h2Or11. Compounding prosperity grows best through systematic planning, disciplined reserves, and skill-based income rather than speculative haste."
            ),
            PredictionSection(
                title = "Marriage, Dharma & D9 Navamsa",
                badge = "D9 ${d9?.lagnaSignName ?: report.lagnaSignName}",
                body = "7th house influences (${h7Lord ?: "Venus"}) and Venus in ${venus?.signName ?: "natal sign"} pair with D9 Navamsa Lagna in ${d9?.lagnaSignName ?: report.lagnaSignName}. Mutual respect, clear expectations, and shared values cultivate enduring harmony."
            ),
            PredictionSection(
                title = "Active Dasha & Forecast",
                badge = "${report.currentMahadasha}–${report.currentAntardasha}",
                body = predictDashaPair(report.currentMahadasha, report.currentAntardasha) +
                    if (jupiter != null) " Natal Jupiter in ${jupiter.signName} (House ${jupiter.house}) offers protective wisdom throughout this phase." else ""
            ),
            PredictionSection(
                title = "Live Gochar & Transits",
                badge = if (saturnTransit?.isSadeSatiActive == true) "Sade Sati Active" else "Balanced Transit",
                body = buildString {
                    if (saturnTransit != null) append("Saturn transits ${saturnTransit.transitSign} (House ${saturnTransit.houseFromMoon} from Moon). ${saturnTransit.summary} ")
                    if (jupTransit != null) append("Jupiter transits ${jupTransit.transitSign} (House ${jupTransit.houseFromMoon} from Moon). ${jupTransit.summary}")
                }.trim()
            ),
            PredictionSection(
                title = "Tailored Vedic Remedies",
                badge = "Practical Upayas",
                body = remedies.joinToString("\n• ", prefix = "• ")
            )
        )
    }

    private fun findHousePlanet(report: JyotishReport, house: Int): String? =
        report.planets.firstOrNull { it.house == house }?.name
}
