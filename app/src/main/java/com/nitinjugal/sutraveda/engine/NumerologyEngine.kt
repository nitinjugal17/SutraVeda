package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.LoShuPlane
import com.nitinjugal.sutraveda.model.NumerologyReport
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * Deterministic Anka Jyotish, Chaldean, Pythagorean & Lo Shu Grid numerology engine.
 * Runs 100% offline with zero network dependencies.
 */
object NumerologyEngine {

    private val PLANET_RULERS: Map<Int, Pair<String, String>> = mapOf(
        1 to ("Sun (Surya)" to "Independent leadership, clarity of purpose, and pioneering vitality."),
        2 to ("Moon (Chandra)" to "Intuitive empathy, diplomatic grace, and imaginative sensitivity."),
        3 to ("Jupiter (Guru)" to "Expansive wisdom, expressive teaching, and optimistic creativity."),
        4 to ("Rahu" to "Unconventional systems thinking, architectural discipline, and breakthrough resilience."),
        5 to ("Mercury (Budha)" to "Agile intellect, communicative charm, adaptability, and versatility."),
        6 to ("Venus (Shukra)" to "Harmonic aesthetics, stewardship, magnetic warmth, and artistic balance."),
        7 to ("Ketu" to "Contemplative depth, mystical research, analytical detachment, and intuition."),
        8 to ("Saturn (Shani)" to "Structural endurance, executive authority, karma mastery, and justice."),
        9 to ("Mars (Mangala)" to "Courageous humanitarianism, dynamic willpower, and protective conviction.")
    )

    private val CHALDEAN_MAP = mapOf(
        'A' to 1, 'I' to 1, 'J' to 1, 'Q' to 1, 'Y' to 1,
        'B' to 2, 'K' to 2, 'R' to 2,
        'C' to 3, 'G' to 3, 'L' to 3, 'S' to 3,
        'D' to 4, 'M' to 4, 'T' to 4,
        'E' to 5, 'H' to 5, 'N' to 5, 'X' to 5,
        'U' to 6, 'V' to 6, 'W' to 6,
        'O' to 7, 'Z' to 7,
        'F' to 8, 'P' to 8
    )

    private val PYTHAGOREAN_MAP = mapOf(
        'A' to 1, 'J' to 1, 'S' to 1,
        'B' to 2, 'K' to 2, 'T' to 2,
        'C' to 3, 'L' to 3, 'U' to 3,
        'D' to 4, 'M' to 4, 'V' to 4,
        'E' to 5, 'N' to 5, 'W' to 5,
        'F' to 6, 'O' to 6, 'X' to 6,
        'G' to 7, 'P' to 7, 'Y' to 7,
        'H' to 8, 'Q' to 8, 'Z' to 8,
        'I' to 9, 'R' to 9
    )

    private val VOWELS = setOf('A', 'E', 'I', 'O', 'U')

    private val MISSING_REMEDIES = mapOf(
        1 to "Missing 1 (Sun): Morning sunlight exposure, copper vessel water, and deliberate spoken self-expression.",
        2 to "Missing 2 (Moon): Keep silver accents nearby, cultivate journaling for emotional clarity, and stay hydrated.",
        3 to "Missing 3 (Jupiter): Structured study blocks, yellow/saffron notes, and sharing one lesson learned each week.",
        4 to "Missing 4 (Rahu): Grounded routines, wooden desk accents, and breaking large projects into clear milestones.",
        5 to "Missing 5 (Mercury): Breathwork and green botanical surroundings to strengthen equilibrium across planes.",
        6 to "Missing 6 (Venus): Appreciate craft, music, or clean visual order; practice consistent gratitude toward family.",
        7 to "Missing 7 (Ketu): Quiet meditation intervals, philosophical reading, and reflective solitude.",
        8 to "Missing 8 (Saturn): Timely discipline, written ledgers, and patient commitment to long-horizon goals.",
        9 to "Missing 9 (Mars): Purposeful physical movement, steady breath, and active community service."
    )

