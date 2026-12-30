package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.JyotishReport
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * Complete classical Lal Kitab Engine (Pakka Ghar, Varshphal Annual Shift by Age,
 * Karmic Debts / Rin, Soye Hue / Sleeping Planets, Andhe Teva, Masnuyi Grahas,
 * and practical household Totka / Upay remedies for all 9 Grahas).
 */
object LalKitabEngine {

    private val PAKKA_GHAR = mapOf(
        "Sun" to 1, "Moon" to 4, "Mars" to 3, "Mercury" to 7,
        "Jupiter" to 2, "Venus" to 7, "Saturn" to 8, "Rahu" to 12, "Ketu" to 6
    )

    // Classical Lal Kitab house-rotation matrix (first 12-year cycle pattern repeated across 120 yrs)
    private val VARSHPHAL_SHIFT_BY_AGE_MOD12 = listOf(
        mapOf(1 to 1, 2 to 2, 3 to 3, 4 to 4, 5 to 5, 6 to 6, 7 to 7, 8 to 8, 9 to 9, 10 to 10, 11 to 11, 12 to 12), // Age 1,13,25...
        mapOf(1 to 4, 2 to 9, 3 to 11, 4 to 2, 5 to 6, 6 to 12, 7 to 10, 8 to 1, 9 to 5, 10 to 7, 11 to 8, 12 to 3),
        mapOf(1 to 9, 2 to 12, 3 to 10, 4 to 1, 5 to 7, 6 to 11, 7 to 8, 8 to 5, 9 to 6, 10 to 3, 11 to 4, 12 to 2),
        mapOf(1 to 10, 2 to 11, 3 to 6, 4 to 12, 5 to 8, 6 to 2, 7 to 4, 8 to 9, 9 to 1, 10 to 5, 11 to 3, 12 to 7),
        mapOf(1 to 12, 2 to 6, 3 to 7, 4 to 8, 5 to 11, 6 to 3, 7 to 5, 8 to 2, 9 to 10, 10 to 9, 11 to 1, 12 to 4),
        mapOf(1 to 8, 2 to 7, 3 to 9, 4 to 5, 5 to 2, 6 to 1, 7 to 11, 8 to 4, 9 to 3, 10 to 6, 11 to 12, 12 to 10),
        mapOf(1 to 7, 2 to 3, 3 to 1, 4 to 6, 5 to 10, 6 to 4, 7 to 12, 8 to 11, 9 to 2, 10 to 8, 11 to 9, 12 to 5),
        mapOf(1 to 5, 2 to 10, 3 to 4, 4 to 7, 5 to 12, 6 to 8, 7 to 2, 8 to 3, 9 to 11, 10 to 1, 11 to 6, 12 to 9),
        mapOf(1 to 2, 2 to 1, 3 to 5, 4 to 10, 5 to 3, 6 to 9, 7 to 6, 8 to 7, 9 to 12, 10 to 4, 11 to 11, 12 to 8),
        mapOf(1 to 6, 2 to 5, 3 to 2, 4 to 11, 5 to 4, 6 to 10, 7 to 3, 8 to 12, 9 to 7, 10 to 8, 11 to 9, 12 to 1),
        mapOf(1 to 3, 2 to 4, 3 to 12, 4 to 9, 5 to 1, 6 to 7, 7 to 9, 8 to 6, 9 to 8, 10 to 11, 11 to 2, 12 to 5),
        mapOf(1 to 11, 2 to 8, 3 to 8, 4 to 3, 5 to 9, 6 to 5, 7 to 1, 8 to 10, 9 to 4, 10 to 2, 11 to 7, 12 to 6)
    )

    data class LalKitabPlanetEntry(
        val planet: String,
        val natalHouse: Int,
        val pakkaGhar: Int,
        val varshphalHouse: Int,
        val status: String, // "Pakka Ghar Strong", "Sleeping (Soya)", "Benefic", "Watch"
        val prediction: String,
        val totkaUpay: String
    )

    data class LalKitabRinItem(
        val name: String,
        val trigger: String,
        val meaning: String,
        val upay: String
    )

