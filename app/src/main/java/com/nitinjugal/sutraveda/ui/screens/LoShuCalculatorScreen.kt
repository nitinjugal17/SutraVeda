package com.nitinjugal.sutraveda.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nitinjugal.sutraveda.engine.LoShuAnalysisEngine
import com.nitinjugal.sutraveda.engine.LoShuPlaneAnalysis
import com.nitinjugal.sutraveda.model.BirthProfile

private enum class PlaneOverlayMode(val label: String) {
    COMPLETE("Complete"),
    MISSING("Missing"),
    ALL("All Arrows"),
    NONE("Grid Only")
}

private enum class PlaneFilter(val label: String) {
    ALL("All 8"),
    MISSING("Missing"),
    PARTIAL("Partial"),
    COMPLETE("Complete")
}

@Composable
fun LoShuCalculatorScreen(
    initialProfile: BirthProfile?,
    onDismiss: () -> Unit
) {
    val defaultName = initialProfile?.fullName ?: "Arjun Sharma"
    val defaultDay = initialProfile?.day ?: 15
    val defaultMonth = initialProfile?.month ?: 8
    val defaultYear = initialProfile?.year ?: 1994
    val profileKey = initialProfile?.signatureKey()

    var nameInput by remember(profileKey) { mutableStateOf(defaultName) }
    var dayInput by remember(profileKey) { mutableStateOf(defaultDay.toString()) }
    var monthInput by remember(profileKey) { mutableStateOf(defaultMonth.toString()) }
    var yearInput by remember(profileKey) { mutableStateOf(defaultYear.toString()) }
    var isMale by remember { mutableStateOf(true) }
    var includeKua by remember { mutableStateOf(false) }

    var overlayMode by remember { mutableStateOf(PlaneOverlayMode.COMPLETE) }
    var planeFilter by remember { mutableStateOf(PlaneFilter.ALL) }
    var selectedDigit by remember { mutableIntStateOf(5) }

    val dayVal = (dayInput.toIntOrNull() ?: defaultDay).coerceIn(1, 31)
    val monthVal = (monthInput.toIntOrNull() ?: defaultMonth).coerceIn(1, 12)
    val yearVal = (yearInput.toIntOrNull() ?: defaultYear).coerceIn(1900, 2100)

    val analysis = remember(nameInput, dayVal, monthVal, yearVal, isMale, includeKua) {
        LoShuAnalysisEngine.calculate(
            fullName = nameInput,
            day = dayVal,
            month = monthVal,
            year = yearVal,
            isMale = isMale,
            includeKuaInGrid = includeKua
        )
    }

    val selectedCell = analysis.cells.firstOrNull { it.digit == selectedDigit } ?: analysis.cells.first()
    val filteredPlanes = remember(analysis.planes, planeFilter) {
        when (planeFilter) {
            PlaneFilter.ALL -> analysis.planes
            PlaneFilter.MISSING -> analysis.planes.filter { it.status == "Missing" }
            PlaneFilter.PARTIAL -> analysis.planes.filter { it.status == "Partial" }
            PlaneFilter.COMPLETE -> analysis.planes.filter { it.status == "Complete" }
        }
    }

    val gold = MaterialTheme.colorScheme.primary
    val teal = MaterialTheme.colorScheme.secondary
    val accent = MaterialTheme.colorScheme.tertiary

    BackHandler { onDismiss() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.GridView, contentDescription = null, tint = gold, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Lo Shu 3×3 Calculator", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "Missing plane analysis • Kua • Classical remedies",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_loshu_screen_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Lo Shu calculator")
                    }
                }

                // 1. Live Calculator Input Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Birth Date Input", style = MaterialTheme.typography.titleMedium)
                            TextButton(
                                onClick = {
                                    nameInput = defaultName
                                    dayInput = defaultDay.toString()
                                    monthInput = defaultMonth.toString()
                                    yearInput = defaultYear.toString()
                                },
                                modifier = Modifier.testTag("loshu_reset_profile_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Active Profile")
                            }
                        }

                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Name (Label)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("loshu_name_input")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = dayInput,
                                onValueChange = { dayInput = it.filter(Char::isDigit).take(2) },
                                label = { Text("Day") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("loshu_day_input")
                            )
                            OutlinedTextField(
                                value = monthInput,
                                onValueChange = { monthInput = it.filter(Char::isDigit).take(2) },
                                label = { Text("Month") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("loshu_month_input")
                            )
                            OutlinedTextField(
                                value = yearInput,
                                onValueChange = { yearInput = it.filter(Char::isDigit).take(4) },
                                label = { Text("Year") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("loshu_year_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = isMale,
                                    onClick = { isMale = true },
                                    label = { Text("Male Kua") },
                                    modifier = Modifier.testTag("loshu_kua_male_chip")
                                )
                                FilterChip(
                                    selected = !isMale,
                                    onClick = { isMale = false },
                                    label = { Text("Female Kua") },
                                    modifier = Modifier.testTag("loshu_kua_female_chip")
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Add Kua", style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.width(4.dp))
                                Switch(
                                    checked = includeKua,
                                    onCheckedChange = { includeKua = it },
                                    modifier = Modifier.testTag("loshu_include_kua_switch")
                                )
                            }
                        }
                    }
                }

                // 2. Step-by-Step Formula Summary Strip
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatPillCard("Driver", "${analysis.moolank}", "Moolank", Modifier.weight(1f))
                    StatPillCard("Conductor", "${analysis.bhagyank}", "Bhagyank", Modifier.weight(1f))
                    StatPillCard("Kua", "${analysis.kua.kuaNumber}", analysis.kua.group.substringBefore(" "), Modifier.weight(1f))
                    StatPillCard("Grid", "${analysis.completenessPct}%", "${9 - analysis.missingDigits.size}/9 filled", Modifier.weight(1f))
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "DOB ${analysis.dobFormatted} → Digits [${analysis.rawDigits.joinToString(", ")}]",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = gold
                        )
                        Text("• Driver (Moolank): ${analysis.driverFormula}", style = MaterialTheme.typography.bodySmall)
                        Text("• Conductor (Bhagyank): ${analysis.conductorFormula}", style = MaterialTheme.typography.bodySmall)
                        Text("• ${analysis.includedExtrasNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // 3. Interactive Lo Shu 3x3 Magic Square with Live Plane Lines
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, gold.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Magic Square (Tap any cell)", style = MaterialTheme.typography.titleLarge)
                            Text("Sum = 15", style = MaterialTheme.typography.labelSmall, color = teal)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PlaneOverlayMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = overlayMode == mode,
                                    onClick = { overlayMode = mode },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("loshu_overlay_${mode.name.lowercase()}")
                                )
                            }
                        }

                        val activeLines = remember(analysis.planes, overlayMode) {
                            when (overlayMode) {
                                PlaneOverlayMode.COMPLETE -> analysis.planes.filter { it.status == "Complete" }
                                PlaneOverlayMode.MISSING -> analysis.planes.filter { it.status == "Missing" }
                                PlaneOverlayMode.ALL -> analysis.planes
                                PlaneOverlayMode.NONE -> emptyList()
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(294.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LoShuAnalysisEngine.GRID_LAYOUT.forEach { rowDigits ->
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowDigits.forEach { digit ->
                                            val cell = analysis.cells.first { it.digit == digit }
                                            val isSelected = selectedDigit == digit
                                            val bg = when {
                                                cell.frequency >= 2 -> MaterialTheme.colorScheme.primaryContainer
                                                cell.frequency == 1 -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                                            }
                                            val borderColor = when {
                                                isSelected -> gold
                                                cell.frequency >= 1 -> teal.copy(alpha = 0.55f)
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            }
                                            Surface(
                                                color = bg,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxSize()
                                                    .border(if (isSelected) 2.5.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                                                    .clickable { selectedDigit = digit }
                                                    .testTag("loshu_cell_$digit")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "$digit",
                                                            fontSize = 10.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        Text(
                                                            text = cell.element,
                                                            fontSize = 9.sp,
                                                            color = if (cell.frequency > 0) teal else accent
                                                        )
                                                    }
                                                    Text(
                                                        text = if (cell.frequency > 0) digit.toString().repeat(cell.frequency.coerceAtMost(4)) else "—",
                                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (cell.frequency > 0) gold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = if (cell.frequency > 0) "×${cell.frequency} • ${cell.planet.substringBefore(" ")}"
                                                        else "Missing",
                                                        fontSize = 10.sp,
                                                        color = if (cell.frequency > 0) MaterialTheme.colorScheme.onSurface
                                                        else accent,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Live Plane Connector Lines Canvas Overlay
                            if (activeLines.isNotEmpty()) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    fun cellCenter(digit: Int): Offset {
                                        val c = analysis.cells.first { it.digit == digit }
                                        val colCenter = (c.col + 0.5f) / 3f * size.width
                                        val rowCenter = (c.row + 0.5f) / 3f * size.height
                                        return Offset(colCenter, rowCenter)
                                    }
                                    activeLines.forEach { plane ->
                                        val p0 = cellCenter(plane.numbers.first())
                                        val p2 = cellCenter(plane.numbers.last())
                                        val color = when (plane.status) {
                                            "Complete" -> teal.copy(alpha = 0.72f)
                                            "Partial" -> gold.copy(alpha = 0.42f)
                                            else -> accent.copy(alpha = 0.65f)
                                        }
                                        val effect = when (plane.status) {
                                            "Complete" -> null
                                            "Partial" -> PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                                            else -> PathEffect.dashPathEffect(floatArrayOf(6f, 10f))
                                        }
                                        drawLine(
                                            color = color,
                                            start = p0,
                                            end = p2,
                                            strokeWidth = if (plane.status == "Complete") 7f else 4f,
                                            cap = StrokeCap.Round,
                                            pathEffect = effect
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Selected Cell Deep Inspection & Targeted Remedy
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Digit ${selectedCell.digit} • ${selectedCell.planet}",
                                style = MaterialTheme.typography.titleLarge,
                                color = gold
                            )
                            Surface(
                                color = when (selectedCell.presenceLabel) {
                                    "Missing" -> MaterialTheme.colorScheme.tertiaryContainer
                                    "Balanced" -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${selectedCell.presenceLabel} (×${selectedCell.frequency})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "${selectedCell.element} Element • ${selectedCell.direction} Direction",
                            style = MaterialTheme.typography.labelMedium,
                            color = teal
                        )
                        Text(selectedCell.coreMeaning, style = MaterialTheme.typography.bodyMedium)
                        Text(selectedCell.repetitionNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Balancing Suggestions for #${selectedCell.digit}", style = MaterialTheme.typography.titleSmall, color = gold)
                                Text("• Habit: ${selectedCell.habitRemedy}", style = MaterialTheme.typography.bodySmall)
                                Text("• Color: ${selectedCell.colorHint}", style = MaterialTheme.typography.bodySmall)
                                Text("• Focus: ${selectedCell.mantraOrFocus}", style = MaterialTheme.typography.bodySmall)
                                Text("• Accent: ${selectedCell.crystalAlternative}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // 5. Five-Element Balance Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Five-Element Balance", style = MaterialTheme.typography.titleLarge)
                        analysis.elementBalances.forEach { el ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${el.element} (${el.digits.joinToString(",")})",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1.3f)
                                )
                                LinearProgressIndicator(
                                    progress = { (el.count / 4f).coerceIn(0.04f, 1f) },
                                    color = when (el.status) {
                                        "Deficient" -> accent
                                        "Strong" -> gold
                                        else -> teal
                                    },
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${el.count} • ${el.status}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 6. Missing & Completed Plane Analysis (All 8 Arrows)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("8-Plane & Missing Arrow Analysis", style = MaterialTheme.typography.titleLarge)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PlaneFilter.entries.forEach { pf ->
                                FilterChip(
                                    selected = planeFilter == pf,
                                    onClick = { planeFilter = pf },
                                    label = { Text(pf.label) },
                                    modifier = Modifier.testTag("loshu_plane_filter_${pf.name.lowercase()}")
                                )
                            }
                        }
                        if (filteredPlanes.isEmpty()) {
                            Text(
                                text = "No planes fall under '${planeFilter.label}' for this birth date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            filteredPlanes.forEach { plane ->
                                PlaneAnalysisRow(plane = plane, gold = gold, teal = teal, accent = accent)
                            }
                        }
                    }
                }

                // 7. Prioritized Remedial Plan for Missing Digits
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.SelfImprovement, contentDescription = null, tint = teal, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Missing Number Remedies", style = MaterialTheme.typography.titleLarge)
                        }
                        if (analysis.missingDigits.isEmpty()) {
                            Text(
                                text = "All 9 numbers are present in your Lo Shu grid! Focus on keeping repeated numbers balanced and calm.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = teal
                            )
                        } else {
                            Text(
                                text = "Missing digits: ${analysis.missingDigits.joinToString(", ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                            analysis.missingDigits.forEach { d ->
                                val c = analysis.cells.first { it.digit == d }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Missing $d • ${c.planet}", style = MaterialTheme.typography.titleSmall, color = gold)
                                            Text("${c.element} / ${c.direction}", style = MaterialTheme.typography.labelSmall, color = teal)
                                        }
                                        Text(c.habitRemedy, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = "Color: ${c.colorHint} • Accent: ${c.crystalAlternative}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. Kua Number & Auspicious Directions
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Explore, contentDescription = null, tint = gold, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Kua Number ${analysis.kua.kuaNumber} • ${analysis.kua.group}", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(analysis.kua.formulaStep, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Element: ${analysis.kua.element} • Auspicious Directions: ${analysis.kua.luckyDirections.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = teal
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loshu_done_button")
                ) {
                    Text("Done")
                }

                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun PlaneAnalysisRow(
    plane: LoShuPlaneAnalysis,
    gold: Color,
    teal: Color,
    accent: Color
) {
    val badgeColor = when (plane.status) {
        "Complete" -> teal
        "Partial" -> gold
        else -> accent
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${plane.name} (${plane.numbers.joinToString("-")})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("${plane.status} • ${plane.axisType}", style = MaterialTheme.typography.labelSmall, color = badgeColor)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                plane.numbers.forEach { n ->
                    val hasIt = n in plane.presentDigits
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (hasIt) teal.copy(alpha = 0.25f) else accent.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = "$n",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (hasIt) teal else accent
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (plane.missingDigits.isEmpty()) "All active" else "Missing: ${plane.missingDigits.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
            Text(
                text = if (plane.status == "Complete") plane.coreMeaning else plane.missingImpact,
                style = MaterialTheme.typography.bodySmall
            )
            if (plane.status != "Complete") {
                Text(
                    text = "Remedy: ${plane.balancingAction}",
                    style = MaterialTheme.typography.labelSmall,
                    color = gold
                )
            }
        }
    }
}
