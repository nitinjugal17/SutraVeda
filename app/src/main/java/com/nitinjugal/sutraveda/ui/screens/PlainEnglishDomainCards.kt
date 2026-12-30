package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nitinjugal.sutraveda.engine.PhotoQualityReport
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.FaceReport
import com.nitinjugal.sutraveda.model.NumerologyReport
import com.nitinjugal.sutraveda.model.PalmReport
import kotlin.math.roundToInt

private val CHALDEAN_VALUE_MAP = mapOf(
    'A' to 1, 'I' to 1, 'J' to 1, 'Q' to 1, 'Y' to 1,
    'B' to 2, 'K' to 2, 'R' to 2,
    'C' to 3, 'G' to 3, 'L' to 3, 'S' to 3,
    'D' to 4, 'M' to 4, 'T' to 4,
    'E' to 5, 'H' to 5, 'N' to 5, 'X' to 5,
    'U' to 6, 'V' to 6, 'W' to 6,
    'O' to 7, 'Z' to 7,
    'F' to 8, 'P' to 8
)

private data class LuckyGuideInfo(
    val days: String,
    val colors: String,
    val friends: String,
    val superpower: String
)

private fun luckyGuideForMoolank(moolank: Int): LuckyGuideInfo = when (moolank) {
    1 -> LuckyGuideInfo("Sunday, Monday", "Gold, Warm Orange, White", "1, 2, 3, 5, 9", "Original thinking & calm leadership")
    2 -> LuckyGuideInfo("Monday, Friday", "Pearl White, Cream, Soft Green", "1, 2, 3, 5", "Empathy, diplomacy & intuition")
    3 -> LuckyGuideInfo("Thursday, Tuesday", "Yellow, Saffron, Peach", "1, 2, 3, 5, 9", "Teaching, wisdom & cheerful clarity")
    4 -> LuckyGuideInfo("Saturday, Sunday", "Electric Blue, Grey, Khaki", "1, 5, 6, 7", "Practical innovation & steady planning")
    5 -> LuckyGuideInfo("Wednesday, Friday", "Emerald Green, Mint, Light Grey", "1, 2, 3, 5, 6", "Adaptability, speech & business sense")
    6 -> LuckyGuideInfo("Friday, Wednesday", "Soft Pink, Sky Blue, Ivory", "1, 5, 6, 7", "Harmony, creativity & warm relationships")
    7 -> LuckyGuideInfo("Monday, Thursday", "Sea Green, Cream, Pastel Yellow", "1, 2, 4, 6", "Deep research, insight & spiritual focus")
    8 -> LuckyGuideInfo("Saturday, Wednesday", "Navy Blue, Charcoal, Deep Teal", "3, 5, 6, 7", "Endurance, fairness & big-picture building")
    else -> LuckyGuideInfo("Tuesday, Thursday", "Coral Red, Terracotta, Gold", "1, 2, 3, 5, 9", "Courage, protection & inspiring energy")
}

private fun reduceSteps(n: Int): String {
    if (n in 1..9) return "$n"
    var cur = n
    val steps = mutableListOf(cur.toString())
    while (cur > 9) {
        val digits = cur.toString().map { it.digitToInt() }
        val next = digits.sum()
        steps.add("${digits.joinToString("+")} = $next")
        cur = next
    }
    return steps.joinToString(" → ")
}

