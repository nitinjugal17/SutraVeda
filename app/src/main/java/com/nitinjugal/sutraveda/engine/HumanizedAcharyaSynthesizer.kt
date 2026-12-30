package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import com.nitinjugal.sutraveda.model.RagCitation
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/**
 * Question-specific, genuinely humanized Vedic Acharya synthesizer (100% offline).
 *
 * IMPORTANT: Never hijacks specialized deterministic engines (Palmistry, Face Reading,
 * Numerology/Lo Shu, Nadi D150/BNN, Circle Synastry, Ashtakavarga 337, Gochar Transits,
 * Active Dasha Timing, Yogas & Panchang, Calculation Proof, or Birth-Time Sensitivity).
 *
 * For deep life-guidance topics, each intent pulls ONLY the chart factors, Dasha windows,
 * Avasthas, Shadbala, Lal Kitab rules, and remedies that actually answer THAT question —
 * including named-planet deep-dives ("Tell me about my Saturn") and specific-year
 * forecasts ("How will 2027 be?").
 */
object HumanizedAcharyaSynthesizer {

    data class AcharyaReply(
        val toolName: String,
        val displayText: String,
        val spokenText: String
    )

    private val GREETINGS = listOf(
        "Come, sit comfortably",
        "Let us look closely into your question",
        "Warm blessings to you",
        "Take a calm breath — here is what stands out clearly"
    )

    private val SPECIALIZED_PASSTHROUGH_TOOLS = setOf(
        "nadi_jyotish.get_full_nadi_report",
        "sutraveda.circle_relationship_oracle",
        "hasta_samudrika.analyze_mounts",
        "mukh_samudrika.facial_thirds",
        "ank_jyotish.loshu_remedies",
        "openjyotish.get_ashtakavarga_337",
        "libre_jyotish.check_gochar_transits",
        "openjyotish.get_active_dasha",
        "openjyotish.get_yogas_panchang",
        "openjyotish.inspect_shodashvarga",
        "sutraveda.calculation_audit_trail",
        "libre_jyotish.check_birth_time_sensitivity"
    )

