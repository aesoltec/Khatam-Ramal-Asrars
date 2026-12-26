package com.aesoltec.khatamraml.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.khatamraml.R
import com.aesoltec.khatamraml.data.KnowledgeCitation
import com.aesoltec.khatamraml.data.LocalRamlStore
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.data.ResponseSource
import com.aesoltec.khatamraml.data.SavedRamlReading
import com.aesoltec.khatamraml.export.ExportPayload
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.LocalAlQawlBookData
import com.aesoltec.khatamraml.geomancy.LocalBulughBookData
import com.aesoltec.khatamraml.geomancy.LocalNotationModel
import com.aesoltec.khatamraml.geomancy.NotationModelResolver
import com.aesoltec.khatamraml.ui.AiViewModel
import com.aesoltec.khatamraml.ui.RamlInterpretationState
import com.aesoltec.khatamraml.ui.components.AiSourceBadge
import com.aesoltec.khatamraml.ui.components.GeomanticShieldBoard
import com.aesoltec.khatamraml.ui.components.ManuscriptCitationsRow
import com.aesoltec.khatamraml.ui.components.RamlDamirCalculatorCard
import com.aesoltec.khatamraml.ui.components.RamlElementBalanceCard
import com.aesoltec.khatamraml.ui.components.RamlFigurePickerSheet
import com.aesoltec.khatamraml.ui.components.RamlHistorySheet
import com.aesoltec.khatamraml.ui.components.RamlHouseInspectorSheet
import com.aesoltec.khatamraml.ui.components.RamlTierCard
import com.aesoltec.khatamraml.ui.components.SahelianChevronBorder
import com.aesoltec.khatamraml.ui.components.SahelianTalismanDiamond
import com.aesoltec.khatamraml.ui.components.SandStrikeRitualSheet
import com.aesoltec.khatamraml.ui.components.rememberGeomancyExporter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import com.aesoltec.khatamraml.export.ShieldVisualExporter
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames
import com.aesoltec.khatamraml.ui.UiState
import com.aesoltec.khatamraml.ui.components.TtsReadAloudButton
import com.aesoltec.khatamraml.ui.components.TtsSpeakerController
import com.aesoltec.khatamraml.ui.components.VoiceDictationButton
import com.aesoltec.khatamraml.ui.components.rememberTtsSpeaker
import com.aesoltec.khatamraml.ui.theme.SahelCrimson
import com.aesoltec.khatamraml.ui.theme.SahelGoldRim
import com.aesoltec.khatamraml.ui.theme.SahelSandGold
import com.aesoltec.khatamraml.ui.theme.SahelSandOchre
import kotlinx.coroutines.launch

private val quickRamlTopics = listOf(
    "Lecture générale" to "Donne une lecture générale complète de ce tirage : situation actuelle, dynamique et conseil spirituel.",
    "Voyage" to "Quel est le présage concernant mon prochain voyage ?",
    "Commerce & Rizq" to "Comment évoluera mon commerce et mon ouverture financière (Rizq) ?",
    "Santé" to "Quelle indication donnent les maisons géomantiques sur la santé et le rétablissement ?",
    "Mariage" to "Quelle est l'issue d'un projet de mariage ou d'union ?",
    "Procès / Dispute" to "Comment se terminera ce différend ou cette affaire juridique ?",
    "Nouvelle cachée" to "Quelle vérité cachée se révèle dans les Témoins et le Juge (M13–M15) ?"
)

