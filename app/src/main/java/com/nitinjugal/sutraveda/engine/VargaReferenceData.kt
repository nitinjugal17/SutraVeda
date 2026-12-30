package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.DivisionalChartDetail
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.model.PlanetPlacement
import com.nitinjugal.sutraveda.model.VargaPlacement
import kotlin.math.floor

/**
 * Rich Vedic astrology reference data & analysis helpers for the interactive
 * D1–D60 Multi-Divisional Chart Visualizer (Bhava significations, Sign metadata,
 * Parashari Graha Drishti aspects, Dignity, Vargottama detection, and exact varga degrees).
 */
object VargaReferenceData {

    enum class ChartStyle(val label: String) {
        NORTH("North"),
        SOUTH("South"),
        COMPARE("Compare")
    }

    enum class VargaFilter(val label: String, val codes: Set<String>?, val includeAll60: Boolean = false) {
        ALL("Shodash 16", null, false),
        CORE("Core 8", setOf("D1", "D2", "D3", "D4", "D7", "D9", "D10", "D12"), false),
        HIGHER("D16–D60", setOf("D16", "D20", "D24", "D27", "D30", "D40", "D45", "D60"), false),
        ALL_60("All 60", null, true)
    }

    enum class PlanetFilter(val label: String) {
        ALL("All"),
        VARGOTTAMA("Vargottama"),
        STRONG("Exalt / Own"),
        RETRO_COMBUST("Retro / Combust")
    }

    enum class PlanetSort(val label: String) {
        HOUSE("House"),
        SHADBALA("Shadbala"),
        DIGNITY("Dignity")
    }

    data class SignMeta(
        val index: Int,
        val english: String,
        val sanskrit: String,
        val shortName: String,
        val ruler: String,
        val element: String,
        val modality: String
    )

    data class HouseMeta(
        val number: Int,
        val sanskrit: String,
        val title: String,
        val categories: List<String>,
        val keywords: String
    )

    enum class AspectNature(val label: String) {
        BENEFIC("Benefic"),
        MALEFIC("Malefic"),
        NEUTRAL("Neutral")
    }

    enum class HouseCardFilter(val label: String) {
        SELECTED("Selected"),
        ALL_12("All 12"),
        OCCUPIED("Occupied"),
        ASPECTED("Aspected"),
        KENDRA_TRIKONA("Kendra / Trikona")
    }

    data class AspectHit(
        val fromPlanet: String,
        val fromSymbol: String,
        val fromHouse: Int,
        val toHouse: Int,
        val aspectNumber: Int, // 3, 4, 5, 7, 8, 9, 10
        val label: String,
        val nature: AspectNature = AspectNature.NEUTRAL,
        val aspectType: String = if (aspectNumber == 7) "Full 7th" else "Special ${aspectNumber}th",
        val strengthPercent: Int = 100,
        val planetDignity: String = "Neutral",
        val planetVargaDegree: String = ""
    )

    data class RashiAspectSign(
        val signMeta: SignMeta,
        val houseNumber: Int,
        val residents: List<PlanetVargaDetail>
    )

    data class HouseDeepBreakdown(
        val inspection: HouseInspection,
        val dispositorPlacement: PlanetVargaDetail?,
        val karakaPlacement: PlanetVargaDetail?,
        val lordAspectsOwnHouse: Boolean,
        val beneficAspectCount: Int,
        val maleficAspectCount: Int,
        val rashiAspects: List<RashiAspectSign>,
        val d1ComparisonNote: String,
        val residentKpSubLords: Map<String, String>,
        val yogaKarakaNote: String?
    )

    data class PlanetVargaDetail(
        val placement: VargaPlacement,
        val natal: PlanetPlacement?,
        val dignity: String,
        val isVargottama: Boolean,
        val vargaDegree: Double,
        val vargaDegreeFormatted: String,
        val d1SignName: String,
        val aspectedHouses: List<Int>,
        val ruledHousesInVarga: List<Int>,
        val isCombust: Boolean = false,
        val sunDistanceDeg: Double? = null
    )

