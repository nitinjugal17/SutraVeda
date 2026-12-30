package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nitinjugal.sutraveda.engine.VargaReferenceData
import com.nitinjugal.sutraveda.engine.VargaReferenceData.AspectNature
import com.nitinjugal.sutraveda.engine.VargaReferenceData.HouseCardFilter
import com.nitinjugal.sutraveda.engine.VargaReferenceData.HouseDeepBreakdown
import com.nitinjugal.sutraveda.model.DivisionalChartDetail

private enum class AspectTab(val label: String) {
    PARASHARI("Parashari"),
    RASHI("Jaimini Rashi"),
    OUTGOING("Outgoing")
}

@Composable
fun InteractiveHouseDetailDeck(
    chart: DivisionalChartDetail,
    allBreakdowns: List<HouseDeepBreakdown>,
    selectedHouse: Int,
    onJumpToHouse: (Int) -> Unit,
    onInspectPlanet: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(HouseCardFilter.SELECTED) }
    var expandAll by remember(chart.code, filter) { mutableStateOf(filter == HouseCardFilter.SELECTED) }
    var expandedHouses by remember(chart.code, filter, selectedHouse) {
        mutableStateOf(
            if (filter == HouseCardFilter.SELECTED) setOf(selectedHouse) else setOf(selectedHouse)
        )
    }

    val visibleBreakdowns = remember(allBreakdowns, filter, selectedHouse) {
        VargaReferenceData.filterHouseBreakdowns(allBreakdowns, filter, selectedHouse)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${chart.code} Interactive House Cards",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Degrees, lord dispositors, KP lords, Parashari & Jaimini aspects",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (visibleBreakdowns.size > 1) {
                TextButton(
                    onClick = {
                        val nextExpand = !expandAll
                        expandAll = nextExpand
                        expandedHouses = if (nextExpand) {
                            visibleBreakdowns.map { it.inspection.houseNumber }.toSet()
                        } else emptySet()
                    },
                    modifier = Modifier.testTag("house_cards_expand_toggle")
                ) {
                    Text(if (expandAll) "Collapse" else "Expand all")
                }
            }
        }

        // Filter bar: Selected | All 12 | Occupied | Aspected | Kendra / Trikona
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HouseCardFilter.entries.forEach { f ->
                val count = when (f) {
                    HouseCardFilter.SELECTED -> 1
                    else -> VargaReferenceData.filterHouseBreakdowns(allBreakdowns, f, selectedHouse).size
                }
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = {
                        Text(
                            text = if (f == HouseCardFilter.SELECTED) "Selected (H$selectedHouse)" else "${f.label} ($count)",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("house_card_filter_${f.name.lowercase()}")
                )
            }
        }

        if (visibleBreakdowns.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No houses match \"${filter.label}\" in ${chart.code}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            visibleBreakdowns.forEach { breakdown ->
                val hNum = breakdown.inspection.houseNumber
                val isSelected = hNum == selectedHouse
                val isExpanded = filter == HouseCardFilter.SELECTED || hNum in expandedHouses
                HouseDetailCard(
                    chart = chart,
                    breakdown = breakdown,
                    isSelected = isSelected,
                    isExpanded = isExpanded,
                    showStepButtons = filter == HouseCardFilter.SELECTED,
                    onToggleExpand = {
                        onJumpToHouse(hNum)
                        if (filter != HouseCardFilter.SELECTED) {
                            expandedHouses = if (hNum in expandedHouses) expandedHouses - hNum else expandedHouses + hNum
                        }
                    },
                    onJumpToHouse = { targetH ->
                        onJumpToHouse(targetH)
                        if (filter != HouseCardFilter.SELECTED) {
                            expandedHouses = expandedHouses + targetH
                        }
                    },
                    onInspectPlanet = onInspectPlanet
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HouseDetailCard(
    chart: DivisionalChartDetail,
    breakdown: HouseDeepBreakdown,
    isSelected: Boolean,
    isExpanded: Boolean,
    showStepButtons: Boolean,
    onToggleExpand: () -> Unit,
    onJumpToHouse: (Int) -> Unit,
    onInspectPlanet: (String) -> Unit
) {
    val insp = breakdown.inspection
    var activeAspectTab by remember(chart.code, insp.houseNumber) { mutableStateOf(AspectTab.PARASHARI) }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        color = if (isSelected) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .testTag(if (isSelected) "house_inspection_panel" else "house_detail_card_${insp.houseNumber}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header (tappable to select + expand/collapse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "H${insp.houseNumber}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${insp.houseMeta.title} • ${insp.signMeta.english}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${insp.houseMeta.sanskrit} • ${insp.signMeta.sanskrit} (${insp.signMeta.element}/${insp.signMeta.modality})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (insp.residents.isNotEmpty()) {
                            HousePill("${insp.residents.size} Graha${if (insp.residents.size > 1) "s" else ""}", MaterialTheme.colorScheme.primary)
                        }
                        if (breakdown.beneficAspectCount > 0) {
                            HousePill("${breakdown.beneficAspectCount}B", MaterialTheme.colorScheme.secondary)
                        }
                        if (breakdown.maleficAspectCount > 0) {
                            HousePill("${breakdown.maleficAspectCount}M", MaterialTheme.colorScheme.tertiary)
                        }
                        if (breakdown.lordAspectsOwnHouse) {
                            HousePill("Self-Aspected", MaterialTheme.colorScheme.secondary)
                        }
                        insp.ashtakavargaBindus?.let { pts ->
                            HousePill("SAV $pts", if (pts >= 28) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline)
                        }
                    }
                }

                if (showStepButtons) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onJumpToHouse(if (insp.houseNumber == 1) 12 else insp.houseNumber - 1) },
                            modifier = Modifier.testTag("house_prev_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous house")
                        }
                        IconButton(
                            onClick = { onJumpToHouse(if (insp.houseNumber == 12) 1 else insp.houseNumber + 1) },
                            modifier = Modifier.testTag("house_next_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next house")
                        }
                    }
                } else {
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse house ${insp.houseNumber}" else "Expand house ${insp.houseNumber}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // 1. Categories + D1 -> Dx comparison + Yoga Karaka note
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        insp.houseMeta.categories.forEach { cat ->
                            HousePill(cat, MaterialTheme.colorScheme.primary)
                        }
                        if (breakdown.d1ComparisonNote.isNotBlank()) {
                            HousePill(breakdown.d1ComparisonNote, MaterialTheme.colorScheme.secondary)
                        }
                    }

                    breakdown.yogaKarakaNote?.let { note ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "✦ $note",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // 2. House Lord, Dispositor & Natural Karaka Breakdown
                    Text("Lordship & Karaka Chain", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    insp.lordPlacement?.let { lord ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onJumpToHouse(lord.placement.house) }
                                .testTag("jump_to_lord_house")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(lord.placement.symbol, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(
                                            text = "Lord: ${lord.placement.planet} → H${lord.placement.house} (${lord.placement.signName})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val natalDeg = lord.natal?.let { VargaReferenceData.formatDegMin(it.degreeInSign) }.orEmpty()
                                        val rupas = lord.natal?.let { "${it.shadbalaRupas} Rupas" }.orEmpty()
                                        Text(
                                            text = "${chart.code} ${lord.vargaDegreeFormatted} • D1 $natalDeg • ${lord.dignity}" +
                                                if (rupas.isNotBlank()) " • $rupas" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (lord.ruledHousesInVarga.isNotEmpty()) {
                                            Text(
                                                text = "Rules H${lord.ruledHousesInVarga.joinToString(", H")} in ${chart.code}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                                Text("H${lord.placement.house} →", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        breakdown.dispositorPlacement?.let { disp ->
                            if (disp.placement.planet != insp.lordPlacement?.placement?.planet) {
                                TappableMetaChip(
                                    label = "Dispositor: ${disp.placement.symbol} ${disp.placement.planet} (H${disp.placement.house}, ${disp.vargaDegreeFormatted})",
                                    onClick = { onJumpToHouse(disp.placement.house) }
                                )
                            }
                        }
                        breakdown.karakaPlacement?.let { kar ->
                            TappableMetaChip(
                                label = "Karaka: ${kar.placement.symbol} ${kar.placement.planet} (H${kar.placement.house}, ${kar.vargaDegreeFormatted})",
                                onClick = { onJumpToHouse(kar.placement.house) }
                            )
                        } ?: if (insp.naturalKaraka.isNotBlank()) {
                            HousePill("Karaka: ${insp.naturalKaraka}", MaterialTheme.colorScheme.tertiary)
                        } else Unit
                    }

                    // 3. Occupying Planets & Exact Degrees
                    Text(
                        text = "Occupying Planets & Degrees (${insp.residents.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (insp.residents.isEmpty()) {
                        Text(
                            text = "Unoccupied house in ${chart.code}. Evaluate via lord ${insp.signMeta.ruler}, dispositor, and incoming aspects.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        insp.residents.forEach { r ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onInspectPlanet(r.placement.planet) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(r.placement.symbol, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                            Column {
                                                Text(
                                                    text = "${r.placement.planet}${if (r.placement.isRetrograde) " (R)" else ""}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${chart.code} ${r.placement.signName} ${r.vargaDegreeFormatted} • ${r.dignity}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text("D1–D60 →", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        r.natal?.let { n ->
                                            HousePill(
                                                "D1 ${n.signName.take(3)} ${VargaReferenceData.formatDegMin(n.degreeInSign)} • ${n.nakshatra} P${n.pada}",
                                                MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (r.isVargottama) HousePill("Vargottama", MaterialTheme.colorScheme.secondary)
                                        if (r.isCombust) {
                                            val gap = r.sunDistanceDeg?.let { " Δ${String.format(java.util.Locale.US, "%.1f", it)}°" }.orEmpty()
                                            HousePill("Combust$gap", MaterialTheme.colorScheme.tertiary)
                                        }
                                        if (r.ruledHousesInVarga.isNotEmpty()) {
                                            HousePill("Rules H${r.ruledHousesInVarga.joinToString(", H")}", MaterialTheme.colorScheme.secondary)
                                        }
                                    }

                                    breakdown.residentKpSubLords[r.placement.planet]?.let { kp ->
                                        Text(
                                            text = "KP Sign / Star / Sub: $kp",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Deep Aspect Breakdown (Parashari | Jaimini Rashi | Outgoing)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text("Deep Aspect Breakdown", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AspectTab.entries.forEach { tab ->
                            val count = when (tab) {
                                AspectTab.PARASHARI -> insp.incomingAspects.size
                                AspectTab.RASHI -> breakdown.rashiAspects.size
                                AspectTab.OUTGOING -> insp.outgoingAspects.size
                            }
                            FilterChip(
                                selected = activeAspectTab == tab,
                                onClick = { activeAspectTab = tab },
                                label = { Text("${tab.label} ($count)", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("aspect_tab_${tab.name.lowercase()}_h${insp.houseNumber}")
                            )
                        }
                    }

                    when (activeAspectTab) {
                        AspectTab.PARASHARI -> {
                            if (insp.incomingAspects.isEmpty()) {
                                Text(
                                    text = "No incoming Parashari Graha Drishti on House ${insp.houseNumber}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                insp.incomingAspects.forEach { hit ->
                                    val natureColor = aspectNatureColor(hit.nature)
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onJumpToHouse(hit.fromHouse) }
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
                                                Text(
                                                    text = "${hit.fromSymbol} ${hit.fromPlanet} • ${hit.aspectType} from H${hit.fromHouse}",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                HousePill(hit.nature.label, natureColor)
                                            }
                                            Text(
                                                text = "${hit.planetDignity}${if (hit.planetVargaDegree.isNotBlank()) " • ${hit.planetVargaDegree}" else ""} • Virupa Strength ${hit.strengthPercent}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            LinearProgressIndicator(
                                                progress = { (hit.strengthPercent / 100f).coerceIn(0.1f, 1f) },
                                                color = natureColor,
                                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AspectTab.RASHI -> {
                            Text(
                                text = "Jaimini sign aspect rule for ${insp.signMeta.english} (${insp.signMeta.modality}):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            breakdown.rashiAspects.forEach { ra ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onJumpToHouse(ra.houseNumber) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "H${ra.houseNumber} • ${ra.signMeta.english} (${ra.signMeta.sanskrit})",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            val occText = if (ra.residents.isEmpty()) {
                                                "No planets in sign"
                                            } else {
                                                ra.residents.joinToString(", ") { "${it.placement.symbol} ${it.placement.planet} (${it.vargaDegreeFormatted})" }
                                            }
                                            Text(
                                                text = occText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text("Jump →", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }

                        AspectTab.OUTGOING -> {
                            if (insp.outgoingAspects.isEmpty()) {
                                Text(
                                    text = "House ${insp.houseNumber} has no occupying planets casting outgoing aspects.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                insp.outgoingAspects.forEach { hit ->
                                    val targetSign = VargaReferenceData.SIGNS[(chart.lagnaSignIndex + hit.toHouse - 1) % 12]
                                    val natureColor = aspectNatureColor(hit.nature)
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onJumpToHouse(hit.toHouse) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${hit.fromSymbol} ${hit.fromPlanet} → H${hit.toHouse} (${targetSign.english}) • ${hit.aspectType}",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            HousePill(hit.nature.label, natureColor)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Synthesis & keywords
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = insp.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Keywords: ${insp.houseMeta.keywords}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun aspectNatureColor(nature: AspectNature): Color = when (nature) {
    AspectNature.BENEFIC -> MaterialTheme.colorScheme.secondary
    AspectNature.MALEFIC -> MaterialTheme.colorScheme.tertiary
    AspectNature.NEUTRAL -> MaterialTheme.colorScheme.outline
}

@Composable
private fun HousePill(text: String, color: Color) {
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

@Composable
private fun TappableMetaChip(label: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}