@Composable
fun RamlScreen(viewModel: AiViewModel) {
    val activeTheme by viewModel.activeShieldTheme.collectAsStateWithLifecycle()
    val notationMode by viewModel.notationMode.collectAsStateWithLifecycle()
    val overriddenIndices by viewModel.overriddenHouseIndices.collectAsStateWithLifecycle()
    val interpState by viewModel.ramlInterpretationState.collectAsStateWithLifecycle()
    val savedReadings by viewModel.savedReadings.collectAsStateWithLifecycle()
    val visionState by viewModel.visionScanState.collectAsStateWithLifecycle()
    val visionResult by viewModel.lastVisionResult.collectAsStateWithLifecycle()

    val houses = activeTheme.houses
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }
    val exporter = rememberGeomancyExporter(snackbarHostState = snackbarHostState)
    val coroutineScope = rememberCoroutineScope()
    val tts = rememberTtsSpeaker()
    val copiedToast = stringResource(R.string.raml_copied_toast)
    val savedToast = stringResource(R.string.raml_save_toast)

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

    var questionInput by remember { mutableStateOf("") }
    var showShieldPreview by remember { mutableStateOf(false) }
    var showSandRitual by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var pickerHouseIndex by remember { mutableStateOf<Int?>(null) }
    var inspectorHouseIndex by remember { mutableStateOf<Int?>(null) }

    val currentInterpretationText = when (val s = interpState) {
        is RamlInterpretationState.Success -> s.fullText
        is RamlInterpretationState.Streaming -> s.partialText
        else -> ""
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with Talisman Diamond & Notation toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val judgeFig = houses.getOrNull(14)
                if (judgeFig != null) {
                    SahelianTalismanDiamond(figure = judgeFig, sizeDp = 46.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.raml_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.raml_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = { viewModel.setNotationMode((notationMode + 1) % 3) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("raml_notation_toggle_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    val label = when (notationMode) {
                        0 -> "Éléments"
                        1 -> "• / —"
                        else -> "Sable ✦"
                    }
                    Text(text = label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }

            SahelianChevronBorder(
                height = 10.dp,
                color = SahelGoldRim,
                tintBg = SahelCrimson,
                modifier = Modifier.clip(RoundedCornerShape(4.dp))
            )

            // Primary Casting Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.generateRandomShield()
                    },
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 50.dp)
                        .testTag("raml_random_cast_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SahelCrimson,
                        contentColor = SahelGoldRim
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.raml_cast_random),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = { showSandRitual = true },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("raml_sand_ritual_btn"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.raml_sand_strikes),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = { viewModel.setActiveTab(3) },
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("raml_open_takht_card"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "Ouvrir dans le Takht complet",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Secondary Utility Actions: History, Save, Share
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showHistorySheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("raml_history_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (savedReadings.isNotEmpty()) "Historique (${savedReadings.size})" else "Historique",
                        maxLines = 1,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = { viewModel.openDamirGuide() },
                    enabled = houses.size >= 16,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("raml_open_damir_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.raml_open_damir_btn),
                        maxLines = 1,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = visionState !is UiState.Loading,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("raml_vision_scan_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    if (visionState is UiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Scanner une photo de tirage (Gemini Vision)", modifier = Modifier.size(18.dp))
                    }
                }

                OutlinedButton(
                    onClick = {
                        viewModel.saveCurrentReading(questionInput, currentInterpretationText)
                        coroutineScope.launch { snackbarHostState.showSnackbar(savedToast) }
                    },
                    enabled = houses.size >= 16,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("raml_save_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdd,
                        contentDescription = stringResource(R.string.raml_save_desc),
                        modifier = Modifier.size(18.dp)
                    )
                }

                OutlinedButton(
                    onClick = {
                        val summary = LocalRamlStore.formatCastSummaryForShare(
                            titleFr = activeTheme.titleFr,
                            titleAr = activeTheme.titleAr,
                            question = questionInput,
                            houses = houses,
                            overriddenIndices = overriddenIndices,
                            interpretationText = currentInterpretationText
                        )
                        shareText(context, summary)
                    },
                    enabled = houses.size >= 16,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("raml_share_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = stringResource(R.string.raml_share_desc),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Cast origin & Study Mode override banner
            if (overriddenIndices.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SahelCrimson.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, SahelCrimson.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.raml_study_mode_banner),
                                style = MaterialTheme.typography.labelMedium,
                                color = SahelCrimson,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Modifiées : ${overriddenIndices.sorted().joinToString(", ") { "M${it + 1}" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { viewModel.recomputeCanonicalFromMothers() },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("raml_recompute_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.raml_recompute_canonical), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (houses.size >= 16) {
                // Tier 1: Mothers (M1–M4)
                RamlTierCard(
                    titleFr = "Les 4 Mères",
                    titleAr = "الأمهات (M1–M4)",
                    subtitle = "Fondation du tirage • Touchez une figure pour la sélectionner",
                    houseIndicesRtl = listOf(3, 2, 1, 0),
                    houses = houses,
                    notationMode = notationMode,
                    overriddenIndices = overriddenIndices,
                    editable = true,
                    accentColor = SahelCrimson,
                    onHouseTap = { idx -> pickerHouseIndex = idx },
                    onHouseInspect = { idx -> inspectorHouseIndex = idx }
                )

                // Tier 2: Daughters (M5–M8)
                RamlTierCard(
                    titleFr = "Les 4 Filles",
                    titleAr = "البنات (M5–M8)",
                    subtitle = "Dérivées des rangs horizontaux des Mères • Touchez pour ajuster",
                    houseIndicesRtl = listOf(7, 6, 5, 4),
                    houses = houses,
                    notationMode = notationMode,
                    overriddenIndices = overriddenIndices,
                    editable = true,
                    accentColor = SahelSandOchre,
                    onHouseTap = { idx -> pickerHouseIndex = idx },
                    onHouseInspect = { idx -> inspectorHouseIndex = idx }
                )

                // Tier 3: Nephews (M9–M12)
                RamlTierCard(
                    titleFr = "Les 4 Nièces",
                    titleAr = "الأحفاد (M9–M12)",
                    subtitle = "M9=M1+M2 • M10=M3+M4 • M11=M5+M6 • M12=M7+M8",
                    houseIndicesRtl = listOf(11, 10, 9, 8),
                    houses = houses,
                    notationMode = notationMode,
                    overriddenIndices = overriddenIndices,
                    editable = true,
                    accentColor = SahelSandGold,
                    onHouseTap = { idx -> pickerHouseIndex = idx },
                    onHouseInspect = { idx -> inspectorHouseIndex = idx }
                )

                // Tier 4: Witnesses, Judge & Conclave (M13–M16)
                val judge = houses[14]
                val activeModel = LocalNotationModel.current
                val alQawlData = LocalAlQawlBookData.current
                val bulughData = LocalBulughBookData.current
                val judgeResolvedElem = remember(judge, activeModel, alQawlData, bulughData) {
                    NotationModelResolver.resolveFigure(judge, activeModel, alQawlData, bulughData).element.element ?: judge.element
                }
                val isPair = judge.dotCount % 2 == 0
                RamlTierCard(
                    titleFr = "Témoins, Juge & Conclave",
                    titleAr = "الشاهدان والميزان (M13–M16)",
                    subtitle = "Touchez M13–M14 pour ajuster • M15 : ${judge.dotCount} pts (${if (isPair) "Pair ✓" else "Impair — étude"})",
                    houseIndicesRtl = listOf(15, 14, 13, 12),
                    houses = houses,
                    notationMode = notationMode,
                    overriddenIndices = overriddenIndices,
                    editable = false,
                    accentColor = Color(judgeResolvedElem.colorHex),
                    onHouseTap = { idx ->
                        if (idx in 12..13) pickerHouseIndex = idx else inspectorHouseIndex = idx
                    },
                    onHouseInspect = { idx -> inspectorHouseIndex = idx }
                )

                // Elemental Balance Bar
                RamlElementBalanceCard(houses = houses)

                // Expandable full 16-house shield preview
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { showShieldPreview = !showShieldPreview }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("raml_toggle_shield_preview"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(
                                    if (showShieldPreview) R.string.raml_shield_preview_hide
                                    else R.string.raml_shield_preview_show
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (showShieldPreview) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        AnimatedVisibility(visible = showShieldPreview) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GeomanticShieldBoard(
                                    houses = houses,
                                    notationMode = notationMode,
                                    compact = true,
                                    onHouseClick = { idx -> inspectorHouseIndex = idx }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val bmp = ShieldVisualExporter.renderShieldBitmap(
                                                titleFr = activeTheme.titleFr,
                                                subtitleFr = questionInput.ifBlank { activeTheme.titleAr },
                                                houses = houses,
                                                footerLines = listOfNotNull(
                                                    "Juge M15 : ${WestAfricanFigureNames.nameForId(houses[14].id)} (${houses[14].binaryCode})",
                                                    "Conclave M16 : ${WestAfricanFigureNames.nameForId(houses[15].id)} (${houses[15].binaryCode})"
                                                )
                                            )
                                            ShieldVisualExporter.sharePng(context, bmp, "bouclier_8422", "Exporter le bouclier 8/4/2/2 (PNG)")
                                        },
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("raml_export_png_btn"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("PNG 8/4/2/2", fontSize = 12.sp, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val bmp = ShieldVisualExporter.renderShieldBitmap(
                                                titleFr = activeTheme.titleFr,
                                                subtitleFr = questionInput.ifBlank { activeTheme.titleAr },
                                                houses = houses,
                                                footerLines = listOfNotNull(
                                                    "Juge M15 : ${WestAfricanFigureNames.nameForId(houses[14].id)} (${houses[14].binaryCode})",
                                                    "Conclave M16 : ${WestAfricanFigureNames.nameForId(houses[15].id)} (${houses[15].binaryCode})"
                                                )
                                            )
                                            ShieldVisualExporter.sharePdf(context, bmp, "bouclier_8422", "Exporter le bouclier 8/4/2/2 (PDF)")
                                        },
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("raml_export_pdf_btn"),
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
                }

                // Interactive Step-by-Step Damir Calculator (Mothers -> Witnesses -> Damir)
                RamlDamirCalculatorCard(
                    activeHouses = houses,
                    notationMode = notationMode,
                    onApplyToCast = { m1, m2, m3, m4, customM13, customM14 ->
                        viewModel.applyDamirCalculatorShield(
                            m1 = m1,
                            m2 = m2,
                            m3 = m3,
                            m4 = m4,
                            customM13 = customM13,
                            customM14 = customM14
                        )
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Calculateur du Ḍamīr appliqué au tirage actif")
                        }
                    },
                    onOpenDamirGuide = { viewModel.openDamirGuide() },
                    onExportDamirReport = { damirReport ->
                        exporter.requestExport(
                            ExportPayload.DamirReport(
                                titleFr = activeTheme.titleFr,
                                subtitleFr = "Calculateur interactif du Ḍamīr",
                                report = damirReport
                            )
                        )
                    }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Quick Topics
            Text(
                text = stringResource(R.string.raml_quick_topics),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickRamlTopics) { (chipLabel, promptText) ->
                    SuggestionChip(
                        onClick = { questionInput = promptText },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("raml_topic_$chipLabel"),
                        label = { Text(chipLabel, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                    )
                }
            }

            // Question Input (Optional) with voice dictation
            OutlinedTextField(
                value = questionInput,
                onValueChange = { questionInput = it },
                label = { Text(stringResource(R.string.raml_question_label)) },
                placeholder = { Text(stringResource(R.string.raml_question_placeholder)) },
                trailingIcon = {
                    VoiceDictationButton(
                        onTextRecognized = { spoken ->
                            questionInput = if (questionInput.isBlank()) spoken else "$questionInput $spoken"
                        },
                        modifier = Modifier.testTag("raml_voice_btn")
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("raml_question_input"),
                shape = RoundedCornerShape(14.dp),
                minLines = 2
            )

            val isBusy = interpState is RamlInterpretationState.Loading || interpState is RamlInterpretationState.Streaming
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.interpretActiveCast(questionInput) },
                    enabled = !isBusy && houses.size >= 16,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 52.dp)
                        .testTag("raml_consult_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SahelCrimson,
                        contentColor = SahelGoldRim
                    )
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = SahelGoldRim,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBusy) stringResource(R.string.raml_interpreting_status)
                        else stringResource(R.string.raml_interpret_btn),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { viewModel.interpretActiveCast(questionInput, forceOffline = true) },
                    enabled = !isBusy && houses.size >= 16,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("raml_consult_offline_btn"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Default.OfflinePin, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hors-ligne", fontWeight = FontWeight.SemiBold, maxLines = 1, fontSize = 12.5.sp)
                }
            }

            // Interpretation Result Card (Streaming / Success / Loading / Error)
            when (val state = interpState) {
                is RamlInterpretationState.Loading -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, SahelSandOchre)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = SahelCrimson)
                            Text(
                                text = stringResource(R.string.raml_interpreting_status),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                is RamlInterpretationState.Streaming -> {
                    InterpretationCard(
                        text = state.partialText,
                        isStreaming = true,
                        source = state.source,
                        citations = state.citations,
                        tts = tts,
                        onOpenCitation = { ms, page -> viewModel.openCourseReference(ms, page) },
                        onCopy = {
                            clipboard.setText(AnnotatedString(state.partialText))
                            coroutineScope.launch { snackbarHostState.showSnackbar(copiedToast) }
                        },
                        onShare = {
                            val summary = LocalRamlStore.formatCastSummaryForShare(
                                titleFr = activeTheme.titleFr,
                                titleAr = activeTheme.titleAr,
                                question = questionInput,
                                houses = houses,
                                overriddenIndices = overriddenIndices,
                                interpretationText = state.partialText
                            )
                            shareText(context, summary)
                        },
                        onExport = {
                            val reading = SavedRamlReading(
                                id = "active_${System.currentTimeMillis()}",
                                timestampMs = System.currentTimeMillis(),
                                titleFr = activeTheme.titleFr,
                                titleAr = activeTheme.titleAr,
                                question = questionInput,
                                houseIds = houses.map { it.id },
                                overriddenIndices = overriddenIndices,
                                interpretationText = state.partialText
                            )
                            exporter.requestExport(ExportPayload.SingleReading(reading))
                        }
                    )
                }
                is RamlInterpretationState.Success -> {
                    InterpretationCard(
                        text = state.fullText,
                        isStreaming = false,
                        source = state.source,
                        citations = state.citations,
                        tts = tts,
                        onOpenCitation = { ms, page -> viewModel.openCourseReference(ms, page) },
                        onCopy = {
                            clipboard.setText(AnnotatedString(state.fullText))
                            coroutineScope.launch { snackbarHostState.showSnackbar(copiedToast) }
                        },
                        onShare = {
                            val summary = LocalRamlStore.formatCastSummaryForShare(
                                titleFr = activeTheme.titleFr,
                                titleAr = activeTheme.titleAr,
                                question = questionInput,
                                houses = houses,
                                overriddenIndices = overriddenIndices,
                                interpretationText = state.fullText
                            )
                            shareText(context, summary)
                        },
                        onExport = {
                            val reading = SavedRamlReading(
                                id = "active_${System.currentTimeMillis()}",
                                timestampMs = System.currentTimeMillis(),
                                titleFr = activeTheme.titleFr,
                                titleAr = activeTheme.titleAr,
                                question = questionInput,
                                houseIds = houses.map { it.id },
                                overriddenIndices = overriddenIndices,
                                interpretationText = state.fullText
                            )
                            exporter.requestExport(ExportPayload.SingleReading(reading))
                        }
                    )
                }
                is RamlInterpretationState.Error -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = state.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            TextButton(
                                onClick = { viewModel.interpretActiveCast(questionInput) },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("raml_retry_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.raml_retry))
                            }
                        }
                    }
                }
                RamlInterpretationState.Idle -> {}
            }

            Spacer(modifier = Modifier.height(18.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        )
    }

    // Bottom Sheets
    pickerHouseIndex?.let { idx ->
        val fig = houses.getOrNull(idx)
        if (fig != null) {
            RamlFigurePickerSheet(
                houseIndex = idx,
                currentFigure = fig,
                notationMode = notationMode,
                onDismiss = { pickerHouseIndex = null },
                onSelectFigure = { selectedFig ->
                    viewModel.updateCastHouseFigure(idx, selectedFig)
                    pickerHouseIndex = null
                },
                onInspectDetails = {
                    pickerHouseIndex = null
                    inspectorHouseIndex = idx
                }
            )
        }
    }

    inspectorHouseIndex?.let { idx ->
        if (idx in houses.indices) {
            RamlHouseInspectorSheet(
                houseIndex = idx,
                allHouses = houses,
                notationMode = notationMode,
                onDismiss = { inspectorHouseIndex = null },
                onEditRequested = if (idx in 0..13) {
                    {
                        inspectorHouseIndex = null
                        pickerHouseIndex = idx
                    }
                } else null
            )
        }
    }

    if (showSandRitual) {
        SandStrikeRitualSheet(
            notationMode = notationMode,
            onDismiss = { showSandRitual = false },
            onComplete = { rowsByMother ->
                viewModel.applySixteenSandStrikes(rowsByMother)
                showSandRitual = false
            }
        )
    }

    if (showHistorySheet) {
        RamlHistorySheet(
            readings = savedReadings,
            notationMode = notationMode,
            onDismiss = { showHistorySheet = false },
            onLoadReading = { reading ->
                viewModel.loadSavedReading(reading)
                questionInput = reading.question
                showHistorySheet = false
            },
            onShareReading = { reading ->
                val readingHouses = reading.houseIds.map { GeomancyEngine.figureById(it) }
                val summary = LocalRamlStore.formatCastSummaryForShare(
                    titleFr = reading.titleFr,
                    titleAr = reading.titleAr,
                    question = reading.question,
                    houses = readingHouses,
                    overriddenIndices = reading.overriddenIndices,
                    interpretationText = reading.interpretationText
                )
                shareText(context, summary)
            },
            onDeleteReading = { id ->
                viewModel.deleteSavedReading(id)
            },
            onExportAll = {
                exporter.requestExport(ExportPayload.ReadingHistory(savedReadings))
            },
            onExportReading = { reading ->
                exporter.requestExport(ExportPayload.SingleReading(reading))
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
                    onClick = { viewModel.applyVisionCastResult(forOracle = false) },
                    modifier = Modifier.testTag("raml_vision_apply_btn")
                ) { Text("Appliquer") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissVisionResult() }) { Text("Annuler") }
            }
        )
    }
}

private fun shareText(context: Context, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Khatam & Raml — Tirage géomantique")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Partager ce tirage"))
}

@Composable
private fun InterpretationCard(
    text: String,
    isStreaming: Boolean,
    source: ResponseSource? = null,
    citations: List<KnowledgeCitation> = emptyList(),
    tts: TtsSpeakerController? = null,
    onOpenCitation: (ManuscriptId, Int) -> Unit = { _, _ -> },
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("raml_interpretation_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.2.dp, SahelSandOchre),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        tint = SahelCrimson,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.raml_interpretation_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (isStreaming) {
                        CircularProgressIndicator(
                            color = SahelCrimson,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Row {
                    if (tts != null) {
                        TtsReadAloudButton(
                            text = text,
                            tts = tts,
                            modifier = Modifier.testTag("raml_tts_btn")
                        )
                    }
                    IconButton(
                        onClick = onExport,
                        modifier = Modifier.testTag("raml_export_interpretation_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = stringResource(R.string.export_reading_desc),
                            tint = SahelCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("raml_share_interpretation_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.raml_share_desc),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("raml_copy_interpretation_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.raml_copy_interpretation),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (source != null) {
                AiSourceBadge(source = source)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 22.sp
            )
            if (citations.isNotEmpty()) {
                ManuscriptCitationsRow(
                    citations = citations,
                    onOpenCitation = onOpenCitation
                )
            }
        }
    }
}
