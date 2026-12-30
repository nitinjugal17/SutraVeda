package com.nitinjugal.sutraveda.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nitinjugal.sutraveda.engine.AshtakavargaEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.DivisionalChartDetail
import com.nitinjugal.sutraveda.model.DomainType
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.model.NumerologyReport
import com.nitinjugal.sutraveda.model.PipelineRunSummary

@Composable
fun ChartsStudioScreen(
    summary: PipelineRunSummary?,
    palmUri: Uri?,
    palmEdgeBitmap: Bitmap?,
    faceUri: Uri?,
    palmWidthRatio: Float,
    palmFingerRatio: Float,
    faceUpperRatio: Float,
    faceMiddleRatio: Float,
    faceLowerRatio: Float,
    onLoadSample: () -> Unit,
    onOpenProfile: () -> Unit,
    onPalmPhotoSelected: (Uri) -> Unit,
    onPalmRatiosChanged: (Float, Float) -> Unit,
    onFacePhotoSelected: (Uri) -> Unit,
    onFaceRatiosChanged: (Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    palmCapturedBitmap: Bitmap? = null,
    onPalmCapturedBitmap: (Bitmap) -> Unit = {},
    faceCapturedBitmap: Bitmap? = null,
    onFaceCapturedBitmap: (Bitmap) -> Unit = {},
    profile: BirthProfile? = null,
    onToggleSimpleMode: () -> Unit = {}
) {
    var activeDomain by remember { mutableStateOf(DomainType.JYOTISH) }

    val strings = com.nitinjugal.sutraveda.engine.LocalAppStrings.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.chartsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.chartsSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SimpleModeToggleChip(onToggle = onToggleSimpleMode)
            }
            Spacer(Modifier.height(8.dp))
            ItihasaShlokaBanner(
                topic = when (activeDomain) {
                    DomainType.JYOTISH -> "dasha"
                    DomainType.NUMEROLOGY -> "study"
                    DomainType.PALMISTRY -> "career"
                    DomainType.FACE_READING -> "love"
                },
                mahadashaPlanet = summary?.jyotish?.currentMahadasha.orEmpty()
            )
        }

        // Domain Segmented Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DomainType.entries.forEach { domain ->
                val selected = activeDomain == domain
                FilterChip(
                    selected = selected,
                    onClick = { activeDomain = domain },
                    label = {
                        val dLabel = when (domain) {
                            DomainType.JYOTISH -> strings.domainJyotish
                            DomainType.NUMEROLOGY -> strings.domainAnka
                            DomainType.PALMISTRY -> strings.domainPalm
                            DomainType.FACE_READING -> strings.domainFace
                        }
                        Text(
                            text = dLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_tab_${domain.id}")
                )
            }
        }

        if (summary == null && activeDomain in setOf(DomainType.JYOTISH, DomainType.NUMEROLOGY)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = strings.chartsEmptyTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.chartsEmptyBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onLoadSample,
                                modifier = Modifier.testTag("studio_load_sample_btn")
                            ) {
                                Text(strings.sampleChartBtn)
                            }
                            Button(
                                onClick = onOpenProfile,
                                modifier = Modifier.testTag("studio_open_profile_btn")
                            ) {
                                Text(strings.enterBirthInfoBtn)
                            }
                        }
                    }
                }
            }
        } else {
            when (activeDomain) {
                DomainType.JYOTISH -> summary?.let { JyotishPanel(it.jyotish, profile) }
                DomainType.NUMEROLOGY -> summary?.let { NumerologyPanel(it.numerology, profile) }
                DomainType.PALMISTRY -> PalmReadingPanel(
                    report = summary?.palmistry,
                    photoUri = palmUri,
                    edgeOverlay = palmEdgeBitmap,
                    widthRatio = palmWidthRatio,
                    fingerRatio = palmFingerRatio,
                    onPickPhoto = onPalmPhotoSelected,
                    onRatiosChanged = onPalmRatiosChanged,
                    capturedBitmap = palmCapturedBitmap,
                    onCapturedBitmap = onPalmCapturedBitmap
                )
                DomainType.FACE_READING -> FaceReadingPanel(
                    report = summary?.faceReading,
                    photoUri = faceUri,
                    upperRatio = faceUpperRatio,
                    middleRatio = faceMiddleRatio,
                    lowerRatio = faceLowerRatio,
                    onPickPhoto = onFacePhotoSelected,
                    onRatiosChanged = onFaceRatiosChanged,
                    capturedBitmap = faceCapturedBitmap,
                    onCapturedBitmap = onFaceCapturedBitmap
                )
            }
        }
    }
}

