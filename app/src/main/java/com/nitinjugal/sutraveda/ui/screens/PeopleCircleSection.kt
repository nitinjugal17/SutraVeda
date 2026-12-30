package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nitinjugal.sutraveda.data.CachedCalculationEntity
import com.nitinjugal.sutraveda.model.AnalysisFocus
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CircleOverviewReport
import com.nitinjugal.sutraveda.model.CityOption
import com.nitinjugal.sutraveda.model.PairRelationshipReport
import com.nitinjugal.sutraveda.model.RelationshipType

/**
 * Compact strip confirming offline Room SQLite storage counts for profiles and cached charts.
 */
@Composable
fun RoomDatabaseStatusStrip(
    profileCount: Int,
    cachedCount: Int,
    knowledgeCount: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .testTag("room_db_status_strip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Storage,
                contentDescription = "Janma Patrika Vault",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = com.nitinjugal.sutraveda.engine.LocalAppStrings.current.vaultTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "$profileCount chart${if (profileCount == 1) "" else "s"} • $cachedCount prepared • $knowledgeCount Shastra verses",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Persisted locally",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PeopleCircleCard(
    allProfiles: List<BirthProfile>,
    cachedCalculations: List<CachedCalculationEntity>,
    circleOverview: CircleOverviewReport?,
    activeRelationshipReport: PairRelationshipReport?,
    citySearchResults: List<CityOption>,
    isSearchingCities: Boolean,
    onSearchCities: (String) -> Unit,
    onSaveMember: (BirthProfile) -> Unit,
    onSwitchPrimary: (Long) -> Unit,
    onDeleteMember: (Long) -> Unit,
    onAnalyzePair: (Long, AnalysisFocus?) -> Unit,
    onDismissAnalysis: () -> Unit,
    onAskOracleAboutCircle: (String, Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var editingProfile by remember { mutableStateOf<BirthProfile?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingDeleteProfile by remember { mutableStateOf<BirthProfile?>(null) }

    val cacheById = remember(cachedCalculations) { cachedCalculations.associateBy { it.profileId } }
    val pairByMemberId = remember(circleOverview) {
        circleOverview?.pairReports?.associateBy { it.memberProfile.id }.orEmpty()
    }
    val visibleProfiles = remember(allProfiles, selectedCategory) {
        when (selectedCategory) {
            "All" -> allProfiles
            else -> allProfiles.filter { it.relationshipCategory == selectedCategory }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .testTag("people_circle_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Group,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(com.nitinjugal.sutraveda.engine.LocalAppStrings.current.circleTitle, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = com.nitinjugal.sutraveda.engine.LocalAppStrings.current.circleSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = {
                        editingProfile = null
                        showAddDialog = true
                    },
                    modifier = Modifier.testTag("add_member_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(com.nitinjugal.sutraveda.engine.LocalAppStrings.current.addBtn)
                }
            }

            // Whole-Circle Family & Career Synergy Summary
            if (circleOverview != null && circleOverview.totalMembers > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            circleOverview.familyHarmonyScore?.let { fam ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                                            Text("Family Index", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text("$fam / 100", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                            circleOverview.careerTeamScore?.let { work ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Filled.WorkOutline, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                            Text("Team Synergy", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text("$work / 100", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = { onAskOracleAboutCircle("Give my complete family prediction and household harmony", null) },
                                modifier = Modifier.testTag("ask_oracle_family_button")
                            ) {
                                Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Family Reading")
                            }
                            OutlinedButton(
                                onClick = { onAskOracleAboutCircle("Analyze my career synergy with colleagues and team", null) },
                                modifier = Modifier.testTag("ask_oracle_team_button")
                            ) {
                                Icon(Icons.Filled.WorkOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Team & Career")
                            }
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Add your spouse, parents, kids, siblings, friends, colleagues, manager, or co-founder. Once saved offline here, the Oracle automatically factors them into family, relationship, and career readings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Category filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RelationshipType.CATEGORIES.forEach { cat ->
                    val s = com.nitinjugal.sutraveda.engine.LocalAppStrings.current
                    val catLabel = when (cat) {
                        "All" -> s.allLabel
                        "Family" -> s.catFamily
                        "Career / Work" -> s.catWork
                        "Social" -> s.catSocial
                        else -> cat
                    }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(catLabel, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("circle_cat_${cat.lowercase().replace(" / ", "_").replace(" ", "_")}")
                    )
                }
            }

            // Saved profile rows
            visibleProfiles.forEach { p ->
                val cache = cacheById[p.id]
                val pair = pairByMemberId[p.id]
                Surface(
                    color = if (p.isPrimary) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (p.isPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .testTag("circle_member_${p.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (p.isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer)
                            ) {
                                Text(
                                    text = p.fullName.trim().split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifBlank { "S" },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (p.isPrimary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = p.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (p.isPrimary) {
                                        CircleTinyPill(com.nitinjugal.sutraveda.engine.LocalAppStrings.current.activeLabel, MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Text(
                                    text = "${p.relationship} • ${p.formattedDate()} • ${p.cityName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (cache != null) {
                                    Text(
                                        text = "${com.nitinjugal.sutraveda.engine.LocalAppStrings.current.savedPrefix}: ${cache.lagnaSign} Lagna • ${cache.moonSign} Moon • M${cache.moolank}/B${cache.bhagyank}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (p.notes.isNotBlank()) {
                                    Text(
                                        text = p.notes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            pair?.let {
                                CircleTinyPill("${it.overallScore}/100", if (it.overallScore >= 76) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!p.isPrimary) {
                                    OutlinedButton(
                                        onClick = { onAnalyzePair(p.id, null) },
                                        modifier = Modifier.testTag("analyze_member_${p.id}")
                                    ) {
                                        Text("Analyze", style = MaterialTheme.typography.labelMedium)
                                    }
                                    TextButton(
                                        onClick = { onSwitchPrimary(p.id) },
                                        modifier = Modifier.testTag("set_primary_${p.id}")
                                    ) {
                                        Text("Set Active", style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    TextButton(
                                        onClick = { onAskOracleAboutCircle("Give my full 4-science reading", null) }
                                    ) {
                                        Text(com.nitinjugal.sutraveda.engine.LocalAppStrings.current.askOracleBtn, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        editingProfile = p
                                        showAddDialog = true
                                    },
                                    modifier = Modifier.testTag("edit_member_${p.id}")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit ${p.fullName}", modifier = Modifier.size(18.dp))
                                }
                                if (allProfiles.size > 1) {
                                    IconButton(
                                        onClick = { pendingDeleteProfile = p },
                                        modifier = Modifier.testTag("delete_member_${p.id}")
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${p.fullName}", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditMemberDialog(
            initial = editingProfile,
            citySearchResults = citySearchResults,
            isSearchingCities = isSearchingCities,
            onSearchCities = onSearchCities,
            onDismiss = { showAddDialog = false },
            onSave = { built ->
                onSaveMember(built)
                showAddDialog = false
            }
        )
    }

    pendingDeleteProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProfile = null },
            title = { Text("Remove ${target.fullName}?") },
            text = { Text("This removes their birth chart and readings from your device's Patrika Vault.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteMember(target.id)
                    pendingDeleteProfile = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProfile = null }) { Text("Cancel") }
            }
        )
    }

    activeRelationshipReport?.let { report ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissAnalysis,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            RelationshipAnalysisSheetContent(
                report = report,
                onSelectFocus = { focus -> onAnalyzePair(report.memberProfile.id, focus) },
                onAskOracle = {
                    onAskOracleAboutCircle(
                        "Analyze my ${report.focus.label.lowercase()} compatibility with ${report.memberProfile.fullName}",
                        report.memberProfile.id
                    )
                    onDismissAnalysis()
                }
            )
        }
    }
}

@Composable
private fun AddEditMemberDialog(
    initial: BirthProfile?,
    citySearchResults: List<CityOption>,
    isSearchingCities: Boolean,
    onSearchCities: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (BirthProfile) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.fullName ?: "") }
    var selectedRel by remember(initial) {
        mutableStateOf(
            if (initial?.isPrimary == true) RelationshipType.SELF
            else RelationshipType.fromLabel(initial?.relationship ?: RelationshipType.SPOUSE.label)
        )
    }
    var year by remember(initial) { mutableStateOf(initial?.year?.toString() ?: "1995") }
    var month by remember(initial) { mutableStateOf(initial?.month?.toString() ?: "6") }
    var day by remember(initial) { mutableStateOf(initial?.day?.toString() ?: "12") }
    var hour by remember(initial) { mutableStateOf(initial?.hour?.toString() ?: "9") }
    var minute by remember(initial) { mutableStateOf(initial?.minute?.toString() ?: "30") }
    var tzText by remember(initial) { mutableStateOf(initial?.timezoneOffsetHours?.toString() ?: "5.5") }
    var cityName by remember(initial) { mutableStateOf(initial?.cityName ?: "New Delhi") }
    var latText by remember(initial) { mutableStateOf(initial?.latitude?.toString() ?: "28.6139") }
    var lonText by remember(initial) { mutableStateOf(initial?.longitude?.toString() ?: "77.2090") }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }
    var showCityPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Circle Member" else "Edit ${initial.fullName}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_name_input")
                )

                if (initial?.isPrimary != true) {
                    Text("Relationship", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RelationshipType.MEMBER_OPTIONS.forEach { rel ->
                            FilterChip(
                                selected = selectedRel == rel,
                                onClick = { selectedRel = rel },
                                label = { Text(rel.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text(
                        text = "${selectedRel.category} • ${selectedRel.shortDescription}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = year,
                        onValueChange = { year = it.filter(Char::isDigit).take(4) },
                        label = { Text("Year") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = month,
                        onValueChange = { month = it.filter(Char::isDigit).take(2) },
                        label = { Text("Mo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = day,
                        onValueChange = { day = it.filter(Char::isDigit).take(2) },
                        label = { Text("Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = hour,
                        onValueChange = { hour = it.filter(Char::isDigit).take(2) },
                        label = { Text("Hr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minute,
                        onValueChange = { minute = it.filter(Char::isDigit).take(2) },
                        label = { Text("Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tzText,
                        onValueChange = { tzText = it },
                        label = { Text("UTC") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedButton(
                    onClick = { showCityPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(cityName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Note (optional, e.g., Product Lead)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val built = BirthProfile(
                        id = initial?.id ?: 0L,
                        fullName = name.trim().ifBlank { selectedRel.label },
                        year = (year.toIntOrNull() ?: 1995).coerceIn(1900, 2100),
                        month = (month.toIntOrNull() ?: 6).coerceIn(1, 12),
                        day = (day.toIntOrNull() ?: 12).coerceIn(1, 31),
                        hour = (hour.toIntOrNull() ?: 9).coerceIn(0, 23),
                        minute = (minute.toIntOrNull() ?: 30).coerceIn(0, 59),
                        timezoneOffsetHours = (tzText.toDoubleOrNull() ?: 5.5).coerceIn(-12.0, 14.0),
                        latitude = (latText.toDoubleOrNull() ?: 28.6139).coerceIn(-66.0, 66.0),
                        longitude = (lonText.toDoubleOrNull() ?: 77.2090).coerceIn(-180.0, 180.0),
                        cityName = cityName.ifBlank { "Custom" },
                        relationship = selectedRel.label,
                        relationshipCategory = selectedRel.category,
                        notes = notes.trim(),
                        isPrimary = initial?.isPrimary ?: false
                    )
                    onSave(built)
                },
                modifier = Modifier.testTag("save_member_dialog_button")
            ) {
                Text(if (initial == null) "Save Member" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showCityPicker) {
        CityMapPickerDialog(
            initialCity = cityName,
            initialLat = latText.toDoubleOrNull() ?: 28.6139,
            initialLon = lonText.toDoubleOrNull() ?: 77.2090,
            initialTz = tzText.toDoubleOrNull() ?: 5.5,
            cityResults = citySearchResults,
            isSearching = isSearchingCities,
            onSearchQueryChange = onSearchCities,
            onSelectLocation = { city ->
                cityName = city.name
                latText = String.format(java.util.Locale.US, "%.4f", city.latitude)
                lonText = String.format(java.util.Locale.US, "%.4f", city.longitude)
                tzText = city.timezoneOffsetHours.toString()
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun RelationshipAnalysisSheetContent(
    report: PairRelationshipReport,
    onSelectFocus: (AnalysisFocus) -> Unit,
    onAskOracle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${report.primaryProfile.fullName.substringBefore(' ')} & ${report.memberProfile.fullName.substringBefore(' ')}",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "${report.relationshipType.label} • ${report.harmonyBand}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "${report.overallScore}/100",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Focus selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnalysisFocus.entries.forEach { f ->
                FilterChip(
                    selected = report.focus == f,
                    onClick = { onSelectFocus(f) },
                    label = { Text(f.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Text(report.headline, style = MaterialTheme.typography.bodyMedium)

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("${report.primaryProfile.fullName}: ${report.primarySummaryLine}", style = MaterialTheme.typography.labelSmall)
                Text("${report.memberProfile.fullName}: ${report.memberSummaryLine}", style = MaterialTheme.typography.labelSmall)
                Text("Bhakoot: ${report.bhakootLabel} • Tara: ${report.taraName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Text("Numerology: ${report.numerologySynergyLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        Text("Synergy Breakdown", style = MaterialTheme.typography.titleSmall)
        report.subScores.forEach { s ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.label, style = MaterialTheme.typography.labelMedium)
                    Text("${s.score}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                LinearProgressIndicator(
                    progress = { (s.score / 100f).coerceIn(0.05f, 1f) },
                    color = if (s.score >= 80) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                )
                Text(s.insight, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Strengths", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
        report.strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }

        Text("Career & Collaboration", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(report.careerCollaborationTip, style = MaterialTheme.typography.bodySmall)

        Text("Family & Personal Connection", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(report.familyDynamicsTip, style = MaterialTheme.typography.bodySmall)

        Text("Shared Dasha Timing", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(report.sharedTimingSummary, style = MaterialTheme.typography.bodySmall)

        if (report.watchOutsAndTips.isNotEmpty()) {
            Text("Watch-Outs & Tips", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.tertiary)
            report.watchOutsAndTips.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        }

        Button(
            onClick = onAskOracle,
            modifier = Modifier.fillMaxWidth().testTag("ask_oracle_about_pair_button")
        ) {
            Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ask Oracle About Us")
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun CircleTinyPill(text: String, color: Color) {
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
