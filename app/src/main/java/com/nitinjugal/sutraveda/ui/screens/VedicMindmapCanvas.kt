package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinjugal.sutraveda.engine.HolisticAstrologyEngine
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive Radial Mindmap ("My Life Map") linking the active user's rising sign
 * at the center to 6 colorful, kid-friendly life scenarios with live strength scores.
 */
@Composable
fun LifeScenarioMindmapCard(
    firstName: String,
    lagnaSign: String,
    scenarios: List<HolisticAstrologyEngine.LifeScenarioNode>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val ringTint = MaterialTheme.colorScheme.primary
    val subtleRing = MaterialTheme.colorScheme.outlineVariant

    Surface(
        color = surface,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            .testTag("life_mindmap_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("My Life Mindmap", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Tap any bubble to learn!",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
            ) {
                val wPx = constraints.maxWidth.toFloat()
                val hPx = constraints.maxHeight.toFloat()
                val cx = wPx / 2f
                val cy = hPx / 2f
                val rx = (wPx * 0.35f).coerceAtLeast(100f)
                val ry = (hPx * 0.36f).coerceAtLeast(95f)

                // Curved Bézier branch lines + orbital rings
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        color = subtleRing.copy(alpha = 0.45f),
                        radius = minOf(rx, ry) * 1.02f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.6f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ringTint.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = minOf(rx, ry) * 0.72f
                        ),
                        radius = minOf(rx, ry) * 0.72f,
                        center = Offset(cx, cy)
                    )
                    scenarios.forEachIndexed { i, node ->
                        val angle = (-90.0 + i * (360.0 / scenarios.size)) * PI / 180.0
                        val nx = cx + (rx * cos(angle)).toFloat()
                        val ny = cy + (ry * sin(angle)).toFloat()
                        val ctrlX = (cx + nx) / 2f + ((ny - cy) * 0.14f)
                        val ctrlY = (cy + ny) / 2f - ((nx - cx) * 0.14f)
                        val accent = Color(node.accentHex)
                        val isSel = node.id == selectedId
                        val path = Path().apply {
                            moveTo(cx, cy)
                            quadraticTo(ctrlX, ctrlY, nx, ny)
                        }
                        drawPath(
                            path = path,
                            color = accent.copy(alpha = if (isSel) 0.95f else 0.42f),
                            style = Stroke(width = if (isSel) 5.5f else 2.8f, cap = StrokeCap.Round)
                        )
                    }
                }

                // Center Profile Node
                val centerSize = 98.dp
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(centerSize)
                        .offset {
                            IntOffset(
                                (cx - centerSize.toPx() / 2f).roundToInt(),
                                (cy - centerSize.toPx() / 2f).roundToInt()
                            )
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            )
                        )
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(6.dp)) {
                        Text(
                            text = firstName.take(10),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$lagnaSign Rising",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Branch Nodes
                val nodeW = 86.dp
                val nodeH = 66.dp
                scenarios.forEachIndexed { i, node ->
                    val angle = (-90.0 + i * (360.0 / scenarios.size)) * PI / 180.0
                    val nx = cx + (rx * cos(angle)).toFloat()
                    val ny = cy + (ry * sin(angle)).toFloat()
                    val accent = Color(node.accentHex)
                    val isSel = node.id == selectedId
                    Box(
                        modifier = Modifier
                            .width(nodeW)
                            .height(nodeH)
                            .offset {
                                IntOffset(
                                    (nx - nodeW.toPx() / 2f).roundToInt().coerceIn(0, (wPx - nodeW.toPx()).roundToInt().coerceAtLeast(0)),
                                    (ny - nodeH.toPx() / 2f).roundToInt().coerceIn(0, (hPx - nodeH.toPx()).roundToInt().coerceAtLeast(0))
                                )
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .background(if (isSel) accent.copy(alpha = 0.24f) else Color.Transparent)
                            .border(
                                width = if (isSel) 2.2.dp else 1.dp,
                                color = if (isSel) accent else accent.copy(alpha = 0.50f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelect(node.id) }
                            .testTag("mindmap_node_${node.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(4.dp)
                        ) {
                            Text(node.emoji, fontSize = 16.sp)
                            Text(
                                text = node.shortTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) accent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "${node.score}/100",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = accent
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive 3-Pillar Jyotisha Knowledge Graph:
 * Root ("Jyotisha") -> 3 Skandhas (Siddhanta, Samhita, Hora) -> 16 clickable traditions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkandhasTreeMindmapCard(
    branches: List<HolisticAstrologyEngine.TraditionBranch>,
    selectedBranchId: String,
    onSelectBranch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(vertical = 10.dp, horizontal = 12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "✨ Jyotisha • The 3 Pillars (Skandhas)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "\"Science of Light\" — tap any branch to explore it on your chart",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Connector line bar
            val lineCol = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                drawLine(lineCol, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height / 2f), strokeWidth = 3f)
                drawLine(lineCol, Offset(size.width * 0.16f, size.height / 2f), Offset(size.width * 0.84f, size.height / 2f), strokeWidth = 3f)
                drawLine(lineCol, Offset(size.width * 0.16f, size.height / 2f), Offset(size.width * 0.16f, size.height), strokeWidth = 3f)
                drawLine(lineCol, Offset(size.width * 0.50f, size.height / 2f), Offset(size.width * 0.50f, size.height), strokeWidth = 3f)
                drawLine(lineCol, Offset(size.width * 0.84f, size.height / 2f), Offset(size.width * 0.84f, size.height), strokeWidth = 3f)
            }

            // Pillar Cards with nested tappable branch pills
            HolisticAstrologyEngine.SkandhaPillar.entries.forEach { pillar ->
                val accent = Color(pillar.colorHex)
                val items = branches.filter { it.pillar == pillar }
                Surface(
                    color = accent.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${pillar.title} • ${pillar.sanskrit}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Text(
                                    text = pillar.kidSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items.forEach { br ->
                                val isSel = br.id == selectedBranchId
                                Surface(
                                    color = if (isSel) accent.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .border(
                                            width = if (isSel) 1.8.dp else 1.dp,
                                            color = if (isSel) accent else accent.copy(alpha = 0.30f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectBranch(br.id) }
                                        .testTag("skandha_branch_${br.id}")
                                ) {
                                    Text(
                                        text = "${br.emoji} ${br.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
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

/**
 * Interactive Body & Chakra + Nail Science Image Mapping Canvas.
 */
@Composable
fun BodyChakraMapCard(
    zones: List<HolisticAstrologyEngine.BodyChakraZone>,
    selectedZoneId: String,
    onSelectZone: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bodyOutline = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    val selectedZone = zones.firstOrNull { it.id == selectedZoneId } ?: zones.first()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Body, Chakra & Nail Map", style = MaterialTheme.typography.titleMedium)
            Text(
                "Tap glowing spots to see which planet pairs with each zone",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .width(140.dp)
                        .height(250.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    val bw = maxWidth
                    val bh = maxHeight
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val cx = size.width * 0.50f
                        val sw = size.width
                        val sh = size.height
                        val stroke = (sw * 0.025f).coerceAtLeast(3f)
                        // Proportional human silhouette (DPI-independent across all phones & tablets!)
                        drawCircle(bodyOutline, radius = sw * 0.145f, center = Offset(cx, sh * 0.14f), style = Stroke(stroke))
                        drawRoundRect(
                            color = bodyOutline,
                            topLeft = Offset(cx - sw * 0.175f, sh * 0.25f),
                            size = Size(sw * 0.35f, sh * 0.37f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(sw * 0.11f, sw * 0.11f),
                            style = Stroke(stroke)
                        )
                        // Arms + hands
                        drawLine(bodyOutline, Offset(cx - sw * 0.175f, sh * 0.29f), Offset(sw * 0.14f, sh * 0.58f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
                        drawLine(bodyOutline, Offset(cx + sw * 0.175f, sh * 0.29f), Offset(sw * 0.86f, sh * 0.58f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
                        // Legs
                        drawLine(bodyOutline, Offset(cx - sw * 0.09f, sh * 0.62f), Offset(cx - sw * 0.12f, sh * 0.90f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
                        drawLine(bodyOutline, Offset(cx + sw * 0.09f, sh * 0.62f), Offset(cx + sw * 0.12f, sh * 0.90f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
                    }
                    val coords = mapOf(
                        "crown" to Pair(0.50f, 0.14f),
                        "throat" to Pair(0.50f, 0.27f),
                        "heart" to Pair(0.50f, 0.40f),
                        "solar" to Pair(0.50f, 0.53f),
                        "hands" to Pair(0.14f, 0.58f),
                        "root" to Pair(0.50f, 0.76f)
                    )
                    zones.forEach { z ->
                        val (fx, fy) = coords[z.id] ?: Pair(0.50f, 0.40f)
                        val isSel = z.id == selectedZoneId
                        val col = Color(z.colorHex)
                        Box(
                            modifier = Modifier
                                .offset(x = bw * fx - 13.dp, y = bh * fy - 13.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(col.copy(alpha = if (isSel) 0.95f else 0.60f))
                                .border(if (isSel) 2.5.dp else 1.dp, Color.White, CircleShape)
                                .clickable { onSelectZone(z.id) }
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = selectedZone.zoneName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(selectedZone.colorHex)
                    )
                    Text(
                        text = "${selectedZone.chakra} • Planet: ${selectedZone.planet}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(selectedZone.bodyArea, style = MaterialTheme.typography.bodySmall)
                    Surface(
                        color = Color(selectedZone.colorHex).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Tip: ${selectedZone.wellnessTip}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive 8-Direction Vastu House Compass Rose highlighting the user's Power Direction.
 */
@Composable
fun VastuCompassMapCard(
    zones: List<HolisticAstrologyEngine.VastuZone>,
    selectedDirection: String,
    onSelectDirection: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = zones.firstOrNull { it.direction == selectedDirection } ?: zones.first()
    val accent = MaterialTheme.colorScheme.primary
    val teal = MaterialTheme.colorScheme.secondary

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("House & Vastu Compass", style = MaterialTheme.typography.titleMedium)
                Text("★ = Power Dir", style = MaterialTheme.typography.labelSmall, color = accent)
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
            ) {
                val wPx = constraints.maxWidth.toFloat()
                val hPx = constraints.maxHeight.toFloat()
                val cx = wPx / 2f
                val cy = hPx / 2f
                val rad = minOf(cx, cy) * 0.68f

                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(accent.copy(alpha = 0.25f), radius = rad, center = Offset(cx, cy), style = Stroke(2f))
                    drawCircle(teal.copy(alpha = 0.14f), radius = rad * 0.52f, center = Offset(cx, cy))
                }

                // Exact compass angles: N=-90, NE=-45, E=0, SE=45, S=90, SW=135, W=180, NW=-135
                val dirAngles = mapOf(
                    "North" to -90.0, "North-East" to -45.0, "East" to 0.0, "South-East" to 45.0,
                    "South" to 90.0, "South-West" to 135.0, "West" to 180.0, "North-West" to -135.0
                )
                val shortLabels = mapOf(
                    "North" to "N", "North-East" to "NE", "East" to "E", "South-East" to "SE",
                    "South" to "S", "South-West" to "SW", "West" to "W", "North-West" to "NW"
                )
                val chipSize = 52.dp
                zones.forEach { z ->
                    val ang = (dirAngles[z.direction] ?: 0.0) * PI / 180.0
                    val x = cx + (rad * cos(ang)).toFloat()
                    val y = cy + (rad * sin(ang)).toFloat()
                    val isSel = z.direction == selectedDirection
                    val bg = when {
                        isSel -> accent
                        z.isPowerDirection -> teal.copy(alpha = 0.35f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(chipSize)
                            .offset {
                                IntOffset(
                                    (x - chipSize.toPx() / 2f).roundToInt(),
                                    (y - chipSize.toPx() / 2f).roundToInt()
                                )
                            }
                            .clip(CircleShape)
                            .background(bg)
                            .border(
                                width = if (isSel || z.isPowerDirection) 2.dp else 1.dp,
                                color = if (isSel) Color.White else if (z.isPowerDirection) teal else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable { onSelectDirection(z.direction) }
                    ) {
                        Text(
                            text = (shortLabels[z.direction] ?: "N") + if (z.isPowerDirection) "★" else "",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${selected.direction} (${selected.sanskrit}) • Ruler: ${selected.ruler}" + if (selected.isPowerDirection) " ★ Power Direction" else "",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected.isPowerDirection) teal else accent
                    )
                    Text("Best for: ${selected.roomOrUse} • Color: ${selected.colorHint}", style = MaterialTheme.typography.labelSmall)
                    Text(selected.tip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