    data class HouseInspection(
        val houseNumber: Int,
        val houseMeta: HouseMeta,
        val signMeta: SignMeta,
        val lordPlacement: PlanetVargaDetail?,
        val residents: List<PlanetVargaDetail>,
        val incomingAspects: List<AspectHit>,
        val outgoingAspects: List<AspectHit>,
        val ashtakavargaBindus: Int?,
        val summary: String,
        val naturalKaraka: String = ""
    )

    val SIGNS: List<SignMeta> = listOf(
        SignMeta(0, "Aries", "Mesha", "Ari", "Mars", "Fire", "Movable"),
        SignMeta(1, "Taurus", "Vrishabha", "Tau", "Venus", "Earth", "Fixed"),
        SignMeta(2, "Gemini", "Mithuna", "Gem", "Mercury", "Air", "Dual"),
        SignMeta(3, "Cancer", "Karka", "Can", "Moon", "Water", "Movable"),
        SignMeta(4, "Leo", "Simha", "Leo", "Sun", "Fire", "Fixed"),
        SignMeta(5, "Virgo", "Kanya", "Vir", "Mercury", "Earth", "Dual"),
        SignMeta(6, "Libra", "Tula", "Lib", "Venus", "Air", "Movable"),
        SignMeta(7, "Scorpio", "Vrishchika", "Sco", "Mars", "Water", "Fixed"),
        SignMeta(8, "Sagittarius", "Dhanu", "Sag", "Jupiter", "Fire", "Dual"),
        SignMeta(9, "Capricorn", "Makara", "Cap", "Saturn", "Earth", "Movable"),
        SignMeta(10, "Aquarius", "Kumbha", "Aqu", "Saturn", "Air", "Fixed"),
        SignMeta(11, "Pisces", "Meena", "Pis", "Jupiter", "Water", "Dual")
    )

    val HOUSES: List<HouseMeta> = listOf(
        HouseMeta(1, "Tanu Bhava", "Self & Vitality", listOf("Kendra", "Trikona"), "Identity, constitution, outlook, physical body, life direction"),
        HouseMeta(2, "Dhana Bhava", "Wealth & Speech", listOf("Maraka"), "Resources, family lineage, savings, voice, values, nourishment"),
        HouseMeta(3, "Sahaja Bhava", "Courage & Effort", listOf("Upachaya"), "Initiative, siblings, skills, communication, short journeys"),
        HouseMeta(4, "Sukha Bhava", "Home & Peace", listOf("Kendra"), "Inner contentment, mother, property, vehicles, foundational roots"),
        HouseMeta(5, "Putra Bhava", "Intellect & Creativity", listOf("Trikona"), "Wisdom, creative output, romance, progeny, purva punya"),
        HouseMeta(6, "Ari Bhava", "Service & Resilience", listOf("Dusthana", "Upachaya"), "Daily work, health routines, obstacles, competition, problem solving"),
        HouseMeta(7, "Yuvati Bhava", "Partnerships", listOf("Kendra", "Maraka"), "Spouse, alliances, contracts, public mirror, collaboration"),
        HouseMeta(8, "Randhra Bhava", "Transformation", listOf("Dusthana"), "Deep research, longevity, hidden truths, inheritance, rebirth"),
        HouseMeta(9, "Dharma Bhava", "Fortune & Higher Truth", listOf("Trikona"), "Purpose, teachers, philosophy, blessings, long travels, ethics"),
        HouseMeta(10, "Karma Bhava", "Career & Authority", listOf("Kendra", "Upachaya"), "Vocation, reputation, public impact, leadership, duty"),
        HouseMeta(11, "Labha Bhava", "Gains & Networks", listOf("Upachaya"), "Aspirations, income, community, mentors, fulfillment of goals"),
        HouseMeta(12, "Vyaya Bhava", "Release & Moksha", listOf("Dusthana"), "Rest, foreign lands, solitude, charity, spiritual liberation")
    )

    private val BHAVA_KARAKAS = mapOf(
        1 to "Sun",
        2 to "Jupiter",
        3 to "Mars",
        4 to "Moon",
        5 to "Jupiter",
        6 to "Mars / Saturn",
        7 to "Venus",
        8 to "Saturn",
        9 to "Jupiter / Sun",
        10 to "Sun / Mercury / Jupiter / Saturn",
        11 to "Jupiter",
        12 to "Saturn"
    )

