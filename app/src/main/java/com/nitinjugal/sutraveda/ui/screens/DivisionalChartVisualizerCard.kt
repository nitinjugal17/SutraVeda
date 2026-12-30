package com.nitinjugal.sutraveda.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.nitinjugal.sutraveda.engine.VargaReferenceData
import com.nitinjugal.sutraveda.engine.VargaReferenceData.ChartStyle
import com.nitinjugal.sutraveda.engine.VargaReferenceData.PlanetFilter
import com.nitinjugal.sutraveda.engine.VargaReferenceData.PlanetSort
import com.nitinjugal.sutraveda.engine.VargaReferenceData.VargaFilter
import com.nitinjugal.sutraveda.engine.VedicExtendedEngine
import com.nitinjugal.sutraveda.model.DivisionalChartDetail
import com.nitinjugal.sutraveda.model.JyotishReport

/**
 * Comprehensive Multi-Divisional Chart Visualizer (D1 through D60) with:
 * - North Indian diamond, South Indian square, and side-by-side comparison modes
 * - Interactive tap-to-inspect houses (with Parashari Graha Drishti aspect highlights)
 * - Complete house breakdown (sign, lord placement, residents, incoming/outgoing aspects, reading)
 * - Per-chart planet placement table + Cross-Varga (D1–D60) Planet Deep-Dive bottom sheet
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DivisionalChartVisualizerCard(
    report: JyotishReport,
    selectedChartCode: String,
    onSelectChartCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var chartStyle by remember { mutableStateOf(ChartStyle.NORTH) }
    var vargaFilter by remember { mutableStateOf(VargaFilter.ALL) }
    var compareCode by remember { mutableStateOf("D1") }
    var useSymbols by remember { mutableStateOf(false) }
    var showAspectLines by remember { mutableStateOf(true) }
    var showFullScreen by remember { mutableStateOf(false) }
    var planetFilter by remember { mutableStateOf(PlanetFilter.ALL) }
    var planetSort by remember { mutableStateOf(PlanetSort.HOUSE) }
    var selectedHouse by remember { mutableIntStateOf(1) }
    var inspectPlanetName by remember { mutableStateOf<String?>(null) }
    var copiedFeedback by remember { mutableStateOf(false) }

    val classicalByCode = remember(report.allDivisionalCharts) {
        report.allDivisionalCharts.associateBy { it.code }
    }

    val chipCodes = remember(report.allDivisionalCharts, vargaFilter) {
        val filterCodes = vargaFilter.codes
        when {
            vargaFilter.includeAll60 -> (1..60).map { "D$it" }
            filterCodes != null -> report.allDivisionalCharts.filter { it.code in filterCodes }.map { it.code }
            else -> report.allDivisionalCharts.map { it.code }
        }
    }

    val activeChart = remember(report, selectedChartCode) {
        VargaReferenceData.resolveChart(selectedChartCode, report)
    }

    val compareChart = remember(report, compareCode, activeChart.code) {
        val target = if (compareCode == activeChart.code) {
            if (activeChart.code == "D1") "D9" else "D1"
        } else compareCode
        VargaReferenceData.resolveChart(target, report)
    }

    val planetDetails = remember(activeChart, report) {
        VargaReferenceData.buildPlanetDetails(activeChart, report)
    }
    val visiblePlanetDetails = remember(planetDetails, planetFilter, planetSort) {
        VargaReferenceData.filterAndSortPlanets(planetDetails, planetFilter, planetSort)
    }
    val compareDetails = remember(compareChart, report) {
        VargaReferenceData.buildPlanetDetails(compareChart, report)
    }
    val vargottamaCount = remember(activeChart, report) {
        VargaReferenceData.countVargottama(activeChart, report)
    }
    val allHouseBreakdowns = remember(activeChart, report) {
        VargaReferenceData.buildAllHouseBreakdowns(activeChart, report)
    }
    val houseInspection = remember(allHouseBreakdowns, selectedHouse) {
        allHouseBreakdowns[(selectedHouse - 1).coerceIn(0, 11)].inspection
    }
    val aspectedFromSelected = remember(houseInspection) {
        houseInspection.outgoingAspects.map { it.toHouse }.toSet()
    }
    val compareAspected = remember(compareChart, selectedHouse, report) {
        VargaReferenceData.inspectHouse(compareChart, selectedHouse, report)
            .outgoingAspects.map { it.toHouse }.toSet()
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = activeChart.code,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = VargaReferenceData.sanskritVargaName(activeChart.code),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = activeChart.title.substringAfter("• ", activeChart.title),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Lagna: ${activeChart.lagnaSignName} • 1/${activeChart.divisor} Rashi • Ayanamsa ${String.format(java.util.Locale.US, "%.2f", report.ayanamsaDeg)}°" +
                            if (vargottamaCount > 0) " • $vargottamaCount Vargottama" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showFullScreen = true },
                        modifier = Modifier.testTag("expand_varga_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInFull,
                            contentDescription = "Open full-screen ${activeChart.code} chart",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val summary = buildChartClipboardSummary(activeChart, planetDetails, houseInspection)
                            cm.setPrimaryClip(ClipData.newPlainText("${activeChart.code} Chart", summary))
                            copiedFeedback = true
                        },
                        modifier = Modifier.testTag("copy_varga_summary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy ${activeChart.code} chart summary",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (copiedFeedback) {
                Text(
                    text = "Copied ${activeChart.code} placements & House $selectedHouse details.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // Style Switcher + Symbol Mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartStyle.entries.forEach { style ->
                    FilterChip(
                        selected = chartStyle == style,
                        onClick = { chartStyle = style },
                        label = { Text(style.label) },
                        leadingIcon = if (style == ChartStyle.COMPARE) {
                            { Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.testTag("chart_style_${style.name.lowercase()}")
                    )
                }
                FilterChip(
                    selected = useSymbols,
                    onClick = { useSymbols = !useSymbols },
                    label = { Text(if (useSymbols) "☉ Glyphs" else "Su Text") },
                    modifier = Modifier.testTag("chart_symbol_toggle")
                )
                FilterChip(
                    selected = showAspectLines,
                    onClick = { showAspectLines = !showAspectLines },
                    label = { Text("Drishti Rays") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier.testTag("chart_aspect_rays_toggle")
                )
            }

            // Category Filter & D1–D60 Selector Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VargaFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = vargaFilter == filter,
                        onClick = { vargaFilter = filter },
                        label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("varga_filter_${filter.name.lowercase()}")
                    )
                }
            }

            // Interactive D1–D60 Slider & Stepper Explorer (reaches all 60 charts)
            D1To60ExplorerBar(
                currentDivisor = activeChart.divisor,
                onSelectDivisor = { div ->
                    onSelectChartCode("D$div")
                    copiedFeedback = false
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chipCodes.forEach { code ->
                    val isSelected = activeChart.code == code
                    val classicalChart = classicalByCode[code]
                    val vCount = if (classicalChart != null) VargaReferenceData.countVargottama(classicalChart, report) else 0
                    val isClassical = VedicExtendedEngine.isClassicalShodashvarga(VargaReferenceData.parseDivisor(code))
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onSelectChartCode(code)
                            copiedFeedback = false
                        },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(code)
                                if (vCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary)
                                    )
                                } else if (vargaFilter.includeAll60 && isClassical) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                                    )
                                }
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("chart_toggle_${code.lowercase()}")
                    )
                }
            }

            // Main Interactive Chart Area
            AnimatedContent(
                targetState = chartStyle,
                label = "chart_style_transition"
            ) { style ->
                when (style) {
                    ChartStyle.NORTH -> InteractiveNorthIndianChart(
                        chart = activeChart,
                        planetDetails = planetDetails,
                        selectedHouse = selectedHouse,
                        aspectedHouses = aspectedFromSelected,
                        useSymbols = useSymbols,
                        showAspectLines = showAspectLines,
                        onHouseSelected = { selectedHouse = it },
                        modifier = Modifier.fillMaxWidth()
                    )

                    ChartStyle.SOUTH -> InteractiveSouthIndianChart(
                        chart = activeChart,
                        planetDetails = planetDetails,
                        selectedHouse = selectedHouse,
                        aspectedHouses = aspectedFromSelected,
                        useSymbols = useSymbols,
                        onHouseSelected = { selectedHouse = it },
                        modifier = Modifier.fillMaxWidth()
                    )

                    ChartStyle.COMPARE -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Compare with:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            listOf("D1", "D2", "D4", "D7", "D9", "D10", "D12", "D24", "D60").forEach { c ->
                                FilterChip(
                                    selected = compareChart.code == c,
                                    onClick = { compareCode = c },
                                    label = { Text(c, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("compare_pick_${c.lowercase()}")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${compareChart.code} (${compareChart.lagnaSignName})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.height(4.dp))
                                InteractiveNorthIndianChart(
                                    chart = compareChart,
                                    planetDetails = compareDetails,
                                    selectedHouse = selectedHouse,
                                    aspectedHouses = compareAspected,
                                    useSymbols = useSymbols,
                                    compact = true,
                                    onHouseSelected = { selectedHouse = it },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${activeChart.code} (${activeChart.lagnaSignName})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))
                                InteractiveNorthIndianChart(
                                    chart = activeChart,
                                    planetDetails = planetDetails,
                                    selectedHouse = selectedHouse,
                                    aspectedHouses = aspectedFromSelected,
                                    useSymbols = useSymbols,
                                    compact = true,
                                    onHouseSelected = { selectedHouse = it },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // Visual Legend
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendPill("Selected", MaterialTheme.colorScheme.primary)
                LegendPill("Drishti (Aspect)", MaterialTheme.colorScheme.secondary)
                Text("↑ Exalt  ↓ Debil  * Retro  ᶜ Combust  ᵛ Vargottama", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // Accessible House Selector Chips (H1–H12)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..12).forEach { h ->
                    val count = planetDetails.count { it.placement.house == h }
                    FilterChip(
                        selected = selectedHouse == h,
                        onClick = { selectedHouse = h },
                        label = {
                            Text(if (count > 0) "H$h ($count)" else "H$h")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("house_chip_$h")
                    )
                }
            }

            // Interactive House Detail Cards (Selected | All 12 | Occupied | Aspected | Kendra/Trikona)
            InteractiveHouseDetailDeck(
                chart = activeChart,
                allBreakdowns = allHouseBreakdowns,
                selectedHouse = selectedHouse,
                onJumpToHouse = { selectedHouse = it },
                onInspectPlanet = { inspectPlanetName = it }
            )

            // Divisional Chart Prediction Summary
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${activeChart.code} Automated Interpretation",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = activeChart.prediction,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Active Divisional Chart Planet Placements Table
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${activeChart.code} Planet Placements (Tap for cross-varga profile)",
                    style = MaterialTheme.typography.titleMedium
                )
                PlanetPlacementFilterBar(
                    selectedFilter = planetFilter,
                    onFilterSelected = { planetFilter = it },
                    selectedSort = planetSort,
                    onSortSelected = { planetSort = it }
                )
                if (visiblePlanetDetails.isEmpty()) {
                    Text(
                        text = "No planets match \"${planetFilter.label}\" in ${activeChart.code}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                visiblePlanetDetails.forEach { detail ->
                    val isInSelectedHouse = detail.placement.house == selectedHouse
                    Surface(
                        color = if (isInSelectedHouse) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedHouse = detail.placement.house
                                inspectPlanetName = detail.placement.planet
                            }
                            .testTag("varga_planet_row_${detail.placement.planet.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = detail.placement.symbol,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(26.dp)
                            )
                            Column(modifier = Modifier.weight(1.3f)) {
                                FlowRow(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "${detail.placement.planet}${if (detail.placement.isRetrograde) " (R)" else ""}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    if (detail.isVargottama) {
                                        MiniTagBadge("Vargottama", MaterialTheme.colorScheme.secondary)
                                    }
                                    if (detail.isCombust) {
                                        MiniTagBadge("Combust", MaterialTheme.colorScheme.tertiary)
                                    }
                                }
                                val sunGap = detail.sunDistanceDeg?.let { " • Sun Δ${String.format(java.util.Locale.US, "%.1f", it)}°" }.orEmpty()
                                Text(
                                    text = if (activeChart.code == "D1") {
                                        "${detail.natal?.nakshatra.orEmpty()} P${detail.natal?.pada ?: 1} • ${detail.dignity}${if (detail.isCombust) sunGap else ""}"
                                    } else {
                                        "D1 ${detail.d1SignName.take(3)} → ${activeChart.code} ${detail.placement.signName.take(3)} • ${detail.dignity}${if (detail.isCombust) sunGap else ""}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${detail.placement.signName} H${detail.placement.house}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (detail.dignity == "Exalted") MaterialTheme.colorScheme.secondary
                                    else if (detail.dignity == "Debilitated") MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = detail.vargaDegreeFormatted,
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

    // Full-screen expanded D1–D60 visualizer dialog
    if (showFullScreen) {
        VargaFullScreenDialog(
            chart = activeChart,
            planetDetails = planetDetails,
            selectedHouse = selectedHouse,
            aspectedHouses = aspectedFromSelected,
            houseSummary = houseInspection.summary,
            houseTitle = houseInspection.houseMeta.title,
            chartStyle = chartStyle,
            useSymbols = useSymbols,
            showAspectLines = showAspectLines,
            onSelectDivisor = { div ->
                onSelectChartCode("D$div")
                copiedFeedback = false
            },
            onStyleChange = { chartStyle = it },
            onToggleSymbols = { useSymbols = !useSymbols },
            onToggleAspectLines = { showAspectLines = !showAspectLines },
            onHouseSelected = { selectedHouse = it },
            onDismiss = { showFullScreen = false }
        )
    }

    // Planet Cross-Varga Deep-Dive Bottom Sheet
    inspectPlanetName?.let { pName ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectPlanetName = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            PlanetCrossVargaSheetContent(
                planetName = pName,
                report = report,
                activeChartCode = activeChart.code,
                onJumpToChart = { code, house ->
                    onSelectChartCode(code)
                    selectedHouse = house
                    inspectPlanetName = null
                }
            )
        }
    }
}

@Composable
private fun PlanetCrossVargaSheetContent(
    planetName: String,
    report: JyotishReport,
    activeChartCode: String,
    onJumpToChart: (String, Int) -> Unit
) {
    val natal = report.planets.firstOrNull { it.name == planetName }
    val kp = report.kpSubLords.firstOrNull { it.body == planetName }
    val rows = remember(planetName, report) {
        VargaReferenceData.planetAcrossAllVargas(planetName, report)
    }
    val vargottamaCharts = rows.filter { it.isVargottama }.map { it.chartCode }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = natal?.symbol ?: "✦",
                    fontSize = 30.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "$planetName (${natal?.sanskritName.orEmpty()})",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (natal != null) {
                        Text(
                            text = "${natal.signName} ${VargaReferenceData.formatDegMin(natal.degreeInSign)} • ${natal.nakshatra} P${natal.pada}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (natal != null) {
                MiniTagBadge(natal.dignity, MaterialTheme.colorScheme.secondary)
            }
        }

        if (natal != null) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Shadbala Strength: ${natal.shadbalaRupas} Rupas (${natal.strengthLabel})" +
                        if (natal.isRetrograde) " • Retrograde" else "",
                    style = MaterialTheme.typography.labelMedium
                )
                LinearProgressIndicator(
                    progress = { (natal.shadbalaRupas / 8.5).toFloat().coerceIn(0.1f, 1f) },
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }

        if (kp != null) {
            Text(
                text = "KP Lords — Sign: ${kp.signLord} • Star: ${kp.starLord} • Sub: ${kp.subLord}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (vargottamaCharts.isNotEmpty()) {
            Text(
                text = "Vargottama alignment in: ${vargottamaCharts.joinToString(", ")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Text(
            text = "Placements Across All 16 Vargas (Tap any row to open chart)",
            style = MaterialTheme.typography.titleSmall
        )

        rows.forEach { row ->
            val isActive = row.chartCode == activeChartCode
            Surface(
                color = if (isActive) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onJumpToChart(row.chartCode, row.house) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = row.chartCode,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(34.dp)
                        )
                        Text(row.vargaTitle, style = MaterialTheme.typography.bodySmall)
                        if (row.isVargottama) {
                            MiniTagBadge("V", MaterialTheme.colorScheme.secondary)
                        }
                    }
                    Text(
                        text = "${row.signName} • H${row.house} (${row.dignity})",
                        style = MaterialTheme.typography.labelSmall,
                        color = when (row.dignity) {
                            "Exalted" -> MaterialTheme.colorScheme.secondary
                            "Debilitated" -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

/**
 * Interactive D1–D60 Divisional Matrix where tapping any column header or cell
 * switches the chart visualizer straight to that D-chart, and highlights Vargottama signs.
 */
