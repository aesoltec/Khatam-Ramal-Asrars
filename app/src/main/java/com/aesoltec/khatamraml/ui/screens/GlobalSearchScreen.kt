package com.aesoltec.khatamraml.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.khatamraml.data.CourseKnowledgeIndex
import com.aesoltec.khatamraml.data.KnowledgeExcerpt
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.geomancy.ExpertAnalysisEngine
import com.aesoltec.khatamraml.ui.AiViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GlobalSearchScreen(
    viewModel: AiViewModel,
    modifier: Modifier = Modifier
) {
    val notationModel by viewModel.notationModel.collectAsStateWithLifecycle()
    val corpusStats by viewModel.corpusStats.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var selectedBook by remember { mutableStateOf<ManuscriptId?>(null) }
    var showComparator by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<KnowledgeExcerpt>>(emptyList()) }
    var authorComparisons by remember {
        mutableStateOf<List<Pair<ManuscriptId, KnowledgeExcerpt?>>>(emptyList())
    }
    var isSearching by remember { mutableStateOf(false) }

    val quickSuggestions = listOf("Tontigui 1211", "Kalalaw 1122", "Solomana 1221", "M7 voleur", "Ḍamīr", "Duel", "Saraka")

    LaunchedEffect(query, selectedBook, showComparator, notationModel) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            results = emptyList()
            authorComparisons = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        withContext(Dispatchers.IO) {
            val preferred = selectedBook?.let { setOf(it) } ?: emptySet()
            val hits = CourseKnowledgeIndex.shared.search(
                query = trimmed,
                topK = 24,
                preferredManuscripts = preferred,
                notationModel = notationModel
            ).let { list ->
                if (selectedBook != null) list.filter { it.citation.manuscriptId == selectedBook }
                else list
            }
            val comps = if (showComparator) {
                ExpertAnalysisEngine.compareAuthorsForQuery(trimmed, CourseKnowledgeIndex.shared, notationModel)
            } else emptyList()
            results = hits
            authorComparisons = comps
        }
        isSearching = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("global_search_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Input
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("global_search_input"),
            placeholder = { Text("Nom ouest-africain, arabe, code (1211), maison (M7)…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Effacer la recherche")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        // Filter bar: Comparator toggle + Book chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = showComparator,
                onClick = { showComparator = !showComparator },
                label = { Text("Comparer les auteurs") },
                leadingIcon = { Icon(Icons.Default.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("search_comparator_toggle")
            )
            FilterChip(
                selected = selectedBook == null,
                onClick = { selectedBook = null },
                label = { Text("Tous (${corpusStats.manuscriptCount})") },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            )
            listOf(
                ManuscriptId.BULUGH,
                ManuscriptId.FALK,
                ManuscriptId.MADAAN,
                ManuscriptId.KASSIBO,
                ManuscriptId.QAWL_JAMI,
                ManuscriptId.MANBA_USUL,
                ManuscriptId.KHATAM,
                ManuscriptId.AIDE_GEOMANCIE
            ).forEach { ms ->
                FilterChip(
                    selected = selectedBook == ms,
                    onClick = { selectedBook = if (selectedBook == ms) null else ms },
                    label = { Text(ms.shortLabel.substringBefore(" (")) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        // Quick suggestions when query is empty
        if (query.isBlank()) {
            Text(
                text = "Index actif : ${corpusStats.manuscriptCount} manuscrits • ${corpusStats.pageCount} pages traduites",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickSuggestions.forEach { chip ->
                    AssistChip(
                        onClick = { query = chip },
                        label = { Text(chip) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
        }

        if (isSearching) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (showComparator && authorComparisons.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Comparateur d’auteurs — « $query »",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            authorComparisons.forEach { (ms, excerpt) ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = excerpt != null) {
                                            excerpt?.let {
                                                viewModel.openCourseReference(
                                                    it.citation.manuscriptId,
                                                    it.citation.pdfPage
                                                )
                                            }
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                                text = ms.titleFr,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (excerpt != null) {
                                                Text(
                                                    text = "p. ${excerpt.citation.printedPage.ifBlank { excerpt.citation.pdfPage.toString() }}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Text(
                                            text = excerpt?.snippet ?: "Aucun passage correspondant trouvé dans cet ouvrage.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (excerpt != null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (query.trim().length >= 2 && results.isEmpty() && !isSearching) {
                item {
                    Text(
                        text = "Aucun extrait trouvé pour « $query ». Essayez un nom ouest-africain (Sedjou, Tontigui, Kalalaw, Solomana), un code binaire ou une maison (M1–M16).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            }

            items(results, key = { "${it.citation.manuscriptId}_${it.citation.pdfPage}_${it.hashCode()}" }) { item ->
                val highlightTokens = CourseKnowledgeIndex.tokenize(CourseKnowledgeIndex.normalizeText(query))
                val primaryColor = MaterialTheme.colorScheme.primary
                val annotatedSnippet = remember(item.snippet, query, primaryColor) {
                    buildAnnotatedString {
                        append(item.snippet)
                        val lower = item.snippet.lowercase()
                        highlightTokens.filter { it.length >= 3 }.forEach { tok ->
                            var startIdx = lower.indexOf(tok)
                            while (startIdx >= 0) {
                                addStyle(
                                    SpanStyle(fontWeight = FontWeight.Bold, color = primaryColor),
                                    startIdx,
                                    (startIdx + tok.length).coerceAtMost(item.snippet.length)
                                )
                                startIdx = lower.indexOf(tok, startIdx + tok.length)
                            }
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.openCourseReference(item.citation.manuscriptId, item.citation.pdfPage)
                        }
                        .testTag("search_result_${item.citation.manuscriptId.name}_${item.citation.pdfPage}"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = item.citation.shortBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.toggleBookmark(
                                        itemType = "PAGE",
                                        itemKey = "${item.citation.manuscriptId.name}_${item.citation.pdfPage}",
                                        titleFr = item.citation.frenchTitle,
                                        subtitle = item.citation.shortBadge,
                                        manuscriptId = item.citation.manuscriptId.name,
                                        pdfPage = item.citation.pdfPage
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkBorder,
                                    contentDescription = "Marquer cette page",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = item.citation.frenchTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = annotatedSnippet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