    private val EXALTATION_SIGN = mapOf(
        "Sun" to 0, "Moon" to 1, "Mars" to 9, "Mercury" to 5,
        "Jupiter" to 3, "Venus" to 11, "Saturn" to 6, "Rahu" to 2, "Ketu" to 8
    )

    private val DEBILITATION_SIGN = mapOf(
        "Sun" to 6, "Moon" to 7, "Mars" to 3, "Mercury" to 11,
        "Jupiter" to 9, "Venus" to 5, "Saturn" to 0, "Rahu" to 8, "Ketu" to 2
    )

    private val OWN_SIGNS = mapOf(
        "Sun" to setOf(4),
        "Moon" to setOf(3),
        "Mars" to setOf(0, 7),
        "Mercury" to setOf(2, 5),
        "Jupiter" to setOf(8, 11),
        "Venus" to setOf(1, 6),
        "Saturn" to setOf(9, 10),
        "Rahu" to setOf(10),
        "Ketu" to setOf(7)
    )

    private val PLANET_SHORT = mapOf(
        "Sun" to "Su", "Moon" to "Mo", "Mars" to "Ma", "Mercury" to "Me",
        "Jupiter" to "Ju", "Venus" to "Ve", "Saturn" to "Sa", "Rahu" to "Ra", "Ketu" to "Ke"
    )

    private val SANSKRIT_VARGA_NAMES = mapOf(
        "D1" to "Rashi",
        "D2" to "Hora",
        "D3" to "Drekkana",
        "D4" to "Chaturthamsa",
        "D5" to "Panchamsha",
        "D6" to "Shashthamsha",
        "D7" to "Saptamsa",
        "D8" to "Ashtamsha",
        "D9" to "Navamsa",
        "D10" to "Dasamsa",
        "D11" to "Rudramsha",
        "D12" to "Dwadasamsa",
        "D16" to "Shodasamsa",
        "D20" to "Vimsamsa",
        "D24" to "Chaturvimsamsa",
        "D27" to "Bhamsha",
        "D30" to "Trimsamsa",
        "D40" to "Khavedamsa",
        "D45" to "Akshavedamsa",
        "D60" to "Shashtiamsa"
    )

    private val EXTRA_VARGA_TITLES = mapOf(
        5 to "Panchamsha • Fame, power, recognition & spiritual merit",
        6 to "Shashthamsha • Health resilience, recovery & overcoming obstacles",
        8 to "Ashtamsha • Sudden shifts, longevity & deep research",
        11 to "Rudramsha (Ekadashamsha) • Gains, honors & decisive victory"
    )

    fun sanskritVargaName(code: String): String {
        SANSKRIT_VARGA_NAMES[code]?.let { return it }
        val div = parseDivisor(code)
        return "Harmonic 1/$div"
    }

    fun vargaFullTitle(divisor: Int): String {
        val clamped = divisor.coerceIn(1, 60)
        val code = "D$clamped"
        VedicPredictionsEngine.DIVISIONAL_METADATA.firstOrNull { it.first == code }?.let { return it.third }
        EXTRA_VARGA_TITLES[clamped]?.let { return it }
        return "Harmonic D$clamped • 1/$clamped Rashi subdivision (${vargaArcSpan(clamped)} per slice)"
    }

    fun vargaArcSpan(divisor: Int): String {
        val safeDiv = divisor.coerceIn(1, 60)
        val spanDeg = 30.0 / safeDiv
        val d = floor(spanDeg).toInt()
        val m = floor((spanDeg - d) * 60.0 + 1e-6).toInt()
        val s = floor(((spanDeg - d) * 60.0 - m) * 60.0 + 0.5).toInt()
        return when {
            s > 0 && d == 0 -> String.format(java.util.Locale.US, "%d'%02d\"", m, s)
            s > 0 -> String.format(java.util.Locale.US, "%d°%02d'%02d\"", d, m, s)
            else -> String.format(java.util.Locale.US, "%d°%02d'", d, m)
        }
    }

    fun parseDivisor(code: String): Int {
        return code.removePrefix("D").removePrefix("d").toIntOrNull()?.coerceIn(1, 60) ?: 1
    }

