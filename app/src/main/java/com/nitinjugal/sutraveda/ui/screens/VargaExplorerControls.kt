package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nitinjugal.sutraveda.engine.VargaReferenceData
import com.nitinjugal.sutraveda.engine.VargaReferenceData.ChartStyle
import com.nitinjugal.sutraveda.engine.VargaReferenceData.PlanetFilter
import com.nitinjugal.sutraveda.engine.VargaReferenceData.PlanetSort
import com.nitinjugal.sutraveda.engine.VedicExtendedEngine
import com.nitinjugal.sutraveda.model.DivisionalChartDetail
import kotlin.math.roundToInt

/**
 * Interactive D1–D60 Explorer bar allowing step-by-step or slider navigation across
 * all 60 divisional charts (16 classical Shodashvarga + D5/D6/D8/D11 + harmonic divisions).
 */
@Composable
fun D1To60ExplorerBar(
    currentDivisor: Int,
    onSelectDivisor: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isClassical = VedicExtendedEngine.isClassicalShodashvarga(currentDivisor)
    val arcSpan = VargaReferenceData.vargaArcSpan(currentDivisor)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "D$currentDivisor Explorer",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        color = if (isClassical) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (isClassical) "Shodashvarga" else "Harmonic",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isClassical) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "Slice: $arcSpan",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onSelectDivisor((currentDivisor - 1).coerceAtLeast(1)) },
                    enabled = currentDivisor > 1,
                    modifier = Modifier.testTag("varga_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous divisional chart",
                        modifier = Modifier.size(22.dp)
                    )
                }

                Slider(
                    value = currentDivisor.toFloat(),
                    onValueChange = { onSelectDivisor(it.roundToInt().coerceIn(1, 60)) },
                    valueRange = 1f..60f,
                    steps = 58,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("varga_d1_d60_slider")
                )

                IconButton(
                    onClick = { onSelectDivisor((currentDivisor + 1).coerceAtMost(60)) },
                    enabled = currentDivisor < 60,
                    modifier = Modifier.testTag("varga_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next divisional chart",
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Filter & sort controls for the divisional chart planet placements list.
 */
@Composable
fun PlanetPlacementFilterBar(
    selectedFilter: PlanetFilter,
    onFilterSelected: (PlanetFilter) -> Unit,
    selectedSort: PlanetSort,
    onSortSelected: (PlanetSort) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlanetFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterSelected(filter) },
                    label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.testTag("planet_filter_${filter.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sort:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PlanetSort.entries.forEach { sort ->
                FilterChip(
                    selected = selectedSort == sort,
                    onClick = { onSortSelected(sort) },
                    label = { Text(sort.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("planet_sort_${sort.name.lowercase()}")
                )
            }
        }
    }
}

/**
 * Full-screen expanded interactive D1–D60 chart dialog for comfortable exploration
 * of houses, Parashari aspect rays, and planet placements on phones and tablets.
 */
@Composable
fun VargaFullScreenDialog(
    chart: DivisionalChartDetail,
    planetDetails: List<VargaReferenceData.PlanetVargaDetail>,
    selectedHouse: Int,
    aspectedHouses: Set<Int>,
    houseSummary: String,
    houseTitle: String,
    chartStyle: ChartStyle,
    useSymbols: Boolean,
    showAspectLines: Boolean,
    onSelectDivisor: (Int) -> Unit,
    onStyleChange: (ChartStyle) -> Unit,
    onToggleSymbols: () -> Unit,
    onToggleAspectLines: () -> Unit,
    onHouseSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${chart.code} • ${VargaReferenceData.sanskritVargaName(chart.code)}",
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Lagna: ${chart.lagnaSignName} • 1/${chart.divisor} Rashi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_fullscreen_varga")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close full-screen chart"
                            )
                        }
                    }

                    D1To60ExplorerBar(
                        currentDivisor = chart.divisor,
                        onSelectDivisor = onSelectDivisor
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(ChartStyle.NORTH, ChartStyle.SOUTH).forEach { style ->
                            FilterChip(
                                selected = chartStyle == style,
                                onClick = { onStyleChange(style) },
                                label = { Text(style.label) }
                            )
                        }
                        FilterChip(
                            selected = useSymbols,
                            onClick = onToggleSymbols,
                            label = { Text(if (useSymbols) "☉ Glyphs" else "Su Text") }
                        )
                        FilterChip(
                            selected = showAspectLines,
                            onClick = onToggleAspectLines,
                            label = { Text("Drishti Rays") }
                        )
                    }

                    if (chartStyle == ChartStyle.SOUTH) {
                        InteractiveSouthIndianChart(
                            chart = chart,
                            planetDetails = planetDetails,
                            selectedHouse = selectedHouse,
                            aspectedHouses = aspectedHouses,
                            useSymbols = useSymbols,
                            onHouseSelected = onHouseSelected,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        InteractiveNorthIndianChart(
                            chart = chart,
                            planetDetails = planetDetails,
                            selectedHouse = selectedHouse,
                            aspectedHouses = aspectedHouses,
                            useSymbols = useSymbols,
                            showAspectLines = showAspectLines,
                            onHouseSelected = onHouseSelected,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "House $selectedHouse • $houseTitle",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = houseSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
