package com.nitinjugal.sutraveda.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.engine.LocalApiProbeResult
import com.nitinjugal.sutraveda.engine.LocalServerState
import com.nitinjugal.sutraveda.engine.McpToolRegistry
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import com.nitinjugal.sutraveda.voice.VoiceRuntimeStatus
import kotlinx.coroutines.delay

private data class EndpointPreset(
    val label: String,
    val method: String,
    val path: String,
    val body: String? = null
)

private val SERVER_ENDPOINTS = listOf(
    EndpointPreset("Status", "GET", "/api/status"),
    EndpointPreset("Analyze All", "POST", "/api/analyze", "{}"),
    EndpointPreset("Full Report", "GET", "/api/report"),
    EndpointPreset("Jyotish", "GET", "/api/jyotish"),
    EndpointPreset("Dashas", "GET", "/api/dashas"),
    EndpointPreset("Vargas", "GET", "/api/vargas"),
    EndpointPreset("D9 Navamsa", "GET", "/api/vargas/D9"),
    EndpointPreset("Numerology", "GET", "/api/numerology"),
    EndpointPreset("Palmistry", "GET", "/api/palmistry"),
    EndpointPreset("Face", "GET", "/api/face"),
    EndpointPreset("Sensitivity", "GET", "/api/sensitivity"),
    EndpointPreset("Conventions", "GET", "/api/conventions"),
    EndpointPreset("RAG Search", "GET", "/api/rag/search?q=jupiter%20career"),
    EndpointPreset("MCP Tools", "GET", "/api/mcp/tools"),
    EndpointPreset("MCP Call", "POST", "/api/mcp/call", """{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"libre_jyotish.check_birth_time_sensitivity"}}""")
)