    fun resolveChart(codeOrDiv: String, report: JyotishReport): DivisionalChartDetail {
        val div = parseDivisor(codeOrDiv)
        return VedicExtendedEngine.computeChartByDivisor(div, report)
    }

    fun bhavaKaraka(houseNumber: Int): String = BHAVA_KARAKAS[houseNumber.coerceIn(1, 12)] ?: "Jupiter"

    fun angularDistanceDeg(lonA: Double, lonB: Double): Double {
        val diff = kotlin.math.abs((((lonA - lonB) % 360.0) + 360.0) % 360.0)
        return if (diff > 180.0) 360.0 - diff else diff
    }

    /**
     * Classical Parashari combustion (Asta) orbs from the Sun.
     */
    fun isCombust(
        planet: String,
        sunLongitude: Double,
        planetLongitude: Double,
        isRetrograde: Boolean = false
    ): Boolean {
        val orb = when (planet) {
            "Moon" -> 12.0
            "Mars" -> 17.0
            "Mercury" -> if (isRetrograde) 12.0 else 14.0
            "Jupiter" -> 11.0
            "Venus" -> if (isRetrograde) 8.0 else 10.0
            "Saturn" -> 15.0
            else -> return false
        }
        return angularDistanceDeg(sunLongitude, planetLongitude) <= orb
    }

    fun shortPlanet(name: String): String = PLANET_SHORT[name] ?: name.take(2)

    fun dignityInSign(planet: String, signIndex: Int): String = when {
        EXALTATION_SIGN[planet] == signIndex -> "Exalted"
        DEBILITATION_SIGN[planet] == signIndex -> "Debilitated"
        OWN_SIGNS[planet]?.contains(signIndex) == true -> "Own Sign"
        else -> "Neutral"
    }

    fun dignityRank(dignity: String): Int = when (dignity) {
        "Exalted" -> 4
        "Own Sign" -> 3
        "Neutral" -> 2
        "Debilitated" -> 1
        else -> 0
    }

    /**
     * Classical Parashari aspect offsets (in house count from occupied house, 1-indexed).
     * All grahas cast a full 7th aspect; Mars, Jupiter, Saturn, Rahu, and Ketu cast special aspects.
     */
    fun aspectOffsetsForPlanet(planet: String): List<Int> = when (planet) {
        "Mars" -> listOf(4, 7, 8)
        "Jupiter", "Rahu", "Ketu" -> listOf(5, 7, 9)
        "Saturn" -> listOf(3, 7, 10)
        else -> listOf(7)
    }

    fun formatDegMin(deg: Double): String {
        val norm = ((deg % 30.0) + 30.0) % 30.0
        val d = floor(norm).toInt()
        val m = floor((norm - d) * 60.0).toInt().coerceIn(0, 59)
        return String.format(java.util.Locale.US, "%02d°%02d'", d, m)
    }

    fun computeVargaDegree(natalDegInSign: Double, divisor: Int): Double {
        if (divisor <= 1) return ((natalDegInSign % 30.0) + 30.0) % 30.0
        val raw = natalDegInSign * divisor
        return ((raw % 30.0) + 30.0) % 30.0
    }

    fun ruledHousesInChart(planet: String, lagnaSignIndex: Int): List<Int> {
        val owned = OWN_SIGNS[planet] ?: return emptyList()
        if (planet == "Rahu" || planet == "Ketu") return emptyList()
        return owned.map { sIdx -> ((sIdx - lagnaSignIndex + 12) % 12) + 1 }.sorted()
    }

