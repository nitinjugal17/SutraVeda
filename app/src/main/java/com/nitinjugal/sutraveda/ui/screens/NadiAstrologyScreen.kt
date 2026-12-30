package com.nitinjugal.sutraveda.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nitinjugal.sutraveda.engine.NadiAstrologyEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CircleMemberSnapshot
import com.nitinjugal.sutraveda.model.JyotishReport

private enum class NadiTab(val label: String) {
    D150("D150 Amshas"),
    BNN("Bhrigu Nandi"),
    EVENTS("Stellar Events"),
    KANDAMS("16 Kandams & Thumb"),
    DOSHA("Nadi Dosha (27★)")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NadiAstrologyDialog(
    profile: BirthProfile?,
    jyotish: JyotishReport,
    circleMembers: List<CircleMemberSnapshot>,
    onAskOracle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val report = remember(profile?.signatureKey(), jyotish.lagnaDegree, jyotish.currentMahadasha) {
        NadiAstrologyEngine.analyze(profile, jyotish)
    }
    val strings = com.nitinjugal.sutraveda.engine.LocalAppStrings.current

    var activeTab by rememberSaveable { mutableStateOf(NadiTab.D150) }
    var amshaQuery by rememberSaveable { mutableStateOf("") }
    var selectedThumbId by rememberSaveable { mutableStateOf("shankha") }
    var isMaleThumb by rememberSaveable { mutableStateOf(true) }
    var showSpecialKandamsOnly by rememberSaveable { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize().testTag("nadi_astrology_screen")
        ) {
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1080.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_nadi_button")) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Nadi Studio")
                        }
                        Column {
                            Text(strings.nadiTitle, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${profile?.fullName ?: "Active Chart"} • ${report.lagnaAmsha.amshaName} (#${report.lagnaAmsha.amshaNumber}/150) • ${report.birthNadiGroup} (${report.birthAyurvedicDosha})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onAskOracle("Give me my detailed Nadi Astrology reading including D150 Nadi Amsha, Bhrigu Nandi Nadi trines, and top Kandam guidance")
                            onDismiss()
                        }
                    ) {
                        Icon(Icons.Filled.Forum, contentDescription = "Ask Oracle about Nadi", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                // Sub-tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1080.dp)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NadiTab.entries.forEach { tab ->
                        val simple = com.nitinjugal.sutraveda.engine.LocalSimpleMode.current
                        val nadiLabel = if (simple) when (tab) {
                            NadiTab.D150 -> "D150 (150 Life Slices)"
                            NadiTab.BNN -> "Bhrigu Nandi (Stories)"
                            NadiTab.EVENTS -> "Stellar Events (Dates)"
                            NadiTab.KANDAMS -> "16 Chapters & Thumb"
                            NadiTab.DOSHA -> "Partner Match (Nadi)"
                        } else when (tab) {
                            NadiTab.D150 -> strings.nadiTabD150
                            NadiTab.BNN -> strings.nadiTabBnn
                            NadiTab.EVENTS -> strings.nadiTabEvents
                            NadiTab.KANDAMS -> strings.nadiTabKandams
                            NadiTab.DOSHA -> strings.nadiTabDosha
                        }
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(nadiLabel, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("nadi_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 1080.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "nadi_shloka_banner") {
                        ItihasaShlokaBanner(
                            topic = "nadi",
                            mahadashaPlanet = jyotish.currentMahadasha,
                            contextNote = "Matched to ${report.lagnaAmsha.amshaName} (#${report.lagnaAmsha.amshaNumber}) & ${report.birthNadiGroup}"
                        )
                    }
                    item(key = "nadi_simple_guide") {
                        PlainTermsCard(
                            title = "Nadi Guide (Simple Terms)",
                            items = listOf(
                                "D150 Amsha" to "1 of 150 tiny 12-minute life slices",
                                "Poorva / Uttara" to "First 6' vs second 6' of the slice",
                                "Bhrigu Nandi (BNN)" to "Reads planets linking in 1–5–9 trines",
                                "Kandams" to "16 palm-leaf life chapters (career, love, etc.)",
                                "Adi / Madhya / Antya" to "Vata / Pitta / Kapha energy group"
                            )
                        )
                    }
                    when (activeTab) {
                        NadiTab.D150 -> {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "Lagna Nadi Amsha: ${report.lagnaAmsha.amshaName} (#${report.lagnaAmsha.amshaNumber} of 150)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            "${report.lagnaAmsha.signName} ${String.format(java.util.Locale.US, "%.2f", report.lagnaAmsha.degreeInSign)}° • ${report.lagnaAmsha.modality} • ${report.lagnaAmsha.bhagaHalf}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            "Deva Keralam / Chandra Kala Nadi splits each 30° sign into 150 slots of 12' (300 Poorva/Uttara halves of 6'). Chara runs 1→150, Sthira 150→1, Dwiswabhava 15°→30° as 76→150 then 0°→15° as 1→75.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            items(report.planetAmshas, key = { it.body }) { a ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${a.body} → ${a.amshaName} (#${a.amshaNumber})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text("${a.signName} ${String.format(java.util.Locale.US, "%.2f", a.degreeInSign)}° • ${a.bhagaHalf} • ${a.subRangeLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f), shape = RoundedCornerShape(8.dp)) {
                                            Text(a.modality.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }
                                }
                            }
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Complete 150 Nadi Amsha Dictionary (Deva Keralam)", style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(
                                        value = amshaQuery,
                                        onValueChange = { amshaQuery = it },
                                        placeholder = { Text("Search name or # (e.g. Vasudha, 76, Shiva)...") },
                                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    val filtered = NadiAstrologyEngine.NADI_AMSHA_NAMES_150.mapIndexed { idx, name -> (idx + 1) to name }
                                        .filter { (num, name) ->
                                            amshaQuery.isBlank() ||
                                                name.contains(amshaQuery, ignoreCase = true) ||
                                                num.toString() == amshaQuery.trim()
                                        }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        filtered.take(60).forEach { (num, name) ->
                                            val isHit = num == report.lagnaAmsha.amshaNumber
                                            Surface(
                                                color = if (isHit) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "#$num $name",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isHit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (filtered.size > 60) {
                                        Text("Showing first 60 of ${filtered.size} — type a name or number to filter.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        NadiTab.BNN -> {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Bhrigu Nandi Nadi (R.G. Rao): Reads planets as living Karakas (Jupiter = Self/Jeeva, Saturn = Career/Karma) merged by 1–5–9 elemental trines in degree order, flanked by 2nd (future/support) & 12th (past/root). Retrograde planets link backward into the prior sign.",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            items(report.bnnTrines, key = { it.element }) { t ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("${t.element} • ${t.signsLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(t.directionLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        Text(
                                            if (t.orderedPlanets.isEmpty()) "No planets in this elemental trine." else "Degree Sequence: ${t.orderedPlanets.joinToString(" → ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                        t.retrogradeLinks.forEach { Text("↩ $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary) }
                                        t.keyCombinations.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                    }
                                }
                            }
                            item {
                                Text("2nd & 12th Kartari Enclosures (Karakas)", style = MaterialTheme.typography.titleMedium)
                            }
                            items(report.bnnEnclosures, key = { it.planet }) { enc ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${enc.planet} — ${enc.karakaRole} (${enc.signName} ${String.format(java.util.Locale.US, "%.1f", enc.degreeInSign)}°)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                        Text("Behind (12th): ${enc.behind12thPlanets.ifEmpty { listOf("empty") }.joinToString(", ")}  •  Ahead (2nd): ${enc.ahead2ndPlanets.ifEmpty { listOf("empty") }.joinToString(", ")}", style = MaterialTheme.typography.labelSmall)
                                        enc.retrogradePrevSignNote?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary) }
                                    }
                                }
                            }
                            item {
                                Text("Jupiter 12y & Saturn 30y Life Progression", style = MaterialTheme.typography.titleMedium)
                            }
                            items(report.bnnCycles, key = { it.ageRange }) { cyc ->
                                Surface(
                                    color = if (cyc.isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, if (cyc.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            "${cyc.ageRange} • ${cyc.cycleName}" + if (cyc.isCurrent) " ★ NOW" else "",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (cyc.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text("Activates ${cyc.activatedSign} trine • Triggered: ${cyc.triggeredPlanets.ifEmpty { listOf("gentle flow") }.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        Text(cyc.theme, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        NadiTab.EVENTS -> {
                            item {
                                Text(
                                    "Nakshatra Nadi 12-House Combinations — Active ${jyotish.currentMahadasha}–${jyotish.currentAntardasha} Star Chain",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            items(report.nakshatraNadiEvents, key = { it.eventName }) { ev ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("${ev.emoji} ${ev.eventName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${ev.score}/100 • ${ev.verdict}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                        }
                                        LinearProgressIndicator(
                                            progress = { (ev.score / 100f).coerceIn(0.05f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                                        )
                                        Text(
                                            "Support Formula: ${ev.requiredHouses.joinToString("-")} (hits: ${ev.activeSupportHits.ifEmpty { listOf("—") }.joinToString(",")})  •  Obstruction: ${ev.obstacleHouses.joinToString("-")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(ev.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        NadiTab.KANDAMS -> {
                            // Thumbprint Taxonomy (Angushta Rekha)
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text("Thumbprint Index (108 Angushta Categories)", style = MaterialTheme.typography.titleMedium)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(selected = isMaleThumb, onClick = { isMaleThumb = true }, label = { Text("Right Thumb (Men • Surya)") })
                                            FilterChip(selected = !isMaleThumb, onClick = { isMaleThumb = false }, label = { Text("Left Thumb (Women • Chandra)") })
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            report.thumbprintFamilies.forEach { fam ->
                                                FilterChip(
                                                    selected = selectedThumbId == fam.id,
                                                    onClick = { selectedThumbId = fam.id },
                                                    label = { Text(fam.name, style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }
                                        val picked = report.thumbprintFamilies.firstOrNull { it.id == selectedThumbId } ?: report.thumbprintFamilies.first()
                                        Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text("${picked.name} — ${picked.englishPattern} (${picked.categoryRange})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                                Text(picked.symbolicMeaning, style = MaterialTheme.typography.bodySmall)
                                                Text("Archive Note: ${picked.archiveGuidance}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                                            Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.secondary)
                                            Text(report.transparencyNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }

                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = !showSpecialKandamsOnly, onClick = { showSpecialKandamsOnly = false }, label = { Text("All 16 Kandams") })
                                    FilterChip(selected = showSpecialKandamsOnly, onClick = { showSpecialKandamsOnly = true }, label = { Text("Remedial (13–16)") })
                                }
                            }

                            val visibleKandams = if (showSpecialKandamsOnly) report.kandams16.filter { it.number >= 13 } else report.kandams16
                            items(visibleKandams, key = { it.number }) { k ->
                                Surface(
                                    color = if (k.number >= 13) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Kandam ${k.number}: ${k.title} (${k.tamilSanskritTag})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(k.traditionalScope, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(k.liveInsight, style = MaterialTheme.typography.bodySmall)
                                        Text("Parihara / Tip: ${k.gentleRemedy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }

                        NadiTab.DOSHA -> {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Your Birth Nadi: ${report.birthNadiGroup} (${report.birthAyurvedicDosha})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                                        Text("Nakshatra: ${jyotish.janmaNakshatra} P${jyotish.janmaPada} • Moon: ${jyotish.moonSign}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            if (circleMembers.isEmpty()) {
                                item {
                                    Text(
                                        "Add spouse, family, or friends in Profile → People & Circle to automatically check Nadi Koota (8/8 pts) & Muhurtha Chintamani cancellations!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                items(circleMembers, key = { it.profile.id }) { m ->
                                    val res = remember(jyotish.janmaNakshatra, m.profile.signatureKey()) {
                                        NadiAstrologyEngine.checkNadiCompatibility(jyotish, m.profile.fullName, m.jyotish)
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("${res.memberName} (${m.profile.relationship})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text("${res.pointsOutOf8}/8 pts", style = MaterialTheme.typography.labelLarge, color = if (res.pointsOutOf8 == 8) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary)
                                            }
                                            Text("${res.primaryNakshatra} (${res.primaryNadi}) vs ${res.memberNakshatra} (${res.memberNadi})", style = MaterialTheme.typography.labelSmall)
                                            Text(res.verdictText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            item {
                                Text("Complete 27-Nakshatra Adi / Madhya / Antya Table", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                NadiGroupCard("Adi Nadi (Vata)", NadiAstrologyEngine.ADI_NAKSHATRAS.toList(), jyotish.janmaNakshatra)
                                Spacer(Modifier.height(8.dp))
                                NadiGroupCard("Madhya Nadi (Pitta)", NadiAstrologyEngine.MADHYA_NAKSHATRAS.toList(), jyotish.janmaNakshatra)
                                Spacer(Modifier.height(8.dp))
                                NadiGroupCard("Antya Nadi (Kapha)", NadiAstrologyEngine.ANTYA_NAKSHATRAS.toList(), jyotish.janmaNakshatra)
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
private fun NadiGroupCard(title: String, stars: List<String>, activeStar: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("$title (${stars.size} stars)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                stars.forEach { star ->
                    val hit = activeStar.contains(star, ignoreCase = true)
                    Surface(
                        color = if (hit) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (hit) "★ $star" else star,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (hit) FontWeight.Bold else FontWeight.Normal,
                            color = if (hit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
