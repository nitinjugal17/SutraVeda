package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.AnalysisFocus
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CircleMemberSnapshot
import com.nitinjugal.sutraveda.model.CircleOverviewReport
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.model.NumerologyReport
import com.nitinjugal.sutraveda.model.PairRelationshipReport
import com.nitinjugal.sutraveda.model.PairSubScore
import com.nitinjugal.sutraveda.model.RelationshipType
import kotlin.math.roundToInt

/**
 * Deterministic multi-profile synastry engine for Family (spouse, parents, children,
 * siblings, relatives), Career/Work (colleagues, managers, co-founders, clients),
 * and Social (friends) — combining Vedic Jyotish cross-chart factors with Anka
 * numerology synergy and active Vimshottari Dasha alignment.
 */
object CircleRelationshipEngine {

    private val SIGNS = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )

    private val NAKSHATRAS = listOf(
        "Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra",
        "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni",
        "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha",
        "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta",
        "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"
    )

    private val TARA_NAMES = listOf(
        "Janma (Mirror)", "Sampat (Prosperity)", "Vipat (Friction-Growth)",
        "Kshema (Safety & Care)", "Pratyak (Adjustments)", "Sadhana (Achievement)",
        "Naidhana (Transformation)", "Mitra (Friendly)", "Param Mitra (Deep Ally)"
    )

    private val TARA_SCORES = intArrayOf(72, 92, 54, 88, 58, 90, 52, 89, 95)

    // Classical planetary friendships for Numerology rulers (1=Sun .. 9=Mars)
    private val NUM_FRIENDS: Map<Int, Set<Int>> = mapOf(
        1 to setOf(1, 2, 3, 5, 9),
        2 to setOf(1, 2, 3, 5),
        3 to setOf(1, 2, 3, 5, 9),
        4 to setOf(1, 4, 5, 6, 7, 8),
        5 to setOf(1, 2, 3, 5, 6, 8),
        6 to setOf(4, 5, 6, 7, 8),
        7 to setOf(2, 4, 5, 6, 7, 9),
        8 to setOf(4, 5, 6, 7, 8),
        9 to setOf(1, 2, 3, 5, 9)
    )

    private val PLANET_FRIENDS: Map<String, Set<String>> = mapOf(
        "Sun" to setOf("Moon", "Mars", "Jupiter"),
        "Moon" to setOf("Sun", "Mercury"),
        "Mars" to setOf("Sun", "Moon", "Jupiter"),
        "Mercury" to setOf("Sun", "Venus"),
        "Jupiter" to setOf("Sun", "Moon", "Mars"),
        "Venus" to setOf("Mercury", "Saturn", "Rahu"),
        "Saturn" to setOf("Mercury", "Venus", "Rahu"),
        "Rahu" to setOf("Venus", "Saturn", "Mercury"),
        "Ketu" to setOf("Mars", "Jupiter", "Venus")
    )

    fun analyzePair(
        primary: BirthProfile,
        primaryJyotish: JyotishReport,
        primaryNum: NumerologyReport,
        member: BirthProfile,
        memberJyotish: JyotishReport,
        memberNum: NumerologyReport,
        focus: AnalysisFocus = RelationshipType.fromLabel(member.relationship).recommendedFocus
    ): PairRelationshipReport {
        val relType = RelationshipType.fromLabel(member.relationship)
        val pMoonIdx = signIndex(primaryJyotish.moonSign)
        val mMoonIdx = signIndex(memberJyotish.moonSign)
        val moonDist = ((mMoonIdx - pMoonIdx + 12) % 12) + 1 // 1..12

        val (bhakootScore, bhakootLabel) = when (moonDist) {
            1 -> 86 to "1–1 Same Moon Sign (Deep Instinct)"
            5, 9 -> 94 to "$moonDist–${14 - moonDist} Trine (Natural Harmony)"
            3, 11 -> 88 to "$moonDist–${14 - moonDist} Growth Axis (Supportive)"
            4, 10 -> 82 to "$moonDist–${14 - moonDist} Action Axis (Balanced)"
            7 -> 90 to "7–7 Mirror Axis (Magnetic Complement)"
            6, 8 -> 58 to "$moonDist–${14 - moonDist} Shadashtak (Needs Patience)"
            else -> 64 to "$moonDist–${14 - moonDist} Adjacent (Pacing Differs)"
        }

        // Nakshatra Tara Bala
        val pNak = nakIndex(primaryJyotish.janmaNakshatra)
        val mNak = nakIndex(memberJyotish.janmaNakshatra)
        val taraIdx = ((mNak - pNak + 27) % 27) % 9
        val taraName = TARA_NAMES[taraIdx]
        val taraScore = TARA_SCORES[taraIdx]

        // Lagna Axis (great for Career/Team & Partnership role clarity)
        val lagnaDist = ((memberJyotish.lagnaSignIndex - primaryJyotish.lagnaSignIndex + 12) % 12) + 1
        val lagnaScore = when (lagnaDist) {
            1, 5, 9 -> 90
            3, 7, 11 -> 86
            4, 10 -> 80
            2, 12 -> 68
            else -> 60
        }

        // Numerology Moolank & Bhagyank Synergy
        val moolankFriendly = NUM_FRIENDS[primaryNum.moolank]?.contains(memberNum.moolank) == true
        val bhagyankFriendly = NUM_FRIENDS[primaryNum.bhagyank]?.contains(memberNum.bhagyank) == true
        val numScore = when {
            primaryNum.moolank == memberNum.moolank && bhagyankFriendly -> 92
            moolankFriendly && bhagyankFriendly -> 90
            moolankFriendly || bhagyankFriendly -> 78
            else -> 62
        }
        val numLabel = when {
            moolankFriendly && bhagyankFriendly -> "Moolank ${primaryNum.moolank}–${memberNum.moolank} & Bhagyank ${primaryNum.bhagyank}–${memberNum.bhagyank} Ally"
            moolankFriendly -> "Friendly Driver (${primaryNum.moolank}–${memberNum.moolank})"
            bhagyankFriendly -> "Aligned Life Path (${primaryNum.bhagyank}–${memberNum.bhagyank})"
            else -> "Complementary Contrast (${primaryNum.moolank}–${memberNum.moolank})"
        }

        // Communication score (Mercury & 3rd sign elements)
        val pMerc = primaryJyotish.planets.firstOrNull { it.name == "Mercury" }?.signIndex ?: 0
        val mMerc = memberJyotish.planets.firstOrNull { it.name == "Mercury" }?.signIndex ?: 0
        val mercDist = ((mMerc - pMerc + 12) % 12) + 1
        val commBase = when (mercDist) {
            1, 5, 9 -> 92
            3, 7, 11 -> 87
            4, 10 -> 78
            else -> 66
        }
        val commScore = ((commBase * 0.65) + (numScore * 0.35)).roundToInt().coerceIn(45, 98)

        // Career & Execution (Sun, Saturn, 10th house sign lord harmony)
        val pSat = primaryJyotish.planets.firstOrNull { it.name == "Saturn" }?.signIndex ?: 0
        val mSat = memberJyotish.planets.firstOrNull { it.name == "Saturn" }?.signIndex ?: 0
        val satDist = ((mSat - pSat + 12) % 12) + 1
        val satAlign = if (satDist in setOf(1, 3, 5, 7, 9, 10, 11)) 88 else 68
        val careerScore = ((lagnaScore * 0.40) + (satAlign * 0.30) + (commScore * 0.30)).roundToInt().coerceIn(45, 98)

        // Wealth & Shared Goals (Jupiter + 2/11 axis + Bhagyank)
        val pJup = primaryJyotish.planets.firstOrNull { it.name == "Jupiter" }?.signIndex ?: 0
        val mJup = memberJyotish.planets.firstOrNull { it.name == "Jupiter" }?.signIndex ?: 0
        val jupDist = ((mJup - pJup + 12) % 12) + 1
        val jupBonus = if (jupDist in setOf(1, 5, 7, 9, 11)) 90 else 72
        val wealthScore = ((jupBonus * 0.45) + (numScore * 0.35) + (taraScore * 0.20)).roundToInt().coerceIn(45, 98)

        // Emotional Harmony (Moon Bhakoot + Tara + Venus)
        val pVen = primaryJyotish.planets.firstOrNull { it.name == "Venus" }?.signIndex ?: 0
        val mVen = memberJyotish.planets.firstOrNull { it.name == "Venus" }?.signIndex ?: 0
        val venDist = ((mVen - pVen + 12) % 12) + 1
        val venBonus = if (venDist in setOf(1, 3, 5, 7, 9, 11)) 90 else 70
        val emotionScore = ((bhakootScore * 0.45) + (taraScore * 0.30) + (venBonus * 0.25)).roundToInt().coerceIn(45, 98)

        // Active Dasha Timing Sync
        val pMaha = primaryJyotish.currentMahadasha
        val mMaha = memberJyotish.currentMahadasha
        val dashaFriendly = pMaha == mMaha ||
            PLANET_FRIENDS[pMaha]?.contains(mMaha) == true ||
            PLANET_FRIENDS[mMaha]?.contains(pMaha) == true
        val timingScore = if (pMaha == mMaha) 92 else if (dashaFriendly) 84 else 68

        // Weighted overall score tailored to chosen AnalysisFocus
        val overallScore = when (focus) {
            AnalysisFocus.MARRIAGE -> (emotionScore * 0.35 + commScore * 0.20 + wealthScore * 0.15 + timingScore * 0.15 + careerScore * 0.15)
            AnalysisFocus.FAMILY -> (emotionScore * 0.35 + commScore * 0.25 + wealthScore * 0.15 + timingScore * 0.15 + careerScore * 0.10)
            AnalysisFocus.CAREER -> (careerScore * 0.40 + commScore * 0.25 + wealthScore * 0.15 + timingScore * 0.15 + emotionScore * 0.05)
            AnalysisFocus.COMMUNICATION -> (commScore * 0.45 + emotionScore * 0.20 + careerScore * 0.20 + timingScore * 0.15)
            AnalysisFocus.WEALTH -> (wealthScore * 0.40 + careerScore * 0.25 + commScore * 0.15 + timingScore * 0.15 + emotionScore * 0.05)
            AnalysisFocus.TIMING -> (timingScore * 0.45 + emotionScore * 0.20 + careerScore * 0.20 + commScore * 0.15)
            AnalysisFocus.ALL_ROUND -> (emotionScore * 0.25 + commScore * 0.20 + careerScore * 0.20 + wealthScore * 0.15 + timingScore * 0.20)
        }.roundToInt().coerceIn(40, 98)

        val band = when {
            overallScore >= 86 -> "Exceptional Synergy"
            overallScore >= 76 -> "Strong Harmony"
            overallScore >= 65 -> "Balanced & Constructive"
            else -> "Growth-Oriented Match"
        }

        val pFirst = primary.fullName.substringBefore(' ').ifBlank { "You" }
        val mFirst = member.fullName.substringBefore(' ').ifBlank { member.relationship }

        val headline = when (relType) {
            RelationshipType.SPOUSE -> "$pFirst & $mFirst show $band ($overallScore/100) for love, partnership, and shared home life."
            RelationshipType.PARENT -> "$pFirst & $mFirst (${relType.label}) share $band ($overallScore/100) anchored by ${primaryJyotish.moonSign}–${memberJyotish.moonSign} Moon understanding."
            RelationshipType.CHILD -> "$pFirst & $mFirst (${relType.label}) show $band ($overallScore/100) — great cues for nurturing, study, and encouragement."
            RelationshipType.SIBLING, RelationshipType.RELATIVE -> "$pFirst & $mFirst (${relType.label}) carry $band ($overallScore/100) with supportive ${taraName.substringBefore(' ')} Tara energy."
            RelationshipType.COLLEAGUE -> "$pFirst & $mFirst (Colleague) align at $overallScore/100 ($band) for workflow, teamwork, and execution."
            RelationshipType.MANAGER -> "$pFirst & $mFirst (Manager / Mentor) score $overallScore/100 ($band) for guidance, feedback, and career growth."
            RelationshipType.BUSINESS_PARTNER -> "$pFirst & $mFirst (Co-Founder / Client) score $overallScore/100 ($band) for strategy, trust, and shared revenue."
            else -> "$pFirst & $mFirst (${relType.label}) show $band ($overallScore/100) across astrology and numerology."
        }

        val subScores = listOf(
            PairSubScore("Emotional Harmony", emotionScore, bhakootLabel),
            PairSubScore("Communication", commScore, "Mercury axis $mercDist • ${numLabel.substringBefore('&').trim()}"),
            PairSubScore("Career & Execution", careerScore, "Lagna axis $lagnaDist • Saturn sync $satAlign%"),
            PairSubScore("Wealth & Shared Goals", wealthScore, "Jupiter harmony • Bhagyank ${primaryNum.bhagyank}–${memberNum.bhagyank}"),
            PairSubScore("Current Timing Sync", timingScore, "$pMaha vs $mMaha Mahadasha")
        )

        val strengths = buildList {
            if (bhakootScore >= 82) {
                add("Moon signs (${primaryJyotish.moonSign} & ${memberJyotish.moonSign}) form a supportive $bhakootLabel — understanding feels intuitive.")
            }
            if (taraScore >= 80) {
                add("Nakshatra Tara Bala is $taraName ($taraScore/100), favoring mutual goodwill and smooth recovery after busy phases.")
            }
            if (moolankFriendly || bhagyankFriendly) {
                add("Numerology synergy: $numLabel aligns daily temperament and long-term ambitions.")
            }
            if (careerScore >= 80) {
                add("Lagna & Saturn pairing supports reliable division of roles — strong follow-through on real deadlines.")
            }
            if (dashaFriendly) {
                add("Right now, $pFirst's $pMaha Dasha and $mFirst's $mMaha Dasha cooperate smoothly — good window for joint plans.")
            }
            if (isEmpty()) {
                add("Complementary signs (${primaryJyotish.lagnaSignName} & ${memberJyotish.lagnaSignName}) bring fresh perspective — each covers what the other misses.")
            }
        }.take(4)

        val watchOuts = buildList {
            if (bhakootScore < 70) {
                add("Moon signs sit in a ${moonDist}–${14 - moonDist} rhythm: pause before reacting emotionally and state needs plainly.")
            }
            if (taraScore < 65) {
                add("Tara Bala is $taraName: double-check assumptions on timing, money, and expectations to keep trust high.")
            }
            if (commScore < 74) {
                add("Mercury communication styles differ — written recaps or calm 1-on-1 check-ins prevent misunderstandings.")
            }
            if (!dashaFriendly) {
                add("Active Dashas ($pMaha vs $mMaha) pull attention in different directions; give each other breathing room on pace.")
            }
            if (isEmpty()) {
                add("Protect strong synergy with honest check-ins whenever priorities shift during Antardasha transitions.")
            }
        }.take(3)

        val careerTip = when {
            careerScore >= 84 -> "Pair up on strategy + execution: $pFirst leads with ${primaryJyotish.lagnaSignName} instincts while $mFirst anchors with ${memberJyotish.lagnaSignName} strengths. Ideal for co-owned milestones and high-trust projects."
            careerScore >= 72 -> "Clear ownership works best. Define roles upfront and hold a brief weekly sync so ${primaryJyotish.moonSign} and ${memberJyotish.moonSign} work tempos stay locked in."
            else -> "Separate deep-focus tasks and agree on written decision criteria. $pFirst and $mFirst shine as complementary reviewers rather than overlapping on the exact same role."
        }

        val familyTip = when (relType) {
            RelationshipType.CHILD -> "Honor $mFirst's ${memberJyotish.moonSign} Moon learning style and Moolank ${memberNum.moolank} curiosity. Encouragement + consistent routines unlock confidence fastest."
            RelationshipType.PARENT -> "Support $mFirst through predictable presence and gratitude. Sharing calm time strengthens the $bhakootLabel bond."
            RelationshipType.SPOUSE -> "Nurture both emotional closeness (${primaryJyotish.moonSign}–${memberJyotish.moonSign}) and practical teamwork. Plan shared downtime around ${if (dashaFriendly) "this supportive Dasha window" else "lighter weekly schedules"}."
            else -> "Build warmth through simple shared rituals and respect each other's distinct pace (${memberJyotish.lagnaSignName} Lagna, Moolank ${memberNum.moolank})."
        }

        val timingText = "$pFirst is in $pMaha–${primaryJyotish.currentAntardasha}, while $mFirst is in $mMaha–${memberJyotish.currentAntardasha}. " +
            if (pMaha == mMaha) "Same Mahadasha ruler creates rare wavelength alignment for shared goals."
            else if (dashaFriendly) "These planetary rulers cooperate warmly — favorable for launches, family plans, or deeper collaboration."
            else "Different planetary priorities are active right now — coordinate expectations and celebrate small wins together."

        return PairRelationshipReport(
            primaryProfile = primary,
            memberProfile = member,
            relationshipType = relType,
            focus = focus,
            overallScore = overallScore,
            harmonyBand = band,
            headline = headline,
            subScores = subScores,
            strengths = strengths,
            watchOutsAndTips = watchOuts,
            careerCollaborationTip = careerTip,
            familyDynamicsTip = familyTip,
            sharedTimingSummary = timingText,
            primarySummaryLine = "${primaryJyotish.lagnaSignName} Lagna • ${primaryJyotish.moonSign} Moon • Moolank ${primaryNum.moolank}",
            memberSummaryLine = "${memberJyotish.lagnaSignName} Lagna • ${memberJyotish.moonSign} Moon • Moolank ${memberNum.moolank}",
            taraName = taraName,
            bhakootLabel = bhakootLabel,
            numerologySynergyLabel = numLabel
        )
    }

    fun analyzeCircle(
        primary: BirthProfile,
        primaryJyotish: JyotishReport,
        primaryNum: NumerologyReport,
        members: List<CircleMemberSnapshot>
    ): CircleOverviewReport {
        val pairs = members
            .filter { it.profile.id != primary.id }
            .map { m ->
                analyzePair(
                    primary = primary,
                    primaryJyotish = primaryJyotish,
                    primaryNum = primaryNum,
                    member = m.profile,
                    memberJyotish = m.jyotish,
                    memberNum = m.numerology
                )
            }
            .sortedByDescending { it.overallScore }

        val familyPairs = pairs.filter { it.relationshipType.category == "Family" }
        val careerPairs = pairs.filter { it.relationshipType.category == "Career / Work" }
        val socialPairs = pairs.filter { it.relationshipType.category == "Social" }

        val familyScore = if (familyPairs.isNotEmpty()) {
            familyPairs.map { it.overallScore }.average().roundToInt()
        } else null

        val careerScore = if (careerPairs.isNotEmpty()) {
            careerPairs.map { it.overallScore }.average().roundToInt()
        } else null

        val bestCareer = careerPairs.maxByOrNull { r ->
            r.subScores.firstOrNull { it.label.startsWith("Career") }?.score ?: r.overallScore
        } ?: pairs.maxByOrNull { r ->
            r.subScores.firstOrNull { it.label.startsWith("Career") }?.score ?: r.overallScore
        }

        val summary = buildString {
            if (pairs.isEmpty()) {
                append("No family members, friends, or colleagues saved yet. Add members in Profile → People & Circle so the Oracle can compute compatibility, family predictions, and career team synergy.")
            } else {
                append("Circle of ${pairs.size} member${if (pairs.size > 1) "s" else ""} linked to ${primary.fullName}: ")
                append("${familyPairs.size} family, ${careerPairs.size} career/work, ${socialPairs.size} social.")
                familyScore?.let { append(" Family Harmony Index: $it/100.") }
                careerScore?.let { append(" Career Team Synergy: $it/100.") }
                pairs.firstOrNull()?.let { top ->
                    append(" Strongest bond: ${top.memberProfile.fullName} (${top.relationshipType.label}, ${top.overallScore}/100).")
                }
            }
        }

        return CircleOverviewReport(
            primaryName = primary.fullName,
            totalMembers = pairs.size,
            familyCount = familyPairs.size,
            careerCount = careerPairs.size,
            socialCount = socialPairs.size,
            familyHarmonyScore = familyScore,
            careerTeamScore = careerScore,
            strongestAlly = pairs.firstOrNull(),
            bestCareerMatch = bestCareer,
            pairReports = pairs,
            summaryText = summary
        )
    }

    /**
     * Generates a rich, talkative Oracle response covering either a specific member
     * or the whole family/colleague circle.
     */
    fun buildOracleCircleAnswer(
        question: String,
        primary: BirthProfile,
        primaryJyotish: JyotishReport,
        primaryNum: NumerologyReport,
        members: List<CircleMemberSnapshot>,
        focusedMemberId: Long? = null
    ): Pair<String, String> {
        val q = question.lowercase()
        val desiredFocus = when {
            q.contains("career") || q.contains("job") || q.contains("work") || q.contains("colleague") ||
                q.contains("boss") || q.contains("manager") || q.contains("team") -> AnalysisFocus.CAREER
            q.contains("business") || q.contains("wealth") || q.contains("money") || q.contains("cofounder") ||
                q.contains("co-founder") || q.contains("client") -> AnalysisFocus.WEALTH
            q.contains("marriage") || q.contains("love") || q.contains("spouse") || q.contains("wife") ||
                q.contains("husband") || q.contains("partner") -> AnalysisFocus.MARRIAGE
            q.contains("talk") || q.contains("communicat") || q.contains("conflict") || q.contains("fight") -> AnalysisFocus.COMMUNICATION
            q.contains("timing") || q.contains("when") || q.contains("dasha") -> AnalysisFocus.TIMING
            q.contains("family") || q.contains("home") || q.contains("parent") || q.contains("mom") ||
                q.contains("dad") || q.contains("child") || q.contains("kid") || q.contains("sibling") -> AnalysisFocus.FAMILY
            else -> AnalysisFocus.ALL_ROUND
        }

        if (members.isEmpty()) {
            val disp = "No Family or Colleague Members Saved Yet\n\n" +
                "Open Profile → People & Circle to add your spouse, parents, kids, siblings, friends, colleagues, manager, or co-founders. " +
                "All profiles and readings stay 100% private and offline on your device, and once added I can answer relationship, family harmony, and career teamwork questions automatically."
            val spoke = "You have not added any family members or colleagues yet. Open the Profile tab and add someone in People and Circle. Once saved locally, I can analyze your family harmony, marriage compatibility, and career teamwork right here offline."
            return disp to spoke
        }

        // Check if user focused a member chip OR named a specific member OR named a unique relationship
        val matchedMember = focusedMemberId?.let { id -> members.firstOrNull { it.profile.id == id } }
            ?: members.firstOrNull { m ->
                val full = m.profile.fullName.lowercase()
                val first = full.substringBefore(' ')
                q.contains(full) || (first.length >= 3 && q.contains(first))
            }
            ?: matchByRoleKeyword(q, members)

        if (matchedMember != null) {
            val report = analyzePair(
                primary = primary,
                primaryJyotish = primaryJyotish,
                primaryNum = primaryNum,
                member = matchedMember.profile,
                memberJyotish = matchedMember.jyotish,
                memberNum = matchedMember.numerology,
                focus = if (desiredFocus == AnalysisFocus.ALL_ROUND) {
                    RelationshipType.fromLabel(matchedMember.profile.relationship).recommendedFocus
                } else desiredFocus
            )
            val disp = buildString {
                appendLine("${report.primaryProfile.fullName} & ${report.memberProfile.fullName} (${report.relationshipType.label})")
                appendLine("Focus: ${report.focus.label} • Score: ${report.overallScore}/100 (${report.harmonyBand})")
                appendLine("Source: Local Room DB (${if (matchedMember.isFromCache) "Cached" else "Fresh"} calc) • ${report.memberProfile.formattedDate()} • ${report.memberProfile.cityName}")
                appendLine()
                appendLine(report.headline)
                appendLine()
                appendLine("Chart Comparison")
                appendLine("• ${report.primaryProfile.fullName}: ${report.primarySummaryLine}")
                appendLine("• ${report.memberProfile.fullName}: ${report.memberSummaryLine}")
                appendLine("• Moon Bhakoot: ${report.bhakootLabel}")
                appendLine("• Tara Bala: ${report.taraName}")
                appendLine("• Numerology: ${report.numerologySynergyLabel}")
                appendLine()
                appendLine("Breakdown Scores")
                report.subScores.forEach { s ->
                    appendLine("• ${s.label}: ${s.score}/100 — ${s.insight}")
                }
                appendLine()
                appendLine("Key Strengths")
                report.strengths.forEach { appendLine("• $it") }
                appendLine()
                appendLine("Practical Guidance")
                appendLine("• Career / Work: ${report.careerCollaborationTip}")
                appendLine("• Family / Bond: ${report.familyDynamicsTip}")
                appendLine("• Shared Timing: ${report.sharedTimingSummary}")
                if (report.watchOutsAndTips.isNotEmpty()) {
                    appendLine()
                    appendLine("Watch-Outs & Easy Fixes")
                    report.watchOutsAndTips.forEach { appendLine("• $it") }
                }
            }.trim()

            val spoke = "${report.primaryProfile.fullName.substringBefore(' ')} and ${report.memberProfile.fullName.substringBefore(' ')}, as ${report.relationshipType.label}, score ${report.overallScore} out of 100 for ${report.focus.label}, which is ${report.harmonyBand}. " +
                "${report.strengths.firstOrNull().orEmpty()} " +
                "For career and teamwork: ${report.careerCollaborationTip} " +
                "For family and personal connection: ${report.familyDynamicsTip} " +
                "On timing: ${report.sharedTimingSummary}"
            return disp to OracleConversationalEngine.humanizeForSpeech(spoke)
        }

        // Whole-circle / family / team query
        val overview = analyzeCircle(primary, primaryJyotish, primaryNum, members)
        val filteredList = when (desiredFocus) {
            AnalysisFocus.CAREER, AnalysisFocus.WEALTH -> overview.pairReports.sortedByDescending { r ->
                r.subScores.firstOrNull { it.label.startsWith("Career") || it.label.startsWith("Wealth") }?.score ?: r.overallScore
            }
            AnalysisFocus.FAMILY, AnalysisFocus.MARRIAGE -> overview.pairReports.filter { it.relationshipType.category == "Family" }
                .ifEmpty { overview.pairReports }
            else -> overview.pairReports
        }

        val title = when (desiredFocus) {
            AnalysisFocus.CAREER, AnalysisFocus.WEALTH -> "Career, Colleague & Business Circle Analysis"
            AnalysisFocus.FAMILY, AnalysisFocus.MARRIAGE -> "Family Harmony & Household Prediction"
            else -> "Complete Circle Synergy (Family, Friends & Work)"
        }

        val disp = buildString {
            appendLine("$title for ${primary.fullName}")
            val profileWord = if (overview.totalMembers == 1) "saved profile" else "saved profiles"
            appendLine("Linked Circle: ${overview.totalMembers} $profileWord (private & offline)")
            appendLine()
            overview.familyHarmonyScore?.let { appendLine("• Family Harmony Index: $it/100 (${overview.familyCount} family members)") }
            overview.careerTeamScore?.let { appendLine("• Career & Team Synergy: $it/100 (${overview.careerCount} work connections)") }
            overview.strongestAlly?.let { appendLine("• Strongest Overall Bond: ${it.memberProfile.fullName} (${it.relationshipType.label}) — ${it.overallScore}/100") }
            overview.bestCareerMatch?.let { appendLine("• Top Career Collaborator: ${it.memberProfile.fullName} (${it.relationshipType.label}) — ${it.overallScore}/100") }
            appendLine()
            appendLine("Member-by-Member Breakdown")
            filteredList.forEach { r ->
                val careerPt = r.subScores.firstOrNull { it.label.startsWith("Career") }?.score ?: r.overallScore
                val emoPt = r.subScores.firstOrNull { it.label.startsWith("Emotional") }?.score ?: r.overallScore
                appendLine("• ${r.memberProfile.fullName} (${r.relationshipType.label}): ${r.overallScore}/100 [${r.harmonyBand}] — Emotion $emoPt • Career $careerPt • ${r.memberProfile.cityName}")
                appendLine("  ${if (desiredFocus == AnalysisFocus.CAREER || desiredFocus == AnalysisFocus.WEALTH) r.careerCollaborationTip else r.familyDynamicsTip}")
            }
            appendLine()
            append("Tip: Tap any member pill above the chat box (or ask by name, like \"Career synergy with ${filteredList.first().memberProfile.fullName.substringBefore(' ')}\") for a deep side-by-side breakdown.")
        }.trim()

        val spoke = buildString {
            val profileWord = if (overview.totalMembers == 1) "saved profile" else "saved profiles"
            append("Looking at your circle of ${overview.totalMembers} $profileWord for ${primary.fullName.substringBefore(' ')}. ")
            overview.familyHarmonyScore?.let { append("Your overall family harmony index is $it out of 100. ") }
            overview.careerTeamScore?.let { append("Your career and colleague synergy is $it out of 100. ") }
            overview.strongestAlly?.let {
                append("Your strongest overall bond is with ${it.memberProfile.fullName.substringBefore(' ')}, your ${it.relationshipType.label}, scoring ${it.overallScore}. ")
            }
            overview.bestCareerMatch?.let {
                if (it.memberProfile.id != overview.strongestAlly?.memberProfile?.id) {
                    append("For work and career goals, ${it.memberProfile.fullName.substringBefore(' ')} stands out as a top collaborator. ")
                }
            }
            append("Ask me about any specific person by name for their full compatibility, career role fit, and shared dasha timing.")
        }
        return disp to OracleConversationalEngine.humanizeForSpeech(spoke)
    }

    private fun matchByRoleKeyword(q: String, members: List<CircleMemberSnapshot>): CircleMemberSnapshot? {
        // Plural / group queries should analyze the entire relevant circle instead of a single member
        val groupKeywords = listOf(
            "colleagues", "coworkers", "co-workers", "teammates", "team",
            "parents", "kids", "children", "siblings", "friends", "relatives",
            "family", "household", "everyone", "circle", "all members"
        )
        if (groupKeywords.any { q.contains(it) }) return null

        val roleMatchers: List<Pair<List<String>, List<RelationshipType>>> = listOf(
            listOf("spouse", "wife", "husband", "partner") to listOf(RelationshipType.SPOUSE),
            listOf("mom", "mother", "dad", "father", "parent") to listOf(RelationshipType.PARENT),
            listOf("child", "son", "daughter", "kid") to listOf(RelationshipType.CHILD),
            listOf("sister", "brother", "sibling") to listOf(RelationshipType.SIBLING),
            listOf("boss", "manager", "mentor") to listOf(RelationshipType.MANAGER),
            listOf("cofounder", "co-founder", "client", "business partner") to listOf(RelationshipType.BUSINESS_PARTNER),
            listOf("colleague", "coworker", "co-worker", "teammate") to listOf(RelationshipType.COLLEAGUE),
            listOf("friend", "bestie", "buddy") to listOf(RelationshipType.FRIEND)
        )
        for ((keywords, types) in roleMatchers) {
            if (keywords.any { q.contains(it) }) {
                val hits = members.filter { RelationshipType.fromLabel(it.profile.relationship) in types }
                if (hits.size == 1) return hits.first()
            }
        }
        return null
    }

    fun isCircleOrRelationshipQuery(
        q: String,
        members: List<CircleMemberSnapshot>,
        focusedMemberId: Long?
    ): Boolean {
        if (focusedMemberId != null) return true
        val lower = q.lowercase()
        val circleKeywords = listOf(
            "family", "member", "colleague", "coworker", "co-worker", "team", "boss",
            "manager", "mentor", "cofounder", "co-founder", "client", "spouse", "wife",
            "husband", "parent", "mom", "mother", "dad", "father", "child", "kid", "son",
            "daughter", "sibling", "brother", "sister", "relative", "friend", "circle",
            "compatibility", "synergy", "compare", "together", "synastry", "with my"
        )
        if (circleKeywords.any { lower.contains(it) }) return true
        return members.any { m ->
            val full = m.profile.fullName.lowercase()
            val first = full.substringBefore(' ')
            lower.contains(full) || (first.length >= 3 && Regex("\\b${Regex.escape(first)}\\b").containsMatchIn(lower))
        }
    }

    private fun signIndex(name: String): Int =
        SIGNS.indexOfFirst { it.equals(name, ignoreCase = true) }.coerceAtLeast(0)

    private fun nakIndex(name: String): Int =
        NAKSHATRAS.indexOfFirst { name.contains(it, ignoreCase = true) }.coerceAtLeast(0)
}
