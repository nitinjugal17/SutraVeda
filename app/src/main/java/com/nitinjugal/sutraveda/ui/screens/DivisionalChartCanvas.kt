package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinjugal.sutraveda.engine.VargaReferenceData
import com.nitinjugal.sutraveda.model.DivisionalChartDetail
import kotlin.math.roundToInt

/**
 * Computes exact normalized polygon vertices for Houses 1..12 in a classic North Indian diamond chart.
 */
private fun northIndianHousePolygon(house: Int, w: Float, h: Float): List<Offset> {
    val tl = Offset(0f, 0f)
    val tm = Offset(w * 0.5f, 0f)
    val tr = Offset(w, 0f)
    val rm = Offset(w, h * 0.5f)
    val br = Offset(w, h)
    val bm = Offset(w * 0.5f, h)
    val bl = Offset(0f, h)
    val lm = Offset(0f, h * 0.5f)
    val c = Offset(w * 0.5f, h * 0.5f)
    val p1 = Offset(w * 0.25f, h * 0.25f)
    val p2 = Offset(w * 0.75f, h * 0.25f)
    val p3 = Offset(w * 0.75f, h * 0.75f)
    val p4 = Offset(w * 0.25f, h * 0.75f)

    return when (house) {
        1 -> listOf(tm, p2, c, p1)
        2 -> listOf(tl, tm, p1)
        3 -> listOf(tl, p1, lm)
        4 -> listOf(lm, p1, c, p4)
        5 -> listOf(lm, p4, bl)
        6 -> listOf(bl, p4, bm)
        7 -> listOf(p4, c, p3, bm)
        8 -> listOf(bm, p3, br)
        9 -> listOf(br, p3, rm)
        10 -> listOf(c, p2, rm, p3)
        11 -> listOf(tr, rm, p2)
        12 -> listOf(tm, tr, p2)
        else -> emptyList()
    }
}

private fun polygonCentroid(points: List<Offset>): Offset {
    if (points.isEmpty()) return Offset.Zero
    val sx = points.sumOf { it.x.toDouble() }.toFloat() / points.size
    val sy = points.sumOf { it.y.toDouble() }.toFloat() / points.size
    return Offset(sx, sy)
}

