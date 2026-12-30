package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.engine.HolisticAstrologyEngine
import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.model.BirthProfile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HolisticUniverseTest {

    private val profileA = BirthProfile(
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

    private val profileB = BirthProfile(
        id = 1L,
        fullName = "Ananya Verma",
        year = 2001,
        month = 4,
        day = 9,
        hour = 6,
        minute = 15,
        timezoneOffsetHours = 5.5,
        latitude = 19.0760,
        longitude = 72.8777,
        cityName = "Mumbai",
        isPrimary = true
    )

    @Test
    fun holisticEngine_populatesAllSkandhasScenariosRemediesAndDateRecompiles() = runTest {
        val sumA = MultiDomainOrchestrator.runAllParallel(profileA)
        val snapA = HolisticAstrologyEngine.analyzeAll(profileA, sumA.jyotish, sumA.numerology)

        // 6 kid-friendly life scenarios with complete What/Why/How remedy bundles
        assertEquals(
            setOf("career", "marriage", "friends", "vitality", "wealth", "study"),
            snapA.lifeScenarios.map { it.id }.toSet()
        )
        snapA.lifeScenarios.forEach { sc ->
            assertTrue(sc.score in 52..97)
            assertTrue(sc.kidLine.isNotBlank())
            assertTrue(sc.whatWillHappen.isNotBlank())
            assertTrue(sc.whyItIsSo.isNotBlank())
            assertTrue(sc.remedy.mantraSanskrit.isNotBlank())
            assertTrue(sc.remedy.primaryGemstone.isNotBlank())
            assertTrue(sc.remedy.budgetSubstitute.isNotBlank())
            assertTrue(sc.remedy.lalKitabUpay.isNotBlank())
            assertTrue(sc.remedy.vastuTip.isNotBlank())
            assertTrue(sc.remedy.luckyColors.isNotEmpty())
        }

        // All 3 Skandhas & 16 specialized branches
        assertEquals(3, snapA.traditionBranches.map { it.pillar }.toSet().size)
        assertEquals(16, snapA.traditionBranches.size)
        val ids = snapA.traditionBranches.map { it.id }.toSet()
        assertTrue(
            ids.containsAll(
                listOf("siddhanta", "samhita", "parashari", "jaimini", "kp", "tajika", "nadi", "lalkitab", "jataka", "muhurta", "prashna", "nashta", "kerala", "swara", "anka", "nakha")
            )
        )

        // Jaimini 7 Chara Karakas strictly descending by degreeInSign
        assertEquals(7, snapA.jaiminiKarakas.size)
        assertTrue(snapA.jaiminiKarakas.zipWithNext().all { (a, b) -> a.degreeInSign >= b.degreeInSign })

        // Bhrigu Nadi 4 trines partition all 9 Grahas
        assertEquals(4, snapA.bhriguTrines.size)
        assertEquals(9, snapA.bhriguTrines.sumOf { it.planetsInTrine.size })

        // Lal Kitab, Vastu (1 power direction), Body/Chakra, 7-day colors, Swara
        assertEquals(7, snapA.lalKitabTips.size)
        assertEquals(8, snapA.vastuZones.size)
        assertEquals(1, snapA.vastuZones.count { it.isPowerDirection })
        assertEquals(6, snapA.bodyZones.size)
        assertEquals(7, snapA.weeklyColors.size)
        assertTrue(snapA.swaraGuide.nakshatraSyllable.isNotBlank())
        assertTrue(snapA.ayurdayaWellnessNote.contains("never medical diagnosis"))

        // Date/time/city change cleanly recompiles mapped insights
        val sumB = MultiDomainOrchestrator.runAllParallel(profileB)
        val snapB = HolisticAstrologyEngine.analyzeAll(profileB, sumB.jyotish, sumB.numerology)
        assertNotEquals(snapA.lagnaSign, snapB.lagnaSign)
        assertNotEquals(snapA.firstName, snapB.firstName)
        assertNotEquals(snapA.lifeScenarios.first().whyItIsSo, snapB.lifeScenarios.first().whyItIsSo)
    }

    @Test
    fun prashnaAndNailScience_returnConstructiveReadings() {
        val prashna = HolisticAstrologyEngine.castLivePrashna("Will my learning project go smoothly?", profileA)
        assertTrue(prashna.favorabilityScore in 50..96)
        assertTrue(prashna.verdictLabel.isNotBlank())
        assertTrue(prashna.whyChartSaysSo.contains("Prashna Lagna"))
        assertTrue(prashna.castTimestamp.contains("Raipur"))

        val nail = HolisticAstrologyEngine.analyzeNails("Square / Broad", "Soft Pink", "Clear Half-Moons")
        assertEquals("Earth", nail.element)
        assertEquals("Saturn", nail.rulerPlanet)
        assertTrue(nail.wellnessCareTip.contains("see a doctor"))
    }
}
