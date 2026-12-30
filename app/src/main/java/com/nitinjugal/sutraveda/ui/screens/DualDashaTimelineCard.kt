package com.nitinjugal.sutraveda.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinjugal.sutraveda.engine.DashaLifeEventsEngine
import com.nitinjugal.sutraveda.model.DashaPeriod
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.model.LifeEventCategory
import com.nitinjugal.sutraveda.model.LifeEventForecast
import com.nitinjugal.sutraveda.model.YoginiDashaPeriod

private enum class DashaTimelineMode(val label: String) {
    VIMSHOTTARI("Vimshottari"),
    YOGINI("Yogini"),
    DUAL("Dual Sync")
}

private data class TimelineSegment(
    val id: String,
    val label: String,
    val years: Double,
    val isCurrent: Boolean,
    val progressFrac: Float,
    val color: Color
)

/**
 * Detailed interactive Vimshottari & Yogini Dasha Timeline View with proportional lifespan bar,
 * TODAY cursor, expandable Antardasha/Pratyantardasha trees, life-event domain filters,
 * and Dual-System Convergence synthesis.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DualDashaTimelineCard(
    report: JyotishReport,
    modifier: Modifier = Modifier,
    profileName: String = "SutraVeda Chart"
) {
    if (report.dashas.isEmpty()) return

    val context = LocalContext.current
    var mode by remember { mutableStateOf(DashaTimelineMode.VIMSHOTTARI) }
    var eventFilter by remember { mutableStateOf<LifeEventCategory?>(null) }
    var yoginiCycleFilter by remember { mutableIntStateOf(0) } // 0 = All, 1/2/3 = specific cycle
    var copiedNote by remember { mutableStateOf(false) }
    var showCalendarReminders by remember { mutableStateOf(false) }

    var expandedVimMaha by remember(report.currentMahadasha) { mutableStateOf<String?>(report.currentMahadasha) }
    var expandedVimAntar by remember(report.currentMahadasha, report.currentAntardasha) {
        mutableStateOf<String?>("${report.currentMahadasha}_${report.currentAntardasha}")
    }

    val activeYogMaha = remember(report.yoginiDashas) {
        report.yoginiDashas.firstOrNull { it.isCurrent } ?: report.yoginiDashas.firstOrNull()
    }
    var expandedYogKey by remember(activeYogMaha) {
        mutableStateOf(activeYogMaha?.let { "${it.cycleNumber}_${it.yoginiName}" })
    }
    var expandedYogAntarKey by remember(activeYogMaha) {
        mutableStateOf(activeYogMaha?.let { "${it.cycleNumber}_${it.yoginiName}_${it.activeAntardasha}" })
    }

    val nowYear = report.currentDecimalYear

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timeline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Dasha Timeline & Life Events", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Vimshottari ${report.currentMahadasha}–${report.currentAntardasha} • Yogini ${report.currentYoginiMahadasha}–${report.currentYoginiAntardasha}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Dasha Timeline", buildDashaSummaryText(report)))
                        copiedNote = true
                    },
                    modifier = Modifier.testTag("copy_dasha_summary_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy Dasha timeline summary",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (copiedNote) {
                Text(
                    text = "Copied Vimshottari & Yogini Dasha timeline summary.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // Quick launch for Calendar Export (.ics) & Offline Notification Reminders
            Button(
                onClick = { showCalendarReminders = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_dasha_calendar_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.EventAvailable,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Calendar Export & Shift Reminders")
            }

            // Mode Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DashaTimelineMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m; copiedNote = false },
                        label = { Text(m.label) },
                        leadingIcon = if (m == DashaTimelineMode.DUAL) {
                            { Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("dasha_mode_${m.name.lowercase()}")
                    )
                }
            }

            // Life Event Domain Filter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = eventFilter == null,
                    onClick = { eventFilter = null },
                    label = { Text("All Events", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("event_filter_all")
                )
                LifeEventCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = eventFilter == cat,
                        onClick = { eventFilter = if (eventFilter == cat) null else cat },
                        label = { Text(cat.shortLabel, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.testTag("event_filter_${cat.name.lowercase()}")
                    )
                }
            }

            AnimatedContent(
                targetState = mode,
                label = "dasha_mode_transition"
            ) { activeMode ->
                when (activeMode) {
                    DashaTimelineMode.VIMSHOTTARI -> VimshottariSection(
                        report = report,
                        nowYear = nowYear,
                        eventFilter = eventFilter,
                        expandedMaha = expandedVimMaha,
                        expandedAntarKey = expandedVimAntar,
                        onToggleMaha = { lord -> expandedVimMaha = if (expandedVimMaha == lord) null else lord },
                        onFocusMaha = { lord -> expandedVimMaha = lord },
                        onToggleAntar = { key -> expandedVimAntar = if (expandedVimAntar == key) null else key }
                    )

                    DashaTimelineMode.YOGINI -> YoginiSection(
                        report = report,
                        nowYear = nowYear,
                        cycleFilter = yoginiCycleFilter,
                        eventFilter = eventFilter,
                        expandedKey = expandedYogKey,
                        expandedAntarKey = expandedYogAntarKey,
                        onCycleFilterChange = { yoginiCycleFilter = it },
                        onToggleMaha = { k -> expandedYogKey = if (expandedYogKey == k) null else k },
                        onFocusMaha = { k -> expandedYogKey = k },
                        onToggleAntar = { k -> expandedYogAntarKey = if (expandedYogAntarKey == k) null else k }
                    )

                    DashaTimelineMode.DUAL -> DualSyncSection(
                        report = report,
                        nowYear = nowYear,
                        eventFilter = eventFilter
                    )
                }
            }
        }
    }

    if (showCalendarReminders) {
        DashaCalendarRemindersScreen(
            report = report,
            profileName = profileName,
            onDismiss = { showCalendarReminders = false }
        )
    }
}

@Composable
private fun ProportionalTimelineBar(
    title: String,
    segments: List<TimelineSegment>,
    onSegmentTap: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            segments.forEach { seg ->
                val segWidth = (seg.years * 14.0).coerceIn(38.0, 148.0).dp
                Box(
                    modifier = Modifier
                        .width(segWidth)
                        .height(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(seg.color.copy(alpha = if (seg.isCurrent) 0.38f else 0.16f))
                        .border(
                            width = if (seg.isCurrent) 1.5.dp else 0.5.dp,
                            color = if (seg.isCurrent) MaterialTheme.colorScheme.primary else seg.color.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSegmentTap(seg.id) }
                ) {
                    if (seg.isCurrent) {
                        // TODAY vertical indicator marker inside active period
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(seg.progressFrac.coerceIn(0.03f, 0.97f))
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                        ) {
                            Text(
                                text = "NOW",
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = seg.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (seg.isCurrent) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${String.format(java.util.Locale.US, "%.1f", seg.years)}y",
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivePeriodGauge(
    title: String,
    subtitle: String,
    dateRange: String,
    progressFrac: Float,
    progressLabel: String
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                Text(progressLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            LinearProgressIndicator(
                progress = { progressFrac.coerceIn(0.02f, 1f) },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Text(dateRange, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun VimshottariSection(
    report: JyotishReport,
    nowYear: Double,
    eventFilter: LifeEventCategory?,
    expandedMaha: String?,
    expandedAntarKey: String?,
    onToggleMaha: (String) -> Unit,
    onFocusMaha: (String) -> Unit,
    onToggleAntar: (String) -> Unit
) {
    val activeMaha = report.dashas.firstOrNull { it.isCurrent } ?: report.dashas.first()
    val (frac, label) = DashaLifeEventsEngine.progressInfo(activeMaha.startYear, activeMaha.endYear, nowYear)

    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary
    )
    val segments = report.dashas.mapIndexed { idx, m ->
        val (mFrac, _) = DashaLifeEventsEngine.progressInfo(m.startYear, m.endYear, nowYear)
        TimelineSegment(
            id = m.lord,
            label = m.lord,
            years = m.durationYears,
            isCurrent = m.isCurrent,
            progressFrac = mFrac,
            color = palette[idx % palette.size]
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ActivePeriodGauge(
            title = "Active: ${report.currentMahadasha}–${report.currentAntardasha}",
            subtitle = if (report.currentPratyantardasha.isNotBlank()) "Pratyantardasha: ${report.currentPratyantardasha}" else "120-year Nakshatra planetary cycle",
            dateRange = "${activeMaha.startDateStr} – ${activeMaha.endDateStr}",
            progressFrac = frac,
            progressLabel = label
        )

        ProportionalTimelineBar(
            title = "120-Year Vimshottari Timeline (tap any span to jump)",
            segments = segments,
            onSegmentTap = onFocusMaha
        )

        report.dashas.forEach { maha ->
            VimshottariMahaItem(
                maha = maha,
                nowYear = nowYear,
                isOpen = expandedMaha == maha.lord,
                expandedAntarKey = expandedAntarKey,
                eventFilter = eventFilter,
                onToggleMaha = { onToggleMaha(maha.lord) },
                onToggleAntar = onToggleAntar
            )
        }
    }
}

@Composable
private fun VimshottariMahaItem(
    maha: DashaPeriod,
    nowYear: Double,
    isOpen: Boolean,
    expandedAntarKey: String?,
    eventFilter: LifeEventCategory?,
    onToggleMaha: () -> Unit,
    onToggleAntar: (String) -> Unit
) {
    val (_, mStatus) = DashaLifeEventsEngine.progressInfo(maha.startYear, maha.endYear, nowYear)
    Surface(
        color = if (maha.isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.44f)
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (maha.isCurrent) 1.dp else 0.dp,
                color = if (maha.isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("dasha_maha_${maha.lord}")
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleMaha)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${maha.lord} Mahadasha",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (maha.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        StatusChip(if (maha.isCurrent) "ACTIVE" else mStatus, maha.isCurrent)
                    }
                    Text(
                        text = "${maha.startDateStr} – ${maha.endDateStr} (${String.format(java.util.Locale.US, "%.1f", maha.durationYears)} yrs)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (isOpen) "Collapse ${maha.lord}" else "Expand ${maha.lord}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = isOpen) {
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (maha.prediction.isNotBlank()) {
                        Text(maha.prediction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    maha.antardashas.forEach { antar ->
                        val key = "${maha.lord}_${antar.lord}"
                        val antarOpen = expandedAntarKey == key
                        Surface(
                            color = if (antar.isCurrent) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dasha_antar_${maha.lord}_${antar.lord}")
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleAntar(key) }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${maha.lord}–${antar.lord}${if (antar.isCurrent) " • Active" else ""}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (antar.isCurrent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${antar.startDateStr} – ${antar.endDateStr} (${String.format(java.util.Locale.US, "%.1f", antar.durationMonths)} mo)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = if (antarOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = "Toggle ${antar.lord} details",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AnimatedVisibility(visible = antarOpen) {
                                    Column(
                                        modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(antar.prediction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        LifeEventsBlock(antar.lifeEvents, eventFilter)
                                        if (antar.pratyantardashas.isNotEmpty()) {
                                            Text("Pratyantardasha Sub-Periods", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            antar.pratyantardashas.forEach { p ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "↳ ${p.lord}${if (p.isCurrent) " ★" else ""}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (p.isCurrent) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (p.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "${p.startDateStr} – ${p.endDateStr}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
        }
    }
}

@Composable
private fun YoginiSection(
    report: JyotishReport,
    nowYear: Double,
    cycleFilter: Int,
    eventFilter: LifeEventCategory?,
    expandedKey: String?,
    expandedAntarKey: String?,
    onCycleFilterChange: (Int) -> Unit,
    onToggleMaha: (String) -> Unit,
    onFocusMaha: (String) -> Unit,
    onToggleAntar: (String) -> Unit
) {
    if (report.yoginiDashas.isEmpty()) return
    val active = report.yoginiDashas.firstOrNull { it.isCurrent } ?: report.yoginiDashas.first()
    val (frac, label) = DashaLifeEventsEngine.progressInfo(active.startYear, active.endYear, nowYear)

    val visibleDashas = remember(report.yoginiDashas, cycleFilter) {
        if (cycleFilter == 0) report.yoginiDashas
        else report.yoginiDashas.filter { it.cycleNumber == cycleFilter }
    }

    val segments = visibleDashas.map { y ->
        val (yFrac, _) = DashaLifeEventsEngine.progressInfo(y.startYear, y.endYear, nowYear)
        val col = when (y.quality) {
            "Auspicious" -> MaterialTheme.colorScheme.secondary
            "Intense" -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.primary
        }
        TimelineSegment(
            id = "${y.cycleNumber}_${y.yoginiName}",
            label = "${y.yoginiName} (C${y.cycleNumber})",
            years = y.durationYears,
            isCurrent = y.isCurrent,
            progressFrac = yFrac,
            color = col
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ActivePeriodGauge(
            title = "Active: ${active.yoginiName}–${active.activeAntardasha.orEmpty()} (${active.planetRuler})",
            subtitle = "36-year Yogini cycle #${active.cycleNumber} • ${active.quality}",
            dateRange = "${active.startDateStr} – ${active.endDateStr}",
            progressFrac = frac,
            progressLabel = label
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0 to "All Cycles", 1 to "Cycle 1", 2 to "Cycle 2", 3 to "Cycle 3").forEach { (id, lbl) ->
                FilterChip(
                    selected = cycleFilter == id,
                    onClick = { onCycleFilterChange(id) },
                    label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("yogini_cycle_$id")
                )
            }
        }

        ProportionalTimelineBar(
            title = "Yogini 36-Year Cycle Timeline (tap any span to jump)",
            segments = segments,
            onSegmentTap = onFocusMaha
        )

        visibleDashas.forEach { y ->
            val key = "${y.cycleNumber}_${y.yoginiName}"
            YoginiMahaItem(
                period = y,
                nowYear = nowYear,
                isOpen = expandedKey == key,
                expandedAntarKey = expandedAntarKey,
                eventFilter = eventFilter,
                onToggleMaha = { onToggleMaha(key) },
                onToggleAntar = onToggleAntar
            )
        }
    }
}

@Composable
private fun YoginiMahaItem(
    period: YoginiDashaPeriod,
    nowYear: Double,
    isOpen: Boolean,
    expandedAntarKey: String?,
    eventFilter: LifeEventCategory?,
    onToggleMaha: () -> Unit,
    onToggleAntar: (String) -> Unit
) {
    val (_, status) = DashaLifeEventsEngine.progressInfo(period.startYear, period.endYear, nowYear)
    Surface(
        color = if (period.isCurrent) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (period.isCurrent) 1.dp else 0.dp,
                color = if (period.isCurrent) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("yogini_maha_${period.cycleNumber}_${period.yoginiName}")
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleMaha)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${period.yoginiName} (${period.planetRuler}) • C${period.cycleNumber}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (period.isCurrent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                        StatusChip(if (period.isCurrent) "ACTIVE" else period.quality, period.isCurrent)
                    }
                    Text(
                        text = "${period.startDateStr} – ${period.endDateStr} (${String.format(java.util.Locale.US, "%.1f", period.durationYears)} yrs) • $status",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = "Toggle ${period.yoginiName} Antardashas",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = isOpen) {
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(period.prediction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    period.antardashas.forEach { a ->
                        val aKey = "${period.cycleNumber}_${period.yoginiName}_${a.yoginiName}"
                        val aOpen = expandedAntarKey == aKey
                        Surface(
                            color = if (a.isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("yogini_antar_${period.yoginiName}_${a.yoginiName}")
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleAntar(aKey) }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${period.yoginiName}–${a.yoginiName} (${a.planetRuler})${if (a.isCurrent) " • Active" else ""}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (a.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${a.startDateStr} – ${a.endDateStr} (${String.format(java.util.Locale.US, "%.1f", a.durationMonths)} mo)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = if (aOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = "Toggle ${a.yoginiName} forecast",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AnimatedVisibility(visible = aOpen) {
                                    Column(
                                        modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(a.prediction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        LifeEventsBlock(a.lifeEvents, eventFilter)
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
private fun DualSyncSection(
    report: JyotishReport,
    nowYear: Double,
    eventFilter: LifeEventCategory?
) {
    val activeVim = report.dashas.firstOrNull { it.isCurrent } ?: report.dashas.first()
    val activeVimAntar = activeVim.antardashas.firstOrNull { it.isCurrent } ?: activeVim.antardashas.firstOrNull()
    val activeYog = report.yoginiDashas.firstOrNull { it.isCurrent } ?: report.yoginiDashas.firstOrNull()
    val activeYogAntar = activeYog?.antardashas?.firstOrNull { it.isCurrent } ?: activeYog?.antardashas?.firstOrNull()

    val convergence = if (activeYog != null && activeYogAntar != null) {
        DashaLifeEventsEngine.synthesizeDualConvergence(
            vimMaha = report.currentMahadasha,
            vimAntar = report.currentAntardasha,
            yogMaha = activeYog.yoginiName,
            yogMahaPlanet = activeYog.planetRuler,
            yogAntar = activeYogAntar.yoginiName,
            yogAntarPlanet = activeYogAntar.planetRuler
        )
    } else ""

    val upcoming = remember(report.dashas, report.yoginiDashas, nowYear) {
        DashaLifeEventsEngine.upcomingShifts(report.dashas, report.yoginiDashas, nowYear, limit = 6)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("VIMSHOTTARI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text("${report.currentMahadasha}–${report.currentAntardasha}", style = MaterialTheme.typography.titleSmall)
                    activeVimAntar?.let {
                        Text("${it.startDateStr} – ${it.endDateStr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("YOGINI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Text(
                        text = activeYog?.let { "${it.yoginiName}–${it.activeAntardasha.orEmpty()}" }.orEmpty(),
                        style = MaterialTheme.typography.titleSmall
                    )
                    activeYogAntar?.let {
                        Text("${it.startDateStr} – ${it.endDateStr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (convergence.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Dual-System Convergence", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(convergence, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        activeVimAntar?.let {
            Text("Current Active Life Events", style = MaterialTheme.typography.titleSmall)
            LifeEventsBlock(it.lifeEvents, eventFilter)
        }

        if (upcoming.isNotEmpty()) {
            Text("Next Chronological Transitions (Both Systems)", style = MaterialTheme.typography.titleSmall)
            upcoming.forEach { shift ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${shift.system} • ${shift.periodLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (shift.system == "Vimshottari") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                            Text(shift.hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(shift.dateStr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LifeEventsBlock(
    events: List<LifeEventForecast>,
    filter: LifeEventCategory?
) {
    val shown = if (filter == null) events else events.filter { it.category == filter }
    if (shown.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        shown.forEach { ev ->
            val badgeColor = when (ev.favorability) {
                "Favorable" -> MaterialTheme.colorScheme.secondary
                "Transformative" -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.primary
            }
            Surface(
                color = badgeColor.copy(alpha = 0.09f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(ev.title, style = MaterialTheme.typography.labelMedium, color = badgeColor, fontWeight = FontWeight.SemiBold)
                        Text("• ${ev.favorability}", style = MaterialTheme.typography.labelSmall, color = badgeColor)
                    }
                    Text(ev.guidance, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, emphasized: Boolean) {
    Surface(
        color = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (emphasized) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun buildDashaSummaryText(report: JyotishReport): String = buildString {
    appendLine("SutraVeda Dasha Timeline Summary")
    appendLine("Active Vimshottari: ${report.currentMahadasha} -> ${report.currentAntardasha} -> ${report.currentPratyantardasha}")
    appendLine("Active Yogini: ${report.currentYoginiMahadasha} -> ${report.currentYoginiAntardasha}")
    appendLine()
    appendLine("Vimshottari Mahadashas:")
    report.dashas.forEach { m ->
        appendLine("• ${m.lord}: ${m.startDateStr} - ${m.endDateStr}${if (m.isCurrent) " [ACTIVE]" else ""}")
    }
    appendLine()
    appendLine("Yogini Cycle 1:")
    report.yoginiDashas.filter { it.cycleNumber == 1 }.forEach { y ->
        appendLine("• ${y.yoginiName} (${y.planetRuler}): ${y.startDateStr} - ${y.endDateStr}${if (y.isCurrent) " [ACTIVE]" else ""}")
    }
}