/**
 * Friendly plain-English breakdown for Anka (Numerology) showing exact math proof,
 * letter-by-letter Chaldean name values, everyday lucky tips, and Lo Shu basics.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnkaPlainEnglishGuideCard(
    report: NumerologyReport,
    profile: BirthProfile?,
    modifier: Modifier = Modifier
) {
    val lucky = remember(report.moolank) { luckyGuideForMoolank(report.moolank) }
    val dayProof = remember(profile, report.moolank) {
        profile?.let { "Day ${it.day} → ${reduceSteps(it.day)}" } ?: "Birth day → ${report.moolank}"
    }
    val dobProof = remember(profile, report.bhagyank) {
        if (profile != null) {
            val allDigits = "${profile.day}${profile.month}${profile.year}".map { it.digitToInt() }
            val sum = allDigits.sum()
            "${allDigits.joinToString("+")} = $sum → ${reduceSteps(sum)}"
        } else {
            "All birth-date digits summed → ${report.bhagyank}"
        }
    }
    val letterBreakdown = remember(profile) {
        profile?.fullName
            ?.uppercase()
            ?.filter { it in CHALDEAN_VALUE_MAP }
            ?.take(18)
            ?.map { ch -> ch to (CHALDEAN_VALUE_MAP[ch] ?: 0) }
            .orEmpty()
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text("Numerology Made Simple", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Plain-English meanings & exact step-by-step math",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Friendly takeaway cards
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Driver Number (Moolank ${report.moolank}) — How You Act Daily",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Ruled by ${report.moolankRuler}. ${report.moolankTrait}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Math proof: $dayProof",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Life Path (Bhagyank ${report.bhagyank}) — Your Long-Term Direction",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Ruled by ${report.bhagyankRuler}. ${report.bhagyankTrait}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Math proof: $dobProof",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (letterBreakdown.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "How Your Name Adds Up (${report.chaldeanTotal} → Root ${report.chaldeanSingle})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            letterBreakdown.forEach { (letter, value) ->
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "$letter=$value",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Each letter carries a classic Anka sound vibration (1–8). Total = ${report.chaldeanTotal}, reduced to ${report.chaldeanSingle}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Everyday Lucky Guide
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Everyday Lucky Guide (for Moolank ${report.moolank})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Text("• Lucky Days: ${lucky.days}", style = MaterialTheme.typography.bodySmall)
                    Text("• Helpful Colors: ${lucky.colors}", style = MaterialTheme.typography.bodySmall)
                    Text("• Friendly Numbers: ${lucky.friends}", style = MaterialTheme.typography.bodySmall)
                    Text("• Core Strength: ${lucky.superpower}", style = MaterialTheme.typography.bodySmall)
                }
            }

            // Simple Lo Shu legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LegendChip("Complete", "All 3 digits present", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                LegendChip("Partial", "2 of 3 present", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                LegendChip("Missing", "Room to grow", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LegendChip(
    title: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Live lighting/sharpness badge + 4-step capture checklist for accurate Palm & Face photos.
 */
