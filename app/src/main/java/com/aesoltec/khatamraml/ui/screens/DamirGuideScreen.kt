package com.aesoltec.khatamraml.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.khatamraml.R
import com.aesoltec.khatamraml.export.ExportPayload
import com.aesoltec.khatamraml.geomancy.DamirConsultationReport
import com.aesoltec.khatamraml.geomancy.DamirEngine
import com.aesoltec.khatamraml.geomancy.DamirTradition
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.LocalAlQawlBookData
import com.aesoltec.khatamraml.geomancy.LocalBulughBookData
import com.aesoltec.khatamraml.geomancy.LocalNotationModel
import com.aesoltec.khatamraml.geomancy.NotationModelResolver
import com.aesoltec.khatamraml.ui.AiViewModel
import com.aesoltec.khatamraml.ui.components.GeomanticFigureGlyph
import com.aesoltec.khatamraml.ui.components.GeomanticShieldBoard
import com.aesoltec.khatamraml.ui.components.HouseDetailCard
import com.aesoltec.khatamraml.ui.components.ManualMothersComposerDialog
import com.aesoltec.khatamraml.ui.components.rememberGeomancyExporter
import com.aesoltec.khatamraml.ui.theme.SahelCrimson
import com.aesoltec.khatamraml.ui.theme.SahelGoldRim
import com.aesoltec.khatamraml.ui.theme.SahelSandOchre

