package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import com.nitinjugal.sutraveda.model.RagCitation
import kotlin.math.abs

/**
 * Rich, profile-grounded, transparent, and talkative offline Oracle synthesizer.
 * Explains WHAT the reading says, WHERE the data came from (exact profile + engine module),
 * HOW every number was calculated, and generates warm, natural, human-paced spoken scripts
 * for offline Android Text-to-Speech.
 */
object OracleConversationalEngine {

    data class OracleSynthesis(
        val toolName: String,
        val displayText: String,
        val spokenText: String
    )

    fun detectTool(q: String, scopedDomain: String?): String = when {
        // Explicit technical audit / calculation proof / sensitivity checks
        q.contains("sensitiv") || q.contains("rectif") || q.contains("margin") || q.contains("exact time") ||
            q.contains("minute") || q.contains("vedastro") || q.contains("tropical") ||
            q.contains("librejyotish") || q.contains("ournakshatra") || q.contains("convention") ->
            "libre_jyotish.check_birth_time_sensitivity"
        q.contains("how did you calculate") || q.contains("how do you know") || q.contains("where did this") ||
            q.contains("proof") || q.contains("calculate") || q.contains("audit") ||
            q.contains("who am i") || q.contains("verify") ->
            "sutraveda.calculation_audit_trail"
        // Specialized Jyotisha calculators
        q.contains("saturn transit") || q.contains("sade sati") || q.contains("transit") || q.contains("gochar") ->
            "libre_jyotish.check_gochar_transits"
        q.contains("ashtakavarga") || q.contains("bindu") || Regex("\\b(sav|bav)\\b").containsMatchIn(q) ->
            "openjyotish.get_ashtakavarga_337"
        Regex("\\b(d9|navamsa|varga|divisional)\\b").containsMatchIn(q) ->
            "openjyotish.inspect_shodashvarga"
        // Life topics BEFORE generic "when" / "how" / "lucky"
        q.contains("career") || q.contains("job") || q.contains("work") || q.contains("business") ||
            q.contains("startup") || q.contains("promotion") || q.contains("salary") || q.contains("interview") ->
            "sutraveda.career_synthesis"
        q.contains("love") || q.contains("marriage") || q.contains("marry") || q.contains("married") ||
            q.contains("wedding") || q.contains("spouse") ||
            q.contains("wife") || q.contains("husband") || q.contains("partner") || q.contains("relationship") ->
            "sutraveda.relationship_synthesis"
        q.contains("wealth") || q.contains("money") || q.contains("finance") || q.contains("income") ||
            q.contains("saving") || q.contains("rich") ->
            "sutraveda.wealth_synthesis"
        q.contains("health") || q.contains("vitality") || q.contains("stress") || q.contains("energy") ->
            "sutraveda.health_guidance"
        q.contains("remedy") || q.contains("remedies") || q.contains("lucky color") || q.contains("lucky colour") ||
            q.contains("gemstone") || q.contains("vastu") || q.contains("mantra") || q.contains("improve") ->
            "sutraveda.holistic_remedies"
        // Other 3 sciences (with word boundaries so "handle"/"surface"/"third house" never misfire)
        Regex("\\b(palm|palms|palmistry|hand|hands|heart line|fate line|life line|head line)\\b").containsMatchIn(q) ||
            q.contains("mount") ->
            "hasta_samudrika.analyze_mounts"
        Regex("\\b(face|faces|facial|forehead|symmetry|jaw|facial thirds)\\b").containsMatchIn(q) ->
            "mukh_samudrika.facial_thirds"
        q.contains("numerology") || q.contains("loshu") || q.contains("lo shu") || q.contains("moolank") ||
            q.contains("bhagyank") || q.contains("chaldean") || q.contains("lucky number") ||
            Regex("\\b(numbers?|my name|name vibration)\\b").containsMatchIn(q) ->
            "ank_jyotish.loshu_remedies"
        q.contains("dasha") || q.contains("period") || q.contains("timing") || q.contains("antar") || q.contains("when") ->
            "openjyotish.get_active_dasha"
        q.contains("yoga") || q.contains("panchang") || q.contains("nakshatra") || q.contains("tithi") ->
            "openjyotish.get_yogas_panchang"
        scopedDomain == "jyotish" -> "openjyotish.get_active_dasha"
        scopedDomain == "palmistry" -> "hasta_samudrika.analyze_mounts"
        scopedDomain == "face_reading" -> "mukh_samudrika.facial_thirds"
        scopedDomain == "numerology" -> "ank_jyotish.loshu_remedies"
        else -> "sutraveda.cross_domain_rag_router"
    }

