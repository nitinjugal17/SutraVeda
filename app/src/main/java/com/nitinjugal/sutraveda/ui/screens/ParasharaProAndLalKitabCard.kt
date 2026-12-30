package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.nitinjugal.sutraveda.engine.LalKitabEngine
import com.nitinjugal.sutraveda.engine.ParasharaProEngine
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.JyotishReport
import java.util.Locale

private enum class ProStudioTab(val label: String) {
    TIMELINE("Past • Present • Future"),
    SHADBALA("Shadbala & Bhavabala"),
    KARAKAS("Karakas, Avastha & Yogas"),
    LALKITAB("Lal Kitab & Varshphal")
}

/**
 * Parashara's Light / Jagannatha Hora–grade analytical suite + full Lal Kitab system
 * running 100% deterministically offline inside Vedic Vidya Studio.
 */
@Composable
fun ParasharaProAndLalKitabCard(
    profile: BirthProfile?,
    report: JyotishReport,
    modifier: Modifier = Modifier
) {
    val pro = remember(profile?.signatureKey(), report.lagnaDegree, report.currentMahadasha) {
        ParasharaProEngine.analyze(profile, report)
    }
    val lal = remember(profile?.signatureKey(), report.lagnaSignIndex, report.planets.size) {
        LalKitabEngine.analyze(profile, report)
    }
    var activeTab by rememberSaveable { mutableStateOf(ProStudioTab.TIMELINE) }

    val simple = com.nitinjugal.sutraveda.engine.LocalSimpleMode.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
            .testTag("parashara_pro_lalkitab_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text(
                    text = "Parashara Pro & Lal Kitab",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Shadbala • Bhavabala • Shodhya Pinda • Jaimini • Varshphal (Age ${lal.currentAgeYears})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProStudioTab.entries.forEach { tab ->
                    val label = if (simple) when (tab) {
                        ProStudioTab.TIMELINE -> "Past • Present • Future"
                        ProStudioTab.SHADBALA -> "Strength (Shadbala)"
                        ProStudioTab.KARAKAS -> "Roles & Yogas (Karakas)"
                        ProStudioTab.LALKITAB -> "Yearly & Remedies (Lal Kitab)"
                    } else tab.label
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("pro_tab_${tab.name.lowercase()}")
                    )
                }
            }

            when (activeTab) {
                ProStudioTab.TIMELINE -> {
                    PlainTermsCard(
                        title = "Timeline Guide (Simple Terms)",
                        items = listOf(
                            "Mahadasha" to "Long multi-year life chapter",
                            "Antardasha" to "Shorter sub-chapter inside it",
                            "Yogini" to "36-year parallel timing clock"
                        )
                    )
                    TimelineSection("🕰️ Past Chapters (Bhūta)", pro.pastChapters, MaterialTheme.colorScheme.onSurfaceVariant)
                    TimelineSection("✨ Present Chapters (Vartamāna)", pro.presentChapters, MaterialTheme.colorScheme.primary)
                    TimelineSection("🌅 Future Windows (Bhaviṣya)", pro.futureChapters, MaterialTheme.colorScheme.secondary)
                }

                ProStudioTab.SHADBALA -> {
                    PlainTermsCard(
                        title = "Strength Guide (Simple Terms)",
                        items = listOf(
                            "Shadbala" to "6-way planet strength score",
                            "Rupas" to "Strength units (higher = stronger)",
                            "Ishta / Kashta" to "Easy flow vs growth-effort score",
                            "Bhavabala" to "How supported each life area (house) is",
                            "Shodhya Pinda" to "Transit trigger power after reduction"
                        )
                    )
                    Text(
                        text = "6-Fold Planetary Strength (Strongest: ${pro.strongestPlanet})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    pro.shadbala.forEach { s ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${s.rank} ${s.planet} • ${s.verdict}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", s.rupas)} / ${String.format(Locale.US, "%.1f", s.requiredRupas)} Rupas (${String.format(Locale.US, "%.0f", s.ratioPct)}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (s.ratioPct / 160.0).toFloat().coerceIn(0.08f, 1f) },
                                color = when {
                                    s.ratioPct >= 120.0 -> MaterialTheme.colorScheme.secondary
                                    s.ratioPct >= 95.0 -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.tertiary
                                },
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = "Ishta ${String.format(Locale.US, "%.1f", s.ishtaPhala)} • Kashta ${String.format(Locale.US, "%.1f", s.kashtaPhala)} • Dig ${String.format(Locale.US, "%.0f", s.digBala)} • Sthana ${String.format(Locale.US, "%.0f", s.sthanaBala)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Bhavabala (12-House Strength • Peak: H${pro.strongestHouse})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    pro.bhavabala.chunked(3).forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowItems.forEach { b ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text("H${b.house} ${b.signName.take(3)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        Text("${String.format(Locale.US, "%.1f", b.rupas)} R (#${b.rank})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(b.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Ashtakavarga Shodhya Pinda (Trikona Shodhana)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    pro.shodhyaPindas.forEach { sp ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${sp.planet} (raw ${sp.rawTotal})", style = MaterialTheme.typography.labelSmall)
                            Text("Rashi ${sp.rashiPinda} + Graha ${sp.grahaPinda} = ${sp.shodhyaPinda}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                ProStudioTab.KARAKAS -> {
                    PlainTermsCard(
                        title = "Roles, Moods & Yogas Guide",
                        items = listOf(
                            "AK (Atmakaraka)" to "Soul's main lesson planet",
                            "AmK" to "Career & decision planet",
                            "DK" to "Partner / spouse planet",
                            "AL / UL" to "Public image / marriage mirror",
                            "Combust (Asta)" to "Close to Sun's bright glare",
                            "Vakri" to "Backward motion (extra inward focus)",
                            "Vargottama" to "Extra steady (same D1 & D9 sign)",
                            "Sade Sati" to "Saturn's 7.5-yr maturity lesson"
                        )
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Jaimini Key Lagnas: Karakamsa ${pro.karakamsaSign} • AL ${pro.arudhaLagnaSign} • UL ${pro.upapadaLagnaSign}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Sade Sati: ${pro.sadeSatiStatus}", style = MaterialTheme.typography.labelSmall)
                            Text("Kuja Dosha: ${pro.kujaDoshaStatus}", style = MaterialTheme.typography.labelSmall)
                            Text("Kaal Sarp: ${pro.kaalSarpStatus}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text("7 Chara Karakas", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                    pro.charaKarakas.forEach { k ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${k.code} • ${k.role}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            Text("${k.planet} (${k.signName.take(3)} ${String.format(Locale.US, "%.1f", k.degreeInSign)}°)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text("Planetary Avasthas & Combustion", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                    pro.avasthas.forEach { a ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(a.planet, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text(a.lifeCue, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Text("Active Classical Yogas (${pro.proYogas.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                    pro.proYogas.forEach { y ->
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${y.name} • ${y.strength}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                Text(y.explanation, style = MaterialTheme.typography.bodySmall)
                                Text("Tip: ${y.remedyOrTip}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                ProStudioTab.LALKITAB -> {
                    PlainTermsCard(
                        title = "Lal Kitab Guide (Simple Terms)",
                        items = listOf(
                            "Varshphal" to "Yearly birthday chart for your age",
                            "Pakka Ghar" to "Planet's permanent home house",
                            "Teva" to "Overall chart balance pattern",
                            "Sleeping (Soya)" to "Quiet house needing gentle action",
                            "Rin" to "Family kindness / karmic reminder",
                            "Totka / Upay" to "Easy, safe household remedy"
                        )
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Lal Kitab Varshphal • Running Age ${lal.currentAgeYears}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text("Teva: ${lal.tevaType}", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = "Sleeping Houses (Soya): ${if (lal.sleepingHouses.isEmpty()) "None" else lal.sleepingHouses.joinToString(", ") { "H$it" }}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Text("Karmic Debt Checks (Rin)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                    lal.debtsRin.forEach { r ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(r.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text(r.meaning, style = MaterialTheme.typography.bodySmall)
                                Text("Totka / Upay: ${r.upay}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (lal.masnuyiNotes.isNotEmpty()) {
                        Text("Masnuyi (Artificial) Planets", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                        lal.masnuyiNotes.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                    Text("9 Grahas — Natal vs Varshphal & Totka", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                    lal.planetEntries.forEach { e ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${e.planet} • H${e.natalHouse} → Age H${e.varshphalHouse}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text(e.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                Text(e.prediction, style = MaterialTheme.typography.bodySmall)
                                Text("Upay: ${e.totkaUpay}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineSection(
    title: String,
    items: List<ParasharaProEngine.DashaChapterItem>,
    accent: androidx.compose.ui.graphics.Color
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = accent)
        items.forEach { item ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.label} (${item.system})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text(item.dateRange, style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                    item.progressPct?.takeIf { item.phase == "Present" }?.let { pct ->
                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0.05f, 1f) },
                            color = accent,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                        )
                    }
                    Text(item.theme, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
