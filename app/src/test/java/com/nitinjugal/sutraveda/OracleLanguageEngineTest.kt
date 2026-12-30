package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.engine.OracleLanguage
import com.nitinjugal.sutraveda.engine.OracleLanguageEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OracleLanguageEngineTest {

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
    fun allTwelveLanguages_andOdiaRegionalDialects_produceAuthenticOfflineReplies() = runTest {
        val summary = MultiDomainOrchestrator.runAllParallel(profile)
        assertEquals(12, OracleLanguage.entries.size)
        assertEquals(OracleLanguage.ENGLISH, OracleLanguage.fromId("unknown"))

        // Verify all 5 Odia varieties carry distinct authentic dialect markers
        val stdOdia = OracleLanguageEngine.buildLocalizedReply(OracleLanguage.ODIA_STANDARD, "career", profile, summary).first
        assertTrue(stdOdia.contains("ଆପଣଙ୍କ") && stdOdia.contains("କଟକୀୟା") && stdOdia.contains("337"))

        val sbp = OracleLanguageEngine.buildLocalizedReply(OracleLanguage.ODIA_SAMBALPURI, "କାମଧନ୍ଦା", profile, summary).first
        assertTrue(sbp.contains("ଜୁହାର୍") && sbp.contains("ତୁମର୍") && sbp.contains("ସମ୍ବଲପୁରୀ"))

        val des = OracleLanguageEngine.buildLocalizedReply(OracleLanguage.ODIA_DESIYA, "ବିବାହ", profile, summary).first
        assertTrue(des.contains("ଜୁହାର୍") && des.contains("ତମର୍") && des.contains("ଦେଶିଆ"))

        val gnj = OracleLanguageEngine.buildLocalizedReply(OracleLanguage.ODIA_GANJAMI, "ପରିବାର", profile, summary).first
        assertTrue(gnj.contains("ଗଞ୍ଜାମୀ") && gnj.contains("337"))

        val bls = OracleLanguageEngine.buildLocalizedReply(OracleLanguage.ODIA_BALESHWARI, "ନାଡ଼ୀ", profile, summary).first
        assertTrue(bls.contains("ବାଲେଶ୍ୱରୀ") && bls.contains("D150"))

        // Verify Hindi, Bengali, Kannada, Tamil, Telugu, Marathi all produce native-script replies + spoken text
        OracleLanguage.entries.filter { it != OracleLanguage.ENGLISH }.forEach { lang ->
            val (disp, spoken) = OracleLanguageEngine.buildLocalizedReply(lang, "Give my full reading", profile, summary)
            assertTrue("Empty reply for ${lang.id}", disp.isNotBlank())
            assertTrue("Empty spoken text for ${lang.id}", spoken.isNotBlank())
            assertTrue("Missing SAV 337 in ${lang.id}", disp.contains("337"))
            assertTrue("Missing D150 in ${lang.id}", disp.contains("D150"))
            assertTrue("Missing quick prompts for ${lang.id}", OracleLanguageEngine.quickPromptsFor(lang).size >= 6)
            assertTrue("Missing placeholder for ${lang.id}", OracleLanguageEngine.composerPlaceholder(lang).isNotBlank())
        }
    }

    @Test
    fun nativeScriptIntentDetection_andSignPlanetLocalization_workAccurately() {
        assertEquals("career", OracleLanguageEngine.detectTopic("मेरा करियर और नौकरी"))
        assertEquals("career", OracleLanguageEngine.detectTopic("ମୋର କାମଧନ୍ଦା ଆଉ ଚାକିରି"))
        assertEquals("marriage", OracleLanguageEngine.detectTopic("আমার বিবাহ ও প্রেম"))
        assertEquals("marriage", OracleLanguageEngine.detectTopic("ನನ್ನ ಮದುವೆ ಹೇಗಿರುತ್ತದೆ"))
        assertEquals("nadi", OracleLanguageEngine.detectTopic("నాడి జ్యోతిష్యం D150"))
        assertEquals("nadi", OracleLanguageEngine.detectTopic("நாடி ஜோதிடம்"))
        assertEquals("health", OracleLanguageEngine.detectTopic("माझे आरोग्य"))

        assertEquals("कर्क", OracleLanguageEngine.localizeSign("Cancer", OracleLanguage.HINDI))
        assertEquals("କର୍କଟ", OracleLanguageEngine.localizeSign("Cancer", OracleLanguage.ODIA_SAMBALPURI))
        assertEquals("কর্কট", OracleLanguageEngine.localizeSign("Cancer", OracleLanguage.BENGALI))
        assertEquals("ಕರ್ಕ", OracleLanguageEngine.localizeSign("Cancer", OracleLanguage.KANNADA))

        assertEquals("गुरु", OracleLanguageEngine.localizePlanet("Jupiter", OracleLanguage.HINDI))
        assertEquals("ଗୁରୁ", OracleLanguageEngine.localizePlanet("Jupiter", OracleLanguage.ODIA_STANDARD))
        assertEquals("বৃহস্পতি", OracleLanguageEngine.localizePlanet("Jupiter", OracleLanguage.BENGALI))
        assertEquals("ಗುರು", OracleLanguageEngine.localizePlanet("Jupiter", OracleLanguage.KANNADA))
    }
}
