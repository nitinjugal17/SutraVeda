package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.engine.NumerologyEngine
import com.nitinjugal.sutraveda.engine.OracleLanguage
import com.nitinjugal.sutraveda.engine.OracleLanguageEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class DomainLocaleAndEdgeCasesTest {

    private fun sample(
        name: String = "Jugal Kishore",
        tz: Double = 5.5,
        lat: Double = 21.2514,
        lon: Double = 81.6296
    ) = BirthProfile(
        id = 1L,
        fullName = name,
        year = 1993,
        month = 12,
        day = 16,
        hour = 20,
        minute = 20,
        timezoneOffsetHours = tz,
        latitude = lat,
        longitude = lon,
        cityName = "Raipur"
    )

    @Test
    fun formattedTz_roundsFractionalHoursAndCarriesMinutesCleanly() {
        assertEquals("+05:30", sample(tz = 5.5).formattedTz())
        assertEquals("+05:45", sample(tz = 5.75).formattedTz())
        assertEquals("-03:30", sample(tz = -3.5).formattedTz())
        assertEquals("+05:12", sample(tz = 5.20).formattedTz())
        assertEquals("+00:00", sample(tz = 0.0).formattedTz())
        assertEquals("+13:00", sample(tz = 12.999).formattedTz())
    }

    @Test
    fun birthProfileStrings_andVisionJson_useDotDecimalsUnderEuropeanLocale() = runTest {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            val p = sample()
            assertFalse("CLI string must not use comma decimals", p.openJyotishCliString().contains(','))
            assertFalse("Signature must not use comma decimals", p.signatureKey().contains(','))
            assertTrue(p.openJyotishCliString().contains("21.2514 81.6296"))

            val sum = MultiDomainOrchestrator.runAllParallel(p)
            val palmJson = JSONObject(sum.palmistry.jsonPayload)
            assertFalse(palmJson.getString("palm_width_ratio").contains(','))
            assertFalse(palmJson.getString("finger_length_ratio").contains(','))

            val faceJson = JSONObject(sum.faceReading.jsonPayload)
            assertFalse(faceJson.getString("symmetry_score_pct").contains(','))
            assertFalse(faceJson.getString("golden_ratio_harmony_pct").contains(','))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun emptyAndUnicodeNames_computeValidNumerologyWithoutCrashing() = runTest {
        listOf("", "   ", "जुगल किशोर", "ଓଡ଼ିଆ").forEach { n ->
            val p = sample(name = n)
            val num = NumerologyEngine.analyze(p)
            assertTrue("Moolank out of range for '$n'", num.moolank in 1..9)
            assertTrue("Bhagyank out of range for '$n'", num.bhagyank in 1..9)
            assertTrue("Chaldean total must be >= 1 for '$n'", num.chaldeanTotal >= 1)
        }
    }

    @Test
    fun allTwelveOracleLanguages_produceNonBlankLocalizedReadings() = runTest {
        val p = sample()
        val sum = MultiDomainOrchestrator.runAllParallel(p)
        OracleLanguage.entries.filter { it != OracleLanguage.ENGLISH }.forEach { lang ->
            val (display, spoken) = OracleLanguageEngine.buildLocalizedReply(
                lang = lang,
                question = "career and family guidance",
                profile = p,
                summary = sum
            )
            assertTrue("Display blank for ${lang.id}", display.isNotBlank())
            assertTrue("Spoken blank for ${lang.id}", spoken.isNotBlank())
        }
    }
}
