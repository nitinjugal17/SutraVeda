package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.JyotishReport
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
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

        val earlierD1 = findShift(profile, -1) { it.lagnaSignName != baseD1 }
        val laterD1 = findShift(profile, +1) { it.lagnaSignName != baseD1 }
        val earlierD9 = findShift(profile, -1) { vargaLagna(it, "D9") != baseD9 }
        val laterD9 = findShift(profile, +1) { vargaLagna(it, "D9") != baseD9 }
        val earlierD10 = findShift(profile, -1) { vargaLagna(it, "D10") != baseD10 }
        val laterD10 = findShift(profile, +1) { vargaLagna(it, "D10") != baseD10 }
        val earlierD60 = findShift(profile, -1) { vargaLagna(it, "D60") != baseD60 }
        val laterD60 = findShift(profile, +1) { vargaLagna(it, "D60") != baseD60 }
        val earlierMoon = findShift(profile, -1) { moonPadaKey(it) != baseMoonPada }
        val laterMoon = findShift(profile, +1) { moonPadaKey(it) != baseMoonPada }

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
            ayanamsha = "Lahiri (Chitrapaksha) — ${String.format("%.4f", base.ayanamsaDeg)}°",
            chartSystem = "Sidereal Whole-Sign (Parashari D1–D60)",
            checkedWindowMin = STEP_OFFSETS_MIN.last(),
            metrics = metrics,
            summaryAdvice = advice,
            baselineProfileUsed = "${profile.formattedDate()} ${profile.formattedTime()} UTC${profile.formattedTz()} (${profile.cityName})"
        )
    }

    private fun findShift(
        profile: BirthProfile,
        direction: Int,
        changed: (JyotishReport) -> Boolean
    ): Int? {
        for (step in STEP_OFFSETS_MIN) {
            val shifted = shiftProfileMinutes(profile, step * direction)
            val rep = VedicAstrologyEngine.analyze(shifted)
            if (changed(rep)) return step
        }
        return null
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
                put("ayanamsha_deg", String.format("%.4f", report.ayanamsaDeg).toDouble())
                put("zodiac", "Sidereal (Nirayana)")
                put("house_system", "Whole-Sign (Parashari)")
                put("dasha_systems", JSONArray(listOf("Vimshottari (120y)", "Yogini (36y)", "Jaimini Chara", "Ashtottari (108y)")))
            })
            put("astronomical_facts", JSONObject().apply {
                put("profile", profile?.let { "${it.fullName} • ${it.formattedDate()} ${it.formattedTime()} UTC${it.formattedTz()} • ${it.cityName}" } ?: "Active chart")
                put("lagna_sign", report.lagnaSignName)
                put("lagna_degree", String.format("%.2f", report.lagnaDegree).toDouble())
                put("moon_sign", report.moonSign)
                put("moon_degree_in_sign", moon?.let { String.format("%.2f", it.degreeInSign).toDouble() } ?: 0.0)
                put("janma_nakshatra", "${report.janmaNakshatra} Pada ${report.janmaPada}")
                put("sun_sign", report.sunSign)
                put("sun_degree_in_sign", sun?.let { String.format("%.2f", it.degreeInSign).toDouble() } ?: 0.0)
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
}