private fun pointInPolygon(pt: Offset, poly: List<Offset>): Boolean {
    var inside = false
    var j = poly.lastIndex
    for (i in poly.indices) {
        val xi = poly[i].x
        val yi = poly[i].y
        val xj = poly[j].x
        val yj = poly[j].y
        val intersect = ((yi > pt.y) != (yj > pt.y)) &&
            (pt.x < (xj - xi) * (pt.y - yi) / ((yj - yi).takeIf { it != 0f } ?: 0.0001f) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}

private fun formatToken(
    detail: VargaReferenceData.PlanetVargaDetail,
    useSymbols: Boolean,
    compact: Boolean
): String {
    val base = if (useSymbols) detail.placement.symbol else VargaReferenceData.shortPlanet(detail.placement.planet)
    if (compact) return base
    val flags = buildString {
        if (detail.placement.isRetrograde && detail.placement.planet !in setOf("Rahu", "Ketu")) append("*")
        if (detail.isCombust) append("ᶜ")
        if (detail.dignity == "Exalted") append("↑")
        if (detail.dignity == "Debilitated") append("↓")
        if (detail.isVargottama) append("ᵛ")
    }
    return base + flags
}

@Composable
fun InteractiveNorthIndianChart(
    chart: DivisionalChartDetail,
    planetDetails: List<VargaReferenceData.PlanetVargaDetail>,
    selectedHouse: Int,
    aspectedHouses: Set<Int>,
    useSymbols: Boolean,
    compact: Boolean = false,
    showAspectLines: Boolean = true,
    onHouseSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
    val bgColor = MaterialTheme.colorScheme.surfaceContainerLow
    val selectedFill = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    val selectedStroke = MaterialTheme.colorScheme.primary
    val aspectFill = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
    val aspectRayColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)

    val byHouse = planetDetails.groupBy { it.placement.house }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.5.dp, lineColor, RoundedCornerShape(16.dp))
            .semantics {
                contentDescription = "Interactive North Indian ${chart.code} chart. Lagna ${chart.lagnaSignName}. Selected house $selectedHouse."
            }
            .pointerInput(chart.code, onHouseSelected) {
                detectTapGestures { tap ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val hit = (1..12).firstOrNull { hNum ->
                        pointInPolygon(tap, northIndianHousePolygon(hNum, w, h))
                    }
                    if (hit != null) onHouseSelected(hit)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Draw aspected houses highlight first
            aspectedHouses.forEach { aHouse ->
                if (aHouse != selectedHouse) {
                    val poly = northIndianHousePolygon(aHouse, w, h)
                    if (poly.isNotEmpty()) {
                        val path = Path().apply {
                            moveTo(poly.first().x, poly.first().y)
                            poly.drop(1).forEach { lineTo(it.x, it.y) }
                            close()
                        }
                        drawPath(path, color = aspectFill)
                    }
                }
            }

            // Highlight selected house polygon
            val selPoly = northIndianHousePolygon(selectedHouse, w, h)
            if (selPoly.isNotEmpty()) {
                val selPath = Path().apply {
                    moveTo(selPoly.first().x, selPoly.first().y)
                    selPoly.drop(1).forEach { lineTo(it.x, it.y) }
                    close()
                }
                drawPath(selPath, color = selectedFill)
                drawPath(selPath, color = selectedStroke, style = Stroke(width = 4f))
            }

            // Base chart grid diagonals & diamond
            drawLine(lineColor, Offset(0f, 0f), Offset(w, h), strokeWidth = if (compact) 1.5f else 2.5f)
            drawLine(lineColor, Offset(w, 0f), Offset(0f, h), strokeWidth = if (compact) 1.5f else 2.5f)
            val diamond = Path().apply {
                moveTo(w / 2f, 0f)
                lineTo(w, h / 2f)
                lineTo(w / 2f, h)
                lineTo(0f, h / 2f)
                close()
            }
            drawPath(diamond, lineColor, style = Stroke(width = if (compact) 1.8f else 3f))

            // Parashari Drishti aspect rays from selected house centroid to aspected house centroids
            if (showAspectLines && !compact && selPoly.isNotEmpty() && aspectedHouses.isNotEmpty()) {
                val origin = polygonCentroid(selPoly)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                aspectedHouses.forEach { aHouse ->
                    if (aHouse != selectedHouse) {
                        val targetPoly = northIndianHousePolygon(aHouse, w, h)
                        if (targetPoly.isNotEmpty()) {
                            val target = polygonCentroid(targetPoly)
                            drawLine(
                                color = aspectRayColor,
                                start = origin,
                                end = target,
                                strokeWidth = 2.4f,
                                pathEffect = dashEffect
                            )
                            drawCircle(
                                color = aspectRayColor,
                                radius = 5f,
                                center = target
                            )
                        }
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val cellWidthDp = if (compact) 46.dp else 74.dp

            (1..12).forEach { house ->
                val center = polygonCentroid(northIndianHousePolygon(house, wPx, hPx))
                val signNum = ((chart.lagnaSignIndex + house - 1) % 12) + 1
                val residents = byHouse[house].orEmpty()
                val isSelected = house == selectedHouse
                val isAspected = house in aspectedHouses && !isSelected

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (center.x - (cellWidthDp.toPx() / 2f)).roundToInt(),
                                y = (center.y - (if (compact) 16.dp else 22.dp).toPx()).roundToInt()
                            )
                        }
                        .width(cellWidthDp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (house == 1 && !compact) "$signNum • Asc" else "$signNum",
                            fontSize = if (compact) 8.sp else 10.sp,
                            fontWeight = if (isSelected || house == 1) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isAspected -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
                            },
                            maxLines = 1
                        )
                    }
                    if (residents.isNotEmpty()) {
                        Text(
                            text = residents.joinToString(" ") { formatToken(it, useSymbols, compact) },
                            fontSize = if (compact) 8.5.sp else 11.5.sp,
                            lineHeight = if (compact) 10.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (!compact && isAspected) {
                        Text(
                            text = "•",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Traditional South Indian 4x4 perimeter zodiac grid (fixed signs: Pisces top-left clockwise to Aquarius).
 * Center displays active chart code, Sanskrit name, Lagna, and selected house quick status.
 */
@Composable
fun InteractiveSouthIndianChart(
    chart: DivisionalChartDetail,
    planetDetails: List<VargaReferenceData.PlanetVargaDetail>,
    selectedHouse: Int,
    aspectedHouses: Set<Int>,
    useSymbols: Boolean,
    compact: Boolean = false,
    onHouseSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Grid coordinates -> sign index (0=Aries .. 11=Pisces)
    val gridRows: List<List<Int?>> = listOf(
        listOf(11, 0, 1, 2),
        listOf(10, null, null, 3),
        listOf(9, null, null, 4),
        listOf(8, 7, 6, 5)
    )
    val bySign = planetDetails.groupBy { it.placement.signIndex }
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    val selectedBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    val aspectBg = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            gridRows.forEachIndexed { rIdx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    row.forEachIndexed { cIdx, signIdx ->
                        if (signIdx != null) {
                            val houseNum = ((signIdx - chart.lagnaSignIndex + 12) % 12) + 1
                            val isLagna = houseNum == 1
                            val isSelected = houseNum == selectedHouse
                            val isAspected = houseNum in aspectedHouses && !isSelected
                            val residents = bySign[signIdx].orEmpty()
                            val signMeta = VargaReferenceData.SIGNS[signIdx]

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(
                                        when {
                                            isSelected -> selectedBg
                                            isAspected -> aspectBg
                                            else -> Color.Transparent
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 0.75.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else borderColor.copy(alpha = 0.45f)
                                    )
                                    .clickable { onHouseSelected(houseNum) }
                                    .padding(if (compact) 2.dp else 5.dp)
                            ) {
                                // Classic double diagonal slash in Lagna cell
                                if (isLagna) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val s = size.minDimension * 0.24f
                                        drawLine(
                                            color = borderColor,
                                            start = Offset(0f, s),
                                            end = Offset(s, 0f),
                                            strokeWidth = 2f
                                        )
                                        drawLine(
                                            color = borderColor,
                                            start = Offset(0f, s * 1.45f),
                                            end = Offset(s * 1.45f, 0f),
                                            strokeWidth = 1.5f
                                        )
                                    }
                                }
                                Text(
                                    text = if (compact) signMeta.shortName else "${signMeta.shortName} • H$houseNum",
                                    fontSize = if (compact) 7.sp else 9.sp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isLagna || isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    modifier = Modifier.align(Alignment.TopEnd)
                                )
                                if (residents.isNotEmpty()) {
                                    Text(
                                        text = residents.joinToString(" ") { formatToken(it, useSymbols, compact) },
                                        fontSize = if (compact) 8.sp else 11.sp,
                                        lineHeight = if (compact) 9.5.sp else 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 3,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(top = 8.dp)
                                    )
                                }
                            }
                        } else if (rIdx == 1 && cIdx == 1) {
                            // Merged 2x2 center display panel
                            Box(
                                modifier = Modifier
                                    .weight(2f)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f))
                                    .padding(if (compact) 4.dp else 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = chart.code,
                                            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = VargaReferenceData.sanskritVargaName(chart.code),
                                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    if (!compact) {
                                        Text(
                                            text = "Lagna: ${chart.lagnaSignName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = "H$selectedHouse selected • Tap any box",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            fontSize = 10.sp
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
