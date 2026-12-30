package com.nitinjugal.sutraveda.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.data.ChatMessageEntity
import com.nitinjugal.sutraveda.data.VoiceSettings
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import com.nitinjugal.sutraveda.ui.SutraViewModel
import com.nitinjugal.sutraveda.voice.VoiceRuntimeStatus
import kotlin.math.sin

@Composable
fun OracleChatScreen(
    profile: BirthProfile?,
    summary: PipelineRunSummary?,
    messages: List<ChatMessageEntity>,
    voiceSettings: VoiceSettings,
    voiceStatus: VoiceRuntimeStatus,
    onSendQuery: (String) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSpeak: (String, Long?) -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onClearChat: () -> Unit,
    onLoadSample: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    knowledgeChunkCount: Int = 0,
    circleMembers: List<BirthProfile> = emptyList(),
    focusedMemberId: Long? = null,
    onSelectFocusedMember: (Long?) -> Unit = {},
    oracleLanguage: com.nitinjugal.sutraveda.engine.OracleLanguage = com.nitinjugal.sutraveda.engine.OracleLanguage.ENGLISH,
    onSelectOracleLanguage: (com.nitinjugal.sutraveda.engine.OracleLanguage) -> Unit = {},
    onToggleTranslateAppUi: () -> Unit = {},
    onToggleSimpleMode: () -> Unit = {},
    onSendScopedQuery: (query: String, modeLabel: String, domainFilter: String?) -> Unit = { q, _, _ -> onSendQuery(q) },
    onStartScopedListening: (domainFilter: String?) -> Unit = { _ -> onStartListening() },
    onRecheckVoice: () -> Unit = {},
    onToggleOfflineStt: () -> Unit = {},
    onSpeechRateChange: (Float) -> Unit = {},
    onSpeechPitchChange: (Float) -> Unit = {},
    onWaveStyleChange: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = com.nitinjugal.sutraveda.engine.LocalAppStrings.current
    var inputText by remember { mutableStateOf("") }
    var showVoiceAssistant by rememberSaveable { mutableStateOf(false) }
    var showLanguagePicker by rememberSaveable { mutableStateOf(false) }
    var showClearChatConfirm by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartListening()
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val focusedMember = remember(circleMembers, focusedMemberId) {
        focusedMemberId?.let { id -> circleMembers.firstOrNull { it.id == id } }
    }

    val quickPrompts = remember(focusedMember, circleMembers.size, oracleLanguage) {
        if (focusedMember != null) {
            val first = focusedMember.fullName.substringBefore(' ').ifBlank { focusedMember.relationship }
            listOf(
                "Full compatibility with $first",
                "Career & teamwork with $first",
                "Family & emotional bond with $first",
                "Communication tips with $first",
                "Shared Dasha timing with $first"
            )
        } else if (oracleLanguage != com.nitinjugal.sutraveda.engine.OracleLanguage.ENGLISH) {
            com.nitinjugal.sutraveda.engine.OracleLanguageEngine.quickPromptsFor(oracleLanguage)
        } else {
            buildList {
                if (circleMembers.isNotEmpty()) {
                    add("Family prediction & harmony")
                    add("Colleagues & career synergy")
                }
                add("Full Chatur-Vidya Reading")
                add("Past, present & future")
                add("Lal Kitab & Rin remedies")
                add("How did you calculate this?")
                add("Birth-time sensitivity")
                add("Career & job outlook")
                add("Love & marriage D9")
                add("Wealth & money flow")
                add("Check Saturn Gochar transit")
                add("My active Dasha period")
                add("Sarvashtakavarga strength")
                add("Lo Shu missing remedies")
                add("Palm & mount synergy")
                add("Face reading explained")
                add("Health & remedies")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
    ) {
        // Compact Top Status Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.oracleTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = buildString {
                            append(strings.oracleSubtitle)
                            if (voiceStatus.offlineVoiceCount > 0) append(" • ${voiceStatus.offlineVoiceCount} Voices")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { showLanguagePicker = true }
                        .testTag("oracle_language_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = "Choose offline Oracle language",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = oracleLanguage.shortChip,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { showVoiceAssistant = true }
                        .testTag("open_voice_assistant_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = stringResource(R.string.cd_open_voice_assistant),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.voiceButton,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                IconButton(
                    onClick = onToggleAutoSpeak,
                    modifier = Modifier.testTag("toggle_auto_speak_button")
                ) {
                    Icon(
                        imageVector = if (voiceSettings.autoSpeak) {
                            Icons.AutoMirrored.Filled.VolumeUp
                        } else {
                            Icons.AutoMirrored.Filled.VolumeOff
                        },
                        contentDescription = stringResource(R.string.cd_auto_speak),
                        tint = if (voiceSettings.autoSpeak) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearChatConfirm = true },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_clear_chat),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Linked Profile Proof Strip
            Row(
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 6.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (profile != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("oracle_linked_profile_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = buildString {
                                    append("${strings.linkedPrefix}: ${profile.fullName} • ${profile.formattedDate()} • ${profile.cityName}")
                                    if (circleMembers.isNotEmpty()) {
                                        append(" • +${circleMembers.size}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                }
                SimpleModeToggleChip(onToggle = onToggleSimpleMode)
            }

        // Scrollable Messages / Empty Welcome Hero
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "oracle_daily_shloka") {
                ItihasaShlokaBanner(
                    topic = focusedMember?.let { "friends" } ?: "opening",
                    mahadashaPlanet = summary?.jyotish?.currentMahadasha.orEmpty()
                )
            }
            if (messages.isEmpty()) {
                item {
                    WelcomeHeroCard(
                        profile = profile,
                        summary = summary,
                        onLoadSample = onLoadSample,
                        onOpenProfile = onOpenProfile,
                        onSendPrompt = onSendQuery
                    )
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    isSpeakingThis = voiceStatus.isSpeaking && voiceStatus.activeMessageId == msg.id,
                    onSpeak = { onSpeak(msg.spokenText, msg.id) },
                    onStop = onStopSpeaking
                )
            }
        }

        // Circle Member Focus Pills Row (Family, Friends, Colleagues)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (circleMembers.isNotEmpty()) {
                FilterChip(
                    selected = focusedMemberId == null,
                    onClick = { onSelectFocusedMember(null) },
                    label = { Text("${strings.allCircleLabel} (${circleMembers.size + 1})", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Group,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    modifier = Modifier.testTag("oracle_focus_all_circle")
                )
                circleMembers.forEach { member ->
                    val firstName = member.fullName.substringBefore(' ').ifBlank { member.relationship }
                    FilterChip(
                        selected = focusedMemberId == member.id,
                        onClick = {
                            onSelectFocusedMember(if (focusedMemberId == member.id) null else member.id)
                        },
                        label = { Text("$firstName (${member.relationship})", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("oracle_focus_member_${member.id}")
                    )
                }
            }
            AssistChip(
                onClick = onOpenProfile,
                label = {
                    Text(
                        text = if (circleMembers.isEmpty()) strings.addCircleChip else strings.circleChip,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                },
                modifier = Modifier.testTag("oracle_add_circle_member_chip")
            )
        }

        // Prompt Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                AssistChip(
                    onClick = { onSendQuery(prompt) },
                    label = {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = AssistChipDefaults.assistChipBorder(
                        enabled = true,
                        borderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("prompt_chip_${prompt.lowercase().replace(" ", "_")}")
                )
            }
        }

        // Active Voice Waveform & Partial Transcript Strip
        AnimatedVisibility(visible = voiceStatus.isListening || voiceStatus.isSpeaking) {
            VoiceActivityBanner(
                isListening = voiceStatus.isListening,
                isSpeaking = voiceStatus.isSpeaking,
                rmsLevel = voiceStatus.rmsLevel,
                partialText = voiceStatus.partialTranscript,
                onStop = {
                    if (voiceStatus.isListening) onStopListening()
                    if (voiceStatus.isSpeaking) onStopSpeaking()
                }
            )
        }

        // Bottom Voice + Text Composer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Big Offline Mic Toggle (52dp touch target)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            if (voiceStatus.isListening) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (voiceStatus.isListening) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            },
                            shape = CircleShape
                        )
                        .clickable {
                            if (voiceStatus.isListening) {
                                onStopListening()
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    onStartListening()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                        .testTag("voice_mic_button")
                ) {
                    Icon(
                        imageVector = if (voiceStatus.isListening) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = stringResource(
                            if (voiceStatus.isListening) R.string.cd_mic_stop else R.string.cd_mic_start
                        ),
                        tint = if (voiceStatus.isListening) {
                            MaterialTheme.colorScheme.onSecondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = if (focusedMember != null) {
                                "Ask about ${focusedMember.fullName.substringBefore(' ')} (${focusedMember.relationship})..."
                            } else {
                                com.nitinjugal.sutraveda.engine.OracleLanguageEngine.composerPlaceholder(oracleLanguage)
                            },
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
                        .testTag("oracle_chat_input")
                )

                IconButton(
                    onClick = {
                        val t = inputText.trim()
                        if (t.isNotEmpty()) {
                            onSendQuery(t)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (inputText.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        )
                        .testTag("send_message_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.cd_send_message),
                        tint = if (inputText.isNotBlank()) {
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

    if (showLanguagePicker) {
        AlertDialog(
            onDismissRequest = { showLanguagePicker = false },
            title = { Text(strings.languageDialogTitle) },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().testTag("language_picker_list")
                ) {
                    item(key = "translate_ui_switch_row") {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.translateUiTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                    Text(strings.translateUiDesc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                androidx.compose.material3.Switch(
                                    checked = voiceSettings.translateAppUi,
                                    onCheckedChange = { onToggleTranslateAppUi() },
                                    modifier = Modifier.testTag("dialog_switch_translate_ui")
                                )
                            }
                        }
                    }
                    val grouped = com.nitinjugal.sutraveda.engine.OracleLanguage.entries.groupBy { it.group }
                    grouped.forEach { (groupName, langs) ->
                        item(key = "hdr_$groupName") {
                            Text(
                                text = groupName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(langs, key = { it.id }) { lang ->
                            val isSel = lang == oracleLanguage
                            Surface(
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectOracleLanguage(lang)
                                        showLanguagePicker = false
                                    }
                                    .testTag("select_lang_${lang.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lang.nativeName, style = MaterialTheme.typography.titleSmall, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium)
                                        Text("${lang.englishName} • ${lang.regionNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = if (isSel) "✓ ${strings.activeLabel}" else lang.bcp47Tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguagePicker = false }) { Text(strings.closeLabel) }
            }
        )
    }

    if (showVoiceAssistant) {
        VoiceAssistantScreen(
            profile = profile,
            summary = summary,
            messages = messages,
            knowledgeChunkCount = knowledgeChunkCount,
            voiceSettings = voiceSettings,
            voiceStatus = voiceStatus,
            onDismiss = { showVoiceAssistant = false },
            onSendQuery = onSendScopedQuery,
            onStartListening = onStartScopedListening,
            onStopListening = onStopListening,
            onRecheckVoice = onRecheckVoice,
            onSpeak = onSpeak,
            onStopSpeaking = onStopSpeaking,
            onToggleAutoSpeak = onToggleAutoSpeak,
            onToggleOfflineStt = onToggleOfflineStt,
            onSpeechRateChange = onSpeechRateChange,
            onSpeechPitchChange = onSpeechPitchChange,
            onWaveStyleChange = onWaveStyleChange,
            onClearChat = { showClearChatConfirm = true }
        )
    }

    if (showClearChatConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showClearChatConfirm = false },
            title = { Text("Clear Conversation?") },
            text = { Text("This removes your saved Oracle chat messages on this device. Your birth profiles and charts remain completely safe.") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showClearChatConfirm = false
                        onClearChat()
                    },
                    modifier = Modifier.testTag("confirm_clear_chat_button")
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = { showClearChatConfirm = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun WelcomeHeroCard(
    profile: BirthProfile?,
    summary: PipelineRunSummary?,
    onLoadSample: () -> Unit,
    onOpenProfile: () -> Unit,
    onSendPrompt: (String) -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_celestial_banner)
    } else null

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.5f)
            ) {
                AsyncImage(
                    model = R.drawable.img_celestial_banner,
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = if (profile == null) "Four Sciences, Zero Cloud" else profile.fullName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (summary != null && profile != null) {
                            "${profile.formattedDate()} • ${profile.cityName} • ${summary.jyotish.lagnaSignName} Lagna • Moolank ${summary.numerology.moolank}"
                        } else if (summary != null) {
                            "${summary.jyotish.lagnaSignName} Lagna • ${summary.jyotish.moonSign} Moon • Moolank ${summary.numerology.moolank}"
                        } else {
                            "Offline Jyotish, Numerology, Palmistry & Face Reading"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Speak or type to query your parallel local engines and classical Shastra knowledge base directly on-device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (profile == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onLoadSample,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("load_sample_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Sample Chart")
                        }
                        OutlinedButton(
                            onClick = onOpenProfile,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_profile_setup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("My Details")
                        }
                    }
                } else {
                    Button(
                        onClick = { onSendPrompt("Full 4-Science Reading") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_first_reading_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Speak Full 4-Science Synthesis")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    isSpeakingThis: Boolean,
    onSpeak: () -> Unit,
    onStop: () -> Unit
) {
    val citations = remember(message.citationsJson) {
        SutraViewModel.parseCitations(message.citationsJson)
    }
    var showCitations by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (message.isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .border(
                    width = 1.dp,
                    color = if (message.isUser) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (message.isUser) 18.dp else 4.dp,
                        bottomEnd = if (message.isUser) 4.dp else 18.dp
                    )
                )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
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
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!message.isUser) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("SutraVeda Reading", message.text))
                                    Toast.makeText(context, "Reading copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("copy_reading_button_${message.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy reading",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { if (isSpeakingThis) onStop() else onSpeak() },
                                modifier = Modifier.testTag("tts_play_button_${message.id}")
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
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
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
                            .testTag("toggle_citations_${message.id}")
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
                                                text = c.sourceTitle,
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
}

@Composable
private fun VoiceActivityBanner(
    isListening: Boolean,
    isSpeaking: Boolean,
    rmsLevel: Float,
    partialText: String,
    onStop: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "waveform")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val accent = if (isListening) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .width(56.dp)
                    .height(26.dp)
            ) {
                val barCount = 7
                val barW = size.width / (barCount * 2f)
                for (i in 0 until barCount) {
                    val baseAmp = if (isListening) (0.28f + rmsLevel * 0.72f) else 0.65f
                    val hFrac = (0.25f + 0.75f * kotlin.math.abs(sin(phase + i * 0.85f))) * baseAmp
                    val bh = size.height * hFrac.coerceIn(0.15f, 1f)
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(i * barW * 2f + barW * 0.4f, (size.height - bh) / 2f),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW, barW)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isListening) com.nitinjugal.sutraveda.engine.LocalAppStrings.current.listeningLabel else com.nitinjugal.sutraveda.engine.LocalAppStrings.current.speakingLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
                if (partialText.isNotBlank()) {
                    Text(
                        text = partialText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onStop,
                modifier = Modifier.testTag("stop_voice_activity_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = stringResource(R.string.cd_tts_stop),
                    tint = accent
                )
            }
        }
    }
}