@Composable
fun InteractiveDivisionalMatrixCard(
    report: JyotishReport,
    selectedChartCode: String,
    onSelectChartCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (report.divisionalMatrix.isEmpty()) return
    val d1ByPlanet = remember(report.planets) {
        report.planets.associate { it.name to it.signName.take(3) }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("D1–D60 Divisional Matrix (Interactive)", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Tap any column or cell to load that chart above. Highlighted cells match D1 (Vargottama).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val scroll = rememberScrollState()
            Column(
                modifier = Modifier.horizontalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val keys = report.divisionalMatrix.first().vargas.keys.toList()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Graha",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(62.dp)
                    )
                    keys.forEach { k ->
                        Surface(
                            color = if (k == selectedChartCode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .width(42.dp)
                                .clickable { onSelectChartCode(k) }
                        ) {
                            Text(
                                text = k,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (k == selectedChartCode) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                report.divisionalMatrix.forEach { row ->
                    val d1Short = d1ByPlanet[row.planet]
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.planet,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.width(62.dp)
                        )
                        keys.forEach { k ->
                            val signShort = row.vargas[k].orEmpty()
                            val isVargottama = k != "D1" && signShort == d1Short
                            val isColSelected = k == selectedChartCode
                            Surface(
                                color = when {
                                    isVargottama -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                    isColSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else -> Color.Transparent
                                },
                                shape = RoundedCornerShape(5.dp),
                                modifier = Modifier
                                    .width(42.dp)
                                    .clickable { onSelectChartCode(k) }
                            ) {
                                Text(
                                    text = signShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isVargottama || isColSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isVargottama) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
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
private fun LegendPill(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color.copy(alpha = 0.35f))
                .border(1.dp, color, RoundedCornerShape(3.dp))
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MiniTagBadge(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun buildChartClipboardSummary(
    chart: DivisionalChartDetail,
    details: List<VargaReferenceData.PlanetVargaDetail>,
    house: VargaReferenceData.HouseInspection
): String = buildString {
    appendLine("${chart.code} ${VargaReferenceData.sanskritVargaName(chart.code)} — Lagna: ${chart.lagnaSignName}")
    details.forEach { d ->
        appendLine("• ${d.placement.planet}: ${d.placement.signName} ${d.vargaDegreeFormatted} (H${d.placement.house}) [${d.dignity}${if (d.isVargottama) ", Vargottama" else ""}]")
    }
    appendLine()
    appendLine("House ${house.houseNumber} (${house.houseMeta.sanskrit}): ${house.summary}")
}