    fun analyze(profile: BirthProfile): NumerologyReport {
        val startNs = System.nanoTime()

        val moolank = reduceSingle(profile.day)
        val bhagyank = reduceSingle(
            sumDigits(profile.day) + sumDigits(profile.month) + sumDigits(profile.year)
        )

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val personalYear = reduceSingle(
            sumDigits(profile.day) + sumDigits(profile.month) + sumDigits(currentYear)
        )

        val cleanName = profile.fullName.uppercase().filter { it in 'A'..'Z' }.ifEmpty { "SEEKER" }
        val chaldeanTotal = cleanName.sumOf { CHALDEAN_MAP[it] ?: 0 }.coerceAtLeast(1)
        val chaldeanSingle = reduceSingle(chaldeanTotal)

        val pythTotal = cleanName.sumOf { PYTHAGOREAN_MAP[it] ?: 0 }.coerceAtLeast(1)
        val pythSoul = cleanName.filter { it in VOWELS }.sumOf { PYTHAGOREAN_MAP[it] ?: 0 }.let {
            if (it == 0) 1 else reduceSingle(it)
        }
        val pythPersonality = cleanName.filter { it !in VOWELS }.sumOf { PYTHAGOREAN_MAP[it] ?: 0 }.let {
            if (it == 0) 1 else reduceSingle(it)
        }
        val pythExpression = reduceSingle(pythTotal)

        // Lo Shu 3x3 grid frequencies from DOB digits + Moolank + Bhagyank
        val digitsString = String.format(java.util.Locale.US, "%02d%02d%04d", profile.day, profile.month, profile.year)
        val counts = mutableMapOf<Int, Int>().apply {
            for (n in 1..9) put(n, 0)
        }
        digitsString.forEach { ch ->
            val d = ch - '0'
            if (d in 1..9) counts[d] = (counts[d] ?: 0) + 1
        }
        // Classical Vedic addition of driver & conductor if day > 9
        if (profile.day > 9) {
            counts[moolank] = (counts[moolank] ?: 0) + 1
        }
        counts[bhagyank] = (counts[bhagyank] ?: 0) + 1

        val planeSpecs = listOf(
            Triple("Mental Plane", listOf(4, 9, 2), "Sharp intellect, structured memory, and conceptual agility."),
            Triple("Emotional Plane", listOf(3, 5, 7), "Deep heart intelligence, empathy, and intuitive balance."),
            Triple("Practical Plane", listOf(8, 1, 6), "Grounded execution, administrative skill, and material steadiness."),
            Triple("Thought Plane", listOf(4, 3, 8), "Strategic foresight, planning depth, and disciplined vision."),
            Triple("Will Plane", listOf(9, 5, 1), "Persistent resolve, self-starting focus, and recovery strength."),
            Triple("Action Plane", listOf(2, 7, 6), "Decisive motion, kinetic follow-through, and adaptable pacing."),
            Triple("Golden Plane (Raj Yoga)", listOf(4, 5, 6), "Harmonious fortune blending discipline, intellect, and grace."),
            Triple("Silver Plane (Raj Yoga)", listOf(2, 5, 8), "Property, grounded intuition, and patient long-term wealth.")
        )

        val planes = planeSpecs.map { (name, nums, meaning) ->
            val presentCount = nums.count { (counts[it] ?: 0) > 0 }
            val status = when (presentCount) {
                3 -> "Complete"
                2 -> "Partial"
                else -> "Missing"
            }
            LoShuPlane(name, nums, status, meaning)
        }

        val missing = (1..9).filter { (counts[it] ?: 0) == 0 }
        val remedies = missing.take(3).mapNotNull { MISSING_REMEDIES[it] }

        val (mRuler, mTrait) = rulerPair(moolank)
        val (bRuler, bTrait) = rulerPair(bhagyank)

        val tags = buildList {
            add("Moolank $moolank")
            add("Bhagyank $bhagyank")
            add("Chaldean $chaldeanTotal")
            planes.filter { it.status == "Complete" }.take(2).forEach { add(it.name) }
            if (missing.isNotEmpty()) add("Missing ${missing.joinToString(",")}")
        }

        val compoundMeaning = chaldeanCompoundNote(chaldeanTotal)
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)

