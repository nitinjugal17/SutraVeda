package com.nitinjugal.sutraveda.engine

import androidx.compose.runtime.compositionLocalOf

/**
 * Global Compose switch mirroring Settings → "Simple Learning Mode".
 * When ON, every screen and Oracle reading displays everyday plain-English
 * explanations beside complex Jyotisha, Parashara, Nadi, and Lal Kitab terms.
 * When OFF, the app shows concise classical Sanskrit/astrological terminology.
 */
val LocalSimpleMode = compositionLocalOf { true }

object AstroPlainGlossary {

    data class GlossaryEntry(
        val term: String,
        val plainMeaning: String
    )

    val ENTRIES: List<GlossaryEntry> = listOf(
        GlossaryEntry("Lagna", "Rising Sign — your outer personality & life starting point"),
        GlossaryEntry("Moon Sign", "Rashi — your emotional heart & daily mind"),
        GlossaryEntry("Nakshatra", "Birth Star — 1 of 27 lunar star groups shaping your instincts"),
        GlossaryEntry("Pada", "Star Quarter — fine slice (1–4) of your birth star"),
        GlossaryEntry("Mahadasha", "Major Life Chapter — multi-year planetary season"),
        GlossaryEntry("Antardasha", "Sub-Chapter — shorter season inside your major chapter"),
        GlossaryEntry("Pratyantardasha", "Mini-Chapter — focused few-month theme right now"),
        GlossaryEntry("Yogini Dasha", "36-Year Parallel Clock — cross-checks life timing"),
        GlossaryEntry("Shadbala", "6-Way Planet Strength — how strongly a planet delivers results"),
        GlossaryEntry("Rupas", "Strength Score Units — higher Rupas mean a stronger planet"),
        GlossaryEntry("Bhavabala", "12-House Power — which areas of life feel most supported"),
        GlossaryEntry("Ishta Phala", "Easy Flow Score — smooth, joyful side of a planet"),
        GlossaryEntry("Kashta Phala", "Growth Effort Score — areas asking patience & practice"),
        GlossaryEntry("Sarvashtakavarga", "337-Point House Strength — 28+ points in a house is strong"),
        GlossaryEntry("Shodhya Pinda", "Refined Timing Score — classical transit-trigger strength"),
        GlossaryEntry("Atmakaraka", "Soul Planet — highest-degree planet guiding life lessons"),
        GlossaryEntry("Amatyakaraka", "Career & Mind Planet — shapes your work & decision style"),
        GlossaryEntry("Darakaraka", "Partner Planet — describes qualities in close partnerships"),
        GlossaryEntry("Karakamsa", "Soul Chart Sign — D9 sign of your soul planet"),
        GlossaryEntry("Arudha Lagna", "Public Image Mirror — how the world sees you"),
        GlossaryEntry("Upapada Lagna", "Marriage & Bond Mirror — reflects committed partnership"),
        GlossaryEntry("Avastha", "Planet Mood/Age — how awake or resting a planet feels"),
        GlossaryEntry("Combust", "Asta — planet very close to the Sun's bright glare"),
        GlossaryEntry("Vakri", "Retrograde — appears backward; gives extra inward focus"),
        GlossaryEntry("Vargottama", "Double-Steady — same sign in both birth & D9 inner chart"),
        GlossaryEntry("Pushkara Navamsa", "Lucky Nourishing Degree — extra grace & protection"),
        GlossaryEntry("Varshphal", "Yearly Birthday Chart — rotates houses for your current age"),
        GlossaryEntry("Pakka Ghar", "Planet's Home House — permanent seat in Lal Kitab"),
        GlossaryEntry("Rin", "Family Karmic Duty — kindness reminder in Lal Kitab"),
        GlossaryEntry("Totka", "Simple Household Remedy — easy, zero-harm daily action"),
        GlossaryEntry("Sade Sati", "Saturn's 7.5-Year Growth Season — builds patience & maturity"),
        GlossaryEntry("Kuja Dosha", "Mars Energy Check — invites calm dialogue in love"),
        GlossaryEntry("Kaal Sarp", "All Planets Between Rahu & Ketu — intense, focused rise"),
        GlossaryEntry("Nadi Amsha", "1 of 150 Fine Sky Slices — 12-minute Nadi life signature"),
        GlossaryEntry("Kandam", "Nadi Life Chapter — 16 themed palm-leaf scrolls"),
        GlossaryEntry("Gochar", "Live Sky Transits — where planets are moving today"),
        GlossaryEntry("Moolank", "Driver Number — reduced sum of your birth day (1–9)"),
        GlossaryEntry("Bhagyank", "Life Path Number — reduced sum of your full birth date")
    )

    private val ANNOTATE_LIST: List<Pair<String, String>> = listOf(
        "Atmakaraka" to "soul planet",
        "Amatyakaraka" to "career planet",
        "Darakaraka" to "partner planet",
        "Karakamsa" to "soul chart sign",
        "Arudha Lagna" to "public-image mirror",
        "Upapada Lagna" to "marriage mirror",
        "Shadbala" to "6-way planet strength",
        "Bhavabala" to "house power score",
        "Sarvashtakavarga" to "337-point strength total",
        "Varshphal" to "yearly birthday chart",
        "Pakka Ghar" to "planet's home house",
        "Sade Sati" to "Saturn's 7.5-year growth lesson",
        "Vargottama" to "same sign in D1 & D9",
        "Combust" to "close to Sun's glare",
        "Vakri" to "moving backward / inward focus",
        "Nakshatra" to "birth star",
        "Mahadasha" to "major life chapter",
        "Antardasha" to "sub-chapter",
        "Pratyantardasha" to "few-month mini-chapter",
        "Yogini Dasha" to "36-year timing clock",
        "Gochar" to "today's sky transit",
        "Nadi Amsha" to "150 fine life slices",
        "Moolank" to "birth-day number",
        "Bhagyank" to "life-path number"
    )

    fun label(classical: String, plain: String, simpleMode: Boolean): String =
        if (simpleMode) "$classical ($plain)" else classical

    /**
     * Gently annotates up to [maxAnnotations] complex terms on their FIRST appearance
     * inside an Oracle reading when Simple Mode is ON — skipping any term already
     * followed immediately by a parenthetical explanation.
     */
    fun annotateFirstOccurrence(text: String, maxAnnotations: Int = 10): String {
        var result = text
        var added = 0
        for ((term, plain) in ANNOTATE_LIST) {
            if (added >= maxAnnotations) break
            // Match whole term when NOT already followed by " (" and NOT already inside parentheses "(...term...)"
            val regex = Regex("\\b${Regex.escape(term)}\\b(?!\\s*\\()")
            val match = regex.findAll(result).firstOrNull { m ->
                val before = result.substring(0, m.range.first)
                val openParens = before.count { it == '(' } - before.count { it == ')' }
                openParens <= 0
            } ?: continue
            result = result.replaceRange(match.range, "${match.value} ($plain)")
            added++
        }
        return result
    }

    fun quickMeaning(term: String): String? =
        ENTRIES.firstOrNull { it.term.equals(term.trim(), ignoreCase = true) }?.plainMeaning
}