    fun buildPlanetDetails(
        chart: DivisionalChartDetail,
        report: JyotishReport
    ): List<PlanetVargaDetail> {
        val natalByName = report.planets.associateBy { it.name }
        val sunLon = natalByName["Sun"]?.longitude
        return chart.placements.map { vp ->
            val natal = natalByName[vp.planet]
            val vDeg = if (natal != null) computeVargaDegree(natal.degreeInSign, chart.divisor) else 0.0
            val d1Sign = natal?.signName ?: vp.signName
            val isVargottama = natal != null && natal.signIndex == vp.signIndex && chart.code != "D1"
            val aspected = aspectOffsetsForPlanet(vp.planet).map { off -> ((vp.house - 1 + off - 1) % 12) + 1 }
            val sunDist = if (sunLon != null && natal != null && vp.planet != "Sun") {
                angularDistanceDeg(sunLon, natal.longitude)
            } else null
            val combust = if (sunLon != null && natal != null) {
                isCombust(vp.planet, sunLon, natal.longitude, natal.isRetrograde)
            } else false
            PlanetVargaDetail(
                placement = vp,
                natal = natal,
                dignity = dignityInSign(vp.planet, vp.signIndex),
                isVargottama = isVargottama,
                vargaDegree = vDeg,
                vargaDegreeFormatted = formatDegMin(vDeg),
                d1SignName = d1Sign,
                aspectedHouses = aspected,
                ruledHousesInVarga = ruledHousesInChart(vp.planet, chart.lagnaSignIndex),
                isCombust = combust,
                sunDistanceDeg = sunDist
            )
        }
    }

    fun filterAndSortPlanets(
        details: List<PlanetVargaDetail>,
        filter: PlanetFilter,
        sort: PlanetSort
    ): List<PlanetVargaDetail> {
        val filtered = when (filter) {
            PlanetFilter.ALL -> details
            PlanetFilter.VARGOTTAMA -> details.filter { it.isVargottama }
            PlanetFilter.STRONG -> details.filter { it.dignity == "Exalted" || it.dignity == "Own Sign" }
            PlanetFilter.RETRO_COMBUST -> details.filter {
                (it.placement.isRetrograde && it.placement.planet !in setOf("Rahu", "Ketu")) || it.isCombust
            }
        }
        return when (sort) {
            PlanetSort.HOUSE -> filtered.sortedWith(compareBy({ it.placement.house }, { it.placement.planet }))
            PlanetSort.SHADBALA -> filtered.sortedByDescending { it.natal?.shadbalaRupas ?: 0.0 }
            PlanetSort.DIGNITY -> filtered.sortedWith(
                compareByDescending<PlanetVargaDetail> { dignityRank(it.dignity) }
                    .thenByDescending { it.isVargottama }
                    .thenBy { it.placement.house }
            )
        }
    }

    fun countVargottama(chart: DivisionalChartDetail, report: JyotishReport): Int {
        if (chart.code == "D1") return 0
        val natalByName = report.planets.associateBy { it.name }
        return chart.placements.count { vp ->
            val natal = natalByName[vp.planet]
            natal != null && natal.signIndex == vp.signIndex
        }
    }

    fun planetNature(planet: String): AspectNature = when (planet) {
        "Jupiter", "Venus", "Moon", "Mercury" -> AspectNature.BENEFIC
        "Sun", "Mars", "Saturn", "Rahu", "Ketu" -> AspectNature.MALEFIC
        else -> AspectNature.NEUTRAL
    }

    /**
     * Classical Jaimini Rashi Drishti (Sign Aspects):
     * - Movable (0,3,6,9) aspects all Fixed signs except the adjacent sign (s + 1).
     * - Fixed (1,4,7,10) aspects all Movable signs except the adjacent sign (s - 1).
     * - Dual (2,5,8,11) aspects the other three Dual signs.
     */
    fun jaiminiRashiAspectSigns(signIndex: Int): List<Int> {
        val s = ((signIndex % 12) + 12) % 12
        return when (s % 3) {
            0 -> listOf(1, 4, 7, 10).filter { it != (s + 1) % 12 }
            1 -> listOf(0, 3, 6, 9).filter { it != (s + 11) % 12 }
            else -> listOf(2, 5, 8, 11).filter { it != s }
        }
    }