    data class LalKitabReport(
        val currentAgeYears: Int,
        val tevaType: String,
        val planetEntries: List<LalKitabPlanetEntry>,
        val debtsRin: List<LalKitabRinItem>,
        val sleepingHouses: List<Int>,
        val masnuyiNotes: List<String>,
        val topThreeUpays: List<String>
    ) {
        fun toJson(): JSONObject = JSONObject().apply {
            put("current_age_years", currentAgeYears)
            put("teva_type", tevaType)
            put("sleeping_houses", JSONArray(sleepingHouses))
            put("debts_rin", JSONArray().apply {
                debtsRin.forEach { r ->
                    put(JSONObject().put("name", r.name).put("trigger", r.trigger).put("upay", r.upay))
                }
            })
            put("varshphal_planets", JSONArray().apply {
                planetEntries.forEach { e ->
                    put(JSONObject().apply {
                        put("planet", e.planet)
                        put("natal_house", e.natalHouse)
                        put("pakka_ghar", e.pakkaGhar)
                        put("varshphal_house", e.varshphalHouse)
                        put("status", e.status)
                        put("upay", e.totkaUpay)
                    })
                }
            })
            put("top_upays", JSONArray(topThreeUpays))
        }
    }

    fun analyze(profile: BirthProfile?, report: JyotishReport): LalKitabReport {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val birthYear = profile?.year ?: (currentYear - 30)
        val age = (currentYear - birthYear + 1).coerceIn(1, 120)
        val varshMap = VARSHPHAL_SHIFT_BY_AGE_MOD12[(age - 1) % 12]

        val byHouse = report.planets.groupBy { it.house }
        val byName = report.planets.associateBy { it.name }

        // Check Teva type (Andha / Ardh-Andha when Saturn in 10th or multiple enemies in 10th)
        val satH = byName["Saturn"]?.house ?: 0
        val tenCount = byHouse[10]?.size ?: 0
        val tevaType = when {
            tenCount >= 2 && satH == 10 -> "Ardh-Andha Teva (Needs active Sun/Guru warmth & charity)"
            (byHouse[2]?.size ?: 0) == 0 && (byHouse[4]?.size ?: 0) == 0 -> "Soya / Quiet Wealth Axis (Awaken H2 & H4 gently)"
            else -> "Balanced Active Teva"
        }

        // Sleeping houses (no occupant & no opposite house planet awakening it)
        val sleepingHouses = (1..12).filter { h ->
            val occ = byHouse[h].orEmpty()
            val opp = byHouse[((h + 5) % 12) + 1].orEmpty()
            occ.isEmpty() && opp.isEmpty()
        }

        // Planet entries with authentic natal phal + practical household Lal Kitab Totka
        val entries = report.planets.map { p ->
            val pakka = PAKKA_GHAR[p.name] ?: p.house
            val varshH = varshMap[p.house] ?: p.house
            val isPakka = p.house == pakka
            val isSleeping = (byHouse[((p.house + 5) % 12) + 1].isNullOrEmpty() && p.house in setOf(6, 8, 12))
            val status = when {
                isPakka -> "Pakka Ghar Strong"
                isSleeping -> "Sleeping (Soya)"
                p.house in setOf(1, 2, 4, 5, 9, 10, 11) -> "Supportive"
                else -> "Needs Totka Care"
            }
            val (pred, upay) = planetHouseGuidance(p.name, p.house)
            LalKitabPlanetEntry(p.name, p.house, pakka, varshH, status, pred, upay)
        }

        // Classical Lal Kitab Karmic Debts (Rin)
        val debts = mutableListOf<LalKitabRinItem>()
        if (byName["Venus"]?.house == 9 || byName["Rahu"]?.house == 9 || byName["Ketu"]?.house == 9 || byName["Mercury"]?.house == 9) {
            debts.add(LalKitabRinItem(
                name = "Pitru Rin (Ancestral / Father's Debt)",
                trigger = "Venus/Mercury/Rahu/Ketu influencing House 9",
                meaning = "Reminds you to honor elders, keep promises, and bring light to learning or community.",
                upay = "Collect a small coin contribution from family members and donate warm food or books at a local temple or school."
            ))
        }
        if (byName["Ketu"]?.house == 4 || byName["Rahu"]?.house == 4) {
            debts.add(LalKitabRinItem(
                name = "Matru Rin (Mother / Peace Debt)",
                trigger = "Rahu or Ketu in House 4",
                meaning = "Calls for gentle care toward mother figures, keeping home water clean, and releasing anxious hoarding.",
                upay = "Touch elders' feet with respect and offer clean drinking water/milk to those in need on Mondays."
            ))
        }
        if (byName["Sun"]?.house == 2 || byName["Moon"]?.house == 2 || byName["Rahu"]?.house == 2 || byName["Sun"]?.house == 7) {
            debts.add(LalKitabRinItem(
                name = "Stri / Family Harmony Rin",
                trigger = "Sun/Rahu touching House 2 or 7",
                meaning = "Invites tenderness, respectful speech, and keeping ego out of home conversations.",
                upay = "Share sweet porridge/kheer with family and support women's education or dignity."
            ))
        }
        if (byName["Mercury"]?.house == 1 || byName["Mercury"]?.house == 8 || byName["Moon"]?.house == 8) {
            debts.add(LalKitabRinItem(
                name = "Bhrata / Kanya Rin (Kindness Debt)",
                trigger = "Mercury/Moon in H1 or H8",
                meaning = "Rewards speaking kindly to younger siblings, children, and daughters with pure honesty.",
                upay = "Gift green fruits, stationery, or sweets to young students or sisters on Wednesdays."
            ))
        }
        if (debts.isEmpty()) {
            debts.add(LalKitabRinItem(
                name = "Clean Karmic Balance",
                trigger = "No major Lal Kitab Rin triggers active",
                meaning = "Your chart carries light ancestral obligations — keep doing small daily acts of kindness.",
                upay = "Offer fresh water to the rising Sun and feed birds or a stray animal once a week."
            ))
        }

        // Masnuyi (Artificial) Grahas from classical Lal Kitab conjunctions
        val masnuyi = mutableListOf<String>()
        if (byName["Sun"]?.house == byName["Venus"]?.house) {
            masnuyi.add("Sun + Venus together create Masnuyi Jupiter/Saturn notes — respect spouse's ideas and keep home entrance bright.")
        }
        if (byName["Sun"]?.house == byName["Saturn"]?.house) {
            masnuyi.add("Sun + Saturn together create Masnuyi Mars (Ucch) force — stay humble with elders and avoid impulsive arguments.")
        }
        if (byName["Mercury"]?.house == byName["Venus"]?.house) {
            masnuyi.add("Mercury + Venus together create Masnuyi Sun clarity — creative speech and gentle design shine brightly.")
        }
        if (byName["Jupiter"]?.house == byName["Rahu"]?.house) {
            masnuyi.add("Jupiter + Rahu remind you to verify advice carefully and keep saffron/turmeric tidy near your study area.")
        }

        val topUpays = buildList {
            debts.firstOrNull()?.let { add("${it.name}: ${it.upay}") }
            entries.firstOrNull { it.status == "Needs Totka Care" }?.let { add("${it.planet} in H${it.natalHouse}: ${it.totkaUpay}") }
            add("Varshphal (Age $age): Keep your home's East/North-East airy, water a green plant daily, and honor elders before big choices.")
        }.take(3)

        return LalKitabReport(age, tevaType, entries, debts, sleepingHouses, masnuyi, topUpays)
    }

