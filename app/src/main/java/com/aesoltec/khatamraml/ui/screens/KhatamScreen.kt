package com.aesoltec.khatamraml.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.khatamraml.data.KnowledgeCitation
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.data.ResponseSource
import com.aesoltec.khatamraml.khatam.AbjadCalculator
import com.aesoltec.khatamraml.khatam.FawatihDaySpec
import com.aesoltec.khatamraml.khatam.KhatamOrder
import com.aesoltec.khatamraml.khatam.KhatamSquareResult
import com.aesoltec.khatamraml.khatam.KhatamUiState
import com.aesoltec.khatamraml.khatam.khatamWeekSpecs
import com.aesoltec.khatamraml.ui.AiViewModel
import com.aesoltec.khatamraml.ui.DayZikr
import com.aesoltec.khatamraml.ui.components.AiSourceBadge
import com.aesoltec.khatamraml.ui.components.KhatamSquareBoard
import com.aesoltec.khatamraml.ui.components.ManuscriptCitationsRow
import com.aesoltec.khatamraml.ui.components.SahelianChevronBorder
import com.aesoltec.khatamraml.ui.components.SealOfSolomonEmblem
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import com.aesoltec.khatamraml.data.db.TasbihLogEntity
import com.aesoltec.khatamraml.export.ShieldVisualExporter
import com.aesoltec.khatamraml.ui.components.PersistentTasbihTrackerCard
import com.aesoltec.khatamraml.ui.components.PlanetaryHoursCard
import com.aesoltec.khatamraml.ui.theme.SahelCrimson
import com.aesoltec.khatamraml.ui.theme.SahelGoldRim
import com.aesoltec.khatamraml.ui.theme.SahelSandOchre

private val quickKhatamIntents = listOf(
    "Protection & Désenvoûtement",
    "Ouverture & Rizq",
    "Paix & Sagesse",
    "Guérison & Santé",
    "Réussite & Élévation"
)

private val fawatihLetters = listOf("ف", "ج", "ش", "ث", "ظ", "خ", "ز")

@Composable
fun KhatamScreen(viewModel: AiViewModel) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val khatamState by viewModel.khatamState.collectAsStateWithLifecycle()
    val khatamSource by viewModel.khatamSource.collectAsStateWithLifecycle()
    val khatamCitations by viewModel.khatamCitations.collectAsStateWithLifecycle()
    val zikrList = viewModel.weeklyZikrList
    val recentTasbihLogs by viewModel.recentTasbihLogs.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // En-tête sahélien authentique
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SealOfSolomonEmblem(sizeDp = 46.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Khatam Souleyman",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "خاتم سليمان • Sceaux, Awfāq & 7 Fawātiḥ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Sous-onglets : Constructeur IA | Zikr 7 jours | Grille 7×7
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf("Constructeur IA", "Zikr (7 Jours)", "Grille 7×7")
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedSubTab == idx,
                    onClick = { selectedSubTab = idx },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("khatam_subtab_$idx"),
                    label = {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SahelCrimson,
                        selectedLabelColor = SahelGoldRim
                    )
                )
            }
        }

        when (selectedSubTab) {
            0 -> KhatamBuilderTab(
                state = khatamState,
                source = khatamSource,
                citations = khatamCitations,
                onGenerate = { intent, sacredName, order, daySpec ->
                    viewModel.generateKhatamSquare(intent, sacredName, order, daySpec, forceOffline = false)
                },
                onGenerateOffline = { intent, sacredName, order, daySpec ->
                    viewModel.generateKhatamSquare(intent, sacredName, order, daySpec, forceOffline = true)
                },
                onOpenCitation = { ms, page -> viewModel.openCourseReference(ms, page) },
                onReset = { viewModel.clearKhatamResult() }
            )
            1 -> KhatamZikrTab(
                zikrList = zikrList,
                recentTasbihLogs = recentTasbihLogs,
                onIncrementTasbih = { slot, delta, dayFr -> viewModel.incrementTasbih(slot, delta, dayFr) },
                onResetTodayTasbih = { dayFr -> viewModel.resetTodayTasbih(dayFr) }
            )
            else -> KhatamFawatihMatrixTab()
        }
    }
}