    fun inspectHouse(
        chart: DivisionalChartDetail,
        houseNumber: Int,
        report: JyotishReport
    ): HouseInspection {
        val safeHouse = houseNumber.coerceIn(1, 12)
        val meta = HOUSES[safeHouse - 1]
        val signIndex = (chart.lagnaSignIndex + safeHouse - 1) % 12
        val sign = SIGNS[signIndex]
        val karaka = bhavaKaraka(safeHouse)
        val allDetails = buildPlanetDetails(chart, report)
        val residents = allDetails.filter { it.placement.house == safeHouse }
        val lordPlacement = allDetails.firstOrNull { it.placement.planet == sign.ruler }

        val incoming = mutableListOf<AspectHit>()
        val outgoing = mutableListOf<AspectHit>()
        allDetails.forEach { d ->
            val fromH = d.placement.house
            val nature = planetNature(d.placement.planet)
            val virupaPct = when {
                d.dignity == "Exalted" -> 100
                d.dignity == "Own Sign" -> 95
                d.dignity == "Debilitated" -> 70
                else -> 85
            }
            aspectOffsetsForPlanet(d.placement.planet).forEach { offset ->
                val targetH = ((fromH - 1 + offset - 1) % 12) + 1
                val hit = AspectHit(
                    fromPlanet = d.placement.planet,
                    fromSymbol = d.placement.symbol,
                    fromHouse = fromH,
                    toHouse = targetH,
                    aspectNumber = offset,
                    label = "${d.placement.planet} (${offset}th)",
                    nature = nature,
                    aspectType = if (offset == 7) "Full 7th" else "Special ${offset}th",
                    strengthPercent = virupaPct,
                    planetDignity = d.dignity,
                    planetVargaDegree = d.vargaDegreeFormatted
                )
                if (targetH == safeHouse && fromH != safeHouse) incoming.add(hit)
                if (fromH == safeHouse && targetH != safeHouse) outgoing.add(hit)
            }
        }

        val bindus = if (chart.code == "D1") report.ashtakavargaHouseBindus.getOrNull(safeHouse - 1) else null

        val summary = buildString {
            append("${chart.code} House $safeHouse (${meta.sanskrit} • ${meta.title}) falls in ${sign.english} (${sign.sanskrit}), a ${sign.modality.lowercase()} ${sign.element.lowercase()} sign ruled by ${sign.ruler} (Natural Karaka: $karaka).")
            if (lordPlacement != null) {
                append(" In this chart, lord ${sign.ruler} occupies House ${lordPlacement.placement.house} (${lordPlacement.placement.signName}, ${lordPlacement.dignity}).")
            }
            if (residents.isEmpty()) {
                append(" Unoccupied; results depend primarily on ${sign.ruler}'s condition and incoming aspects.")
            } else {
                val names = residents.joinToString(", ") {
                    val extras = buildList {
                        add(it.dignity)
                        if (it.isVargottama) add("Vargottama")
                        if (it.isCombust) add("Combust")
                    }
                    "${it.placement.planet} (${extras.joinToString(", ")})"
                }
                append(" Occupied by $names.")
            }
            if (incoming.isNotEmpty()) {
                append(" Aspected by ${incoming.joinToString(", ") { it.label }}.")
            }
        }

        return HouseInspection(
            houseNumber = safeHouse,
            houseMeta = meta,
            signMeta = sign,
            lordPlacement = lordPlacement,
            residents = residents,
            incomingAspects = incoming,
            outgoingAspects = outgoing,
            ashtakavargaBindus = bindus,
            summary = summary,
            naturalKaraka = karaka
        )
    }

