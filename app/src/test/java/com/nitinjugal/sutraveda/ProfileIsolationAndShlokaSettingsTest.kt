package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.data.VoiceSettings
import com.nitinjugal.sutraveda.engine.ItihasaShlokaEngine
import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.model.BirthProfile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProfileIsolationAndShlokaSettingsTest {

    private val jugal = BirthProfile(
        id = 1L, fullName = "Jugal Kishore", year = 1993, month = 12, day = 16,
        hour = 20, minute = 20, timezoneOffsetHours = 5.5, latitude = 21.2514, longitude = 81.6296, cityName = "Raipur"
    )

    private val preeti = BirthProfile(
        id = 2L, fullName = "Preeti Mishra", year = 1991, month = 6, day = 19,
        hour = 16, minute = 48, timezoneOffsetHours = 5.5, latitude = 22.38, longitude = 87.05, cityName = "Jhargram"
    )

    private val arjun = BirthProfile(
        id = 3L, fullName = "Arjun Sharma", year = 1994, month = 8, day = 15,
        hour = 6, minute = 45, timezoneOffsetHours = 5.5, latitude = 28.6139, longitude = 77.2090, cityName = "New Delhi"
    )

    @Test
    fun shlokaAndScreenSettings_haveExpectedDefaults() {
        val s = VoiceSettings()
        assertTrue("keepScreenOn should default true", s.keepScreenOn)
        assertTrue("showShlokaVerses should default true", s.showShlokaVerses)
        assertFalse("skipShlokaTts should default false", s.skipShlokaTts)
        assertFalse("showHindiShlokaMeaning should default false", s.showHindiShlokaMeaning)
    }

    @Test
    fun allCuratedShlokas_haveDistinctHindiMeanings() {
        ItihasaShlokaEngine.ALL_SHLOKAS.forEach { s ->
            val en = ItihasaShlokaEngine.meaningFor(s, preferHindi = false)
            val hi = ItihasaShlokaEngine.meaningFor(s, preferHindi = true)
            assertTrue("Hindi meaning blank for ${s.id}", hi.isNotBlank())
            assertNotEquals("Hindi meaning should differ from English for ${s.id}", en, hi)
        }
    }

    @Test
    fun differentProfiles_produceDistinctPalmFaceNumerologyAndJyotish() = runTest {
        val sJ = MultiDomainOrchestrator.runAllParallel(jugal)
        val sP = MultiDomainOrchestrator.runAllParallel(preeti)
        val sA = MultiDomainOrchestrator.runAllParallel(arjun)

        // Determinism for same profile
        val sJ2 = MultiDomainOrchestrator.runAllParallel(jugal)
        assertEquals(sJ.palmistry.palmWidthRatio, sJ2.palmistry.palmWidthRatio, 0.0001f)
        assertEquals(sJ.faceReading.symmetryScore, sJ2.faceReading.symmetryScore, 0.0001f)

        // Distinct Palm readings across all 3 profiles
        val palmSignatures = setOf(
            "${sJ.palmistry.palmWidthRatio}:${sJ.palmistry.fingerLengthRatio}:${sJ.palmistry.ridgeDensity}",
            "${sP.palmistry.palmWidthRatio}:${sP.palmistry.fingerLengthRatio}:${sP.palmistry.ridgeDensity}",
            "${sA.palmistry.palmWidthRatio}:${sA.palmistry.fingerLengthRatio}:${sA.palmistry.ridgeDensity}"
        )
        assertEquals("Expected 3 distinct palm signatures across profiles", 3, palmSignatures.size)

        // Distinct Face readings across all 3 profiles
        val faceSignatures = setOf(
            "${sJ.faceReading.upperThirdRatio}:${sJ.faceReading.symmetryScore}",
            "${sP.faceReading.upperThirdRatio}:${sP.faceReading.symmetryScore}",
            "${sA.faceReading.upperThirdRatio}:${sA.faceReading.symmetryScore}"
        )
        assertEquals("Expected 3 distinct face signatures across profiles", 3, faceSignatures.size)

        // Distinct Numerology across all 3 profiles
        val numSignatures = setOf(
            "${sJ.numerology.moolank}:${sJ.numerology.bhagyank}:${sJ.numerology.chaldeanTotal}",
            "${sP.numerology.moolank}:${sP.numerology.bhagyank}:${sP.numerology.chaldeanTotal}",
            "${sA.numerology.moolank}:${sA.numerology.bhagyank}:${sA.numerology.chaldeanTotal}"
        )
        assertEquals("Expected 3 distinct numerology signatures", 3, numSignatures.size)
    }
}
