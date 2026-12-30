package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinjugal.sutraveda.engine.HouseTraitTimelineEngine
import com.nitinjugal.sutraveda.engine.HouseTraitTimelineEngine.GraphNodeKind
import com.nitinjugal.sutraveda.engine.HouseTraitTimelineEngine.TimelineRange
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.JyotishReport
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val GoldAccent = Color(0xFFE5C158)
private val CyanAccent = Color(0xFF4ECDC4)
private val EmeraldAccent = Color(0xFF52B788)
private val LavenderAccent = Color(0xFFB39DDB)
private val CoralAccent = Color(0xFFEF8C6C)
private val SlateMuted = Color(0xFF8FA3BF)

private fun colorForNodeKind(kind: GraphNodeKind): Color = when (kind) {
    GraphNodeKind.CENTER_HOUSE -> GoldAccent
    GraphNodeKind.LORD -> GoldAccent
    GraphNodeKind.OCCUPANT -> EmeraldAccent
    GraphNodeKind.PARASHARI_ASPECT -> CyanAccent
    GraphNodeKind.JAIMINI_ASPECT -> LavenderAccent
    GraphNodeKind.RULE_EXCEPTION -> CoralAccent
    GraphNodeKind.ACTIVE_CLOCK -> Color(0xFF81D4FA)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HouseTimelineMindGraphSection(
    profile: BirthProfile?,
    jyotish: JyotishReport,
    isWide: Boolean,
    onAskOracle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val charts = remember(jyotish.allDivisionalCharts.size, jyotish.lagnaSignIndex) {
        HouseTraitTimelineEngine.availableCharts(jyotish)
    }
    var selectedChartCode by rememberSaveable { mutableStateOf("D1") }
    var selectedHouse by rememberSaveable { mutableIntStateOf(10) }
    var selectedRange by rememberSaveable { mutableStateOf(TimelineRange.TWENTY_YEARS) }
    var compareHouse by rememberSaveable { mutableStateOf<Int?>(null) }
    var milestoneFilter by rememberSaveable { mutableStateOf("All") }

    val analysis = remember(
        profile?.signatureKey(),
        jyotish.lagnaSignIndex,
        jyotish.currentAntardasha,
        selectedHouse,
        selectedChartCode,
        selectedRange,
        compareHouse
    ) {
        HouseTraitTimelineEngine.analyzeHouse(
            profile = profile,
            report = jyotish,
            houseNumber = selectedHouse,
            chartCode = selectedChartCode,
            range = selectedRange,
            compareHouse = compareHouse
        )
    }

    var selectedTimelineIdx by remember(selectedHouse, selectedChartCode, selectedRange, analysis.presentIndex) {
        mutableIntStateOf(analysis.presentIndex)
    }
    var selectedNodeId by remember(selectedHouse, selectedChartCode) {
        mutableStateOf(analysis.mindGraphCenter.id)
    }

    val activeNode = remember(selectedNodeId, analysis) {
        if (selectedNodeId == analysis.mindGraphCenter.id) {
            analysis.mindGraphCenter
        } else {
            analysis.mindGraphSatellites.firstOrNull { it.id == selectedNodeId }
                ?: analysis.mindGraphCenter
        }
    }

    val activePoint = analysis.timeline.getOrNull(selectedTimelineIdx)
        ?: analysis.timeline.getOrNull(analysis.presentIndex)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Chart & 12-House Selector
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().testTag("timeline_chart_picker_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "All Charts & All 12 Houses • Multi-Clock Timeline + Mind Graph",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Switch any divisional chart, zoom from 5-Year Pratyantardasha to Full Lifetime, overlay a 2nd trait curve, and tap directly on the curve or Mind Graph!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    charts.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedChartCode == code,
                            onClick = { selectedChartCode = code },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("chart_chip_$code")
                        )
                    }
                }

                // All-12-Houses Strip (padding strictly inside border to avoid clipping)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    analysis.housePills.forEach { pill ->
                        val isSel = pill.house == selectedHouse
                        Surface(
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .border(
                                    width = if (isSel) 1.5.dp else 1.dp,
                                    color = if (isSel) GoldAccent else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedHouse = pill.house
                                    if (compareHouse == pill.house) compareHouse = null
                                }
                                .testTag("house_pill_${pill.house}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("${pill.emoji} H${pill.house}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                Text(pill.shortTitle.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                Text(
                                    "${pill.score}/100${if (pill.occupantCount > 0) " • ${pill.occupantCount}p" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pill.score >= 70) EmeraldAccent else if (pill.score >= 55) GoldAccent else CoralAccent,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Easy Summary + Ask Oracle
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(analysis.plainSummary, style = MaterialTheme.typography.bodySmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Lord: ${analysis.lord} (${analysis.lordDignity}) • SAV ${analysis.savBindus} bindus",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Button(
                                onClick = {
                                    val cmpNote = if (analysis.compareHouseLabel.isNotBlank()) " compared with ${analysis.compareHouseLabel}" else ""
                                    val periodNote = activePoint?.let { " focusing on ${it.fullLabel} (${it.dateRange})" }.orEmpty()
                                    onAskOracle(
                                        "Explain House ${analysis.house} (${analysis.houseTitle}) in my ${analysis.chartCode} chart$cmpNote$periodNote across past, present, and future with aspects and exceptions"
                                    )
                                },
                                modifier = Modifier.testTag("ask_oracle_house_timeline")
                            ) {
                                Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Ask Oracle", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // 2. Multi-Clock Timeline Curve + Interactive Mind Graph
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                TraitTimelineCard(
                    analysis = analysis,
                    selectedRange = selectedRange,
                    compareHouse = compareHouse,
                    selectedIdx = selectedTimelineIdx,
                    activePoint = activePoint,
                    onRangeChange = { selectedRange = it },
                    onCompareChange = { compareHouse = it },
                    onSelectIdx = { selectedTimelineIdx = it },
                    modifier = Modifier.weight(1.18f)
                )
                HouseMindGraphCard(
                    analysis = analysis,
                    activeNode = activeNode,
                    onSelectNode = { selectedNodeId = it },
                    modifier = Modifier.weight(0.95f)
                )
            }
        } else {
            TraitTimelineCard(
                analysis = analysis,
                selectedRange = selectedRange,
                compareHouse = compareHouse,
                selectedIdx = selectedTimelineIdx,
                activePoint = activePoint,
                onRangeChange = { selectedRange = it },
                onCompareChange = { compareHouse = it },
                onSelectIdx = { selectedTimelineIdx = it }
            )
            HouseMindGraphCard(
                analysis = analysis,
                activeNode = activeNode,
                onSelectNode = { selectedNodeId = it }
            )
        }

        // 3. Filterable Key Life Milestones / Turning Points Card
        val filteredMilestones = remember(analysis.timeline, milestoneFilter) {
            when (milestoneFilter) {
                "Past" -> analysis.timeline.mapIndexedNotNull { i, p -> if (p.phase == "Past") i to p else null }
                "Present" -> analysis.timeline.mapIndexedNotNull { i, p -> if (p.phase == "Present") i to p else null }
                "Future" -> analysis.timeline.mapIndexedNotNull { i, p -> if (p.phase == "Future") i to p else null }
                "Peaks" -> analysis.timeline.mapIndexedNotNull { i, p -> if (p.isPeakWindow || p.score >= 70) i to p else null }
                else -> analysis.timeline.mapIndexed { i, p -> i to p }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().testTag("life_milestones_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Life Turning Points (${filteredMilestones.size})", style = MaterialTheme.typography.titleMedium)
                    Text("Tap any card to jump on graph", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Past", "Present", "Future", "Peaks").forEach { f ->
                        FilterChip(
                            selected = milestoneFilter == f,
                            onClick = { milestoneFilter = f },
                            label = { Text(if (f == "Peaks") "Peaks ★" else f, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("milestone_filter_${f.lowercase(Locale.US)}")
                        )
                    }
                }
                if (filteredMilestones.isEmpty()) {
                    Text("No periods match this filter in ${selectedRange.label}. Try 'All' or switch horizon.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredMilestones.forEach { (origIdx, pt) ->
                            val isSel = origIdx == selectedTimelineIdx
                            val accent = when {
                                pt.isPeakWindow -> GoldAccent
                                pt.phase == "Present" -> CyanAccent
                                pt.phase == "Future" -> EmeraldAccent
                                else -> SlateMuted
                            }
                            Surface(
                                color = if (isSel) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .border(if (isSel) 1.5.dp else 1.dp, accent.copy(alpha = if (isSel) 0.95f else 0.35f), RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedTimelineIdx = origIdx }
                            ) {
                                Column(
                                    modifier = Modifier.width(248.dp).padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            "${if (pt.isPeakWindow) "★ " else ""}${pt.fullLabel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("${pt.score}/100", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                                    }
                                    Text(
                                        "${pt.phase} • ${pt.dateRange} • ${pt.ageRange}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${pt.clockAgreementCount}/3 Clocks • ${pt.yoginiCrossCheck}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        pt.driverReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        minLines = 2,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Collated Rules, Aspects, Exceptions & Cross-Chart D1→D60 Journey
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Rules, Aspects, Exceptions & Cross-Chart Journey (H${analysis.house} • ${analysis.chartCode})",
                    style = MaterialTheme.typography.titleMedium
                )

                Text("Rules, Regulations & Exceptions", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    analysis.rulesAndExceptions.forEach { r ->
                        val accent = if (r.tag == "Exception" && r.isPositive) EmeraldAccent else if (!r.isPositive) CoralAccent else CyanAccent
                        Surface(
                            color = accent.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        ) {
                            Column(
                                modifier = Modifier.width(244.dp).padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text("${r.tag.uppercase(Locale.US)} • ${r.title}", style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
                                Text(r.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Parashari Planet Aspects (${analysis.parashariAspects.size})", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
                        if (analysis.parashariAspects.isEmpty()) {
                            Text("No direct full planet aspects into House ${analysis.house} in ${analysis.chartCode}.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            analysis.parashariAspects.forEach { asp ->
                                Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text("${asp.sourcePlanetOrSign} (from H${asp.fromHouse}) • ${asp.aspectLabel}", style = MaterialTheme.typography.labelMedium, color = CyanAccent, fontWeight = FontWeight.SemiBold)
                                        Text(asp.plainMeaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Jaimini Sign Aspects (${analysis.jaiminiAspects.size})", style = MaterialTheme.typography.labelLarge, color = LavenderAccent)
                        if (analysis.jaiminiAspects.isEmpty()) {
                            Text("No sign-level Jaimini aspect found.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            analysis.jaiminiAspects.forEach { asp ->
                                Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text("${asp.sourcePlanetOrSign} (H${asp.fromHouse}) • ${asp.aspectLabel}", style = MaterialTheme.typography.labelMedium, color = LavenderAccent, fontWeight = FontWeight.SemiBold)
                                        Text(asp.plainMeaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                if (analysis.crossChartTracks.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("${analysis.lord} (H${analysis.house} Lord) Across All Key Charts", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        analysis.crossChartTracks.forEach { t ->
                            val cColor = when (t.dignityShort) {
                                "Exalted", "Own Sign" -> EmeraldAccent
                                "Debilitated" -> CoralAccent
                                else -> SlateMuted
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .border(1.dp, cColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedChartCode = t.chartCode }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(t.chartTitle, style = MaterialTheme.typography.labelSmall, color = GoldAccent, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    Text("${t.lordSign} • H${t.lordHouse}", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                                    Text(t.dignityShort, style = MaterialTheme.typography.labelSmall, color = cColor, maxLines = 1, softWrap = false)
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
private fun TraitTimelineCard(
    analysis: HouseTraitTimelineEngine.HouseTraitAnalysis,
    selectedRange: TimelineRange,
    compareHouse: Int?,
    selectedIdx: Int,
    activePoint: HouseTraitTimelineEngine.TimelinePoint?,
    onRangeChange: (TimelineRange) -> Unit,
    onCompareChange: (Int?) -> Unit,
    onSelectIdx: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubIdx by remember(activePoint?.id) { mutableStateOf<Int?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth().testTag("trait_timeline_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Past • Present • Future Curve", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${analysis.houseEmoji} H${analysis.house} ${analysis.houseTitle} (${analysis.chartCode})",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegendDot("Past", SlateMuted)
                    LegendDot("Now", GoldAccent)
                    LegendDot("Future", CyanAccent)
                }
            }

            // Horizon Zoom Controls (5Y Zoom / 20Y Window / Full Life)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TimelineRange.entries.forEach { r ->
                    FilterChip(
                        selected = selectedRange == r,
                        onClick = { onRangeChange(r) },
                        label = { Text(r.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("range_chip_${r.name.lowercase(Locale.US)}")
                    )
                }
            }

            // Optional 2-Trait Compare Curve Strip
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Compare:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilterChip(
                    selected = compareHouse == null,
                    onClick = { onCompareChange(null) },
                    label = { Text("None", style = MaterialTheme.typography.labelSmall) }
                )
                listOf(10 to "H10 Career", 7 to "H7 Love", 2 to "H2 Wealth", 1 to "H1 Health", 5 to "H5 Mind", 4 to "H4 Home", 9 to "H9 Luck")
                    .filter { it.first != analysis.house }
                    .forEach { (hNum, hLbl) ->
                        FilterChip(
                            selected = compareHouse == hNum,
                            onClick = { onCompareChange(if (compareHouse == hNum) null else hNum) },
                            label = { Text(hLbl, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("compare_chip_$hNum")
                        )
                    }
            }

            val pts = analysis.timeline
            if (pts.size >= 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(215.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    // Y-axis helper labels
                    Column(
                        modifier = Modifier.fillMaxSize().padding(start = 8.dp, top = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Peak", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = SlateMuted.copy(alpha = 0.7f))
                        Text("Bal", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = SlateMuted.copy(alpha = 0.7f))
                        Text("Calm", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = SlateMuted.copy(alpha = 0.7f))
                    }

                    // Interactive tappable smooth Bezier curve + optional Compare overlay
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 36.dp, end = 16.dp, top = 22.dp, bottom = 26.dp)
                            .pointerInput(pts.size) {
                                detectTapGestures { offset ->
                                    val stepX = size.width / (pts.size - 1).coerceAtLeast(1).toFloat()
                                    val tappedIdx = (offset.x / stepX).roundToInt().coerceIn(0, pts.lastIndex)
                                    onSelectIdx(tappedIdx)
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        val stepX = w / (pts.size - 1).coerceAtLeast(1)

                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        listOf(0.15f, 0.5f, 0.85f).forEach { frac ->
                            drawLine(
                                color = Color.White.copy(alpha = 0.08f),
                                start = Offset(0f, h * frac),
                                end = Offset(w, h * frac),
                                strokeWidth = 1.5f,
                                pathEffect = dash
                            )
                        }

                        // Present vertical beacon
                        val nowX = analysis.presentIndex.coerceIn(0, pts.lastIndex) * stepX
                        drawLine(
                            color = GoldAccent.copy(alpha = 0.65f),
                            start = Offset(nowX, -10f),
                            end = Offset(nowX, h + 4f),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                        )

                        // Optional Compare Curve (dashed Lavender)
                        if (analysis.comparePoints.size == pts.size) {
                            val cCoords = analysis.comparePoints.mapIndexed { i, sc ->
                                val normY = 1f - ((sc - 20f) / 80f).coerceIn(0f, 1f)
                                Offset(i * stepX, normY * h)
                            }
                            val cCurve = Path().apply {
                                moveTo(cCoords.first().x, cCoords.first().y)
                                for (i in 0 until cCoords.lastIndex) {
                                    val mx = (cCoords[i].x + cCoords[i + 1].x) * 0.5f
                                    cubicTo(mx, cCoords[i].y, mx, cCoords[i + 1].y, cCoords[i + 1].x, cCoords[i + 1].y)
                                }
                            }
                            drawPath(
                                path = cCurve,
                                color = LavenderAccent.copy(alpha = 0.85f),
                                style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f), cap = StrokeCap.Round)
                            )
                            cCoords.forEachIndexed { idx, off ->
                                if (idx == selectedIdx) {
                                    drawCircle(color = LavenderAccent, radius = 6f, center = off)
                                }
                            }
                        }

                        val coords = pts.mapIndexed { i, p ->
                            val normY = 1f - ((p.score - 20f) / 80f).coerceIn(0f, 1f)
                            Offset(i * stepX, normY * h)
                        }
                        val curve = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 0 until coords.lastIndex) {
                                val c1 = coords[i]
                                val c2 = coords[i + 1]
                                val mx = (c1.x + c2.x) * 0.5f
                                cubicTo(mx, c1.y, mx, c2.y, c2.x, c2.y)
                            }
                        }
                        val fill = Path().apply {
                            addPath(curve)
                            lineTo(coords.last().x, h)
                            lineTo(coords.first().x, h)
                            close()
                        }
                        drawPath(
                            path = fill,
                            brush = Brush.verticalGradient(colors = listOf(CyanAccent.copy(alpha = 0.30f), Color.Transparent))
                        )
                        drawPath(
                            path = curve,
                            brush = Brush.horizontalGradient(listOf(SlateMuted, GoldAccent, CyanAccent)),
                            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                        )

                        coords.forEachIndexed { idx, off ->
                            val p = pts[idx]
                            val dotColor = when {
                                p.isPeakWindow -> GoldAccent
                                p.phase == "Past" -> SlateMuted
                                p.phase == "Present" -> GoldAccent
                                else -> CyanAccent
                            }
                            val isSel = idx == selectedIdx
                            if (p.isPeakWindow) {
                                drawCircle(color = GoldAccent.copy(alpha = 0.25f), radius = 15f, center = off)
                            }
                            if (isSel) {
                                drawCircle(color = dotColor.copy(alpha = 0.35f), radius = 18f, center = off)
                            }
                            drawCircle(color = dotColor, radius = if (isSel) 9.5f else 6f, center = off)
                            drawCircle(color = Color(0xFF0E1320), radius = if (isSel) 4f else 2.5f, center = off)
                        }
                    }

                    // Bottom X-axis Year Labels aligned directly beneath curve points & NOW beacon
                    BoxWithConstraints(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(start = 36.dp, end = 16.dp, bottom = 5.dp)
                            .height(16.dp)
                    ) {
                        val lastIdx = (pts.size - 1).coerceAtLeast(1)
                        val pIdx = analysis.presentIndex.coerceIn(0, pts.lastIndex)
                        val candidateIndices = buildSet {
                            add(0)
                            add(pIdx)
                            add(pts.lastIndex)
                            val q1 = pts.size / 3
                            val q2 = (pts.size * 2) / 3
                            if (kotlin.math.abs(q1 - pIdx) >= 2 && q1 != 0 && q1 != pts.lastIndex) add(q1)
                            if (kotlin.math.abs(q2 - pIdx) >= 2 && q2 != 0 && q2 != pts.lastIndex) add(q2)
                        }.filter { idx ->
                            idx == pIdx || kotlin.math.abs(idx - pIdx) >= 2 || (idx == 0 && pIdx >= 1) || (idx == pts.lastIndex && pts.lastIndex - pIdx >= 1)
                        }.sorted()

                        val density = LocalDensity.current
                        val totalWpx = with(density) { maxWidth.toPx() }
                        val halfLabelPx = with(density) { 18.dp.toPx() }

                        candidateIndices.forEach { i ->
                            val p = pts[i]
                            val isNow = i == pIdx
                            val labelText = if (isNow) "NOW" else "${p.startDecYear.toInt()}"
                            val xCenterPx = (i.toFloat() / lastIdx.toFloat()) * totalWpx
                            val xStartPx = (xCenterPx - halfLabelPx).coerceIn(0f, (totalWpx - halfLabelPx * 2f).coerceAtLeast(0f))
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = if (isNow) FontWeight.Bold else FontWeight.Normal,
                                color = if (isNow) GoldAccent else SlateMuted,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .width(36.dp)
                                    .offset { IntOffset(xStartPx.roundToInt(), 0) }
                            )
                        }
                    }
                }

                if (analysis.compareHouseLabel.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        LegendDot("H${analysis.house} ${analysis.houseTitle.substringBefore(" ")} (Solid)", CyanAccent)
                        LegendDot("${analysis.compareHouseLabel} (Dashed)", LavenderAccent)
                    }
                }

                // Tappable chapter pills synced to graph dots
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pts.forEachIndexed { idx, p ->
                        val chipColor = when {
                            p.isPeakWindow -> GoldAccent
                            p.phase == "Past" -> SlateMuted
                            p.phase == "Present" -> GoldAccent
                            else -> CyanAccent
                        }
                        val isSel = idx == selectedIdx
                        Surface(
                            color = if (isSel) chipColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(1.dp, if (isSel) chipColor else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectIdx(idx) }
                                .testTag("timeline_node_$idx")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("${if (p.isPeakWindow) "★ " else ""}${p.shortLabel}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (isSel) chipColor else MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false)
                                Text("${p.score} • ${p.phase}", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            if (activePoint != null) {
                val pColor = when {
                    activePoint.isPeakWindow -> GoldAccent
                    activePoint.phase == "Past" -> SlateMuted
                    activePoint.phase == "Present" -> GoldAccent
                    else -> CyanAccent
                }
                val compareAtIdx = analysis.comparePoints.getOrNull(selectedIdx)
                Surface(
                    color = pColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, pColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${if (activePoint.isPeakWindow) "★ PEAK • " else ""}${activePoint.phase.uppercase(Locale.US)}: ${activePoint.fullLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = pColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${activePoint.score}/100${if (compareAtIdx != null) " vs $compareAtIdx" else ""}",
                                style = MaterialTheme.typography.labelLarge,
                                color = pColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text("${activePoint.dateRange} • ${activePoint.ageRange} • ${activePoint.clockAgreementCount}/3 Clocks Agree", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Text("Yogini: ${activePoint.yoginiCrossCheck} • ${activePoint.lalKitabAgeNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (activePoint.transitNote.isNotBlank()) {
                            Text("Live Gochar: ${activePoint.transitNote}", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                        }
                        Text(activePoint.driverReason, style = MaterialTheme.typography.bodySmall)
                        if (activePoint.remedyHint.isNotBlank()) {
                            Text("Gentle Practice: ${activePoint.remedyHint}", style = MaterialTheme.typography.labelSmall, color = EmeraldAccent)
                        }

                        // 9-Slice Pratyantardasha Sub-Timeline Ribbon!
                        if (activePoint.subPeriods.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Text("Pratyantardasha Drill-Down (9 Exact Sub-Windows)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GoldAccent)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                activePoint.subPeriods.forEachIndexed { sIdx, sp ->
                                    val sColor = if (sp.isActiveNow) GoldAccent else if (sp.score >= 70) EmeraldAccent else if (sp.score >= 55) CyanAccent else SlateMuted
                                    Surface(
                                        color = if (sp.isActiveNow || selectedSubIdx == sIdx) sColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .border(if (sp.isActiveNow) 1.5.dp else 1.dp, sColor.copy(alpha = if (sp.isActiveNow) 1f else 0.45f), RoundedCornerShape(8.dp))
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedSubIdx = sIdx }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        ) {
                                            Text("${if (sp.isActiveNow) "● " else ""}${sp.shortLabel}", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = sColor, maxLines = 1, softWrap = false)
                                            Text("${sp.score}", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                            val pickedSub = selectedSubIdx?.let { activePoint.subPeriods.getOrNull(it) }
                                ?: activePoint.subPeriods.firstOrNull { it.isActiveNow }
                            pickedSub?.let { sp ->
                                Text(
                                    "${if (sp.isActiveNow) "Active Now — " else ""}${sp.lord} Sub-Window: ${sp.dateRange} • Score ${sp.score}/100",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sp.isActiveNow) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HouseMindGraphCard(
    analysis: HouseTraitTimelineEngine.HouseTraitAnalysis,
    activeNode: HouseTraitTimelineEngine.MindGraphNode,
    onSelectNode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth().testTag("house_mind_graph_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Interactive Mind Graph", style = MaterialTheme.typography.titleMedium)
            Text("Tap any connected bubble to see how it influences House ${analysis.house} in ${analysis.chartCode}.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            val sats = analysis.mindGraphSatellites
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                val density = LocalDensity.current
                val wPx = with(density) { maxWidth.toPx() }
                val hPx = with(density) { maxHeight.toPx() }
                val cx = wPx / 2f
                val cy = hPx / 2f
                val rx = wPx * 0.36f
                val ry = hPx * 0.35f

                Canvas(modifier = Modifier.fillMaxSize()) {
                    sats.forEachIndexed { idx, node ->
                        val angle = (-PI / 2.0) + (2.0 * PI * idx / sats.size.coerceAtLeast(1))
                        val tx = cx + (rx * cos(angle)).toFloat()
                        val ty = cy + (ry * sin(angle)).toFloat()
                        val col = colorForNodeKind(node.kind)
                        val isSel = node.id == activeNode.id
                        val dashed = node.kind == GraphNodeKind.PARASHARI_ASPECT || node.kind == GraphNodeKind.JAIMINI_ASPECT
                        drawLine(
                            color = col.copy(alpha = if (isSel) 0.95f else 0.45f),
                            start = Offset(cx, cy),
                            end = Offset(tx, ty),
                            strokeWidth = if (isSel) 5f else 2.5f,
                            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f) else null
                        )
                    }
                }

                // Opaque center node so edges never show behind label text
                val centerSel = activeNode.id == analysis.mindGraphCenter.id
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset((cx - with(density) { 56.dp.toPx() }).roundToInt(), (cy - with(density) { 30.dp.toPx() }).roundToInt()) }
                        .size(width = 112.dp, height = 60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .background(GoldAccent.copy(alpha = if (centerSel) 0.24f else 0.14f))
                        .border(if (centerSel) 2.dp else 1.dp, GoldAccent, RoundedCornerShape(16.dp))
                        .clickable { onSelectNode(analysis.mindGraphCenter.id) }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(4.dp)) {
                        Text(analysis.mindGraphCenter.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = GoldAccent, maxLines = 1)
                        Text("${analysis.overallScore}/100 • ${analysis.chartCode}", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, maxLines = 1)
                    }
                }

                sats.forEachIndexed { idx, node ->
                    val angle = (-PI / 2.0) + (2.0 * PI * idx / sats.size.coerceAtLeast(1))
                    val tx = cx + (rx * cos(angle)).toFloat()
                    val ty = cy + (ry * sin(angle)).toFloat()
                    val col = colorForNodeKind(node.kind)
                    val isSel = node.id == activeNode.id
                    val nodeW = 86.dp
                    val nodeH = 44.dp
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (tx - with(density) { nodeW.toPx() } / 2f).roundToInt(),
                                    (ty - with(density) { nodeH.toPx() } / 2f).roundToInt()
                                )
                            }
                            .size(width = nodeW, height = nodeH)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
                            .border(if (isSel) 2.dp else 1.dp, col.copy(alpha = if (isSel) 1f else 0.65f), RoundedCornerShape(12.dp))
                            .clickable { onSelectNode(node.id) }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(node.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = col, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                            Text(node.subLabel, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LegendDot("Rules", GoldAccent)
                LegendDot("Occupies", EmeraldAccent)
                LegendDot("Parashari", CyanAccent)
                LegendDot("Jaimini", LavenderAccent)
                LegendDot("Exception", CoralAccent)
                LegendDot("Now", Color(0xFF81D4FA))
            }

            val nCol = colorForNodeKind(activeNode.kind)
            Surface(
                color = nCol.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, nCol.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${activeNode.relationToCenter} • ${activeNode.label}", style = MaterialTheme.typography.labelLarge, color = nCol, fontWeight = FontWeight.Bold)
                    Text(activeNode.explanation, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
