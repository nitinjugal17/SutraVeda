package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.data.SeedKnowledgeBase
import com.nitinjugal.sutraveda.engine.LocalAnalysisServer
import com.nitinjugal.sutraveda.engine.LocalRagEngine
import com.nitinjugal.sutraveda.engine.LocalServerDataProvider
import com.nitinjugal.sutraveda.engine.McpToolRegistry
import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.engine.NadiAstrologyEngine
import com.nitinjugal.sutraveda.engine.VedicAstrologyEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NadiAstrologyTest {

    private val profile = BirthProfile(
        id = 1L,
        fullName = "Jugal Kishore",
        year = 1993,
        month = 12,
        day = 16,
        hour = 20,
        minute = 20,
        timezoneOffsetHours = 5.5,
        latitude = 21.2514,
        longitude = 81.6296,
        cityName = "Raipur",
        isPrimary = true
    )

    @Test
    fun nadiAmsha150_respectsCharaSthiraDwiswabhavaAndBhagaHalves() {
        assertEquals(150, NadiAstrologyEngine.NADI_AMSHA_NAMES_150.size)
        assertEquals("Vasudha", NadiAstrologyEngine.NADI_AMSHA_NAMES_150.first())
        assertEquals("Parameshwari", NadiAstrologyEngine.NADI_AMSHA_NAMES_150.last())

        // Movable (Aries = 0): 0.05° -> slot #1 Poorva; 0.15° -> slot #1 Uttara
        val ari1 = NadiAstrologyEngine.computeNadiAmsha("Lagna", 0, 0.05)
        assertEquals(1, ari1.amshaNumber)
        assertEquals("Vasudha", ari1.amshaName)
        assertTrue(ari1.bhagaHalf.startsWith("Poorva"))

        val ari2 = NadiAstrologyEngine.computeNadiAmsha("Lagna", 0, 0.15)
        assertEquals(1, ari2.amshaNumber)
        assertTrue(ari2.bhagaHalf.startsWith("Uttara"))

        // Fixed (Taurus = 1): 0.05° -> reverse #150 Parameshwari
        val tau1 = NadiAstrologyEngine.computeNadiAmsha("Lagna", 1, 0.05)
        assertEquals(150, tau1.amshaNumber)
        assertEquals("Parameshwari", tau1.amshaName)

        // Dual (Gemini = 2): 15.05° -> midpoint start #76 Sadamritamsukala; 0.05° -> #1 Vasudha
        val gemMid = NadiAstrologyEngine.computeNadiAmsha("Lagna", 2, 15.05)
        assertEquals(76, gemMid.amshaNumber)
        assertEquals("Sadamritamsukala", gemMid.amshaName)

        val gemStart = NadiAstrologyEngine.computeNadiAmsha("Lagna", 2, 0.05)
        assertEquals(1, gemStart.amshaNumber)
    }

    @Test
    fun nakshatraNadi27_andDoshaParihara_matchMuhurthaChintamani() {
        val adi = NadiAstrologyEngine.ADI_NAKSHATRAS
        val madhya = NadiAstrologyEngine.MADHYA_NAKSHATRAS
        val antya = NadiAstrologyEngine.ANTYA_NAKSHATRAS
        assertEquals(9, adi.size)
        assertEquals(9, madhya.size)
        assertEquals(9, antya.size)
        assertEquals(27, (adi + madhya + antya).size)

        // Ashwini (Adi) vs Bharani (Madhya) vs Krittika (Antya)
        assertEquals("Adi Nadi", NadiAstrologyEngine.nakshatraToNadi("Ashwini").first)
        assertEquals("Madhya Nadi", NadiAstrologyEngine.nakshatraToNadi("Bharani").first)
        assertEquals("Antya Nadi", NadiAstrologyEngine.nakshatraToNadi("Krittika").first)

        // Same Rashi, different Nakshatra cancels Nadi Dosha (Krittika Taurus + Rohini Taurus)
        val base = VedicAstrologyEngine.analyze(profile)
        val p1 = base.copy(moonSign = "Taurus", janmaNakshatra = "Krittika", janmaPada = 2)
        val p2 = base.copy(moonSign = "Taurus", janmaNakshatra = "Rohini", janmaPada = 1)
        val cancelled = NadiAstrologyEngine.checkNadiCompatibility(p1, "Partner", p2)
        assertTrue(cancelled.hasDosha)
        assertTrue(cancelled.isCancelled)
        assertEquals(8, cancelled.pointsOutOf8)

        // Different Nadi -> Full 8/8, no dosha
        val p3 = base.copy(moonSign = "Aries", janmaNakshatra = "Ashwini", janmaPada = 1)
        val clean = NadiAstrologyEngine.checkNadiCompatibility(p1, "Partner", p3)
        assertFalse(clean.hasDosha)
        assertEquals(8, clean.pointsOutOf8)
    }

    @Test
    fun fullNadiReport_oracleMcpAndServerEndpointsWorkEndToEnd() = runBlocking {
        val summary = MultiDomainOrchestrator.runAllParallel(profile)
        val report = NadiAstrologyEngine.analyze(profile, summary.jyotish)

        assertEquals(9, report.planetAmshas.size)
        assertEquals(4, report.bnnTrines.size)
        assertEquals(9, report.bnnTrines.sumOf { it.orderedPlanets.size })
        assertEquals(9, report.bnnEnclosures.size)
        assertEquals(6, report.bnnCycles.size)
        assertEquals(8, report.nakshatraNadiEvents.size)
        assertEquals(16, report.kandams16.size)
        assertEquals(108, report.thumbprintFamilies.sumOf { it.countIn108 })
        assertTrue(report.transparencyNote.contains("Vaitheeswaran Koil"))

        // Oracle query routing
        val (ans, spoken) = LocalRagEngine.answerCrossDomain(
            question = "Show my Nadi astrology D150 amsha and Bhrigu Nandi trines",
            summary = summary,
            chunks = SeedKnowledgeBase.initialChunks,
            profile = profile
        )
        assertEquals("nadi_jyotish.get_full_nadi_report", ans.toolName)
        assertTrue(ans.text.contains("Lagna D150 Nadi Amsha"))
        assertTrue(ans.text.contains("Bhrigu Nandi Nadi"))
        assertTrue(spoken.contains("Nadi Amsha"))

        // MCP tool dispatch
        val mcp = McpToolRegistry.invokeLocal("nadi_jyotish.get_full_nadi_report", summary, profile = profile)
        assertTrue(mcp.responseJson.contains("lagna_d150"))
        assertTrue(mcp.responseJson.contains("bnn_trines"))

        // Embedded HTTP /api/nadi endpoint
        val server = LocalAnalysisServer(
            object : LocalServerDataProvider {
                override fun getProfile() = profile
                override fun getSummary() = summary
                override fun getKnowledgeChunkCount() = SeedKnowledgeBase.initialChunks.size
                override fun getChatMessageCount() = 0
                override fun getVoiceStatusText() = "Ready"
                override suspend fun runFullAnalysis(
                    overrideProfile: BirthProfile?,
                    palmWidthRatio: Float?,
                    palmFingerRatio: Float?,
                    faceUpperRatio: Float?,
                    faceMiddleRatio: Float?,
                    faceLowerRatio: Float?
                ) = summary
                override suspend fun searchRag(query: String, domain: String?) =
                    LocalRagEngine.search(query, SeedKnowledgeBase.initialChunks, domain)
                override suspend fun answerChat(question: String) = JSONObject()
            }
        )
        try {
            server.start(preferredPort = 18775, bindLan = false)
            val resp = server.callLoopback("GET", "/api/nadi")
            assertEquals(200, resp.statusCode)
            val json = JSONObject(resp.responseBody)
            assertEquals(16, json.getInt("kandams_count"))
            assertTrue(json.has("lagna_d150"))
            assertTrue(json.has("nakshatra_nadi_events"))
        } finally {
            server.stop()
        }
    }
}
