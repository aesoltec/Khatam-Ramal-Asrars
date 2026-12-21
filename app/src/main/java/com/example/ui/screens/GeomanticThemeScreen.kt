package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.geomancy.GeomancyEngine
import com.example.geomancy.GeomanticFigure
import com.example.geomancy.GeomanticShieldTheme
import com.example.ui.AiViewModel
import com.example.ui.components.FigurePlateDetailDialog
import com.example.ui.components.GeomanticFigureGlyph
import com.example.ui.components.GeomanticShieldBoard
import com.example.ui.components.HouseDetailCard
import com.example.ui.components.ManualMothersComposerDialog
import com.example.ui.components.NisabAndAbjadTabContent
import com.example.ui.components.TaskinsTabContent

@Composable
fun GeomanticThemeScreen(viewModel: AiViewModel) {
    val activeShield by viewModel.activeShieldTheme.collectAsStateWithLifecycle()
    val notationMode by viewModel.notationMode.collectAsStateWithLifecycle()

    var selectedSubTab by remember { mutableIntStateOf(0) }
    var selectedHouseIdx by remember { mutableStateOf<Int?>(null) }
    var highlightedFigureId by remember { mutableStateOf<Int?>(null) }
    var showComposerDialog by remember { mutableStateOf(false) }
    var detailFigureDialog by remember { mutableStateOf<GeomanticFigure?>(null) }

    // Clear house selection / filter when switching shield
    LaunchedEffect(activeShield.id) {
        selectedHouseIdx = null
        highlightedFigureId = null
    }

    val subTabs = listOf(
        "Bouclier (16)",
        "16 Figures",
        "8 Tasaqīn",
        "Rapports & Abjad"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Notation Toggle + Compose/Random buttons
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
                Icon(Icons.Default.GridOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Takht & Thèmes Géomantiques",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(
                    onClick = { viewModel.setNotationMode((notationMode + 1) % 3) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("toggle_notation_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    val modeLabel = when (notationMode) {
                        0 -> "Éléments"
                        1 -> "• / —"
                        else -> "Sable ✦"
                    }
                    Text(
                        text = modeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = { showComposerDialog = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("open_composer_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Frapper", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Sub-tabs strip
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(subTabs.indices.toList()) { idx ->
                FilterChip(
                    selected = selectedSubTab == idx,
                    onClick = { selectedSubTab = idx },
                    label = {
                        Text(
                            text = subTabs[idx],
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selectedSubTab == idx) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("themes_subtab_$idx")
                )
            }
        }

        when (selectedSubTab) {
            0 -> ShieldTakhtSubTab(
                activeShield = activeShield,
                notationMode = notationMode,
                selectedHouseIdx = selectedHouseIdx,
                highlightedFigureId = highlightedFigureId,
                onSelectTheme = { viewModel.setActiveShieldTheme(it) },
                onRandomize = { viewModel.generateRandomShield() },
                onSelectHouse = { idx ->
                    selectedHouseIdx = if (selectedHouseIdx == idx) null else idx
                },
                onToggleHighlight = { figId ->
                    highlightedFigureId = if (highlightedFigureId == figId) null else figId
                }
            )

            1 -> FiguresPlateSubTab(
                notationMode = notationMode,
                onFigureClick = { detailFigureDialog = it }
            )

            2 -> TaskinsTabContent(
                notationMode = notationMode,
                onLoadTaskinIntoShield = { taskin ->
                    val houses = taskin.figureIds.map { GeomancyEngine.figureById(it) }
                    viewModel.setActiveShieldTheme(
                        GeomanticShieldTheme(
                            id = "taskin_${taskin.id}",
                            titleFr = taskin.nameFr,
                            titleAr = taskin.nameAr,
                            sourceRef = taskin.sourceRef,
                            descriptionFr = taskin.ruleSummaryFr,
                            interpretationBullets = listOf(
                                "M1 : ${houses[0].nameAr} (${houses[0].nameFr})",
                                "M15 (Juge) : ${houses[14].nameAr} (${houses[14].nameFr})",
                                "M16 (Conclave) : ${houses[15].nameAr} (${houses[15].nameFr})"
                            ),
                            houses = houses
                        )
                    )
                    selectedSubTab = 0
                }
            )

            else -> NisabAndAbjadTabContent(
                activeShield = activeShield,
                notationMode = notationMode
            )
        }
    }

    if (showComposerDialog) {
        ManualMothersComposerDialog(
            initialMothers = activeShield.houses.take(4),
            notationMode = notationMode,
            onDismiss = { showComposerDialog = false },
            onRandomize = { viewModel.generateRandomShield() },
            onConfirm = { m1, m2, m3, m4 ->
                viewModel.buildCustomShield(m1, m2, m3, m4)
                showComposerDialog = false
                selectedSubTab = 0
            }
        )
    }

    detailFigureDialog?.let { fig ->
        FigurePlateDetailDialog(
            figure = fig,
            notationMode = notationMode,
            onDismiss = { detailFigureDialog = null }
        )
    }
}

@Composable
private fun ShieldTakhtSubTab(
    activeShield: GeomanticShieldTheme,
    notationMode: Int,
    selectedHouseIdx: Int?,
    highlightedFigureId: Int?,
    onSelectTheme: (GeomanticShieldTheme) -> Unit,
    onRandomize: () -> Unit,
    onSelectHouse: (Int) -> Unit,
    onToggleHighlight: (Int) -> Unit
) {
    val recurringFigures = remember(activeShield) {
        activeShield.houses.groupingBy { it.id }
            .eachCount()
            .filterValues { it >= 2 }
            .entries
            .sortedByDescending { it.value }
            .map { (id, count) -> GeomancyEngine.figureById(id) to count }
    }

    val judge = activeShield.houses.getOrElse(14) { GeomancyEngine.allFigures[14] }
    val isJudgeValidParity = judge.dotCount % 2 == 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Worked Manuscript Themes Selector
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(GeomancyEngine.workedManuscriptThemes) { preset ->
                    val isSel = activeShield.id == preset.id
                    FilterChip(
                        selected = isSel,
                        onClick = { onSelectTheme(preset) },
                        label = {
                            Text(
                                text = preset.titleFr.substringBefore(" —"),
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("preset_theme_${preset.id}")
                    )
                }
            }
        }

        // Title + Randomize bar
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeShield.titleAr,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activeShield.titleFr,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = activeShield.sourceRef,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onRandomize,
                        modifier = Modifier.testTag("randomize_shield_icon_btn")
                    ) {
                        Icon(Icons.Default.Shuffle, contentDescription = "Tirage aléatoire")
                    }
                }
            }
        }

        // Passations filter pills
        if (recurringFigures.isNotEmpty()) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = highlightedFigureId == null,
                            onClick = {
                                if (highlightedFigureId != null) onToggleHighlight(highlightedFigureId)
                            },
                            label = { Text("Toutes (16)", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                    items(recurringFigures) { (fig, count) ->
                        FilterChip(
                            selected = highlightedFigureId == fig.id,
                            onClick = { onToggleHighlight(fig.id) },
                            label = {
                                Text(
                                    text = "${fig.tradName} ×$count",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }
        }

        // 16-House RTL Shield Board
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, if (notationMode == 2) Color(0xFFC7882E).copy(alpha = 0.55f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(if (notationMode == 2) 0.dp else 8.dp)) {
                    GeomanticShieldBoard(
                        houses = activeShield.houses,
                        notationMode = notationMode,
                        compact = false,
                        highlightedFigureId = highlightedFigureId,
                        selectedHouseNumber = selectedHouseIdx?.plus(1),
                        onHouseClick = onSelectHouse
                    )
                }
            }
        }

        // Selected house detail card
        selectedHouseIdx?.let { hIdx ->
            item {
                HouseDetailCard(
                    houseIndex = hIdx,
                    allHouses = activeShield.houses,
                    notationMode = notationMode,
                    onClose = { onSelectHouse(hIdx) },
                    onFilterPassation = onToggleHighlight
                )
            }
        }

        // Synthesis & Parity Verification Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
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
                            text = "Synthèse & Vérification du Juge (M15)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isJudgeValidParity) Color(0xFF2E7D5B).copy(alpha = 0.14f) else Color(0xFFC63D2F).copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "M15 = ${judge.dotCount} pts (${if (isJudgeValidParity) "Pair ✓" else "Impair"})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isJudgeValidParity) Color(0xFF2E7D5B) else Color(0xFFC63D2F),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = activeShield.descriptionFr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    activeShield.interpretationBullets.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FiguresPlateSubTab(
    notationMode: Int,
    onFigureClick: (GeomanticFigure) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Planche des 16 Figures Canoniques (Bulugh p. 49)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Touchez une figure pour voir son astre, signe zodiacal, mouvement, qualité, lettres Abjad et valeur Bazdaḥ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(GeomancyEngine.allFigures.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { fig ->
                    val elemColor = Color(fig.element.colorHex)
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 112.dp)
                            .testTag("figure_plate_${fig.id}")
                            .clickable { onFigureClick(fig) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, elemColor.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = elemColor.copy(alpha = 0.10f)
                            ) {
                                GeomanticFigureGlyph(
                                    rows = fig.rows,
                                    notationMode = notationMode,
                                    dotRadiusDp = 2.8.dp,
                                    modifier = Modifier
                                        .size(36.dp, 46.dp)
                                        .padding(4.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${fig.id}. ${fig.nameAr}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = elemColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = fig.nameFr,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${fig.tradName} • ${fig.lettersAr}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${fig.element.labelFr} • Bazdaḥ ${fig.bazdahValue}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
