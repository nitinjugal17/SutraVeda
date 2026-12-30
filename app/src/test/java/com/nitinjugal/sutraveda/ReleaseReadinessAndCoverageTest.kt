package com.nitinjugal.sutraveda

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nitinjugal.sutraveda.data.SeedKnowledgeBase
import com.nitinjugal.sutraveda.data.SutraDatabase
import com.nitinjugal.sutraveda.data.SutraRepository
import com.nitinjugal.sutraveda.engine.AshtakavargaEngine
import com.nitinjugal.sutraveda.engine.BirthTimeSensitivityEngine
import com.nitinjugal.sutraveda.engine.CircleRelationshipEngine
import com.nitinjugal.sutraveda.engine.DashaCalendarExporter
import com.nitinjugal.sutraveda.engine.DashaLifeEventsEngine
import com.nitinjugal.sutraveda.engine.GeocodingClient
import com.nitinjugal.sutraveda.engine.HolisticAstrologyEngine
import com.nitinjugal.sutraveda.engine.LocalAnalysisServer
import com.nitinjugal.sutraveda.engine.LocalLanBridgeClient
import com.nitinjugal.sutraveda.engine.LocalRagEngine
import com.nitinjugal.sutraveda.engine.LocalServerDataProvider
import com.nitinjugal.sutraveda.engine.LoShuAnalysisEngine
import com.nitinjugal.sutraveda.engine.McpToolRegistry
import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.engine.NadiAstrologyEngine
import com.nitinjugal.sutraveda.engine.NumerologyEngine
import com.nitinjugal.sutraveda.engine.OracleConversationalEngine
import com.nitinjugal.sutraveda.engine.PalmAndFaceVisionEngine
import com.nitinjugal.sutraveda.engine.VargaReferenceData
import com.nitinjugal.sutraveda.engine.VedicAstrologyEngine
import com.nitinjugal.sutraveda.engine.VedicExtendedEngine
import com.nitinjugal.sutraveda.model.AnalysisFocus
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CircleMemberSnapshot
import com.nitinjugal.sutraveda.model.LocalBridgeConfig
import com.nitinjugal.sutraveda.model.OfflineCityGazetteer
import com.nitinjugal.sutraveda.model.RelationshipType
import com.nitinjugal.sutraveda.notifications.DashaReminderScheduler
import com.nitinjugal.sutraveda.ui.SutraViewModel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class ReleaseReadinessAndCoverageTest {

    private val delhi = BirthProfile(
        id = 1L, fullName = "Arjun Sharma", year = 1994, month = 8, day = 15,
        hour = 6, minute = 45, timezoneOffsetHours = 5.5,
        latitude = 28.6139, longitude = 77.2090, cityName = "New Delhi", isPrimary = true
    )

    private val sydney = BirthProfile(
        id = 2L, fullName = "Maya Rao", year = 2000, month = 2, day = 29,
        hour = 23, minute = 59, timezoneOffsetHours = 10.0,
        latitude = -33.8688, longitude = 151.2093, cityName = "Sydney",
        relationship = RelationshipType.SPOUSE.label, relationshipCategory = RelationshipType.SPOUSE.category
    )

    private val nyc = BirthProfile(
        id = 3L, fullName = "Vikram Das", year = 1988, month = 1, day = 1,
        hour = 0, minute = 0, timezoneOffsetHours = -5.0,
        latitude = 40.7128, longitude = -74.0060, cityName = "New York",
        relationship = RelationshipType.COLLEAGUE.label, relationshipCategory = RelationshipType.COLLEAGUE.category
    )

    @Test
    fun germanCommaDecimalLocale_neverCrashesOrCorruptsJsonOrVectors() = runTest {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            val summary = MultiDomainOrchestrator.runAllParallel(delhi)
            val conv = BirthTimeSensitivityEngine.buildConventionsAndFactsJson(delhi, summary.jyotish)
            assertTrue(conv.getJSONObject("ephemeris_conventions").getDouble("ayanamsha_deg") > 20.0)

            val bundle = BirthTimeSensitivityEngine.buildGroundedLlmBundle(
                delhi, summary.jyotish,
                LocalRagEngine.search("jupiter", SeedKnowledgeBase.initialChunks, "jyotish")
            )
            assertTrue(bundle.getJSONObject("astronomical_facts").getDouble("lagna_degree") >= 0.0)

            val nadiJson = NadiAstrologyEngine.analyze(delhi, summary.jyotish).toJson()
            assertTrue(nadiJson.getJSONObject("lagna_d150").getDouble("degree_in_sign") >= 0.0)

            val vecJson = LocalRagEngine.computeLocalEmbeddingJson("Saturn Mahadasha Leo Lagna")
            assertTrue("Embedding JSON must use dot decimals, got: $vecJson", vecJson.contains("."))
            assertFalse("Embedding JSON must not contain malformed decimal commas", Regex("\\d,\\d").containsMatchIn(vecJson))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun edgeCaseBirthProfiles_leapYearSouthernHemisphereAndNegativeTzComputeCleanly() = runTest {
        listOf(delhi, sydney, nyc).forEach { p ->
            val sum = MultiDomainOrchestrator.runAllParallel(p)
            assertEquals(9, sum.jyotish.planets.size)
            assertEquals(337, AshtakavargaEngine.compute(sum.jyotish.planets, sum.jyotish.lagnaSignIndex).grandTotal)
            assertTrue(sum.jyotish.lagnaSignIndex in 0..11)
            assertTrue(sum.numerology.moolank in 1..9)
            assertTrue(sum.numerology.bhagyank in 1..9)
            assertEquals(21, sum.palmistry.handLandmarks21.size)
            assertEquals(478, sum.faceReading.landmarks478.size)

            val nadi = NadiAstrologyEngine.analyze(p, sum.jyotish)
            assertEquals(16, nadi.kandams16.size)
            assertEquals(8, nadi.nakshatraNadiEvents.size)

            val sens = BirthTimeSensitivityEngine.analyze(p, sum.jyotish)
            assertEquals(5, sens.metrics.size)

            val hol = HolisticAstrologyEngine.analyzeAll(p, sum.jyotish, sum.numerology)
            assertEquals(6, hol.lifeScenarios.size)
            assertEquals(16, hol.traditionBranches.size)
        }
    }

    @Test
    fun allMcpTools_andNullSummaryPath_returnValidJsonRpc() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(delhi)
        assertEquals(10, McpToolRegistry.availableTools.size)
        McpToolRegistry.availableTools.forEach { tool ->
            val rec = McpToolRegistry.invokeLocal(tool.name, sum, profile = delhi)
            assertTrue("Tool ${tool.name} failed", rec.responseJson.contains("\"jsonrpc\": \"2.0\""))
            val errRec = McpToolRegistry.invokeLocal(tool.name, null, profile = delhi)
            assertTrue(errRec.responseJson.contains("No active birth profile"))
        }
    }

    @Test
    fun localAnalysisServer_handlesEveryRouteAndErrorStatus() = runBlocking {
        val sum = MultiDomainOrchestrator.runAllParallel(delhi)
        val server = LocalAnalysisServer(object : LocalServerDataProvider {
            override fun getProfile() = delhi
            override fun getSummary() = sum
            override fun getKnowledgeChunkCount() = SeedKnowledgeBase.initialChunks.size
            override fun getChatMessageCount() = 3
            override fun getVoiceStatusText() = "Ready"
            override fun getAllProfiles() = listOf(delhi, sydney)
            override suspend fun runFullAnalysis(
                overrideProfile: BirthProfile?, palmWidthRatio: Float?, palmFingerRatio: Float?,
                faceUpperRatio: Float?, faceMiddleRatio: Float?, faceLowerRatio: Float?
            ) = sum
            override suspend fun searchRag(query: String, domain: String?) =
                LocalRagEngine.search(query, SeedKnowledgeBase.initialChunks, domain)
            override suspend fun answerChat(question: String) = JSONObject().put("answer", "ok")
        })
        try {
            // Stopped state returns 0 cleanly
            assertEquals(0, server.callLoopback("GET", "/api/status").statusCode)

            server.start(preferredPort = 18779, bindLan = false)
            assertEquals(200, server.callLoopback("GET", "/health").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/report").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/jyotish").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/numerology").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/palmistry").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/face").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/mcp/tools").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/nadi").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/bundle?q=career").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/sensitivity").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/conventions").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/profiles").statusCode)
            assertEquals(200, server.callLoopback("GET", "/api/circle").statusCode)
            assertEquals(200, server.callLoopback("POST", "/api/mcp/call", """{"jsonrpc":"2.0","id":2,"method":"tools/list"}""").statusCode)
            assertEquals(200, server.callLoopback("POST", "/api/analyze", """{"fullName":"Test User","year":1999,"month":5,"day":5}""").statusCode)
            assertEquals(204, server.callLoopback("OPTIONS", "/api/status").statusCode)
            assertEquals(400, server.callLoopback("POST", "/api/analyze", "{not valid json").statusCode)
            assertEquals(400, server.callLoopback("POST", "/api/chat", """{"question":""}""").statusCode)
            assertEquals(404, server.callLoopback("GET", "/api/vargas/D999").statusCode)
            assertEquals(405, server.callLoopback("DELETE", "/api/status").statusCode)
            server.clearLogs()
            assertTrue(server.state.value.logs.isEmpty())
        } finally {
            server.stop()
        }
    }

    @Test
    fun citationSerialization_andOracleIntents_andNadiBoundaries_coverAllBranches() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(delhi)
        val hits = LocalRagEngine.search("jupiter", SeedKnowledgeBase.initialChunks, "jyotish")
        val json = SutraViewModel.serializeCitations(hits)
        val parsed = SutraViewModel.parseCitations(json)
        assertEquals(hits.size, parsed.size)
        assertEquals(hits.first().ayanamsha, parsed.first().ayanamsha)
        assertTrue(SutraViewModel.parseCitations("not-json").isEmpty())

        // Cover every Oracle conversational intent
        listOf(
            "Wealth and money flow",
            "Lo Shu missing remedies",
            "Palm and mount synergy",
            "Face reading explained",
            "Health and remedies",
            "My active Dasha period",
            "General life guidance"
        ).forEach { q ->
            val (ans, spoke) = LocalRagEngine.answerCrossDomain(q, sum, SeedKnowledgeBase.initialChunks, profile = delhi)
            assertTrue(ans.text.isNotBlank())
            assertTrue(spoke.isNotBlank())
        }

        // Empty query / empty corpus paths
        assertTrue(LocalRagEngine.search("", SeedKnowledgeBase.initialChunks).isEmpty())
        assertTrue(LocalRagEngine.search("jupiter", emptyList()).isEmpty())
        val (noSumAns, _) = LocalRagEngine.answerCrossDomain("Hi", null, SeedKnowledgeBase.initialChunks)
        assertTrue(noSumAns.text.contains("knowledge base is ready"))

        // Sweep all 12 signs x key arcminute boundaries for D150 Nadi Amsha
        for (sign in 0..11) {
            listOf(0.0, 0.09, 0.11, 0.2, 14.99, 15.0, 29.99).forEach { deg ->
                val a = NadiAstrologyEngine.computeNadiAmsha("Test", sign, deg)
                assertTrue(a.amshaNumber in 1..150)
                assertTrue(a.amshaName.isNotBlank())
            }
        }

        // Non-cancelled Nadi Dosha (same Nadi, different Rashi, different Nakshatra)
        val base = VedicAstrologyEngine.analyze(delhi)
        val p1 = base.copy(moonSign = "Aries", janmaNakshatra = "Ashwini", janmaPada = 1)
        val p2 = base.copy(moonSign = "Gemini", janmaNakshatra = "Ardra", janmaPada = 2)
        val dosha = NadiAstrologyEngine.checkNadiCompatibility(p1, "Test", p2)
        assertTrue(dosha.hasDosha && !dosha.isCancelled && dosha.pointsOutOf8 == 0)

        // Same Nakshatra, different Rashis cancels Nadi Dosha
        val k1 = base.copy(moonSign = "Aries", janmaNakshatra = "Krittika", janmaPada = 1)
        val k2 = base.copy(moonSign = "Taurus", janmaNakshatra = "Krittika", janmaPada = 2)
        assertTrue(NadiAstrologyEngine.checkNadiCompatibility(k1, "Test", k2).isCancelled)

        // All nail shapes/tints/lunulas + Lo Shu female Kua
        listOf("Square / Broad", "Long / Oval", "Round / Fan", "Short / Almond").forEach { sh ->
            assertTrue(HolisticAstrologyEngine.analyzeNails(sh, "Pale / Light", "Subtle Half-Moons").headline.isNotBlank())
        }
        val femaleLoShu = LoShuAnalysisEngine.calculate("Maya", 29, 2, 2000, isMale = false, includeKuaInGrid = true)
        assertTrue(femaleLoShu.kua.kuaNumber in 1..9)

        // Disabled LAN bridge fails gracefully without network
        val disabled = LocalBridgeConfig(bridgeEnabled = false, ollamaBaseUrl = "invalid-url")
        assertEquals(null, LocalLanBridgeClient.fetchOllamaEmbedding(disabled, "test"))
        assertEquals(null, LocalLanBridgeClient.generateOllamaSynthesis(disabled, "sys", "usr"))
        assertEquals(null, LocalLanBridgeClient.callRemoteMcpTool(disabled, "{}"))

        // Circle pairwise across ALL RelationshipType options and AnalysisFocus values
        val mSum = MultiDomainOrchestrator.runAllParallel(sydney)
        RelationshipType.MEMBER_OPTIONS.forEach { rel ->
            val mem = sydney.copy(relationship = rel.label, relationshipCategory = rel.category)
            AnalysisFocus.entries.forEach { focus ->
                val pair = CircleRelationshipEngine.analyzePair(delhi, sum.jyotish, sum.numerology, mem, mSum.jyotish, mSum.numerology, focus)
                assertTrue(pair.overallScore in 40..98)
            }
        }
        // Empty circle Oracle message
        val (emptyAns, _) = CircleRelationshipEngine.buildOracleCircleAnswer("family", delhi, sum.jyotish, sum.numerology, emptyList())
        assertTrue(emptyAns.contains("No Family or Colleague Members"))

        // DashaCalendarExporter + Notification channel API-safe check
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        DashaReminderScheduler.ensureChannel(ctx)
        val events = DashaCalendarExporter.extractUpcomingEvents(sum.jyotish, includePratyantar = false, limit = 5)
        assertTrue(events.isNotEmpty())
        assertNotNull(DashaCalendarExporter.buildIcsContent(events, "Arjun", 3))
        assertTrue(OfflineCityGazetteer.searchOffline("Raipur").isNotEmpty())
        assertTrue(GeocodingClient.osmTileUrl(21.25, 81.63, 8).contains("/8/"))
    }

    @Test
    fun roomMigrations_2to3to4_preserveExistingUserProfileAndChunks() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.nanoTime()}.db"
        val dbFile: File = ctx.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create legacy v2 schema via raw SQLite
        val raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        raw.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `birth_profiles` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `fullName` TEXT NOT NULL,
                `year` INTEGER NOT NULL,
                `month` INTEGER NOT NULL,
                `day` INTEGER NOT NULL,
                `hour` INTEGER NOT NULL,
                `minute` INTEGER NOT NULL,
                `timezoneOffsetHours` REAL NOT NULL,
                `latitude` REAL NOT NULL,
                `longitude` REAL NOT NULL,
                `cityName` TEXT NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        raw.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `knowledge_chunks` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `domain` TEXT NOT NULL,
                `sourceTitle` TEXT NOT NULL,
                `tags` TEXT NOT NULL,
                `content` TEXT NOT NULL,
                `isUserImported` INTEGER NOT NULL,
                `folderPath` TEXT NOT NULL,
                `vectorJson` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        raw.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `chat_messages` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `isUser` INTEGER NOT NULL,
                `text` TEXT NOT NULL,
                `spokenText` TEXT NOT NULL,
                `modeLabel` TEXT NOT NULL,
                `citationsJson` TEXT NOT NULL,
                `activeToolName` TEXT,
                `timestamp` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        raw.execSQL("INSERT INTO birth_profiles VALUES (1, 'Legacy User', 1990, 5, 10, 8, 30, 5.5, 28.6139, 77.2090, 'Delhi', 1000)")
        raw.execSQL("INSERT INTO knowledge_chunks VALUES (1, 'jyotish', 'Legacy Note', 'test', 'Keep me safe', 1, '/kb/jyotish/', '[]', 1000)")
        raw.version = 2
        raw.close()

        val migrated = Room.databaseBuilder(ctx, SutraDatabase::class.java, dbName)
            .addMigrations(SutraDatabase.MIGRATION_2_3, SutraDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = SutraRepository(migrated)
            repo.ensureSeeded()
            val p = repo.getProfileById(1L)
            assertNotNull(p)
            assertEquals("Legacy User", p!!.fullName)
            assertEquals("Self", p.relationship)
            assertTrue(p.isPrimary)
            val chunks = repo.getAllChunksSnapshot()
            assertTrue(chunks.any { it.sourceTitle == "Legacy Note" && it.ayanamsha == "Lahiri / Chitrapaksha" })
            assertTrue(chunks.size >= SeedKnowledgeBase.initialChunks.size + 1)
        } finally {
            migrated.close()
            dbFile.delete()
        }
    }
}