@Composable
fun ServerHubScreen(
    serverState: LocalServerState,
    profile: BirthProfile?,
    summary: PipelineRunSummary?,
    knowledgeCount: Int,
    chatCount: Int,
    voiceStatus: VoiceRuntimeStatus,
    lastProbe: LocalApiProbeResult?,
    isProbing: Boolean,
    onStartServer: (Int, Boolean) -> Unit,
    onStopServer: () -> Unit,
    onClearLogs: () -> Unit,
    onInvokeEndpoint: (method: String, path: String, body: String?) -> Unit,
    onSendServerChat: (String) -> Unit,
    onOpenOracle: () -> Unit,
    onOpenCharts: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var portInput by remember(serverState.port) { mutableStateOf(serverState.port.toString()) }
    var bindLan by remember(serverState.bindLan) { mutableStateOf(serverState.bindLan) }
    var quickQuery by remember { mutableStateOf("") }
    var showRawResponse by remember { mutableStateOf(true) }
    var uptimeSec by remember { mutableLongStateOf(0L) }

    LaunchedEffect(serverState.isRunning, serverState.startedAtMs) {
        while (serverState.isRunning && serverState.startedAtMs > 0L) {
            uptimeSec = ((System.currentTimeMillis() - serverState.startedAtMs) / 1000L).coerceAtLeast(0L)
            delay(1000)
        }
        if (!serverState.isRunning) uptimeSec = 0L
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "All-in-One Analysis Server",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Embedded HTTP + MCP server running inside the app • 100% offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Embedded Server Status & Controls Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (serverState.isRunning) MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (serverState.isRunning) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.tertiary
                                    )
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (serverState.isRunning) "In-App Server ONLINE" else "Server Stopped",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = serverState.displayUrl + (serverState.lanUrl?.let { " • LAN: $it" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("SutraVeda Server URL", serverState.displayUrl))
                                },
                                modifier = Modifier.testTag("server_copy_url_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.cd_copy_server_url))
                            }
                            IconButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, serverState.displayUrl.toUri()))
                                    }
                                },
                                enabled = serverState.isRunning,
                                modifier = Modifier.testTag("server_open_browser_button")
                            ) {
                                Icon(Icons.Filled.OpenInBrowser, contentDescription = stringResource(R.string.cd_open_server_browser))
                            }
                        }
                    }

                    // Live Metrics Row
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ServerMetricPill("Uptime", formatUptime(uptimeSec), Modifier.weight(1f))
                        ServerMetricPill("Requests", serverState.requestCount.toString(), Modifier.weight(1f))
                        ServerMetricPill("Pipeline", "${summary?.totalParallelMs ?: 0} ms", Modifier.weight(1f))
                        ServerMetricPill("KB Docs", knowledgeCount.toString(), Modifier.weight(1f))
                    }

                    if (!serverState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = serverState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    // Port & LAN Access Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = portInput,
                            onValueChange = { portInput = it.filter(Char::isDigit).take(5) },
                            label = { Text("Port") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .width(106.dp)
                                .testTag("server_port_input")
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Wi-Fi LAN Access", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = if (bindLan) "0.0.0.0 (same Wi-Fi)" else "127.0.0.1 (device only)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = bindLan,
                                onCheckedChange = {
                                    bindLan = it
                                    if (serverState.isRunning) {
                                        onStartServer(portInput.toIntOrNull() ?: 8765, it)
                                    }
                                },
                                modifier = Modifier.testTag("server_lan_switch")
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (serverState.isRunning) {
                            OutlinedButton(
                                onClick = onStopServer,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.tertiary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("server_stop_button")
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Stop")
                            }
                            Button(
                                onClick = { onStartServer(portInput.toIntOrNull() ?: 8765, bindLan) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("server_restart_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restart")
                            }
                        } else {
                            Button(
                                onClick = { onStartServer(portInput.toIntOrNull() ?: 8765, bindLan) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("server_start_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Start In-App Server")
                            }
                        }
                    }
                }
            }
        }

        // 2. Unified Active Reading + Quick Feature Launchers (All in One Place)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unified Workspace", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = profile?.let { "${it.fullName} • ${it.cityName}" } ?: "No active profile",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Icon(Icons.Filled.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }

                    if (summary != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatPillCard("Lagna", summary.jyotish.lagnaSignName, "Moon ${summary.jyotish.moonSign}", Modifier.weight(1f))
                            StatPillCard("Dasha", summary.jyotish.currentMahadasha, summary.jyotish.currentAntardasha, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatPillCard("Anka", "${summary.numerology.moolank} / ${summary.numerology.bhagyank}", "Year ${summary.numerology.personalYear}", Modifier.weight(1f))
                            StatPillCard("Samudrika", summary.palmistry.handElement, summary.faceReading.faceArchetype.substringBefore(" "), Modifier.weight(1f))
                        }
                    }

                    Button(
                        onClick = { onInvokeEndpoint("POST", "/api/analyze", "{}") },
                        enabled = serverState.isRunning && !isProbing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("server_run_all_button")
                    ) {
                        if (isProbing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Run All 4 Engines via Server (POST /api/analyze)")
                    }

                    // 1-Tap Jump Links to Every Module
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModuleShortcutChip("Oracle Chat", Icons.Filled.Forum, onOpenOracle, "hub_jump_oracle")
                        ModuleShortcutChip("D1–D60 & Dashas", Icons.Filled.AutoGraph, onOpenCharts, "hub_jump_charts")
                        ModuleShortcutChip("RAG Library", Icons.AutoMirrored.Filled.MenuBook, onOpenLibrary, "hub_jump_library")
                        ModuleShortcutChip("Profile & Voice", Icons.Filled.Person, onOpenProfile, "hub_jump_profile")
                    }
                }
            }
        }

        // 3. Quick Server Chat Query (POST /api/chat)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ask Analysis Server", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Runs local RAG + MCP tool dispatch + multi-domain synthesis via POST /api/chat",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quickQuery,
                            onValueChange = { quickQuery = it },
                            placeholder = { Text("Ask about dasha, career, Lo Shu, palm...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("server_chat_input")
                        )
                        Button(
                            onClick = {
                                val q = quickQuery.trim().ifEmpty { "Summarize my current dasha and career outlook" }
                                onSendServerChat(q)
                            },
                            enabled = serverState.isRunning && !isProbing,
                            modifier = Modifier.testTag("server_chat_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send query to in-app server", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // 4. All Modules Live Matrix
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Integrated Modules Status", style = MaterialTheme.typography.titleLarge)
                    val rows = listOf(
                        Triple("OpenJyotish D1–D60", "${summary?.jyotish?.allDivisionalCharts?.size ?: 0} charts", summary != null),
                        Triple("Vimshottari & Yogini", "${summary?.jyotish?.dashas?.size ?: 0} / ${summary?.jyotish?.yoginiDashas?.size ?: 0} cycles", summary != null),
                        Triple("Anka & Lo Shu", "M${summary?.numerology?.moolank ?: "-"} B${summary?.numerology?.bhagyank ?: "-"}", summary != null),
                        Triple("Palmistry 21-pt", summary?.palmistry?.handElement ?: "Ready", summary != null),
                        Triple("Face Samudrika", summary?.faceReading?.faceArchetype?.substringBefore(" ") ?: "Ready", summary != null),
                        Triple("Local RAG KB", "$knowledgeCount chunks", knowledgeCount > 0),
                        Triple("MCP Tool Server", "${McpToolRegistry.availableTools.size} tools", serverState.isRunning),
                        Triple("Offline Voice", if (voiceStatus.sttAvailable) "STT + ${voiceStatus.offlineVoiceCount} TTS" else "${voiceStatus.offlineVoiceCount} TTS", true)
                    )
                    rows.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (title, meta, ok) ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (ok) MaterialTheme.colorScheme.secondary
                                                        else MaterialTheme.colorScheme.tertiary
                                                    )
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "Conversation history stored locally: $chatCount messages",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4b. Hybrid Open-Source Architecture (Deterministic Math + RAG + MCP)
        item {
            OpenSourceStackArchitectureCard(
                isServerRunning = serverState.isRunning,
                isProbing = isProbing,
                onProbeSensitivity = { onInvokeEndpoint("GET", "/api/sensitivity", null) },
                onProbeConventions = { onInvokeEndpoint("GET", "/api/conventions", null) }
            )
        }

        // 5. Interactive Loopback API Console
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Live Endpoint Console", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Tap any endpoint to call your embedded server over real loopback HTTP:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SERVER_ENDPOINTS.forEach { ep ->
                            FilterChip(
                                selected = lastProbe?.path == ep.path && lastProbe.method == ep.method,
                                onClick = { onInvokeEndpoint(ep.method, ep.path, ep.body) },
                                label = { Text("${ep.method} ${ep.label}") },
                                modifier = Modifier.testTag("server_ep_${ep.label.lowercase().replace(" ", "_")}")
                            )
                        }
                    }

                    if (lastProbe != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${lastProbe.method} ${lastProbe.path}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "HTTP ${lastProbe.statusCode} • ${lastProbe.latencyMs}ms",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (lastProbe.statusCode in 200..299) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                                    )
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Server JSON", lastProbe.responseBody))
                                        }
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.cd_copy_json), modifier = Modifier.size(18.dp))
                                    }
                                }
                                TextButton(onClick = { showRawResponse = !showRawResponse }) {
                                    Text(if (showRawResponse) "Hide JSON Preview" else "Show JSON Preview")
                                }
                                if (showRawResponse) {
                                    val previewText = if (lastProbe.responseBody.length > 3500) {
                                        lastProbe.responseBody.take(3500) + "\n... (truncated for display, use Copy for full JSON)"
                                    } else {
                                        lastProbe.responseBody
                                    }
                                    Text(
                                        text = previewText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Live Request Log Stream
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Server Request Log", style = MaterialTheme.typography.titleLarge)
                        TextButton(
                            onClick = onClearLogs,
                            enabled = serverState.logs.isNotEmpty(),
                            modifier = Modifier.testTag("server_clear_logs_button")
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                    if (serverState.logs.isEmpty()) {
                        Text(
                            text = "No requests recorded yet. Tap an endpoint above or open the server URL in your browser.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        serverState.logs.take(10).forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${entry.timestamp}  ${entry.method} ${entry.path}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${entry.statusCode} • ${entry.latencyMs}ms",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (entry.statusCode in 200..299) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        }
    }
}

@Composable
private fun ModuleShortcutChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, maxLines = 1)
    }
}

private fun formatUptime(sec: Long): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) "${h}h ${m}m" else if (m > 0) "${m}m ${s}s" else "${s}s"
}
