package com.nitinjugal.sutraveda.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.data.KnowledgeChunkEntity
import com.nitinjugal.sutraveda.engine.ItihasaShlokaEngine
import com.nitinjugal.sutraveda.model.DomainType
import com.nitinjugal.sutraveda.model.RagCitation

@Composable
fun LibraryScreen(
    chunks: List<KnowledgeChunkEntity>,
    searchResults: List<RagCitation>,
    routedQueries: List<com.nitinjugal.sutraveda.model.RoutedQueryItem> = emptyList(),
    mahadashaPlanet: String = "",
    freshShloka: ItihasaShlokaEngine.ShlokaEntry? = null,
    isFetchingShloka: Boolean = false,
    onFetchFreshShloka: () -> Unit = {},
    onSearch: (String, String?) -> Unit,
    onImportBook: (Uri, String, String, String, String) -> Unit,
    onDeleteChunk: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = com.nitinjugal.sutraveda.engine.LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var domainFilter by remember { mutableStateOf<String?>(null) }
    var epicFilter by rememberSaveable { mutableStateOf("All") }
    var showShlokaReader by rememberSaveable { mutableStateOf(true) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importDomain by remember { mutableStateOf(DomainType.JYOTISH.id) }
    var importAyanamsha by remember { mutableStateOf("Lahiri / Chitrapaksha") }
    var importChartSystem by remember { mutableStateOf("Sidereal Whole-Sign") }

    // Zero-permission Storage Access Framework file picker for local .txt / .md Shastra books
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var displayName = "Imported Text"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(idx) ?: displayName
                }
            }
            onImportBook(uri, importDomain, displayName, importAyanamsha, importChartSystem)
        }
    }

    val filteredChunks = remember(chunks, domainFilter) {
        if (domainFilter == null) chunks else chunks.filter { it.domain == domainFilter }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.libraryTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${chunks.size} ${strings.librarySubtitleSuffix}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = { showImportDialog = true },
                modifier = Modifier.testTag("import_kb_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_import_kb),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(strings.importBtn)
            }
        }

        // Semantic/TF-IDF Search Box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.length >= 2) onSearch(it, domainFilter)
                },
                placeholder = { Text(strings.searchPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("library_search_input")
            )
            Button(
                onClick = { onSearch(query, domainFilter) },
                enabled = query.isNotBlank(),
                modifier = Modifier.testTag("library_search_button")
            ) {
                Text(strings.searchBtn)
            }
        }

        // Domain Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = domainFilter == null,
                onClick = {
                    domainFilter = null
                    if (query.isNotBlank()) onSearch(query, null)
                },
                label = { Text("${strings.allLabel} (${chunks.size})") },
                modifier = Modifier.testTag("kb_filter_all")
            )
            DomainType.entries.forEach { d ->
                val count = chunks.count { it.domain == d.id }
                val dLabel = when (d) {
                    DomainType.JYOTISH -> strings.domainJyotish
                    DomainType.NUMEROLOGY -> strings.domainAnka
                    DomainType.PALMISTRY -> strings.domainPalm
                    DomainType.FACE_READING -> strings.domainFace
                }
                FilterChip(
                    selected = domainFilter == d.id,
                    onClick = {
                        domainFilter = d.id
                        if (query.isNotBlank()) onSearch(query, d.id)
                    },
                    label = { Text("$dLabel ($count)") },
                    modifier = Modifier.testTag("kb_filter_${d.id}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "library_itihasa_banner") {
                ItihasaShlokaBanner(
                    topic = domainFilter ?: "dharma",
                    mahadashaPlanet = mahadashaPlanet,
                    contextNote = "Mahābhārata & Vālmīki Rāmāyaṇa • Tap refresh for a new verse"
                )
            }
            item(key = "library_itihasa_reader") {
                val epics = listOf("All", "Mahabharata", "Ramayana", "Vedic Mangala")
                val shownShlokas = remember(epicFilter) {
                    if (epicFilter == "All") ItihasaShlokaEngine.ALL_SHLOKAS
                    else ItihasaShlokaEngine.ALL_SHLOKAS.filter { it.epic == epicFilter }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                        .testTag("itihasa_reader_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = strings.shlokaReaderTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${ItihasaShlokaEngine.ALL_SHLOKAS.size} ${strings.shlokaReaderSubtitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showShlokaReader = !showShlokaReader },
                                modifier = Modifier.testTag("toggle_shloka_reader")
                            ) {
                                Icon(
                                    imageVector = if (showShlokaReader) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (showShlokaReader) "Collapse shloka reader" else "Expand shloka reader"
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onFetchFreshShloka,
                                enabled = !isFetchingShloka,
                                modifier = Modifier.testTag("fetch_fresh_gita_button")
                            ) {
                                if (isFetchingShloka) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (isFetchingShloka) strings.fetchingLabel else strings.fetchFreshGitaBtn)
                            }
                        }

                        if (freshShloka != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .testTag("fresh_shloka_card")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = freshShloka.sourceTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = freshShloka.devanagari,
                                        style = MaterialTheme.typography.titleSmall.copy(lineHeight = 22.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (freshShloka.transliteration.isNotBlank()) {
                                        Text(
                                            text = freshShloka.transliteration,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = freshShloka.meaning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "✨ ${freshShloka.lifeLesson}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }

                        if (showShlokaReader) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                epics.forEach { epic ->
                                    val label = when (epic) {
                                        "All" -> strings.allLabel
                                        "Mahabharata" -> strings.epicMahabharata
                                        "Ramayana" -> strings.epicRamayana
                                        else -> strings.epicVedic
                                    }
                                    FilterChip(
                                        selected = epicFilter == epic,
                                        onClick = { epicFilter = epic },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("epic_filter_${epic.lowercase().replace(" ", "_")}")
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                shownShlokas.forEach { s ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(11.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = s.sourceTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = s.devanagari,
                                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = ItihasaShlokaEngine.meaningFor(s, com.nitinjugal.sutraveda.engine.LocalShowHindiShlokaMeaning.current),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "✨ ${s.lifeLesson}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (query.isNotBlank() && searchResults.isNotEmpty()) {
                item {
                    Text(
                        text = strings.matchingPassages,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                items(searchResults, key = { "hit_${it.id}_${it.domain}" }) { hit ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = hit.sourceTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${(hit.score * 100).toInt()}% match",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(hit.snippet, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "${hit.ayanamsha} • ${hit.chartSystem} • ${hit.sourceDataset}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(6.dp)) }
            }

            if (routedQueries.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strings.activeTopics, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            routedQueries.forEach { rq ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${ItihasaShlokaEngine.friendlyJyotishaLabel(rq.domain)}: \"${rq.query}\"",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = strings.sacredRulebooks,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(filteredChunks, key = { it.id }) { chunk ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = chunk.sourceTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (chunk.isUserImported) {
                                IconButton(
                                    onClick = { onDeleteChunk(chunk.id) },
                                    modifier = Modifier.testTag("delete_chunk_${chunk.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_item),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = chunk.folderPath,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = chunk.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${chunk.ayanamsha} • ${chunk.chartSystem}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${chunk.sourceDataset} • ${chunk.tags}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(strings.importDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Add .txt, .md, or classical QA collections. Tag tradition details so Sidereal and Tropical rules never mix:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("Domain", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DomainType.entries.forEach { d ->
                            FilterChip(
                                selected = importDomain == d.id,
                                onClick = { importDomain = d.id },
                                label = { Text(d.shortLabel, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text("Ayanamsha Tag", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Lahiri / Chitrapaksha", "KP / Krishnamurti", "Raman", "Tropical Reference").forEach { ay ->
                            FilterChip(
                                selected = importAyanamsha == ay,
                                onClick = { importAyanamsha = ay },
                                label = { Text(ay.substringBefore(" /"), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text("Chart System Tag", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Sidereal Whole-Sign", "KP Placidus", "Sripati Bhava", "Tropical").forEach { cs ->
                            FilterChip(
                                selected = importChartSystem == cs,
                                onClick = { importChartSystem = cs },
                                label = { Text(cs, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showImportDialog = false
                        docPicker.launch(arrayOf("text/plain", "text/markdown", "application/json", "text/*"))
                    }
                ) {
                    Text(strings.chooseFileBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }
}
