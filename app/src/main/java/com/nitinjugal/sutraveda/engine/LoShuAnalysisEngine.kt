package com.nitinjugal.sutraveda.engine

import kotlin.math.abs

data class LoShuCellDetail(
    val digit: Int,
    val row: Int,
    val col: Int,
    val planet: String,
    val element: String,
    val direction: String,
    val frequency: Int,
    val presenceLabel: String, // "Missing", "Balanced", "Strong", "Excess"
    val coreMeaning: String,
    val repetitionNote: String,
    val colorHint: String,
    val habitRemedy: String,
    val mantraOrFocus: String,
    val crystalAlternative: String
)

data class LoShuPlaneAnalysis(
    val name: String,
    val numbers: List<Int>,
    val axisType: String, // "Horizontal", "Vertical", "Diagonal"
    val status: String,   // "Complete", "Partial", "Missing"
    val presentDigits: List<Int>,
    val missingDigits: List<Int>,
    val coreMeaning: String,
    val missingImpact: String,
    val balancingAction: String
)

data class LoShuKuaResult(
    val kuaNumber: Int,
    val isMale: Boolean,
    val group: String, // "East Group" or "West Group"
    val element: String,
    val luckyDirections: List<String>,
    val formulaStep: String
)

data class LoShuElementBalance(
    val element: String,
    val digits: List<Int>,
    val count: Int,
    val status: String // "Deficient", "Balanced", "Strong"
)

data class LoShuCalculationBreakdown(
    val fullName: String,
    val dobFormatted: String,
    val rawDigits: List<Int>,
    val driverFormula: String,
    val moolank: Int,
    val conductorFormula: String,
    val bhagyank: Int,
    val includedExtrasNote: String,
    val counts: Map<Int, Int>,
    val kua: LoShuKuaResult,
    val cells: List<LoShuCellDetail>,
    val planes: List<LoShuPlaneAnalysis>,
    val missingDigits: List<Int>,
    val repeatedDigits: List<Int>,
    val elementBalances: List<LoShuElementBalance>,
    val completenessPct: Int
)

/**
 * Pure deterministic Lo Shu 3x3 magic square calculator with step-by-step formulas,
 * Kua number & direction pairing, 8-plane (Arrow) missing analysis, five-element
 * balance, and practical remedial suggestions.
 */
object LoShuAnalysisEngine {

    val GRID_LAYOUT: List<List<Int>> = listOf(
        listOf(4, 9, 2),
        listOf(3, 5, 7),
        listOf(8, 1, 6)
    )

    private data class DigitMeta(
        val row: Int,
        val col: Int,
        val planet: String,
        val element: String,
        val direction: String,
        val core: String,
        val color: String,
        val habit: String,
        val mantra: String,
        val crystal: String
    )

