package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import com.nitinjugal.sutraveda.model.RagCitation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class ServerLogEntry(
    val id: Long,
    val timestamp: String,
    val method: String,
    val path: String,
    val statusCode: Int,
    val latencyMs: Long
)

data class LocalServerState(
    val isRunning: Boolean = false,
    val host: String = "127.0.0.1",
    val port: Int = LocalAnalysisServer.DEFAULT_PORT,
    val bindLan: Boolean = false,
    val displayUrl: String = "http://127.0.0.1:${LocalAnalysisServer.DEFAULT_PORT}",
    val lanUrl: String? = null,
    val startedAtMs: Long = 0L,
    val requestCount: Long = 0L,
    val lastEndpoint: String = "",
    val errorMessage: String? = null,
    val logs: List<ServerLogEntry> = emptyList()
)

data class LocalApiProbeResult(
    val method: String,
    val path: String,
    val statusCode: Int,
    val latencyMs: Long,
    val responseBody: String,
    val timestamp: String
)

interface LocalServerDataProvider {
    fun getProfile(): BirthProfile?
    fun getSummary(): PipelineRunSummary?
    fun getKnowledgeChunkCount(): Int
    fun getChatMessageCount(): Int
    fun getVoiceStatusText(): String
    fun getAllProfiles(): List<BirthProfile> = emptyList()
    fun getCircleOverview(): com.nitinjugal.sutraveda.model.CircleOverviewReport? = null
    suspend fun runFullAnalysis(
        overrideProfile: BirthProfile?,
        palmWidthRatio: Float?,
        palmFingerRatio: Float?,
        faceUpperRatio: Float?,
        faceMiddleRatio: Float?,
        faceLowerRatio: Float?
    ): PipelineRunSummary?
    suspend fun searchRag(query: String, domain: String?): List<RagCitation>
    suspend fun answerChat(question: String): JSONObject
}

/**
 * Embedded HTTP/1.1 + MCP JSON-RPC 2.0 analysis server running directly inside the Android app.
 * Uses only standard JDK ServerSocket — zero cloud hosting and zero extra server dependencies.
 */
