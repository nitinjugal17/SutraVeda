package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinjugal.sutraveda.engine.HolisticAstrologyEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CircleOverviewReport
import com.nitinjugal.sutraveda.model.PipelineRunSummary

private enum class ExploreSection(val label: String) {
    LIFE_MAP("My Life Map"),
    TIMELINE_GRAPH("Timeline & Graph"),
    SKANDHAS("3 Pillars Tree"),
    BODY_NAIL_VASTU("Body, Nail & Vastu"),
    REMEDIES_LAB("Prashna & Remedies")
}

/**
 * Friendly, visual, kid-accessible Vedic Learning & Holistic Astrology Explorer.
 * Responsive across phone portrait, foldable, and wide tablet landscape.
 * Every number, mindmap node, tradition, Vastu zone & remedy auto-recomputes when
 * the user changes their birth date, time, city, or active profile.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VedicUniverseScreen(
    profile: BirthProfile?,
    summary: PipelineRunSummary?,
    circleOverview: CircleOverviewReport?,
    simpleMode: Boolean,
    onAskOracle: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCharts: () -> Unit,
    onOpenNadiStudio: () -> Unit = {},
    onLoadSample: () -> Unit,
    onToggleSimpleMode: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (summary == null) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("✨ Your Vedic Universe", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "Load your birth details to unlock your interactive Mindmap, Life Scenarios, 3 Pillars, Vastu Compass, Nail Science & Remedies!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Button(onClick = onLoadSample) { Text("Load Sample Chart") }
        }
        return
    }

    val strings = com.nitinjugal.sutraveda.engine.LocalAppStrings.current
    val holistic = remember(
        profile?.signatureKey(),
        summary.jyotish.lagnaSignIndex,
        summary.jyotish.moonSign,
        summary.jyotish.currentMahadasha,
        summary.numerology.moolank,
        circleOverview?.totalMembers,
        circleOverview?.familyHarmonyScore
    ) {
        HolisticAstrologyEngine.analyzeAll(
            profile = profile,
            jyotish = summary.jyotish,
            numerology = summary.numerology,
            circleOverview = circleOverview
        )
    }

    var section by rememberSaveable { mutableStateOf(ExploreSection.LIFE_MAP) }
    var selectedScenarioId by rememberSaveable { mutableStateOf("career") }
    var selectedBranchId by rememberSaveable { mutableStateOf("parashari") }
    var selectedBodyZoneId by rememberSaveable { mutableStateOf("heart") }
    var selectedVastuDir by rememberSaveable(holistic.powerDirection) { mutableStateOf(holistic.powerDirection) }

    // Interactive Nail Science state
    var nailShape by rememberSaveable { mutableStateOf("Long / Oval") }
    var nailTint by rememberSaveable { mutableStateOf("Soft Pink") }
    var nailLunula by rememberSaveable { mutableStateOf("Clear Half-Moons") }
    val nailReading = remember(nailShape, nailTint, nailLunula) {
        HolisticAstrologyEngine.analyzeNails(nailShape, nailTint, nailLunula)
    }

    // Live Prashna (Horary) state
    var prashnaInput by rememberSaveable { mutableStateOf("") }
    var prashnaResult by remember { mutableStateOf<HolisticAstrologyEngine.PrashnaAnswer?>(null) }

    val selectedScenario = holistic.lifeScenarios.firstOrNull { it.id == selectedScenarioId }
        ?: holistic.lifeScenarios.first()
    val selectedBranch = holistic.traditionBranches.firstOrNull { it.id == selectedBranchId }
        ?: holistic.traditionBranches.first()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWide) 1180.dp else 780.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Calm, joyful header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${holistic.firstName} • ${strings.exploreTitleSuffix}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${holistic.lagnaSign} Rising • ${holistic.moonSign} Moon • ${profile?.formattedDate().orEmpty()} • ${profile?.cityName.orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SimpleModeToggleChip(onToggle = onToggleSimpleMode)
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("explore_open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Open Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Pill Navigation
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExploreSection.entries.forEach { sec ->
                        val secLabel = when (sec) {
                            ExploreSection.LIFE_MAP -> strings.exploreTabLifeMap
                            ExploreSection.TIMELINE_GRAPH -> "Timeline & Graph"
                            ExploreSection.SKANDHAS -> strings.exploreTabSkandhas
                            ExploreSection.BODY_NAIL_VASTU -> strings.exploreTabBodyVastu
                            ExploreSection.REMEDIES_LAB -> strings.exploreTabRemedies
                        }
                        FilterChip(
                            selected = section == sec,
                            onClick = { section = sec },
                            label = { Text(secLabel, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("explore_tab_${sec.name.lowercase()}")
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = onOpenNadiStudio,
                        label = { Text(strings.nadiStudioChip, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("open_nadi_studio_chip")
                    )
                }
            }

            when (section) {
                ExploreSection.TIMELINE_GRAPH -> {
                    item(key = "house_timeline_mind_graph") {
                        HouseTimelineMindGraphSection(
                            profile = profile,
                            jyotish = summary.jyotish,
                            isWide = isWide,
                            onAskOracle = onAskOracle
                        )
                    }
                }
                ExploreSection.LIFE_MAP -> {
                    item(key = "explore_shloka_${selectedScenarioId}") {
                        ItihasaShlokaBanner(
                            topic = selectedScenarioId,
                            mahadashaPlanet = summary.jyotish.currentMahadasha,
                            contextNote = "Selected for your ${selectedScenario.title} path (${summary.jyotish.currentMahadasha} Dasha)"
                        )
                    }
                    item {
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                LifeScenarioMindmapCard(
                                    firstName = holistic.firstName,
                                    lagnaSign = holistic.lagnaSign,
                                    scenarios = holistic.lifeScenarios,
                                    selectedId = selectedScenarioId,
                                    onSelect = { selectedScenarioId = it },
                                    modifier = Modifier.weight(1f)
                                )
                                ScenarioInspectorCard(
                                    scenario = selectedScenario,
                                    simpleMode = simpleMode,
                                    onAskOracle = {
                                        onAskOracle("Explain my ${selectedScenario.title} in simple words with remedies, mantras, colors and Lal Kitab tips")
                                    },
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                LifeScenarioMindmapCard(
                                    firstName = holistic.firstName,
                                    lagnaSign = holistic.lagnaSign,
                                    scenarios = holistic.lifeScenarios,
                                    selectedId = selectedScenarioId,
                                    onSelect = { selectedScenarioId = it }
                                )
                                ScenarioInspectorCard(
                                    scenario = selectedScenario,
                                    simpleMode = simpleMode,
                                    onAskOracle = {
                                        onAskOracle("Explain my ${selectedScenario.title} in simple words with remedies, mantras, colors and Lal Kitab tips")
                                    }
                                )
                            }
                        }
                    }

                    // Gentle Constructive Ayurdaya Vitality Callout
                    item {
                        Surface(
                            color = Color(0xFF7BC47F).copy(alpha = 0.10f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFF7BC47F).copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(strings.ayurdayaTitle, style = MaterialTheme.typography.titleSmall, color = Color(0xFF7BC47F))
                                Text(holistic.ayurdayaWellnessNote, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                ExploreSection.SKANDHAS -> {
                    item {
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                SkandhasTreeMindmapCard(
                                    branches = holistic.traditionBranches,
                                    selectedBranchId = selectedBranchId,
                                    onSelectBranch = { selectedBranchId = it },
                                    modifier = Modifier.weight(1.15f)
                                )
                                TraditionLessonCard(
                                    branch = selectedBranch,
                                    onOpenCharts = onOpenCharts,
                                    onOpenNadiStudio = onOpenNadiStudio,
                                    onAskOracle = { onAskOracle("Teach me about ${selectedBranch.title} using my own chart simply") },
                                    modifier = Modifier.weight(0.85f)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SkandhasTreeMindmapCard(
                                    branches = holistic.traditionBranches,
                                    selectedBranchId = selectedBranchId,
                                    onSelectBranch = { selectedBranchId = it }
                                )
                                TraditionLessonCard(
                                    branch = selectedBranch,
                                    onOpenCharts = onOpenCharts,
                                    onOpenNadiStudio = onOpenNadiStudio,
                                    onAskOracle = { onAskOracle("Teach me about ${selectedBranch.title} using my own chart simply") }
                                )
                            }
                        }
                    }
                }

                ExploreSection.BODY_NAIL_VASTU -> {
                    item {
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                BodyChakraMapCard(
                                    zones = holistic.bodyZones,
                                    selectedZoneId = selectedBodyZoneId,
                                    onSelectZone = { selectedBodyZoneId = it },
                                    modifier = Modifier.weight(1f)
                                )
                                VastuCompassMapCard(
                                    zones = holistic.vastuZones,
                                    selectedDirection = selectedVastuDir,
                                    onSelectDirection = { selectedVastuDir = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                BodyChakraMapCard(
                                    zones = holistic.bodyZones,
                                    selectedZoneId = selectedBodyZoneId,
                                    onSelectZone = { selectedBodyZoneId = it }
                                )
                                VastuCompassMapCard(
                                    zones = holistic.vastuZones,
                                    selectedDirection = selectedVastuDir,
                                    onSelectDirection = { selectedVastuDir = it }
                                )
                            }
                        }
                    }

                    // Interactive Nail Science (Nakha Samudrika) Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(strings.nailScienceTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Pick what looks closest to your fingernails for a fun traditional elemental reading & gentle care tips:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Long / Oval", "Square / Broad", "Round / Fan", "Short / Almond").forEach { s ->
                                        FilterChip(selected = nailShape == s, onClick = { nailShape = s }, label = { Text(s, style = MaterialTheme.typography.labelSmall) })
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Soft Pink", "Pale / Light", "Warm Peach").forEach { t ->
                                        FilterChip(selected = nailTint == t, onClick = { nailTint = t }, label = { Text(t, style = MaterialTheme.typography.labelSmall) })
                                    }
                                    listOf("Clear Half-Moons", "Subtle Half-Moons").forEach { m ->
                                        FilterChip(selected = nailLunula == m, onClick = { nailLunula = m }, label = { Text(m, style = MaterialTheme.typography.labelSmall) })
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(nailReading.headline, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(nailReading.personalityHint, style = MaterialTheme.typography.bodySmall)
                                        Text(nailReading.colorAndRemedy, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        Text(nailReading.wellnessCareTip, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                ExploreSection.REMEDIES_LAB -> {
                    // Live Prashna (Horary) Calculator
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                                .testTag("live_prashna_card")
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(strings.prashnaTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Casts a real sky chart for THIS exact minute and location offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("Will this project go well?", "Good time for travel?", "Study or rest today?").forEach { q ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                prashnaInput = q
                                                prashnaResult = HolisticAstrologyEngine.castLivePrashna(q, profile)
                                            },
                                            label = { Text(q, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = prashnaInput,
                                        onValueChange = { prashnaInput = it },
                                        placeholder = { Text("Type any friendly question...") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            prashnaResult = HolisticAstrologyEngine.castLivePrashna(prashnaInput, profile)
                                        },
                                        modifier = Modifier.testTag("cast_prashna_button")
                                    ) {
                                        Text(strings.prashnaCastBtn)
                                    }
                                }
                                prashnaResult?.let { ans ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                "${ans.verdictLabel} • ${ans.favorabilityScore}/100",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(ans.kidAnswer, style = MaterialTheme.typography.bodySmall)
                                            Text("Why: ${ans.whyChartSaysSo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Cast: ${ans.castTimestamp} • Quick Tip: ${ans.simpleRemedy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 7-Day Lucky Color, Planet & Kindness Wheel
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(strings.colorWheelTitle, style = MaterialTheme.typography.titleMedium)
                                holistic.weeklyColors.forEach { d ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(d.hex))
                                        ) {
                                            Text(d.shortDay.take(2), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF10172A))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${d.day} • ${d.planet} — ${d.colors}", style = MaterialTheme.typography.labelLarge)
                                            Text("${d.miniMantra} • ${d.kindDeed}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Lal Kitab Everyday Upays
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("📕 Lal Kitab Simple Household Upays", style = MaterialTheme.typography.titleMedium)
                                holistic.lalKitabTips.forEach { tip ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("${tip.planet} • ${tip.status}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                            Text(tip.practicalUpay, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Jaimini Chara Karakas + Bhrigu Nadi Trines + Swara Sound
                    item {
                        val content = @Composable {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("👑 Jaimini Chara Karakas (Soul Roles)", style = MaterialTheme.typography.titleMedium)
                                    holistic.jaiminiKarakas.forEach { k ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${k.rankName}: ${k.planet}", style = MaterialTheme.typography.labelLarge)
                                                Text(k.meaning, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text("${k.signName.take(3)} ${String.format(java.util.Locale.US, "%.1f", k.degreeInSign)}°", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                }
                            }
                        }
                        if (isWide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Box(modifier = Modifier.weight(1f)) { content() }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    BhriguAndSwaraCards(holistic)
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                content()
                                BhriguAndSwaraCards(holistic)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BhriguAndSwaraCards(holistic: HolisticAstrologyEngine.HolisticSnapshot) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🍃 Bhrigu Nadi Elemental Trines", style = MaterialTheme.typography.titleMedium)
            holistic.bhriguTrines.forEach { tr ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${tr.name} (${tr.housesLabel})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = if (tr.planetsInTrine.isEmpty()) "No planets — open flexible potential" else "Planets: ${tr.planetsInTrine.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(tr.plainMeaning, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(com.nitinjugal.sutraveda.engine.LocalAppStrings.current.swaraTitle, style = MaterialTheme.typography.titleMedium)
            Text("Today (${holistic.swaraGuide.weekday}): ${holistic.swaraGuide.activeSwara}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text("Best for: ${holistic.swaraGuide.bestFor}", style = MaterialTheme.typography.bodySmall)
            Text("Your Nakshatra seed sounds (Aksharas): ${holistic.swaraGuide.nakshatraSyllable}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            Text(holistic.swaraGuide.soundPractice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ScenarioInspectorCard(
    scenario: HolisticAstrologyEngine.LifeScenarioNode,
    simpleMode: Boolean,
    onAskOracle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(scenario.accentHex)
    val r = scenario.remedy
    val strings = com.nitinjugal.sutraveda.engine.LocalAppStrings.current

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .testTag("scenario_inspector_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Text(scenario.emoji, fontSize = 24.sp)
                    Column {
                        Text(scenario.title, style = MaterialTheme.typography.titleMedium)
                        Text("${scenario.band} • ${scenario.houseTag}", style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                }
                Surface(color = accent.copy(alpha = 0.18f), shape = RoundedCornerShape(10.dp)) {
                    Text("${scenario.score}/100", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
            }

            LinearProgressIndicator(
                progress = { (scenario.score / 100f).coerceIn(0.05f, 1f) },
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
            )

            Surface(color = accent.copy(alpha = 0.11f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${strings.simpleIdeaPrefix}: ${scenario.kidLine}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Text(strings.whatWillHappen, style = MaterialTheme.typography.labelLarge, color = accent)
            Text(scenario.whatWillHappen, style = MaterialTheme.typography.bodySmall)

            Text(strings.whyChartShows, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            Text(scenario.whyItIsSo, style = MaterialTheme.typography.bodySmall)

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("${strings.howToBoostPrefix} ${r.planetRuler})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            RemedyLine(strings.remedyMantra, "${r.mantraSanskrit}\n${r.mantraPronunciation} — ${r.mantraMeaning} (${r.bestDayAndCount})")
            RemedyLine(strings.remedyGem, "${r.primaryGemstone} (or safe Upa-ratna: ${r.budgetSubstitute}). ${r.gemWearingTip}")
            RemedyLine(strings.remedyColors, r.luckyColors.joinToString(" • "))
            RemedyLine(strings.remedyLalKitab, r.lalKitabUpay)
            RemedyLine(strings.remedyVastu, r.vastuTip)
            RemedyLine(strings.remedyHabit, r.dailyKindHabit)

            Button(onClick = onAskOracle, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("${strings.askOracleAboutPrefix} ${scenario.shortTitle}")
            }
        }
    }
}

@Composable
private fun RemedyLine(label: String, detail: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TraditionLessonCard(
    branch: HolisticAstrologyEngine.TraditionBranch,
    onOpenCharts: () -> Unit,
    onOpenNadiStudio: () -> Unit,
    onAskOracle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(branch.pillar.colorHex)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(branch.emoji, fontSize = 26.sp)
                Column {
                    Text(branch.title, style = MaterialTheme.typography.titleMedium)
                    Text("${branch.pillar.title} Pillar • ${branch.subtitle}", style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
            Text("What is it?", style = MaterialTheme.typography.labelLarge, color = accent)
            Text(branch.kidWhatIsIt, style = MaterialTheme.typography.bodySmall)

            Surface(color = accent.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Live From Your Chart", style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
                    Text(branch.liveChartInsight, style = MaterialTheme.typography.bodySmall)
                }
            }

            Text("Try This Today", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            Text(branch.tryThisToday, style = MaterialTheme.typography.bodySmall)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAskOracle, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Explain Simply")
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = if (branch.id == "nadi") onOpenNadiStudio else onOpenCharts,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (branch.id == "nadi") "Open Nadi D150" else "Open Charts")
                }
            }
        }
    }
}