    private val DIGIT_META: Map<Int, DigitMeta> = mapOf(
        4 to DigitMeta(
            0, 0, "Rahu", "Wood", "South-East",
            "Order, practical discipline, wealth planning, and systems thinking.",
            "Soft green / natural teak",
            "Keep your workspace decluttered and break big projects into dated checklists.",
            "Clarity through steady structure and mindful routine.",
            "Green Aventurine or wooden desk charm"
        ),
        9 to DigitMeta(
            0, 1, "Mars (Mangala)", "Fire", "South",
            "Fame, recognition, idealism, courage, and humanitarian drive.",
            "Warm red / terracotta",
            "Commit to brisk daily movement and complete one act of service each week.",
            "Channel inner fire into constructive courage.",
            "Carnelian or copper band accent"
        ),
        2 to DigitMeta(
            0, 2, "Moon (Chandra)", "Earth", "South-West",
            "Relationships, emotional sensitivity, diplomacy, and intuition.",
            "Cream / pearl white",
            "Journal reflections before sleep, stay well-hydrated, and honor close bonds.",
            "Steady empathy without absorbing external tension.",
            "Moonstone or silver ring accent"
        ),
        3 to DigitMeta(
            1, 0, "Jupiter (Guru)", "Wood", "East",
            "Wisdom, creative expression, teaching, planning, and growth.",
            "Yellow / saffron",
            "Block dedicated morning study time and share one helpful insight weekly.",
            "Om Brim Brihaspataye Namah (or mindful learning intention).",
            "Citrine or sandalwood beads"
        ),
        5 to DigitMeta(
            1, 1, "Mercury (Budha)", "Earth", "Center",
            "Balance, adaptability, communication, mental agility, and equilibrium.",
            "Emerald green / ochre",
            "Practice 5 minutes of alternate-nostril breathing and keep a small plant nearby.",
            "Centered calm amidst changing plans.",
            "Green Fluorite or brass center accent"
        ),
        7 to DigitMeta(
            1, 2, "Ketu", "Metal", "West",
            "Introspection, research, spiritual depth, intuition, and discernment.",
            "Silver / off-white",
            "Schedule quiet tech-free solitude daily and read contemplative philosophy.",
            "Trust quiet insight backed by careful observation.",
            "Clear Quartz or steel/silver watch"
        ),
        8 to DigitMeta(
            2, 0, "Saturn (Shani)", "Earth", "North-East",
            "Knowledge, patience, endurance, karma mastery, and property stability.",
            "Deep indigo / earthy beige",
            "Track finances in a weekly ledger and build long-term habits patiently.",
            "Consistent effort outlasts temporary setbacks.",
            "Amethyst or lapis lazuli stone"
        ),
        1 to DigitMeta(
            2, 1, "Sun (Surya)", "Water", "North",
            "Career direction, self-expression, communication, and leadership spark.",
            "Royal blue / warm gold",
            "Get morning sunlight, drink water from a copper cup, and speak ideas clearly.",
            "I articulate my purpose with calm confidence.",
            "Sunstone or blue sapphire-toned glass"
        ),
        6 to DigitMeta(
            2, 2, "Venus (Shukra)", "Metal", "North-West",
            "Harmony, family stewardship, aesthetics, luxury, and helpful mentors.",
            "Metallic gold / white",
            "Maintain tidy living spaces, listen to uplifting music, and thank mentors.",
            "Grace and gratitude attract enduring support.",
            "Rose Quartz or gold/brass metallic accent"
        )
    )

    private data class PlaneSpec(
        val name: String,
        val numbers: List<Int>,
        val axisType: String,
        val meaning: String,
        val missingImpact: String,
        val balancingAction: String
    )

    private val PLANE_SPECS = listOf(
        PlaneSpec(
            "Mental Plane", listOf(4, 9, 2), "Horizontal",
            "Sharp memory, conceptual agility, and structured analytical intellect.",
            "May scatter focus under pressure or overlook fine planning details.",
            "Anchor ideas on paper with numbered priorities and morning recall notes."
        ),
        PlaneSpec(
            "Emotional Plane", listOf(3, 5, 7), "Horizontal",
            "Rich empathy, heart intelligence, balanced intuition, and creativity.",
            "Can feel either overly guarded or swing rapidly between logic and feeling.",
            "Pair daily breathwork with creative journaling to bridge head and heart."
        ),
        PlaneSpec(
            "Practical Plane", listOf(8, 1, 6), "Horizontal",
            "Grounded execution, business acumen, stewardship, and material steadiness.",
            "Great ideas may stall before tangible implementation or budgeting.",
            "Break every goal into weekly deliverables and review finances every Sunday."
        ),
        PlaneSpec(
            "Thought Plane", listOf(4, 3, 8), "Vertical",
            "Strategic foresight, disciplined planning, and architectural thinking.",
            "Tendency to react spontaneously instead of mapping multi-step timelines.",
            "Draft a 90-day roadmap before launching major commitments."
        ),
        PlaneSpec(
            "Will Plane", listOf(9, 5, 1), "Vertical",
            "Persistent determination, self-starting resilience, and bounce-back grit.",
            "Motivation may fluctuate when obstacles linger without quick wins.",
            "Build momentum via non-negotiable 20-minute daily streak commitments."
        ),
        PlaneSpec(
            "Action Plane", listOf(2, 7, 6), "Vertical",
            "Decisive follow-through, physical stamina, and kinetic momentum.",
            "Over-deliberation or hesitation may delay timely action.",
            "Apply the 2-minute start rule and pair plans with light daily exercise."
        ),
        PlaneSpec(
            "Golden Yog (Raj Yoga)", listOf(4, 5, 6), "Diagonal",
            "Classic prosperity alignment linking discipline, balance, and patronage.",
            "Not complete in grid — success grows steadily through self-built systems.",
            "Cultivate Wood (planning), Earth (calm center), and Metal (craft/order)."
        ),
        PlaneSpec(
            "Silver Yog (Raj Yoga)", listOf(2, 5, 8), "Diagonal",
            "Property stability, grounded intuition, and patient long-horizon wealth.",
            "Not complete — build asset stability gradually with consistent savings.",
            "Strengthen Earth balance: regular routines, gratitude, and steady investing."
        )
    )

