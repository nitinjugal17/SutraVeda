package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.engine.BirthTimeSensitivityEngine
import com.nitinjugal.sutraveda.engine.HumanizedAcharyaSynthesizer
import com.nitinjugal.sutraveda.engine.LalKitabEngine
import com.nitinjugal.sutraveda.engine.LocalRagEngine
import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.engine.OracleConversationalEngine
import com.nitinjugal.sutraveda.engine.OracleLanguage
import com.nitinjugal.sutraveda.engine.OracleLanguageEngine
import com.nitinjugal.sutraveda.engine.ParasharaProEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.OPEN_SOURCE_LLM_PRESETS
import com.nitinjugal.sutraveda.data.SeedKnowledgeBase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ParasharaLalKitabAndAcharyaTest {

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
        cityName = "Raipur"
    )

    @Test
    fun parasharaProEngine_computesFullShadbalaBhavabalaKarakasAndTimelines() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(profile)
        val pro = ParasharaProEngine.analyze(profile, sum.jyotish)

        assertEquals(7, pro.shadbala.size)
        assertEquals((1..7).toSet(), pro.shadbala.map { it.rank }.toSet())
        assertTrue(pro.shadbala.all { it.rupas > 0.0 && it.ishtaPhala in 0.0..60.0 && it.kashtaPhala in 0.0..60.0 })

        assertEquals(12, pro.bhavabala.size)
        assertTrue(pro.strongestHouse in 1..12)
        assertEquals(7, pro.charaKarakas.size)
        assertEquals(listOf("AK", "AmK", "BK", "MK", "PK", "GK", "DK"), pro.charaKarakas.map { it.code })
        assertTrue(pro.karakamsaSign.isNotBlank())
        assertTrue(pro.arudhaLagnaSign.isNotBlank())
        assertTrue(pro.upapadaLagnaSign.isNotBlank())
        assertEquals(9, pro.avasthas.size)
        assertTrue(pro.shodhyaPindas.size == 7)
        assertTrue(pro.presentChapters.isNotEmpty())
        assertTrue(pro.futureChapters.isNotEmpty())
        assertTrue(pro.toJson().getJSONArray("shadbala").length() == 7)
    }

    @Test
    fun lalKitabEngine_computesVarshphalRinSleepingAndTotkas() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(profile)
        val lal = LalKitabEngine.analyze(profile, sum.jyotish)

        assertTrue(lal.currentAgeYears in 1..120)
        assertEquals(9, lal.planetEntries.size)
        assertTrue(lal.planetEntries.all { it.natalHouse in 1..12 && it.varshphalHouse in 1..12 && it.totkaUpay.isNotBlank() })
        assertTrue(lal.debtsRin.isNotEmpty())
        assertTrue(lal.topThreeUpays.isNotEmpty())
        assertEquals(9, lal.toJson().getJSONArray("varshphal_planets").length())
    }

    @Test
    fun humanizedAcharyaSynthesizer_coversPastPresentFutureRemediesAndCleanTts() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(profile)
        val citations = LocalRagEngine.search("career dasha lal kitab", SeedKnowledgeBase.initialChunks, null)
        listOf(
            "Tell me my past, present and future",
            "Career outlook and promotion",
            "Love and marriage guidance",
            "Lal Kitab Rin and Totka remedies"
        ).forEach { q ->
            val reply = HumanizedAcharyaSynthesizer.synthesize(q, profile, sum, citations, "sutraveda.cross_domain_rag_router")
            assertTrue("Missing Past section for '$q'", reply.displayText.contains("Past —"))
            assertTrue("Missing Present section for '$q'", reply.displayText.contains("Present —"))
            assertTrue("Missing Future section for '$q'", reply.displayText.contains("Future —"))
            assertTrue("Missing Remedies section for '$q'", reply.displayText.contains("Lal Kitab"))
            assertTrue("Spoken script too short for '$q'", reply.spokenText.length > 220)
            assertFalse("Spoken text leaked D150", reply.spokenText.contains(Regex("\\bD150\\b")))
            assertFalse("Spoken text leaked °", reply.spokenText.contains("°"))
            assertFalse("Spoken text leaked →", reply.spokenText.contains("→"))
        }
    }

    @Test
    fun humanizeForSpeech_expandsVedicAbbreviationsAndStripsSymbols() {
        val raw = "🕉 D9 • H7 • P1 • SAV 337 • AK Sun 28° • 85% → BNN https://example.com"
        val spoken = OracleConversationalEngine.humanizeForSpeech(raw)
        assertTrue(spoken.contains("Navamsa chart"))
        assertTrue(spoken.contains("house 7"))
        assertTrue(spoken.contains("Pada 1"))
        assertTrue(spoken.contains("Sarvashtakavarga"))
        assertTrue(spoken.contains("Atmakaraka"))
        assertTrue(spoken.contains("degrees"))
        assertTrue(spoken.contains("percent"))
        assertTrue(spoken.contains("Bhrigu Nandi Nadi"))
        assertFalse(spoken.contains("https://"))
        assertFalse(spoken.contains("🕉"))
    }

    @Test
    fun groundedLlmBundle_andPresets_includeParasharaProLalKitabAndIndicModels() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(profile)
        val citations = LocalRagEngine.search("jupiter", SeedKnowledgeBase.initialChunks, "jyotish")
        val bundle = BirthTimeSensitivityEngine.buildGroundedLlmBundle(profile, sum.jyotish, citations, "Past present future")
        assertTrue(bundle.has("parashara_pro"))
        assertTrue(bundle.has("lal_kitab"))
        assertTrue(bundle.has("nadi_d150"))

        val models = OPEN_SOURCE_LLM_PRESETS.map { it.modelName }.toSet()
        assertTrue(models.contains("qwen2.5:7b-instruct"))
        assertTrue(models.contains("aya-expanse:8b"))
        assertTrue(OPEN_SOURCE_LLM_PRESETS.any { it.provider == "openai_compat" })
    }

    @Test
    fun regionalLanguages_includePastPresentFutureAndLalKitabDetails() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(profile)
        listOf(OracleLanguage.HINDI, OracleLanguage.ODIA_SAMBALPURI, OracleLanguage.BENGALI, OracleLanguage.KANNADA).forEach { lang ->
            val (disp, spoke) = OracleLanguageEngine.buildLocalizedReply(lang, "past present future career", profile, sum)
            assertTrue("Missing Past/Present/Future block for ${lang.id}", disp.contains("🕰️"))
            assertTrue("Spoken must strip clock emoji for ${lang.id}", !spoke.contains("🕰️"))
        }
    }
}
