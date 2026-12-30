package com.nitinjugal.sutraveda.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.data.ChatMessageEntity
import com.nitinjugal.sutraveda.data.VoiceSettings
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.DomainType
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import com.nitinjugal.sutraveda.ui.SutraViewModel
import com.nitinjugal.sutraveda.voice.VoiceRuntimeStatus

private data class DomainScopeOption(
    val id: String?,
    val label: String,
    val folderHint: String
)

private val VOICE_DOMAIN_SCOPES = listOf(
    DomainScopeOption(null, "All 4", "All 4 Vedic sciences united"),
    DomainScopeOption(DomainType.JYOTISH.id, DomainType.JYOTISH.shortLabel, DomainType.JYOTISH.kbFolder),
    DomainScopeOption(DomainType.NUMEROLOGY.id, DomainType.NUMEROLOGY.shortLabel, DomainType.NUMEROLOGY.kbFolder),
    DomainScopeOption(DomainType.PALMISTRY.id, DomainType.PALMISTRY.shortLabel, DomainType.PALMISTRY.kbFolder),
    DomainScopeOption(DomainType.FACE_READING.id, DomainType.FACE_READING.shortLabel, DomainType.FACE_READING.kbFolder)
)

@Composable
fun VoiceAssistantScreen(
    profile: BirthProfile?,
    summary: PipelineRunSummary?,
    messages: List<ChatMessageEntity>,
    knowledgeChunkCount: Int,
    voiceSettings: VoiceSettings,
    voiceStatus: VoiceRuntimeStatus,
    onDismiss: () -> Unit,
    onSendQuery: (query: String, modeLabel: String, domainFilter: String?) -> Unit,
    onStartListening: (domainFilter: String?) -> Unit,
    onStopListening: () -> Unit,
    onRecheckVoice: () -> Unit,
    onSpeak: (String, Long?) -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onToggleOfflineStt: () -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onClearChat: () -> Unit,
    onWaveStyleChange: (String) -> Unit = {}
) {
    val strings = com.nitinjugal.sutraveda.engine.LocalAppStrings.current
    val activeWaveStyle = remember(voiceSettings.waveStyle) {
        VoiceWaveStyle.fromId(voiceSettings.waveStyle)
    }
    val context = LocalContext.current
    var selectedDomain by rememberSaveable { mutableStateOf<String?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var fallbackInput by remember { mutableStateOf("") }
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = null
            onRecheckVoice()
            onStartListening(selectedDomain)
        } else {
            permissionDeniedNote = "Microphone permission declined. Use quick prompts or text input below."
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val activeScope = remember(selectedDomain) {
        VOICE_DOMAIN_SCOPES.firstOrNull { it.id == selectedDomain } ?: VOICE_DOMAIN_SCOPES.first()
    }

    val scopedPrompts = remember(selectedDomain) {
        when (selectedDomain) {
            DomainType.JYOTISH.id -> listOf(
                "My active Dasha period",
                "Check Saturn Gochar transit",
                "Key Yogas in my chart"
            )
            DomainType.NUMEROLOGY.id -> listOf(
                "Lo Shu missing remedies",
                "My Moolank and Bhagyank",
                "Anka name vibration"
            )
            DomainType.PALMISTRY.id -> listOf(
                "Palm & mount synergy",
                "What does my hand element mean?",
                "Dominant mount reading"
            )
            DomainType.FACE_READING.id -> listOf(
                "Facial thirds archetype",
                "Bilateral symmetry insight",
                "Forehead and jaw balance"
            )
            else -> listOf(
                "Full 4-Science Reading",
                "Check Saturn Gochar transit",
                "My active Dasha period",
                "Lo Shu missing remedies",
                "Palm & mount synergy",
                "Facial thirds archetype"
            )
        }
    }

    val triggerOrbAction: () -> Unit = {
        when {
            voiceStatus.isListening -> onStopListening()
            voiceStatus.isSpeaking -> onStopSpeaking()
            else -> {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    permissionDeniedNote = null
                    onStartListening(selectedDomain)
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler {
            onStopListening()
            onStopSpeaking()
            onDismiss()
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                ) {
                    // Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 4.dp)
                        ) {
                            Text(
                                text = "Offline Voice Assistant",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    if (profile != null) append(profile.fullName) else append("Local Shastra Oracle")
                                    if (summary != null) append(" • ${summary.jyotish.lagnaSignName} Lagna")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (messages.isNotEmpty()) {
                            IconButton(
                                onClick = onClearChat,
                                modifier = Modifier.testTag("voice_clear_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_clear_chat),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { showSettings = !showSettings },
                            modifier = Modifier.testTag("voice_settings_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = stringResource(R.string.cd_voice_settings),
                                tint = if (showSettings) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(
                            onClick = {
                                onStopListening()
                                onStopSpeaking()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("close_voice_assistant_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_close_voice_assistant),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Live STT / TTS / Local RAG KB Status Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBadgePill(
                            text = if (voiceStatus.sttAvailable) strings.voiceMicReady else strings.voiceTypeMode,
                            isPositive = voiceStatus.sttAvailable,
                            onClick = onRecheckVoice
                        )
                        StatusBadgePill(
                            text = if (voiceStatus.ttsReady) {
                                "${strings.voiceReadyLabel} • ${voiceStatus.offlineVoiceCount}"
                            } else {
                                strings.voiceLoadingLabel
                            },
                            isPositive = voiceStatus.ttsReady
                        )
                        StatusBadgePill(
                            text = "${strings.shastraCountPrefix}: $knowledgeChunkCount",
                            isPositive = knowledgeChunkCount > 0
                        )
                        StatusBadgePill(
                            text = "Pitch ${String.format(java.util.Locale.US, "%.2f", voiceSettings.speechPitch)}x • ${describeVoicePitch(voiceSettings.speechPitch)}",
                            isPositive = true,
                            onClick = { showSettings = true }
                        )
                        StatusBadgePill(
                            text = voiceStatus.activeLocaleTag.ifBlank { "en-US" },
                            isPositive = true
                        )
                    }

                    // Collapsible Voice Settings Panel (Pitch Presets, Live Wave Preview & Speed)
                    AnimatedVisibility(visible = showSettings) {
                        VoiceSettingsPanel(
                            voiceSettings = voiceSettings,
                            waveStyle = activeWaveStyle,
                            onWaveStyleChange = { onWaveStyleChange(it.id) },
                            onToggleAutoSpeak = onToggleAutoSpeak,
                            onToggleOfflineStt = onToggleOfflineStt,
                            onSpeechRateChange = onSpeechRateChange,
                            onSpeechPitchChange = onSpeechPitchChange,
                            onTestVoice = {
                                val tone = describeVoicePitch(voiceSettings.speechPitch).lowercase()
                                onSpeak(
                                    "Previewing your $tone offline voice at ${String.format(java.util.Locale.US, "%.2f", voiceSettings.speechPitch)} pitch. SutraVeda is ready to answer your questions.",
                                    null
                                )
                            }
                        )
                    }

                    // Domain-Scoped RAG Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VOICE_DOMAIN_SCOPES.forEach { scope ->
                            val selected = selectedDomain == scope.id
                            val sLabel = when (scope.id) {
                                null -> strings.domainAll
                                DomainType.JYOTISH.id -> strings.domainJyotish
                                DomainType.NUMEROLOGY.id -> strings.domainAnka
                                DomainType.PALMISTRY.id -> strings.domainPalm
                                DomainType.FACE_READING.id -> strings.domainFace
                                else -> scope.label
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { selectedDomain = scope.id },
                                label = { Text(sLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("voice_domain_chip_${scope.id ?: "all"}")
                            )
                        }
                    }

                    // Central Animated Voice Orb & Multi-Mode Audio Wave Visualizer Stage
                    VoiceOrbWithVisualizerStage(
                        voiceStatus = voiceStatus,
                        speechPitch = voiceSettings.speechPitch,
                        waveStyle = activeWaveStyle,
                        onWaveStyleChange = { onWaveStyleChange(it.id) },
                        scopeHint = activeScope.folderHint,
                        permissionDeniedNote = permissionDeniedNote,
                        onOrbClick = triggerOrbAction,
                        onDismissNote = { permissionDeniedNote = null }
                    )

                    // Conversation Transcript (RAG Replies & Citations)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (messages.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(18.dp)
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.RecordVoiceOver,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Ask with Voice or Text",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "Every question draws from your device's Shastra & Itihāsa library and answers aloud with Mahābhārata & Rāmāyaṇa wisdom.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(messages, key = { it.id }) { msg ->
                                VoiceTranscriptCard(
                                    message = msg,
                                    isSpeakingThis = voiceStatus.isSpeaking && voiceStatus.activeMessageId == msg.id,
                                    onSpeak = { onSpeak(msg.spokenText, msg.id) },
                                    onStop = onStopSpeaking
                                )
                            }
                        }
                    }

                    // Domain-Aware Quick Tap-to-Ask Spoken Prompts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        scopedPrompts.forEach { prompt ->
                            AssistChip(
                                onClick = {
                                    onSendQuery(prompt, "Voice Prompt", selectedDomain)
                                },
                                label = {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("voice_prompt_${prompt.lowercase().replace(" ", "_")}")
                            )
                        }
                    }

                    // Bottom Text Fallback Composer
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = fallbackInput,
                                onValueChange = { fallbackInput = it },
                                placeholder = {
                                    Text(
                                        text = "${strings.voiceAskInWriting}...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_text_fallback_input")
                            )
                            IconButton(
                                onClick = {
                                    val trimmed = fallbackInput.trim()
                                    if (trimmed.isNotEmpty()) {
                                        onSendQuery(trimmed, "Voice Text", selectedDomain)
                                        fallbackInput = ""
                                    }
                                },
                                enabled = fallbackInput.isNotBlank(),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (fallbackInput.isNotBlank()) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        }
                                    )
                                    .testTag("voice_text_fallback_send")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.cd_send_message),
                                    tint = if (fallbackInput.isNotBlank()) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp)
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
private fun StatusBadgePill(
    text: String,
    isPositive: Boolean,
    onClick: (() -> Unit)? = null
) {
    val bgColor = if (isPositive) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fgColor = if (isPositive) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(50),
        modifier = if (onClick != null) {
            Modifier.clickable(onClick = onClick)
        } else {
            Modifier
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fgColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun VoiceTranscriptCard(
    message: ChatMessageEntity,
    isSpeakingThis: Boolean,
    onSpeak: () -> Unit,
    onStop: () -> Unit
) {
    val citations = remember(message.citationsJson) {
        SutraViewModel.parseCitations(message.citationsJson)
    }
    var showCitations by remember { mutableStateOf(false) }

    Surface(
        color = if (message.isUser) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (message.isUser) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = com.nitinjugal.sutraveda.engine.AppLocalization.localizedBadge(
                        if (message.isUser) message.modeLabel else message.activeToolName,
                        com.nitinjugal.sutraveda.engine.LocalAppStrings.current
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!message.isUser) {
                    IconButton(
                        onClick = { if (isSpeakingThis) onStop() else onSpeak() },
                        modifier = Modifier.testTag("voice_tts_play_${message.id}")
                    ) {
                        Icon(
                            imageVector = if (isSpeakingThis) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(
                                if (isSpeakingThis) R.string.cd_tts_stop else R.string.cd_tts_play
                            ),
                            tint = if (isSpeakingThis) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.isUser) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )

            if (citations.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showCitations = !showCitations }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("voice_citations_toggle_${message.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${citations.size} ${com.nitinjugal.sutraveda.engine.LocalAppStrings.current.shastraReferencesLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showCitations) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                AnimatedVisibility(visible = showCitations) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        citations.forEach { c ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${c.sourceTitle} • ${c.folderPath}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "${(c.score * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = c.snippet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