    fun synthesize(
        question: String,
        profile: BirthProfile?,
        summary: PipelineRunSummary,
        citations: List<RagCitation>,
        scopedDomain: String?
    ): OracleSynthesis {
        val q = question.lowercase().trim()
        val tool = detectTool(q, scopedDomain)
        val j = summary.jyotish
        val n = summary.numerology
        val p = summary.palmistry
        val f = summary.faceReading
        val av = j.ashtakavargaReport ?: AshtakavargaEngine.compute(j.planets, j.lagnaSignIndex)

        val userName = profile?.fullName?.takeIf { it.isNotBlank() } ?: "there"
        val firstName = userName.substringBefore(' ')
        val profileSourceLine = if (profile != null) {
            "Profile: ${profile.fullName} • ${profile.formattedDate()} at ${profile.formattedTime()} (UTC${profile.formattedTz()}) • ${profile.cityName} (${String.format(java.util.Locale.US, "%.2f", profile.latitude)}°, ${String.format(java.util.Locale.US, "%.2f", profile.longitude)}°)"
        } else {
            "Profile: Active local chart • ${j.lagnaSignName} Lagna (edit anytime in Profile tab)"
        }

        // Exact fractional remaining time in active Vimshottari Mahadasha & Antardasha
        val nowDec = j.currentDecimalYear
        val activeMaha = j.dashas.firstOrNull { it.isCurrent } ?: j.dashas.firstOrNull()
        val activeAntar = activeMaha?.antardashas?.firstOrNull { it.isCurrent }
        val mahaRemLabel = activeMaha?.let {
            DashaLifeEventsEngine.progressInfo(it.startYear, it.endYear, nowDec).second
        } ?: "active"
        val antarRemLabel = activeAntar?.let {
            DashaLifeEventsEngine.progressInfo(it.startYear, it.endYear, nowDec).second
        } ?: "active"

        val moonPlanet = j.planets.firstOrNull { it.name == "Moon" }
        val sunPlanet = j.planets.firstOrNull { it.name == "Sun" }
        val saturnTransit = j.transits.firstOrNull { it.planet == "Saturn" }
        val jupiterTransit = j.transits.firstOrNull { it.planet == "Jupiter" }
        val topCitation = citations.firstOrNull()

        val (displayText, spokenText) = when {
            // 1. Calculation proof / Profile verification ("how/why/where")
            tool == "sutraveda.calculation_audit_trail" -> {
                val dobProof = profile?.let {
                    "Day ${it.day} → Moolank ${n.moolank}; ${it.formattedDate()} digits summed → Bhagyank ${n.bhagyank}"
                } ?: "Moolank ${n.moolank}, Bhagyank ${n.bhagyank}"
                val disp = buildString {
                    appendLine("Calculation Proof & Data Sources for $userName")
                    appendLine()
                    appendLine("Hi $firstName — here is exactly where every detail comes from, calculated 100% offline on your device:")
                    appendLine()
                    appendLine("1. Birth Data Used (Source)")
                    appendLine("• $profileSourceLine")
                    appendLine("• Lahiri Ayanamsa: ${String.format(java.util.Locale.US, "%.4f", j.ayanamsaDeg)}° (Chitrapaksha sidereal correction)")
                    appendLine()
                    appendLine("2. Vedic Jyotish (VedicAstrologyEngine)")
                    appendLine("• Lagna: ${j.lagnaSignName} at ${String.format(java.util.Locale.US, "%.2f", j.lagnaDegree)}° (${j.lagnaNakshatra} P${j.lagnaPada})")
                    moonPlanet?.let { appendLine("• Moon: ${it.signName} ${String.format(java.util.Locale.US, "%.2f", it.degreeInSign)}°, ${it.nakshatra} P${it.pada} → starts Vimshottari at birth") }
                    appendLine("• Active Vimshottari: ${j.currentMahadasha}–${j.currentAntardasha} ($antarRemLabel)")
                    appendLine("• Sarvashtakavarga: Exact Parashari total = ${av.grandTotal} bindus (Peak H${av.strongestHouse}: ${av.savHouseBindus[av.strongestHouse - 1]} pts)")
                    appendLine()
                    appendLine("3. Anka / Numerology (NumerologyEngine)")
                    appendLine("• $dobProof")
                    appendLine("• Chaldean Name Total: ${n.chaldeanTotal} → Root ${n.chaldeanSingle} (from letters of \"$userName\")")
                    appendLine("• Personal Year: ${n.personalYear}")
                    appendLine()
                    appendLine("4. Palmistry & Face Reading (PalmAndFaceVisionEngine)")
                    appendLine("• Palm: ${if (p.hasImage) "Measured from your photo" else "Using manual ratio sliders"} — ${p.handElement} hand, width ${String.format(java.util.Locale.US, "%.2f", p.palmWidthRatio)}, finger ${String.format(java.util.Locale.US, "%.2f", p.fingerLengthRatio)}, dominant ${p.dominantMount} mount")
                    appendLine("• Face: ${if (f.hasImage) "Measured from your photo" else "Using manual thirds sliders"} — ${f.faceArchetype}, thirds ${(f.upperThirdRatio * 100).toInt()}/${(f.middleThirdRatio * 100).toInt()}/${(f.lowerThirdRatio * 100).toInt()}%, symmetry ${String.format(java.util.Locale.US, "%.1f", f.symmetryScore)}%")
                    appendLine()
                    append("Note: Everything runs locally in ${summary.totalParallelMs} ms with zero cloud servers. If your palm or face uses sliders instead of a photo, upload a clear well-lit photo in Charts Studio for real image analysis.")
                }.trim()
                val spoke = "Hi $firstName. Every detail in your reading comes directly from your saved profile" +
                    (if (profile != null) ", born on ${profile.formattedDate()} at ${profile.formattedTime()} in ${profile.cityName}" else "") +
                    ". Using Lahiri Ayanamsa of ${String.format(java.util.Locale.US, "%.2f", j.ayanamsaDeg)} degrees, your rising sign is ${j.lagnaSignName}, and your Moon is in ${j.moonSign}, ${j.janmaNakshatra} Nakshatra. " +
                    "That Moon placement places you in ${j.currentMahadasha} Mahadasha and ${j.currentAntardasha} Antardasha right now. " +
                    "Your numerology gives Moolank ${n.moolank} and Bhagyank ${n.bhagyank}, with your Chaldean name totaling ${n.chaldeanTotal}. " +
                    "Your palm is currently analyzed as ${if (p.hasImage) "an uploaded photo" else "manual sliders"}, and your face is analyzed as ${if (f.hasImage) "an uploaded photo" else "manual sliders"}. Everything runs right here on your phone, completely offline."
                disp to spoke
            }

            // 1b. Birth-Time Sensitivity & Facts vs Interpretation
            tool == "libre_jyotish.check_birth_time_sensitivity" -> {
                val pUsed = profile ?: BirthProfile(1L, userName, 1994, 8, 15, 6, 45, 5.5, 28.6139, 77.2090, "New Delhi")
                val sens = BirthTimeSensitivityEngine.analyze(pUsed, j)
                val disp = buildString {
                    appendLine("Birth-Time Sensitivity & Grounding Check for $firstName")
                    appendLine(profileSourceLine)
                    appendLine("Conventions: ${sens.ayanamsha} • ${sens.chartSystem}")
                    appendLine()
                    appendLine("1. Astronomical Facts (Verified JSON)")
                    appendLine("• Lagna: ${j.lagnaSignName} ${String.format(java.util.Locale.US, "%.2f", j.lagnaDegree)}° • Moon: ${j.moonSign} (${j.janmaNakshatra} P${j.janmaPada})")
                    appendLine("• Sarvashtakavarga Total: ${av.grandTotal} bindus • Overall Stability: ${sens.overallRating}")
                    appendLine()
                    appendLine("2. Minute-Shift Sensitivity Margins (earlier / later)")
                    sens.metrics.forEach { m ->
                        val e = m.earlierShiftMin?.let { "-${it}m" } ?: ">60m"
                        val l = m.laterShiftMin?.let { "+${it}m" } ?: ">60m"
                        appendLine("• ${m.code} (${m.currentValue}): $e / $l — ${m.status}")
                    }
                    appendLine()
                    appendLine("3. Interpretive Framing & Data Caveat")
                    appendLine("• ${sens.summaryAdvice}")
                    append("• Astronomical degrees and bindu totals are deterministic math; yoga/dasha meanings are classical BPHS commentary. Real-world birth-event datasets contain time-rounding and survivorship bias, so treat correlations as exploratory research.")
                }.trim()
                val d1 = sens.metrics.first { it.code == "D1" }
                val d9 = sens.metrics.first { it.code == "D9" }
                val spoke = "Here is your birth-time sensitivity check, $firstName. Using Lahiri sidereal whole-sign conventions, your chart stability rating is ${sens.overallRating}. " +
                    "Your D1 ascendant in ${j.lagnaSignName} stays steady for about ${d1.minMarginMin ?: 60} minutes, while your D9 Navamsa ascendant stays steady for about ${d9.minMarginMin ?: 60} minutes. " +
                    sens.summaryAdvice +
                    " Remember, planetary positions and bindu totals are exact astronomical math, while meanings are classical interpretive guidance."
                disp to spoke
            }

            // 2. Saturn / Gochar Transits
            tool == "libre_jyotish.check_gochar_transits" -> {
                val st = saturnTransit
                val jt = jupiterTransit
                val sadeText = if (st?.isSadeSatiActive == true) "Sade Sati IS currently active" else "Sade Sati is NOT active right now"
                val disp = buildString {
                    appendLine("Live Gochar Transits for $firstName")
                    appendLine(profileSourceLine)
                    appendLine()
                    if (st != null) {
                        appendLine("• Saturn: transiting ${st.transitSign} — House ${st.houseFromMoon} from your ${j.moonSign} Moon. $sadeText.")
                        appendLine("  Why: ${st.summary}")
                    }
                    if (jt != null) {
                        appendLine("• Jupiter: transiting ${jt.transitSign} — House ${jt.houseFromMoon} from your ${j.moonSign} Moon.")
                        appendLine("  Why: ${jt.summary}")
                    }
                    j.transits.filter { it.planet != "Saturn" && it.planet != "Jupiter" }.forEach { t ->
                        appendLine("• ${t.planet}: in ${t.transitSign} (House ${t.houseFromMoon} from Moon) — ${t.summary}")
                    }
                    appendLine()
                    appendLine("How this blends with your chart:")
                    val savInSaturnH = st?.let { av.savSignBindus.getOrNull(signNameToIdx(it.transitSign)) }
                    if (savInSaturnH != null) {
                        appendLine("• Your natal Sarvashtakavarga gives ${st.transitSign} $savInSaturnH bindus (${AshtakavargaEngine.savStrengthLabel(savInSaturnH)} cushion for Saturn's transit).")
                    }
                    append("• Currently running ${j.currentMahadasha}–${j.currentAntardasha} Dasha alongside Personal Year ${n.personalYear}. Ask me 'What should I focus on in my career?' next!")
                }.trim()
                val spoke = "Hi $firstName. Checking today's live planetary transits against your ${j.moonSign} Moon. " +
                    (if (st != null) "Saturn is currently moving through ${st.transitSign}, which is house ${st.houseFromMoon} from your Moon. $sadeText. ${st.summary} " else "") +
                    (if (jt != null) "Meanwhile, Jupiter is in ${jt.transitSign}, house ${jt.houseFromMoon} from your Moon, bringing steady perspective. " else "") +
                    "Together with your active ${j.currentMahadasha} and ${j.currentAntardasha} period, steady consistency will serve you well right now."
                disp to spoke
            }

            // 3. Dasha & Timing (exact fractional dates!)
            tool == "openjyotish.get_active_dasha" -> {
                val nextShift = DashaLifeEventsEngine.upcomingShifts(j.dashas, j.yoginiDashas, nowDec, limit = 3)
                val disp = buildString {
                    appendLine("Active Dasha Timing for $firstName")
                    appendLine(profileSourceLine)
                    appendLine()
                    appendLine("Vimshottari Cycle (calculated from ${j.moonSign} Moon in ${j.janmaNakshatra} P${j.janmaPada}):")
                    appendLine("• Mahadasha: ${j.currentMahadasha} (${activeMaha?.startDateStr.orEmpty()} – ${activeMaha?.endDateStr.orEmpty()}) • $mahaRemLabel")
                    appendLine("• Antardasha: ${j.currentAntardasha} (${activeAntar?.startDateStr.orEmpty()} – ${activeAntar?.endDateStr.orEmpty()}) • $antarRemLabel")
                    if (j.currentPratyantardasha.isNotBlank()) {
                        appendLine("• Pratyantardasha: ${j.currentPratyantardasha}")
                    }
                    appendLine("• Yogini Sync: ${j.currentYoginiMahadasha}–${j.currentYoginiAntardasha} • Personal Year ${n.personalYear}")
                    if (activeAntar != null) {
                        appendLine()
                        appendLine("What this period means:")
                        appendLine(activeAntar.prediction)
                    }
                    if (nextShift.isNotEmpty()) {
                        appendLine()
                        appendLine("Next Upcoming Transitions:")
                        nextShift.forEach { s ->
                            appendLine("• ${s.dateStr}: ${s.system} ${s.periodLabel} (${s.hint})")
                        }
                    }
                    topCitation?.let {
                        appendLine()
                        append("Shastra Proof (${it.sourceTitle}): ${it.snippet}")
                    }
                }.trim()
                val spoke = "Hi $firstName. Right now you are living through ${j.currentMahadasha} Mahadasha and ${j.currentAntardasha} Antardasha. " +
                    "We calculated this directly from your natal Moon in ${j.janmaNakshatra}, Pada ${j.janmaPada}. " +
                    "Your current Antardasha runs until ${activeAntar?.endDateStr ?: "the end of this cycle"}, and you are also in Yogini ${j.currentYoginiMahadasha} and Personal Year ${n.personalYear}. " +
                    (activeAntar?.prediction ?: "Focus on building steady momentum toward your top priorities.") +
                    (nextShift.firstOrNull()?.let { " Your very next shift arrives on ${it.dateStr}, moving into ${it.periodLabel}." } ?: "")
                disp to spoke
            }

            // 4. Ashtakavarga 337 Bindus
            tool == "openjyotish.get_ashtakavarga_337" -> {
                val peakH = av.strongestHouse
                val lowH = av.weakestHouse
                val peakSign = AshtakavargaEngine.SIGN_FULL[(j.lagnaSignIndex + peakH - 1) % 12]
                val lowSign = AshtakavargaEngine.SIGN_FULL[(j.lagnaSignIndex + lowH - 1) % 12]
                val disp = buildString {
                    appendLine("Ashtakavarga 337-Point Analysis for $firstName")
                    appendLine(profileSourceLine)
                    appendLine()
                    appendLine("• Exact Parashari Grand Total: ${av.grandTotal} bindus across 12 houses (28 = average)")
                    appendLine("• Strongest House: House $peakH ($peakSign) with ${av.savHouseBindus[peakH - 1]} bindus — ${AshtakavargaEngine.savStrengthLabel(av.savHouseBindus[peakH - 1])}")
                    appendLine("  ${AshtakavargaEngine.houseThemePair(peakH).second}")
                    appendLine("• Most Sensitive House: House $lowH ($lowSign) with ${av.savHouseBindus[lowH - 1]} bindus — needs calm pacing and planning")
                    appendLine()
                    appendLine("Planetary BAV Totals (exact classical sums):")
                    appendLine(av.bavRows.joinToString(" • ") { "${it.planet}: ${it.total}" })
                    appendLine()
                    append("Open Charts → Jyotish → Open Full BAV & SAV Breakdown Table to tap any cell and inspect all 8 contributors!")
                }.trim()
                val spoke = "Your exact Parashari Sarvashtakavarga totals ${av.grandTotal} bindus across twelve houses, where twenty-eight is the classical average. " +
                    "Your strongest house is house $peakH in $peakSign, shining with ${av.savHouseBindus[peakH - 1]} bindus. That makes ${AshtakavargaEngine.houseThemePair(peakH).first} a natural pillar of support. " +
                    "Your most sensitive house is house $lowH in $lowSign with ${av.savHouseBindus[lowH - 1]} bindus, so pacing yourself gently in that area brings the best results."
                disp to spoke
            }

            // 5. Career / Work / Business
            tool == "sutraveda.career_synthesis" -> {
                val h10Sign = AshtakavargaEngine.SIGN_FULL[(j.lagnaSignIndex + 9) % 12]
                val h10Bindus = av.savHouseBindus[9]
                val h10Planets = j.planets.filter { it.house == 10 }.joinToString(", ") { "${it.name} (${it.dignity})" }.ifBlank { "no direct occupant (ruled by ${signLord((j.lagnaSignIndex + 9) % 12)})" }
                val strongestPlanet = j.planets.maxByOrNull { it.shadbalaRupas }
                val careerEv = activeAntar?.lifeEvents?.firstOrNull { it.category.name == "CAREER" }
                val disp = buildString {
                    appendLine("Career & Vocation Reading for $firstName")
                    appendLine(profileSourceLine)
                    appendLine()
                    appendLine("• 10th House (Career): $h10Sign — $h10Bindus SAV bindus (${AshtakavargaEngine.savStrengthLabel(h10Bindus)})")
                    appendLine("• Planets in 10th: $h10Planets")
                    strongestPlanet?.let { appendLine("• Strongest Career Ally: ${it.name} in ${it.signName} H${it.house} (${it.shadbalaRupas} Rupas, ${it.dignity})") }
                    appendLine("• Numerology Style: Moolank ${n.moolank} (${n.moolankRuler}) + Bhagyank ${n.bhagyank} (${n.bhagyankRuler})")
                    appendLine("• Palmistry Link: ${p.handElement} hand with dominant ${p.dominantMount} mount")
                    appendLine()
                    appendLine("Current Timing (${j.currentMahadasha}–${j.currentAntardasha}):")
                    append(careerEv?.guidance ?: "Steady skill building and visible leadership pay off strongly right now.")
                }.trim()
                val spoke = "Let's look at your career, $firstName. Your tenth house of vocation is in $h10Sign, supported by $h10Bindus Ashtakavarga bindus. " +
                    (if (strongestPlanet != null) "Your strongest planet overall is ${strongestPlanet.name} in house ${strongestPlanet.house}, which naturally boosts your work presence. " else "") +
                    "Numerology pairs your driver ${n.moolank} with life path ${n.bhagyank}, and your ${p.handElement} hand adds practical drive. " +
                    (careerEv?.guidance ?: "Right now, staying visible and refining your core craft brings lasting career rewards.")
                disp to spoke
            }

            // 6. Love / Marriage / Partnerships / D9
            tool == "sutraveda.relationship_synthesis" || tool == "openjyotish.inspect_shodashvarga" -> {
                val h7Sign = AshtakavargaEngine.SIGN_FULL[(j.lagnaSignIndex + 6) % 12]
                val h7Bindus = av.savHouseBindus[6]
                val venus = j.planets.firstOrNull { it.name == "Venus" }
                val loveEv = activeAntar?.lifeEvents?.firstOrNull { it.category.name == "RELATIONSHIPS" }
                val disp = buildString {
                    appendLine("Love, Marriage & D9 Navamsa Reading for $firstName")
                    appendLine(profileSourceLine)
                    appendLine()
                    appendLine("• 7th House (Partnerships): $h7Sign — $h7Bindus SAV bindus (${AshtakavargaEngine.savStrengthLabel(h7Bindus)})")
                    venus?.let { appendLine("• Venus (Relationship Karaka): ${it.signName} H${it.house} (${it.dignity}) • D9 Navamsa: ${it.navamsaSignName}") }
                    appendLine("• Heart Line (Palm): ${p.lines.firstOrNull()?.interpretation ?: "Warm and loyal emotional style."}")
                    appendLine("• Numerology Harmony: Driver ${n.moolank} (${n.moolankRuler}) thrives on mutual respect and warm communication.")
                    appendLine()
                    appendLine("Current Relational Timing (${j.currentMahadasha}–${j.currentAntardasha}):")
                    append(loveEv?.guidance ?: "Clear empathy and shared routines deepen partnerships during this cycle.")
                }.trim()
                val spoke = "Looking at love and partnerships, $firstName. Your seventh house is in $h7Sign with $h7Bindus Ashtakavarga bindus. " +
                    (if (venus != null) "Venus sits in ${venus.signName} in house ${venus.house}, and moves to ${venus.navamsaSignName} in your D9 Navamsa chart, shaping how bonds mature over time. " else "") +
                    "On your palm, your Heart Line reflects steady emotional warmth. " +
                    (loveEv?.guidance ?: "Open, calm communication helps partnerships grow stronger during your current cycle.")
                disp to spoke
            }

            // 7. Wealth / Money / Finance
            tool == "sutraveda.wealth_synthesis" -> {
                val h2Bindus = av.savHouseBindus[1]
                val h11Bindus = av.savHouseBindus[10]
                val jup = j.planets.firstOrNull { it.name == "Jupiter" }
                val wealthEv = activeAntar?.lifeEvents?.firstOrNull { it.category.name == "WEALTH" }
                val disp = buildString {
                    appendLine("Wealth & Financial Flow for $firstName")
                    appendLine(profileSourceLine)
                    appendLine()
                    appendLine("• 2nd House (Savings): $h2Bindus bindus (${AshtakavargaEngine.savStrengthLabel(h2Bindus)})")
                    appendLine("• 11th House (Income & Gains): $h11Bindus bindus (${AshtakavargaEngine.savStrengthLabel(h11Bindus)})")
                    jup?.let { appendLine("• Jupiter (Wealth Karaka): ${it.signName} H${it.house} (${it.dignity}, ${it.shadbalaRupas} Rupas)") }
                    appendLine("• Golden Plane (4-5-6): ${n.completedPlanes.firstOrNull { it.name.contains("Golden") }?.status ?: "Developing"}")
                    appendLine()
                    appendLine("Guidance right now:")
                    append(wealthEv?.guidance ?: "Steady saving habits and disciplined investing align best with your natal wealth houses.")
                }.trim()
                val spoke = "Here is your financial picture, $firstName. Your second house of savings carries $h2Bindus bindus, and your eleventh house of income holds $h11Bindus bindus. " +
                    (if (jup != null) "Jupiter, the planet of abundance, sits in house ${jup.house} in ${jup.signName}. " else "") +
                    (wealthEv?.guidance ?: "Consistent habits and patient compounding give you the strongest financial footing right now.")
                disp to spoke
            }

            // 8. Health & Vitality
            tool == "sutraveda.health_guidance" -> {
                val h1Bindus = av.savHouseBindus[0]
                val h6Bindus = av.savHouseBindus[5]
                val healthEv = activeAntar?.lifeEvents?.firstOrNull { it.category.name == "HEALTH" }
                val disp = buildString {
                    appendLine("Vitality & Daily Balance for $firstName")
                    appendLine(profileSourceLine)
                    appendLine()
                    appendLine("• 1st House (Vitality): ${j.lagnaSignName} — $h1Bindus SAV bindus")
                    appendLine("• 6th House (Daily Habits): $h6Bindus SAV bindus")
                    appendLine("• Life Line (Palm): ${p.lines.firstOrNull { it.name.contains("Life") }?.interpretation ?: "Steady natural endurance."}")
                    appendLine()
                    appendLine("Gentle Guidance (non-medical astrology perspective):")
                    append(healthEv?.guidance ?: "Prioritize steady sleep, hydration, morning sunlight, and balanced work-rest pacing.")
                }.trim()
                val spoke = "Looking at vitality and wellness from a traditional astrology perspective, $firstName. Your rising sign ${j.lagnaSignName} holds $h1Bindus bindus, and your sixth house of routines holds $h6Bindus bindus. " +
                    (healthEv?.guidance ?: "Steady sleep, regular movement, and calm breathing keep your energy strong.") +
                    " Always consult a doctor for medical advice."
                disp to spoke
            }

            // 9. Palmistry
            tool == "hasta_samudrika.analyze_mounts" -> {
                val sourceLabel = if (p.hasImage) "Analyzed from your uploaded/captured palm photo" else "Estimated from your manual palm sliders (upload a clear palm photo for live ridge scanning!)"
                val disp = buildString {
                    appendLine("Easy Palmistry Summary for $firstName")
                    appendLine("Source: $sourceLabel")
                    appendLine()
                    appendLine("• Hand Type: ${p.handElement} Hand — ${elementPlainMeaning(p.handElement)}")
                    appendLine("• Strongest Mount: ${p.dominantMount} Mount (${((p.mounts.maxByOrNull { it.score }?.score ?: 0.7f) * 100).toInt()}%) — ${mountPlainMeaning(p.dominantMount)}")
                    appendLine("• Line Clarity / Density: ${(p.ridgeDensity * 100).toInt()}%")
                    appendLine()
                    appendLine("Your 4 Major Lines in Simple Words:")
                    p.lines.forEach { l ->
                        appendLine("• ${l.name.substringBefore(" (")}: ${l.interpretation}")
                    }
                    appendLine()
                    append("Birth Chart Link: Your dominant ${p.dominantMount} mount aligns with your ${j.lagnaSignName} Lagna and current ${j.currentMahadasha} period.")
                }.trim()
                val spoke = "Here is your palm reading in simple words, $firstName. " +
                    (if (p.hasImage) "I read this from your palm photo. " else "Right now this uses your hand sliders, so uploading a bright palm photo makes it even more personal. ") +
                    "You have a ${p.handElement} hand, which means ${elementPlainMeaning(p.handElement)} " +
                    "Your strongest raised pad is the ${p.dominantMount} mount, highlighting ${mountPlainMeaning(p.dominantMount)} " +
                    "This blends nicely with your ${j.lagnaSignName} rising sign."
                disp to spoke
            }

            // 10. Face Reading
            tool == "mukh_samudrika.facial_thirds" -> {
                val sourceLabel = if (f.hasImage) "Analyzed from your uploaded/captured face photo" else "Estimated from your facial thirds sliders (upload a straight front photo for real symmetry measurement!)"
                val disp = buildString {
                    appendLine("Easy Face Reading Summary for $firstName")
                    appendLine("Source: $sourceLabel")
                    appendLine()
                    appendLine("• Face Style: ${f.faceArchetype} — ${archetypePlainMeaning(f.faceArchetype)}")
                    appendLine("• Balance Score (Symmetry): ${String.format(java.util.Locale.US, "%.1f", f.symmetryScore)}% (Golden 3-Zone Harmony: ${String.format(java.util.Locale.US, "%.1f", f.goldenRatioHarmony)}%)")
                    appendLine("• Your 3 Face Zones vs Ideal 33/33/33%:")
                    appendLine("  – Upper (Forehead / Thinking): ${(f.upperThirdRatio * 100).toInt()}%")
                    appendLine("  – Middle (Eyes & Nose / Action): ${(f.middleThirdRatio * 100).toInt()}%")
                    appendLine("  – Lower (Lips & Jaw / Stability): ${(f.lowerThirdRatio * 100).toInt()}%")
                    appendLine("• Lead Strength: ${f.dominantThird}")
                    appendLine()
                    append("Birth Chart Link: Mirrors the steady determination of Bhagyank ${n.bhagyank} (${n.bhagyankRuler}).")
                }.trim()
                val spoke = "Here is your face reading in plain English, $firstName. " +
                    (if (f.hasImage) "I measured this directly from your face photo. " else "Right now this uses your slider settings, so taking a straight front photo gives a true symmetry check. ") +
                    "Your face style is ${f.faceArchetype}, meaning ${archetypePlainMeaning(f.faceArchetype)} " +
                    "Your symmetry scores ${f.symmetryScore.toInt()} percent, and your strongest zone is the ${f.dominantThird.substringBefore(" ")} third."
                disp to spoke
            }

            // 11. Numerology / Anka / Lo Shu / Lucky
            tool == "ank_jyotish.loshu_remedies" -> {
                val dobStr = profile?.formattedDate() ?: "your birth date"
                val missingText = if (n.missingNumbers.isEmpty()) "None — all 9 digits are present!" else n.missingNumbers.joinToString(", ")
                val topRemedy = n.remedies.firstOrNull() ?: "Your Lo Shu grid already carries steady balance across all planes."
                val disp = buildString {
                    appendLine("Easy Numerology (Anka) Reading for $firstName")
                    appendLine("Calculated from: $dobStr & name \"$userName\"")
                    appendLine()
                    appendLine("• Driver Number (Moolank): ${n.moolank} — ruled by ${n.moolankRuler}")
                    appendLine("  Meaning: ${n.moolankTrait}")
                    appendLine("• Life Path (Bhagyank): ${n.bhagyank} — ruled by ${n.bhagyankRuler}")
                    appendLine("  Meaning: ${n.bhagyankTrait}")
                    appendLine("• Name Vibration (Chaldean): ${n.chaldeanTotal} → Root ${n.chaldeanSingle}")
                    appendLine("  ${n.chaldeanCompoundMeaning}")
                    appendLine("• Personal Year: ${n.personalYear} • Missing Lo Shu Digits: $missingText")
                    appendLine()
                    appendLine("Simple Practice to Balance Your Grid:")
                    append(topRemedy)
                }.trim()
                val spoke = "Let's unpack your numbers simply, $firstName. From your birth date, your driver number, Moolank, is ${n.moolank}, ruled by ${n.moolankRuler}. ${n.moolankTrait} " +
                    "Your life path, Bhagyank, is ${n.bhagyank}, ruled by ${n.bhagyankRuler}. ${n.bhagyankTrait} " +
                    "Your name adds up to ${n.chaldeanTotal} in Chaldean numerology, reducing to root ${n.chaldeanSingle}. " +
                    (if (n.missingNumbers.isEmpty()) "Every number from one to nine appears in your Lo Shu grid. " else "The missing numbers in your grid are ${n.missingNumbers.joinToString(", ")}. ") +
                    topRemedy
                disp to spoke
            }

            // 12. Yogas & Panchang
            tool == "openjyotish.get_yogas_panchang" -> {
                val disp = buildString {
                    appendLine("Birth Yogas & Panchang for $firstName")
                    appendLine(profileSourceLine)
                    appendLine()
                    appendLine("Panchang at Birth:")
                    appendLine("• Tithi: ${j.panchang.tithi} • Vara: ${j.panchang.vara}")
                    appendLine("• Nakshatra: ${j.panchang.nakshatra} (Pada ${j.janmaPada}) • Yoga: ${j.panchang.yoga} • Karana: ${j.panchang.karana}")
                    appendLine()
                    appendLine("Active Classical Yogas:")
                    j.yogas.forEach { y ->
                        appendLine("• ${y.name} (${y.strength}): ${y.description}")
                    }
                }.trim()
                val spoke = "Hi $firstName. You were born on ${j.panchang.tithi}, ${j.panchang.vara}, under ${j.panchang.nakshatra} Nakshatra, Pada ${j.janmaPada}. " +
                    (j.yogas.firstOrNull()?.let { "A standout pattern in your chart is ${it.name}. ${it.description}" } ?: "")
                disp to spoke
            }

            // 13. Remedies
            tool == "sutraveda.holistic_remedies" -> {
                val disp = buildString {
                    appendLine("Practical, Balanced Remedies for $firstName")
                    appendLine(profileSourceLine)
                    appendLine()
                    appendLine("1. Numerology Balance:")
                    n.remedies.take(2).forEach { appendLine("• $it") }
                    appendLine()
                    appendLine("2. Current Dasha Alignment (${j.currentMahadasha}–${j.currentAntardasha}):")
                    appendLine("• Honor your active rulers through calm routine, gratitude, and consistent effort rather than fear-based rituals.")
                    appendLine("• Your lowest Ashtakavarga house is H${av.weakestHouse} (${av.savHouseBindus[av.weakestHouse - 1]} bindus): move patiently there and celebrate progress in your strongest house, H${av.strongestHouse} (${av.savHouseBindus[av.strongestHouse - 1]} bindus).")
                }.trim()
                val spoke = "Here are simple, grounded practices tailored to your chart, $firstName. " +
                    (n.remedies.firstOrNull() ?: "Keep calm daily routines and regular rest. ") +
                    "And because you are in ${j.currentMahadasha} Mahadasha and ${j.currentAntardasha} Antardasha, steady discipline and clear priorities will bring the best results."
                disp to spoke
            }

            // 14. Full Friendly 4-Science Synthesis (default)
            else -> {
                val yoga = j.yogas.firstOrNull()?.name ?: "balanced placement"
                val completePlane = n.completedPlanes.firstOrNull { it.status == "Complete" }?.name ?: "developing planes"
                val disp = buildString {
                    appendLine("Full 4-Science Reading for $userName")
                    appendLine(profileSourceLine)
                    appendLine()
                    appendLine("• Jyotish (Vedic Chart): ${j.lagnaSignName} Lagna (${String.format(java.util.Locale.US, "%.1f", j.lagnaDegree)}°), ${j.moonSign} Moon (${j.janmaNakshatra} P${j.janmaPada}), ${j.sunSign} Sun. Active ${j.currentMahadasha}–${j.currentAntardasha} Dasha ($antarRemLabel). Standout: $yoga. Exact SAV total: ${av.grandTotal} bindus (Peak H${av.strongestHouse}: ${av.savHouseBindus[av.strongestHouse - 1]}).")
                    appendLine("• Anka (Numerology): Moolank ${n.moolank} (${n.moolankRuler}) / Bhagyank ${n.bhagyank} (${n.bhagyankRuler}), Chaldean ${n.chaldeanTotal} (Root ${n.chaldeanSingle}), Personal Year ${n.personalYear}, strong $completePlane.")
                    appendLine("• Palmistry: ${p.handElement} hand led by the ${p.dominantMount} mount (${if (p.hasImage) "photo analyzed" else "manual sliders"}). ${p.lines.firstOrNull()?.interpretation.orEmpty()}")
                    appendLine("• Face Reading: ${f.faceArchetype} profile with ${String.format(java.util.Locale.US, "%.1f", f.symmetryScore)}% symmetry (${if (f.hasImage) "photo analyzed" else "manual sliders"}).")
                    if (topCitation != null) {
                        appendLine()
                        appendLine("Grounded Sutra (${topCitation.sourceTitle}): ${topCitation.snippet}")
                    }
                    appendLine()
                    append("Try asking: \"Career outlook\", \"Love & marriage\", \"How did you calculate this?\", or \"Check Saturn transit\".")
                }.trim()
                val spoke = "Hello $firstName! Here is your complete reading across all four sciences" +
                    (if (profile != null) ", directly from your profile born in ${profile.cityName} on ${profile.formattedDate()}" else "") +
                    ". In Vedic astrology, you have a ${j.lagnaSignName} rising sign, a ${j.moonSign} Moon in ${j.janmaNakshatra} Nakshatra, and a ${j.sunSign} Sun. " +
                    "You are currently in ${j.currentMahadasha} Mahadasha and ${j.currentAntardasha} Antardasha. Your Ashtakavarga totals ${av.grandTotal} bindus, peaking in house ${av.strongestHouse}. " +
                    "In numerology, your driver number is ${n.moolank} and your life path is ${n.bhagyank}, with Personal Year ${n.personalYear}. " +
                    "In palmistry, you show a ${p.handElement} hand led by the ${p.dominantMount} mount. And in face reading, your archetype is ${f.faceArchetype} with ${f.symmetryScore.toInt()} percent symmetry. " +
                    "Ask me anytime about your career, relationships, wealth, remedies, or how any number was calculated!"
                disp to spoke
            }
        }

        return OracleSynthesis(tool, displayText, humanizeForSpeech(spokenText))
    }

    /**
     * Converts visual symbols, abbreviations, and dense formatting into smooth,
     * natural, warm spoken text for offline Android Text-to-Speech.
     */
    fun humanizeForSpeech(raw: String): String {
        var s = raw
        // Remove emojis & decorative symbols so TTS never reads "sparkles" or "pray emoji"
        s = s.replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), " ")
        s = s.replace(Regex("[🕉🙏✨🌿💅❓🎨🧭💎📕💛🎵🍃★✓•|]+"), ". ")
        s = s.replace("—", ", ")
        s = s.replace("–", " to ")
        s = s.replace("°", " degrees")
        s = s.replace("%", " percent")
        s = s.replace("→", " leading to ")
        s = s.replace("×", " times ")
        s = s.replace(Regex("[*#_`~\"<>]"), "")
        s = s.replace(Regex("https?://\\S+"), "")
        // Expand classical Jyotisha shorthand naturally for spoken listening
        s = s.replace(Regex("\\bD1\\b"), "birth chart")
        s = s.replace(Regex("\\bD9\\b"), "Navamsa chart")
        s = s.replace(Regex("\\bD10\\b"), "Dasamsa career chart")
        s = s.replace(Regex("\\bD60\\b"), "Shashtiamsa chart")
        s = s.replace(Regex("\\bD150\\b"), "Nadi Amsha")
        s = s.replace(Regex("\\bH(\\d{1,2})\\b"), "house $1")
        s = s.replace(Regex("\\bP([1-4])\\b"), "Pada $1")
        s = s.replace(Regex("\\byrs\\b", RegexOption.IGNORE_CASE), "years")
        s = s.replace(Regex("\\byr\\b", RegexOption.IGNORE_CASE), "year")
        s = s.replace(Regex("\\bmo\\b", RegexOption.IGNORE_CASE), "months")
        s = s.replace(Regex("\\bpts\\b", RegexOption.IGNORE_CASE), "points")
        s = s.replace(Regex("\\bSAV\\b"), "Sarvashtakavarga")
        s = s.replace(Regex("\\bBAV\\b"), "Bhinnashtakavarga")
        s = s.replace(Regex("\\bBNN\\b"), "Bhrigu Nandi Nadi")
        s = s.replace(Regex("\\bAK\\b"), "Atmakaraka")
        s = s.replace(Regex("\\bAmK\\b"), "Amatyakaraka")
        s = s.replace(Regex("\\bDK\\b"), "Darakaraka")
        s = s.replace(Regex("\\bAL\\b"), "Arudha Lagna")
        s = s.replace(Regex("\\bUL\\b"), "Upapada Lagna")
        s = s.replace(Regex("\\bDOB\\b"), "date of birth")
        // Preserve paragraph breaks softly while collapsing excess whitespace
        s = s.replace(Regex("\\r?\\n{2,}"), ". ")
        s = s.replace(Regex("\\r?\\n"), ". ")
        s = s.replace(Regex("\\s+"), " ")
        s = s.replace(Regex("(\\.\\s*){2,}"), ". ")
        s = s.replace(Regex("^\\.\\s*"), "")
        return s.trim()
    }

    private fun elementPlainMeaning(element: String): String = when (element) {
        "Earth" -> "you are practical, dependable, hands-on, and thrive when turning ideas into real results."
        "Air" -> "you are curious, articulate, quick-thinking, and shine in communication, tech, or strategy."
        "Fire" -> "you are energetic, bold, inspiring, and do best when leading or taking initiative."
        else -> "you are intuitive, empathetic, creative, and deeply perceptive about people."
    }

    private fun mountPlainMeaning(mount: String): String = when (mount) {
        "Jupiter" -> "natural leadership, wisdom, ambition, and desire to guide others."
        "Saturn" -> "discipline, patience, deep focus, and steady long-term career mastery."
        "Sun" -> "creativity, confidence, visibility, and warm charisma."
        "Mercury" -> "quick speech, business sense, negotiation, and clever problem-solving."
        "Venus" -> "warmth, love for beauty, family loyalty, and lively vitality."
        else -> "rich imagination, emotional depth, intuition, and love of travel."
    }

    private fun archetypePlainMeaning(archetype: String): String = when {
        archetype.contains("Balanced") -> "your thinking, action, and willpower are evenly harmonized."
        archetype.contains("Scholar") -> "your forehead leads, showing strong planning, curiosity, and analytical depth."
        archetype.contains("Leader") -> "your mid-face leads, showing bold presence, confidence, and executive drive."
        else -> "your lower face leads, showing grounded endurance, determination, and practical follow-through."
    }

    private fun signNameToIdx(name: String): Int =
        AshtakavargaEngine.SIGN_FULL.indexOfFirst { it.equals(name, ignoreCase = true) }.coerceAtLeast(0)

    private fun signLord(signIdx: Int): String = when ((signIdx % 12 + 12) % 12) {
        0, 7 -> "Mars"
        1, 6 -> "Venus"
        2, 5 -> "Mercury"
        3 -> "Moon"
        4 -> "Sun"
        8, 11 -> "Jupiter"
        else -> "Saturn"
    }
}
