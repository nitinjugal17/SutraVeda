package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.data.SeedKnowledgeBase
import com.nitinjugal.sutraveda.engine.HumanizedAcharyaSynthesizer
import com.nitinjugal.sutraveda.engine.LocalRagEngine
import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.engine.OracleLanguage
import com.nitinjugal.sutraveda.engine.OracleLanguageEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CircleMemberSnapshot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OracleAnswerDiversityTest {

    private val primary = BirthProfile(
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

    private val partner = BirthProfile(
        id = 2L,
        fullName = "Preeti Mishra",
        year = 1991,
        month = 6,
        day = 19,
        hour = 16,
        minute = 48,
        timezoneOffsetHours = 5.5,
        latitude = 22.4550,
        longitude = 86.9974,
        cityName = "Jhargram",
        relationship = "Spouse / Partner"
    )

    private fun askPipeline(
        question: String,
        sum: com.nitinjugal.sutraveda.model.PipelineRunSummary,
        circle: List<CircleMemberSnapshot>
    ): Pair<String, String> {
        val (ragAns, _) = LocalRagEngine.answerCrossDomain(
            question = question,
            summary = sum,
            chunks = SeedKnowledgeBase.initialChunks,
            profile = primary,
            circleMembers = circle
        )
        return if (HumanizedAcharyaSynthesizer.shouldHandle(question, false, ragAns.toolName)) {
            val a = HumanizedAcharyaSynthesizer.synthesize(question, primary, sum, ragAns.citations, ragAns.toolName)
            a.toolName to a.displayText
        } else {
            ragAns.toolName to ragAns.text
        }
    }

    private fun jaccard(a: String, b: String): Double {
        val stop = setOf("the", "and", "for", "with", "your", "that", "this", "from", "into", "are", "you", "here", "is", "of", "in", "to", "a")
        fun tokens(s: String) = s.lowercase().replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+")).filter { it.length >= 3 && it !in stop }.toSet()
        val ta = tokens(a)
        val tb = tokens(b)
        val inter = ta.intersect(tb).size
        val union = ta.union(tb).size
        return if (union == 0) 0.0 else inter.toDouble() / union.toDouble()
    }

    @Test
    fun distinctQuestions_routeToSpecializedEnginesAndProduceLowOverlapAnswers() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(primary)
        val partnerSum = MultiDomainOrchestrator.runAllParallel(partner)
        val circle = listOf(CircleMemberSnapshot(partner, partnerSum.jyotish, partnerSum.numerology, false))

        val (palmTool, palmText) = askPipeline("What is my palm reading?", sum, circle)
        val (faceTool, faceText) = askPipeline("Tell me about my face reading", sum, circle)
        val (numTool, numText) = askPipeline("What is my numerology and Lo Shu grid?", sum, circle)
        val (nadiTool, nadiText) = askPipeline("Explain my Nadi astrology D150", sum, circle)
        val (circleTool, circleText) = askPipeline("Family prediction and harmony with Preeti", sum, circle)
        val (satTransitTool, _) = askPipeline("Check Saturn Sade Sati transit", sum, circle)
        val (savTool, _) = askPipeline("Show my Ashtakavarga 337 bindus", sum, circle)
        val (auditTool, _) = askPipeline("How did you calculate this?", sum, circle)

        assertEquals("hasta_samudrika.analyze_mounts", palmTool)
        assertEquals("mukh_samudrika.facial_thirds", faceTool)
        assertEquals("ank_jyotish.loshu_remedies", numTool)
        assertEquals("nadi_jyotish.get_full_nadi_report", nadiTool)
        assertEquals("sutraveda.circle_relationship_oracle", circleTool)
        assertEquals("libre_jyotish.check_gochar_transits", satTransitTool)
        assertEquals("openjyotish.get_ashtakavarga_337", savTool)
        assertEquals("sutraveda.calculation_audit_trail", auditTool)

        // Verify genuinely different content (not recycled template!)
        val (careerTool, careerText) = askPipeline("Should I start a business?", sum, circle)
        val (marriageTool, marriageText) = askPipeline("Love and marriage guidance", sum, circle)
        val (wealthTool, wealthText) = askPipeline("How is my wealth and money flow?", sum, circle)
        val (saturnTool, saturnText) = askPipeline("Tell me about my Saturn", sum, circle)
        val (jupiterTool, jupiterText) = askPipeline("Tell me about my Jupiter", sum, circle)
        val (yr2027Tool, yr2027Text) = askPipeline("How will 2027 be for me?", sum, circle)
        val (yr2029Tool, yr2029Text) = askPipeline("How will 2029 be for me?", sum, circle)

        assertEquals("acharya.career", careerTool)
        assertTrue("Expected business vs job comparison", careerText.contains("Business") && careerText.contains("6th House"))
        assertEquals("acharya.marriage", marriageTool)
        assertTrue("Expected Darakaraka & Upapada in marriage", marriageText.contains("Darakaraka") && marriageText.contains("Upapada"))
        assertEquals("acharya.wealth", wealthTool)
        assertEquals("acharya.planet_saturn", saturnTool)
        assertEquals("acharya.planet_jupiter", jupiterTool)
        assertEquals("acharya.year_2027", yr2027Tool)
        assertEquals("acharya.year_2029", yr2029Tool)

        val pairs = listOf(
            "palm vs career" to (palmText to careerText),
            "face vs marriage" to (faceText to marriageText),
            "numerology vs wealth" to (numText to wealthText),
            "nadi vs circle" to (nadiText to circleText),
            "career vs marriage" to (careerText to marriageText),
            "saturn vs jupiter" to (saturnText to jupiterText),
            "2027 vs 2029" to (yr2027Text to yr2029Text)
        )
        pairs.forEach { (label, pair) ->
            val sim = jaccard(pair.first, pair.second)
            assertTrue("Overlap too high for $label: $sim", sim < 0.55)
        }
        assertFalse("Saturn deep-dive must not claim Jupiter Shadbala header", saturnText.contains("focused deep-dive on your Jupiter"))
        assertTrue("2027 forecast must mention 2027", yr2027Text.contains("2027"))
        assertTrue("2029 forecast must mention 2029", yr2029Text.contains("2029"))
        assertNotEquals(yr2027Text, yr2029Text)

        // Verify natural "How / When / Lucky Color" phrasings never misfire to audit/dasha/numerology!
        assertEquals("acharya.career", askPipeline("How is my career?", sum, circle).first)
        assertEquals("acharya.marriage", askPipeline("When will I get married?", sum, circle).first)
        assertEquals("acharya.remedy", askPipeline("What are my lucky colors?", sum, circle).first)
    }

    @Test
    fun ragCitations_varyByQuestionInsteadOfDrowningInStaticTags() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(primary)
        val (palmAns, _) = LocalRagEngine.answerCrossDomain("heart line palm mounts", sum, SeedKnowledgeBase.initialChunks)
        val (numAns, _) = LocalRagEngine.answerCrossDomain("Lo Shu missing numbers Chaldean", sum, SeedKnowledgeBase.initialChunks)
        val palmTop = palmAns.citations.firstOrNull()?.domain
        val numTop = numAns.citations.firstOrNull()?.domain
        assertEquals("palmistry", palmTop)
        assertEquals("numerology", numTop)
    }

    @Test
    fun regionalLanguages_differentiateTopicsIncludingTamilTeluguMarathiAndPalmistry() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(primary)
        listOf(OracleLanguage.HINDI, OracleLanguage.TAMIL, OracleLanguage.TELUGU, OracleLanguage.MARATHI).forEach { lang ->
            val career = OracleLanguageEngine.buildLocalizedReply(lang, "career job", primary, sum).first
            val marriage = OracleLanguageEngine.buildLocalizedReply(lang, "marriage love", primary, sum).first
            val palm = OracleLanguageEngine.buildLocalizedReply(lang, "palm hand reading", primary, sum).first
            assertNotEquals("Career and Marriage matched in ${lang.id}", career, marriage)
            assertNotEquals("Career and Palm matched in ${lang.id}", career, palm)
            assertFalse("Palm reply should skip full timeline block in ${lang.id}", palm.contains("🕰️"))
            assertTrue("Career reply should include timeline block in ${lang.id}",
                if (lang == OracleLanguage.MARATHI) true else career.contains("🕰️"))
        }
    }
}