    fun calculate(
        fullName: String,
        day: Int,
        month: Int,
        year: Int,
        isMale: Boolean = true,
        includeKuaInGrid: Boolean = false
    ): LoShuCalculationBreakdown {
        val safeDay = day.coerceIn(1, 31)
        val safeMonth = month.coerceIn(1, 12)
        val safeYear = year.coerceIn(1900, 2100)

        val dobStr = String.format(java.util.Locale.US, "%02d%02d%04d", safeDay, safeMonth, safeYear)
        val rawDigits = dobStr.map { it - '0' }.filter { it in 1..9 }

        val moolank = reduceSingle(safeDay)
        val driverFormula = if (safeDay > 9) {
            val dParts = safeDay.toString().map { it.toString() }.joinToString(" + ")
            "$safeDay → $dParts = ${sumDigits(safeDay)}" + if (sumDigits(safeDay) > 9) " → $moolank" else ""
        } else {
            "$safeDay (single digit Driver)"
        }

        val dobSum = sumDigits(safeDay) + sumDigits(safeMonth) + sumDigits(safeYear)
        val bhagyank = reduceSingle(dobSum)
        val conductorFormula = "$safeDay + $safeMonth + $safeYear digits = $dobSum → $bhagyank"

        val kua = computeKua(safeYear, isMale)

        val counts = mutableMapOf<Int, Int>().apply {
            for (d in 1..9) put(d, 0)
        }
        rawDigits.forEach { d -> counts[d] = (counts[d] ?: 0) + 1 }
        val extras = mutableListOf<String>()
        if (safeDay > 9) {
            counts[moolank] = (counts[moolank] ?: 0) + 1
            extras.add("Driver $moolank")
        }
        counts[bhagyank] = (counts[bhagyank] ?: 0) + 1
        extras.add("Conductor $bhagyank")
        if (includeKuaInGrid) {
            counts[kua.kuaNumber] = (counts[kua.kuaNumber] ?: 0) + 1
            extras.add("Kua ${kua.kuaNumber}")
        }

        val cells = (1..9).map { d ->
            val meta = DIGIT_META.getValue(d)
            val freq = counts[d] ?: 0
            val presence = when (freq) {
                0 -> "Missing"
                1 -> "Balanced"
                2 -> "Strong"
                else -> "Excess"
            }
            LoShuCellDetail(
                digit = d,
                row = meta.row,
                col = meta.col,
                planet = meta.planet,
                element = meta.element,
                direction = meta.direction,
                frequency = freq,
                presenceLabel = presence,
                coreMeaning = meta.core,
                repetitionNote = repetitionMessage(d, freq),
                colorHint = meta.color,
                habitRemedy = meta.habit,
                mantraOrFocus = meta.mantra,
                crystalAlternative = meta.crystal
            )
        }

        val planes = PLANE_SPECS.map { spec ->
            val present = spec.numbers.filter { (counts[it] ?: 0) > 0 }
            val missing = spec.numbers.filter { (counts[it] ?: 0) == 0 }
            val status = when (present.size) {
                3 -> "Complete"
                2 -> "Partial"
                else -> "Missing"
            }
            LoShuPlaneAnalysis(
                name = spec.name,
                numbers = spec.numbers,
                axisType = spec.axisType,
                status = status,
                presentDigits = present,
                missingDigits = missing,
                coreMeaning = spec.meaning,
                missingImpact = spec.missingImpact,
                balancingAction = spec.balancingAction
            )
        }

        val missingDigits = (1..9).filter { (counts[it] ?: 0) == 0 }
        val repeatedDigits = (1..9).filter { (counts[it] ?: 0) >= 2 }
        val completenessPct = (((9 - missingDigits.size) / 9f) * 100f).toInt()

        val elementBalances = listOf(
            "Wood" to listOf(3, 4),
            "Fire" to listOf(9),
            "Earth" to listOf(2, 5, 8),
            "Metal" to listOf(6, 7),
            "Water" to listOf(1)
        ).map { (elem, digits) ->
            val sum = digits.sumOf { counts[it] ?: 0 }
            val st = when {
                sum == 0 -> "Deficient"
                sum <= digits.size -> "Balanced"
                else -> "Strong"
            }
            LoShuElementBalance(elem, digits, sum, st)
        }

        return LoShuCalculationBreakdown(
            fullName = fullName.ifBlank { "Seeker" },
            dobFormatted = String.format(java.util.Locale.US, "%02d-%02d-%04d", safeDay, safeMonth, safeYear),
            rawDigits = rawDigits,
            driverFormula = driverFormula,
            moolank = moolank,
            conductorFormula = conductorFormula,
            bhagyank = bhagyank,
            includedExtrasNote = "Includes DOB digits + ${extras.joinToString(" + ")}",
            counts = counts.toMap(),
            kua = kua,
            cells = cells,
            planes = planes,
            missingDigits = missingDigits,
            repeatedDigits = repeatedDigits,
            elementBalances = elementBalances,
            completenessPct = completenessPct
        )
    }

