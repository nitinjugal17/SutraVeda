package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.data.VoiceSettings
import com.nitinjugal.sutraveda.voice.VoiceRuntimeStatus
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class VoiceWaveStyle(val id: String, val label: String) {
    BARS("BARS", "Bars"),
    RIBBON("RIBBON", "Wave"),
    HALO("HALO", "Halo");

    companion object {
        fun fromId(id: String?): VoiceWaveStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BARS
    }
}

data class VoicePitchPreset(
    val id: String,
    val label: String,
    val pitch: Float,
    val suggestedRate: Float
)

val VOICE_PITCH_PRESETS = listOf(
    VoicePitchPreset("deep", "Deep", 0.72f, 0.90f),
    VoicePitchPreset("warm", "Warm", 0.88f, 0.94f),
    VoicePitchPreset("natural", "Natural", 1.00f, 0.96f),
    VoicePitchPreset("clear", "Clear", 1.18f, 1.00f),
    VoicePitchPreset("high", "High", 1.45f, 1.05f)
)

fun describeVoicePitch(pitch: Float): String = when {
    pitch < 0.78f -> "Deep"
    pitch < 0.94f -> "Warm"
    pitch <= 1.08f -> "Natural"
    pitch <= 1.30f -> "Bright"
    else -> "High"
}

/**
 * Studio-grade animated voice stage featuring 3 live audio wave visualizer modes:
 * - BARS: Symmetric 27-bar spectrum equalizer with peak indicator caps
 * - RIBBON: Layered triple-harmonic sine wave oscilloscope with gradient glow
 * - HALO: 36-spoke radial audio spectrum orbiting the central mic orb
 *
 * Wave cadence responds to live mic RMS when listening, and scales visually
 * with the user's selected voice pitch when speaking offline TTS replies.
 */