@Composable
private fun KhatamBuilderTab(
    state: KhatamUiState,
    source: ResponseSource?,
    citations: List<KnowledgeCitation>,
    onGenerate: (String, String, KhatamOrder, FawatihDaySpec) -> Unit,
    onGenerateOffline: (String, String, KhatamOrder, FawatihDaySpec) -> Unit,
    onOpenCitation: (ManuscriptId, Int) -> Unit,
    onReset: () -> Unit
) {
    var intentInput by remember { mutableStateOf("") }
    var sacredNameInput by remember { mutableStateOf("") }
    var selectedOrder by remember { mutableStateOf(KhatamOrder.MUTHALLATH) }
    var selectedDayIndex by remember { mutableIntStateOf(0) }
    var useArabicNumerals by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val liveAbjad = remember(sacredNameInput) { AbjadCalculator.compute(sacredNameInput) }
    val selectedDay = khatamWeekSpecs[selectedDayIndex]
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PlanetaryHoursCard()

        // Formulaire d'intention spirituelle
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Composer un carré magique (Wafq)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = intentInput,
                    onValueChange = { intentInput = it },
                    label = { Text("Intention spirituelle (du‘ā’ / but)") },
                    placeholder = { Text("Ex: Protection de ma maison et ouverture dans mon travail") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("khatam_intent_input"),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2,
                    maxLines = 4
                )

                // Intentions rapides
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickKhatamIntents) { suggestion ->
                        SuggestionChip(
                            onClick = { intentInput = suggestion },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text(suggestion, fontSize = 12.sp) }
                        )
                    }
                }

                // Nom sacré optionnel + calcul Abjad Kabīr en direct
                OutlinedTextField(
                    value = sacredNameInput,
                    onValueChange = { sacredNameInput = it },
                    label = { Text("Nom ou mot sacré optionnel (arabe ou latin)") },
                    placeholder = { Text("Ex: يا فتاح ou Fattah ou prénom") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("khatam_name_input"),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        if (liveAbjad > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SahelCrimson,
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Text(
                                    text = "Abjad $liveAbjad",
                                    color = SahelGoldRim,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                )

                // Sélecteur d'ordre (3×3 jusqu'à 7×7)
                Text(
                    text = "Ordre du carré magique (3×3 à 7×7)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(KhatamOrder.entries) { order ->
                        val active = order == selectedOrder
                        FilterChip(
                            selected = active,
                            onClick = { selectedOrder = order },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("khatam_order_${order.size}"),
                            label = {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${order.labelFr} ${order.labelAr}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Base ${order.baseSum}",
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                // Sélecteur du jour de la semaine (Fawātiḥ)
                Text(
                    text = "Jour & Lettre Fawātiḥ : ${selectedDay.dayFr} (${selectedDay.fawatihLetter} — ${selectedDay.divineNameFr})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(khatamWeekSpecs) { idx, spec ->
                        FilterChip(
                            selected = idx == selectedDayIndex,
                            onClick = { selectedDayIndex = idx },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("khatam_day_$idx"),
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = spec.fawatihLetter,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = if (idx == selectedDayIndex) SahelGoldRim else SahelCrimson
                                    )
                                    Text(text = spec.dayFr, fontSize = 12.sp)
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SahelCrimson,
                                selectedLabelColor = SahelGoldRim
                            )
                        )
                    }
                }

                // Bouton principal (Gemini IA / Auto) + Bouton Hors-ligne Manuscrits
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            copiedFeedback = false
                            onGenerate(intentInput, sacredNameInput, selectedOrder, selectedDay)
                        },
                        enabled = state !is KhatamUiState.Loading && intentInput.isNotBlank(),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 50.dp)
                            .testTag("generate_khatam_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SahelCrimson,
                            contentColor = SahelGoldRim
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Générer (Gemini IA)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            copiedFeedback = false
                            onGenerateOffline(intentInput, sacredNameInput, selectedOrder, selectedDay)
                        },
                        enabled = state !is KhatamUiState.Loading && intentInput.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("generate_khatam_offline_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OfflinePin,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Hors-ligne",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // États de sortie
        when (state) {
            is KhatamUiState.Idle -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SealOfSolomonEmblem(sizeDp = 50.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Prêt à tracer votre Sceau",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Décrivez une intention sincère puis choisissez l'ordre et le jour. Le carré numérique, son verset de la Fātiḥa, le Zikr et la vérification des sommes seront générés automatiquement.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is KhatamUiState.Loading -> {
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = SahelCrimson)
                        Text(
                            text = "Calcul Abjad & génération du carré magique par Gemini...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            is KhatamUiState.Error -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Échec de la génération",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { onGenerateOffline(intentInput, sacredNameInput, selectedOrder, selectedDay) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("khatam_retry_offline_btn")
                            ) {
                                Icon(Icons.Default.OfflinePin, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Générer hors-ligne")
                            }
                            TextButton(
                                onClick = { onGenerate(intentInput, sacredNameInput, selectedOrder, selectedDay) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Réessayer")
                            }
                        }
                    }
                }
            }

            is KhatamUiState.Success -> {
                val res = state.result
                KhatamSquareBoard(
                    result = res,
                    useArabicNumerals = useArabicNumerals,
                    onToggleNumerals = { useArabicNumerals = !useArabicNumerals }
                )

                // Boutons Copier & Réinitialiser
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(res.toShareableText(useArabicNumerals)))
                            copiedFeedback = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("khatam_copy_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (copiedFeedback) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (copiedFeedback) "Copié !" else "Copier le Sceau")
                    }
                    OutlinedButton(
                        onClick = {
                            copiedFeedback = false
                            onReset()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("khatam_reset_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Effacer", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Nouveau")
                    }
                }

                // Export visuel PNG & PDF imprimable
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val bmp = ShieldVisualExporter.renderKhatamBitmap(res)
                            ShieldVisualExporter.sharePng(context, bmp, "khatam_${res.gridSize}x${res.gridSize}", "Exporter le Khatam en PNG")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("khatam_export_png_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Exporter PNG")
                    }
                    OutlinedButton(
                        onClick = {
                            val bmp = ShieldVisualExporter.renderKhatamBitmap(res)
                            ShieldVisualExporter.sharePdf(context, bmp, "khatam_${res.gridSize}x${res.gridSize}", "Exporter le Khatam en PDF")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("khatam_export_pdf_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Exporter PDF")
                    }
                }

                // Fiche spirituelle détaillée
                KhatamSpiritualGuideCard(
                    result = res,
                    source = source,
                    citations = citations,
                    onOpenCitation = onOpenCitation
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun KhatamSpiritualGuideCard(
    result: KhatamSquareResult,
    source: ResponseSource? = null,
    citations: List<KnowledgeCitation> = emptyList(),
    onOpenCitation: (ManuscriptId, Int) -> Unit = { _, _ -> }
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Guide Spirituel & Pratique",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (source != null) {
                AiSourceBadge(source = source)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (result.divineNameAr.isNotBlank() || result.divineNameTranslit.isNotBlank()) {
                GuideRow(
                    label = "Nom Divin associé",
                    value = "${result.divineNameAr} (${result.divineNameTranslit}) • Lettre ${result.fawatihLetterAr} • Abjad ${result.abjadTotal}"
                )
            }
            if (result.sacredVerseAr.isNotBlank() || result.sacredVerseFr.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = result.sacredVerseAr,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "« ${result.sacredVerseFr} »",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            GuideRow(
                label = "Jour, Horaire & Zikr",
                value = "${result.recommendedDay} • ${result.recommendedTime} • ${result.recommendedZikrCount}× récitations"
            )
            if (result.incenseNote.isNotBlank()) {
                GuideRow(label = "Encens / Fumigation", value = result.incenseNote)
            }
            if (result.ritualInstructions.isNotBlank()) {
                GuideRow(label = "Instructions traditionnelles", value = result.ritualInstructions)
            }
            if (result.spiritualCommentary.isNotBlank()) {
                GuideRow(label = "Commentaire des Asrars", value = result.spiritualCommentary)
            }
            if (citations.isNotEmpty()) {
                ManuscriptCitationsRow(
                    citations = citations,
                    onOpenCitation = onOpenCitation
                )
            }
        }
    }
}

@Composable
private fun GuideRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun KhatamZikrTab(
    zikrList: List<DayZikr>,
    recentTasbihLogs: List<TasbihLogEntity> = emptyList(),
    onIncrementTasbih: (String, Int, String) -> Unit = { _, _, _ -> },
    onResetTodayTasbih: (String) -> Unit = {}
) {
    val tasbihCounts = remember { mutableStateMapOf<Int, Int>() }
    val todayDayIdx = remember {
        val dow = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)
        // Calendar: SUN=1 .. SAT=7 -> specs start at Sunday=0
        (dow - 1).coerceIn(0, (khatamWeekSpecs.size - 1).coerceAtLeast(0))
    }
    val todaySpec = khatamWeekSpecs.getOrNull(todayDayIdx)
    val todayZikr = zikrList.getOrNull(todayDayIdx)
    val todayKey = remember {
        val cal = java.util.Calendar.getInstance()
        String.format(java.util.Locale.US, "%04d-%02d-%02d", cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
    }
    val todayLog = recentTasbihLogs.firstOrNull { it.dateKey == todayKey }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        if (todaySpec != null && todayZikr != null) {
            item {
                PersistentTasbihTrackerCard(
                    todayLog = todayLog,
                    recentLogs = recentTasbihLogs,
                    dayLabelFr = todaySpec.dayFr,
                    verseLabel = "Verset : ${todayZikr.quranVerse.take(40)}",
                    nameLabel = "Nom Divin : ${todaySpec.divineNameFr}",
                    secretLabel = "Zikr : ${todayZikr.primaryZikr.take(40)}",
                    onIncrement = { slot, delta -> onIncrementTasbih(slot, delta, todaySpec.dayFr) },
                    onResetToday = { onResetTodayTasbih(todaySpec.dayFr) }
                )
            }
        }
        item {
            Text(
                text = "Récitation quotidienne (100× matin après Fajr ou soir avant le coucher) selon les 7 versets d'Umm al-Kitāb (La Fātiḥa).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        itemsIndexed(zikrList) { index, dayZikr ->
            val spec = khatamWeekSpecs.getOrNull(index)
            val count = tasbihCounts[index] ?: 0
            ZikrCard(
                item = dayZikr,
                spec = spec,
                count = count,
                onIncrement = { tasbihCounts[index] = (count + 1).coerceAtMost(100) },
                onReset = { tasbihCounts[index] = 0 },
                dayIndex = index
            )
        }
    }
}

@Composable
fun ZikrCard(
    item: DayZikr,
    spec: FawatihDaySpec? = null,
    count: Int = 0,
    onIncrement: () -> Unit = {},
    onReset: () -> Unit = {},
    dayIndex: Int = 0
) {
    val completed = count >= 100
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            width = if (completed) 1.5.dp else 1.dp,
            color = if (completed) Color(0xFF2E7D32) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (spec != null) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SahelCrimson)
                                .border(1.2.dp, SahelGoldRim, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = spec.fawatihLetter,
                                color = SahelGoldRim,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }
                    }
                    Column {
                        Text(
                            text = item.day,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (spec != null) {
                            Text(
                                text = "${spec.dayAr} • ${spec.planetFr} • Ange ${spec.angelFr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.Default.WbSunny,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(text = "Coran : ${item.quranVerse}", style = MaterialTheme.typography.bodyMedium)
            Text(text = "Zikr : ${item.primaryZikr}", style = MaterialTheme.typography.bodyMedium)
            Text(text = "Noms / Asrars : ${item.secretNames}", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Bienfait : ${item.description}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Compteur Tasbīḥ interactif 0 / 100
            LinearProgressIndicator(
                progress = { (count / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (completed) Color(0xFF2E7D32) else SahelCrimson,
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (completed) "Tasbīḥ accompli : 100 / 100 ✓" else "Tasbīḥ : $count / 100",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (completed) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onReset,
                        enabled = count > 0,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("zikr_reset_$dayIndex"),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Réinitialiser compteur", modifier = Modifier.size(16.dp))
                    }
                    Button(
                        onClick = onIncrement,
                        enabled = !completed,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("zikr_tap_$dayIndex"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SahelCrimson,
                            contentColor = SahelGoldRim
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("1", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun KhatamFawatihMatrixTab() {
    val scrollState = rememberScrollState()
    val sandBrush = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFEBD09C), Color(0xFFDAB173), Color(0xFFC89654))
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(2.dp, SahelSandOchre),
            shadowElevation = 4.dp,
            color = Color.Transparent
        ) {
            Column(modifier = Modifier.background(sandBrush)) {
                SahelianChevronBorder(height = 12.dp, color = SahelGoldRim, tintBg = SahelCrimson)
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.GridOn, contentDescription = null, tint = SahelCrimson)
                        Column {
                            Text(
                                text = "Matrice 7×7 des Lettres Fawātiḥ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF221409)
                            )
                            Text(
                                text = "Khatam Souleyman AS — p. 3 (ف ج ش ث ظ خ ز)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF4F341D)
                            )
                        }
                    }

                    // Grille 7×7 décalée circulairement (sens traditionnel Droite → Gauche)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, SahelCrimson, RoundedCornerShape(10.dp))
                            .padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (row in 0 until 7) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                // Sens arabe RTL (colonne 6 à gauche, 0 à droite)
                                for (col in 6 downTo 0) {
                                    val letter = fawatihLetters[(row + col) % 7]
                                    val isDiagonal = row == col
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (isDiagonal) SahelCrimson
                                                else Color(0xFFF6E3BF).copy(alpha = 0.88f)
                                            )
                                            .border(
                                                0.8.dp,
                                                if (isDiagonal) SahelGoldRim else SahelSandOchre,
                                                RoundedCornerShape(6.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = letter,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isDiagonal) SahelGoldRim else Color(0xFF221409)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Remplissage traditionnel de droite à gauche. Chaque ligne effectue une permutation circulaire des 7 Fawātiḥ de la sourate Al-Fātiḥa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF3E2613)
                    )
                }
                SahelianChevronBorder(height = 12.dp, color = SahelGoldRim, tintBg = SahelCrimson)
            }
        }

        // Les 3 pratiques traditionnelles (khatam.json p. 2)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Les 3 Pratiques Traditionnelles (Manuscrit p. 2)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                GuideRow(
                    label = "1. Port sur soi (Talisman)",
                    value = "Écrire le khatim sur une feuille blanche sans lignes et le garder sur soi en permanence."
                )
                GuideRow(
                    label = "2. Encensement (Fumigation)",
                    value = "Écrire une seule fois puis encenser légèrement le corps chaque jour (selon la réponse du maître p. 4)."
                )
                GuideRow(
                    label = "3. Lavage (Mā’ / Eau bénite)",
                    value = "Écrire chaque jour et se laver avec l'eau, une fois ou en répétant jusqu'à satisfaction."
                )
                Text(
                    text = "Heures conseillées : chaque matin après la prière de Fajr ou chaque soir avant le coucher.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