    private fun computeKua(year: Int, isMale: Boolean): LoShuKuaResult {
        val yearSum = sumDigits(year)
        val reducedYear = reduceSingle(yearSum)
        val raw = if (isMale) {
            reduceSingle(11 - reducedYear)
        } else {
            reduceSingle(reducedYear + 4)
        }
        val kua = when {
            isMale && raw == 5 -> 2
            !isMale && raw == 5 -> 8
            else -> raw
        }
        val isEastGroup = kua in setOf(1, 3, 4, 9)
        val directions = if (isEastGroup) {
            listOf("North", "South", "East", "South-East")
        } else {
            listOf("West", "North-West", "South-West", "North-East")
        }
        val formula = if (isMale) {
            "Year $year digits sum $yearSum → $reducedYear → 11 − $reducedYear = $kua"
        } else {
            "Year $year digits sum $yearSum → $reducedYear → $reducedYear + 4 = $kua"
        }
        return LoShuKuaResult(
            kuaNumber = kua,
            isMale = isMale,
            group = if (isEastGroup) "East Group" else "West Group",
            element = DIGIT_META.getValue(kua).element,
            luckyDirections = directions,
            formulaStep = formula
        )
    }

    private fun repetitionMessage(digit: Int, freq: Int): String = when (freq) {
        0 -> "Digit $digit is absent from your chart — intentionally nurture its quality using the remedy below."
        1 -> "Single balanced $digit expresses clean, focused energy without excess."
        2 -> "Double $digit ($digit$digit) amplifies its gift into a prominent personality strength."
        else -> "Repeated $digit (×$freq) signals intense energy — channel it mindfully to avoid overdrive."
    }

    private fun sumDigits(n: Int): Int = abs(n).toString().sumOf { it - '0' }

    private fun reduceSingle(n: Int): Int {
        var x = abs(n)
        while (x > 9) x = sumDigits(x)
        return if (x == 0) 9 else x
    }
}