    private val PLANETS = listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn", "Rahu", "Ketu")
    private val SIGN_NAMES = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )
    private val SIGN_LORDS = listOf(
        "Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury",
        "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter"
    )
    private val YEAR_REGEX = Regex("\\b(199\\d|20[0-4]\\d)\\b")

    private val PLANET_SIGNIFICATIONS = mapOf(
        "Sun" to "vitality, confidence, father, authority, and visible leadership",
        "Moon" to "mind, emotional security, mother, intuition, and inner peace",
        "Mars" to "courage, drive, siblings, property, ambition, and decisive action",
        "Mercury" to "intellect, speech, commerce, writing, learning, and analytical agility",
        "Jupiter" to "wisdom, teachers, fortune, abundance, ethics, and expansion",
        "Venus" to "love, harmony, artistry, comforts, marriage, and refined taste",
        "Saturn" to "discipline, karma, patience, steady mastery, duty, and lasting structure",
        "Rahu" to "unconventional ambition, innovation, foreign links, curiosity, and breakthroughs",
        "Ketu" to "detachment, deep intuition, research, spirituality, and subtle insight"
    )

    fun shouldHandle(
        question: String,
        hasFocusedMember: Boolean,
        baseToolName: String = ""
    ): Boolean {
        if (hasFocusedMember) return false
        val q = question.lowercase(Locale.US)
        // Always keep calculation proof & birth-time sensitivity on their exact audit engines
        if (q.contains("how did you calculate") || q.contains("sensitivity") || q.contains("margin") || q.contains("rectif")) {
            return false
        }
        // Explicitly requested deep Acharya intents (planet deep-dive, specific year, Lal Kitab, timeline)
        val asksDeepTimeline = q.contains("past") && q.contains("future")
        val asksLalKitab = q.contains("lal kitab") || q.contains("lalkitab") || q.contains("totka") || q.contains("varshphal") || q.contains("rin")
        val asksSpecificYear = extractTargetYear(q) != null
        val asksSpecificPlanet = detectNamedPlanet(q) != null && !q.contains("transit") && !q.contains("sade sati") && !q.contains("gochar")
        if (asksDeepTimeline || asksLalKitab || asksSpecificYear || asksSpecificPlanet) {
            return true
        }
        // Never hijack specialized engines (Nadi, Circle, Palmistry, Face, Numerology, SAV, Gochar, Dasha, Yogas, D9)
        if (baseToolName in SPECIALIZED_PASSTHROUGH_TOOLS) {
            return false
        }
        return true
    }

    fun synthesize(
        question: String,
        profile: BirthProfile?,
        summary: PipelineRunSummary,
        citations: List<RagCitation>,
        baseToolName: String
    ): AcharyaReply {
        val j = summary.jyotish
        val n = summary.numerology
        val av = j.ashtakavargaReport ?: AshtakavargaEngine.compute(j.planets, j.lagnaSignIndex)
        val pro = ParasharaProEngine.analyze(profile, j)
        val lal = LalKitabEngine.analyze(profile, j)
        val nadi = NadiAstrologyEngine.analyze(profile, j)
        val holistic = HolisticAstrologyEngine.analyzeAll(profile, j, n)

        val fullName = profile?.fullName?.takeIf { it.isNotBlank() } ?: "Dear Friend"
        val firstName = fullName.substringBefore(' ').ifBlank { fullName }
        val q = question.lowercase(Locale.US)
        val greet = GREETINGS[abs(question.hashCode() + j.lagnaSignIndex) % GREETINGS.size]
        val namedPlanet = detectNamedPlanet(q)
        val targetYear = extractTargetYear(q)
        val topic = detectFocusTopic(q, namedPlanet, targetYear)
        val topCitation = citations.firstOrNull { it.score >= 0.14f }

        val (toolId, display, spoken) = when (topic.key) {
            "planet" -> buildPlanetDeepDive(
                planetName = namedPlanet ?: pro.strongestPlanet,
                firstName = firstName, greet = greet, q = q,
                j = j, av = av, pro = pro, lal = lal, topCitation = topCitation
            )
            "year" -> buildYearForecast(
                year = targetYear ?: Calendar.getInstance().get(Calendar.YEAR),
                firstName = firstName, greet = greet, profile = profile,
                j = j, pro = pro, lal = lal, n = n, topCitation = topCitation
            )
            "career" -> buildCareerReply(
                firstName = firstName, greet = greet, q = q,
                j = j, av = av, pro = pro, lal = lal,
                holistic = holistic, topCitation = topCitation
            )
            "marriage" -> buildMarriageReply(
                firstName = firstName, greet = greet,
                j = j, av = av, pro = pro, lal = lal, nadi = nadi,
                holistic = holistic, topCitation = topCitation
            )
            "wealth" -> buildWealthReply(
                firstName = firstName, greet = greet,
                j = j, av = av, pro = pro, lal = lal,
                holistic = holistic, topCitation = topCitation
            )
            "health" -> buildHealthReply(
                firstName = firstName, greet = greet,
                j = j, av = av, pro = pro, lal = lal, nadi = nadi,
                holistic = holistic, topCitation = topCitation
            )
            "study" -> buildStudyReply(
                firstName = firstName, greet = greet,
                j = j, av = av, pro = pro, lal = lal,
                holistic = holistic, topCitation = topCitation
            )
            "lalkitab" -> buildLalKitabReply(
                firstName = firstName, greet = greet,
                j = j, pro = pro, lal = lal, topCitation = topCitation
            )
            "remedy" -> buildRemedyReply(
                firstName = firstName, greet = greet, q = q,
                j = j, av = av, pro = pro, lal = lal,
                holistic = holistic, topCitation = topCitation
            )
            else -> buildOverviewReply(
                firstName = firstName, greet = greet,
                j = j, n = n, summary = summary, av = av, pro = pro, lal = lal, nadi = nadi,
                holistic = holistic, topCitation = topCitation, baseToolName = baseToolName
            )
        }

        return AcharyaReply(
            toolName = toolId,
            displayText = display.trim(),
            spokenText = OracleConversationalEngine.humanizeForSpeech(spoken.trim())
        )
    }

    // ─── 1. Named Planet Deep-Dive (Sun / Moon / Mars / Mercury / Jupiter / Venus / Saturn / Rahu / Ketu) ───
    private fun buildPlanetDeepDive(
        planetName: String,
        firstName: String,
        greet: String,
        q: String,
        j: JyotishReport,
        av: com.nitinjugal.sutraveda.model.AshtakavargaReport,
        pro: ParasharaProEngine.ParasharaProReport,
        lal: LalKitabEngine.LalKitabReport,
        topCitation: RagCitation?
    ): Triple<String, String, String> {
        val pl = j.planets.firstOrNull { it.name.equals(planetName, ignoreCase = true) }
        val shad = pro.shadbala.firstOrNull { it.planet.equals(planetName, ignoreCase = true) }
        val avastha = pro.avasthas.firstOrNull { it.planet.equals(planetName, ignoreCase = true) }
        val lk = lal.planetEntries.firstOrNull { it.planet.equals(planetName, ignoreCase = true) }
        val bavRow = av.bavRows.firstOrNull { it.planet.equals(planetName, ignoreCase = true) }
        val bavInHouse = pl?.let { bavRow?.signBindus?.getOrNull(it.signIndex) }
        val transit = j.transits.firstOrNull { it.planet.equals(planetName, ignoreCase = true) }
        val karaka = pro.charaKarakas.firstOrNull { it.planet.equals(planetName, ignoreCase = true) }
        val mahaMatches = j.dashas.filter { it.lord.equals(planetName, ignoreCase = true) }
        val significations = PLANET_SIGNIFICATIONS[planetName] ?: "key karmic themes"
        val isPastMaha = mahaMatches.any { it.endYear < j.currentDecimalYear }
        val activeMaha = mahaMatches.firstOrNull { it.isCurrent }
        val nextMaha = mahaMatches.firstOrNull { it.startYear > j.currentDecimalYear }

        val disp = buildString {
            appendLine("$greet, $firstName. Here is a focused deep-dive on your $planetName ($significations).")
            appendLine()
            if (pl != null) {
                appendLine("Natal Placement & Dignity")
                appendLine("• Sign & House: ${pl.signName} in House ${pl.house} at ${String.format(Locale.US, "%.2f", pl.degreeInSign)}° (${pl.dignity})")
                appendLine("• Nakshatra: ${pl.nakshatra} (Pada ${pl.pada}, Lord: ${pl.nakshatraLord}) • D9 Navamsa: ${pl.navamsaSignName}")
                if (karaka != null) appendLine("• Jaimini Role: ${karaka.role} (${karaka.code})")
                if (bavInHouse != null) appendLine("• Bhinnashtakavarga Support: $bavInHouse bindus in ${pl.signName} (Total: ${bavRow?.total})")
                appendLine()
            }
            appendLine("Past — How $planetName Worked Earlier")
            when {
                isPastMaha -> appendLine("• You already lived through $planetName Mahadasha, which built lasting habits around $significations.")
                activeMaha != null -> appendLine("• $planetName Mahadasha is your live schoolroom right now (started ${activeMaha.startDateStr}).")
                else -> appendLine("• Earlier chapters activated $planetName through Antardashas and transits across House ${pl?.house ?: 1}.")
            }
            appendLine()
            appendLine("Present — Live Strength & Lal Kitab State")
            if (shad != null) {
                appendLine("• Parashara Shadbala: ${String.format(Locale.US, "%.2f", shad.rupas)} Rupas (${String.format(Locale.US, "%.0f", shad.ratioPct)}% of classical mark, Rank #${shad.rank}/7 — ${shad.verdict})")
                appendLine("• Ishta Phala (ease): ${String.format(Locale.US, "%.1f", shad.ishtaPhala)} • Kashta Phala (effort): ${String.format(Locale.US, "%.1f", shad.kashtaPhala)}")
            }
            if (avastha != null) {
                appendLine("• Avastha: ${avastha.baladi} / ${avastha.jagradadi} — ${avastha.lifeCue}")
            }
            if (lk != null) {
                appendLine("• Lal Kitab (Age ${lal.currentAgeYears}): Natal H${lk.natalHouse} (Pakka Ghar H${lk.pakkaGhar}) → Varshphal H${lk.varshphalHouse} [${lk.status}]")
                appendLine("  ${lk.prediction}")
            }
            transit?.let {
                appendLine("• Live Transit (Gochar): Currently in ${it.transitSign} (House ${it.houseFromMoon} from your ${j.moonSign} Moon) — ${it.summary}")
            }
            appendLine()
            appendLine("Future — Next $planetName Windows")
            when {
                activeMaha != null -> appendLine("• Active $planetName Mahadasha runs through ${activeMaha.endDateStr}. Focus on honoring $significations patiently.")
                nextMaha != null -> appendLine("• Next $planetName Mahadasha arrives ${nextMaha.startDateStr} – ${nextMaha.endDateStr}.")
                else -> appendLine("• Look for $planetName Antardashas inside your active ${j.currentMahadasha} cycle.")
            }
            if (q.contains("bad") || q.contains("good") || q.contains("weak") || q.contains("strong")) {
                val verdictLine = if (shad != null && shad.ratioPct >= 100.0) {
                    "Verdict: $planetName is genuinely supportive and strong in your chart — use its gifts consciously rather than fearing it."
                } else {
                    "Verdict: $planetName works best with gentle patience and consistency rather than rushing outcomes."
                }
                appendLine("• $verdictLine")
            }
            appendLine()
            appendLine("Lal Kitab & Practical Remedy for $planetName")
            lk?.let { appendLine("• Totka: ${it.totkaUpay}") }
            topCitation?.let {
                appendLine()
                append("Shastra Reference (${it.sourceTitle}): ${it.snippet}")
            }
        }

        val spoken = buildString {
            append("$greet, $firstName. Let us look closely at your $planetName, which governs $significations. ")
            if (pl != null) {
                append("In your birth chart, $planetName sits in ${pl.signName} in house ${pl.house}, in ${pl.nakshatra} Nakshatra, with ${pl.dignity} dignity, and moves to ${pl.navamsaSignName} in Navamsa. ")
            }
            if (shad != null) {
                append("Its Shadbala strength is ${String.format(Locale.US, "%.1f", shad.rupas)} Rupas, ranked number ${shad.rank} of seven, marked ${shad.verdict}. ")
            }
            avastha?.let { append("${it.lifeCue} ") }
            lk?.let { append("In Lal Kitab for age ${lal.currentAgeYears}, $planetName moves to house ${it.varshphalHouse}. Simple remedy: ${it.totkaUpay} ") }
            transit?.let { append("In today's live sky, $planetName is transiting ${it.transitSign}, house ${it.houseFromMoon} from your Moon. ") }
        }
        return Triple("acharya.planet_${planetName.lowercase(Locale.US)}", disp, spoken)
    }

    // ─── 2. Specific Year Forecast ("How will 2027 be?") ───
    private fun buildYearForecast(
        year: Int,
        firstName: String,
        greet: String,
        profile: BirthProfile?,
        j: JyotishReport,
        pro: ParasharaProEngine.ParasharaProReport,
        lal: LalKitabEngine.LalKitabReport,
        n: com.nitinjugal.sutraveda.model.NumerologyReport,
        topCitation: RagCitation?
    ): Triple<String, String, String> {
        val midDec = year + 0.5
        val birthYr = profile?.year ?: (Calendar.getInstance().get(Calendar.YEAR) - lal.currentAgeYears)
        val ageThatYear = (year - birthYr).coerceAtLeast(1)
        val maha = j.dashas.firstOrNull { midDec >= it.startYear && midDec < it.endYear }
        val antarStart = maha?.antardashas?.firstOrNull { (year + 0.15) >= it.startYear && (year + 0.15) < it.endYear }
        val antarLate = maha?.antardashas?.firstOrNull { (year + 0.85) >= it.startYear && (year + 0.85) < it.endYear }
        val yogini = j.yoginiDashas.firstOrNull { midDec >= it.startYear && midDec < it.endYear }
        val prevMaha = j.dashas.firstOrNull { (year - 2.0) >= it.startYear && (year - 2.0) < it.endYear }
        val nextShift = maha?.antardashas?.firstOrNull { it.startYear >= (year + 0.85) }
        val rulerForYear = antarStart?.lord ?: maha?.lord ?: j.currentAntardasha
        val lkRuler = lal.planetEntries.firstOrNull { it.planet == rulerForYear }

        // Personal Year in numerology for that calendar year
        val pyDigits = (profile?.day ?: 1) + (profile?.month ?: 1) + year.toString().sumOf { it - '0' }
        val personalYear = reduceTo1to9(pyDigits)

        val disp = buildString {
            appendLine("$greet, $firstName. Here is your personal forecast for $year (Age ~$ageThatYear • Personal Year $personalYear).")
            appendLine()
            appendLine("Past — Lead-In to $year")
            if (prevMaha != null) {
                appendLine("• Entering $year from ${prevMaha.lord} energy, carrying lessons from ${prevMaha.startDateStr} onward.")
            } else {
                appendLine("• Builds on your active ${j.currentMahadasha}–${j.currentAntardasha} groundwork.")
            }
            appendLine()
            appendLine("Present — Active Timing Inside $year")
            if (maha != null) {
                appendLine("• Vimshottari Mahadasha: ${maha.lord} (${maha.startDateStr} – ${maha.endDateStr})")
                antarStart?.let { appendLine("• Early $year: ${maha.lord}–${it.lord} (${it.startDateStr} – ${it.endDateStr}) — ${it.prediction}") }
                if (antarLate != null && antarLate.lord != antarStart?.lord) {
                    appendLine("• Late $year Shift: ${maha.lord}–${antarLate.lord} (${antarLate.startDateStr} – ${antarLate.endDateStr}) — ${antarLate.prediction}")
                }
            } else {
                appendLine("• Active cycle shifts outside the precomputed 120-year window; consult your Dasha tab.")
            }
            yogini?.let { appendLine("• Yogini Clock: ${it.yoginiName} (${it.planetRuler}) — ${it.quality} tone") }
            appendLine("• Numerology Personal Year $personalYear: ${personalYearTheme(personalYear)}")
            appendLine()
            appendLine("Future — What Follows $year")
            if (nextShift != null) {
                appendLine("• Immediately after $year, ${maha.lord}–${nextShift.lord} begins (${nextShift.startDateStr}), opening ${nextShift.prediction}")
            } else {
                pro.futureChapters.firstOrNull()?.let { appendLine("• Next major chapter: ${it.label} (${it.dateRange}) — ${it.theme}") }
            }
            appendLine("• Focus Check: Your strongest ally overall is ${pro.strongestPlanet}; keep Sade Sati pacing in mind (${pro.sadeSatiStatus.substringBefore('(').trim()}).")
            appendLine()
            appendLine("Lal Kitab Remedy for $year ($rulerForYear)")
            appendLine("• ${lkRuler?.totkaUpay ?: lal.topThreeUpays.firstOrNull().orEmpty()}")
            topCitation?.let {
                appendLine()
                append("Classical Anchor (${it.sourceTitle}): ${it.snippet}")
            }
        }

        val spoken = buildString {
            append("$greet, $firstName. Here is your forecast for the year $year, around age $ageThatYear, in Numerology Personal Year $personalYear. ")
            if (maha != null) {
                append("You will be in ${maha.lord} Mahadasha. ")
                antarStart?.let { append("Early $year highlights ${it.lord} Antardasha: ${it.prediction} ") }
                if (antarLate != null && antarLate.lord != antarStart?.lord) {
                    append("Later in $year, you shift into ${antarLate.lord} Antardasha: ${antarLate.prediction} ")
                }
            }
            append("Your Personal Year $personalYear emphasizes ${personalYearTheme(personalYear)} ")
            lkRuler?.let { append("Lal Kitab tip for $rulerForYear: ${it.totkaUpay} ") }
        }
        return Triple("acharya.year_$year", disp, spoken)
    }

    // ─── 3. Career (distinct angle for job/promotion vs business/startup) ───
    private fun buildCareerReply(
        firstName: String,
        greet: String,
        q: String,
        j: JyotishReport,
        av: com.nitinjugal.sutraveda.model.AshtakavargaReport,
        pro: ParasharaProEngine.ParasharaProReport,
        lal: LalKitabEngine.LalKitabReport,
        holistic: HolisticAstrologyEngine.HolisticSnapshot,
        topCitation: RagCitation?
    ): Triple<String, String, String> {
        val asksBusiness = listOf("business", "startup", "company", "freelance", "founder", "entrepreneur", "self").any { q.contains(it) }
        val asksJobSwitch = listOf("switch", "change", "new job", "quit", "promotion", "interview", "offer", "salary", "raise").any { q.contains(it) }
        val h10Idx = (j.lagnaSignIndex + 9) % 12
        val h10Sign = SIGN_NAMES[h10Idx]
        val h10Lord = SIGN_LORDS[h10Idx]
        val h10Planets = j.planets.filter { it.house == 10 }
        val h10Bindus = av.savHouseBindus[9]
        val h6Bindus = av.savHouseBindus[5] // service/jobs
        val h7Bindus = av.savHouseBindus[6] // business/trade
        val h11Bindus = av.savHouseBindus[10] // gains/income
        val amk = pro.charaKarakas.firstOrNull { it.code == "AmK" }
        val d10Placements = j.divisionalMatrix.filter { it.vargas["D10"] != null }.take(4)
        val sc = holistic.lifeScenarios.firstOrNull { it.id == "career" } ?: holistic.lifeScenarios.first()
        val angleHeading = when {
            asksBusiness -> "Business & Entrepreneurship Reading"
            asksJobSwitch -> "Job Switch, Promotion & Growth Reading"
            else -> "Career & Karma Bhava Reading"
        }

        val disp = buildString {
            appendLine("$greet, $firstName. Here is your $angleHeading (Score: ${sc.score}/100).")
            appendLine()
            appendLine("10th House & D10 Career Blueprint")
            appendLine("• 10th House (Karma): $h10Sign — $h10Bindus SAV bindus (${AshtakavargaEngine.savStrengthLabel(h10Bindus)}), ruled by $h10Lord")
            appendLine("• Planets in 10th: ${h10Planets.joinToString(", ") { "${it.name} (${it.dignity})" }.ifBlank { "No direct occupant — driven by $h10Lord" }}")
            amk?.let { appendLine("• Amatyakaraka (Jaimini Career Lead): ${it.planet} in ${it.signName} (Navamsa: ${it.navamsaSign})") }
            if (d10Placements.isNotEmpty()) {
                appendLine("• D10 Dashamsha Glimpse: ${d10Placements.joinToString(" • ") { "${it.planet} in ${it.vargas["D10"]}" }}")
            }
            if (asksBusiness || asksJobSwitch) {
                appendLine("• Job vs Business Balance: 6th House (Service/Salary) = $h6Bindus bindus vs 7th House (Business/Trade) = $h7Bindus bindus • 11th (Gains) = $h11Bindus")
            }
            appendLine()
            appendLine("Past — Career Foundations")
            pro.pastChapters.lastOrNull()?.let { appendLine("• ${it.label} (${it.dateRange}): shaped your work ethic and problem-solving edge.") }
            appendLine()
            appendLine("Present — Work Climate (${j.currentMahadasha}–${j.currentAntardasha})")
            appendLine("• ${sc.whatWillHappen}")
            when {
                asksBusiness -> appendLine("• Business Advice: ${if (h7Bindus >= h6Bindus) "Trade, partnerships, and independent ownership carry strong natural support — start lean and prove cashflow early." else "Your service/salary house (H6: $h6Bindus) outscores trade (H7: $h7Bindus) right now — validate a side venture before leaving steady income."}")
                asksJobSwitch -> appendLine("• Job/Promotion Advice: Negotiate visibly on measurable outcomes; 11th house gains sit at $h11Bindus bindus.")
                else -> appendLine("• ${sc.kidLine}")
            }
            appendLine()
            appendLine("Future — Upcoming Career Shifts")
            pro.futureChapters.take(3).forEach { f -> appendLine("• ${f.label} (${f.dateRange}): ${f.theme}") }
            appendLine()
            appendLine("Career Remedies & Lal Kitab Upāya")
            appendLine("• Mantra: ${sc.remedy.mantraSanskrit} (${sc.remedy.bestDayAndCount})")
            val careerLk = lal.planetEntries.firstOrNull { it.planet == h10Lord }
            appendLine("• Lal Kitab ($h10Lord, 10th lord): ${careerLk?.totkaUpay ?: lal.topThreeUpays.firstOrNull().orEmpty()}")
            appendLine("• Vastu & Color: ${sc.remedy.vastuTip} • Colors: ${sc.remedy.luckyColors.joinToString(", ")}")
            topCitation?.let {
                appendLine()
                append("Classical Anchor (${it.sourceTitle}): ${it.snippet}")
            }
        }

        val spoken = buildString {
            append("$greet, $firstName. Here is your $angleHeading. ")
            append("Your tenth house of career is $h10Sign, ruled by $h10Lord, supported by $h10Bindus Ashtakavarga bindus. ")
            amk?.let { append("In Jaimini astrology, your career karaka is ${it.planet} in ${it.signName}. ") }
            if (asksBusiness) {
                append("Comparing service house six with $h6Bindus bindus against business house seven with $h7Bindus bindus: ")
                append(if (h7Bindus >= h6Bindus) "independent business has strong backing when launched carefully. " else "keeping steady income while testing your idea on the side is wiser right now. ")
            } else {
                append("${sc.kidLine} ")
            }
            pro.futureChapters.firstOrNull()?.let { append("Your next major timing shift arrives in ${it.label}. ") }
            append("Try this simple career habit: ${sc.remedy.dailyKindHabit}")
        }
        return Triple("acharya.career", disp, spoken)
    }

    // ─── 4. Love & Marriage (7th + D9 + DK + UL + Kuja + Nadi Dosha) ───
    private fun buildMarriageReply(
        firstName: String,
        greet: String,
        j: JyotishReport,
        av: com.nitinjugal.sutraveda.model.AshtakavargaReport,
        pro: ParasharaProEngine.ParasharaProReport,
        lal: LalKitabEngine.LalKitabReport,
        nadi: NadiAstrologyEngine.NadiFullReport,
        holistic: HolisticAstrologyEngine.HolisticSnapshot,
        topCitation: RagCitation?
    ): Triple<String, String, String> {
        val h7Idx = (j.lagnaSignIndex + 6) % 12
        val h7Sign = SIGN_NAMES[h7Idx]
        val h7Lord = SIGN_LORDS[h7Idx]
        val h7Bindus = av.savHouseBindus[6]
        val venus = j.planets.firstOrNull { it.name == "Venus" }
        val dk = pro.charaKarakas.firstOrNull { it.code == "DK" }
        val sc = holistic.lifeScenarios.firstOrNull { it.id == "marriage" } ?: holistic.lifeScenarios.first()

        val disp = buildString {
            appendLine("$greet, $firstName. Here is your Love, Marriage & Partnership Reading (Score: ${sc.score}/100).")
            appendLine()
            appendLine("7th House, D9 Navamsa & Relationship Signals")
            appendLine("• 7th House (Kalatra): $h7Sign — $h7Bindus SAV bindus (${AshtakavargaEngine.savStrengthLabel(h7Bindus)}), ruled by $h7Lord")
            venus?.let { appendLine("• Venus (Love Karaka): ${it.signName} H${it.house} (${it.dignity}) → D9 Navamsa: ${it.navamsaSignName}") }
            dk?.let { appendLine("• Darakaraka (Jaimini Spouse Significator): ${it.planet} in ${it.signName} (${it.navamsaSign} D9)") }
            appendLine("• Upapada Lagna (Marriage Manifestation): ${pro.upapadaLagnaSign}")
            appendLine("• Kuja / Manglik Check: ${pro.kujaDoshaStatus}")
            appendLine("• Nadi Group (Matching): ${nadi.birthNadiGroup} (${nadi.birthAyurvedicDosha}) — check partner match in Explore → Nadi Studio")
            appendLine()
            appendLine("Past — Relationship Patterns")
            appendLine("• Earlier emotional chapters under ${j.moonSign} Moon (${j.janmaNakshatra}) taught you what genuine safety and loyalty feel like.")
            appendLine()
            appendLine("Present — Partnership Climate")
            appendLine("• ${sc.kidLine} ${sc.whatWillHappen}")
            appendLine()
            appendLine("Future — Harmony & Commitment Windows")
            pro.futureChapters.take(3).forEach { f -> appendLine("• ${f.label} (${f.dateRange}): ${f.theme}") }
            appendLine()
            appendLine("Relationship Remedies & Lal Kitab Upāya")
            appendLine("• Mantra: ${sc.remedy.mantraSanskrit} (${sc.remedy.bestDayAndCount})")
            val venLk = lal.planetEntries.firstOrNull { it.planet == "Venus" }
            appendLine("• Lal Kitab (Venus): ${venLk?.totkaUpay ?: lal.topThreeUpays.firstOrNull().orEmpty()}")
            appendLine("• Daily Kind Habit: ${sc.remedy.dailyKindHabit}")
            topCitation?.let {
                appendLine()
                append("Classical Anchor (${it.sourceTitle}): ${it.snippet}")
            }
        }

        val spoken = buildString {
            append("$greet, $firstName. Looking warmly at love and marriage. ")
            append("Your seventh house of partnership is $h7Sign, ruled by $h7Lord, with $h7Bindus Ashtakavarga bindus. ")
            venus?.let { append("Venus sits in ${it.signName} in house ${it.house}, moving to ${it.navamsaSignName} in Navamsa. ") }
            dk?.let { append("Your Jaimini spouse indicator, Darakaraka, is ${it.planet} in ${it.signName}. ") }
            append("Upapada Lagna falls in ${pro.upapadaLagnaSign}, and your Manglik status reads: ${pro.kujaDoshaStatus.substringBefore('.').trim()}. ")
            append("Your Nadi group for matching is ${nadi.birthNadiGroup}. ")
            append("${sc.remedy.dailyKindHabit}")
        }
        return Triple("acharya.marriage", disp, spoken)
    }

    // ─── 5. Wealth & Prosperity ───
    private fun buildWealthReply(
        firstName: String,
        greet: String,
        j: JyotishReport,
        av: com.nitinjugal.sutraveda.model.AshtakavargaReport,
        pro: ParasharaProEngine.ParasharaProReport,
        lal: LalKitabEngine.LalKitabReport,
        holistic: HolisticAstrologyEngine.HolisticSnapshot,
        topCitation: RagCitation?
    ): Triple<String, String, String> {
        val h2Bindus = av.savHouseBindus[1]
        val h11Bindus = av.savHouseBindus[10]
        val h5Bindus = av.savHouseBindus[4]
        val h9Bindus = av.savHouseBindus[8]
        val jup = j.planets.firstOrNull { it.name == "Jupiter" }
        val sc = holistic.lifeScenarios.firstOrNull { it.id == "wealth" } ?: holistic.lifeScenarios.first()

        val disp = buildString {
            appendLine("$greet, $firstName. Here is your Wealth & Financial Flow Reading (Score: ${sc.score}/100).")
            appendLine()
            appendLine("Dhana (Savings) & Labha (Income) Houses")
            appendLine("• 2nd House (Savings & Family Assets): $h2Bindus bindus (${AshtakavargaEngine.savStrengthLabel(h2Bindus)})")
            appendLine("• 11th House (Income & Gains): $h11Bindus bindus (${AshtakavargaEngine.savStrengthLabel(h11Bindus)})")
            appendLine("• Fortune Trikona: 5th House ($h5Bindus bindus) & 9th House ($h9Bindus bindus)")
            jup?.let { appendLine("• Jupiter (Wealth Karaka): ${it.signName} H${it.house} (${it.dignity}, D9: ${it.navamsaSignName})") }
            appendLine("• Arudha Lagna (Visible Prosperity): ${pro.arudhaLagnaSign}")
            appendLine()
            appendLine("Past — Money Lessons")
            appendLine("• Past phases shaped whether you build fastest through patient compounding or creative initiative.")
            appendLine()
            appendLine("Present — Financial Flow")
            appendLine("• ${sc.kidLine} ${sc.whatWillHappen}")
            appendLine()
            appendLine("Future — Income & Reserve Windows")
            pro.futureChapters.take(3).forEach { f -> appendLine("• ${f.label} (${f.dateRange}): ${f.theme}") }
            appendLine()
            appendLine("Prosperity Remedies & Lal Kitab Upāya")
            val jupLk = lal.planetEntries.firstOrNull { it.planet == "Jupiter" }
            appendLine("• Lal Kitab (Jupiter): ${jupLk?.totkaUpay ?: lal.topThreeUpays.firstOrNull().orEmpty()}")
            appendLine("• Vastu & Color: ${sc.remedy.vastuTip} • Colors: ${sc.remedy.luckyColors.joinToString(", ")}")
            topCitation?.let {
                appendLine()
                append("Classical Anchor (${it.sourceTitle}): ${it.snippet}")
            }
        }

        val spoken = "$greet, $firstName. Here is your wealth outlook. Your second house of savings carries $h2Bindus bindus, and your eleventh house of income carries $h11Bindus bindus. " +
            "Your Arudha Lagna of visible prosperity is ${pro.arudhaLagnaSign}. " +
            (jup?.let { "Jupiter sits in ${it.signName} in house ${it.house}. " } ?: "") +
            "${sc.kidLine} Practical reminder: ${sc.remedy.dailyKindHabit}"
        return Triple("acharya.wealth", disp, spoken)
    }

    // ─── 6. Health & Vitality ───
    private fun buildHealthReply(
        firstName: String,
        greet: String,
        j: JyotishReport,
        av: com.nitinjugal.sutraveda.model.AshtakavargaReport,
        pro: ParasharaProEngine.ParasharaProReport,
        lal: LalKitabEngine.LalKitabReport,
        nadi: NadiAstrologyEngine.NadiFullReport,
        holistic: HolisticAstrologyEngine.HolisticSnapshot,
        topCitation: RagCitation?
    ): Triple<String, String, String> {
        val h1Bindus = av.savHouseBindus[0]
        val h6Bindus = av.savHouseBindus[5]
        val h8Bindus = av.savHouseBindus[7]
        val lagnaLord = SIGN_LORDS[j.lagnaSignIndex]
        val sc = holistic.lifeScenarios.firstOrNull { it.id == "vitality" } ?: holistic.lifeScenarios.first()

        val disp = buildString {
            appendLine("$greet, $firstName. Here is your Ayurdaya & Vitality Reading (non-medical astrology perspective, Score: ${sc.score}/100).")
            appendLine()
            appendLine("Constitution & Energy Balance")
            appendLine("• 1st House (Physical Vitality): ${j.lagnaSignName} — $h1Bindus bindus (Lord: $lagnaLord)")
            appendLine("• 6th House (Daily Routine & Recovery): $h6Bindus bindus • 8th House (Deep Rest): $h8Bindus bindus")
            appendLine("• Ayurvedic Nadi Temperament: ${nadi.birthNadiGroup} — ${nadi.birthAyurvedicDosha}")
            appendLine()
            appendLine("Past — Stress & Recovery Pattern")
            appendLine("• Notice how sleep consistency and calm meal rhythms shift your energy faster than intense bursts.")
            appendLine()
            appendLine("Present — Daily Wellness Focus")
            appendLine("• ${sc.kidLine} ${sc.whatWillHappen}")
            appendLine()
            appendLine("Future — Pacing Ahead")
            pro.futureChapters.take(2).forEach { f -> appendLine("• ${f.label} (${f.dateRange}): keep restorative habits steady.") }
            appendLine()
            appendLine("Gentle Lal Kitab & Sattvic Habits")
            val moonLk = lal.planetEntries.firstOrNull { it.planet == "Moon" }
            appendLine("• Lal Kitab (Mind/Moon): ${moonLk?.totkaUpay ?: lal.topThreeUpays.firstOrNull().orEmpty()}")
            appendLine("• Daily Habit: ${sc.remedy.dailyKindHabit}")
            appendLine("Note: Astrology offers lifestyle reflection only — always consult a qualified doctor for medical concerns.")
            topCitation?.let {
                appendLine()
                append("Classical Anchor (${it.sourceTitle}): ${it.snippet}")
            }
        }

        val spoken = "$greet, $firstName. Looking at vitality from a traditional non-medical astrology perspective. Your rising sign ${j.lagnaSignName} carries $h1Bindus bindus, and your Ayurvedic Nadi temperament is ${nadi.birthAyurvedicDosha}. " +
            "${sc.kidLine} Keep gentle sleep, hydration, and regular breathing central, and always consult a doctor for medical advice."
        return Triple("acharya.health", disp, spoken)
    }

    // ─── 7. Study, Mind & Education ───
    private fun buildStudyReply(
        firstName: String,
        greet: String,
        j: JyotishReport,
        av: com.nitinjugal.sutraveda.model.AshtakavargaReport,
        pro: ParasharaProEngine.ParasharaProReport,
        lal: LalKitabEngine.LalKitabReport,
        holistic: HolisticAstrologyEngine.HolisticSnapshot,
        topCitation: RagCitation?
    ): Triple<String, String, String> {
        val h4Bindus = av.savHouseBindus[3]
        val h5Bindus = av.savHouseBindus[4]
        val merc = j.planets.firstOrNull { it.name == "Mercury" }
        val jup = j.planets.firstOrNull { it.name == "Jupiter" }
        val sc = holistic.lifeScenarios.firstOrNull { it.id == "study" } ?: holistic.lifeScenarios.first()

        val disp = buildString {
            appendLine("$greet, $firstName. Here is your Mind, Learning & Exam Focus Reading (Score: ${sc.score}/100).")
            appendLine()
            appendLine("Intellect & Focus Indicators")
            appendLine("• 4th House (Foundational Study): $h4Bindus bindus • 5th House (Sharp Intellect): $h5Bindus bindus")
            merc?.let { appendLine("• Mercury (Memory & Speed): ${it.signName} H${it.house} (${it.dignity}, ${it.nakshatra})") }
            jup?.let { appendLine("• Jupiter (Deep Wisdom): ${it.signName} H${it.house} (${it.dignity})") }
            appendLine()
            appendLine("Past — How You Learn Best")
            appendLine("• With a ${j.moonSign} Moon in ${j.janmaNakshatra}, structured notes and quiet reflection lock concepts into long-term memory.")
            appendLine()
            appendLine("Present — Study Rhythm")
            appendLine("• ${sc.kidLine} ${sc.whatWillHappen}")
            appendLine()
            appendLine("Future — Skill Mastery Windows")
            pro.futureChapters.take(2).forEach { f -> appendLine("• ${f.label} (${f.dateRange}): ${f.theme}") }
            appendLine()
            appendLine("Study Remedies & Lal Kitab Tip")
            appendLine("• Mantra: ${sc.remedy.mantraSanskrit} (${sc.remedy.bestDayAndCount})")
            val mercLk = lal.planetEntries.firstOrNull { it.planet == "Mercury" }
            appendLine("• Lal Kitab (Mercury): ${mercLk?.totkaUpay ?: lal.topThreeUpays.firstOrNull().orEmpty()}")
            appendLine("• Study Direction & Colors: ${sc.remedy.vastuTip} • ${sc.remedy.luckyColors.joinToString(", ")}")
            topCitation?.let {
                appendLine()
                append("Classical Anchor (${it.sourceTitle}): ${it.snippet}")
            }
        }

        val spoken = "$greet, $firstName. Here is your study and focus guide. Your fourth house of foundational learning holds $h4Bindus bindus and your fifth house of intellect holds $h5Bindus bindus. " +
            (merc?.let { "Mercury sits in ${it.signName} in house ${it.house}. " } ?: "") +
            "${sc.kidLine} Practice calm daily revision: ${sc.remedy.dailyKindHabit}"
        return Triple("acharya.study", disp, spoken)
    }

    // ─── 8. Lal Kitab Deep-Dive (Rin, Soya, Masnuyi, Varshphal, Totkas) ───
    private fun buildLalKitabReply(
        firstName: String,
        greet: String,
        j: JyotishReport,
        pro: ParasharaProEngine.ParasharaProReport,
        lal: LalKitabEngine.LalKitabReport,
        topCitation: RagCitation?
    ): Triple<String, String, String> {
        val disp = buildString {
            appendLine("$greet, $firstName. Here is your dedicated Lal Kitab Reading (Age ${lal.currentAgeYears} • ${lal.tevaType}).")
            appendLine()
            appendLine("Past — Karmic Debts (Rin) in Your Birth Teva")
            lal.debtsRin.forEach { r -> appendLine("• ${r.name} (${r.trigger}): ${r.meaning} Remedy: ${r.upay}") }
            appendLine()
            appendLine("Present — Sleeping Houses, Masnuyi & Age ${lal.currentAgeYears} Varshphal")
            appendLine("• Sleeping Houses (Soya): ${if (lal.sleepingHouses.isEmpty()) "None — well-awakened chart!" else lal.sleepingHouses.joinToString(", ") { "H$it" }}")
            lal.masnuyiNotes.forEach { appendLine("• Masnuyi Combination: $it") }
            lal.planetEntries.forEach { e ->
                appendLine("• ${e.planet}: Natal H${e.natalHouse} (Pakka H${e.pakkaGhar}) → Age ${lal.currentAgeYears} Varshphal H${e.varshphalHouse} [${e.status}]")
            }
            appendLine()
            appendLine("Future — Practical Transition Focus")
            pro.futureChapters.take(2).forEach { f -> appendLine("• ${f.label} (${f.dateRange}): watch Lal Kitab shifts calmly.") }
            appendLine()
            appendLine("Lal Kitab Top 3 Household Totkas (Easy & Kind)")
            lal.topThreeUpays.forEach { appendLine("• $it") }
            topCitation?.let {
                appendLine()
                append("Classical Anchor (${it.sourceTitle}): ${it.snippet}")
            }
        }

        val spoken = "$greet, $firstName. Here is your Lal Kitab reading for age ${lal.currentAgeYears}. " +
            "Your chart type is ${lal.tevaType}. " +
            (lal.debtsRin.firstOrNull()?.let { "Primary karmic note: ${it.name}. ${it.upay} " } ?: "") +
            "Here are your top easy Lal Kitab remedies: ${lal.topThreeUpays.joinToString(". ")} " +
            "Current dasha is ${j.currentMahadasha} and ${j.currentAntardasha}, so gentle consistency brings peace."
        return Triple("acharya.lalkitab", disp, spoken)
    }

    // ─── 9. Remedies / Gemstone / Mantra / Vastu / Lucky Color ───
    private fun buildRemedyReply(
        firstName: String,
        greet: String,
        q: String,
        j: JyotishReport,
        av: com.nitinjugal.sutraveda.model.AshtakavargaReport,
        pro: ParasharaProEngine.ParasharaProReport,
        lal: LalKitabEngine.LalKitabReport,
        holistic: HolisticAstrologyEngine.HolisticSnapshot,
        topCitation: RagCitation?
    ): Triple<String, String, String> {
        val weakest = pro.shadbala.lastOrNull()
        val weakestHouse = av.weakestHouse
        val sc = holistic.lifeScenarios.firstOrNull { it.rulerPlanet == (weakest?.planet ?: j.currentMahadasha) }
            ?: holistic.lifeScenarios.first()
        val asksGem = q.contains("gem") || q.contains("stone") || q.contains("ring") || q.contains("ratna")
        val asksVastu = q.contains("vastu") || q.contains("direction") || q.contains("room") || q.contains("home")
        val asksColor = q.contains("color") || q.contains("colour") || q.contains("wear")

        val focusTitle = when {
            asksGem -> "Gemstone & Safe Upa-Ratna Guidance"
            asksVastu -> "Vastu & Home Direction Guidance"
            asksColor -> "Lucky Colors & Daily Styling Guidance"
            else -> "Personalized Remedies & Upāyas"
        }

        val disp = buildString {
            appendLine("$greet, $firstName. Here is your $focusTitle.")
            appendLine()
            appendLine("Why These Remedies Fit Your Chart")
            weakest?.let { appendLine("• Planet Needing Gentle Support: ${it.planet} (${String.format(Locale.US, "%.2f", it.rupas)} Rupas, Rank #${it.rank}/7)") }
            appendLine("• Sensitive House (Lowest SAV): House $weakestHouse (${av.savHouseBindus[weakestHouse - 1]} bindus) • Active Dasha: ${j.currentMahadasha}–${j.currentAntardasha}")
            appendLine()
            if (asksGem || (!asksVastu && !asksColor)) {
                appendLine("Gemstone & Safe Substitute")
                appendLine("• Primary Stone: ${sc.remedy.primaryGemstone} (Budget/Safe Upa-ratna: ${sc.remedy.budgetSubstitute})")
                appendLine("• Safety Tip: ${sc.remedy.gemWearingTip}")
            }
            if (asksVastu || (!asksGem && !asksColor)) {
                appendLine("Vastu & Direction")
                appendLine("• Power Direction: ${holistic.powerDirection} • ${sc.remedy.vastuTip}")
            }
            if (asksColor || (!asksGem && !asksVastu)) {
                appendLine("Helpful Colors")
                appendLine("• Daily Supportive Colors: ${sc.remedy.luckyColors.joinToString(", ")}")
            }
            appendLine()
            appendLine("Mantra & Lal Kitab Household Totkas")
            appendLine("• Mantra: ${sc.remedy.mantraSanskrit} (${sc.remedy.mantraPronunciation} — ${sc.remedy.bestDayAndCount})")
            lal.topThreeUpays.forEach { appendLine("• Lal Kitab: $it") }
            topCitation?.let {
                appendLine()
                append("Classical Anchor (${it.sourceTitle}): ${it.snippet}")
            }
        }

        val spoken = "$greet, $firstName. Here is your $focusTitle. " +
            (weakest?.let { "Your planet needing gentle support is ${it.planet}, currently ranked number ${it.rank} in Shadbala. " } ?: "") +
            "Your supportive colors are ${sc.remedy.luckyColors.joinToString(", ")}, and your power direction is ${holistic.powerDirection}. " +
            "Safe gemstone note: ${sc.remedy.primaryGemstone}, or budget alternative ${sc.remedy.budgetSubstitute}. " +
            (lal.topThreeUpays.firstOrNull()?.let { "Lal Kitab tip: $it" } ?: "")
        return Triple("acharya.remedy", disp, spoken)
    }

    // ─── 10. Full Balanced Past • Present • Future Overview (NOT hardcoded to Career!) ───
    private fun buildOverviewReply(
        firstName: String,
        greet: String,
        j: JyotishReport,
        n: com.nitinjugal.sutraveda.model.NumerologyReport,
        summary: PipelineRunSummary,
        av: com.nitinjugal.sutraveda.model.AshtakavargaReport,
        pro: ParasharaProEngine.ParasharaProReport,
        lal: LalKitabEngine.LalKitabReport,
        nadi: NadiAstrologyEngine.NadiFullReport,
        holistic: HolisticAstrologyEngine.HolisticSnapshot,
        topCitation: RagCitation?,
        baseToolName: String
    ): Triple<String, String, String> {
        val ak = pro.charaKarakas.firstOrNull { it.code == "AK" }
        val strongest = pro.shadbala.firstOrNull()
        val topRin = lal.debtsRin.firstOrNull()
        val activeMaha = j.dashas.firstOrNull { it.isCurrent }
        val activeAntar = activeMaha?.antardashas?.firstOrNull { it.isCurrent }
        val antarRem = activeAntar?.let { DashaLifeEventsEngine.progressInfo(it.startYear, it.endYear, j.currentDecimalYear) }
        val topYogini = j.yoginiDashas.firstOrNull { it.isCurrent }

        val disp = buildString {
            appendLine("$greet, $firstName. Here is your Complete 4-Science Past, Present & Future Reading (${j.lagnaSignName} Lagna • ${j.moonSign} Moon in ${j.janmaNakshatra} P${j.janmaPada}).")
            appendLine()
            appendLine("Past — What Shaped You (Bhūta)")
            if (pro.pastChapters.isNotEmpty()) {
                appendLine("• Previous chapters: ${pro.pastChapters.take(3).joinToString("; ") { "${it.label} (${it.dateRange})" }}")
            }
            ak?.let { appendLine("• Soul Planet (Atmakaraka): ${it.planet} in ${it.signName} → ${pro.karakamsaSign} Karakamsa") }
            topRin?.let { appendLine("• Lal Kitab Root Note: ${it.name} — ${it.meaning}") }
            appendLine()
            appendLine("Present — Where You Stand Right Now (Vartamāna)")
            appendLine("• Active Clock: ${j.currentMahadasha}–${j.currentAntardasha}${if (antarRem != null) " (${antarRem.second})" else ""}${topYogini?.let { " • Yogini: ${it.yoginiName}" }.orEmpty()}")
            strongest?.let { appendLine("• Strongest Planet (Shadbala): ${it.planet} at ${String.format(Locale.US, "%.2f", it.rupas)} Rupas (${it.verdict}) • Peak SAV House: H${av.strongestHouse} (${av.savHouseBindus[av.strongestHouse - 1]} bindus / ${av.grandTotal})") }
            appendLine("• Cross-Science Snapshot: Anka M${n.moolank}/B${n.bhagyank} (PY ${n.personalYear}) • Palm: ${summary.palmistry.handElement} (${summary.palmistry.dominantMount}) • Face: ${summary.faceReading.faceArchetype} • Nadi D150: ${nadi.lagnaAmsha.amshaName} (#${nadi.lagnaAmsha.amshaNumber}/150)")
            appendLine("• Dosha Check: Sade Sati — ${pro.sadeSatiStatus} • Kuja — ${pro.kujaDoshaStatus}")
            appendLine()
            appendLine("Future — Upcoming Windows (Bhaviṣya)")
            pro.futureChapters.take(3).forEach { f -> appendLine("• ${f.label} (${f.dateRange}): ${f.theme}") }
            appendLine()
            appendLine("Balanced Lal Kitab & Daily Upāyas")
            lal.topThreeUpays.take(2).forEach { appendLine("• Lal Kitab: $it") }
            appendLine("• Power Direction: ${holistic.powerDirection}")
            appendLine()
            append("Tip: Ask a focused question anytime — e.g. \"Tell me about my Saturn\", \"How will 2027 be?\", \"Should I start a business?\", \"Palm reading\", or \"Family harmony\".")
            topCitation?.let {
                appendLine()
                append("Classical Anchor (${it.sourceTitle}): ${it.snippet}")
            }
        }

        val spoken = "$greet, $firstName. Here is your complete four-science snapshot. " +
            "You have ${j.lagnaSignName} rising and a ${j.moonSign} Moon in ${j.janmaNakshatra}. " +
            "You are in ${j.currentMahadasha} Mahadasha and ${j.currentAntardasha} Antardasha. " +
            (strongest?.let { "Your strongest planet is ${it.planet} at ${String.format(Locale.US, "%.1f", it.rupas)} Rupas. " } ?: "") +
            "Your numerology gives Moolank ${n.moolank} and Bhagyank ${n.bhagyank}. " +
            "Your palm shows a ${summary.palmistry.handElement} hand and your face style is ${summary.faceReading.faceArchetype}. " +
            (pro.futureChapters.firstOrNull()?.let { "Next upcoming shift: ${it.label}. " } ?: "") +
            "Try asking about a specific planet, a future year, marriage, business, or your palm for a focused answer."
        return Triple(baseToolName, disp, spoken)
    }

    private data class FocusTopic(val key: String)

    private fun detectFocusTopic(q: String, namedPlanet: String?, targetYear: Int?): FocusTopic = when {
        q.contains("lal kitab") || q.contains("lalkitab") || q.contains("totka") || q.contains("rin") || q.contains("varshphal") ->
            FocusTopic("lalkitab")
        targetYear != null && !q.contains("born") ->
            FocusTopic("year")
        namedPlanet != null && !q.contains("career") && !q.contains("marriage") && !q.contains("wealth") ->
            FocusTopic("planet")
        q.contains("career") || q.contains("job") || q.contains("work") || q.contains("business") ||
            q.contains("startup") || q.contains("promotion") || q.contains("salary") || q.contains("interview") ->
            FocusTopic("career")
        q.contains("marriage") || q.contains("marry") || q.contains("married") || q.contains("wedding") ||
            q.contains("love") || q.contains("spouse") || q.contains("wife") ||
            q.contains("husband") || q.contains("relationship") || q.contains("partner") ->
            FocusTopic("marriage")
        q.contains("wealth") || q.contains("money") || q.contains("finance") || q.contains("saving") || q.contains("income") || q.contains("rich") ->
            FocusTopic("wealth")
        q.contains("health") || q.contains("vital") || q.contains("wellness") || q.contains("stress") || q.contains("energy") ->
            FocusTopic("health")
        q.contains("study") || q.contains("exam") || q.contains("mind") || q.contains("focus") || q.contains("education") ->
            FocusTopic("study")
        q.contains("gem") || q.contains("stone") || q.contains("ring") || q.contains("ratna") ||
            q.contains("mantra") || q.contains("vastu") || q.contains("color") || q.contains("colour") ||
            q.contains("remedy") || q.contains("remedies") || q.contains("upay") ->
            FocusTopic("remedy")
        else ->
            FocusTopic("overview")
    }

    private fun detectNamedPlanet(q: String): String? =
        PLANETS.firstOrNull { p -> Regex("\\b${p.lowercase(Locale.US)}\\b").containsMatchIn(q) }

    private fun extractTargetYear(q: String): Int? =
        YEAR_REGEX.find(q)?.groupValues?.get(1)?.toIntOrNull()

    private fun reduceTo1to9(value: Int): Int {
        var v = abs(value)
        while (v > 9) {
            v = v.toString().sumOf { it - '0' }
        }
        return if (v == 0) 9 else v
    }

    private fun personalYearTheme(py: Int): String = when (py) {
        1 -> "fresh beginnings, leadership, and bold new starts."
        2 -> "patience, partnerships, emotional sensitivity, and diplomacy."
        3 -> "creativity, communication, joy, and expanding your voice."
        4 -> "building solid foundations, discipline, systems, and steady work."
        5 -> "movement, change, travel, new skills, and adaptability."
        6 -> "family harmony, home comforts, responsibility, and love."
        7 -> "deep reflection, study, research, intuition, and inner clarity."
        8 -> "career authority, financial harvest, management, and accountability."
        else -> "completion, letting go of clutter, generosity, and spiritual renewal."
    }
}
