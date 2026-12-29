package com.nitinjugal.sutraveda.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.data.VoiceSettings
import com.nitinjugal.sutraveda.engine.BridgeHealthReport
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CityOption
import com.nitinjugal.sutraveda.model.LocalBridgeConfig
import com.nitinjugal.sutraveda.model.McpToolCallRecord
import com.nitinjugal.sutraveda.model.OfflineCityGazetteer
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import com.nitinjugal.sutraveda.voice.VoiceRuntimeStatus

@Composable
fun ProfilePipelineScreen(
    profile: BirthProfile?,
    summary: PipelineRunSummary?,
    isRunning: Boolean,
    voiceSettings: VoiceSettings,
    voiceStatus: VoiceRuntimeStatus,
    bridgeConfig: LocalBridgeConfig = LocalBridgeConfig(),
    bridgeHealth: BridgeHealthReport? = null,
    lastMcpCall: McpToolCallRecord? = null,
    citySearchResults: List<CityOption> = OfflineCityGazetteer.cities,
    isSearchingCities: Boolean = false,
    onSearchCities: (String) -> Unit = {},
    onInvokeMcpTool: (String) -> Unit = {},
    onUpdateBridgeConfig: (LocalBridgeConfig) -> Unit = {},
    onProbeBridge: () -> Unit = {},
    onSaveAndRun: (BirthProfile) -> Unit,
    onLoadSample: () -> Unit,
    onRerunParallel: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onToggleOfflineStt: () -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onTestVoice: (String) -> Unit,
    onToggleDarkTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var fullName by remember(profile) { mutableStateOf(profile?.fullName ?: "") }
    var year by remember(profile) { mutableStateOf(profile?.year?.toString() ?: "1994") }
    var month by remember(profile) { mutableStateOf(profile?.month?.toString() ?: "8") }
    var day by remember(profile) { mutableStateOf(profile?.day?.toString() ?: "15") }
    var hour by remember(profile) { mutableStateOf(profile?.hour?.toString() ?: "6") }
    var minute by remember(profile) { mutableStateOf(profile?.minute?.toString() ?: "45") }
    var cityName by remember(profile) { mutableStateOf(profile?.cityName ?: "New Delhi") }
    var latText by remember(profile) { mutableStateOf(profile?.latitude?.toString() ?: "28.6139") }
    var lonText by remember(profile) { mutableStateOf(profile?.longitude?.toString() ?: "77.2090") }
    var tzText by remember(profile) { mutableStateOf(profile?.timezoneOffsetHours?.toString() ?: "5.5") }

    var showCityPicker by remember { mutableStateOf(false) }
    var showJsonBundle by remember { mutableStateOf(false) }
    var copiedMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Profile & Offline Engine",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Zero cloud APIs • Local parallel execution & voice tuning",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Birth Profile Editor
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Birth Details", style = MaterialTheme.typography.titleLarge)
                        TextButton(
                            onClick = onLoadSample,
                            modifier = Modifier.testTag("profile_fill_sample")
                        ) {
                            Text("Fill Sample")
                        }
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name (for Chaldean/Pythagorean)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = year,
                            onValueChange = { year = it.filter(Char::isDigit).take(4) },
                            label = { Text("Year") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = month,
                            onValueChange = { month = it.filter(Char::isDigit).take(2) },
                            label = { Text("Month") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = day,
                            onValueChange = { day = it.filter(Char::isDigit).take(2) },
                            label = { Text("Day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hour,
                            onValueChange = { hour = it.filter(Char::isDigit).take(2) },
                            label = { Text("Hour (0–23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minute,
                            onValueChange = { minute = it.filter(Char::isDigit).take(2) },
                            label = { Text("Minute") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = tzText,
                            onValueChange = { tzText = it },
                            label = { Text("UTC ±h") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedButton(
                        onClick = { showCityPicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_city_button")
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("$cityName ($latText, $lonText) • Open Map")
                    }

                    Button(
                        onClick = {
                            val built = BirthProfile(
                                id = 1L,
                                fullName = fullName.trim().ifBlank { "Seeker" },
                                year = (year.toIntOrNull() ?: 1994).coerceIn(1900, 2100),
                                month = (month.toIntOrNull() ?: 8).coerceIn(1, 12),
                                day = (day.toIntOrNull() ?: 15).coerceIn(1, 31),
                                hour = (hour.toIntOrNull() ?: 6).coerceIn(0, 23),
                                minute = (minute.toIntOrNull() ?: 45).coerceIn(0, 59),
                                timezoneOffsetHours = (tzText.toDoubleOrNull() ?: 5.5).coerceIn(-12.0, 14.0),
                                latitude = (latText.toDoubleOrNull() ?: 28.6139).coerceIn(-66.0, 66.0),
                                longitude = (lonText.toDoubleOrNull() ?: 77.2090).coerceIn(-180.0, 180.0),
                                cityName = cityName.ifBlank { "Custom" }
                            )
                            onSaveAndRun(built)
                        },
                        enabled = !isRunning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_and_run_pipeline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_run_pipeline),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRunning) "Running 4 Modules..." else "Save & Run All 4 Modules")
                    }
                }
            }
        }

        // Parallel Execution Telemetry
        if (summary != null) {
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Parallel Pipeline Telemetry", style = MaterialTheme.typography.titleLarge)
                            }
                            TextButton(onClick = onRerunParallel) {
                                Text("Re-run")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LatencyBadge("Jyotish", "${summary.jyotish.executionMs} ms", Modifier.weight(1f))
                            LatencyBadge("Anka", "${summary.numerology.executionMs} ms", Modifier.weight(1f))
                            LatencyBadge("Palm", "${summary.palmistry.executionMs} ms", Modifier.weight(1f))
                            LatencyBadge("Face", "${summary.faceReading.executionMs} ms", Modifier.weight(1f))
                        }
                        Text(
                            text = "Total coroutine parallel wall-time: ${summary.totalParallelMs} ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Offline Voice STT/TTS Settings
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Offline Voice (STT & TTS)", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = buildString {
                            append("STT Engine: ${if (voiceStatus.sttAvailable) "Available" else "Text fallback"}")
                            append(" • ")
                            append("TTS Local Voices: ${voiceStatus.offlineVoiceCount}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-Speak Replies (TTS)", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = voiceSettings.autoSpeak,
                            onCheckedChange = { onToggleAutoSpeak() },
                            modifier = Modifier.testTag("switch_auto_speak")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Prefer Offline STT Pack", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = voiceSettings.preferOfflineStt,
                            onCheckedChange = { onToggleOfflineStt() },
                            modifier = Modifier.testTag("switch_offline_stt")
                        )
                    }
                    Text("Speech Rate: ${String.format("%.2f", voiceSettings.speechRate)}×", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = voiceSettings.speechRate,
                        onValueChange = onSpeechRateChange,
                        valueRange = 0.7f..1.45f
                    )
                    Text("Voice Pitch: ${String.format("%.2f", voiceSettings.speechPitch)}×", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = voiceSettings.speechPitch.coerceIn(0.50f, 2.00f),
                        onValueChange = onSpeechPitchChange,
                        valueRange = 0.50f..2.00f
                    )
                    OutlinedButton(
                        onClick = {
                            onTestVoice("SutraVeda offline voice engine is active and ready for your reading.")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_tts_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Offline TTS Voice")
                    }
                }
            }
        }

        // Theme Setting
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Celestial Dark Theme", style = MaterialTheme.typography.titleSmall)
                            Text("Off uses warm Parchment Light mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = voiceSettings.darkTheme,
                        onCheckedChange = { onToggleDarkTheme() },
                        modifier = Modifier.testTag("switch_dark_theme")
                    )
                }
            }
        }

        // Unified JSON Bundle Export (for OpenJyotish / Ollama desktop bridge)
        if (summary != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Unified Local JSON Bundle", style = MaterialTheme.typography.titleLarge)
                            Row {
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("SutraVeda JSON", summary.combinedJson))
                                        copiedMessage = "Copied unified JSON to clipboard."
                                    },
                                    modifier = Modifier.testTag("copy_json_button")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.cd_copy_json))
                                }
                                IconButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_SUBJECT, "SutraVeda Offline Reading JSON")
                                            putExtra(Intent.EXTRA_TEXT, summary.combinedJson)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share JSON Bundle"))
                                    },
                                    modifier = Modifier.testTag("share_json_button")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.cd_share_json))
                                }
                            }
                        }
                        if (copiedMessage != null) {
                            Text(copiedMessage!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        CollapsibleJsonCard("Preview Full JSON (Ollama / MCP Bridge)", summary.combinedJson, showJsonBundle) {
                            showJsonBundle = !showJsonBundle
                        }
                    }
                }
            }
        }
        // MCP Tool Console, Local-LAN Ollama/Chroma Bridge & Python Orchestrator Script
        item {
            McpAndBridgeCards(
                profile = profile,
                bridgeConfig = bridgeConfig,
                bridgeHealth = bridgeHealth,
                lastMcpCall = lastMcpCall,
                onInvokeTool = onInvokeMcpTool,
                onUpdateBridgeConfig = onUpdateBridgeConfig,
                onProbeBridge = onProbeBridge
            )
        }
    }

    if (showCityPicker) {
        CityMapPickerDialog(
            initialCity = cityName,
            initialLat = latText.toDoubleOrNull() ?: 28.6139,
            initialLon = lonText.toDoubleOrNull() ?: 77.2090,
            initialTz = tzText.toDoubleOrNull() ?: 5.5,
            cityResults = citySearchResults,
            isSearching = isSearchingCities,
            onSearchQueryChange = onSearchCities,
            onSelectLocation = { picked ->
                cityName = picked.name
                latText = String.format("%.4f", picked.latitude)
                lonText = String.format("%.4f", picked.longitude)
                tzText = picked.timezoneOffsetHours.toString()
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun LatencyBadge(label: String, value: String, modifier: Modifier = Modifier) {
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
            Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
    }
}