    private fun planetHouseGuidance(planet: String, house: Int): Pair<String, String> = when (planet) {
        "Sun" -> when (house) {
            1, 5, 9, 10 -> "Natural authority and warm reputation blossom when ego stays gentle." to "Offer water to the morning Sun in a copper vessel; respect father/mentors."
            6, 7, 8, 12 -> "Energy rises best through humility, steady health habits, and clear promises." to "Keep copper/jaggery near the kitchen and avoid starting work on empty stomach."
            else -> "Steady radiance builds through consistent daily routine and generosity." to "Share wheat or jaggery gently on Sundays and keep the East window clean."
        }
        "Moon" -> when (house) {
            1, 2, 4, 9 -> "Strong intuition, caring heart, and comforting home blessings." to "Drink water from a silver cup occasionally and keep mother figures joyful."
            6, 8, 12 -> "Emotional sensitivity asks for calm sleep and tidy water spaces." to "Keep a small silver coin in your pocket and avoid wasting clean water."
            else -> "Balanced emotions grow through hydration, music, and evening journaling." to "Offer milk/rice lightly on Mondays or nourish white flowers at home."
        }
        "Mars" -> when (house) {
            1, 3, 6, 10 -> "Brave drive, strong willpower, and protective energy for your circle." to "Channel energy into brisk walking/sports and share sweet food on Tuesdays."
            4, 7, 8, 12 -> "Fiery moments ease quickly with patience, breathwork, and warm hospitality." to "Keep a small piece of sweet/honey handy and pause 5 calm breaths before replying."
            else -> "Steady courage shines brightest when protecting weaker voices kindly." to "Donate red lentils or jaggery once a month with sincere goodwill."
        }
        "Mercury" -> when (house) {
            1, 2, 4, 5, 7, 10 -> "Quick wit, smooth speech, and smart trade or learning gifts." to "Keep study notes tidy, water a Tulsi/green plant, and avoid harsh gossip."
            6, 8, 9, 12 -> "Mental restlessness clears with simple lists and honest speech." to "Feed green fodder/spinach or gift pencils to students on Wednesdays."
            else -> "Clear thinking turns ideas into steady practical gains." to "Brush teeth gently, speak softly, and keep a clean wooden desk."
        }
        "Jupiter" -> when (house) {
            1, 2, 4, 5, 9, 11 -> "Wise protection, generous luck, and loyal mentors guide big chapters." to "Apply a tiny saffron/turmeric mark on Thursdays and honor teachers."
            6, 7, 8, 10, 12 -> "Wisdom deepens through quiet gratitude and simple living." to "Keep yellow lentils/chana dal tidy and share one helpful lesson each week."
            else -> "Steady fortune grows through truthful promises and learning." to "Care for a Peepal or yellow-flowering plant gently without disturbing it."
        }
        "Venus" -> when (house) {
            1, 2, 4, 7, 12 -> "Refined grace, harmonious partnership energy, and comforting aesthetics." to "Keep fresh clothes clean, wear subtle white/cream on Fridays, respect spouse."
            6, 8, 9 -> "Relationships flourish through consistency and avoiding show-off spending." to "Share curd/white sweets with loved ones and tidy your bedroom corner."
            else -> "Creative charm invites steady warmth and gentle abundance." to "Keep surroundings fragrant and appreciate music, craft, and neatness."
        }
        "Saturn" -> when (house) {
            3, 6, 8, 10, 11 -> "Enduring karma rewards patient builders, honest work, and humble service." to "Help workers kindly, keep shoes neat, and avoid shortcuts or harsh words."
            1, 2, 4, 5, 12 -> "Slow, sturdy beginnings mature into lasting strength after effort." to "Light a gentle mustard/sesame lamp on Saturdays and keep iron tools clean."
            else -> "Disciplined timing brings calm mastery over the long run." to "Serve elders or feed crows/dogs gently on Saturdays with zero expectation."
        }
        "Rahu" -> when (house) {
            3, 6, 10, 11 -> "Inventive breakthroughs, modern reach, and fearless problem-solving." to "Keep electronics uncluttered, avoid over-promising, and tidy under the stairs."
            4, 5, 7, 8, 9, 12 -> "Sudden thoughts calm right down with clean routines and honest grounding." to "Keep a solid silver square/coin in wallet and maintain peaceful kitchen habits."
            else -> "Unconventional curiosity thrives when paired with patient verification." to "Donate barley/coconut cleanly when feeling scattered and sleep on time."
        }
        else -> when (house) { // Ketu
            1, 3, 6, 9, 12 -> "Deep intuition, sharp research, and quiet spiritual clarity." to "Feed a stray dog gently, keep nails clean, and meditate 5 minutes daily."
            2, 4, 5, 7, 8 -> "Detached honesty works wonders when paired with warm reassurance." to "Keep a small gold/brass touch on you and speak softly to elders."
            else -> "Insightful perception unfolds smoothly through calm simplicity." to "Walk barefoot on clean morning grass briefly and release stale worries."
        }
    }
}
