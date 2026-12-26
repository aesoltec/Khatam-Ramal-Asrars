package com.aesoltec.khatamraml.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.TouchApp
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
import com.aesoltec.khatamraml.data.SavedRamlReading
import com.aesoltec.khatamraml.export.ExportPayload
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.LocalAlQawlBookData
import com.aesoltec.khatamraml.geomancy.LocalBulughBookData
import com.aesoltec.khatamraml.geomancy.LocalNotationModel
import com.aesoltec.khatamraml.geomancy.NotationModelResolver
import com.aesoltec.khatamraml.geomancy.OracleConsultationEngine
import com.aesoltec.khatamraml.ui.AiViewModel
import com.aesoltec.khatamraml.ui.OracleConsultationMode
import com.aesoltec.khatamraml.ui.RamlInterpretationState
import com.aesoltec.khatamraml.ui.components.GeomanticShieldBoard
import com.aesoltec.khatamraml.ui.components.OracleDamirRevelationCard
import com.aesoltec.khatamraml.ui.components.OracleDuelVerdictCard
import com.aesoltec.khatamraml.ui.components.OracleFigurePaletteGrid
import com.aesoltec.khatamraml.ui.components.OracleMasterPronouncementCard
import com.aesoltec.khatamraml.ui.components.OracleMotherSlotRow
import com.aesoltec.khatamraml.ui.components.OracleTaskinComparisonCard
import com.aesoltec.khatamraml.ui.components.RamlHouseInspectorSheet
import com.aesoltec.khatamraml.ui.components.SandStrikeRitualSheet
import com.aesoltec.khatamraml.ui.components.rememberGeomancyExporter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import com.aesoltec.khatamraml.export.ShieldVisualExporter
import com.aesoltec.khatamraml.geomancy.ExpertAnalysisEngine
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames
import com.aesoltec.khatamraml.ui.UiState
import com.aesoltec.khatamraml.ui.components.DuelPowerAndCalibrationCard
import com.aesoltec.khatamraml.ui.components.MultiTaskinMatrixCard
import com.aesoltec.khatamraml.ui.components.rememberTtsSpeaker
import com.aesoltec.khatamraml.ui.theme.SahelCrimson
import com.aesoltec.khatamraml.ui.theme.SahelGoldRim
import com.aesoltec.khatamraml.ui.theme.SahelSandOchre
import kotlinx.coroutines.launch