@Composable
fun PhotoQualityBadgeAndGuide(
    isPalm: Boolean,
    quality: PhotoQualityReport,
    modifier: Modifier = Modifier
) {
    val accent = when {
        !quality.hasPhoto -> MaterialTheme.colorScheme.primary
        quality.isGood -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.tertiary
    }
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when {
                            !quality.hasPhoto -> Icons.Filled.CenterFocusStrong
                            quality.isGood -> Icons.Filled.CheckCircle
                            else -> Icons.Filled.WarningAmber
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = quality.headline,
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (quality.hasPhoto) {
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${quality.scorePct}% Quality",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Text(
                text = quality.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (quality.hasPhoto) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Light: ${quality.brightnessAvg}/255",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Clarity: ${quality.clarityScore}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!isPalm) {
                        Text(
                            text = "Balance: ${quality.lightingBalancePct}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isPalm) "Best Palm Photo Checklist:" else "Best Face Photo Checklist:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                quality.tips.forEach { tip ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Easy-to-understand Palmistry guide explaining hand element, every mount in everyday language,
 * and what the four major palm lines mean.
 */
@Composable
fun PalmPlainEnglishGuideCard(
    report: PalmReport,
    modifier: Modifier = Modifier
) {
    val (elementTitle, elementDesc) = remember(report.handElement) {
        when (report.handElement) {
            "Earth" -> "Earth Hand — Practical & Grounded" to "Square palm with shorter fingers. You learn best by doing, stay dependable under pressure, and excel at turning plans into real, lasting results."
            "Air" -> "Air Hand — Curious & Communicative" to "Square palm with longer fingers. You thrive on ideas, strategy, writing, technology, and connecting different people or concepts."
            "Fire" -> "Fire Hand — Energetic & Bold" to "Longer palm with shorter fingers. You bring spark, enthusiasm, and fast action. Leadership and creative ventures energize you."
            else -> "Water Hand — Intuitive & Creative" to "Longer palm with longer fingers. You read subtle moods effortlessly and shine in caregiving, design, counseling, or imaginative work."
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.PanTool, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Column {
                    Text("Your Palm in Plain English", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (report.hasImage) "Read from your uploaded palm photo" else "Estimated from hand sliders — upload a photo for a real scan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(elementTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(elementDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            Text("What Each Mount (Raised Pad) Means", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                report.mounts.forEach { m ->
                    val meaning = when (m.name) {
                        "Jupiter" -> "Under index finger • Leadership, ambition & desire to guide."
                        "Saturn" -> "Under middle finger • Discipline, patience & long-term focus."
                        "Sun" -> "Under ring finger • Creativity, confidence & natural charm."
                        "Mercury" -> "Under pinky • Speech, business sense & quick wit."
                        "Venus" -> "Base of thumb • Warmth, love for beauty & family loyalty."
                        else -> "Lower outer palm • Imagination, intuition & love of travel."
                    }
                    val level = when {
                        m.score >= 0.72f -> "Strong"
                        m.score >= 0.56f -> "Balanced"
                        else -> "Gentle"
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.name} (${m.planet})", style = MaterialTheme.typography.labelLarge)
                                Text(meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "$level • ${(m.score * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (m.name == report.dominantMount) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.TipsAndUpdates, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(15.dp))
                        Text("Quick Line Cheat Sheet", style = MaterialTheme.typography.labelLarge)
                    }
                    Text("• Heart Line = emotional warmth & relationship style", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• Head Line = decision-making & problem-solving style", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• Life Line = stamina, vitality & major life shifts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• Fate Line = career direction & sense of purpose", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * Easy-to-understand Face Reading card with a visual stacked 3-zone comparison bar
 * (You vs Ideal 33/33/33%) and friendly explanations of Symmetry & Harmony.
 */
@Composable
fun FacePlainEnglishGuideCard(
    report: FaceReport,
    modifier: Modifier = Modifier
) {
    val uPct = (report.upperThirdRatio * 100f).roundToInt()
    val mPct = (report.middleThirdRatio * 100f).roundToInt()
    val lPct = (100 - uPct - mPct).coerceIn(10, 70)

    val (styleTitle, styleDesc) = remember(report.faceArchetype) {
        when {
            report.faceArchetype.contains("Balanced") -> "Balanced Communicator" to "Your three face zones sit very close to an even 33% / 33% / 33% split. You naturally blend planning, action, and practical follow-through."
            report.faceArchetype.contains("Scholar") -> "Thinker & Strategist (Upper Zone Leads)" to "Your forehead zone stands out most, reflecting curiosity, planning ability, strong memory, and love for understanding how things work."
            report.faceArchetype.contains("Leader") -> "Action-Oriented Leader (Middle Zone Leads)" to "Your eyes, cheekbones, and nose zone stand out most, highlighting confidence, social presence, drive, and decisive leadership."
            else -> "Grounded Builder (Lower Zone Leads)" to "Your lips, chin, and jaw zone lead, showing steady endurance, determination, practical values, and loyal follow-through."
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Face, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Column {
                    Text("Your Face Reading in Plain English", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (report.hasImage) "Measured from your uploaded face photo" else "Estimated from sliders — upload a straight front photo for real scoring",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(styleTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(styleDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            // Visual stacked comparison bar: You vs Ideal 33/33/33%
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Your 3 Face Zones vs Balanced Ideal (33% each)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(uPct.coerceAtLeast(10).toFloat())
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$uPct%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(mPct.coerceAtLeast(10).toFloat())
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.secondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$mPct%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondary, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(lPct.coerceAtLeast(10).toFloat())
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.tertiary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$lPct%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiary, fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                ) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)))
                    Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)))
                    Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)))
                }
                Text(
                    text = "Top bar = You • Thin bar = Ideal 33% / 33% / 33%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZoneDeltaPill("Upper", "Thinking", uPct, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    ZoneDeltaPill("Middle", "Action", mPct, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                    ZoneDeltaPill("Lower", "Willpower", lPct, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                }
            }

            // Friendly explanation of Symmetry & Golden Harmony
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "What Symmetry (${String.format(java.util.Locale.US, "%.1f", report.symmetryScore)}%) & Harmony (${String.format(java.util.Locale.US, "%.1f", report.goldenRatioHarmony)}%) Mean",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "Every real human face has gentle left-right differences — that's what makes expressions warm and unique. Symmetry checks lighting & feature balance across 6 zones. Golden Harmony measures how closely your 3 zones match equal thirds.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { (report.goldenRatioHarmony / 100f).coerceIn(0.1f, 1f) },
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoneDeltaPill(
    label: String,
    theme: String,
    pct: Int,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val diff = pct - 33
    val deltaText = when {
        diff > 0 -> "+$diff% vs ideal"
        diff < 0 -> "$diff% vs ideal"
        else -> "Exact ideal"
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
            Text(theme, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(deltaText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
