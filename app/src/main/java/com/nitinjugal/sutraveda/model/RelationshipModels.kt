package com.nitinjugal.sutraveda.model

/**
 * Relationship types covering Self, Family, Career/Work, and Social circles.
 */
enum class RelationshipType(
    val label: String,
    val category: String,
    val recommendedFocus: AnalysisFocus,
    val shortDescription: String
) {
    SELF("Self", "Self", AnalysisFocus.ALL_ROUND, "Primary birth chart owner"),
    SPOUSE("Spouse / Partner", "Family", AnalysisFocus.MARRIAGE, "Romantic harmony, emotional sync & shared life"),
    PARENT("Parent", "Family", AnalysisFocus.FAMILY, "Respect, care, family guidance & ancestral support"),
    CHILD("Child", "Family", AnalysisFocus.FAMILY, "Nurturing, learning style, strengths & growth timing"),
    SIBLING("Sibling", "Family", AnalysisFocus.FAMILY, "Bonding, teamwork, support & communication"),
    RELATIVE("Relative", "Family", AnalysisFocus.FAMILY, "Extended family harmony & shared milestones"),
    FRIEND("Friend", "Social", AnalysisFocus.COMMUNICATION, "Trust, energy match, fun & loyalty"),
    COLLEAGUE("Colleague", "Career / Work", AnalysisFocus.CAREER, "Daily teamwork, workflow rhythm & collaboration"),
    MANAGER("Manager / Mentor", "Career / Work", AnalysisFocus.CAREER, "Feedback style, growth support & expectations"),
    BUSINESS_PARTNER("Co-Founder / Client", "Career / Work", AnalysisFocus.WEALTH, "Decision-making, trust & wealth synergy");

    companion object {
        val MEMBER_OPTIONS: List<RelationshipType> = entries.filter { it != SELF }

        fun fromLabel(label: String): RelationshipType =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) || it.name.equals(label, ignoreCase = true) }
                ?: FRIEND

        val CATEGORIES: List<String> = listOf("All", "Family", "Career / Work", "Social")
    }
}

enum class AnalysisFocus(val id: String, val label: String) {
    ALL_ROUND("all_round", "All-Round"),
    FAMILY("family", "Family"),
    MARRIAGE("marriage", "Love & Marriage"),
    CAREER("career", "Career & Team"),
    COMMUNICATION("communication", "Communication"),
    WEALTH("wealth", "Wealth & Business"),
    TIMING("timing", "Shared Timing");

    companion object {
        fun fromId(id: String): AnalysisFocus =
            entries.firstOrNull { it.id == id } ?: ALL_ROUND
    }
}

data class CircleMemberSnapshot(
    val profile: BirthProfile,
    val jyotish: JyotishReport,
    val numerology: NumerologyReport,
    val isFromCache: Boolean = false
)

data class PairSubScore(
    val label: String,
    val score: Int,
    val insight: String
)

data class PairRelationshipReport(
    val primaryProfile: BirthProfile,
    val memberProfile: BirthProfile,
    val relationshipType: RelationshipType,
    val focus: AnalysisFocus,
    val overallScore: Int,
    val harmonyBand: String,
    val headline: String,
    val subScores: List<PairSubScore>,
    val strengths: List<String>,
    val watchOutsAndTips: List<String>,
    val careerCollaborationTip: String,
    val familyDynamicsTip: String,
    val sharedTimingSummary: String,
    val primarySummaryLine: String,
    val memberSummaryLine: String,
    val taraName: String,
    val bhakootLabel: String,
    val numerologySynergyLabel: String
)

data class CircleOverviewReport(
    val primaryName: String,
    val totalMembers: Int,
    val familyCount: Int,
    val careerCount: Int,
    val socialCount: Int,
    val familyHarmonyScore: Int?,
    val careerTeamScore: Int?,
    val strongestAlly: PairRelationshipReport?,
    val bestCareerMatch: PairRelationshipReport?,
    val pairReports: List<PairRelationshipReport>,
    val summaryText: String
)