@Composable
fun OracleScreen(viewModel: AiViewModel) {
    val selectedTaskinId by viewModel.oracleTaskinId.collectAsStateWithLifecycle()
    val mothers by viewModel.oracleMothers.collectAsStateWithLifecycle()
    val consultationMode by viewModel.oracleConsultationMode.collectAsStateWithLifecycle()
    val consultantName by viewModel.oracleConsultantName.collectAsStateWithLifecycle()
    val camp2Name by viewModel.oracleCamp2Name.collectAsStateWithLifecycle()
    val silentIntention by viewModel.oracleSilentIntention.collectAsStateWithLifecycle()
    val oracleResult by viewModel.oracleResult.collectAsStateWithLifecycle()
    val oracleAiState by viewModel.oracleMasterAiState.collectAsStateWithLifecycle()
    val notationMode by viewModel.notationMode.collectAsStateWithLifecycle()
    val duelSummary by viewModel.duelCalibrationSummary.collectAsStateWithLifecycle()
    val visionState by viewModel.visionScanState.collectAsStateWithLifecycle()
    val visionResult by viewModel.lastVisionResult.collectAsStateWithLifecycle()

    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current

    val selectedTaskin = remember(selectedTaskinId) {
        OracleConsultationEngine.taskinById(selectedTaskinId)
    }

    val liveShield = remember(mothers) {
        if (mothers.size >= 4) {
            GeomancyEngine.buildShieldFromMothers(mothers[0], mothers[1], mothers[2], mothers[3])
        } else {
            emptyList()
        }
    }

    var activeMotherSlot by remember { mutableIntStateOf(0) }
    var showSandRitual by remember { mutableStateOf(false) }
    var inspectorHouseIndex by remember { mutableStateOf<Int?>(null) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val exporter = rememberGeomancyExporter(snackbarHostState = snackbarHostState)
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val tts = rememberTtsSpeaker()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                viewModel.scanCastPhotoWithVision(bytes)
            } else {
                coroutineScope.launch { snackbarHostState.showSnackbar("Impossible de lire l’image sélectionnée.") }
            }
        }
    }

    LaunchedEffect(visionState) {
        if (visionState is UiState.Error) {
            snackbarHostState.showSnackbar((visionState as UiState.Error).message)
            viewModel.dismissVisionResult()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideTablet = maxWidth >= 840.dp
        val leftPaneItems: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
            // Hero Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("oracle_header_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, SahelCrimson.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ORACLE — Consultation du Maître (المجلس الرملي)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SahelCrimson
                        )
                        Text(
                            text = "Choisissez votre Taskīn, désignez les 4 figures Mères parmi les 16 signes pour engendrer les Filles et les Nièces, révélez le Ḍamīr caché et recevez le prononcé complet sur le consultant.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Consultant identity & optional hidden intention
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("oracle_consultant_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (consultationMode == OracleConsultationMode.DUEL) "Mode Matchs & Deux Équipes (Al-Ghālib)" else "Le Consultant (Al-Sā’il)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OracleConsultationMode.entries.forEach { mode ->
                                val selected = consultationMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.setOracleConsultationMode(mode) },
                                    label = {
                                        Text(
                                            text = mode.labelFr,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("oracle_mode_${mode.name.lowercase()}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SahelCrimson.copy(alpha = 0.16f),
                                        selectedLabelColor = SahelCrimson
                                    )
                                )
                            }
                        }

                        if (consultationMode == OracleConsultationMode.DUEL) {
                            OutlinedTextField(
                                value = consultantName,
                                onValueChange = { viewModel.setOracleConsultantName(it) },
                                label = { Text("Équipe 1 (Domicile / M1)") },
                                placeholder = { Text("Ex: Club Domicile, Équipe A, Pays 1…") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("oracle_camp1_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = camp2Name,
                                onValueChange = { viewModel.setOracleCamp2Name(it) },
                                label = { Text("Équipe 2 (Extérieur / M7)") },
                                placeholder = { Text("Ex: Club Visiteur, Équipe B, Pays 2…") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("oracle_camp2_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = silentIntention,
                                onValueChange = { viewModel.setOracleSilentIntention(it) },
                                label = { Text("Contexte du match / enjeu sportif pacifique (optionnel)") },
                                minLines = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("oracle_intention_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                        } else {
                            OutlinedTextField(
                                value = consultantName,
                                onValueChange = { viewModel.setOracleConsultantName(it) },
                                label = { Text("Nom du consultant (optionnel)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("oracle_name_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = silentIntention,
                                onValueChange = { viewModel.setOracleSilentIntention(it) },
                                label = { Text("Question / intention (laissez vide pour deviner le Ḍamīr)") },
                                minLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("oracle_intention_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }

            // Step 1: Select Taskin
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("oracle_taskin_section"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "1. Choisir le Taskīn de consultation",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(OracleConsultationEngine.allOracleTaskins, key = { it.id }) { taskin ->
                                val selected = taskin.id == selectedTaskin.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectOracleTaskin(taskin.id) },
                                    label = {
                                        Text(
                                            text = taskin.nameFr.substringBefore(" ("),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("oracle_taskin_${taskin.id}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SahelCrimson.copy(alpha = 0.16f),
                                        selectedLabelColor = SahelCrimson
                                    )
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${selectedTaskin.nameFr} • ${selectedTaskin.nameAr}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SahelCrimson
                                )
                                Text(
                                    text = selectedTaskin.ruleSummaryFr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = selectedTaskin.sourceRef,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Step 2: Select 4 Mothers among the 16 figures + live derived Daughters & Nephews preview
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("oracle_mothers_section"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.45f))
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
                            Text(
                                text = "2. Choisir les 4 Mères (M1–M4)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = visionState !is UiState.Loading,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("oracle_vision_scan_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    if (visionState is UiState.Loading) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.CameraAlt, contentDescription = "Scanner photo", modifier = Modifier.size(16.dp))
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showSandRitual = true },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("oracle_sand_strikes_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sable", maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = { viewModel.randomizeOracleMothers() },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("oracle_random_mothers_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Hasard", maxLines = 1)
                                }
                            }
                        }

                        OracleMotherSlotRow(
                            mothers = mothers,
                            activeSlot = activeMotherSlot,
                            notationMode = notationMode,
                            onSelectSlot = { activeMotherSlot = it }
                        )

                        Text(
                            text = "Touchez l’une des 16 figures ci-dessous pour la placer en Mère M${activeMotherSlot + 1} :",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val selectedId = mothers.getOrNull(activeMotherSlot)?.id ?: 1
                        OracleFigurePaletteGrid(
                            selectedFigureId = selectedId,
                            notationMode = notationMode,
                            onPickFigure = { fig ->
                                viewModel.setOracleMother(activeMotherSlot, fig)
                                activeMotherSlot = (activeMotherSlot + 1) % 4
                            }
                        )

                        if (liveShield.size >= 16) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("oracle_derived_preview"),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    val nameOf: (Int) -> String = { idx ->
                                        NotationModelResolver.resolveFigure(
                                            liveShield[idx], activeModel, alQawlData, bulughData
                                        ).primaryName
                                    }
                                    Text(
                                        text = "Filles (M5–M8) : ${(4..7).joinToString(" · ") { "M${it + 1} ${nameOf(it)}" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Nièces (M9–M12) : ${(8..11).joinToString(" · ") { "M${it + 1} ${nameOf(it)}" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Cour : M13 ${nameOf(12)} · M14 ${nameOf(13)} → Juge M15 ${nameOf(14)} → Conclave M16 ${nameOf(15)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SahelCrimson
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.revealOracleConsultation()
                                if (!isWideTablet) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(4)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("oracle_reveal_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SahelCrimson,
                                contentColor = SahelGoldRim
                            )
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (consultationMode == OracleConsultationMode.DUEL) "Calculer l’issue du Duel (Al-Ghālib)" else "Révéler le Ḍamīr & Consulter le Maître",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        val rightPaneItems: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
            // Step 3: Revealed Takht, Duel Verdict, Damir & Master Geomancer Pronouncement
            val currentResult = oracleResult
            if (currentResult != null) {
                if (currentResult.duelAnalysis != null) {
                    item {
                        OracleDuelVerdictCard(
                            result = currentResult,
                            notationMode = notationMode,
                            onSave = {
                                viewModel.saveOracleConsultationToHistory(currentResult, null)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Pronostic du duel enregistré dans l’historique")
                                }
                            },
                            onExport = {
                                val duel = currentResult.duelAnalysis
                                val reading = SavedRamlReading(
                                    id = "oracle_duel_export_${System.currentTimeMillis()}",
                                    timestampMs = System.currentTimeMillis(),
                                    titleFr = "Duel : ${duel.camp1Name} vs ${duel.camp2Name} (${currentResult.selectedTaskin.nameFr})",
                                    titleAr = currentResult.selectedTaskin.nameAr,
                                    question = "${duel.consensusVictor.labelFr} (${duel.certaintyPercentage}% conv.)",
                                    houseIds = currentResult.houses.map { it.id },
                                    overriddenIndices = emptySet(),
                                    interpretationText = currentResult.formatFullVerdictForShare(activeModel, alQawlData, bulughData)
                                )
                                exporter.requestExport(ExportPayload.SingleReading(reading))
                            },
                            onShare = {
                                val duel = currentResult.duelAnalysis
                                val text = currentResult.formatFullVerdictForShare(activeModel, alQawlData, bulughData)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Pronostic Duel — ${duel.camp1Name} vs ${duel.camp2Name}")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Partager le pronostic du duel"))
                            }
                        )
                    }
                    item {
                        DuelPowerAndCalibrationCard(
                            duel = currentResult.duelAnalysis,
                            summary = duelSummary,
                            onRecordOutcome = { outcome, notes -> viewModel.recordDuelOutcome(outcome, notes) }
                        )
                    }
                }

                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("oracle_shield_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Bouclier complet calculé (M1–M16)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            val duel = currentResult.duelAnalysis
                            GeomanticShieldBoard(
                                houses = currentResult.houses,
                                notationMode = notationMode,
                                compact = true,
                                selectedHouseNumber = currentResult.primaryDamir.houseNumber,
                                slotSubLabels = (1..16).map { h ->
                                    when {
                                        duel != null && h == 1 -> "M1 ${duel.camp1Name.take(6)}"
                                        duel != null && h == 7 -> "M7 ${duel.camp2Name.take(6)}"
                                        h == currentResult.primaryDamir.houseNumber -> "Ḍamīr ★"
                                        h == 1 -> "Sā’il"
                                        h == 15 -> "Juge"
                                        h == 16 -> "Conclave"
                                        else -> ""
                                    }
                                },
                                onHouseClick = { idx -> inspectorHouseIndex = idx }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val bmp = ShieldVisualExporter.renderShieldBitmap(
                                            titleFr = "Oracle — ${currentResult.selectedTaskin.nameFr}",
                                            subtitleFr = "Ḍamīr : M${currentResult.primaryDamir.houseNumber} (${currentResult.primaryDamir.houseMeta.nameFr})",
                                            houses = currentResult.houses,
                                            footerLines = listOf(
                                                currentResult.pronouncement.verdictHeadlineFr,
                                                "Juge M15 : ${WestAfricanFigureNames.nameForId(currentResult.houses[14].id)}"
                                            )
                                        )
                                        ShieldVisualExporter.sharePng(context, bmp, "oracle_8422", "Exporter l’Oracle 8/4/2/2 (PNG)")
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("oracle_export_png_btn"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PNG 8/4/2/2", fontSize = 12.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val bmp = ShieldVisualExporter.renderShieldBitmap(
                                            titleFr = "Oracle — ${currentResult.selectedTaskin.nameFr}",
                                            subtitleFr = "Ḍamīr : M${currentResult.primaryDamir.houseNumber} (${currentResult.primaryDamir.houseMeta.nameFr})",
                                            houses = currentResult.houses,
                                            footerLines = listOf(
                                                currentResult.pronouncement.verdictHeadlineFr,
                                                "Juge M15 : ${WestAfricanFigureNames.nameForId(currentResult.houses[14].id)}"
                                            )
                                        )
                                        ShieldVisualExporter.sharePdf(context, bmp, "oracle_8422", "Exporter l’Oracle 8/4/2/2 (PDF)")
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("oracle_export_pdf_btn"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PDF 8/4/2/2", fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                item {
                    OracleDamirRevelationCard(
                        result = currentResult,
                        notationMode = notationMode,
                        onInspectHouse = { idx -> inspectorHouseIndex = idx }
                    )
                }

                item {
                    OracleTaskinComparisonCard(
                        mothers = currentResult.mothers,
                        activeTaskinId = selectedTaskinId,
                        isDuelMode = consultationMode == OracleConsultationMode.DUEL,
                        onSelectTaskin = { id -> viewModel.selectOracleTaskin(id) }
                    )
                }

                item {
                    val matrix = remember(currentResult.mothers, activeModel, alQawlData, bulughData) {
                        ExpertAnalysisEngine.computeMultiTaskinMatrix(
                            mothers = currentResult.mothers,
                            model = activeModel,
                            alQawlData = alQawlData,
                            bulughData = bulughData
                        )
                    }
                    MultiTaskinMatrixCard(
                        matrix = matrix,
                        selectedTaskinId = selectedTaskinId,
                        onSelectTaskin = { id -> viewModel.selectOracleTaskin(id) }
                    )
                }

                item {
                    OracleMasterPronouncementCard(
                        result = currentResult,
                        aiState = oracleAiState,
                        tts = tts,
                        onConsultAiMaster = { viewModel.consultOracleAsMasterAi(forceOffline = false) },
                        onConsultOfflineMaster = { viewModel.consultOracleAsMasterAi(forceOffline = true) },
                        onOpenCitation = { ms, page -> viewModel.openCourseReference(ms, page) },
                        onSave = {
                            val aiText = (oracleAiState as? RamlInterpretationState.Success)?.fullText
                            viewModel.saveOracleConsultationToHistory(currentResult, aiText)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Consultation Oracle enregistrée dans l’historique")
                            }
                        },
                        onExport = {
                            val aiText = (oracleAiState as? RamlInterpretationState.Success)?.fullText
                            val readingText = buildString {
                                append(currentResult.formatFullVerdictForShare(activeModel, alQawlData, bulughData))
                                if (!aiText.isNullOrBlank()) {
                                    appendLine()
                                    appendLine()
                                    appendLine("--- AUDIENCE DIRECTE DU MAÎTRE (IA) ---")
                                    appendLine(aiText)
                                }
                            }
                            val reading = SavedRamlReading(
                                id = "oracle_export_${System.currentTimeMillis()}",
                                timestampMs = System.currentTimeMillis(),
                                titleFr = "Oracle (${currentResult.selectedTaskin.nameFr})",
                                titleAr = currentResult.selectedTaskin.nameAr,
                                question = silentIntention.trim().ifBlank {
                                    "Ḍamīr révélé : M${currentResult.primaryDamir.houseNumber} (${currentResult.primaryDamir.houseMeta.nameFr})"
                                },
                                houseIds = currentResult.houses.map { it.id },
                                overriddenIndices = emptySet(),
                                interpretationText = readingText
                            )
                            exporter.requestExport(ExportPayload.SingleReading(reading))
                        },
                        onShare = {
                            val text = currentResult.formatFullVerdictForShare(activeModel, alQawlData, bulughData)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Oracle Khatam & Raml")
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Partager le verdict de l’Oracle"))
                        }
                    )
                }
            }
        }

        if (isWideTablet) {
            Row(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(0.46f).fillMaxHeight().testTag("oracle_screen_list"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = leftPaneItems
                )
                VerticalDivider()
                LazyColumn(
                    modifier = Modifier.weight(0.54f).fillMaxHeight(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (oracleResult == null) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text(
                                    text = "Configurez le Taskīn et les 4 Mères à gauche, puis touchez « Révéler » pour afficher ici le bouclier 8/4/2/2, la matrice Multi-Taskīn et le prononcé du Maître.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        rightPaneItems()
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().testTag("oracle_screen_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                leftPaneItems()
                rightPaneItems()
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        )
    }

    inspectorHouseIndex?.let { idx ->
        val houses = oracleResult?.houses ?: liveShield
        if (idx in houses.indices) {
            RamlHouseInspectorSheet(
                houseIndex = idx,
                allHouses = houses,
                notationMode = notationMode,
                onDismiss = { inspectorHouseIndex = null },
                onEditRequested = null
            )
        }
    }

    if (showSandRitual) {
        SandStrikeRitualSheet(
            notationMode = notationMode,
            onDismiss = { showSandRitual = false },
            onComplete = { rowsByMother ->
                rowsByMother.take(4).forEachIndexed { idx, rows ->
                    viewModel.setOracleMother(idx, GeomancyEngine.findFigureByRows(rows.take(4)))
                }
                showSandRitual = false
            }
        )
    }

    visionResult?.let { scanned ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissVisionResult() },
            title = { Text("Figures détectées (Gemini Vision)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = scanned.confidenceNote.ifBlank { "Vérifiez les 4 Mères extraites de votre photo avant de les appliquer." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    scanned.motherIds.take(4).forEachIndexed { idx, figId ->
                        val fig = GeomancyEngine.figureById(figId)
                        Text(
                            text = "M${idx + 1} : ${WestAfricanFigureNames.nameForId(fig.id)} (${fig.binaryCode})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.applyVisionCastResult(forOracle = true) },
                    modifier = Modifier.testTag("oracle_vision_apply_btn")
                ) { Text("Appliquer") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissVisionResult() }) { Text("Annuler") }
            }
        )
    }
}
