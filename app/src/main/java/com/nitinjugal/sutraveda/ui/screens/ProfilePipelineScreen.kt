package com.nitinjugal.sutraveda.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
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
import com.nitinjugal.sutraveda.data.CachedCalculationEntity
import com.nitinjugal.sutraveda.data.VoiceSettings
import com.nitinjugal.sutraveda.engine.BridgeHealthReport
import com.nitinjugal.sutraveda.model.AnalysisFocus
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CircleOverviewReport
import com.nitinjugal.sutraveda.model.CityOption
import com.nitinjugal.sutraveda.model.LocalBridgeConfig
import com.nitinjugal.sutraveda.model.McpToolCallRecord
import com.nitinjugal.sutraveda.model.OfflineCityGazetteer
import com.nitinjugal.sutraveda.model.PairRelationshipReport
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
    allProfiles: List<BirthProfile> = emptyList(),
    cachedCalculations: List<CachedCalculationEntity> = emptyList(),
    circleOverview: CircleOverviewReport? = null,
    activeRelationshipReport: PairRelationshipReport? = null,
    knowledgeChunkCount: Int = 0,
    onSearchCities: (String) -> Unit = {},
    onInvokeMcpTool: (String) -> Unit = {},
    onUpdateBridgeConfig: (LocalBridgeConfig) -> Unit = {},
    onProbeBridge: () -> Unit = {},
    onSaveAndRun: (BirthProfile) -> Unit,
    onSaveMember: (BirthProfile) -> Unit = {},
    onSwitchPrimary: (Long) -> Unit = {},
    onDeleteMember: (Long) -> Unit = {},
    onAnalyzePair: (Long, AnalysisFocus?) -> Unit = { _, _ -> },
    onDismissAnalysis: () -> Unit = {},
    onAskOracleAboutCircle: (String, Long?) -> Unit = { _, _ -> },
    onLoadSample: () -> Unit,
    onRerunParallel: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onToggleOfflineStt: () -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onSanskritVoiceModeChange: (String) -> Unit = {},
    onTestVoice: (String) -> Unit,
    onToggleDarkTheme: () -> Unit,
    onToggleSimpleMode: () -> Unit = {},
    onSelectOracleLanguage: (com.nitinjugal.sutraveda.engine.OracleLanguage) -> Unit = {},
    onToggleTranslateAppUi: () -> Unit = {},
    onToggleSkipShlokaTts: () -> Unit = {},
    onToggleShowShlokaVerses: () -> Unit = {},
    onToggleShowHindiShlokaMeaning: () -> Unit = {},
    onToggleKeepScreenOn: () -> Unit = {},
    onOpenDevServer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = com.nitinjugal.sutraveda.engine.LocalAppStrings.current
    val pKey = profile?.signatureKey()

    var fullName by remember(pKey) { mutableStateOf(profile?.fullName ?: "") }
    var year by remember(pKey) { mutableStateOf(profile?.year?.toString() ?: "1994") }
    var month by remember(pKey) { mutableStateOf(profile?.month?.toString() ?: "8") }
    var day by remember(pKey) { mutableStateOf(profile?.day?.toString() ?: "15") }
    var hour by remember(pKey) { mutableStateOf(profile?.hour?.toString() ?: "6") }
    var minute by remember(pKey) { mutableStateOf(profile?.minute?.toString() ?: "45") }
    var cityName by remember(pKey) { mutableStateOf(profile?.cityName ?: "New Delhi") }
    var latText by remember(pKey) { mutableStateOf(profile?.latitude?.toString() ?: "28.6139") }
    var lonText by remember(pKey) { mutableStateOf(profile?.longitude?.toString() ?: "77.2090") }
    var tzText by remember(pKey) { mutableStateOf(profile?.timezoneOffsetHours?.toString() ?: "5.5") }

    var showCityPicker by remember { mutableStateOf(false) }
    var showJsonBundle by remember { mutableStateOf(false) }
    var showAdvancedSettings by remember { mutableStateOf(false) }
    var copiedMessage by remember { mutableStateOf<String?>(null) }

    fun buildCurrentProfile(
        overrideYear: Int? = null,
        overrideMonth: Int? = null,
        overrideDay: Int? = null,
        overrideHour: Int? = null,
        overrideMinute: Int? = null
    ): BirthProfile {
        val safeYear = (overrideYear ?: year.toIntOrNull() ?: 1994).coerceIn(1900, 2100)
        val safeMonth = (overrideMonth ?: month.toIntOrNull() ?: 8).coerceIn(1, 12)
        val maxDayInMonth = java.util.Calendar.getInstance().apply {
            clear()
            set(safeYear, safeMonth - 1, 1)
        }.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
        val safeDay = (overrideDay ?: day.toIntOrNull() ?: 15).coerceIn(1, maxDayInMonth)
        return BirthProfile(
            id = profile?.id ?: 1L,
            fullName = fullName.trim().ifBlank { "Seeker" },
            year = safeYear,
            month = safeMonth,
            day = safeDay,
            hour = (overrideHour ?: hour.toIntOrNull() ?: 6).coerceIn(0, 23),
            minute = (overrideMinute ?: minute.toIntOrNull() ?: 45).coerceIn(0, 59),
            timezoneOffsetHours = (tzText.toDoubleOrNull() ?: 5.5).coerceIn(-12.0, 14.0),
            latitude = (latText.toDoubleOrNull() ?: 28.6139).coerceIn(-66.0, 66.0),
            longitude = (lonText.toDoubleOrNull() ?: 77.2090).coerceIn(-180.0, 180.0),
            cityName = cityName.ifBlank { "Custom" },
            relationship = profile?.relationship ?: "Self",
            relationshipCategory = profile?.relationshipCategory ?: "Self",
            notes = profile?.notes ?: "",
            isPrimary = true
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = strings.profileSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Local Room DB Status Confirmation Strip
        item {
            RoomDatabaseStatusStrip(
                profileCount = allProfiles.size.coerceAtLeast(if (profile != null) 1 else 0),
                cachedCount = cachedCalculations.size,
                knowledgeCount = knowledgeChunkCount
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
                        Text(strings.birthDetailsTitle, style = MaterialTheme.typography.titleLarge)
                        TextButton(
                            onClick = onLoadSample,
                            modifier = Modifier.testTag("profile_fill_sample")
                        ) {
                            Text(strings.fillSampleBtn)
                        }
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(strings.fullNameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    // Easy native Date & Time Pickers (auto-recompile all charts, mindmaps & remedies!)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val y = (year.toIntOrNull() ?: 1994).coerceIn(1900, 2100)
                                val m = (month.toIntOrNull() ?: 8).coerceIn(1, 12) - 1
                                val d = (day.toIntOrNull() ?: 15).coerceIn(1, 31)
                                DatePickerDialog(context, { _, pickedY, pickedM, pickedD ->
                                    year = pickedY.toString()
                                    month = (pickedM + 1).toString()
                                    day = pickedD.toString()
                                    onSaveAndRun(buildCurrentProfile(overrideYear = pickedY, overrideMonth = pickedM + 1, overrideDay = pickedD))
                                }, y, m, d).show()
                            },
                            modifier = Modifier.weight(1f).testTag("pick_date_button")
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(String.format(java.util.Locale.US, "%04d-%02d-%02d", year.toIntOrNull() ?: 1994, month.toIntOrNull() ?: 8, day.toIntOrNull() ?: 15))
                        }
                        OutlinedButton(
                            onClick = {
                                val h = (hour.toIntOrNull() ?: 6).coerceIn(0, 23)
                                val mn = (minute.toIntOrNull() ?: 45).coerceIn(0, 59)
                                TimePickerDialog(context, { _, pickedH, pickedMin ->
                                    hour = pickedH.toString()
                                    minute = pickedMin.toString()
                                    onSaveAndRun(buildCurrentProfile(overrideHour = pickedH, overrideMinute = pickedMin))
                                }, h, mn, true).show()
                            },
                            modifier = Modifier.weight(1f).testTag("pick_time_button")
                        ) {
                            Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(String.format(java.util.Locale.US, "%02d:%02d", hour.toIntOrNull() ?: 6, minute.toIntOrNull() ?: 45))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = year,
                            onValueChange = { year = it.filter(Char::isDigit).take(4) },
                            label = { Text(strings.yearLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = month,
                            onValueChange = { month = it.filter(Char::isDigit).take(2) },
                            label = { Text(strings.monthLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = day,
                            onValueChange = { day = it.filter(Char::isDigit).take(2) },
                            label = { Text(strings.dayLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hour,
                            onValueChange = { hour = it.filter(Char::isDigit).take(2) },
                            label = { Text(strings.hourLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minute,
                            onValueChange = { minute = it.filter(Char::isDigit).take(2) },
                            label = { Text(strings.minuteLabel) },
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
                        onClick = { onSaveAndRun(buildCurrentProfile()) },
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
                        Text(if (isRunning) strings.recalculatingLabel else strings.saveRecompileBtn)
                    }
                }
            }
        }

        // Multi-Profile People & Circle Card (Family, Friends, Colleagues)
        item {
            PeopleCircleCard(
                allProfiles = allProfiles.ifEmpty { listOfNotNull(profile) },
                cachedCalculations = cachedCalculations,
                circleOverview = circleOverview,
                activeRelationshipReport = activeRelationshipReport,
                citySearchResults = citySearchResults,
                isSearchingCities = isSearchingCities,
                onSearchCities = onSearchCities,
                onSaveMember = onSaveMember,
                onSwitchPrimary = onSwitchPrimary,
                onDeleteMember = onDeleteMember,
                onAnalyzePair = onAnalyzePair,
                onDismissAnalysis = onDismissAnalysis,
                onAskOracleAboutCircle = onAskOracleAboutCircle
            )
        }

        // Clean User Settings (Appearance + Simple Mode + Voice)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.settingsTitle, style = MaterialTheme.typography.titleLarge)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(strings.simpleModeTitle, style = MaterialTheme.typography.titleSmall)
                                Text(strings.simpleModeDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = voiceSettings.simpleLearningMode,
                            onCheckedChange = { onToggleSimpleMode() },
                            modifier = Modifier.testTag("switch_simple_mode")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(strings.darkThemeTitle, style = MaterialTheme.typography.titleSmall)
                                Text(strings.darkThemeDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = voiceSettings.darkTheme,
                            onCheckedChange = { onToggleDarkTheme() },
                            modifier = Modifier.testTag("switch_dark_theme")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(strings.translateUiTitle, style = MaterialTheme.typography.titleSmall)
                                Text(strings.translateUiDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = voiceSettings.translateAppUi,
                            onCheckedChange = { onToggleTranslateAppUi() },
                            modifier = Modifier.testTag("switch_translate_app_ui")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keep Screen On", style = MaterialTheme.typography.titleSmall)
                            Text("Prevent screen sleep while reading charts or Oracle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = voiceSettings.keepScreenOn,
                            onCheckedChange = { onToggleKeepScreenOn() },
                            modifier = Modifier.testTag("switch_keep_screen_on")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Gītā & Itihāsa Shlokas", style = MaterialTheme.typography.titleSmall)
                            Text("Turn off to hide shloka banners & Oracle verse bookends", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = voiceSettings.showShlokaVerses,
                            onCheckedChange = { onToggleShowShlokaVerses() },
                            modifier = Modifier.testTag("switch_show_shlokas")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hindi Gītā Shloka Meanings", style = MaterialTheme.typography.titleSmall)
                            Text("Show Hindi meanings beneath Devanagari verses (offline & live)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = voiceSettings.showHindiShlokaMeaning,
                            onCheckedChange = { onToggleShowHindiShlokaMeaning() },
                            modifier = Modifier.testTag("switch_hindi_shloka")
                        )
                    }
                    Text(
                        text = strings.oracleLangHeader,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        com.nitinjugal.sutraveda.engine.OracleLanguage.entries.forEach { lang ->
                            androidx.compose.material3.FilterChip(
                                selected = voiceSettings.oracleLanguageId == lang.id,
                                onClick = { onSelectOracleLanguage(lang) },
                                label = { Text(lang.shortChip, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("settings_lang_${lang.id}")
                            )
                        }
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
                    Text(strings.voiceSectionTitle, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = buildString {
                            append("Listening: ${if (voiceStatus.sttAvailable) "Available" else "Type mode"}")
                            append(" • ")
                            append("Offline Voices: ${voiceStatus.offlineVoiceCount}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = buildString {
                            val primaryTitle = if (voiceStatus.activeLocaleTag.startsWith("en", ignoreCase = true)) {
                                "English"
                            } else {
                                "Primary"
                            }
                            append("$primaryTitle: ${voiceStatus.activePrimaryVoiceLabel.ifBlank { "Detecting..." }}")
                            append(" • ")
                            append("Hindi: ${voiceStatus.activeHindiVoiceLabel.ifBlank { "Detecting..." }}")
                            append(" • ")
                            append("Sanskrit: ${voiceStatus.activeSanskritVoiceLabel.ifBlank { "Detecting..." }}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("active_tts_voices_label")
                    )
                    if (voiceStatus.regionalFallbackToHindi) {
                        Text(
                            text = "Regional dialect speaks clearly offline using phonetic Hindi (hi-IN) narration.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "hi_warm" to "Warm Pandit (hi-IN)",
                            "sa_classical" to "Classical Sanskrit (sa-IN)"
                        ).forEach { (mode, label) ->
                            androidx.compose.material3.FilterChip(
                                selected = voiceSettings.sanskritVoiceMode == mode,
                                onClick = { onSanskritVoiceModeChange(mode) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("verse_voice_$mode")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf(
                            Triple("Gentle Guru", 0.88f, 0.94f),
                            Triple("Natural Warm", 0.96f, 1.00f),
                            Triple("Crisp Clear", 1.06f, 1.02f)
                        )
                        presets.forEach { (label, rate, pitch) ->
                            val selected = kotlin.math.abs(voiceSettings.speechRate - rate) < 0.025f &&
                                kotlin.math.abs(voiceSettings.speechPitch - pitch) < 0.025f
                            androidx.compose.material3.FilterChip(
                                selected = selected,
                                onClick = {
                                    onSpeechRateChange(rate)
                                    onSpeechPitchChange(pitch)
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("voice_preset_${label.lowercase(java.util.Locale.US).replace(' ', '_')}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.speakAloudLabel, style = MaterialTheme.typography.bodyMedium)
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Skip Gītā Verse in Voice (TTS)", style = MaterialTheme.typography.bodyMedium)
                            Text("Keep verses visible on screen, speak only your chart reading", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = voiceSettings.skipShlokaTts,
                            onCheckedChange = { onToggleSkipShlokaTts() },
                            modifier = Modifier.testTag("switch_skip_shloka_tts")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.offlineListenLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = voiceSettings.preferOfflineStt,
                            onCheckedChange = { onToggleOfflineStt() },
                            modifier = Modifier.testTag("switch_offline_stt")
                        )
                    }
                    Text("${strings.speechRateLabel}: ${String.format(java.util.Locale.US, "%.2f", voiceSettings.speechRate)}×", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = voiceSettings.speechRate,
                        onValueChange = onSpeechRateChange,
                        valueRange = 0.7f..1.45f
                    )
                    Text("${strings.voicePitchLabel}: ${String.format(java.util.Locale.US, "%.2f", voiceSettings.speechPitch)}×", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = voiceSettings.speechPitch.coerceIn(0.50f, 2.00f),
                        onValueChange = onSpeechPitchChange,
                        valueRange = 0.50f..2.00f
                    )
                    OutlinedButton(
                        onClick = {
                            onTestVoice(
                                "Namaste! Your chart shows Rahu and Mars active on 1993-12-16 at 20:20, scoring 94/100 in Shadbala.\n\n" +
                                    "धर्मो हि परमो लोके। धर्मे सत्यं प्रतिष्ठितम्।\n\n" +
                                    "इसका अर्थ है, संसार में धर्म और सत्य ही सबसे बड़ा बल हैं। May peace guide your long-term path."
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_tts_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (voiceStatus.isSpeaking) "Speaking Offline..." else strings.previewVoiceBtn)
                    }
                }
            }
        }

        // Hidden-by-default Advanced & Developer Tools (Telemetry, JSON, MCP, Server, Bridge)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    .testTag("advanced_settings_toggle_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAdvancedSettings = !showAdvancedSettings }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column {
                            Text(strings.advancedToolsTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = strings.advancedToolsDesc,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (showAdvancedSettings) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (showAdvancedSettings) "Collapse advanced tools" else "Expand advanced tools"
                    )
                }
            }
        }

        if (showAdvancedSettings) {
            item {
                Button(
                    onClick = onOpenDevServer,
                    modifier = Modifier.fillMaxWidth().testTag("open_dev_server_button")
                ) {
                    Icon(Icons.Filled.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Embedded HTTP & MCP Server")
                }
            }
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
                            copiedMessage?.let { msg ->
                                Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            CollapsibleJsonCard("Preview Full JSON (Ollama / MCP Bridge)", summary.combinedJson, showJsonBundle) {
                                showJsonBundle = !showJsonBundle
                            }
                        }
                    }
                }
            }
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

        // Release-ready About & Privacy footer
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_sutraveda_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "SutraVeda v${com.nitinjugal.sutraveda.BuildConfig.VERSION_NAME} • Offline Sacred Science Studio",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "100% private & on-device: Lahiri Sidereal Jyotisha • Parashara Pro • Lal Kitab • Nadi D150 • Hasta & Mukha Samudrika • 12 Languages & 5 Odia Dialects • 3-Slot Neural TTS.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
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
                latText = String.format(java.util.Locale.US, "%.4f", picked.latitude)
                lonText = String.format(java.util.Locale.US, "%.4f", picked.longitude)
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
