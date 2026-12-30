package com.nitinjugal.sutraveda

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nitinjugal.sutraveda.data.SeedKnowledgeBase
import com.nitinjugal.sutraveda.data.SutraDatabase
import com.nitinjugal.sutraveda.data.SutraRepository
import com.nitinjugal.sutraveda.engine.CircleRelationshipEngine
import com.nitinjugal.sutraveda.engine.LocalRagEngine
import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.engine.NumerologyEngine
import com.nitinjugal.sutraveda.engine.VedicAstrologyEngine
import com.nitinjugal.sutraveda.model.AnalysisFocus
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CircleMemberSnapshot
import com.nitinjugal.sutraveda.model.RelationshipType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomCircleAndSynastryTest {

    private lateinit var db: SutraDatabase
    private lateinit var repo: SutraRepository

    private val primaryProfile = BirthProfile(
        fullName = "Arjun Sharma",
        year = 1994,
        month = 8,
        day = 15,
        hour = 6,
        minute = 45,
        timezoneOffsetHours = 5.5,
        latitude = 28.6139,
        longitude = 77.2090,
        cityName = "New Delhi"
    )

    private val spouseProfile = BirthProfile(
        id = 0L,
        fullName = "Priya Verma",
        year = 1996,
        month = 3,
        day = 22,
        hour = 11,
        minute = 15,
        timezoneOffsetHours = 5.5,
        latitude = 19.0760,
        longitude = 72.8777,
        cityName = "Mumbai",
        relationship = RelationshipType.SPOUSE.label,
        relationshipCategory = RelationshipType.SPOUSE.category,
        notes = "Partner"
    )

    private val colleagueProfile = BirthProfile(
        id = 0L,
        fullName = "Rohan Mehta",
        year = 1991,
        month = 11,
        day = 5,
        hour = 14,
        minute = 30,
        timezoneOffsetHours = 5.5,
        latitude = 12.9716,
        longitude = 77.5946,
        cityName = "Bengaluru",
        relationship = RelationshipType.COLLEAGUE.label,
        relationshipCategory = RelationshipType.COLLEAGUE.category,
        notes = "Tech Lead"
    )

    private val managerProfile = BirthProfile(
        id = 0L,
        fullName = "Kavita Nair",
        year = 1983,
        month = 7,
        day = 10,
        hour = 8,
        minute = 20,
        timezoneOffsetHours = 5.5,
        latitude = 13.0827,
        longitude = 80.2707,
        cityName = "Chennai",
        relationship = RelationshipType.MANAGER.label,
        relationshipCategory = RelationshipType.MANAGER.category,
        notes = "VP Engineering"
    )

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SutraDatabase::class.java
        ).allowMainThreadQueries().build()
        repo = SutraRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roomRepository_persistsMultiProfilesCachedCalcsAndCascadeDeletes() = runTest {
        repo.ensureSeeded()
        assertTrue(db.knowledgeDao().getChunkCount() > 0)

        val pId = repo.saveProfile(primaryProfile)
        val sId = repo.saveMemberProfile(spouseProfile)
        val cId = repo.saveMemberProfile(colleagueProfile)
        assertEquals(3, db.birthProfileDao().getProfileCount())

        val primary = repo.getProfileById(pId)!!
        val spouse = repo.getProfileById(sId)!!
        val colleague = repo.getProfileById(cId)!!
        assertTrue(primary.isPrimary)
        assertFalse(spouse.isPrimary)

        val pSummary = MultiDomainOrchestrator.runAllParallel(primary)
        val sSummary = MultiDomainOrchestrator.runAllParallel(spouse)
        repo.cacheCalculation(primary, pSummary)
        repo.cacheCalculation(spouse, sSummary)
        assertEquals(2, db.cachedCalculationDao().getCacheCount())

        val cachedSpouse = repo.getCachedCalculation(sId)
        assertNotNull(cachedSpouse)
        assertEquals(sSummary.jyotish.moonSign, cachedSpouse!!.moonSign)
        assertEquals(spouse.signatureKey(), cachedSpouse.profileSignature)

        // Save relationship analysis for spouse
        val pair = CircleRelationshipEngine.analyzePair(
            primary = primary,
            primaryJyotish = pSummary.jyotish,
            primaryNum = pSummary.numerology,
            member = spouse,
            memberJyotish = sSummary.jyotish,
            memberNum = sSummary.numerology,
            focus = AnalysisFocus.MARRIAGE
        )
        repo.saveRelationshipAnalysis(pair)
        assertEquals(1, db.relationshipAnalysisDao().getAnalysisCount())

        // Re-saving same pair + focus should replace cleanly (unique index)
        repo.saveRelationshipAnalysis(pair.copy(overallScore = 91))
        assertEquals(1, db.relationshipAnalysisDao().getAnalysisCount())
        assertEquals(
            91,
            db.relationshipAnalysisDao().getAnalysis(pId, sId, AnalysisFocus.MARRIAGE.id)?.overallScore
        )

        // Switch primary profile to spouse and verify flag exclusivity
        repo.switchPrimaryProfile(sId)
        assertTrue(repo.getProfileById(sId)!!.isPrimary)
        assertFalse(repo.getProfileById(pId)!!.isPrimary)

        // Delete colleague and verify remaining count
        assertTrue(repo.deleteMemberProfile(colleague.id))
        assertNull(repo.getProfileById(cId))
        assertEquals(2, db.birthProfileDao().getProfileCount())

        // Delete spouse (current primary) -> cascades cache + analysis and promotes remaining profile
        assertTrue(repo.deleteMemberProfile(sId))
        assertEquals(1, db.birthProfileDao().getProfileCount())
        assertEquals(1, db.cachedCalculationDao().getCacheCount())
        assertEquals(0, db.relationshipAnalysisDao().getAnalysisCount())
        assertTrue(repo.getProfileById(pId)!!.isPrimary)

        // Cannot delete the last remaining profile
        assertFalse(repo.deleteMemberProfile(pId))
    }

    @Test
    fun circleEngine_andOracle_handleFamilyColleaguesAndCareerFocus() = runTest {
        val pSum = MultiDomainOrchestrator.runAllParallel(primaryProfile)
        val savedPrimary = primaryProfile.copy(id = 1L, isPrimary = true)
        val members = listOf(
            spouseProfile.copy(id = 2L),
            colleagueProfile.copy(id = 3L),
            managerProfile.copy(id = 4L)
        ).map { m ->
            CircleMemberSnapshot(
                profile = m,
                jyotish = VedicAstrologyEngine.analyze(m),
                numerology = NumerologyEngine.analyze(m),
                isFromCache = true
            )
        }

        val overview = CircleRelationshipEngine.analyzeCircle(
            primary = savedPrimary,
            primaryJyotish = pSum.jyotish,
            primaryNum = pSum.numerology,
            members = members
        )
        assertEquals(3, overview.totalMembers)
        assertEquals(1, overview.familyCount)
        assertEquals(2, overview.careerCount)
        assertNotNull(overview.familyHarmonyScore)
        assertNotNull(overview.careerTeamScore)
        assertNotNull(overview.strongestAlly)
        assertNotNull(overview.bestCareerMatch)

        // Whole-family query routed to circle oracle
        val (famAns, famSpoken) = LocalRagEngine.answerCrossDomain(
            question = "Give my complete family prediction and household harmony",
            summary = pSum,
            chunks = SeedKnowledgeBase.initialChunks,
            profile = savedPrimary,
            circleMembers = members
        )
        assertEquals("sutraveda.circle_relationship_oracle", famAns.toolName)
        assertTrue(famAns.text.contains("Family Harmony Index"))
        assertTrue(famAns.text.contains("Priya Verma"))
        assertTrue(famSpoken.contains("family harmony", ignoreCase = true))

        // Colleague / team career query routed to circle oracle
        val (workAns, _) = LocalRagEngine.answerCrossDomain(
            question = "Analyze my career synergy with colleagues and team",
            summary = pSum,
            chunks = SeedKnowledgeBase.initialChunks,
            profile = savedPrimary,
            circleMembers = members
        )
        assertEquals("sutraveda.circle_relationship_oracle", workAns.toolName)
        assertTrue(workAns.text.contains("Career & Team Synergy"))
        assertTrue(workAns.text.contains("Rohan Mehta"))
        assertTrue(workAns.text.contains("Kavita Nair"))

        // Focused member query uses specific member ID
        val (pairAns, _) = LocalRagEngine.answerCrossDomain(
            question = "Career & teamwork tips",
            summary = pSum,
            chunks = SeedKnowledgeBase.initialChunks,
            profile = savedPrimary,
            circleMembers = members,
            focusedMemberId = 3L
        )
        assertEquals("sutraveda.circle_relationship_oracle", pairAns.toolName)
        assertTrue(pairAns.text.contains("Rohan Mehta"))
        assertTrue(pairAns.text.contains("Colleague"))
        assertTrue(pairAns.text.contains("Career / Work:"))

        // Personal non-circle query stays on standard engine
        val (personalAns, _) = LocalRagEngine.answerCrossDomain(
            question = "Ashtakavarga 337 points",
            summary = pSum,
            chunks = SeedKnowledgeBase.initialChunks,
            profile = savedPrimary,
            circleMembers = members
        )
        assertEquals("openjyotish.get_ashtakavarga_337", personalAns.toolName)
    }
}