class LocalAnalysisServer(
    private val provider: LocalServerDataProvider
) {
    private val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private val logSeq = AtomicLong(1L)
    private val reqCounter = AtomicLong(0L)

    private val _state = MutableStateFlow(LocalServerState())
    val state: StateFlow<LocalServerState> = _state.asStateFlow()

    @Synchronized
    fun start(preferredPort: Int = DEFAULT_PORT, bindLan: Boolean = false) {
        stop()
        val safePort = preferredPort.coerceIn(1024, 65535)
        val bindAddress = if (bindLan) InetAddress.getByName("0.0.0.0") else InetAddress.getByName("127.0.0.1")

        val socket = try {
            ServerSocket(safePort, 32, bindAddress).apply { reuseAddress = true }
        } catch (_: Exception) {
            // Fall back to an available OS port if the preferred port is occupied
            try {
                ServerSocket(0, 32, bindAddress).apply { reuseAddress = true }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isRunning = false,
                    errorMessage = "Could not bind embedded server: ${e.message ?: "port unavailable"}"
                )
                return
            }
        }

        val actualPort = socket.localPort
        val localIp = if (bindLan) detectLocalIpv4() else null
        serverSocket = socket
        reqCounter.set(0L)
        _state.value = LocalServerState(
            isRunning = true,
            host = if (bindLan) "0.0.0.0" else "127.0.0.1",
            port = actualPort,
            bindLan = bindLan,
            displayUrl = "http://127.0.0.1:$actualPort",
            lanUrl = localIp?.let { "http://$it:$actualPort" },
            startedAtMs = System.currentTimeMillis(),
            requestCount = 0L,
            lastEndpoint = "Started",
            errorMessage = null,
            logs = emptyList()
        )

        acceptJob = serverScope.launch {
            while (isActive && !socket.isClosed) {
                val client = try {
                    socket.accept()
                } catch (_: Exception) {
                    break
                }
                launch(Dispatchers.IO) {
                    handleClient(client)
                }
            }
        }
    }

    @Synchronized
    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _state.value = _state.value.copy(
            isRunning = false,
            lastEndpoint = "Stopped"
        )
    }

    /** Fully releases background coroutine scope when the owning ViewModel is cleared. */
    fun shutdown() {
        stop()
        serverScope.cancel()
    }

    fun clearLogs() {
        _state.value = _state.value.copy(logs = emptyList())
    }

    /**
     * Executes a real HTTP request over loopback against the running in-app server.
     */
    suspend fun callLoopback(
        method: String,
        pathWithQuery: String,
        jsonBody: String? = null
    ): LocalApiProbeResult = withContext(Dispatchers.IO) {
        val current = _state.value
        val t0 = System.nanoTime()
        val timeLabel = formatTime()
        if (!current.isRunning) {
            return@withContext LocalApiProbeResult(
                method = method,
                path = pathWithQuery,
                statusCode = 0,
                latencyMs = 0L,
                responseBody = JSONObject().put("error", "Embedded server is stopped. Tap Start to launch.").toString(2),
                timestamp = timeLabel
            )
        }
        val cleanPath = if (pathWithQuery.startsWith("/")) pathWithQuery else "/$pathWithQuery"
        val url = "http://127.0.0.1:${current.port}$cleanPath"
        return@withContext try {
            val conn = (URI(url).toURL().openConnection() as HttpURLConnection)
            try {
                conn.requestMethod = method
                conn.connectTimeout = 4000
                conn.readTimeout = 10000
                if (method == "POST" && jsonBody != null) {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    val bytes = jsonBody.toByteArray(StandardCharsets.UTF_8)
                    conn.outputStream.use { it.write(bytes) }
                }
                val code = conn.responseCode
                val stream = if (code in 200..399) conn.inputStream else conn.errorStream
                val raw = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
                val formatted = runCatching {
                    when {
                        raw.trimStart().startsWith("{") -> JSONObject(raw).toString(2)
                        raw.trimStart().startsWith("[") -> JSONArray(raw).toString(2)
                        else -> raw
                    }
                }.getOrDefault(raw)
                val ms = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
                LocalApiProbeResult(method, cleanPath, code, ms, formatted, timeLabel)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            val ms = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            LocalApiProbeResult(
                method = method,
                path = cleanPath,
                statusCode = 500,
                latencyMs = ms,
                responseBody = JSONObject().put("error", e.message ?: "Loopback call failed").toString(2),
                timestamp = timeLabel
            )
        }
    }

    private fun handleClient(socket: Socket) {
        val t0 = System.nanoTime()
        var method = "GET"
        var rawPath = "/"
        var statusCode = 500
        try {
            socket.soTimeout = CLIENT_TIMEOUT_MS
            val input = BufferedInputStream(socket.getInputStream())
            val output = BufferedOutputStream(socket.getOutputStream())

            val requestLine = readAsciiLine(input, MAX_HEADER_LINE_BYTES) ?: return
            val parts = requestLine.trim().split(" ")
            if (parts.size < 2) {
                statusCode = 400
                writeResponse(output, 400, "Bad Request", "application/json; charset=utf-8", """{"error":"Malformed request line"}""")
                return
            }
            method = parts[0].uppercase(Locale.US)
            rawPath = parts[1]

            // Parse headers (bounded to prevent memory abuse)
            var contentLength = 0
            var headerCount = 0
            while (headerCount < MAX_HEADERS) {
                val line = readAsciiLine(input, MAX_HEADER_LINE_BYTES) ?: break
                if (line.isEmpty()) break
                headerCount++
                val colon = line.indexOf(':')
                if (colon > 0) {
                    val key = line.substring(0, colon).trim().lowercase(Locale.US)
                    val value = line.substring(colon + 1).trim()
                    if (key == "content-length") {
                        contentLength = value.toIntOrNull()?.coerceIn(0, MAX_BODY_BYTES + 1) ?: 0
                    }
                }
            }

            if (contentLength > MAX_BODY_BYTES) {
                statusCode = 413
                writeResponse(output, 413, "Payload Too Large", "application/json; charset=utf-8", """{"error":"Request body exceeds 256 KB limit"}""")
                return
            }

            val body = if (contentLength > 0) {
                val buf = ByteArray(contentLength)
                var readTotal = 0
                while (readTotal < contentLength) {
                    val n = input.read(buf, readTotal, contentLength - readTotal)
                    if (n <= 0) break
                    readTotal += n
                }
                String(buf, 0, readTotal, StandardCharsets.UTF_8)
            } else ""

            if (method == "OPTIONS") {
                statusCode = 204
                writeResponse(output, 204, "No Content", "text/plain; charset=utf-8", "")
                return
            }

            val (path, queryMap) = splitPathAndQuery(rawPath)
            val response = route(method, path, queryMap, body)
            statusCode = response.statusCode
            writeResponse(output, response.statusCode, response.reason, response.contentType, response.body)
        } catch (e: Exception) {
            statusCode = 500
            runCatching {
                val out = BufferedOutputStream(socket.getOutputStream())
                val err = JSONObject().put("error", e.message ?: "Internal server error").toString()
                writeResponse(out, 500, "Internal Server Error", "application/json; charset=utf-8", err)
            }
        } finally {
            runCatching { socket.close() }
            val elapsedMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            recordLog(method, rawPath, statusCode, elapsedMs)
        }
    }

    private data class HttpReply(
        val statusCode: Int,
        val reason: String,
        val contentType: String,
        val body: String
    )

    private fun jsonReply(status: Int, json: String, reason: String = "OK"): HttpReply =
        HttpReply(status, reason, "application/json; charset=utf-8", json)

    private fun route(
        method: String,
        path: String,
        query: Map<String, String>,
        body: String
    ): HttpReply {
        val cleanPath = path.trimEnd('/').ifEmpty { "/" }
        return when {
            method == "GET" && cleanPath == "/" -> {
                val p = provider.getProfile()
                val s = _state.value
                val html = LocalServerHtmlPage.render(
                    profileName = p?.fullName ?: "Arjun Sharma",
                    cityName = p?.cityName ?: "New Delhi",
                    host = if (s.bindLan) "LAN" else "127.0.0.1",
                    port = s.port
                )
                HttpReply(200, "OK", "text/html; charset=utf-8", html)
            }

            method == "GET" && (cleanPath == "/health" || cleanPath == "/api/status") -> {
                jsonReply(200, buildStatusJson().toString(2))
            }

            method == "GET" && cleanPath == "/api/report" -> {
                val summary = provider.getSummary()
                    ?: return jsonReply(404, """{"error":"No active analysis report. Call POST /api/analyze first."}""", "Not Found")
                jsonReply(200, summary.combinedJson)
            }

            method == "POST" && cleanPath == "/api/analyze" -> {
                val req = if (body.isBlank()) JSONObject() else runCatching { JSONObject(body) }.getOrNull()
                    ?: return jsonReply(400, """{"error":"Invalid JSON request body"}""", "Bad Request")
                val base = provider.getProfile()
                val overrideProfile = if (hasProfileOverride(req)) {
                    val b = base ?: BirthProfile(1L, "Seeker", 1994, 8, 15, 6, 45, 5.5, 28.6139, 77.2090, "New Delhi")
                    BirthProfile(
                        id = b.id,
                        fullName = req.optString("fullName", b.fullName).ifBlank { b.fullName },
                        year = req.optInt("year", b.year).coerceIn(1900, 2100),
                        month = req.optInt("month", b.month).coerceIn(1, 12),
                        day = req.optInt("day", b.day).coerceIn(1, 31),
                        hour = req.optInt("hour", b.hour).coerceIn(0, 23),
                        minute = req.optInt("minute", b.minute).coerceIn(0, 59),
                        timezoneOffsetHours = req.optDouble("timezoneOffsetHours", b.timezoneOffsetHours).coerceIn(-12.0, 14.0),
                        latitude = req.optDouble("latitude", b.latitude).coerceIn(-66.0, 66.0),
                        longitude = req.optDouble("longitude", b.longitude).coerceIn(-180.0, 180.0),
                        cityName = req.optString("cityName", b.cityName).ifBlank { b.cityName },
                        relationship = b.relationship,
                        relationshipCategory = b.relationshipCategory,
                        notes = b.notes,
                        isPrimary = b.isPrimary
                    )
                } else null

                val result = runBlocking {
                    provider.runFullAnalysis(
                        overrideProfile = overrideProfile,
                        palmWidthRatio = if (req.has("palmWidthRatio")) req.optDouble("palmWidthRatio").toFloat() else null,
                        palmFingerRatio = if (req.has("palmFingerRatio")) req.optDouble("palmFingerRatio").toFloat() else null,
                        faceUpperRatio = if (req.has("faceUpperRatio")) req.optDouble("faceUpperRatio").toFloat() else null,
                        faceMiddleRatio = if (req.has("faceMiddleRatio")) req.optDouble("faceMiddleRatio").toFloat() else null,
                        faceLowerRatio = if (req.has("faceLowerRatio")) req.optDouble("faceLowerRatio").toFloat() else null
                    )
                } ?: return jsonReply(400, """{"error":"No birth profile available to analyze"}""", "Bad Request")
                jsonReply(200, result.combinedJson)
            }

            method == "GET" && cleanPath == "/api/jyotish" -> {
                val j = provider.getSummary()?.jyotish
                    ?: return jsonReply(404, """{"error":"Jyotish report unavailable"}""", "Not Found")
                jsonReply(200, j.jsonPayload)
            }

            method == "GET" && cleanPath == "/api/sensitivity" -> {
                val j = provider.getSummary()?.jyotish
                    ?: return jsonReply(404, """{"error":"Jyotish report unavailable"}""", "Not Found")
                val p = provider.getProfile()
                    ?: return jsonReply(400, """{"error":"Active birth profile required"}""", "Bad Request")
                jsonReply(200, BirthTimeSensitivityEngine.analyze(p, j).toJson().toString(2))
            }

            method == "GET" && cleanPath == "/api/conventions" -> {
                val j = provider.getSummary()?.jyotish
                    ?: return jsonReply(404, """{"error":"Jyotish report unavailable"}""", "Not Found")
                jsonReply(200, BirthTimeSensitivityEngine.buildConventionsAndFactsJson(provider.getProfile(), j).toString(2))
            }

            method == "GET" && cleanPath == "/api/nadi" -> {
                val j = provider.getSummary()?.jyotish
                    ?: return jsonReply(404, """{"error":"Jyotish report unavailable"}""", "Not Found")
                jsonReply(200, NadiAstrologyEngine.analyze(provider.getProfile(), j).toJson().toString(2))
            }

            method == "GET" && cleanPath == "/api/bundle" -> {
                val sum = provider.getSummary()
                    ?: return jsonReply(404, """{"error":"No active analysis report. Call POST /api/analyze first."}""", "Not Found")
                val q = query["q"].orEmpty().trim().ifEmpty { "${sum.jyotish.lagnaSignName} ${sum.jyotish.currentMahadasha} nakshatra" }
                val citations = runBlocking { provider.searchRag(q, null) }
                val bundle = BirthTimeSensitivityEngine.buildGroundedLlmBundle(
                    profile = provider.getProfile(),
                    report = sum.jyotish,
                    citations = citations,
                    question = query["q"]?.takeIf { it.isNotBlank() }
                )
                jsonReply(200, bundle.toString(2))
            }

            method == "GET" && cleanPath == "/api/profiles" -> {
                val list = provider.getAllProfiles().ifEmpty { listOfNotNull(provider.getProfile()) }
                val arr = JSONArray()
                list.forEach { p ->
                    arr.put(JSONObject().apply {
                        put("id", p.id)
                        put("full_name", p.fullName)
                        put("relationship", p.relationship)
                        put("relationship_category", p.relationshipCategory)
                        put("is_primary", p.isPrimary)
                        put("date", p.formattedDate())
                        put("time", p.formattedTime())
                        put("city", p.cityName)
                        put("timezone_offset_hours", p.timezoneOffsetHours)
                    })
                }
                jsonReply(200, JSONObject().put("count", list.size).put("profiles", arr).toString(2))
            }

            method == "GET" && cleanPath == "/api/circle" -> {
                val ov = provider.getCircleOverview()
                val obj = if (ov == null) {
                    JSONObject()
                        .put("total_members", 0)
                        .put("summary", "No circle members saved yet.")
                        .put("pairs", JSONArray())
                } else {
                    JSONObject().apply {
                        put("primary_name", ov.primaryName)
                        put("total_members", ov.totalMembers)
                        put("family_count", ov.familyCount)
                        put("career_count", ov.careerCount)
                        put("social_count", ov.socialCount)
                        put("family_harmony_score", ov.familyHarmonyScore ?: JSONObject.NULL)
                        put("career_team_score", ov.careerTeamScore ?: JSONObject.NULL)
                        put("summary", ov.summaryText)
                        put("pairs", JSONArray().apply {
                            ov.pairReports.forEach { r ->
                                put(JSONObject().apply {
                                    put("member_name", r.memberProfile.fullName)
                                    put("relationship", r.relationshipType.label)
                                    put("focus", r.focus.id)
                                    put("overall_score", r.overallScore)
                                    put("harmony_band", r.harmonyBand)
                                    put("career_tip", r.careerCollaborationTip)
                                    put("family_tip", r.familyDynamicsTip)
                                })
                            }
                        })
                    }
                }
                jsonReply(200, obj.toString(2))
            }

            method == "GET" && cleanPath == "/api/numerology" -> {
                val n = provider.getSummary()?.numerology
                    ?: return jsonReply(404, """{"error":"Numerology report unavailable"}""", "Not Found")
                jsonReply(200, n.jsonPayload)
            }

            method == "GET" && cleanPath == "/api/palmistry" -> {
                val p = provider.getSummary()?.palmistry
                    ?: return jsonReply(404, """{"error":"Palmistry report unavailable"}""", "Not Found")
                jsonReply(200, p.jsonPayload)
            }

            method == "GET" && cleanPath == "/api/face" -> {
                val f = provider.getSummary()?.faceReading
                    ?: return jsonReply(404, """{"error":"Face reading report unavailable"}""", "Not Found")
                jsonReply(200, f.jsonPayload)
            }

            method == "GET" && cleanPath == "/api/dashas" -> {
                val j = provider.getSummary()?.jyotish
                    ?: return jsonReply(404, """{"error":"Dasha timeline unavailable"}""", "Not Found")
                val out = JSONObject().apply {
                    put("current_mahadasha", j.currentMahadasha)
                    put("current_antardasha", j.currentAntardasha)
                    put("current_pratyantardasha", j.currentPratyantardasha)
                    put("vimshottari", JSONArray().apply {
                        j.dashas.forEach { d ->
                            put(JSONObject().apply {
                                put("lord", d.lord)
                                put("start", d.startDateStr)
                                put("end", d.endDateStr)
                                put("years", d.durationYears)
                                put("is_current", d.isCurrent)
                                put("antardashas", JSONArray().apply {
                                    d.antardashas.forEach { ad ->
                                        put(JSONObject().apply {
                                            put("lord", ad.lord)
                                            put("start", ad.startDateStr)
                                            put("end", ad.endDateStr)
                                            put("is_current", ad.isCurrent)
                                            put("prediction", ad.prediction)
                                            put("events", JSONArray().apply {
                                                ad.lifeEvents.forEach { ev ->
                                                    put(JSONObject().apply {
                                                        put("category", ev.category.label)
                                                        put("title", ev.title)
                                                        put("guidance", ev.guidance)
                                                        put("favorability", ev.favorability)
                                                    })
                                                }
                                            })
                                        })
                                    }
                                })
                            })
                        }
                    })
                    put("yogini", JSONArray().apply {
                        j.yoginiDashas.forEach { y ->
                            put(JSONObject().apply {
                                put("yogini", y.yoginiName)
                                put("lord", y.planetRuler)
                                put("cycle", y.cycleNumber)
                                put("start", y.startDateStr)
                                put("end", y.endDateStr)
                                put("is_current", y.isCurrent)
                                put("quality", y.quality)
                                put("antardashas", JSONArray().apply {
                                    y.antardashas.forEach { ad ->
                                        put(JSONObject().apply {
                                            put("yogini", ad.yoginiName)
                                            put("lord", ad.planetRuler)
                                            put("start", ad.startDateStr)
                                            put("end", ad.endDateStr)
                                            put("is_current", ad.isCurrent)
                                            put("prediction", ad.prediction)
                                        })
                                    }
                                })
                            })
                        }
                    })
                }
                jsonReply(200, out.toString(2))
            }

            method == "GET" && cleanPath == "/api/vargas" -> {
                val j = provider.getSummary()?.jyotish
                    ?: return jsonReply(404, """{"error":"Varga charts unavailable"}""", "Not Found")
                val arr = JSONArray()
                j.allDivisionalCharts.forEach { c ->
                    arr.put(JSONObject().apply {
                        put("code", c.code)
                        put("title", c.title)
                        put("divisor", c.divisor)
                        put("lagna_sign", c.lagnaSignName)
                        put("placement_count", c.placements.size)
                    })
                }
                jsonReply(200, JSONObject().put("charts", arr).toString(2))
            }

            method == "GET" && cleanPath.startsWith("/api/vargas/") -> {
                val code = cleanPath.removePrefix("/api/vargas/").uppercase(Locale.US)
                val j = provider.getSummary()?.jyotish
                    ?: return jsonReply(404, """{"error":"Varga charts unavailable"}""", "Not Found")
                val chart = j.allDivisionalCharts.firstOrNull { it.code.equals(code, ignoreCase = true) }
                    ?: return jsonReply(404, """{"error":"Unknown divisional chart code: $code"}""", "Not Found")
                val obj = JSONObject().apply {
                    put("code", chart.code)
                    put("title", chart.title)
                    put("divisor", chart.divisor)
                    put("lagna_sign", chart.lagnaSignName)
                    put("prediction", chart.prediction)
                    put("placements", JSONArray().apply {
                        chart.placements.forEach { p ->
                            put(JSONObject().apply {
                                put("planet", p.planet)
                                put("symbol", p.symbol)
                                put("sign", p.signName)
                                put("house", p.house)
                                put("retrograde", p.isRetrograde)
                            })
                        }
                    })
                }
                jsonReply(200, obj.toString(2))
            }

            method == "GET" && cleanPath == "/api/rag/search" -> {
                val q = query["q"].orEmpty().trim().ifEmpty { "jupiter career" }
                val domain = query["domain"]?.takeIf { it.isNotBlank() && it != "all" }
                val ayanamshaParam = query["ayanamsha"]?.takeIf { it.isNotBlank() }
                val chartSysParam = query["chart_system"]?.takeIf { it.isNotBlank() }
                val hits = runBlocking { provider.searchRag(q, domain) }
                    .let { list ->
                        if (ayanamshaParam != null) list.filter { it.ayanamsha.contains(ayanamshaParam, ignoreCase = true) } else list
                    }
                    .let { list ->
                        if (chartSysParam != null) list.filter { it.chartSystem.contains(chartSysParam, ignoreCase = true) } else list
                    }
                val arr = JSONArray()
                hits.forEach { c ->
                    arr.put(JSONObject().apply {
                        put("id", c.id)
                        put("domain", c.domain)
                        put("folder_path", c.folderPath)
                        put("source_title", c.sourceTitle)
                        put("ayanamsha", c.ayanamsha)
                        put("chart_system", c.chartSystem)
                        put("source_dataset", c.sourceDataset)
                        put("tags", c.tags)
                        put("score", c.score.toDouble())
                        put("snippet", c.snippet)
                    })
                }
                val out = JSONObject()
                    .put("query", q)
                    .put("domain", domain ?: "all")
                    .put("ayanamsha_filter", ayanamshaParam ?: "all")
                    .put("chart_system_filter", chartSysParam ?: "all")
                    .put("results", arr)
                jsonReply(200, out.toString(2))
            }

            method == "GET" && cleanPath == "/api/mcp/tools" -> {
                val arr = JSONArray()
                McpToolRegistry.availableTools.forEach { t ->
                    arr.put(JSONObject().apply {
                        put("name", t.name)
                        put("domain", t.domain)
                        put("description", t.description)
                    })
                }
                jsonReply(200, JSONObject().put("tools", arr).toString(2))
            }

            method == "POST" && (cleanPath == "/api/mcp/call" || cleanPath == "/mcp") -> {
                val req = if (body.isBlank()) JSONObject() else runCatching { JSONObject(body) }.getOrNull()
                    ?: return jsonReply(400, """{"error":"Invalid JSON-RPC payload"}""", "Bad Request")
                val rpcMethod = req.optString("method", "tools/call")
                if (rpcMethod == "tools/list") {
                    val tools = JSONArray()
                    McpToolRegistry.availableTools.forEach { t ->
                        tools.put(JSONObject().put("name", t.name).put("description", t.description).put("domain", t.domain))
                    }
                    val resp = JSONObject()
                        .put("jsonrpc", "2.0")
                        .put("id", req.opt("id") ?: 1)
                        .put("result", JSONObject().put("tools", tools))
                    return jsonReply(200, resp.toString(2))
                }
                val params = req.optJSONObject("params")
                val toolName = params?.optString("name")?.takeIf { it.isNotBlank() }
                    ?: req.optString("name").takeIf { it.isNotBlank() }
                    ?: "libre_jyotish.get_active_dasha"
                val rec = McpToolRegistry.invokeLocal(toolName, provider.getSummary(), profile = provider.getProfile())
                jsonReply(200, rec.responseJson)
            }

            method == "POST" && cleanPath == "/api/chat" -> {
                val req = if (body.isBlank()) JSONObject() else runCatching { JSONObject(body) }.getOrNull()
                    ?: return jsonReply(400, """{"error":"Invalid JSON body"}""", "Bad Request")
                val question = req.optString("question", req.optString("query")).trim()
                if (question.isEmpty()) {
                    return jsonReply(400, """{"error":"Missing 'question' field"}""", "Bad Request")
                }
                val ans = runBlocking { provider.answerChat(question) }
                jsonReply(200, ans.toString(2))
            }

            method !in setOf("GET", "POST", "OPTIONS") -> {
                jsonReply(405, """{"error":"Method not allowed"}""", "Method Not Allowed")
            }

            else -> {
                jsonReply(
                    404,
                    JSONObject()
                        .put("error", "Route not found: $cleanPath")
                        .put("available_endpoints", JSONArray(KNOWN_ENDPOINTS))
                        .toString(2),
                    "Not Found"
                )
            }
        }
    }

    private fun buildStatusJson(): JSONObject {
        val st = _state.value
        val profile = provider.getProfile()
        val sum = provider.getSummary()
        val uptimeSec = if (st.isRunning && st.startedAtMs > 0L) (System.currentTimeMillis() - st.startedAtMs) / 1000L else 0L
        return JSONObject().apply {
            put("server", "SutraVeda Embedded Local Analysis Server")
            put("status", if (st.isRunning) "online" else "stopped")
            put("mode", "100%_in_app_offline")
            put("url", st.displayUrl)
            put("bind_lan", st.bindLan)
            put("port", st.port)
            put("uptime_sec", uptimeSec)
            put("requests_served", reqCounter.get())
            put("profile", profile?.fullName ?: "None")
            put("city", profile?.cityName ?: "None")
            put("voice", provider.getVoiceStatusText())
            put("modules", JSONObject().apply {
                put("vedic_jyotish", sum != null)
                put("divisional_charts_count", sum?.jyotish?.allDivisionalCharts?.size ?: 0)
                put("vimshottari_mahadashas", sum?.jyotish?.dashas?.size ?: 0)
                put("yogini_mahadashas", sum?.jyotish?.yoginiDashas?.size ?: 0)
                put("numerology", sum != null)
                put("palmistry_21pt", sum != null)
                put("face_samudrika", sum != null)
                put("rag_kb_chunks", provider.getKnowledgeChunkCount())
                put("chat_messages", provider.getChatMessageCount())
                put("mcp_tools", McpToolRegistry.availableTools.size)
            })
            if (sum != null) {
                put("summary", JSONObject().apply {
                    put("lagna", sum.jyotish.lagnaSignName)
                    put("moon_sign", sum.jyotish.moonSign)
                    put("mahadasha", sum.jyotish.currentMahadasha)
                    put("antardasha", sum.jyotish.currentAntardasha)
                    put("moolank", sum.numerology.moolank)
                    put("bhagyank", sum.numerology.bhagyank)
                    put("palm_element", sum.palmistry.handElement)
                    put("face_archetype", sum.faceReading.faceArchetype.substringBefore(" "))
                    put("parallel_latency_ms", sum.totalParallelMs)
                })
            }
            put("endpoints", JSONArray(KNOWN_ENDPOINTS))
        }
    }

    private fun hasProfileOverride(obj: JSONObject): Boolean {
        return obj.has("fullName") || obj.has("year") || obj.has("month") ||
            obj.has("day") || obj.has("hour") || obj.has("minute") ||
            obj.has("latitude") || obj.has("longitude") || obj.has("cityName")
    }

    private fun writeResponse(
        output: BufferedOutputStream,
        status: Int,
        reason: String,
        contentType: String,
        body: String
    ) {
        val bodyBytes = body.toByteArray(StandardCharsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 $status $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        output.write(headers.toByteArray(StandardCharsets.ISO_8859_1))
        if (bodyBytes.isNotEmpty()) output.write(bodyBytes)
        output.flush()
    }

    private fun readAsciiLine(input: BufferedInputStream, maxLen: Int): String? {
        val out = ByteArrayOutputStream()
        var b: Int
        var sawAny = false
        while (out.size() < maxLen) {
            b = input.read()
            if (b == -1) return if (sawAny) out.toString(StandardCharsets.ISO_8859_1.name()) else null
            sawAny = true
            if (b == '\n'.code) break
            if (b != '\r'.code) out.write(b)
        }
        return out.toString(StandardCharsets.ISO_8859_1.name())
    }

    private fun splitPathAndQuery(raw: String): Pair<String, Map<String, String>> {
        val qIdx = raw.indexOf('?')
        if (qIdx < 0) return raw to emptyMap()
        val path = raw.substring(0, qIdx)
        val qs = raw.substring(qIdx + 1)
        val map = mutableMapOf<String, String>()
        qs.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val eq = pair.indexOf('=')
            if (eq > 0) {
                val k = runCatching { URLDecoder.decode(pair.substring(0, eq), "UTF-8") }.getOrDefault(pair.substring(0, eq))
                val v = runCatching { URLDecoder.decode(pair.substring(eq + 1), "UTF-8") }.getOrDefault(pair.substring(eq + 1))
                map[k] = v
            }
        }
        return path to map
    }

    private fun recordLog(method: String, path: String, statusCode: Int, latencyMs: Long) {
        val count = reqCounter.incrementAndGet()
        val entry = ServerLogEntry(
            id = logSeq.getAndIncrement(),
            timestamp = formatTime(),
            method = method,
            path = path.take(64),
            statusCode = statusCode,
            latencyMs = latencyMs
        )
        val prev = _state.value
        _state.value = prev.copy(
            requestCount = count,
            lastEndpoint = "$method ${path.take(40)} ($statusCode)",
            logs = (listOf(entry) + prev.logs).take(MAX_LOGS)
        )
    }

    private fun formatTime(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    private fun detectLocalIpv4(): String? = runCatching {
        val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
        while (ifaces.hasMoreElements()) {
            val ni = ifaces.nextElement()
            if (!ni.isUp || ni.isLoopback) continue
            val addrs = ni.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress) {
                    return addr.hostAddress
                }
            }
        }
        null
    }.getOrNull()

    companion object {
        const val DEFAULT_PORT = 8765
        private const val CLIENT_TIMEOUT_MS = 5000
        private const val MAX_HEADER_LINE_BYTES = 4096
        private const val MAX_HEADERS = 64
        private const val MAX_BODY_BYTES = 262_144
        private const val MAX_LOGS = 25

        val KNOWN_ENDPOINTS = listOf(
            "GET /",
            "GET /health",
            "GET /api/status",
            "POST /api/analyze",
            "GET /api/report",
            "GET /api/bundle",
            "GET /api/sensitivity",
            "GET /api/conventions",
            "GET /api/nadi",
            "GET /api/profiles",
            "GET /api/circle",
            "GET /api/jyotish",
            "GET /api/dashas",
            "GET /api/vargas",
            "GET /api/vargas/D9",
            "GET /api/numerology",
            "GET /api/palmistry",
            "GET /api/face",
            "GET /api/rag/search?q=jupiter",
            "GET /api/mcp/tools",
            "POST /api/mcp/call",
            "POST /api/chat"
        )
    }
}
