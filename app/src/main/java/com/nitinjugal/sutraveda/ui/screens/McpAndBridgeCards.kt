package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.nitinjugal.sutraveda.engine.BridgeHealthReport
import com.nitinjugal.sutraveda.engine.McpToolRegistry
import com.nitinjugal.sutraveda.engine.PythonOrchestratorExporter
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.LocalBridgeConfig
import com.nitinjugal.sutraveda.model.McpToolCallRecord

/**
 * Interactive LibreJyotish MCP Tool Console + Optional Local-LAN Ollama/ChromaDB Bridge
 * + Ready-to-run Python Orchestrator script exporter.
 */
@Composable
fun McpAndBridgeCards(
    profile: BirthProfile?,
    bridgeConfig: LocalBridgeConfig,
    bridgeHealth: BridgeHealthReport?,
    lastMcpCall: McpToolCallRecord?,
    onInvokeTool: (String) -> Unit,
    onUpdateBridgeConfig: (LocalBridgeConfig) -> Unit,
    onProbeBridge: () -> Unit
) {
    val context = LocalContext.current
    var showMcpResponse by remember { mutableStateOf(true) }
    var showPythonScript by remember { mutableStateOf(false) }

    val pythonScript = remember(profile, bridgeConfig) {
        PythonOrchestratorExporter.buildScript(profile, bridgeConfig)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Live LibreJyotish MCP Tool Console
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Hub, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("LibreJyotish MCP Tool Console", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "Invoke live JSON-RPC 2.0 tools against your chart math without recomputing the pipeline:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    McpToolRegistry.availableTools.forEach { tool ->
                        FilterChip(
                            selected = lastMcpCall?.toolName == tool.name,
                            onClick = { onInvokeTool(tool.name) },
                            label = { Text(tool.name.substringAfter('.'), style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.testTag("mcp_tool_${tool.name.substringAfter('.')}")
                        )
                    }
                }
                if (lastMcpCall != null) {
                    CollapsibleJsonCard(
                        title = "${lastMcpCall.toolName} (${lastMcpCall.source} • ${lastMcpCall.latencyMs}ms)",
                        json = lastMcpCall.responseJson,
                        expanded = showMcpResponse,
                        onToggle = { showMcpResponse = !showMcpResponse }
                    )
                }
            }
        }

        // 2. Optional Local-LAN Ollama / ChromaDB / MCP Server Bridge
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Open-Source LLM & Companion Bridge", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Connect Ollama, llama.cpp, LM Studio, or vLLM (Qwen 2.5, Aya Expanse Indic, Gemma 2, Llama 3.1, DeepSeek-R1)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = bridgeConfig.bridgeEnabled,
                        onCheckedChange = { onUpdateBridgeConfig(bridgeConfig.copy(bridgeEnabled = it)) },
                        modifier = Modifier.testTag("switch_lan_bridge")
                    )
                }
                Text("1-Tap Open-Source Model Presets", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.nitinjugal.sutraveda.model.OPEN_SOURCE_LLM_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = bridgeConfig.ollamaChatModel == preset.modelName && bridgeConfig.llmProvider == preset.provider,
                            onClick = {
                                onUpdateBridgeConfig(
                                    bridgeConfig.copy(
                                        llmProvider = preset.provider,
                                        ollamaChatModel = preset.modelName,
                                        ollamaBaseUrl = preset.defaultUrl
                                    )
                                )
                            },
                            label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("llm_preset_${preset.id}")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = bridgeConfig.llmProvider == "ollama",
                        onClick = { onUpdateBridgeConfig(bridgeConfig.copy(llmProvider = "ollama")) },
                        label = { Text("Ollama (/api/chat)", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = bridgeConfig.llmProvider == "openai_compat",
                        onClick = { onUpdateBridgeConfig(bridgeConfig.copy(llmProvider = "openai_compat")) },
                        label = { Text("OpenAI-Compat (/v1)", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                OutlinedTextField(
                    value = bridgeConfig.ollamaBaseUrl,
                    onValueChange = { onUpdateBridgeConfig(bridgeConfig.copy(ollamaBaseUrl = it)) },
                    label = { Text(if (bridgeConfig.llmProvider == "openai_compat") "Server URL (llama.cpp / LM Studio / vLLM)" else "Ollama LAN URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bridgeConfig.ollamaChatModel,
                        onValueChange = { onUpdateBridgeConfig(bridgeConfig.copy(ollamaChatModel = it)) },
                        label = { Text("Chat Model") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bridgeConfig.ollamaEmbedModel,
                        onValueChange = { onUpdateBridgeConfig(bridgeConfig.copy(ollamaEmbedModel = it)) },
                        label = { Text("Embed Model") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = bridgeConfig.chromaBaseUrl,
                    onValueChange = { onUpdateBridgeConfig(bridgeConfig.copy(chromaBaseUrl = it)) },
                    label = { Text("ChromaDB Local Server URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bridgeConfig.mcpServerUrl,
                    onValueChange = { onUpdateBridgeConfig(bridgeConfig.copy(mcpServerUrl = it)) },
                    label = { Text("LibreJyotish MCP Endpoint") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = onProbeBridge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("probe_bridge_button")
                ) {
                    Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Probe Local LAN Health")
                }
                if (bridgeHealth != null) {
                    Text(
                        text = bridgeHealth.summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // 3. Export Python Orchestrator Script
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
                    Text("sutraveda_orchestrator.py", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Row {
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("sutraveda_orchestrator.py", pythonScript))
                            },
                            modifier = Modifier.testTag("copy_python_script_btn")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Python orchestrator")
                        }
                        IconButton(
                            onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "sutraveda_orchestrator.py")
                                    putExtra(Intent.EXTRA_TEXT, pythonScript)
                                }
                                context.startActivity(Intent.createChooser(share, "Share Python Orchestrator"))
                            },
                            modifier = Modifier.testTag("share_python_script_btn")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share Python orchestrator")
                        }
                    }
                }
                CollapsibleJsonCard(
                    title = "Preview Python Orchestrator (OpenJyotish + Chroma + Ollama)",
                    json = pythonScript,
                    expanded = showPythonScript,
                    onToggle = { showPythonScript = !showPythonScript }
                )
            }
        }
    }
}
