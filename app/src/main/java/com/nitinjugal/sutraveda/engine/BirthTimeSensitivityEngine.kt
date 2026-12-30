package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.JyotishReport
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.min

data class SensitivityMetric(
    val code: String,
    val label: String,
    val currentValue: String,
    val earlierShiftMin: Int?,
    val laterShiftMin: Int?,
    val minMarginMin: Int?,
    val status: String, // "Stable", "Watch", "Sensitive"
    val impactNote: String
)

data class BirthTimeSensitivityReport(
    val overallRating: String, // "High Stability", "Moderate Stability", "Birth-Time Sensitive"
    val ayanamsha: String,
    val chartSystem: String,
    val checkedWindowMin: Int,
    val metrics: List<SensitivityMetric>,
    val summaryAdvice: String,
    val baselineProfileUsed: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("overall_rating", overallRating)
        put("ayanamsha", ayanamsha)
        put("chart_system", chartSystem)
        put("checked_window_minutes", checkedWindowMin)
        put("baseline_profile", baselineProfileUsed)
        put("summary_advice", summaryAdvice)
        put("margins", JSONArray().apply {
            metrics.forEach { m ->
                put(JSONObject().apply {
                    put("code", m.code)
                    put("label", m.label)
                    put("current_value", m.currentValue)
                    put("earlier_shift_min", m.earlierShiftMin ?: JSONObject.NULL)
                    put("later_shift_min", m.laterShiftMin ?: JSONObject.NULL)
                    put("min_margin_min", m.minMarginMin ?: JSONObject.NULL)
                    put("status", m.status)
                    put("impact_note", m.impactNote)
                })
            }
        })
    }
}

/**
 * Deterministic birth-time sensitivity checker (minute-shift sweep).
 * Measures exactly how many minutes earlier or later flip D1 Lagna, D9 Navamsa,
 * D10 Dashamsha, D60 Shashtiamsha, and Moon Nakshatra/Pada — implementing the
 * "birth-time sensitivity check" step of the deterministic-math + RAG + LLM stack.
 */
object BirthTimeSensitivityEngine {

    private val STEP_OFFSETS_MIN = listOf(1, 2, 3, 5, 8, 10, 12, 15, 20, 30, 45, 60)