        val baseReport = NumerologyReport(
            moolank = moolank,
            moolankRuler = mRuler,
            moolankTrait = mTrait,
            bhagyank = bhagyank,
            bhagyankRuler = bRuler,
            bhagyankTrait = bTrait,
            personalYear = personalYear,
            chaldeanTotal = chaldeanTotal,
            chaldeanSingle = chaldeanSingle,
            chaldeanCompoundMeaning = compoundMeaning,
            pythagoreanExpression = pythExpression,
            pythagoreanSoulUrge = pythSoul,
            pythagoreanPersonality = pythPersonality,
            loShuCounts = counts.toMap(),
            completedPlanes = planes,
            missingNumbers = missing,
            remedies = remedies,
            extractedTags = tags,
            jsonPayload = "",
            executionMs = elapsedMs
        )

        return baseReport.copy(jsonPayload = toJson(baseReport))
    }

    private fun rulerPair(num: Int): Pair<String, String> =
        PLANET_RULERS[num] ?: Pair("Sun", "Vitality and self-knowledge.")

    private fun sumDigits(n: Int): Int = kotlin.math.abs(n).toString().sumOf { it - '0' }

    private fun reduceSingle(n: Int): Int {
        var x = kotlin.math.abs(n)
        while (x > 9) x = sumDigits(x)
        return if (x == 0) 9 else x
    }

    private fun chaldeanCompoundNote(total: Int): String = when (total) {
        1, 10, 19, 28, 37, 46 -> "Solar vibration of renewal, authority, and visible honor through independent initiative."
        5, 14, 23, 32, 41, 50 -> "Royal Star of the Lion resonance: adaptable charm, agile enterprise, and supportive alliances."
        6, 15, 24, 33, 42, 51 -> "Magnetic Venusian compound favoring creative patronage, harmony, and eloquent persuasion."
        3, 12, 21, 30, 39 -> "Crown of the Magi vibration: rising fortune after disciplined learning and synthesis."
        9, 18, 27, 36, 45 -> "Commanding Mars cadence bringing resilience, courage, and mastery through focused effort."
        7, 16, 25, 34, 43 -> "Reflective Ketu compound rewarding research, spiritual discernment, and patient verification."
        8, 17, 26, 35, 44 -> "Saturnian endurance compound demanding integrity, steady structure, and delayed greatness."
        else -> "Harmonious compound number resonating with root digit ${reduceSingle(total)}."
    }

    private fun toJson(r: NumerologyReport): String {
        val root = JSONObject()
        root.put("engine", "ank_jyotish.kt (Offline Ruleset)")
        root.put("moolank", r.moolank)
        root.put("bhagyank", r.bhagyank)
        root.put("personal_year", r.personalYear)
        root.put("chaldean", JSONObject().apply {
            put("compound", r.chaldeanTotal)
            put("root", r.chaldeanSingle)
        })
        root.put("pythagorean", JSONObject().apply {
            put("expression", r.pythagoreanExpression)
            put("soul_urge", r.pythagoreanSoulUrge)
            put("personality", r.pythagoreanPersonality)
        })
        val gridObj = JSONObject()
        (1..9).forEach { gridObj.put(it.toString(), r.loShuCounts[it] ?: 0) }
        root.put("loshu_grid", gridObj)
        root.put("missing_numbers", JSONArray(r.missingNumbers))
        root.put(
            "complete_planes",
            JSONArray(r.completedPlanes.filter { it.status == "Complete" }.map { it.name })
        )
        return root.toString(2)
    }
}
