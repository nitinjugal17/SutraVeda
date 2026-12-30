package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.engine.HouseTraitTimelineEngine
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
class HouseTraitTimelineEngineTest {

    private val jugal = BirthProfile(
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

    private val preeti = BirthProfile(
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
        cityName = "Jhargram"
    )

    @Test
    fun jaaminiSignAspects_followClassicalMovableFixedDualRules() {
        // Movable Aries (0) aspects Fixed Leo (4), Scorpio (7), Aquarius (10), NOT adjacent Taurus (1)
        assertFalse(HouseTraitTimelineEngine.jaiminiSignAspects(0, 1))
        assertTrue(HouseTraitTimelineEngine.jaiminiSignAspects(0, 4))
        assertTrue(HouseTraitTimelineEngine.jaiminiSignAspects(0, 7))
        assertTrue(HouseTraitTimelineEngine.jaiminiSignAspects(0, 10))
        assertFalse(HouseTraitTimelineEngine.jaiminiSignAspects(0, 0))
        // Dual Gemini (2) aspects Virgo (5), Sagittarius (8), Pisces (11)
        assertTrue(HouseTraitTimelineEngine.jaiminiSignAspects(2, 5))
        assertTrue(HouseTraitTimelineEngine.jaiminiSignAspects(2, 8))
        assertTrue(HouseTraitTimelineEngine.jaiminiSignAspects(2, 11))
        assertFalse(HouseTraitTimelineEngine.jaiminiSignAspects(2, 0))
    }

    @Test
    fun allTwelveHouses_andAllCharts_produceBoundedScoresTimelineAndMindGraph() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(jugal)
        val charts = HouseTraitTimelineEngine.availableCharts(sum.jyotish)
        assertTrue("Expected D1, D9, D10 charts", charts.map { it.first }.containsAll(listOf("D1", "D9", "D10")))

        for (h in 1..12) {
            val res = HouseTraitTimelineEngine.analyzeHouse(jugal, sum.jyotish, h, "D1")
            assertEquals(h, res.house)
            assertEquals(12, res.housePills.size)
            assertTrue("Score out of bounds for H$h: ${res.overallScore}", res.overallScore in 20..98)
            assertTrue("Timeline empty for H$h", res.timeline.isNotEmpty())
            assertTrue("Timeline scores invalid for H$h", res.timeline.all { it.score in 20..98 })
            assertTrue("Rules empty for H$h", res.rulesAndExceptions.isNotEmpty())
            assertTrue("Mind graph satellites empty for H$h", res.mindGraphSatellites.isNotEmpty())
            assertTrue("Present index out of range", res.presentIndex in res.timeline.indices)
            if (h in setOf(3, 6, 10, 11)) {
                assertTrue("Expected Upachaya rule for H$h", res.rulesAndExceptions.any { it.title.contains("Upachaya") })
            }
        }
    }

    @Test
    fun switchingChartAndProfile_producesDistinctPlacementsAndCrossChartTracks() = runTest {
        val sumJ = MultiDomainOrchestrator.runAllParallel(jugal)
        val sumP = MultiDomainOrchestrator.runAllParallel(preeti)

        val d1J = HouseTraitTimelineEngine.analyzeHouse(jugal, sumJ.jyotish, 10, "D1")
        val d10J = HouseTraitTimelineEngine.analyzeHouse(jugal, sumJ.jyotish, 10, "D10")
        val d1P = HouseTraitTimelineEngine.analyzeHouse(preeti, sumP.jyotish, 10, "D1")

        assertEquals("D1", d1J.chartCode)
        assertEquals("D10", d10J.chartCode)
        assertTrue("Cross-chart tracks should cover key Vargas", d1J.crossChartTracks.size >= 4)
        assertNotEquals("Different profiles must differ", d1J.plainSummary, d1P.plainSummary)
        assertNotEquals("D1 and D10 summaries must reflect chart code", d1J.plainSummary, d10J.plainSummary)
    }

    @Test
    fun yogakarakaAndBadhakaExceptions_fireCorrectlyForCancerLagna() = runTest {
        val sumJ = MultiDomainOrchestrator.runAllParallel(jugal)
        // Cancer rising (3): Yogakaraka = Mars; Badhaka = H11 (Taurus)
        val h11 = HouseTraitTimelineEngine.analyzeHouse(jugal, sumJ.jyotish, 11, "D1")
        if (sumJ.jyotish.lagnaSignIndex == 3) {
            assertTrue("Expected Badhaka exception for H11 in Cancer Lagna", h11.rulesAndExceptions.any { it.title.contains("Badhaka") })
        }
        val h10 = HouseTraitTimelineEngine.analyzeHouse(jugal, sumJ.jyotish, 10, "D1")
        assertTrue(h10.jaiminiAspects.isNotEmpty())
        assertTrue(h10.timeline.any { it.phase == "Present" } || h10.timeline.isNotEmpty())
    }

    @Test
    fun timelineHorizons_pratyantardashaSlices_multiClockAndCompareCurveWorkAccurately() = runTest {
        val sum = MultiDomainOrchestrator.runAllParallel(jugal)

        val t5 = HouseTraitTimelineEngine.analyzeHouse(jugal, sum.jyotish, 10, "D1", HouseTraitTimelineEngine.TimelineRange.FIVE_YEARS, compareHouse = 7)
        val t20 = HouseTraitTimelineEngine.analyzeHouse(jugal, sum.jyotish, 10, "D1", HouseTraitTimelineEngine.TimelineRange.TWENTY_YEARS, compareHouse = 7)
        val tLife = HouseTraitTimelineEngine.analyzeHouse(jugal, sum.jyotish, 10, "D1", HouseTraitTimelineEngine.TimelineRange.FULL_LIFETIME, compareHouse = 2)

        assertTrue("5Y zoom should contain points", t5.timeline.isNotEmpty())
        assertTrue("5Y zoom must include active Present slice", t5.timeline.any { it.phase == "Present" })
        assertEquals("5Y zoom presentIndex must point at Present slice", "Present", t5.timeline[t5.presentIndex].phase)
        assertTrue(
            "5Y zoom should span at least 3.5 years around now (got ${t5.timeline.last().endDecYear - t5.timeline.first().startDecYear})",
            (t5.timeline.last().endDecYear - t5.timeline.first().startDecYear) >= 3.5
        )
        assertTrue("20Y window should produce 9 exact Pratyantardasha sub-periods", t20.timeline.all { it.subPeriods.size == 9 })
        assertTrue("Full lifetime should span >= 60 years", (tLife.timeline.last().endDecYear - tLife.timeline.first().startDecYear) >= 60.0)
        assertTrue("Peak window must be marked on 20Y", t20.timeline.any { it.isPeakWindow })
        assertTrue("Clock agreement must be 1..3", t20.timeline.all { it.clockAgreementCount in 1..3 })
        assertEquals("Compare curve must match timeline length", t20.timeline.size, t20.comparePoints.size)
        assertTrue("Compare label must be populated", t20.compareHouseLabel.contains("H7"))
        assertTrue("Compare scores must be bounded", t20.comparePoints.all { it in 22..98 })
        assertTrue("Pratyantardasha slices must sum to parent Antardasha span",
            t20.timeline.all { pt ->
                kotlin.math.abs(pt.subPeriods.first().startDecYear - pt.startDecYear) < 0.001 &&
                    kotlin.math.abs(pt.subPeriods.last().endDecYear - pt.endDecYear) < 0.001
            }
        )
    }
}
