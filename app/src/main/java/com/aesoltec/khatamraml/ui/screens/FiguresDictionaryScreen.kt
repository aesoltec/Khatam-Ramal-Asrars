package com.aesoltec.khatamraml.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.khatamraml.data.CourseKnowledgeIndex
import com.aesoltec.khatamraml.data.KnowledgeExcerpt
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames
import com.aesoltec.khatamraml.ui.AiViewModel
import com.aesoltec.khatamraml.ui.components.GeomanticFigureGlyph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun FiguresDictionaryScreen(
    viewModel: AiViewModel,
    modifier: Modifier = Modifier
) {
    val notationModel by viewModel.notationModel.collectAsStateWithLifecycle()
    val notationMode by viewModel.notationMode.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    var selectedFigure by remember { mutableStateOf<GeomanticFigure?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("figures_dictionary_screen")
    ) {
        val isWide = maxWidth >= 840.dp
        if (isWide) {
            val activeFig = selectedFigure ?: GeomancyEngine.allFigures.first()
            Row(modifier = Modifier.fillMaxSize()) {
                FigureGridPane(
                    notationMode = notationMode,
                    selectedId = activeFig.id,
                    onSelect = { selectedFigure = it },
                    modifier = Modifier.weight(0.45f)
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FigureDetailPane(
                    figure = activeFig,
                    notationMode = notationMode,
                    isBookmarked = bookmarks.any { it.itemType == "FIGURE" && it.itemKey == activeFig.id.toString() },
                    onToggleBookmark = {
                        viewModel.toggleBookmark(
                            itemType = "FIGURE",
                            itemKey = activeFig.id.toString(),
                            titleFr = WestAfricanFigureNames.nameForId(activeFig.id),
                            subtitle = "${activeFig.nameAr} • ${activeFig.binaryCode}"
                        )
                    },
                    onBack = null,
                    onSelectFigure = { selectedFigure = it },
                    onOpenSource = { ms, page -> viewModel.openCourseReference(ms, page) },
                    modifier = Modifier.weight(0.55f)
                )
            }
        } else {
            val activeFig = selectedFigure
            if (activeFig == null) {
                FigureGridPane(
                    notationMode = notationMode,
                    selectedId = null,
                    onSelect = { selectedFigure = it },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                FigureDetailPane(
                    figure = activeFig,
                    notationMode = notationMode,
                    isBookmarked = bookmarks.any { it.itemType == "FIGURE" && it.itemKey == activeFig.id.toString() },
                    onToggleBookmark = {
                        viewModel.toggleBookmark(
                            itemType = "FIGURE",
                            itemKey = activeFig.id.toString(),
                            titleFr = WestAfricanFigureNames.nameForId(activeFig.id),
                            subtitle = "${activeFig.nameAr} • ${activeFig.binaryCode}"
                        )
                    },
                    onBack = { selectedFigure = null },
                    onSelectFigure = { selectedFigure = it },
                    onOpenSource = { ms, page -> viewModel.openCourseReference(ms, page) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun FigureGridPane(
    notationMode: Int,
    selectedId: Int?,
    onSelect: (GeomanticFigure) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(
            text = "Les 16 Figures — Dictionnaire Maître (Sahel)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            items(GeomancyEngine.allFigures, key = { it.id }) { fig ->
                val waName = WestAfricanFigureNames.nameForId(fig.id)
                val isSelected = selectedId == fig.id
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(fig) }
                        .testTag("dict_fig_card_${fig.id}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GeomanticFigureGlyph(
                            rows = fig.rows,
                            notationMode = notationMode,
                            modifier = Modifier.size(width = 30.dp, height = 44.dp),
                            dotRadiusDp = 3.2.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = waName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = fig.nameAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                            Text(
                                text = "${fig.binaryCode} • ${fig.element.labelFr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FigureDetailPane(
    figure: GeomanticFigure,
    notationMode: Int,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onBack: (() -> Unit)?,
    onSelectFigure: (GeomanticFigure) -> Unit,
    onOpenSource: (com.aesoltec.khatamraml.data.ManuscriptId, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val waName = WestAfricanFigureNames.nameForId(figure.id)
    val opp = remember(figure.id) { GeomancyEngine.oppositeFigure(figure) }
    val naz = remember(figure.id) { GeomancyEngine.nazar(figure) }
    val nut = remember(figure.id) { GeomancyEngine.nutq(figure) }
    val notationModel by remember { mutableStateOf(com.aesoltec.khatamraml.geomancy.NotationModel.SAHEL) }

    var manuscriptHits by remember { mutableStateOf<List<KnowledgeExcerpt>>(emptyList()) }
    var houseHits by remember { mutableStateOf<Map<Int, KnowledgeExcerpt>>(emptyMap()) }

    LaunchedEffect(figure.id) {
        withContext(Dispatchers.IO) {
            val hits = CourseKnowledgeIndex.shared.search(
                query = "$waName ${figure.nameFr} ${figure.binaryCode}",
                topK = 8,
                notationModel = notationModel
            )
            manuscriptHits = hits
            val mMap = HashMap<Int, KnowledgeExcerpt>()
            for (h in 1..16) {
                val hHit = CourseKnowledgeIndex.shared.search(
                    query = "$waName ${figure.nameFr} maison $h M$h",
                    topK = 1,
                    notationModel = notationModel
                ).firstOrNull()
                if (hHit != null) mMap[h] = hHit
            }
            houseHits = mMap
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (onBack != null) {
                    TextButton(onClick = onBack, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("16 Figures")
                    }
                } else {
                    Text("Fiche Maître", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Retirer des favoris" else "Ajouter aux favoris",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Hero identity card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(modifier = Modifier.padding(14.dp)) {
                            GeomanticFigureGlyph(
                                rows = figure.rows,
                                notationMode = notationMode,
                                modifier = Modifier.size(width = 44.dp, height = 64.dp),
                                dotRadiusDp = 4.5.dp
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = waName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${figure.nameAr} • ${figure.nameFr}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Code : ${figure.binaryCode} • ${figure.dotCount} pts (${if (figure.dotCount % 2 == 0) "Paire" else "Impaire"})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${figure.element.labelFr} • ${figure.quality.labelFr} • ${figure.movement.labelFr}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(figure.element.colorHex)
                        )
                    }
                }
            }
        }

        // Attributes card
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Attributs traditionnels", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Planète : ${figure.planetFr} (${figure.planetAr}) • Signe : ${figure.zodiacFr} (${figure.zodiacAr})", style = MaterialTheme.typography.bodySmall)
                    Text("Polarité : ${if (figure.isMasculine) "Masculine" else "Féminine"} • Corps : ${figure.bodyPartFr} (${figure.bodyPartAr})", style = MaterialTheme.typography.bodySmall)
                    Text("Lettres : ${figure.lettersAr} • Valeur Bazdaḥ : ${figure.bazdahValue}", style = MaterialTheme.typography.bodySmall)
                    if (figure.aliases.isNotEmpty()) {
                        Text("Alias & variantes : ${figure.aliases.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Relational Triad: Opposite, Nazar, Nutq
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RelationMiniCard("Opposé", opp, notationMode, Modifier.weight(1f)) { onSelectFigure(opp) }
                RelationMiniCard("Naẓar", naz, notationMode, Modifier.weight(1f)) { onSelectFigure(naz) }
                RelationMiniCard("Nuṭq", nut, notationMode, Modifier.weight(1f)) { onSelectFigure(nut) }
            }
        }

        // Manuscript excerpts
        if (manuscriptHits.isNotEmpty()) {
            item {
                Text(
                    text = "Passages des manuscrits (${manuscriptHits.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(manuscriptHits, key = { "${it.citation.manuscriptId}_${it.citation.pdfPage}" }) { ex ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSource(ex.citation.manuscriptId, ex.citation.pdfPage) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ex.citation.shortBadge,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(Icons.Default.OpenInNew, contentDescription = "Ouvrir la page", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        Text(ex.snippet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // M1-M16 cross-house matrix
        item {
            Text(
                text = "Matrice croisée M1–M16 (extraits liés)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        items((1..16).toList(), key = { "house_$it" }) { hNum ->
            val meta = GeomancyEngine.housesMeta[hNum - 1]
            val hit = houseHits[hNum]
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = hit != null) {
                        hit?.let { onOpenSource(it.citation.manuscriptId, it.citation.pdfPage) }
                    },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "M$hNum · ${meta.nameFr}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (hit != null) {
                            Text(
                                text = hit.citation.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = hit?.snippet ?: meta.shortFr,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RelationMiniCard(
    label: String,
    figure: GeomanticFigure,
    notationMode: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            GeomanticFigureGlyph(
                rows = figure.rows,
                notationMode = notationMode,
                modifier = Modifier.size(width = 24.dp, height = 36.dp),
                dotRadiusDp = 2.6.dp
            )
            Text(
                WestAfricanFigureNames.nameForId(figure.id),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
