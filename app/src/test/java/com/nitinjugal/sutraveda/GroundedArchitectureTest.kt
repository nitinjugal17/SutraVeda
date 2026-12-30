package com.nitinjugal.sutraveda

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nitinjugal.sutraveda.data.KnowledgeChunkEntity
import com.nitinjugal.sutraveda.data.SeedKnowledgeBase
import com.nitinjugal.sutraveda.data.SutraDatabase
import com.nitinjugal.sutraveda.data.SutraRepository
import com.nitinjugal.sutraveda.engine.BirthTimeSensitivityEngine
import com.nitinjugal.sutraveda.engine.CircleRelationshipEngine
import com.nitinjugal.sutraveda.engine.LocalAnalysisServer
import com.nitinjugal.sutraveda.engine.LocalRagEngine
import com.nitinjugal.sutraveda.engine.LocalServerDataProvider
import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.engine.NumerologyEngine
import com.nitinjugal.sutraveda.engine.PythonOrchestratorExporter
import com.nitinjugal.sutraveda.engine.VedicAstrologyEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CircleMemberSnapshot
import com.nitinjugal.sutraveda.model.LocalBridgeConfig
import com.nitinjugal.sutraveda.model.RelationshipType
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GroundedArchitectureTest {

    private lateinit var db: SutraDatabase
    private lateinit var repo: SutraRepository

    private val primaryProfile = BirthProfile(
        id = 1L,
        fullName = "Arjun Sharma",
        year = 1994,
        month = 8,
        day = 15,
        hour = 6,
        minute = 45,
        timezoneOffsetHours = 5.5,
        latitude = 28.6139,
        longitude = 77.2090,
        cityName = "New Delhi",
        isPrimary = true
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
    fun repository_incrementallySeedsQaCorpusAndImportsJsonlWithMetadata() = runTest {
        // Simulate an older DB containing just one custom chunk
        db.knowledgeDao().insertChunks(
            listOf(
                KnowledgeChunkEntity(
                    domain = "jyotish",
                    sourceTitle = "My Western Note",
                    tags = "sun tropical leo",
                    content = "Western tropical note for comparison only.",
                    isUserImported = true,
                    ayanamsha = "Tropical Reference",
                    chartSystem = "Tropical",
                    sourceDataset = "Personal Note"
                )
            )
        )

        repo.ensureSeeded()
        val all = repo.getAllChunksSnapshot()
        assertTrue(all.any { it.sourceTitle == "My Western Note" })
        assertTrue(all.any { it.sourceDataset == "OurNakshatra Core QA" })
        assertTrue(all.size >= SeedKnowledgeBase.initialChunks.size + 1)

        // Import OurNakshatra-style JSONL Q&A pairs
        val jsonl = """
            {"question":"What is Lagna?","answer":"The sidereal sign rising on the eastern horizon at birth."}
            {"instruction":"What is Vimshottari cycle length?","response":"120 years governed by 9 Grahas."}
        """.trimIndent()
        val added = repo.indexDocument(
            domain = "jyotish",
            title = "OurNakshatra Import",
            content = jsonl,
            ayanamsha = "Lahiri / Chitrapaksha",
            chartSystem = "Sidereal Whole-Sign",
            sourceDataset = "Imported QA Dataset"
        )
        assertEquals(2, added)

        val chunksAfter = repo.getAllChunksSnapshot()
        // Metadata filtering prevents Tropical notes from mixing into Lahiri RAG retrieval
        val lahiriOnly = LocalRagEngine.search(
            query = "tropical sun lagna",
            chunks = chunksAfter,
            domainFilter = "jyotish",
            ayanamshaFilter = "Lahiri / Chitrapaksha"
        )
        assertTrue(lahiriOnly.isNotEmpty())
        assertTrue(lahiriOnly.all { it.ayanamsha == "Lahiri / Chitrapaksha" })

        val tropicalOnly = LocalRagEngine.search(
            query = "tropical sun",
            chunks = chunksAfter,
            domainFilter = "jyotish",
            ayanamshaFilter = "Tropical Reference"
        )
        assertEquals(1, tropicalOnly.size)
        assertEquals("Tropical Reference", tropicalOnly.first().ayanamsha)
    }

    @Test
    fun groundedLlmBundle_andLocalServerEndpoints_exposeFullHybridStack() = runBlocking {
        val spouse = BirthProfile(
            id = 2L,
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
            relationshipCategory = RelationshipType.SPOUSE.category
        )
        val summary = MultiDomainOrchestrator.runAllParallel(primaryProfile)
        val citations = LocalRagEngine.search("nakshatra exaltation combustion", SeedKnowledgeBase.initialChunks, "jyotish")
        val bundle = BirthTimeSensitivityEngine.buildGroundedLlmBundle(
            profile = primaryProfile,
            report = summary.jyotish,
            citations = citations,
            question = "Explain my Nakshatra and birth-time stability"
        )
        assertTrue(bundle.getString("strict_system_prompt").contains("Lahiri"))
        assertTrue(bundle.getJSONObject("astronomical_facts").getJSONArray("planets").length() == 9)
        assertTrue(bundle.getJSONObject("birth_time_sensitivity").has("margins"))
        assertTrue(bundle.getJSONArray("retrieved_rules").length() > 0)
        assertTrue(
            bundle.getJSONArray("retrieved_rules").getJSONObject(0).has("ayanamsha") &&
                bundle.getJSONArray("retrieved_rules").getJSONObject(0).has("chart_system")
        )
        assertTrue(bundle.getString("research_confounding_disclaimer").contains("survivorship bias"))

        val circleOverview = CircleRelationshipEngine.analyzeCircle(
            primary = primaryProfile,
            primaryJyotish = summary.jyotish,
            primaryNum = summary.numerology,
            members = listOf(
                CircleMemberSnapshot(spouse, VedicAstrologyEngine.analyze(spouse), NumerologyEngine.analyze(spouse))
            )
        )

        val server = LocalAnalysisServer(
            object : LocalServerDataProvider {
                override fun getProfile() = primaryProfile
                override fun getSummary() = summary
                override fun getKnowledgeChunkCount() = SeedKnowledgeBase.initialChunks.size
                override fun getChatMessageCount() = 1
                override fun getVoiceStatusText() = "Ready"
                override fun getAllProfiles() = listOf(primaryProfile, spouse)
                override fun getCircleOverview() = circleOverview
                override suspend fun runFullAnalysis(
                    overrideProfile: BirthProfile?,
                    palmWidthRatio: Float?,
                    palmFingerRatio: Float?,
                    faceUpperRatio: Float?,
                    faceMiddleRatio: Float?,
                    faceLowerRatio: Float?
                ) = summary
                override suspend fun searchRag(query: String, domain: String?) =
                    LocalRagEngine.search(query, SeedKnowledgeBase.initialChunks, domain, topKPerDomain = 3)
                override suspend fun answerChat(question: String) = JSONObject().put("answer", "ok")
            }
        )
        try {
            server.start(preferredPort = 18771, bindLan = false)
            val bundleResp = server.callLoopback("GET", "/api/bundle?q=nakshatra")
            assertEquals(200, bundleResp.statusCode)
            val bJson = JSONObject(bundleResp.responseBody)
            assertTrue(bJson.has("strict_system_prompt"))
            assertTrue(bJson.has("birth_time_sensitivity"))

            val profilesResp = server.callLoopback("GET", "/api/profiles")
            assertEquals(200, profilesResp.statusCode)
            assertEquals(2, JSONObject(profilesResp.responseBody).getInt("count"))

            val circleResp = server.callLoopback("GET", "/api/circle")
            assertEquals(200, circleResp.statusCode)
            assertEquals(1, JSONObject(circleResp.responseBody).getInt("total_members"))

            val ragResp = server.callLoopback("GET", "/api/rag/search?q=exaltation&ayanamsha=Lahiri")
            assertEquals(200, ragResp.statusCode)
            val firstHit = JSONObject(ragResp.responseBody).getJSONArray("results").getJSONObject(0)
            assertEquals("Lahiri / Chitrapaksha", firstHit.getString("ayanamsha"))
            assertEquals("Sidereal Whole-Sign", firstHit.getString("chart_system"))
        } finally {
            server.stop()
        }

        val py = PythonOrchestratorExporter.buildScript(primaryProfile, LocalBridgeConfig())
        assertTrue(py.contains("STRICT_SYSTEM_PROMPT"))
        assertTrue(py.contains("load_ournakshatra_jsonl"))
        assertTrue(py.contains("check_birth_time_sensitivity"))
        assertTrue(py.contains("\"\$and\""))
        assertTrue(py.contains("Lahiri / Chitrapaksha"))
    }
}
