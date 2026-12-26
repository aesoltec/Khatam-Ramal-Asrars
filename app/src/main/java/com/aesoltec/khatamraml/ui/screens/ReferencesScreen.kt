package com.aesoltec.khatamraml.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.khatamraml.data.CourseReferenceEntry
import com.aesoltec.khatamraml.data.CourseReferencesCatalog
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.data.ReferenceCategory
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.GeomanticShieldTheme
import com.aesoltec.khatamraml.geomancy.LocalAlQawlBookData
import com.aesoltec.khatamraml.geomancy.LocalBulughBookData
import com.aesoltec.khatamraml.geomancy.LocalNotationModel
import com.aesoltec.khatamraml.geomancy.NotationModelResolver
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames
import com.aesoltec.khatamraml.ui.AiViewModel
import com.aesoltec.khatamraml.ui.components.FigurePlateDetailDialog
import com.aesoltec.khatamraml.ui.components.GeomanticShieldBoard

@Composable
fun ReferencesScreen(
    viewModel: AiViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notationMode by viewModel.notationMode.collectAsStateWithLifecycle()
    val activeModel = LocalNotationModel.current

    var catalog by remember { mutableStateOf(CourseReferencesCatalog.curatedEntries()) }
    var isLoadingFull by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        catalog = CourseReferencesCatalog.loadFullCatalog(context)
        isLoadingFull = false
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ReferenceCategory?>(null) }
    var selectedManuscript by remember { mutableStateOf<ManuscriptId?>(null) }
    var expandedIds by remember { mutableStateOf(setOf<String>()) }
    var compareSelection by remember { mutableStateOf<List<CourseReferenceEntry>>(emptyList()) }
    var showCompareDialog by remember { mutableStateOf(false) }
    var inspectedFigure by remember { mutableStateOf<GeomanticFigure?>(null) }
    var selectedPreviewEntry by remember { mutableStateOf<CourseReferenceEntry?>(null) }

    val availableManuscripts = remember(catalog) {
        catalog.map { it.manuscriptId }.distinct()
    }

    val filteredEntries = remember(catalog, searchQuery, selectedCategory, selectedManuscript, activeModel) {
        val q = searchQuery.trim().lowercase()
        catalog.filter { entry ->
            val catOk = selectedCategory == null || entry.category == selectedCategory
            val msOk = selectedManuscript == null || entry.manuscriptId == selectedManuscript
            val textOk = if (q.isEmpty()) true else {
                val localizedTitle = WestAfricanFigureNames.localizeCourseText(entry.title, activeModel).lowercase()
                localizedTitle.contains(q) ||
                    entry.title.lowercase().contains(q) ||
                    entry.documentName.lowercase().contains(q) ||
                    entry.printedPage.lowercase().contains(q) ||
                    "p. ${entry.pdfPage}".contains(q) ||
                    entry.summary.lowercase().contains(q)
            }
            catOk && msOk && textOk
        }
    }

    val countsByCat = remember(catalog) {
        ReferenceCategory.entries.associateWith { cat -> catalog.count { it.category == cat } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("references_screen")
    ) {
        // Comparison floating bar when 1 or 2 references are pinned
        AnimatedVisibility(visible = compareSelection.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CompareArrows,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (compareSelection.size == 1) {
                                "1/2 sélectionné : ${compareSelection.first().title.take(28)}"
                            } else {
                                "2/2 prêts à comparer (8 / 4 / 2 / 2)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (compareSelection.size == 1) "Choisissez un 2e Taskīn ou thème" else "Touchez Comparer pour voir les écarts siège par siège",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    if (compareSelection.size == 2) {
                        Button(
                            onClick = { showCompareDialog = true },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("references_open_compare_btn"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text("Comparer")
                        }
                    }
                    IconButton(
                        onClick = { compareSelection = emptyList() },
                        modifier = Modifier.testTag("references_clear_compare_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Vider la comparaison",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 840.dp
            Row(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .weight(if (isWide) 0.52f else 1f)
                        .fillMaxHeight()
                        .testTag("references_list"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
            // Header & stats
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Index des Références (8 / 4 / 2 / 2)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (isLoadingFull) "${catalog.size}…" else "${catalog.size} entrées",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "Retrouvez tous les Taskīns, thèmes, schémas et tableaux contenus dans les cours avec leur document source, page imprimée et page PDF pour vérification et comparaison rapide.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Rechercher un Taskīn, thème, tableau, livre ou page…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Effacer la recherche")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("references_search_input")
                )
            }

            // Category filter chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Tous (${catalog.size})") },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ref_filter_all")
                        )
                    }
                    items(ReferenceCategory.entries) { cat ->
                        val count = countsByCat[cat] ?: 0
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text("${cat.labelFr} ($count)") },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ref_filter_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            // Manuscript filter chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedManuscript == null,
                            onClick = { selectedManuscript = null },
                            label = { Text("Tous les livres") },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                    items(availableManuscripts) { ms ->
                        FilterChip(
                            selected = selectedManuscript == ms,
                            onClick = { selectedManuscript = if (selectedManuscript == ms) null else ms },
                            label = { Text(ms.shortLabel.substringBefore(" (")) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ref_book_${ms.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = "Aucune référence ne correspond à votre recherche.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(filteredEntries, key = { it.id }) { entry ->
                    val isExpanded = entry.id in expandedIds
                    val isPinnedForCompare = compareSelection.any { it.id == entry.id }
                    ReferenceEntryCard(
                        entry = entry,
                        notationMode = notationMode,
                        isExpanded = isExpanded,
                        isPinnedForCompare = isPinnedForCompare,
                        onToggleExpand = {
                            selectedPreviewEntry = entry
                            expandedIds = if (isExpanded) expandedIds - entry.id else expandedIds + entry.id
                        },
                        onOpenCoursePage = {
                            viewModel.openCourseReference(entry.manuscriptId, entry.pdfPage)
                        },
                        onOpenOracle = {
                            when {
                                entry.taskinId != null -> viewModel.loadTaskinIntoOracle(entry.taskinId)
                                entry.hasSixteenHouses -> {
                                    val mothers = entry.figureIds!!.take(4).map { GeomancyEngine.figureById(it) }
                                    viewModel.loadMothersIntoOracle(mothers)
                                }
                            }
                        },
                        onOpenTakht = {
                            val ids = entry.figureIds ?: return@ReferenceEntryCard
                            if (ids.size == 16) {
                                val theme = GeomanticShieldTheme(
                                    id = entry.id,
                                    titleFr = WestAfricanFigureNames.localizeCourseText(entry.title, activeModel),
                                    titleAr = entry.manuscriptId.titleAr,
                                    sourceRef = "${entry.documentName} · ${entry.pageLabel}",
                                    descriptionFr = WestAfricanFigureNames.localizeCourseText(entry.summary, activeModel),
                                    interpretationBullets = listOf(
                                        "Source : ${entry.documentName} (${entry.pageLabel})",
                                        "Type : ${entry.category.labelFr} — disposition 8 / 4 / 2 / 2"
                                    ),
                                    houses = ids.map { GeomancyEngine.figureById(it) }
                                )
                                viewModel.openShieldInTakht(theme)
                            }
                        },
                        onToggleCompare = {
                            compareSelection = when {
                                isPinnedForCompare -> compareSelection.filterNot { it.id == entry.id }
                                compareSelection.size < 2 -> compareSelection + entry
                                else -> listOf(compareSelection.last(), entry)
                            }
                        },
                        onInspectFigure = { inspectedFigure = it }
                    )
                }
            }
        }
            if (isWide) {
                VerticalDivider()
                val preview = selectedPreviewEntry ?: filteredEntries.firstOrNull()
                Column(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (preview == null) {
                        Text(
                            text = "Sélectionnez une référence à gauche pour l’afficher en grand format 8/4/2/2.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = WestAfricanFigureNames.localizeCourseText(preview.title, activeModel),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${preview.documentName} • ${preview.pageLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (preview.hasSixteenHouses) {
                            val figs = remember(preview.figureIds) {
                                preview.figureIds!!.map { GeomancyEngine.figureById(it) }
                            }
                            GeomanticShieldBoard(
                                houses = figs,
                                notationMode = notationMode,
                                compact = false,
                                isTaskinLayout = preview.isTaskinSequence,
                                useManuscriptNames = false,
                                slotSubLabels = preview.subLabels,
                                onHouseClick = { idx -> inspectedFigure = figs[idx] }
                            )
                        }
                        if (preview.summary.isNotBlank()) {
                            Text(
                                text = WestAfricanFigureNames.localizeCourseText(preview.summary, activeModel),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Button(
                            onClick = { viewModel.openCourseReference(preview.manuscriptId, preview.pdfPage) },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Ouvrir dans le cours (${preview.pageLabel})")
                        }
                    }
                }
            }
        }
    }
    }

    if (showCompareDialog && compareSelection.size == 2) {
        ReferenceComparisonDialog(
            first = compareSelection[0],
            second = compareSelection[1],
            notationMode = notationMode,
            onDismiss = { showCompareDialog = false },
            onOpenPage = { ms, page ->
                showCompareDialog = false
                viewModel.openCourseReference(ms, page)
            }
        )
    }

    inspectedFigure?.let { fig ->
        FigurePlateDetailDialog(
            figure = fig,
            notationMode = notationMode,
            onDismiss = { inspectedFigure = null }
        )
    }
}

@Composable
private fun ReferenceEntryCard(
    entry: CourseReferenceEntry,
    notationMode: Int,
    isExpanded: Boolean,
    isPinnedForCompare: Boolean,
    onToggleExpand: () -> Unit,
    onOpenCoursePage: () -> Unit,
    onOpenOracle: () -> Unit,
    onOpenTakht: () -> Unit,
    onToggleCompare: () -> Unit,
    onInspectFigure: (GeomanticFigure) -> Unit
) {
    val activeModel = LocalNotationModel.current
    val displayTitle = remember(entry.title, activeModel) {
        WestAfricanFigureNames.localizeCourseText(entry.title, activeModel)
    }
    val displaySummary = remember(entry.summary, activeModel) {
        WestAfricanFigureNames.localizeCourseText(entry.summary, activeModel)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ref_card_${entry.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isPinnedForCompare) 1.8.dp else 1.dp,
            color = if (isPinnedForCompare) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = entry.hasSixteenHouses, onClick = onToggleExpand),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when (entry.category) {
                                ReferenceCategory.TASKIN -> MaterialTheme.colorScheme.primaryContainer
                                ReferenceCategory.THEME -> MaterialTheme.colorScheme.secondaryContainer
                                ReferenceCategory.SCHEMA -> MaterialTheme.colorScheme.tertiaryContainer
                                ReferenceCategory.TABLE -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = entry.category.badgeFr,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = when (entry.category) {
                                    ReferenceCategory.TASKIN -> MaterialTheme.colorScheme.onPrimaryContainer
                                    ReferenceCategory.THEME -> MaterialTheme.colorScheme.onSecondaryContainer
                                    ReferenceCategory.SCHEMA -> MaterialTheme.colorScheme.onTertiaryContainer
                                    ReferenceCategory.TABLE -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (entry.hasSixteenHouses) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "8/4/2/2",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${entry.documentName} • ${entry.pageLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (displaySummary.isNotBlank()) {
                        Text(
                            text = displaySummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (isExpanded) 8 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (entry.hasSixteenHouses) {
                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.testTag("ref_expand_${entry.id}")
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Masquer la grille 8/4/2/2" else "Afficher la grille 8/4/2/2"
                        )
                    }
                }
            }

            if (isExpanded && entry.hasSixteenHouses) {
                val figures = remember(entry.figureIds) {
                    entry.figureIds!!.map { GeomancyEngine.figureById(it) }
                }
                GeomanticShieldBoard(
                    houses = figures,
                    notationMode = notationMode,
                    compact = true,
                    isTaskinLayout = entry.isTaskinSequence,
                    useManuscriptNames = false,
                    slotSubLabels = entry.subLabels,
                    onHouseClick = { idx -> onInspectFigure(figures[idx]) }
                )
            }

            // Action row (48.dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onOpenCoursePage,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ref_open_page_${entry.id}"),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Page", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }

                if (entry.hasSixteenHouses || entry.taskinId != null) {
                    OutlinedButton(
                        onClick = onOpenOracle,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ref_open_oracle_${entry.id}"),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Oracle", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (entry.hasSixteenHouses) {
                    OutlinedButton(
                        onClick = onOpenTakht,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ref_open_takht_${entry.id}"),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.GridView, contentDescription = "Ouvrir dans le Takht", modifier = Modifier.size(16.dp))
                    }
                    FilterChip(
                        selected = isPinnedForCompare,
                        onClick = onToggleCompare,
                        label = {
                            Icon(
                                Icons.Default.CompareArrows,
                                contentDescription = "Comparer cette référence",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ref_compare_${entry.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ReferenceComparisonDialog(
    first: CourseReferenceEntry,
    second: CourseReferenceEntry,
    notationMode: Int,
    onDismiss: () -> Unit,
    onOpenPage: (ManuscriptId, Int) -> Unit
) {
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current

    val idsA = first.figureIds.orEmpty()
    val idsB = second.figureIds.orEmpty()
    val figsA = remember(idsA) { idsA.map { GeomancyEngine.figureById(it) } }
    val figsB = remember(idsB) { idsB.map { GeomancyEngine.figureById(it) } }

    val matchingSeats = remember(idsA, idsB) {
        (0 until minOf(idsA.size, idsB.size)).filter { idsA[it] == idsB[it] }.map { it + 1 }.toSet()
    }
    val shiftedSeats = remember(idsA, idsB) {
        (1..minOf(idsA.size, idsB.size)).filter { it !in matchingSeats }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Comparaison 8 / 4 / 2 / 2",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "${matchingSeats.size} / 16 maisons identiques (${if (matchingSeats.isEmpty()) "aucun siège commun" else matchingSeats.joinToString(", ") { "M$it" }})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Text(
                    text = "A : ${WestAfricanFigureNames.localizeCourseText(first.title, activeModel)} (${first.documentName}, ${first.pageLabel})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                GeomanticShieldBoard(
                    houses = figsA,
                    notationMode = notationMode,
                    compact = true,
                    isTaskinLayout = first.isTaskinSequence,
                    useManuscriptNames = false,
                    highlightedHouseNumbers = matchingSeats
                )
                TextButton(
                    onClick = { onOpenPage(first.manuscriptId, first.pdfPage) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Ouvrir A dans le cours (${first.pageLabel})")
                }

                HorizontalDivider()

                Text(
                    text = "B : ${WestAfricanFigureNames.localizeCourseText(second.title, activeModel)} (${second.documentName}, ${second.pageLabel})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                GeomanticShieldBoard(
                    houses = figsB,
                    notationMode = notationMode,
                    compact = true,
                    isTaskinLayout = second.isTaskinSequence,
                    useManuscriptNames = false,
                    highlightedHouseNumbers = matchingSeats
                )
                TextButton(
                    onClick = { onOpenPage(second.manuscriptId, second.pdfPage) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Ouvrir B dans le cours (${second.pageLabel})")
                }

                if (shiftedSeats.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Écarts siège par siège (${shiftedSeats.size} maisons) :",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    shiftedSeats.forEach { seat ->
                        val aName = NotationModelResolver.resolveFigure(figsA[seat - 1], activeModel, alQawlData, bulughData).primaryName
                        val bName = NotationModelResolver.resolveFigure(figsB[seat - 1], activeModel, alQawlData, bulughData).primaryName
                        Text(
                            text = "• M$seat : $aName  ≠  $bName",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Fermer")
            }
        }
    )
}