@Composable
fun VoiceOrbWithVisualizerStage(
    voiceStatus: VoiceRuntimeStatus,
    speechPitch: Float,
    waveStyle: VoiceWaveStyle,
    onWaveStyleChange: (VoiceWaveStyle) -> Unit,
    scopeHint: String,
    permissionDeniedNote: String?,
    onOrbClick: () -> Unit,
    onDismissNote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = voiceStatus.isListening || voiceStatus.isSpeaking
    val smoothRms by animateFloatAsState(
        targetValue = when {
            voiceStatus.isListening -> voiceStatus.rmsLevel.coerceIn(0.08f, 1f)
            voiceStatus.isSpeaking -> 0.58f
            else -> 0.12f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "smooth_rms"
    )

    val infinite = rememberInfiniteTransition(label = "voice_visualizer")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 1350 else 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 950 else 1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val activeColor = if (voiceStatus.isListening) secondaryColor else primaryColor
    val secondaryGlow = if (voiceStatus.isListening) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val pitchFreqFactor = (0.65f + speechPitch * 0.55f).coerceIn(0.9f, 1.8f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(164.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.30f
                val boost = if (isActive) smoothRms * 0.28f else 0f

                // Outer breathing radial aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeColor.copy(alpha = if (isActive) 0.32f else 0.14f),
                            activeColor.copy(alpha = 0f)
                        ),
                        center = center,
                        radius = baseRadius * 1.85f * (if (isActive) pulse + boost * 0.5f else 1f)
                    ),
                    center = center,
                    radius = baseRadius * 1.85f * (if (isActive) pulse + boost * 0.5f else 1f)
                )

                // Expanding concentric audio wave rings
                val ringScale1 = 1.18f + (if (isActive) boost * 0.45f else 0f)
                val ringScale2 = 1.38f + (if (isActive) boost * 0.85f else 0f)
                drawCircle(
                    color = activeColor.copy(alpha = if (isActive) 0.52f else 0.22f),
                    radius = baseRadius * ringScale1 * (if (isActive) pulse else 1f),
                    center = center,
                    style = Stroke(width = if (isActive) 2.5.dp.toPx() else 1.2.dp.toPx())
                )
                drawCircle(
                    color = secondaryColor.copy(alpha = if (isActive) 0.30f else 0.12f),
                    radius = baseRadius * ringScale2,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Radial Halo frequency spokes around the orb when HALO style is active
                if (waveStyle == VoiceWaveStyle.HALO) {
                    val spokeCount = 36
                    val innerR = baseRadius * 1.12f
                    for (i in 0 until spokeCount) {
                        val angleRad = (i * (360f / spokeCount)) * (PI / 180.0)
                        val wave = abs(sin(phase * pitchFreqFactor + i * 0.55f))
                        val spokeLen = if (isActive) {
                            (6.dp.toPx() + 26.dp.toPx() * wave * smoothRms)
                        } else {
                            (3.dp.toPx() + 5.dp.toPx() * wave)
                        }
                        val sx = center.x + (cos(angleRad) * innerR).toFloat()
                        val sy = center.y + (sin(angleRad) * innerR).toFloat()
                        val ex = center.x + (cos(angleRad) * (innerR + spokeLen)).toFloat()
                        val ey = center.y + (sin(angleRad) * (innerR + spokeLen)).toFloat()
                        val spokeTint = if (i % 2 == 0) activeColor else secondaryColor
                        drawLine(
                            color = spokeTint.copy(alpha = if (isActive) 0.88f else 0.36f),
                            start = Offset(sx, sy),
                            end = Offset(ex, ey),
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Central interactive orb button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                secondaryGlow,
                                if (isActive) activeColor.copy(alpha = 0.88f) else MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    )
                    .border(
                        width = 2.dp,
                        color = activeColor,
                        shape = CircleShape
                    )
                    .clickable(onClick = onOrbClick)
                    .testTag("voice_assistant_orb")
            ) {
                Icon(
                    imageVector = when {
                        voiceStatus.isListening -> Icons.Filled.MicOff
                        voiceStatus.isSpeaking -> Icons.Filled.Stop
                        else -> Icons.Filled.Mic
                    },
                    contentDescription = stringResource(
                        when {
                            voiceStatus.isListening -> R.string.cd_mic_stop
                            voiceStatus.isSpeaking -> R.string.cd_tts_stop
                            else -> R.string.cd_mic_start
                        }
                    ),
                    tint = if (isActive) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        // Wide Audio Wave Visualizer Strip (Bars / Ribbon / Compact Monitor for Halo)
        AudioWaveVisualizerStrip(
            waveStyle = waveStyle,
            isActive = isActive,
            isListening = voiceStatus.isListening,
            energy = smoothRms,
            phase = phase,
            pitchFreqFactor = pitchFreqFactor,
            primaryColor = activeColor,
            secondaryColor = secondaryColor,
            tertiaryColor = tertiaryColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(42.dp)
                .testTag("voice_audio_wave_visualizer")
        )

        Spacer(Modifier.height(4.dp))

        // Compact Visualizer Mode Switcher (48.dp touch target)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VoiceWaveStyle.entries.forEach { style ->
                val selected = style == waveStyle
                FilterChip(
                    selected = selected,
                    onClick = { onWaveStyleChange(style) },
                    label = { Text(style.label, style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = if (style == VoiceWaveStyle.RIBBON) Icons.Filled.Waves else Icons.Filled.GraphicEq,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = activeColor.copy(alpha = 0.2f),
                        selectedLabelColor = activeColor,
                        selectedLeadingIconColor = activeColor
                    ),
                    modifier = Modifier.testTag("voice_wave_style_${style.id.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        val headline = when {
            voiceStatus.isListening -> "Listening offline..."
            voiceStatus.isSpeaking -> "Speaking (${describeVoicePitch(speechPitch)} • ${String.format(java.util.Locale.US, "%.2f", speechPitch)}x)..."
            !permissionDeniedNote.isNullOrBlank() -> permissionDeniedNote
            !voiceStatus.statusNote.isNullOrBlank() -> voiceStatus.statusNote
            else -> "Tap the orb and speak"
        }
        Text(
            text = headline,
            style = MaterialTheme.typography.titleSmall,
            color = if (isActive) activeColor else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable(enabled = permissionDeniedNote != null) { onDismissNote() }
        )

        val subLine = when {
            voiceStatus.partialTranscript.isNotBlank() -> "\"${voiceStatus.partialTranscript}\""
            voiceStatus.isListening -> scopeHint
            voiceStatus.lastFinalTranscript.isNotBlank() -> "Last heard: \"${voiceStatus.lastFinalTranscript}\""
            else -> scopeHint
        }
        Text(
            text = subLine,
            style = MaterialTheme.typography.bodySmall,
            color = if (voiceStatus.partialTranscript.isNotBlank()) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun AudioWaveVisualizerStrip(
    waveStyle: VoiceWaveStyle,
    isActive: Boolean,
    isListening: Boolean,
    energy: Float,
    phase: Float,
    pitchFreqFactor: Float,
    primaryColor: androidx.compose.ui.graphics.Color,
    secondaryColor: androidx.compose.ui.graphics.Color,
    tertiaryColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        when (waveStyle) {
            VoiceWaveStyle.RIBBON -> {
                // Triple harmonic flowing sine ribbons + soft translucent fill
                val layers = listOf(
                    Triple(primaryColor, 1.0f, 0.0f),
                    Triple(secondaryColor, 0.72f, 1.35f),
                    Triple(tertiaryColor, 0.45f, 2.5f)
                )
                layers.forEachIndexed { idx, (color, ampScale, phaseOffset) ->
                    val path = Path()
                    val stepX = 4f
                    var x = 0f
                    while (x <= size.width) {
                        val normX = x / size.width.coerceAtLeast(1f)
                        val envelope = sin(normX * PI).toFloat()
                        val freq = (2.8f + idx * 0.9f) * pitchFreqFactor
                        val wave = sin(normX * freq * 2f * PI.toFloat() - phase * (1f + idx * 0.25f) + phaseOffset)
                        val amp = (if (isActive) midY * 0.86f * energy else midY * 0.28f) * ampScale * envelope
                        val y = midY + wave * amp
                        if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                        x += stepX
                    }
                    drawPath(
                        path = path,
                        color = color.copy(alpha = if (isActive) 0.88f - idx * 0.2f else 0.36f - idx * 0.08f),
                        style = Stroke(width = if (idx == 0) 2.8.dp.toPx() else 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            VoiceWaveStyle.BARS, VoiceWaveStyle.HALO -> {
                val barCount = if (waveStyle == VoiceWaveStyle.HALO) 21 else 27
                val step = size.width / barCount
                val barW = (step * 0.50f).coerceIn(2.dp.toPx(), 6.dp.toPx())
                for (i in 0 until barCount) {
                    val centerDist = abs(i - (barCount - 1) / 2f) / ((barCount - 1) / 2f)
                    val envelope = 1f - centerDist * 0.65f
                    val harmonic = abs(sin(phase * pitchFreqFactor + i * 0.48f)) *
                        (0.65f + 0.35f * abs(cos(phase * 0.7f - i * 0.28f)))
                    val targetAmp = if (isActive) {
                        (0.16f + 0.84f * harmonic * (0.45f + energy * 0.65f)) * envelope
                    } else {
                        (0.12f + 0.14f * harmonic) * envelope
                    }
                    val bh = (size.height * targetAmp).coerceIn(3.dp.toPx(), size.height * 0.94f)
                    val x = i * step + (step - barW) / 2f
                    val y = midY - bh / 2f
                    val barColor = if (isListening) {
                        if (centerDist < 0.4f) secondaryColor else primaryColor
                    } else {
                        if (centerDist < 0.4f) primaryColor else secondaryColor
                    }
                    drawRoundRect(
                        color = barColor.copy(alpha = if (isActive) 0.92f else 0.38f),
                        topLeft = Offset(x, y),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW, barW)
                    )
                    // Subtle studio peak cap dots when actively listening or speaking
                    if (isActive && bh > size.height * 0.25f) {
                        val capY = (y - 3.dp.toPx()).coerceAtLeast(1.dp.toPx())
                        drawCircle(
                            color = tertiaryColor.copy(alpha = 0.85f),
                            radius = barW * 0.45f,
                            center = Offset(x + barW / 2f, capY)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Live pitch curve preview showing how the selected voice pitch changes wave frequency.
 */
@Composable
fun VoicePitchCurvePreview(
    pitch: Float,
    rate: Float,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "pitch_preview")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween((2100 / rate.coerceIn(0.65f, 1.55f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pitch_wave_phase"
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.width(86.dp)) {
                Text(
                    text = describeVoicePitch(pitch),
                    style = MaterialTheme.typography.titleSmall,
                    color = primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${String.format(java.util.Locale.US, "%.2f", pitch)}x pitch",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
            ) {
                val midY = size.height / 2f
                val freq = 1.6f + pitch * 2.8f
                val path = Path()
                val path2 = Path()
                var x = 0f
                while (x <= size.width) {
                    val nx = x / size.width.coerceAtLeast(1f)
                    val env = sin(nx * PI).toFloat()
                    val y1 = midY + sin(nx * freq * 2f * PI.toFloat() - phase) * midY * 0.78f * env
                    val y2 = midY + sin(nx * (freq * 0.6f) * 2f * PI.toFloat() - phase * 0.7f + 1.1f) * midY * 0.45f * env
                    if (x == 0f) {
                        path.moveTo(x, y1)
                        path2.moveTo(x, y2)
                    } else {
                        path.lineTo(x, y1)
                        path2.lineTo(x, y2)
                    }
                    x += 3f
                }
                drawPath(path2, secondary.copy(alpha = 0.45f), style = Stroke(width = 1.5.dp.toPx()))
                drawPath(path, primary, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

/**
 * Collapsible studio voice settings panel with pitch presets, live pitch curve preview,
 * fine pitch/rate sliders, reset control, and offline TTS preview.
 */
@Composable
fun VoiceSettingsPanel(
    voiceSettings: VoiceSettings,
    waveStyle: VoiceWaveStyle,
    onWaveStyleChange: (VoiceWaveStyle) -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onToggleOfflineStt: () -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onTestVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Auto-Speak Replies (TTS)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = voiceSettings.autoSpeak,
                    onCheckedChange = { onToggleAutoSpeak() },
                    modifier = Modifier.testTag("voice_auto_speak_switch")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Prefer Offline STT Pack",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = voiceSettings.preferOfflineStt,
                    onCheckedChange = { onToggleOfflineStt() },
                    modifier = Modifier.testTag("voice_offline_stt_switch")
                )
            }

            // Pitch Tone Presets
            Text(
                text = "Voice Pitch Presets",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VOICE_PITCH_PRESETS.forEach { preset ->
                    val isSelected = abs(voiceSettings.speechPitch - preset.pitch) < 0.05f
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onSpeechPitchChange(preset.pitch)
                            onSpeechRateChange(preset.suggestedRate)
                        },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("voice_pitch_preset_${preset.id}")
                    )
                }
            }

            // Live Pitch Frequency Preview
            VoicePitchCurvePreview(
                pitch = voiceSettings.speechPitch,
                rate = voiceSettings.speechRate
            )

            // Fine Pitch Slider (0.50x - 2.00x)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Pitch ${String.format(java.util.Locale.US, "%.2f", voiceSettings.speechPitch)}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(72.dp)
                )
                Slider(
                    value = voiceSettings.speechPitch.coerceIn(0.50f, 2.00f),
                    onValueChange = onSpeechPitchChange,
                    valueRange = 0.50f..2.00f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_pitch_slider")
                )
            }

            // Speech Rate Slider (0.65x - 1.55x)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Speed ${String.format(java.util.Locale.US, "%.2f", voiceSettings.speechRate)}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(72.dp)
                )
                Slider(
                    value = voiceSettings.speechRate.coerceIn(0.65f, 1.55f),
                    onValueChange = onSpeechRateChange,
                    valueRange = 0.65f..1.55f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_rate_slider")
                )
            }

            // Visualizer Style Row inside Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Wave:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                VoiceWaveStyle.entries.forEach { style ->
                    FilterChip(
                        selected = waveStyle == style,
                        onClick = { onWaveStyleChange(style) },
                        label = { Text(style.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("settings_wave_style_${style.id.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                OutlinedButton(
                    onClick = {
                        onSpeechPitchChange(1.00f)
                        onSpeechRateChange(0.96f)
                    },
                    modifier = Modifier.testTag("voice_reset_tts_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = stringResource(R.string.cd_reset_voice_pitch),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
                OutlinedButton(
                    onClick = onTestVoice,
                    modifier = Modifier.testTag("voice_test_tts_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Preview Voice")
                }
            }
        }
    }
}