    fun buildHouseBreakdown(
        chart: DivisionalChartDetail,
        houseNumber: Int,
        report: JyotishReport
    ): HouseDeepBreakdown {
        val inspection = inspectHouse(chart, houseNumber, report)
        val allDetails = buildPlanetDetails(chart, report)
        val lord = inspection.lordPlacement
        val dispositor = if (lord != null) {
            val dispPlanetName = SIGNS[lord.placement.signIndex].ruler
            allDetails.firstOrNull { it.placement.planet == dispPlanetName }
        } else null

        val primaryKaraka = inspection.naturalKaraka.substringBefore(" /").trim()
        val karakaPlacement = allDetails.firstOrNull { it.placement.planet == primaryKaraka }
        val lordAspectsOwn = inspection.incomingAspects.any { it.fromPlanet == inspection.signMeta.ruler }
        val beneficCount = inspection.incomingAspects.count { it.nature == AspectNature.BENEFIC }
        val maleficCount = inspection.incomingAspects.count { it.nature == AspectNature.MALEFIC }

        val rashiSigns = jaiminiRashiAspectSigns(inspection.signMeta.index).map { sIdx ->
            val hNum = ((sIdx - chart.lagnaSignIndex + 12) % 12) + 1
            RashiAspectSign(
                signMeta = SIGNS[sIdx],
                houseNumber = hNum,
                residents = allDetails.filter { it.placement.signIndex == sIdx }
            )
        }.sortedBy { it.houseNumber }

        val d1Note = if (chart.divisor > 1) {
            val d1SignIdx = (report.lagnaSignIndex + inspection.houseNumber - 1) % 12
            val d1Sign = SIGNS[d1SignIdx]
            "D1 H${inspection.houseNumber}: ${d1Sign.english} (${d1Sign.ruler}) → ${chart.code}: ${inspection.signMeta.english} (${inspection.signMeta.ruler})"
        } else ""

        val kpMap = report.kpSubLords
            .associate { it.body to "${it.signLord} / ${it.starLord} / ${it.subLord}" }

        val kendras = setOf(1, 4, 7, 10)
        val trikonas = setOf(5, 9)
        val yogaKarakaCandidates = buildList {
            lord?.let { add(it) }
            addAll(inspection.residents)
        }.distinctBy { it.placement.planet }
            .filter { p ->
                val ruled = p.ruledHousesInVarga
                ruled.any { it in kendras } && ruled.any { it in trikonas }
            }
        val yogaNote = if (yogaKarakaCandidates.isNotEmpty()) {
            val first = yogaKarakaCandidates.first()
            "${first.placement.planet} acts as Yoga Karaka in ${chart.code} (rules H${first.ruledHousesInVarga.joinToString(" & H")})"
        } else null

        return HouseDeepBreakdown(
            inspection = inspection,
            dispositorPlacement = dispositor,
            karakaPlacement = karakaPlacement,
            lordAspectsOwnHouse = lordAspectsOwn,
            beneficAspectCount = beneficCount,
            maleficAspectCount = maleficCount,
            rashiAspects = rashiSigns,
            d1ComparisonNote = d1Note,
            residentKpSubLords = kpMap,
            yogaKarakaNote = yogaNote
        )
    }

    fun buildAllHouseBreakdowns(
        chart: DivisionalChartDetail,
        report: JyotishReport
    ): List<HouseDeepBreakdown> = (1..12).map { h -> buildHouseBreakdown(chart, h, report) }

    fun filterHouseBreakdowns(
        all: List<HouseDeepBreakdown>,
        filter: HouseCardFilter,
        selectedHouse: Int
    ): List<HouseDeepBreakdown> = when (filter) {
        HouseCardFilter.SELECTED -> all.filter { it.inspection.houseNumber == selectedHouse }
        HouseCardFilter.ALL_12 -> all
        HouseCardFilter.OCCUPIED -> all.filter { it.inspection.residents.isNotEmpty() }
        HouseCardFilter.ASPECTED -> all.filter { it.inspection.incomingAspects.isNotEmpty() }
        HouseCardFilter.KENDRA_TRIKONA -> all.filter {
            it.inspection.houseMeta.categories.any { c -> c == "Kendra" || c == "Trikona" }
        }
    }

    /**
     * Collects a planet's exact placement across ALL 16 Shodashvarga charts (D1–D60).
     */
    data class CrossVargaPlanetRow(
        val chartCode: String,
        val vargaTitle: String,
        val signName: String,
        val house: Int,
        val dignity: String,
        val isVargottama: Boolean
    )

    fun planetAcrossAllVargas(
        planetName: String,
        report: JyotishReport
    ): List<CrossVargaPlanetRow> {
        val natalSign = report.planets.firstOrNull { it.name == planetName }?.signIndex
        return report.allDivisionalCharts.mapNotNull { chart ->
            val vp = chart.placements.firstOrNull { it.planet == planetName } ?: return@mapNotNull null
            CrossVargaPlanetRow(
                chartCode = chart.code,
                vargaTitle = sanskritVargaName(chart.code),
                signName = vp.signName,
                house = vp.house,
                dignity = dignityInSign(planetName, vp.signIndex),
                isVargottama = natalSign != null && natalSign == vp.signIndex && chart.code != "D1"
            )
        }
    }
}