@Composable
private fun JyotishPanel(report: JyotishReport, profile: BirthProfile? = null) {
    val profileName = profile?.fullName ?: "SutraVeda Chart"
    var selectedChartCode by remember { mutableStateOf("D1") }
    var showJson by remember { mutableStateOf(false) }
    var showAshtakavargaDetail by rememberSaveable { mutableStateOf(false) }
    var selectedAvHouse by rememberSaveable { mutableIntStateOf(1) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Key Metrics Row
        item {
            val simple = com.nitinjugal.sutraveda.engine.LocalSimpleMode.current
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatPillCard(
                        if (simple) "Lagna (Rising)" else "Lagna",
                        report.lagnaSignName,
                        "${String.format(java.util.Locale.US, "%.1f", report.lagnaDegree)}° • ${report.lagnaNakshatra}",
                        Modifier.weight(1f)
                    )
                    StatPillCard(
                        if (simple) "Moon (Mind)" else "Moon",
                        report.moonSign,
                        "${report.janmaNakshatra} P${report.janmaPada}",
                        Modifier.weight(1f)
                    )
                    StatPillCard(
                        if (simple) "Dasha (Chapter)" else "Dasha",
                        report.currentMahadasha,
                        buildString {
                            append(report.currentAntardasha)
                            if (report.currentPratyantardasha.isNotBlank()) append(" / ${report.currentPratyantardasha}")
                        },
                        Modifier.weight(1f)
                    )
                }
                PlainTermsCard(
                    title = "Quick Guide — What These Terms Mean",
                    items = listOf(
                        "Lagna" to "Rising Sign (outer style & life start)",
                        "Moon Sign" to "Emotional heart & daily mood",
                        "Nakshatra" to "Birth Star (1 of 27 star groups)",
                        "P1–P4" to "Fine quarter slice of your star",
                        "Dasha" to "Current planetary life chapter",
                        "D1 / D9 / D10" to "Birth / Marriage / Career charts",
                        "SAV 337" to "Total house points (28+ = strong)"
                    )
                )
            }
        }

        // Comprehensive Interactive Multi-Divisional Chart Visualizer (D1–D60)
        item {
            DivisionalChartVisualizerCard(
                report = report,
                selectedChartCode = selectedChartCode,
                onSelectChartCode = { selectedChartCode = it }
            )
        }

        // Birth-Time Sensitivity & Facts vs Interpretation Check
        if (profile != null) {
            item {
                BirthTimeSensitivityCard(profile = profile, report = report)
            }
        }

        // Automated Multi-Area Vedic Predictions
        item {
            AutomatedPredictionsCard(predictions = report.predictions)
        }

        // Detailed Vimshottari & Yogini Dasha Timeline View with Life Event Predictions
        item {
            DualDashaTimelineCard(
                report = report,
                profileName = profileName
            )
        }

        // Planetary Placements & Shadbala Strengths
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Planetary Placements & Shadbala", style = MaterialTheme.typography.titleLarge)
                    report.planets.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = p.symbol,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(28.dp)
                            )
                            Column(modifier = Modifier.weight(1.3f)) {
                                Text(
                                    text = "${p.name}${if (p.isRetrograde) " (R)" else ""}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${p.nakshatra} P${p.pada} • ${p.dignity}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${p.signName} H${p.house}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                LinearProgressIndicator(
                                    progress = { (p.shadbalaRupas / 8.5).toFloat().coerceIn(0.1f, 1f) },
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .width(74.dp)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive Sarvashtakavarga & Bhinnashtakavarga Summary Card
        item {
            val av = remember(report) {
                report.ashtakavargaReport ?: AshtakavargaEngine.compute(report.planets, report.lagnaSignIndex)
            }
            val hIdx = (selectedAvHouse - 1).coerceIn(0, 11)
            val selectedTotal = av.savHouseBindus[hIdx]
            val selectedSign = AshtakavargaEngine.SIGN_ABBR[(report.lagnaSignIndex + hIdx) % 12]
            val maxV = (av.savHouseBindus.maxOrNull() ?: 40).coerceAtLeast(36)

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sarvashtakavarga Bindus (H1–H12)", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Total: ${av.grandTotal} • Peak H${av.strongestHouse} (${av.savHouseBindus[av.strongestHouse - 1]}) • Low H${av.weakestHouse} (${av.savHouseBindus[av.weakestHouse - 1]})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${av.grandTotal}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Interactive tappable house bars
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        av.savHouseBindus.forEachIndexed { idx, v ->
                            val isSelected = idx + 1 == selectedAvHouse
                            val frac = (v.toFloat() / maxV.toFloat()).coerceIn(0.08f, 1f)
                            val barColor = when {
                                isSelected -> MaterialTheme.colorScheme.secondary
                                v >= 30 -> MaterialTheme.colorScheme.primary
                                v >= 28 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                v < 25 -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.8f)
                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                        else Color.Transparent
                                    )
                                    .clickable { selectedAvHouse = idx + 1 }
                                    .padding(vertical = 3.dp)
                                    .testTag("studio_sav_bar_${idx + 1}")
                            ) {
                                Text(
                                    text = "$v",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(14.dp)
                                            .height((72f * frac).dp)
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(barColor)
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Inline Selected House BAV Breakdown Pill
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "House $selectedAvHouse ($selectedSign) • $selectedTotal bindus",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = AshtakavargaEngine.savStrengthLabel(selectedTotal),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = av.bavRows.joinToString("  •  ") { "${it.symbol} ${it.houseBindus[hIdx]}" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Button(
                        onClick = { showAshtakavargaDetail = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_ashtakavarga_detail_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Open Full BAV & SAV Breakdown Table")
                    }
                }
            }
        }

        // Classical Yogas & Gochar Transits
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Detected Yogas & Live Gochar", style = MaterialTheme.typography.titleLarge)
                    report.yogas.forEach { yoga ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(yoga.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(yoga.strength, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                Text(yoga.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    report.transits.take(2).forEach { t ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${t.planet} in ${t.transitSign} (H${t.houseFromMoon} from Moon)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (t.isSadeSatiActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                                )
                                Text(t.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Panchang Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Birth Panchang", style = MaterialTheme.typography.titleLarge)
                    Text("Tithi: ${report.panchang.tithi} • Vara: ${report.panchang.vara}", style = MaterialTheme.typography.bodyMedium)
                    Text("Nakshatra: ${report.panchang.nakshatra} • Yoga: ${report.panchang.yoga} • Karana: ${report.panchang.karana}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // KP Sub-Lords Table
        if (report.kpSubLords.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("KP Sub-Lords (Star / Sub)", style = MaterialTheme.typography.titleLarge)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("Body", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.2f))
                            Text("Sign", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text("Star", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text("Sub", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        }
                        report.kpSubLords.take(10).forEach { kp ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(kp.body, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.2f))
                                Text(kp.signLord.take(3), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                Text(kp.starLord.take(3), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                                Text(kp.subLord, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Multi-Dasha Systems (Vimshottari, Yogini, Chara, Ashtottari)
        if (report.multiDashas.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Multi-Dasha Systems", style = MaterialTheme.typography.titleLarge)
                        report.multiDashas.forEach { d ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${d.systemName} (${d.cycleYears}y)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(d.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(d.activePeriod, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                        Text("sub: ${d.subPeriod}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tajaka Annual Varshaphala & Today's Choghadiya
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    report.tajaka?.let { t ->
                        Text("Tajaka Annual (${t.annualYear})", style = MaterialTheme.typography.titleLarge)
                        Text(t.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (report.choghadiya.isNotEmpty()) {
                        Text("Today's Choghadiya", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        report.choghadiya.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { slot ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text("${slot.name} (${slot.planet})", style = MaterialTheme.typography.labelMedium, color = when (slot.quality) {
                                                "Excellent", "Auspicious", "Benefic" -> MaterialTheme.colorScheme.secondary
                                                "Avoid", "Inauspicious" -> MaterialTheme.colorScheme.tertiary
                                                else -> MaterialTheme.colorScheme.primary
                                            })
                                            Text("${slot.timeWindow} • ${slot.quality}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive D1–D60 Divisional Matrix (tap any column/cell to visualize above)
        if (report.divisionalMatrix.isNotEmpty()) {
            item {
                InteractiveDivisionalMatrixCard(
                    report = report,
                    selectedChartCode = selectedChartCode,
                    onSelectChartCode = { code ->
                        selectedChartCode = code
                        scope.launch { listState.animateScrollToItem(1) }
                    }
                )
            }
        }

        // Parashara Pro (Shadbala, Bhavabala, Shodhya Pinda, Avasthas, Karakas, Past/Present/Future) & Lal Kitab Studio
        item {
            ParasharaProAndLalKitabCard(profile = profile, report = report)
        }

        // Collapsible Classical Jyotisha Record
        item {
            CollapsibleJsonCard("Classical Jyotisha Record (Advanced)", report.jsonPayload, showJson) {
                showJson = !showJson
            }
        }
    }

    if (showAshtakavargaDetail) {
        AshtakavargaDetailScreen(
            report = report,
            initialHouse = selectedAvHouse,
            onDismiss = { showAshtakavargaDetail = false }
        )
    }
}



@Composable
private fun NumerologyPanel(report: NumerologyReport, profile: BirthProfile? = null) {
    var showJson by remember { mutableStateOf(false) }
    var showLoShuScreen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatPillCard("Moolank", "${report.moolank}", report.moolankRuler, Modifier.weight(1f))
                StatPillCard("Bhagyank", "${report.bhagyank}", report.bhagyankRuler, Modifier.weight(1f))
                StatPillCard("Year", "${report.personalYear}", "Personal Cycle", Modifier.weight(1f))
            }
        }

        // Plain-English Guide + Step-by-Step Math Proof + Lucky Guide
        item {
            AnkaPlainEnglishGuideCard(report = report, profile = profile)
        }

        // Chaldean & Pythagorean Breakdown
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Name Vibration Systems", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Anka Name Number: ${report.chaldeanTotal} → Root ${report.chaldeanSingle}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = report.chaldeanCompoundMeaning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniBadge("Expression", report.pythagoreanExpression.toString(), Modifier.weight(1f))
                        MiniBadge("Soul Urge", report.pythagoreanSoulUrge.toString(), Modifier.weight(1f))
                        MiniBadge("Outer Self", report.pythagoreanPersonality.toString(), Modifier.weight(1f))
                    }
                }
            }
        }

        // Lo Shu 3x3 Grid
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Lo Shu 3×3 Grid", style = MaterialTheme.typography.titleLarge)
                    val rows = listOf(
                        listOf(4, 9, 2),
                        listOf(3, 5, 7),
                        listOf(8, 1, 6)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { r ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                r.forEach { digit ->
                                    val count = report.loShuCounts[digit] ?: 0
                                    Surface(
                                        color = if (count > 0) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(74.dp)
                                            .border(
                                                width = 1.dp,
                                                color = if (count > 0) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                },
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = if (count > 0) digit.toString().repeat(count.coerceAtMost(4)) else "—",
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = if (count > 0) "×$count" else "Missing $digit",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { showLoShuScreen = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_loshu_calculator_button")
                    ) {
                        Icon(Icons.Filled.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Lo Shu 3×3 Calculator & Remedies")
                    }
                    Text(
                        text = "${report.missingNumbers.size} missing digit(s) • ${report.completedPlanes.count { it.status == "Complete" }} complete plane(s) • Tap to calculate custom DOB & Kua",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Planes & Remedies
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Planes & Classical Remedies", style = MaterialTheme.typography.titleLarge)
                    report.completedPlanes.forEach { plane ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${plane.name} (${plane.numbers.joinToString("-")})", style = MaterialTheme.typography.titleSmall)
                                Text(plane.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = plane.status,
                                style = MaterialTheme.typography.labelMedium,
                                color = when (plane.status) {
                                    "Complete" -> MaterialTheme.colorScheme.secondary
                                    "Partial" -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.tertiary
                                }
                            )
                        }
                    }
                    if (report.remedies.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Harmonizing Practices", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        report.remedies.forEach { rem ->
                            Text("• $rem", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        item {
            CollapsibleJsonCard("Anka Jyotish Record (Advanced)", report.jsonPayload, showJson) {
                showJson = !showJson
            }
        }
    }

    if (showLoShuScreen) {
        LoShuCalculatorScreen(
            initialProfile = profile,
            onDismiss = { showLoShuScreen = false }
        )
    }
}

@Composable
internal fun StatPillCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MiniBadge(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
internal fun CollapsibleJsonCard(
    title: String,
    json: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.titleSmall)
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null
                )
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = json,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