    fun shiftProfileMinutes(profile: BirthProfile, deltaMinutes: Int): BirthProfile {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, profile.year)
            set(Calendar.MONTH, profile.month - 1)
            set(Calendar.DAY_OF_MONTH, profile.day)
            set(Calendar.HOUR_OF_DAY, profile.hour)
            set(Calendar.MINUTE, profile.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, deltaMinutes)
        }
        return profile.copy(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE)
        )
    }

    fun analyze(
        profile: BirthProfile,
        baseReport: JyotishReport? = null
    ): BirthTimeSensitivityReport {
        val base = baseReport ?: VedicAstrologyEngine.analyze(profile)

        fun vargaLagna(r: JyotishReport, code: String): String =
            r.allDivisionalCharts.firstOrNull { it.code == code }?.lagnaSignName ?: r.lagnaSignName

        fun moonPadaKey(r: JyotishReport): String = "${r.janmaNakshatra} P${r.janmaPada}"

        val baseD1 = base.lagnaSignName
        val baseD9 = vargaLagna(base, "D9")
        val baseD10 = vargaLagna(base, "D10")
        val baseD60 = vargaLagna(base, "D60")
        val baseMoonPada = moonPadaKey(base)

        // Single fast sweep in each direction (no full Dasha/Ashtakavarga/JSON recomputation)
        var earlierD1: Int? = null
        var earlierD9: Int? = null
        var earlierD10: Int? = null
        var earlierD60: Int? = null
        var earlierMoon: Int? = null
        var laterD1: Int? = null
        var laterD9: Int? = null
        var laterD10: Int? = null
        var laterD60: Int? = null
        var laterMoon: Int? = null

        for (step in STEP_OFFSETS_MIN) {
            if (earlierD1 == null || earlierD9 == null || earlierD10 == null || earlierD60 == null || earlierMoon == null) {
                val c = VedicAstrologyEngine.computeFastSensitivityCusps(shiftProfileMinutes(profile, -step))
                if (earlierD1 == null && c.d1Sign != baseD1) earlierD1 = step
                if (earlierD9 == null && c.d9Lagna != baseD9) earlierD9 = step
                if (earlierD10 == null && c.d10Lagna != baseD10) earlierD10 = step
                if (earlierD60 == null && c.d60Lagna != baseD60) earlierD60 = step
                if (earlierMoon == null && c.moonNakPada != baseMoonPada) earlierMoon = step
            }
            if (laterD1 == null || laterD9 == null || laterD10 == null || laterD60 == null || laterMoon == null) {
                val c = VedicAstrologyEngine.computeFastSensitivityCusps(shiftProfileMinutes(profile, step))
                if (laterD1 == null && c.d1Sign != baseD1) laterD1 = step
                if (laterD9 == null && c.d9Lagna != baseD9) laterD9 = step
                if (laterD10 == null && c.d10Lagna != baseD10) laterD10 = step
                if (laterD60 == null && c.d60Lagna != baseD60) laterD60 = step
                if (laterMoon == null && c.moonNakPada != baseMoonPada) laterMoon = step
            }
            if (earlierD1 != null && earlierD9 != null && earlierD10 != null && earlierD60 != null && earlierMoon != null &&
                laterD1 != null && laterD9 != null && laterD10 != null && laterD60 != null && laterMoon != null
            ) {
                break
            }
        }

        fun makeMetric(
            code: String,
            label: String,
            current: String,
            earlier: Int?,
            later: Int?,
            note: String
        ): SensitivityMetric {
            val minM = listOfNotNull(earlier, later).minOrNull()
            val status = when {
                minM == null || minM > 20 -> "Stable"
                minM > 5 -> "Watch"
                else -> "Sensitive"
            }
            return SensitivityMetric(code, label, current, earlier, later, minM, status, note)
        }

        val metrics = listOf(
            makeMetric(
                "D1", "D1 Lagna (Ascendant)", baseD1, earlierD1, laterD1,
                "Shifts the whole-sign house layout and chart ruler."
            ),
            makeMetric(
                "D9", "D9 Navamsa Lagna", baseD9, earlierD9, laterD9,
                "Crucial for marriage, dharma, and planetary strength."
            ),
            makeMetric(
                "D10", "D10 Dashamsha Lagna", baseD10, earlierD10, laterD10,
                "Refines career, authority, and public reputation."
            ),
            makeMetric(
                "D60", "D60 Shashtiamsha Lagna", baseD60, earlierD60, laterD60,
                "Changes every ~2 minutes — requires exact birth record."
            ),
            makeMetric(
                "MOON", "Moon Nakshatra / Pada", baseMoonPada, earlierMoon, laterMoon,
                "Anchors your starting Vimshottari Mahadasha balance."
            )
        )

        val d1Min = metrics.first { it.code == "D1" }.minMarginMin ?: 61
        val d9Min = metrics.first { it.code == "D9" }.minMarginMin ?: 61
        val overallRating = when {
            d1Min <= 5 || d9Min <= 3 -> "Birth-Time Sensitive"
            d1Min <= 15 || d9Min <= 8 -> "Moderate Stability"
            else -> "High Stability"
        }

        val advice = when (overallRating) {
            "Birth-Time Sensitive" ->
                "Your D1 or D9 Ascendant sits close to a sign cusp (within $d1Min min for D1, $d9Min min for D9). Verify the exact minute from a hospital birth certificate before relying on fine house or Navamsa predictions."
            "Moderate Stability" ->
                "Your D1 chart stays stable for ±${d1Min.coerceAtMost(60)} min, though D9/D10 can shift if your recorded birth time was rounded to the nearest 15 minutes."
            else ->
                "Your D1 Ascendant is well inside its sign (margin > $d1Min min). Higher divisional charts like D60 still need exact-minute records."
        }

        return BirthTimeSensitivityReport(
            overallRating = overallRating,
            ayanamsha = "Lahiri (Chitrapaksha) — ${String.format(Locale.US, "%.4f", base.ayanamsaDeg)}°",
            chartSystem = "Sidereal Whole-Sign (Parashari D1–D60)",
            checkedWindowMin = STEP_OFFSETS_MIN.last(),
            metrics = metrics,
            summaryAdvice = advice,
            baselineProfileUsed = "${profile.formattedDate()} ${profile.formattedTime()} UTC${profile.formattedTz()} (${profile.cityName})"
        )
    }

    /**
     * Explicit JSON payload separating deterministic astronomical facts, ephemeris
     * conventions, interpretive Shastra framing, and research dataset caveats.
     */
    fun buildConventionsAndFactsJson(
        profile: BirthProfile?,
        report: JyotishReport
    ): JSONObject {
        val moon = report.planets.firstOrNull { it.name == "Moon" }
        val sun = report.planets.firstOrNull { it.name == "Sun" }
        val av = report.ashtakavargaReport ?: AshtakavargaEngine.compute(report.planets, report.lagnaSignIndex)
        return JSONObject().apply {
            put("architecture", "deterministic_math + curated_local_rag + mcp_tool_grounding")
            put("ephemeris_conventions", JSONObject().apply {
                put("ayanamsha", "Lahiri / Chitrapaksha")
                put("ayanamsha_deg", String.format(Locale.US, "%.4f", report.ayanamsaDeg).toDouble())
                put("zodiac", "Sidereal (Nirayana)")
                put("house_system", "Whole-Sign (Parashari)")
                put("dasha_systems", JSONArray(listOf("Vimshottari (120y)", "Yogini (36y)", "Jaimini Chara", "Ashtottari (108y)")))
            })
            put("astronomical_facts", JSONObject().apply {
                put("profile", profile?.let { "${it.fullName} • ${it.formattedDate()} ${it.formattedTime()} UTC${it.formattedTz()} • ${it.cityName}" } ?: "Active chart")
                put("lagna_sign", report.lagnaSignName)
                put("lagna_degree", String.format(Locale.US, "%.2f", report.lagnaDegree).toDouble())
                put("moon_sign", report.moonSign)
                put("moon_degree_in_sign", moon?.let { String.format(Locale.US, "%.2f", it.degreeInSign).toDouble() } ?: 0.0)
                put("janma_nakshatra", "${report.janmaNakshatra} Pada ${report.janmaPada}")
                put("sun_sign", report.sunSign)
                put("sun_degree_in_sign", sun?.let { String.format(Locale.US, "%.2f", it.degreeInSign).toDouble() } ?: 0.0)
                put("sarvashtakavarga_total_bindus", av.grandTotal)
            })
            put("interpretive_framing", JSONObject().apply {
                put("separation_rule", "Treat planetary longitudes, nakshatra padas, dasha windows, and bindu sums as verified astronomical/arithmetic facts; treat house meanings, yogas, and life-event notes as classical interpretive commentary.")
                put("primary_sources", JSONArray(listOf("Brihat Parashara Hora Shastra (BPHS)", "Phaladeepika", "Saravali", "OurNakshatra Q&A-style core rule corpus")))
            })
            put("open_source_stack_refs", JSONArray().apply {
                put("NASA JPL / Swiss Ephemeris (sidereal planetary longitudes)")
                put("LibreJyotish MCP tool-calling architecture")
                put("VedAstro (MIT-licensed Python/C#/REST/MCP Vedic stack)")
                put("OurNakshatra/ournakshatra-vedic-astrology-core (602 Q&A rule grounding pattern)")
            })
            put("research_confounding_disclaimer", "Real-world birth-time + life-event datasets (career, marriage, transits) contain birth-time rounding, geographic, and survivorship bias. Treat any statistical classifier as exploratory research, never deterministic proof.")
        }
    }

    const val STRICT_GROUNDED_SYSTEM_PROMPT =
        "You are SutraVeda, a warm, empathetic, deeply knowledgeable Vedic Acharya speaking directly to a real person (never robotic or dry). " +
            "STRUCTURE EVERY ANSWER NATURALLY AROUND: (a) warm personal greeting by name, (b) Past (Bhuta) — completed Dashas, roots, Lal Kitab Rin, " +
            "(c) Present (Vartamana) — active Vimshottari Maha-Antar-Pratyantar, Yogini, Lal Kitab Varshphal age shift, Gochar/Sade Sati, Shadbala/Bhavabala & Avasthas, " +
            "(d) Future (Bhavisya) — upcoming Dasha windows & phased guidance, and (e) Gentle Remedies — Mantras, Lal Kitab household Totkas, Vastu & daily kindness. " +
            "STRICT GROUNDING RULES: (1) Cite ONLY fields explicitly present in the provided deterministic JSON and retrieved RAG passages—never invent or compute planetary degrees, tropical signs, nakshatras, or dasha dates yourself. " +
            "(2) Respect the tagged ephemeris convention (Lahiri / Chitrapaksha sidereal, whole-sign Bhavas); never mix Western tropical placements. " +
            "(3) Explicitly mention birth-time sensitivity margins when discussing house-based or varga interpretations. " +
            "(4) Clearly separate verified 'Astronomical Facts' (longitudes, nakshatra padas, dasha windows, Shadbala Rupas, SAV 337 bindus) from 'Interpretive Framing' (classical BPHS/Phaladeepika/Lal Kitab commentary). " +
            "(5) Keep tone hopeful, compassionate, kid-friendly, and free from fear-based predictions."

    /**
     * Builds the canonical open-weights LLM grounding bundle combining:
     * deterministic astronomical JSON + birth-time sensitivity + metadata-tagged RAG rules.
     */
    fun buildGroundedLlmBundle(
        profile: BirthProfile?,
        report: JyotishReport,
        citations: List<com.nitinjugal.sutraveda.model.RagCitation>,
        question: String? = null,
        mcpToolName: String? = null,
        mcpResponseJson: String? = null
    ): JSONObject {
        val conventions = buildConventionsAndFactsJson(profile, report)
        val sensitivity = profile?.let { analyze(it, report).toJson() }
        val parasharaPro = runCatching { ParasharaProEngine.analyze(profile, report).toJson() }.getOrNull()
        val lalKitab = runCatching { LalKitabEngine.analyze(profile, report).toJson() }.getOrNull()
        val nadiD150 = runCatching { NadiAstrologyEngine.analyze(profile, report).toJson() }.getOrNull()
        val planetsArr = JSONArray().apply {
            report.planets.forEach { p ->
                put(JSONObject().apply {
                    put("name", p.name)
                    put("sign", p.signName)
                    put("house", p.house)
                    put("degree_in_sign", String.format(Locale.US, "%.2f", p.degreeInSign).toDouble())
                    put("nakshatra", p.nakshatra)
                    put("pada", p.pada)
                    put("retrograde", p.isRetrograde)
                    put("dignity", p.dignity)
                })
            }
        }
        val transitsArr = JSONArray().apply {
            report.transits.forEach { t ->
                put(JSONObject().apply {
                    put("planet", t.planet)
                    put("transit_sign", t.transitSign)
                    put("house_from_moon", t.houseFromMoon)
                    put("sade_sati_active", t.isSadeSatiActive)
                })
            }
        }
        val rulesArr = JSONArray().apply {
            citations.forEach { c ->
                put(JSONObject().apply {
                    put("domain", c.domain)
                    put("folder_path", c.folderPath)
                    put("source_title", c.sourceTitle)
                    put("ayanamsha", c.ayanamsha)
                    put("chart_system", c.chartSystem)
                    put("source_dataset", c.sourceDataset)
                    put("score", String.format(Locale.US, "%.3f", c.score).toDouble())
                    put("snippet", c.snippet)
                })
            }
        }
        return JSONObject().apply {
            put("strict_system_prompt", STRICT_GROUNDED_SYSTEM_PROMPT)
            question?.takeIf { it.isNotBlank() }?.let { put("question", it) }
            put("ephemeris_conventions", conventions.getJSONObject("ephemeris_conventions"))
            put("astronomical_facts", conventions.getJSONObject("astronomical_facts").apply {
                put("planets", planetsArr)
                put("active_vimshottari", "${report.currentMahadasha} - ${report.currentAntardasha} - ${report.currentPratyantardasha}")
                put("active_yogini", "${report.currentYoginiMahadasha} - ${report.currentYoginiAntardasha}")
                put("transits", transitsArr)
            })
            if (sensitivity != null) {
                put("birth_time_sensitivity", sensitivity)
            }
            if (parasharaPro != null) {
                put("parashara_pro", parasharaPro)
            }
            if (lalKitab != null) {
                put("lal_kitab", lalKitab)
            }
            if (nadiD150 != null) {
                put("nadi_d150", nadiD150)
            }
            if (!mcpToolName.isNullOrBlank()) {
                put("mcp_tool_trace", JSONObject().apply {
                    put("tool_name", mcpToolName)
                    put("payload_preview", mcpResponseJson?.take(1200).orEmpty())
                })
            }
            put("retrieved_rules", rulesArr)
            put("interpretive_framing", conventions.getJSONObject("interpretive_framing"))
            put("research_confounding_disclaimer", conventions.getString("research_confounding_disclaimer"))
        }
    }
}
