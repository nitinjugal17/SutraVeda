package com.nitinjugal.sutraveda

import com.nitinjugal.sutraveda.data.SeedKnowledgeBase
import com.nitinjugal.sutraveda.engine.LocalRagEngine
import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.engine.NumerologyEngine
import com.nitinjugal.sutraveda.engine.VedicAstrologyEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SutraEnginesTest {

    private val sampleProfile = BirthProfile(
        fullName = "Arjun Sharma",
        year = 1994,
        month = 8,
        day = 15,
        hour = 6,
        minute = 45,
        timezoneOffsetHours = 5.5,
        latitude = 28.6139,
        longitude = 77.2090,
        cityName = "New Delhi"
    )

    @Test
    fun vedicEngine_computesExtended31SectionPayload() {
        val report = VedicAstrologyEngine.analyze(sampleProfile)
        assertEquals(9, report.planets.size)
        assertEquals("Leo", report.lagnaSignName)
        assertEquals("Cancer", report.sunSign)
        assertEquals(12, report.ashtakavargaHouseBindus.size)
        assertEquals(9, report.dashas.size)
        report.dashas.forEach { maha ->
            assertTrue(maha.startDateStr.isNotBlank() && maha.endDateStr.isNotBlank())
            assertTrue(maha.prediction.isNotBlank())
            assertEquals(9, maha.antardashas.size)
            maha.antardashas.forEach { antar ->
                assertTrue(antar.startDateStr.isNotBlank() && antar.endDateStr.isNotBlank())
                assertTrue(antar.prediction.isNotBlank())
                assertEquals(9, antar.pratyantardashas.size)
                antar.pratyantardashas.forEach { prat ->
                    assertTrue(prat.startDateStr.isNotBlank() && prat.endDateStr.isNotBlank())
                }
            }
        }
        assertEquals(10, report.kpSubLords.size)
        assertEquals(4, report.multiDashas.size)
        assertEquals(8, report.choghadiya.size)
        assertEquals(9, report.divisionalMatrix.size)
        assertEquals(16, report.divisionalMatrix.first().vargas.size)
        assertEquals(16, report.allDivisionalCharts.size)
        report.allDivisionalCharts.forEach { chart ->
            assertEquals(9, chart.placements.size)
            assertTrue(chart.prediction.isNotBlank())
        }
        assertTrue(report.predictions.size >= 8)
        assertTrue(report.predictions.all { it.title.isNotBlank() && it.body.isNotBlank() })
        assertTrue(report.tajaka != null)
        assertTrue(report.jsonPayload.contains("kp_sub_lords"))
        assertTrue(report.jsonPayload.contains("d1_d60_vargas"))
        assertTrue(report.jsonPayload.contains("shodashvarga_count"))
        assertTrue(report.jsonPayload.contains("predictions"))
        assertTrue(report.jsonPayload.contains("openjyotish analyze"))
    }

    @Test
    fun offlineCityGazetteer_hasRichCoverageAndSearch() {
        val all = com.nitinjugal.sutraveda.model.OfflineCityGazetteer.cities
        assertTrue("Expected >=100 cities, got ${all.size}", all.size >= 100)
        assertTrue(com.nitinjugal.sutraveda.model.OfflineCityGazetteer.searchOffline("Ujjain").any { it.name == "Ujjain" })
        assertTrue(com.nitinjugal.sutraveda.model.OfflineCityGazetteer.searchOffline("London").any { it.name == "London" })
        val tileUrl = com.nitinjugal.sutraveda.engine.GeocodingClient.osmTileUrl(28.6139, 77.2090, 9)
        assertTrue(tileUrl.startsWith("https://tile.openstreetmap.org/9/"))
    }

    @Test
    fun numerologyEngine_computesMoolankBhagyankAndLoShu() {
        val report = NumerologyEngine.analyze(sampleProfile)
        assertEquals(6, report.moolank)
        assertEquals(1, report.bhagyank)
        assertTrue(report.loShuCounts.size == 9)
        assertTrue(report.completedPlanes.size == 8)
    }

    @Test
    fun parallelOrchestrator_mcpTools_andLocalRag_workTogether() = runTest {
        val summary = MultiDomainOrchestrator.runAllParallel(sampleProfile)
        assertEquals(4, summary.routedQueries.size)
        assertEquals(21, summary.palmistry.handLandmarks21.size)
        assertEquals(478, summary.faceReading.meshLandmarkCount)
        assertTrue(summary.combinedJson.contains("\"jyotish\""))
        assertTrue(summary.combinedJson.contains("\"numerology\""))
        assertTrue(summary.combinedJson.contains("\"palmistry\""))
        assertTrue(summary.combinedJson.contains("\"face_reading\""))

        val mcpCall = com.nitinjugal.sutraveda.engine.McpToolRegistry.invokeLocal(
            "openjyotish.get_kp_sublords",
            summary
        )
        assertTrue(mcpCall.responseJson.contains("\"jsonrpc\": \"2.0\""))
        assertTrue(mcpCall.responseJson.contains("sub_lord"))

        val (answer, spoken) = LocalRagEngine.answerCrossDomain(
            question = "Check Saturn Gochar transit",
            summary = summary,
            chunks = SeedKnowledgeBase.initialChunks
        )
        assertEquals("libre_jyotish.check_gochar_transits", answer.toolName)
        assertTrue(answer.citations.isNotEmpty())
        assertTrue(spoken.contains("Saturn"))
    }

    @Test
    fun vargaReferenceData_inspectsHousesAspectsAndCrossVargaPlanet() {
        val report = VedicAstrologyEngine.analyze(sampleProfile)
        val d9 = report.allDivisionalCharts.first { it.code == "D9" }
        val h1 = com.nitinjugal.sutraveda.engine.VargaReferenceData.inspectHouse(d9, 1, report)
        assertEquals(1, h1.houseNumber)
        assertEquals("Tanu Bhava", h1.houseMeta.sanskrit)
        assertTrue(h1.lordPlacement != null)
        assertTrue(h1.summary.contains("D9 House 1"))

        assertEquals(listOf(4, 7, 8), com.nitinjugal.sutraveda.engine.VargaReferenceData.aspectOffsetsForPlanet("Mars"))
        assertEquals(listOf(5, 7, 9), com.nitinjugal.sutraveda.engine.VargaReferenceData.aspectOffsetsForPlanet("Jupiter"))
        assertEquals(listOf(3, 7, 10), com.nitinjugal.sutraveda.engine.VargaReferenceData.aspectOffsetsForPlanet("Saturn"))

        val crossVarga = com.nitinjugal.sutraveda.engine.VargaReferenceData.planetAcrossAllVargas("Sun", report)
        assertEquals(16, crossVarga.size)
        assertEquals("D1", crossVarga.first().chartCode)
        assertEquals("D60", crossVarga.last().chartCode)

        val d9Deg = com.nitinjugal.sutraveda.engine.VargaReferenceData.formatDegMin(
            com.nitinjugal.sutraveda.engine.VargaReferenceData.computeVargaDegree(12.5, 9)
        )
        assertTrue(d9Deg.contains("°") && d9Deg.contains("'"))
    }

    @Test
    fun dashaLifeEventsEngine_computesYoginiTimelineAndForecasts() {
        val report = VedicAstrologyEngine.analyze(sampleProfile)
        // Yogini: 3 full cycles x 8 = 24 Mahadashas, each with 8 Antardashas & 5 life event forecasts
        assertEquals(24, report.yoginiDashas.size)
        assertTrue(report.currentYoginiMahadasha.isNotBlank())
        assertTrue(report.currentYoginiAntardasha.isNotBlank())
        report.yoginiDashas.forEach { y ->
            assertEquals(8, y.antardashas.size)
            assertTrue(y.startDateStr.isNotBlank() && y.endDateStr.isNotBlank())
            y.antardashas.forEach { a ->
                assertEquals(5, a.lifeEvents.size)
                assertTrue(a.prediction.isNotBlank())
            }
        }
        // Vimshottari Antardashas also carry 5 life event forecasts each
        report.dashas.first().antardashas.forEach { a ->
            assertEquals(5, a.lifeEvents.size)
        }
        assertTrue(report.jsonPayload.contains("yogini_dasha"))

        val (frac, label) = com.nitinjugal.sutraveda.engine.DashaLifeEventsEngine.progressInfo(2020.0, 2030.0, 2025.0)
        assertEquals(0.5f, frac, 0.01f)
        assertTrue(label.contains("50%"))

        val conv = com.nitinjugal.sutraveda.engine.DashaLifeEventsEngine.synthesizeDualConvergence(
            "Jupiter", "Saturn", "Dhanya", "Jupiter", "Ulka", "Saturn"
        )
        assertTrue(conv.contains("Double-Lock"))

        val shifts = com.nitinjugal.sutraveda.engine.DashaLifeEventsEngine.upcomingShifts(
            report.dashas, report.yoginiDashas, report.currentDecimalYear, limit = 6
        )
        assertEquals(6, shifts.size)
        assertTrue(shifts.zipWithNext().all { (a, b) -> a.yearValue <= b.yearValue })
    }

    @Test
    fun localAnalysisServer_servesAllAnalysisEndpointsOverLoopback() = kotlinx.coroutines.runBlocking {
        var cachedSummary = MultiDomainOrchestrator.runAllParallel(sampleProfile)
        val server = com.nitinjugal.sutraveda.engine.LocalAnalysisServer(
            object : com.nitinjugal.sutraveda.engine.LocalServerDataProvider {
                override fun getProfile() = sampleProfile
                override fun getSummary() = cachedSummary
                override fun getKnowledgeChunkCount() = SeedKnowledgeBase.initialChunks.size
                override fun getChatMessageCount() = 2
                override fun getVoiceStatusText() = "STT ready"
                override suspend fun runFullAnalysis(
                    overrideProfile: BirthProfile?,
                    palmWidthRatio: Float?,
                    palmFingerRatio: Float?,
                    faceUpperRatio: Float?,
                    faceMiddleRatio: Float?,
                    faceLowerRatio: Float?
                ): com.nitinjugal.sutraveda.model.PipelineRunSummary {
                    cachedSummary = MultiDomainOrchestrator.runAllParallel(overrideProfile ?: sampleProfile)
                    return cachedSummary
                }
                override suspend fun searchRag(query: String, domain: String?) =
                    LocalRagEngine.search(query, SeedKnowledgeBase.initialChunks, domain, topKPerDomain = 2)
                override suspend fun answerChat(question: String): org.json.JSONObject {
                    val (ans, spoken) = LocalRagEngine.answerCrossDomain(question, cachedSummary, SeedKnowledgeBase.initialChunks)
                    return org.json.JSONObject().put("answer", ans.text).put("spoken_text", spoken).put("tool", ans.toolName)
                }
            }
        )
        try {
            server.start(preferredPort = 18765, bindLan = false)
            assertTrue(server.state.value.isRunning)

            val html = server.callLoopback("GET", "/")
            assertEquals(200, html.statusCode)
            assertTrue(html.responseBody.contains("SutraVeda In-App Server"))

            val status = server.callLoopback("GET", "/api/status")
            assertEquals(200, status.statusCode)
            assertTrue(status.responseBody.contains("\"status\": \"online\""))

            val analyze = server.callLoopback("POST", "/api/analyze", "{}")
            assertEquals(200, analyze.statusCode)
            assertTrue(analyze.responseBody.contains("\"jyotish\""))

            val vargas = server.callLoopback("GET", "/api/vargas")
            assertEquals(200, vargas.statusCode)
            assertTrue(vargas.responseBody.contains("D60"))

            val d9 = server.callLoopback("GET", "/api/vargas/D9")
            assertEquals(200, d9.statusCode)
            assertTrue(d9.responseBody.contains("Navamsa"))

            val dashas = server.callLoopback("GET", "/api/dashas")
            assertEquals(200, dashas.statusCode)
            assertTrue(dashas.responseBody.contains("vimshottari"))
            assertTrue(dashas.responseBody.contains("yogini"))

            val rag = server.callLoopback("GET", "/api/rag/search?q=jupiter")
            assertEquals(200, rag.statusCode)
            assertTrue(rag.responseBody.contains("results"))

            val mcp = server.callLoopback("POST", "/api/mcp/call", """{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"libre_jyotish.get_active_dasha"}}""")
            assertEquals(200, mcp.statusCode)
            assertTrue(mcp.responseBody.contains("jsonrpc"))

            val chat = server.callLoopback("POST", "/api/chat", """{"question":"Check Saturn Gochar transit"}""")
            assertEquals(200, chat.statusCode)
            assertTrue(chat.responseBody.contains("libre_jyotish.check_gochar_transits"))

            val notFound = server.callLoopback("GET", "/api/does_not_exist")
            assertEquals(404, notFound.statusCode)
            assertTrue(server.state.value.requestCount >= 9L)
        } finally {
            server.stop()
        }
    }

    @Test
    fun faceReading_computes478LandmarksThirdsAndSymmetryBreakdown() {
        val balanced = com.nitinjugal.sutraveda.engine.PalmAndFaceVisionEngine.analyzeFace(
            bitmap = null,
            sourceUri = null,
            manualUpper = 0.33f,
            manualMiddle = 0.34f,
            manualLower = 0.33f
        )
        assertEquals(478, balanced.meshLandmarkCount)
        assertEquals(478, balanced.landmarks478.size)
        assertEquals(6, balanced.symmetryBreakdown.size)
        assertTrue(balanced.goldenRatioHarmony in 60f..99f)
        assertTrue(balanced.symmetryScore in 66f..98.5f)
        assertTrue(balanced.samudrikaInsights.size >= 4)
        assertTrue(balanced.jsonPayload.contains("symmetry_breakdown"))
        assertTrue(balanced.jsonPayload.contains("golden_ratio_harmony_pct"))

        val scholar = com.nitinjugal.sutraveda.engine.PalmAndFaceVisionEngine.analyzeFace(
            bitmap = null,
            sourceUri = null,
            manualUpper = 0.42f,
            manualMiddle = 0.30f,
            manualLower = 0.28f
        )
        assertTrue(scholar.faceArchetype.contains("Scholar"))
        assertTrue(balanced.landmarks478.all { it.x in 0f..1f && it.y in 0f..1f })
    }

    @Test
    fun loShuAnalysisEngine_computesGridPlanesKuaAndRemedies() {
        val calc = com.nitinjugal.sutraveda.engine.LoShuAnalysisEngine.calculate(
            fullName = "Arjun Sharma",
            day = 15,
            month = 8,
            year = 1994,
            isMale = true,
            includeKuaInGrid = false
        )
        assertEquals(6, calc.moolank)
        assertEquals(1, calc.bhagyank)
        assertEquals(6, calc.kua.kuaNumber)
        assertEquals("West Group", calc.kua.group)
        assertEquals(9, calc.cells.size)
        assertEquals(8, calc.planes.size)
        assertEquals(5, calc.elementBalances.size)
        assertTrue(calc.completenessPct in 11..100)
        assertTrue(calc.driverFormula.contains("1 + 5"))
        assertTrue(calc.conductorFormula.contains("→ 1"))

        val withKua = com.nitinjugal.sutraveda.engine.LoShuAnalysisEngine.calculate(
            fullName = "Arjun Sharma",
            day = 15,
            month = 8,
            year = 1994,
            isMale = true,
            includeKuaInGrid = true
        )
        assertEquals((calc.counts[6] ?: 0) + 1, withKua.counts[6])
        assertTrue(withKua.includedExtrasNote.contains("Kua 6"))
    }

    @Test
    fun localRagEngine_scopesAnswersAndCitationsToSelectedDomain() = runTest {
        val summary = MultiDomainOrchestrator.runAllParallel(sampleProfile)
        val (palmAns, palmSpoken) = LocalRagEngine.answerCrossDomain(
            question = "Tell me what stands out",
            summary = summary,
            chunks = SeedKnowledgeBase.initialChunks,
            domainFilter = "palmistry"
        )
        assertEquals("hasta_samudrika.analyze_mounts", palmAns.toolName)
        assertTrue(palmAns.citations.isNotEmpty())
        assertTrue(palmAns.citations.all { it.domain == "palmistry" })
        assertTrue(palmSpoken.contains("palm", ignoreCase = true))

        val (numAns, _) = LocalRagEngine.answerCrossDomain(
            question = "What should I focus on?",
            summary = summary,
            chunks = SeedKnowledgeBase.initialChunks,
            domainFilter = "numerology"
        )
        assertEquals("ank_jyotish.loshu_remedies", numAns.toolName)
        assertTrue(numAns.citations.all { it.domain == "numerology" })

        val (unifiedAns, _) = LocalRagEngine.answerCrossDomain(
            question = "Give me a summary",
            summary = summary,
            chunks = SeedKnowledgeBase.initialChunks,
            domainFilter = null
        )
        assertEquals("sutraveda.cross_domain_rag_router", unifiedAns.toolName)
        assertTrue(unifiedAns.citations.map { it.domain }.toSet().size >= 2)
    }

    @Test
    fun ashtakavargaEngine_matchesClassicalBphsTotalsAndContributors() {
        val report = VedicAstrologyEngine.analyze(sampleProfile)
        val av = report.ashtakavargaReport
        assertTrue("Expected AshtakavargaReport to be populated", av != null)
        requireNotNull(av)

        val expectedTotals = mapOf(
            "Sun" to 48,
            "Moon" to 49,
            "Mars" to 39,
            "Mercury" to 54,
            "Jupiter" to 56,
            "Venus" to 52,
            "Saturn" to 39
        )

        assertEquals(7, av.bavRows.size)
        assertEquals(337, av.grandTotal)
        assertEquals(337, av.savHouseBindus.sum())
        assertEquals(337, av.savSignBindus.sum())
        assertEquals(av.savHouseBindus, report.ashtakavargaHouseBindus)

        av.bavRows.forEach { row ->
            assertEquals("Wrong classical total for ${row.planet}", expectedTotals[row.planet], row.total)
            assertEquals(12, row.houseBindus.size)
            assertEquals(8, row.contributorGrid.size)
            // Verify every cell equals exact sum of its 8 Prastarashtakavarga contributors
            for (h in 0 until 12) {
                val contribSum = row.contributorGrid.sumOf { it[h] }
                assertEquals("Contributor mismatch for ${row.planet} H${h + 1}", row.houseBindus[h], contribSum)
            }
            // Verify Trikona Shodhana zeroes at least one house in every elemental trine
            for (start in 0 until 4) {
                val trineMin = minOf(
                    row.trikonaReducedHouseBindus[start],
                    row.trikonaReducedHouseBindus[start + 4],
                    row.trikonaReducedHouseBindus[start + 8]
                )
                assertEquals(0, trineMin)
            }
        }

        // Verify every house SAV total equals the sum of all 7 planets' BAV points in that house
        for (h in 0 until 12) {
            assertEquals(av.savHouseBindus[h], av.bavRows.sumOf { it.houseBindus[h] })
        }
        assertTrue(report.jsonPayload.contains("ashtakavarga_bav"))
        assertTrue(report.jsonPayload.contains("\"ashtakavarga_sav_total\": 337"))
    }

    @Test
    fun dashaCalendarExporter_extractsChronologicalShiftsAndValidIcs() {
        val report = VedicAstrologyEngine.analyze(sampleProfile)
        val majorShifts = com.nitinjugal.sutraveda.engine.DashaCalendarExporter.extractUpcomingEvents(
            report = report,
            includePratyantar = false,
            limit = 16
        )
        assertTrue("Expected upcoming major shifts", majorShifts.isNotEmpty())
        assertTrue(majorShifts.all { it.startYear > report.currentDecimalYear })
        assertTrue(majorShifts.zipWithNext().all { (a, b) -> a.startYear <= b.startYear })
        assertTrue(majorShifts.all { it.isMajorShift })

        val withPrat = com.nitinjugal.sutraveda.engine.DashaCalendarExporter.extractUpcomingEvents(
            report = report,
            includePratyantar = true,
            limit = 30
        )
        assertTrue(withPrat.size > majorShifts.size || withPrat.any { !it.isMajorShift })

        val ics = com.nitinjugal.sutraveda.engine.DashaCalendarExporter.buildIcsContent(
            events = majorShifts.take(3),
            profileName = "Arjun, Sharma",
            reminderDaysBefore = 7
        )
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("VERSION:2.0"))
        assertTrue(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("DTSTART;VALUE=DATE:"))
        assertTrue(ics.contains("BEGIN:VALARM"))
        assertTrue(ics.contains("TRIGGER:-P7D"))
        assertTrue(ics.contains("END:VCALENDAR"))
        assertTrue(ics.contains("Arjun\\, Sharma"))
    }

    @Test
    fun oracleConversationalEngine_linksProfileExplainsProofAndHumanizesSpeech() = runTest {
        val summary = MultiDomainOrchestrator.runAllParallel(sampleProfile)

        val (auditAns, auditSpoken) = LocalRagEngine.answerCrossDomain(
            question = "How did you calculate this?",
            summary = summary,
            chunks = SeedKnowledgeBase.initialChunks,
            profile = sampleProfile
        )
        assertEquals("sutraveda.calculation_audit_trail", auditAns.toolName)
        assertTrue(auditAns.text.contains("Arjun Sharma"))
        assertTrue(auditAns.text.contains("1994-08-15"))
        assertTrue(auditAns.text.contains("New Delhi"))
        assertTrue(auditAns.text.contains("Lahiri"))
        assertTrue(auditAns.text.contains("337"))
        assertTrue(auditSpoken.contains("Arjun"))

        val (careerAns, _) = LocalRagEngine.answerCrossDomain(
            question = "Career outlook",
            summary = summary,
            chunks = SeedKnowledgeBase.initialChunks,
            profile = sampleProfile
        )
        assertEquals("sutraveda.career_synthesis", careerAns.toolName)

        val (loveAns, _) = LocalRagEngine.answerCrossDomain(
            question = "Love and marriage",
            summary = summary,
            chunks = SeedKnowledgeBase.initialChunks,
            profile = sampleProfile
        )
        assertEquals("sutraveda.relationship_synthesis", loveAns.toolName)

        val (avAns, _) = LocalRagEngine.answerCrossDomain(
            question = "Ashtakavarga bindus",
            summary = summary,
            chunks = SeedKnowledgeBase.initialChunks,
            profile = sampleProfile
        )
        assertEquals("openjyotish.get_ashtakavarga_337", avAns.toolName)
        assertTrue(avAns.text.contains("337"))

        val humanized = com.nitinjugal.sutraveda.engine.OracleConversationalEngine.humanizeForSpeech(
            "H10 • 28.5° • 92% • 2.4 yrs • SAV"
        )
        assertTrue(humanized.contains("house 10"))
        assertTrue(humanized.contains("degrees"))
        assertTrue(humanized.contains("percent"))
        assertTrue(humanized.contains("years"))
        assertTrue(humanized.contains("Sarvashtakavarga"))
        assertTrue(!humanized.contains("•") && !humanized.contains("°") && !humanized.contains("%"))
    }

    @Test
    fun voiceVisualizerAndPitchPresets_mapCleanly() {
        assertEquals(
            com.nitinjugal.sutraveda.ui.screens.VoiceWaveStyle.BARS,
            com.nitinjugal.sutraveda.ui.screens.VoiceWaveStyle.fromId(null)
        )
        assertEquals(
            com.nitinjugal.sutraveda.ui.screens.VoiceWaveStyle.RIBBON,
            com.nitinjugal.sutraveda.ui.screens.VoiceWaveStyle.fromId("ribbon")
        )
        assertEquals(
            com.nitinjugal.sutraveda.ui.screens.VoiceWaveStyle.HALO,
            com.nitinjugal.sutraveda.ui.screens.VoiceWaveStyle.fromId("HALO")
        )
        assertEquals("Deep", com.nitinjugal.sutraveda.ui.screens.describeVoicePitch(0.65f))
        assertEquals("Warm", com.nitinjugal.sutraveda.ui.screens.describeVoicePitch(0.88f))
        assertEquals("Natural", com.nitinjugal.sutraveda.ui.screens.describeVoicePitch(1.00f))
        assertEquals("Bright", com.nitinjugal.sutraveda.ui.screens.describeVoicePitch(1.18f))
        assertEquals("High", com.nitinjugal.sutraveda.ui.screens.describeVoicePitch(1.55f))
        assertTrue(com.nitinjugal.sutraveda.ui.screens.VOICE_PITCH_PRESETS.all { it.pitch in 0.50f..2.00f })
    }

    @Test
    fun birthTimeSensitivity_andOpenSourceConventionsWorkEndToEnd() = kotlinx.coroutines.runBlocking {
        val summary = MultiDomainOrchestrator.runAllParallel(sampleProfile)
        val sens = com.nitinjugal.sutraveda.engine.BirthTimeSensitivityEngine.analyze(sampleProfile, summary.jyotish)
        assertEquals(5, sens.metrics.size)
        assertTrue(sens.metrics.map { it.code }.containsAll(listOf("D1", "D9", "D10", "D60", "MOON")))
        assertTrue(sens.ayanamsha.contains("Lahiri"))
        assertTrue(sens.chartSystem.contains("Sidereal Whole-Sign"))
        assertTrue(sens.toJson().toString().contains("overall_rating"))

        // Verify minute shift handles midnight rollover cleanly
        val late = sampleProfile.copy(hour = 23, minute = 50)
        val rolled = com.nitinjugal.sutraveda.engine.BirthTimeSensitivityEngine.shiftProfileMinutes(late, 20)
        assertEquals(16, rolled.day)
        assertEquals(0, rolled.hour)
        assertEquals(10, rolled.minute)

        // Verify conventions & facts separation JSON
        val convJson = com.nitinjugal.sutraveda.engine.BirthTimeSensitivityEngine.buildConventionsAndFactsJson(sampleProfile, summary.jyotish)
        assertTrue(convJson.has("ephemeris_conventions"))
        assertTrue(convJson.has("astronomical_facts"))
        assertTrue(convJson.has("interpretive_framing"))
        assertTrue(convJson.getString("research_confounding_disclaimer").contains("survivorship bias"))

        // Verify new MCP tools
        val sensMcp = com.nitinjugal.sutraveda.engine.McpToolRegistry.invokeLocal(
            "libre_jyotish.check_birth_time_sensitivity", summary, profile = sampleProfile
        )
        assertTrue(sensMcp.responseJson.contains("min_margin_min"))
        val convMcp = com.nitinjugal.sutraveda.engine.McpToolRegistry.invokeLocal(
            "vedastro.get_facts_and_conventions", summary, profile = sampleProfile
        )
        assertTrue(convMcp.responseJson.contains("astronomical_facts"))

        // Verify Oracle routing for sensitivity & facts-vs-interpretation
        val (sensAns, _) = LocalRagEngine.answerCrossDomain(
            question = "Birth-time sensitivity check",
            summary = summary,
            chunks = SeedKnowledgeBase.initialChunks,
            profile = sampleProfile
        )
        assertEquals("libre_jyotish.check_birth_time_sensitivity", sensAns.toolName)
        assertTrue(sensAns.text.contains("Astronomical Facts"))
        assertTrue(sensAns.text.contains("D9"))

        // Verify loopback /api/sensitivity & /api/conventions endpoints
        val server = com.nitinjugal.sutraveda.engine.LocalAnalysisServer(
            object : com.nitinjugal.sutraveda.engine.LocalServerDataProvider {
                override fun getProfile() = sampleProfile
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
                    LocalRagEngine.search(query, SeedKnowledgeBase.initialChunks, domain, topKPerDomain = 2)
                override suspend fun answerChat(question: String) = org.json.JSONObject()
            }
        )
        try {
            server.start(preferredPort = 18769, bindLan = false)
            val sResp = server.callLoopback("GET", "/api/sensitivity")
            assertEquals(200, sResp.statusCode)
            assertTrue(sResp.responseBody.contains("overall_rating"))
            val cResp = server.callLoopback("GET", "/api/conventions")
            assertEquals(200, cResp.statusCode)
            val cObj = org.json.JSONObject(cResp.responseBody)
            assertEquals("Lahiri / Chitrapaksha", cObj.getJSONObject("ephemeris_conventions").getString("ayanamsha"))
        } finally {
            server.stop()
        }
    }

    @Test
    fun divisionalChartVisualizer_computesAll60ChartsKarakaAndCombustion() {
        val report = VedicAstrologyEngine.analyze(sampleProfile)
        // Preserve classical 16 Shodashvarga list size
        assertEquals(16, report.allDivisionalCharts.size)

        // Verify ALL 60 divisional charts (D1 through D60) resolve deterministically
        for (div in 1..60) {
            val chart = com.nitinjugal.sutraveda.engine.VedicExtendedEngine.computeChartByDivisor(div, report)
            assertEquals("D$div", chart.code)
            assertEquals(div, chart.divisor)
            assertEquals(9, chart.placements.size)
            assertTrue(chart.lagnaSignIndex in 0..11)
            assertTrue(chart.prediction.isNotBlank())
            chart.placements.forEach { vp ->
                assertTrue(vp.signIndex in 0..11)
                assertTrue(vp.house in 1..12)
            }
            // Classical Shodashvarga charts match report.allDivisionalCharts verbatim
            report.allDivisionalCharts.firstOrNull { it.divisor == div }?.let { classical ->
                assertEquals(classical.lagnaSignIndex, chart.lagnaSignIndex)
                assertEquals(classical.placements, chart.placements)
            }
        }

        // Verify named non-Shodashvarga divisions (D5, D6, D8, D11)
        assertEquals("Panchamsha", com.nitinjugal.sutraveda.engine.VargaReferenceData.sanskritVargaName("D5"))
        assertEquals("Shashthamsha", com.nitinjugal.sutraveda.engine.VargaReferenceData.sanskritVargaName("D6"))
        assertEquals("Ashtamsha", com.nitinjugal.sutraveda.engine.VargaReferenceData.sanskritVargaName("D8"))
        assertEquals("Rudramsha", com.nitinjugal.sutraveda.engine.VargaReferenceData.sanskritVargaName("D11"))
        assertEquals("30°00'", com.nitinjugal.sutraveda.engine.VargaReferenceData.vargaArcSpan(1))
        assertEquals("3°20'", com.nitinjugal.sutraveda.engine.VargaReferenceData.vargaArcSpan(9))
        assertEquals("0°30'", com.nitinjugal.sutraveda.engine.VargaReferenceData.vargaArcSpan(60))

        // Verify natural Bhava karakas H1..H12
        for (h in 1..12) {
            assertTrue(com.nitinjugal.sutraveda.engine.VargaReferenceData.bhavaKaraka(h).isNotBlank())
        }
        val d13 = com.nitinjugal.sutraveda.engine.VargaReferenceData.resolveChart("D13", report)
        val d13h4 = com.nitinjugal.sutraveda.engine.VargaReferenceData.inspectHouse(d13, 4, report)
        assertEquals("Moon", d13h4.naturalKaraka)
        assertTrue(d13h4.summary.contains("D13 House 4"))

        // Verify combustion orbs & wrap-around angle math
        assertTrue(com.nitinjugal.sutraveda.engine.VargaReferenceData.isCombust("Mercury", 100.0, 105.0, false))
        assertTrue(com.nitinjugal.sutraveda.engine.VargaReferenceData.isCombust("Mercury", 358.0, 2.0, false))
        org.junit.Assert.assertFalse(com.nitinjugal.sutraveda.engine.VargaReferenceData.isCombust("Mercury", 100.0, 125.0, false))
        org.junit.Assert.assertFalse(com.nitinjugal.sutraveda.engine.VargaReferenceData.isCombust("Sun", 100.0, 100.0, false))
        org.junit.Assert.assertFalse(com.nitinjugal.sutraveda.engine.VargaReferenceData.isCombust("Rahu", 100.0, 101.0, true))

        // Verify filter & sort helpers
        val details = com.nitinjugal.sutraveda.engine.VargaReferenceData.buildPlanetDetails(d13, report)
        val byHouse = com.nitinjugal.sutraveda.engine.VargaReferenceData.filterAndSortPlanets(
            details,
            com.nitinjugal.sutraveda.engine.VargaReferenceData.PlanetFilter.ALL,
            com.nitinjugal.sutraveda.engine.VargaReferenceData.PlanetSort.HOUSE
        )
        assertEquals(9, byHouse.size)
        assertTrue(byHouse.zipWithNext().all { (a, b) -> a.placement.house <= b.placement.house })
    }

    @Test
    fun interactiveHouseDetailCards_computeLordsDegreesAndDeepAspects() {
        val report = VedicAstrologyEngine.analyze(sampleProfile)
        val d9 = com.nitinjugal.sutraveda.engine.VargaReferenceData.resolveChart("D9", report)
        val allBreakdowns = com.nitinjugal.sutraveda.engine.VargaReferenceData.buildAllHouseBreakdowns(d9, report)
        assertEquals(12, allBreakdowns.size)

        // Verify Jaimini Rashi Drishti symmetry & cardinality (3 signs each)
        assertEquals(listOf(4, 7, 10), com.nitinjugal.sutraveda.engine.VargaReferenceData.jaiminiRashiAspectSigns(0)) // Aries -> Leo, Sco, Aqu
        assertEquals(listOf(3, 6, 9), com.nitinjugal.sutraveda.engine.VargaReferenceData.jaiminiRashiAspectSigns(1))  // Taurus -> Can, Lib, Cap
        assertEquals(listOf(5, 8, 11), com.nitinjugal.sutraveda.engine.VargaReferenceData.jaiminiRashiAspectSigns(2)) // Gemini -> Vir, Sag, Pis

        allBreakdowns.forEach { b ->
            assertEquals(3, b.rashiAspects.size)
            assertTrue(b.d1ComparisonNote.startsWith("D1 H${b.inspection.houseNumber}:"))
            assertTrue(b.inspection.lordPlacement != null)
            assertEquals(
                b.inspection.incomingAspects.count { it.nature == com.nitinjugal.sutraveda.engine.VargaReferenceData.AspectNature.BENEFIC },
                b.beneficAspectCount
            )
            assertEquals(
                b.inspection.incomingAspects.count { it.nature == com.nitinjugal.sutraveda.engine.VargaReferenceData.AspectNature.MALEFIC },
                b.maleficAspectCount
            )
            b.inspection.incomingAspects.forEach { hit ->
                assertTrue(hit.strengthPercent in 50..100)
                assertTrue(hit.aspectType.contains("th"))
            }
        }

        // Verify HouseCardFilter behavior
        val selectedOnly = com.nitinjugal.sutraveda.engine.VargaReferenceData.filterHouseBreakdowns(
            allBreakdowns,
            com.nitinjugal.sutraveda.engine.VargaReferenceData.HouseCardFilter.SELECTED,
            4
        )
        assertEquals(1, selectedOnly.size)
        assertEquals(4, selectedOnly.first().inspection.houseNumber)

        val kt = com.nitinjugal.sutraveda.engine.VargaReferenceData.filterHouseBreakdowns(
            allBreakdowns,
            com.nitinjugal.sutraveda.engine.VargaReferenceData.HouseCardFilter.KENDRA_TRIKONA,
            1
        )
        assertEquals(setOf(1, 4, 5, 7, 9, 10), kt.map { it.inspection.houseNumber }.toSet())
    }
}



