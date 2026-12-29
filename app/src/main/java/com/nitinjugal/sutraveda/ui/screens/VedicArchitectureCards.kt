package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nitinjugal.sutraveda.engine.BirthTimeSensitivityEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.JyotishReport

/**
 * Interactive birth-time sensitivity checker showing exact minute margins
 * that flip D1 Lagna, D9 Navamsa, D10 Dashamsha, D60 Shashtiamsha, and Moon Pada,
 * alongside a clear Astronomical Facts vs. Interpretive Framing callout.
 */
@Composable
fun BirthTimeSensitivityCard(
    profile: BirthProfile?,
    report: JyotishReport,
    modifier: Modifier = Modifier
) {
    if (profile == null) return
    val sensitivity = remember(profile, report.lagnaSignIndex, report.lagnaDegree) {
        BirthTimeSensitivityEngine.analyze(profile, report)
    }
    var windowMin by rememberSaveable { mutableIntStateOf(15) }

    val badgeColor = when (sensitivity.overallRating) {
        "High Stability" -> MaterialTheme.colorScheme.secondary
        "Moderate Stability" -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.tertiary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AccessTime, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Birth-Time Sensitivity", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = sensitivity.ayanamsha,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = sensitivity.overallRating.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Selectable uncertainty window
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("If time off by:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(5, 15, 30, 60).forEach { mins ->
                    val selected = windowMin == mins
                    FilterChip(
                        selected = selected,
                        onClick = { windowMin = mins },
                        label = { Text("±${mins}m", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("sensitivity_window_$mins")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sensitivity.metrics.forEach { m ->
                    val flipsInWindow = m.minMarginMin != null && m.minMarginMin <= windowMin
                    val rowAccent = if (flipsInWindow) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                    val marginLabel = buildString {
                        val e = m.earlierShiftMin?.let { "-${it}m" } ?: ">60m"
                        val l = m.laterShiftMin?.let { "+${it}m" } ?: ">60m"
                        append("$e / $l")
                    }
                    Surface(
                        color = if (flipsInWindow) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.30f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = if (flipsInWindow) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = rowAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${m.code}: ${m.currentValue}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = m.impactNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = marginLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = rowAccent
                                )
                                Text(
                                    text = if (flipsInWindow) "Flips in ±${windowMin}m" else "Stable",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = rowAccent
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Facts vs. Interpretation (${sensitivity.chartSystem})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = sensitivity.summaryAdvice + " Planetary degrees, nakshatra padas, and 337 bindus are astronomical math; yoga and dasha meanings are classical BPHS commentary.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Displays the 3-layer Deterministic Math + Curated Local RAG + MCP/Open-Weights LLM
 * stack inside the Server Hub screen, with live probe triggers for the new endpoints.
 */
@Composable
fun OpenSourceStackArchitectureCard(
    isServerRunning: Boolean,
    isProbing: Boolean,
    onProbeSensitivity: () -> Unit,
    onProbeConventions: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Architecture, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Column {
                    Text("Hybrid Open-Source Stack", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Deterministic math • curated RAG • grounded synthesis",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            StackLayerRow(
                step = "1",
                title = "Compute (Deterministic Math)",
                detail = "Lahiri / Chitrapaksha sidereal whole-sign D1–D60, Ashtakavarga 337, Dashas & transits — compatible with NASA JPL / Swiss Ephemeris, LibreJyotish & VedAstro MCP.",
                accent = MaterialTheme.colorScheme.primary
            )
            StackLayerRow(
                step = "2",
                title = "Retrieve (Curated Local RAG)",
                detail = "Offline Room index with ayanamsha & chart-system tags, covering 9 Grahas, 27 Nakshatras, 12 Bhavas, combustion, retrograde, exaltation & doshas (OurNakshatra / BPHS pattern).",
                accent = MaterialTheme.colorScheme.secondary
            )
            StackLayerRow(
                step = "3",
                title = "Reason (Strict Grounded Synthesis)",
                detail = "Cites only JSON facts + retrieved passages, runs birth-time sensitivity checks, and separates astronomical facts from classical commentary.",
                accent = MaterialTheme.colorScheme.tertiary
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Science, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Research note: Real birth-time + life-event datasets suffer from time rounding, geography & survivorship bias — treat correlations as exploratory, not predictive proof.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onProbeSensitivity,
                    enabled = isServerRunning && !isProbing,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("server_probe_sensitivity_button")
                ) {
                    Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sensitivity", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onProbeConventions,
                    enabled = isServerRunning && !isProbing,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("server_probe_conventions_button")
                ) {
                    Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Conventions", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun StackLayerRow(
    step: String,
    title: String,
    detail: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.20f))
            ) {
                Text(step, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = accent)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