@Composable
fun DamirGuideScreen(viewModel: AiViewModel) {
    val activeTheme by viewModel.activeShieldTheme.collectAsStateWithLifecycle()
    val notationMode by viewModel.notationMode.collectAsStateWithLifecycle()
    val notationModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current

    // "active" uses the shared activeShieldTheme; preset IDs use DamirEngine.curatedPresets
    var selectedSourceId by remember { mutableStateOf("active") }
    var isAnalyzerMode by remember { mutableStateOf(false) }
    var selectedTradition by remember { mutableStateOf(DamirTradition.SAHEL) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var inspectedHouseIdx by remember { mutableStateOf<Int?>(null) }
    var showMothersEditor by remember { mutableStateOf(false) }

    val activeHouses: List<GeomanticFigure> = remember(selectedSourceId, activeTheme) {
        if (selectedSourceId == "active") {
            if (activeTheme.houses.size >= 16) activeTheme.houses
            else GeomancyEngine.workedManuscriptThemes.first().houses
        } else {
            val preset = DamirEngine.curatedPresets.firstOrNull { it.id == selectedSourceId }
            if (preset != null && preset.motherIds.size == 4) {
                GeometryHousesForMothers(preset.motherIds)
            } else {
                activeTheme.houses
            }
        }
    }

    val report = remember(activeHouses) { DamirEngine.analyze(activeHouses) }
    val currentSteps = remember(report, selectedTradition) {
        report.tutorialStepsByTradition[selectedTradition].orEmpty()
    }
    val safeStepIndex = stepIndex.coerceIn(0, (currentSteps.size - 1).coerceAtLeast(0))
    val activeStep = currentSteps.getOrNull(safeStepIndex)

    val snackbarHostState = remember { SnackbarHostState() }
    val exporter = rememberGeomancyExporter(snackbarHostState = snackbarHostState)

    // Reset step & house detail when switching source or tradition
    LaunchedEffect(selectedSourceId, selectedTradition, activeTheme.id) {
        stepIndex = 0
        inspectedHouseIdx = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("damir_guide_list"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        // 1. Intro & Quick Actions Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = null,
                            tint = SahelCrimson,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Guide interactif du Ḍamīr (الضمير)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Identifier la question secrète et la maison significatrice selon les traditions ouest-africaine et classique.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showMothersEditor = true },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("damir_edit_mothers_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Choisir M1–M4", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = {
                                viewModel.generateRandomShield()
                                selectedSourceId = "active"
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("damir_random_cast_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Nouveau tirage", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    val exportTitle = if (selectedSourceId == "active") {
                        activeTheme.titleFr
                    } else {
                        DamirEngine.curatedPresets.firstOrNull { it.id == selectedSourceId }?.titleFr ?: activeTheme.titleFr
                    }
                    val exportSubtitle = if (selectedSourceId == "active") {
                        "Tirage actif (${activeHouses.take(4).joinToString(" · ") { it.nameFr }})"
                    } else {
                        DamirEngine.curatedPresets.firstOrNull { it.id == selectedSourceId }?.sourceRef.orEmpty()
                    }
                    OutlinedButton(
                        onClick = {
                            exporter.requestExport(
                                ExportPayload.DamirReport(
                                    titleFr = exportTitle,
                                    subtitleFr = exportSubtitle,
                                    report = report
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("damir_guide_export_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.export_damir_report_label),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Source Selector (Active Shield + Curated Manuscript Presets)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Thème étudié",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSourceId == "active",
                            onClick = { selectedSourceId = "active" },
                            label = { Text("Tirage actif", maxLines = 1) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("damir_source_active")
                        )
                    }
                    items(DamirEngine.curatedPresets) { preset ->
                        FilterChip(
                            selected = selectedSourceId == preset.id,
                            onClick = { selectedSourceId = preset.id },
                            label = { Text(preset.titleFr, maxLines = 1) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("damir_source_${preset.id}")
                        )
                    }
                }
                val sourceSubtitle = if (selectedSourceId == "active") {
                    "${activeTheme.titleFr} (${activeHouses.take(4).joinToString(" · ") { it.nameFr }})"
                } else {
                    DamirEngine.curatedPresets.firstOrNull { it.id == selectedSourceId }?.let {
                        "${it.subtitleFr} (${it.sourceRef})"
                    }.orEmpty()
                }
                Text(
                    text = sourceSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3. Mode Toggle: Tutoriel pas-à-pas vs Analyseur complet
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !isAnalyzerMode,
                    onClick = { isAnalyzerMode = false },
                    leadingIcon = {
                        Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    label = { Text("Tutoriel pas-à-pas", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("damir_mode_tutorial")
                )
                FilterChip(
                    selected = isAnalyzerMode,
                    onClick = { isAnalyzerMode = true },
                    leadingIcon = {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    label = { Text("Analyseur complet", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("damir_mode_analyzer")
                )
            }
        }

        if (!isAnalyzerMode) {
            // 4A. Tradition Selector
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DamirTradition.entries) { tradition ->
                        FilterChip(
                            selected = selectedTradition == tradition,
                            onClick = { selectedTradition = tradition },
                            label = { Text(tradition.labelFr, maxLines = 1) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("damir_tradition_${tradition.id}")
                        )
                    }
                }
            }

            // 5A. Step-by-Step Interactive Tutorial Card
            if (activeStep != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("damir_step_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.4.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SahelCrimson
                                ) {
                                    Text(
                                        text = "Étape ${activeStep.stepNumber} / ${currentSteps.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SahelGoldRim,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = activeStep.ruleRef,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 8.dp)
                                )
                            }

                            Text(
                                text = activeStep.titleFr,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = activeStep.explanationFr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp
                            )

                            activeStep.resultingFigure?.let { fig ->
                                val resolved = remember(fig, notationModel, alQawlData, bulughData) {
                                    NotationModelResolver.resolveFigure(fig, notationModel, alQawlData, bulughData)
                                }
                                val elemColor = resolved.element.element?.let { Color(it.colorHex) }
                                    ?: MaterialTheme.colorScheme.primary
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = elemColor.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, elemColor.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GeomanticFigureGlyph(
                                            rows = fig.rows,
                                            notationMode = notationMode,
                                            dotRadiusDp = 3.2.dp,
                                            modifier = Modifier.size(40.dp, 46.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${resolved.primaryName} (${resolved.secondaryName})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Code ${fig.binaryCode} • ${fig.dotCount} pts • ${resolved.element.element?.labelFr ?: "Élément non confirmé"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = elemColor
                                            )
                                        }
                                    }
                                }
                            }

                            // Step numbered pills + Prev / Next controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                currentSteps.forEachIndexed { idx, step ->
                                    val selected = idx == safeStepIndex
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { stepIndex = idx }
                                            .testTag("damir_step_pill_${idx + 1}"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${step.stepNumber}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { if (safeStepIndex > 0) stepIndex = safeStepIndex - 1 },
                                    enabled = safeStepIndex > 0,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("damir_step_prev_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Précédent")
                                }
                                Button(
                                    onClick = {
                                        if (safeStepIndex < currentSteps.lastIndex) stepIndex = safeStepIndex + 1
                                    },
                                    enabled = safeStepIndex < currentSteps.lastIndex,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("damir_step_next_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SahelCrimson,
                                        contentColor = SahelGoldRim
                                    )
                                ) {
                                    Text("Suivant", fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // 6A. Live Highlighted 16-House Shield
                item {
                    val slotLabels = remember(activeStep) {
                        List(16) { idx -> activeStep.houseLabels[idx + 1] ?: "" }
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(if (notationMode == 2) 4.dp else 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GeomanticShieldBoard(
                                houses = activeHouses,
                                notationMode = notationMode,
                                compact = true,
                                slotSubLabels = slotLabels,
                                highlightedHouseNumbers = activeStep.highlightedHouses,
                                selectedHouseNumber = inspectedHouseIdx?.plus(1) ?: activeStep.primaryFocusHouse,
                                onHouseClick = { idx ->
                                    inspectedHouseIdx = if (inspectedHouseIdx == idx) null else idx
                                }
                            )
                            Text(
                                text = "Touchez une maison du bouclier pour inspecter ses correspondances.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                inspectedHouseIdx?.let { hIdx ->
                    if (hIdx in activeHouses.indices) {
                        item {
                            HouseDetailCard(
                                houseIndex = hIdx,
                                allHouses = activeHouses,
                                notationMode = notationMode,
                                onClose = { inspectedHouseIdx = null },
                                onFilterPassation = {}
                            )
                        }
                    }
                }
            }

            // 7A. Doctrinal Comparison Summary Card
            item {
                DoctrinalComparisonCard()
            }
        } else {
            // 4B. Full Convergence Ranking Card
            item {
                ConvergenceRankingCard(
                    report = report,
                    notationMode = notationMode,
                    onSelectHouse = { houseNum ->
                        val idx = houseNum - 1
                        inspectedHouseIdx = if (inspectedHouseIdx == idx) null else idx
                    }
                )
            }

            inspectedHouseIdx?.let { hIdx ->
                if (hIdx in activeHouses.indices) {
                    item {
                        HouseDetailCard(
                            houseIndex = hIdx,
                            allHouses = activeHouses,
                            notationMode = notationMode,
                            onClose = { inspectedHouseIdx = null },
                            onFilterPassation = {}
                        )
                    }
                }
            }

            // 5B. Breakdown by Tradition
            item {
                SahelBreakdownCard(report = report)
            }
            item {
                WayOfPointBreakdownCard(report = report)
            }
            item {
                ArithmeticBreakdownCard(report = report)
            }
        }
    }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        )
    }

    if (showMothersEditor) {
        ManualMothersComposerDialog(
            initialMothers = activeHouses.take(4),
            notationMode = notationMode,
            onDismiss = { showMothersEditor = false },
            onRandomize = {
                viewModel.generateRandomShield()
                selectedSourceId = "active"
            },
            onConfirm = { m1, m2, m3, m4 ->
                viewModel.buildCustomShield(
                    m1 = m1,
                    m2 = m2,
                    m3 = m3,
                    m4 = m4,
                    titleFr = "Thème personnalisé (Guide Ḍamīr)",
                    titleAr = "تخت الضمير المخصص",
                    sourceRef = "Sélection interactive M1–M4 dans le Guide du Ḍamīr"
                )
                selectedSourceId = "active"
                showMothersEditor = false
            }
        )
    }
}

private fun GeometryHousesForMothers(ids: List<Int>): List<GeomanticFigure> {
    val mothers = ids.map { GeomancyEngine.figureById(it) }
    return GeomancyEngine.buildShieldFromMothers(mothers[0], mothers[1], mothers[2], mothers[3])
}

@Composable
private fun DoctrinalComparisonCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("damir_comparison_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Ouest-Africain vs Classique : la complémentarité",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "• Tradition Ouest-Africaine (Sahel / Kassibo / Ali Kaïtina) : ancrage direct sur M1 (Ni so), repérage immédiat des figures tombées « chez elles » dans le système au repos (p. 13) et lecture des chaînes de répétition.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "• Tradition Classique (Bulūgh al-Amal, Al-Falk, ‘Amalī) : remontée déterministe du point ouvert depuis le Juge M15 (Sayr al-Nuqṭa) jusqu'aux Mères/Filles avec croisement M5/M1, vérifiée par les comptes modulo 12 et la diagonale Tirchī Ḍamīr.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ConvergenceRankingCard(
    report: DamirConsultationReport,
    notationMode: Int,
    onSelectHouse: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("damir_convergence_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.4.dp, SahelCrimson.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SahelCrimson)
                Column {
                    Text(
                        text = "Convergence des méthodes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Maisons où convergent le plus d'indices sahéliens et classiques (touchez pour inspecter)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            report.convergenceRanking.take(4).forEachIndexed { idx, candidate ->
                val highlight = idx == 0
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectHouse(candidate.houseNumber) }
                        .testTag("damir_candidate_m${candidate.houseNumber}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (highlight) 1.5.dp else 1.dp,
                        color = if (highlight) SahelCrimson else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GeomanticFigureGlyph(
                            rows = candidate.figure.rows,
                            notationMode = notationMode,
                            dotRadiusDp = 2.8.dp,
                            modifier = Modifier.size(32.dp, 38.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "M${candidate.houseNumber} · ${candidate.houseMeta.nameFr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (highlight) SahelCrimson else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${candidate.reasonsFr.size} indice(s)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (highlight) SahelGoldRim else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Ali Kaïtina : ${candidate.aliKaitinaLabel} • ${candidate.figure.nameFr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            candidate.reasonsFr.forEach { reason ->
                                Text(
                                    text = "• $reason",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SahelBreakdownCard(report: DamirConsultationReport) {
    val s = report.sahel
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("damir_breakdown_sahel"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "1. Tradition Ouest-Africaine (Sahel / Kassibo)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(text = s.summaryFr, style = MaterialTheme.typography.bodySmall)
            if (s.repeatedGroups.isNotEmpty()) {
                Text(
                    text = "Répétitions : " + s.repeatedGroups.joinToString(" ; ") {
                        "${it.figure.canonicalName.ifBlank { it.figure.tradName }} (${it.houses.joinToString(", ") { h -> "M$h" }})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WayOfPointBreakdownCard(report: DamirConsultationReport) {
    val w = report.wayOfPoint
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("damir_breakdown_way"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "2. Voie du Point (Sayr al-Nuqṭa — Bulūgh & ‘Amalī)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(text = w.summaryFr, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ArithmeticBreakdownCard(report: DamirConsultationReport) {
    val a = report.arithmetic
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("damir_breakdown_arithmetic"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "3. Méthodes arithmétiques & combinatoires",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "• Somme M1–M4 = ${a.mothersTotalDots} pts → M${a.mothersMod12House} (${GeomancyEngine.housesMeta[a.mothersMod12House - 1].nameFr})",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "• Somme M1–M15 = ${a.shieldTotalDotsM1To15} pts → M${a.shieldMod12House} (${GeomancyEngine.housesMeta[a.shieldMod12House - 1].nameFr})",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "• M1 + M4 = ${a.m1PlusM4Figure.nameFr} • M1 + M8 = ${a.m1PlusM8Figure.nameFr} • Awtād = ${a.awtadFigure.nameFr}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "• Tirchī Ḍamīr (‘Amalī p. 15) : ${a.tirchiAux1.nameFr} + ${a.tirchiAux2.nameFr} = ${a.tirchiFigure.nameFr}" +
                    if (a.tirchiHousesInShield.isNotEmpty()) " (en ${a.tirchiHousesInShield.joinToString(", ") { "M$it" }})" else " (absente du Takht)",
                style = MaterialTheme.typography.bodySmall
            )
            if (a.falkJudgeEchoHouse != null && a.falkTargetHouse != null) {
                Text(
                    text = "• Al-Falk p. 360 : M15 se répète en M${a.falkJudgeEchoHouse} (pas = ${a.falkCountDistance}) → M${a.falkTargetHouse}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
