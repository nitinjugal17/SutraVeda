package com.nitinjugal.sutraveda.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.engine.AshtakavargaEngine
import com.nitinjugal.sutraveda.model.AshtakavargaReport
import com.nitinjugal.sutraveda.model.BhinnashtakavargaRow
import com.nitinjugal.sutraveda.model.JyotishReport

@Composable
fun AshtakavargaDetailScreen(
    report: JyotishReport,
    initialHouse: Int = 1,
    onDismiss: () -> Unit
) {
    val av = remember(report) {
        report.ashtakavargaReport ?: AshtakavargaEngine.compute(report.planets, report.lagnaSignIndex)
    }

    var selectedHouse by rememberSaveable { mutableIntStateOf(initialHouse.coerceIn(1, 12)) }
    var selectedPlanetIndex by rememberSaveable { mutableIntStateOf(0) }
    var showTrikonaReduced by rememberSaveable { mutableStateOf(false) }
    var showBySign by rememberSaveable { mutableStateOf(false) }

    val savDisplay = remember(av, showTrikonaReduced, showBySign) {
        when {
            showTrikonaReduced -> av.savTrikonaReduced
            showBySign -> av.savSignBindus
            else -> av.savHouseBindus
        }
    }
    val selectedHouseRawSav = av.savHouseBindus[(selectedHouse - 1).coerceIn(0, 11)]
    val selectedPlanetRow = av.bavRows.getOrElse(selectedPlanetIndex) { av.bavRows.first() }
    val selectedSignIndex = (report.lagnaSignIndex + selectedHouse - 1) % 12

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background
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
                        .widthIn(max = 860.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ashtakavarga Breakdown",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${report.lagnaSignName} Lagna • Parashari BAV & SAV (${av.grandTotal} Bindus)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_ashtakavarga_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_close_ashtakavarga),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Top Summary Metrics Row
                        item {
                            val peakRaw = av.savHouseBindus[av.strongestHouse - 1]
                            val lowRaw = av.savHouseBindus[av.weakestHouse - 1]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatPillCard(
                                    label = "SAV Total",
                                    value = "${if (showTrikonaReduced) av.savTrikonaReduced.sum() else av.grandTotal}",
                                    sub = if (showTrikonaReduced) "After Trikona" else "Exact BPHS",
                                    modifier = Modifier.weight(1f)
                                )
                                StatPillCard(
                                    label = "Peak House",
                                    value = "H${av.strongestHouse}",
                                    sub = "$peakRaw bindus • ${AshtakavargaEngine.SIGN_ABBR[(report.lagnaSignIndex + av.strongestHouse - 1) % 12]}",
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedHouse = av.strongestHouse }
                                )
                                StatPillCard(
                                    label = "Sensitive",
                                    value = "H${av.weakestHouse}",
                                    sub = "$lowRaw bindus • ${AshtakavargaEngine.SIGN_ABBR[(report.lagnaSignIndex + av.weakestHouse - 1) % 12]}",
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedHouse = av.weakestHouse }
                                )
                            }
                        }

                        // Mode & Axis Filter Chips
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = !showTrikonaReduced,
                                    onClick = { showTrikonaReduced = false },
                                    label = { Text("Raw Bindus") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("ashtakavarga_mode_raw")
                                )
                                FilterChip(
                                    selected = showTrikonaReduced,
                                    onClick = {
                                        showTrikonaReduced = true
                                        showBySign = false
                                    },
                                    label = { Text("Trikona Shodhana") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.testTag("ashtakavarga_mode_trikona")
                                )
                                FilterChip(
                                    selected = showBySign,
                                    enabled = !showTrikonaReduced,
                                    onClick = { showBySign = !showBySign },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(if (showBySign) "Axis: Sign" else "Axis: House") },
                                    modifier = Modifier.testTag("ashtakavarga_axis_toggle")
                                )
                            }
                        }

                        // Interactive SAV Bar Chart
                        item {
                            InteractiveSavBarCard(
                                values = savDisplay,
                                lagnaSignIndex = report.lagnaSignIndex,
                                showBySign = showBySign,
                                showTrikonaReduced = showTrikonaReduced,
                                selectedColumnIndex = if (showBySign) selectedSignIndex else selectedHouse - 1,
                                onSelectColumn = { colIdx ->
                                    selectedHouse = if (showBySign) {
                                        ((colIdx - report.lagnaSignIndex + 12) % 12) + 1
                                    } else {
                                        colIdx + 1
                                    }
                                }
                            )
                        }

                        // Full Scrollable BAV & SAV Point Breakdown Table
                        item {
                            AshtakavargaMatrixTableCard(
                                av = av,
                                lagnaSignIndex = report.lagnaSignIndex,
                                showTrikonaReduced = showTrikonaReduced,
                                showBySign = showBySign,
                                selectedHouse = selectedHouse,
                                selectedPlanetIndex = selectedPlanetIndex,
                                onSelectCell = { pIdx, house ->
                                    selectedPlanetIndex = pIdx
                                    selectedHouse = house
                                },
                                onSelectHouse = { house ->
                                    selectedHouse = house
                                }
                            )
                        }

                        // Interactive Selected House Bindu Total Inspector
                        item {
                            SelectedHouseInspectorCard(
                                report = report,
                                av = av,
                                selectedHouse = selectedHouse,
                                rawSavTotal = selectedHouseRawSav,
                                selectedPlanetIndex = selectedPlanetIndex,
                                onSelectPlanet = { selectedPlanetIndex = it }
                            )
                        }

                        // Prastarashtakavarga 8-Contributor Proof Card for Selected (Planet, House)
                        item {
                            PrastaraContributorCard(
                                row = selectedPlanetRow,
                                selectedHouse = selectedHouse,
                                lagnaSignIndex = report.lagnaSignIndex,
                                bavRows = av.bavRows,
                                selectedPlanetIndex = selectedPlanetIndex,
                                onSelectPlanet = { selectedPlanetIndex = it }
                            )
                        }

                        item { Spacer(Modifier.height(12.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveSavBarCard(
    values: List<Int>,
    lagnaSignIndex: Int,
    showBySign: Boolean,
    showTrikonaReduced: Boolean,
    selectedColumnIndex: Int,
    onSelectColumn: (Int) -> Unit
) {
    val maxVal = (values.maxOrNull() ?: 36).coerceAtLeast(if (showTrikonaReduced) 14 else 36)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showTrikonaReduced) "Trikona Shodhana SAV Totals" else "Interactive Sarvashtakavarga Totals",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (showTrikonaReduced) "Tap bar" else "Avg: 28",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                values.forEachIndexed { idx, value ->
                    val isSelected = idx == selectedColumnIndex
                    val barFrac = (value.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                    val barColor = when {
                        isSelected -> MaterialTheme.colorScheme.secondary
                        !showTrikonaReduced && value >= 30 -> MaterialTheme.colorScheme.primary
                        !showTrikonaReduced && value >= 28 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                        !showTrikonaReduced && value < 25 -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.78f)
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    }
                    val colLabel = if (showBySign) {
                        AshtakavargaEngine.SIGN_ABBR[idx].take(2)
                    } else {
                        "${idx + 1}"
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                else Color.Transparent
                            )
                            .clickable { onSelectColumn(idx) }
                            .padding(vertical = 4.dp)
                            .testTag("sav_bar_${idx + 1}")
                    ) {
                        Text(
                            text = "$value",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .height((82f * barFrac).dp)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(barColor)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = colLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = if (showBySign) {
                    "Showing natural signs (Ari–Pis). Lagna is ${AshtakavargaEngine.SIGN_FULL[lagnaSignIndex]}. Tap any bar to inspect."
                } else {
                    "Tap any house bar (1–12) to highlight its column and inspect all 7 planetary bindu sources."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AshtakavargaMatrixTableCard(
    av: AshtakavargaReport,
    lagnaSignIndex: Int,
    showTrikonaReduced: Boolean,
    showBySign: Boolean,
    selectedHouse: Int,
    selectedPlanetIndex: Int,
    onSelectCell: (planetIdx: Int, house: Int) -> Unit,
    onSelectHouse: (house: Int) -> Unit
) {
    val labelColWidth = 74.dp
    val cellWidth = 48.dp
    val totalColWidth = 52.dp
    val rowHeight = 48.dp
    val scrollState = rememberScrollState()

    val savValues = when {
        showTrikonaReduced -> av.savTrikonaReduced
        showBySign -> av.savSignBindus
        else -> av.savHouseBindus
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BAV & SAV Point Matrix",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Swipe ↔ • Tap cell",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                // Sticky Left Planet Labels Column
                Column(modifier = Modifier.width(labelColWidth)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "Planet",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    av.bavRows.forEachIndexed { pIdx, row ->
                        val isRowSelected = pIdx == selectedPlanetIndex
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(rowHeight)
                                .background(
                                    if (isRowSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else Color.Transparent
                                )
                                .clickable { onSelectCell(pIdx, selectedHouse) }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "${row.symbol} ${row.planet.take(3)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isRowSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isRowSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeight)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "SAV",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }

                // Horizontally Scrollable 12-House Grid + Total Column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scrollState)
                ) {
                    // Column Headers
                    Row(modifier = Modifier.height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                        for (col in 0 until 12) {
                            val houseNum = if (showBySign) ((col - lagnaSignIndex + 12) % 12) + 1 else col + 1
                            val signIdx = if (showBySign) col else (lagnaSignIndex + col) % 12
                            val isColSelected = houseNum == selectedHouse
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .width(cellWidth)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isColSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                        else Color.Transparent
                                    )
                                    .clickable { onSelectHouse(houseNum) }
                                    .testTag("av_header_h$houseNum")
                            ) {
                                Text(
                                    text = if (showBySign) AshtakavargaEngine.SIGN_ABBR[signIdx] else "H$houseNum",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isColSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isColSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (showBySign) "H$houseNum" else AshtakavargaEngine.SIGN_ABBR[signIdx],
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(totalColWidth)
                                .height(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Total",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // 7 Planet Bhinnashtakavarga Rows
                    av.bavRows.forEachIndexed { pIdx, row ->
                        val rowValues = when {
                            showTrikonaReduced -> row.trikonaReducedHouseBindus
                            showBySign -> row.signBindus
                            else -> row.houseBindus
                        }
                        val rowTotal = rowValues.sum()
                        Row(modifier = Modifier.height(rowHeight)) {
                            for (col in 0 until 12) {
                                val houseNum = if (showBySign) ((col - lagnaSignIndex + 12) % 12) + 1 else col + 1
                                val value = rowValues[col]
                                val isCellSelected = pIdx == selectedPlanetIndex && houseNum == selectedHouse
                                val isColSelected = houseNum == selectedHouse
                                val isRowSelected = pIdx == selectedPlanetIndex

                                val cellBg = when {
                                    isCellSelected -> MaterialTheme.colorScheme.secondaryContainer
                                    !showTrikonaReduced && value >= 6 -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                                    !showTrikonaReduced && value <= 2 -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                                    isColSelected -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
                                    isRowSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                    else -> Color.Transparent
                                }
                                val textColor = when {
                                    isCellSelected -> MaterialTheme.colorScheme.onSecondaryContainer
                                    !showTrikonaReduced && value >= 6 -> MaterialTheme.colorScheme.secondary
                                    !showTrikonaReduced && value <= 2 -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }

                                Box(
                                    modifier = Modifier
                                        .width(cellWidth)
                                        .height(rowHeight)
                                        .background(cellBg)
                                        .then(
                                            if (isCellSelected) {
                                                Modifier.border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(6.dp))
                                            } else Modifier
                                        )
                                        .clickable { onSelectCell(pIdx, houseNum) }
                                        .testTag("av_cell_${row.planet.lowercase()}_h$houseNum"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$value",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCellSelected || value >= 6) FontWeight.Bold else FontWeight.Normal,
                                        color = textColor
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(totalColWidth)
                                    .height(rowHeight)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$rowTotal",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))

                    // SAV Grand Totals Row
                    Row(modifier = Modifier.height(rowHeight)) {
                        for (col in 0 until 12) {
                            val houseNum = if (showBySign) ((col - lagnaSignIndex + 12) % 12) + 1 else col + 1
                            val total = savValues[col]
                            val isColSelected = houseNum == selectedHouse
                            val savTextColor = when {
                                isColSelected -> MaterialTheme.colorScheme.secondary
                                !showTrikonaReduced && total >= 30 -> MaterialTheme.colorScheme.primary
                                !showTrikonaReduced && total < 25 -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Box(
                                modifier = Modifier
                                    .width(cellWidth)
                                    .height(rowHeight)
                                    .background(
                                        if (isColSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .clickable { onSelectHouse(houseNum) }
                                    .testTag("av_sav_total_h$houseNum"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$total",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = savTextColor
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(totalColWidth)
                                .height(rowHeight)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${savValues.sum()}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LegendSwatch("Strong (6–8)", MaterialTheme.colorScheme.secondary)
                LegendSwatch("Balanced (3–5)", MaterialTheme.colorScheme.primary)
                LegendSwatch("Sensitive (0–2)", MaterialTheme.colorScheme.tertiary)
            }
        }
    }
}

@Composable
private fun LegendSwatch(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SelectedHouseInspectorCard(
    report: JyotishReport,
    av: AshtakavargaReport,
    selectedHouse: Int,
    rawSavTotal: Int,
    selectedPlanetIndex: Int,
    onSelectPlanet: (Int) -> Unit
) {
    val hIdx = (selectedHouse - 1).coerceIn(0, 11)
    val signName = AshtakavargaEngine.SIGN_FULL[(report.lagnaSignIndex + hIdx) % 12]
    val (themeTitle, _) = AshtakavargaEngine.houseThemePair(selectedHouse)
    val strength = AshtakavargaEngine.savStrengthLabel(rawSavTotal)
    val insight = AshtakavargaEngine.houseInsight(selectedHouse, rawSavTotal, report.lagnaSignIndex)
    val deltaFromAvg = rawSavTotal - 28
    val deltaStr = when {
        deltaFromAvg > 0 -> "+$deltaFromAvg vs 28 avg"
        deltaFromAvg < 0 -> "$deltaFromAvg vs 28 avg"
        else -> "Exact 28 avg"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "House $selectedHouse • $signName",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = themeTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Surface(
                    color = when {
                        rawSavTotal >= 30 -> MaterialTheme.colorScheme.secondaryContainer
                        rawSavTotal < 25 -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$rawSavTotal pts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strength,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = deltaStr,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (deltaFromAvg >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = "Trikona Shodhana: ${av.savTrikonaReduced[hIdx]}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { (rawSavTotal / 44f).coerceIn(0.08f, 1f) },
                color = when {
                    rawSavTotal >= 30 -> MaterialTheme.colorScheme.secondary
                    rawSavTotal < 25 -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                },
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Text(
                text = insight,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // 7-Planet BAV Breakdown for Selected House
            Text(
                text = "BAV Breakdown Inside House $selectedHouse (sum = $rawSavTotal)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            av.bavRows.forEachIndexed { idx, row ->
                val pts = row.houseBindus[hIdx]
                val isSelected = idx == selectedPlanetIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else Color.Transparent
                        )
                        .clickable { onSelectPlanet(idx) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${row.symbol} ${row.planet}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(86.dp)
                    )
                    LinearProgressIndicator(
                        progress = { (pts / 8f).coerceIn(0.04f, 1f) },
                        color = when {
                            pts >= 6 -> MaterialTheme.colorScheme.secondary
                            pts <= 2 -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        },
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "$pts / 8",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(42.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PrastaraContributorCard(
    row: BhinnashtakavargaRow,
    selectedHouse: Int,
    lagnaSignIndex: Int,
    bavRows: List<BhinnashtakavargaRow>,
    selectedPlanetIndex: Int,
    onSelectPlanet: (Int) -> Unit
) {
    val hIdx = (selectedHouse - 1).coerceIn(0, 11)
    val signName = AshtakavargaEngine.SIGN_FULL[(lagnaSignIndex + hIdx) % 12]
    val binduTotal = row.houseBindus[hIdx]

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Prastarashtakavarga Contributors",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${row.symbol} ${row.planet} (${row.sanskritName}) in H$selectedHouse ($signName) receives $binduTotal / 8 bindus (${AshtakavargaEngine.bavStrengthLabel(binduTotal)}).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Planet switcher chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                bavRows.forEachIndexed { idx, pRow ->
                    FilterChip(
                        selected = idx == selectedPlanetIndex,
                        onClick = { onSelectPlanet(idx) },
                        label = { Text("${pRow.symbol} ${pRow.planet.take(3)}") },
                        modifier = Modifier.testTag("prastara_planet_chip_${pRow.planet.lowercase()}")
                    )
                }
            }

            // 8 Contributor Pills (4 x 2 grid)
            val labels = AshtakavargaEngine.CONTRIBUTOR_KEYS
            labels.chunked(4).forEachIndexed { rowIdx, group ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    group.forEachIndexed { colIdx, label ->
                        val cIdx = rowIdx * 4 + colIdx
                        val gaveBindu = (row.contributorGrid.getOrNull(cIdx)?.getOrNull(hIdx) ?: 0) == 1
                        Surface(
                            color = if (gaveBindu) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = 1.dp,
                                    color = if (gaveBindu) {
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = if (gaveBindu) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = if (gaveBindu) "$label contributed 1 bindu" else "$label contributed 0 bindu",
                                    tint = if (gaveBindu) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label.take(4),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (gaveBindu) "+1" else "0",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (gaveBindu) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
