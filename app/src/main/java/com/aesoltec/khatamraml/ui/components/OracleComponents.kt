package com.aesoltec.khatamraml.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aesoltec.khatamraml.data.KnowledgeCitation
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.data.ResponseSource
import com.aesoltec.khatamraml.geomancy.DuelVictor
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.LocalAlQawlBookData
import com.aesoltec.khatamraml.geomancy.LocalBulughBookData
import com.aesoltec.khatamraml.geomancy.LocalNotationModel
import com.aesoltec.khatamraml.geomancy.NotationModelResolver
import com.aesoltec.khatamraml.geomancy.OracleConsultationEngine
import com.aesoltec.khatamraml.geomancy.OracleConsultationResult
import com.aesoltec.khatamraml.geomancy.OracleDuelAnalysis
import com.aesoltec.khatamraml.geomancy.OracleVerdictTone
import com.aesoltec.khatamraml.ui.RamlInterpretationState
import com.aesoltec.khatamraml.ui.theme.SahelCrimson
import com.aesoltec.khatamraml.ui.theme.SahelGoldRim
import com.aesoltec.khatamraml.ui.theme.SahelSandGold
import com.aesoltec.khatamraml.ui.theme.SahelSandOchre

@Composable
fun OracleMotherSlotRow(
    mothers: List<GeomanticFigure>,
    activeSlot: Int,
    notationMode: Int,
    onSelectSlot: (Int) -> Unit
) {
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        mothers.take(4).forEachIndexed { idx, fig ->
            val selected = activeSlot == idx
            val resolved = remember(fig.id, activeModel, alQawlData, bulughData) {
                NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 92.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectSlot(idx) }
                    .testTag("oracle_mother_slot_${idx + 1}"),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) SahelCrimson else SahelSandOchre.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Mère M${idx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) SahelCrimson else MaterialTheme.colorScheme.primary
                    )
                    GeomanticFigureGlyph(
                        rows = fig.rows,
                        notationMode = notationMode,
                        dotRadiusDp = 2.6.dp,
                        modifier = Modifier.size(28.dp, 34.dp)
                    )
                    Text(
                        text = resolved.primaryName,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun OracleFigurePaletteGrid(
    selectedFigureId: Int,
    notationMode: Int,
    onPickFigure: (GeomanticFigure) -> Unit
) {
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current
    val allFigs = GeomancyEngine.allFigures

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (rowIdx in 0 until 4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (colIdx in 0 until 4) {
                    val fig = allFigs[rowIdx * 4 + colIdx]
                    val isSelected = fig.id == selectedFigureId
                    val resolved = remember(fig.id, activeModel, alQawlData, bulughData) {
                        NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPickFigure(fig) }
                            .testTag("oracle_pick_fig_${fig.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) SahelCrimson.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) SahelCrimson else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            GeomanticFigureGlyph(
                                rows = fig.rows,
                                notationMode = notationMode,
                                dotRadiusDp = 2.1.dp,
                                modifier = Modifier.size(22.dp, 28.dp)
                            )
                            Text(
                                text = resolved.primaryName,
                                fontSize = 9.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) SahelCrimson else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OracleDamirRevelationCard(
    result: OracleConsultationResult,
    notationMode: Int,
    onInspectHouse: (Int) -> Unit
) {
    val primary = result.primaryDamir
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("oracle_damir_revelation_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, SahelCrimson.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = SahelCrimson)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Révélation du Ḍamīr (الضمير)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SahelCrimson
                    )
                    Text(
                        text = "Base : ${result.selectedTaskin.nameFr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onInspectHouse(primary.houseNumber - 1) }
                    .testTag("oracle_primary_damir_house_btn"),
                shape = RoundedCornerShape(14.dp),
                color = SahelCrimson.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, SahelCrimson.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GeomanticFigureGlyph(
                        rows = primary.figure.rows,
                        notationMode = notationMode,
                        dotRadiusDp = 3.4.dp,
                        modifier = Modifier.size(38.dp, 46.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "M${primary.houseNumber} · ${primary.houseMeta.nameFr}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SahelCrimson
                        )
                        Text(
                            text = "${primary.resolvedName} (${primary.aliKaitinaLabel}) · Score ${primary.score} pts",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        primary.reasonsFr.take(3).forEach { reason ->
                            Text(
                                text = "• $reason",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (result.restMatchesInTaskin.isNotEmpty()) {
                Text(
                    text = "Maisons au repos dans ce Taskīn : " +
                        result.restMatchesInTaskin.joinToString(" · ") { "M${it.houseNumber} (${it.figure.nameFr})" },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun OracleMasterPronouncementCard(
    result: OracleConsultationResult,
    aiState: RamlInterpretationState,
    onConsultAiMaster: () -> Unit,
    onConsultOfflineMaster: () -> Unit = {},
    onOpenCitation: (ManuscriptId, Int) -> Unit = { _, _ -> },
    onSave: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    tts: TtsSpeakerController? = null
) {
    val p = result.pronouncement
    val toneColor = when (p.verdictTone) {
        OracleVerdictTone.FAVORABLE -> Color(0xFF1B6B46)
        OracleVerdictTone.MITIGE -> Color(0xFF9A6612)
        OracleVerdictTone.VIGILANCE -> SahelCrimson
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("oracle_master_verdict_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, SahelSandGold.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = SahelCrimson)
                    Text(
                        text = "Prononcé du Maître Géomancien",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (tts != null) {
                        val speechText = "${p.verdictHeadlineFr}. ${p.masterGreetingFr} ${p.consultantPortraitFr}. ${p.damirRevelationFr}. ${p.taskinReadingFr}. ${p.courtVerdictFr}. ${p.masterAdviceFr}"
                        TtsReadAloudButton(
                            text = speechText,
                            tts = tts,
                            modifier = Modifier.testTag("oracle_tts_btn")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = toneColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, toneColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = p.verdictTone.labelFr,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = toneColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = toneColor.copy(alpha = 0.08f)
            ) {
                Text(
                    text = p.verdictHeadlineFr,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = toneColor,
                    modifier = Modifier.padding(12.dp)
                )
            }

            MasterSpeechSection(
                icon = Icons.Default.Person,
                title = "1. Parole d’ouverture & Portrait du Consultant (M1)",
                body = "${p.masterGreetingFr}\n\n${p.consultantPortraitFr}"
            )
            MasterSpeechSection(
                icon = Icons.Default.Visibility,
                title = "2. Révélation de ton Ḍamīr",
                body = p.damirRevelationFr
            )
            MasterSpeechSection(
                icon = Icons.Default.CheckCircle,
                title = "3. Lecture spécifique au ${result.selectedTaskin.nameFr}",
                body = p.taskinReadingFr
            )
            MasterSpeechSection(
                icon = Icons.Default.Gavel,
                title = "4. Sentence des Témoins (M13–14), du Juge (M15) & du Conclave (M16)",
                body = p.courtVerdictFr
            )
            MasterSpeechSection(
                icon = Icons.Default.Psychology,
                title = "5. Conseil & Conduite prescrite par le Maître",
                body = p.masterAdviceFr
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val isAiBusy = aiState is RamlInterpretationState.Loading || aiState is RamlInterpretationState.Streaming
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConsultAiMaster,
                    enabled = !isAiBusy,
                    modifier = Modifier
                        .weight(1.4f)
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("oracle_ai_master_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SahelCrimson,
                        contentColor = SahelGoldRim
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    if (isAiBusy) {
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
                        text = if (isAiBusy) "Analyse…" else "Maître IA (En ligne)",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 13.sp
                    )
                }
                OutlinedButton(
                    onClick = onConsultOfflineMaster,
                    enabled = !isAiBusy,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("oracle_ai_offline_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.OfflinePin, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hors-ligne", fontWeight = FontWeight.SemiBold, maxLines = 1, fontSize = 12.sp)
                }
            }

            when (aiState) {
                is RamlInterpretationState.Streaming -> LiveMasterAiBubble(
                    text = aiState.partialText,
                    streaming = true,
                    source = aiState.source,
                    citations = aiState.citations,
                    onOpenCitation = onOpenCitation
                )
                is RamlInterpretationState.Success -> LiveMasterAiBubble(
                    text = aiState.fullText,
                    streaming = false,
                    source = aiState.source,
                    citations = aiState.citations,
                    onOpenCitation = onOpenCitation
                )
                is RamlInterpretationState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                else -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("oracle_save_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sauver", maxLines = 1, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onExport,
                    modifier = Modifier
                        .weight(1.25f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("oracle_export_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF / TXT", maxLines = 1, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("oracle_share_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Partager", maxLines = 1, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun MasterSpeechSection(
    icon: ImageVector,
    title: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = SahelCrimson, modifier = Modifier.size(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LiveMasterAiBubble(
    text: String,
    streaming: Boolean,
    source: ResponseSource? = null,
    citations: List<KnowledgeCitation> = emptyList(),
    onOpenCitation: (ManuscriptId, Int) -> Unit = { _, _ -> }
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("oracle_ai_response_card"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Parole directe du Maître Géomancien",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = SahelCrimson
                )
                if (streaming) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(12.dp), color = SahelCrimson)
                }
            }
            if (source != null) {
                AiSourceBadge(source = source)
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 21.sp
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

@Composable
fun OracleDuelVerdictCard(
    result: OracleConsultationResult,
    notationMode: Int,
    onSave: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit
) {
    val duel = result.duelAnalysis ?: return
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current

    val victorColor = when (duel.consensusVictor) {
        DuelVictor.CAMP_1 -> Color(0xFF1B6B46)
        DuelVictor.CAMP_2 -> Color(0xFF1B4E8C)
        DuelVictor.PEACE_DRAW -> Color(0xFF9A6612)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("oracle_duel_verdict_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, victorColor.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Ethical redirection notice if violent query was entered
            if (duel.peacefulRedirectionNote != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = duel.peacefulRedirectionNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Header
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
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = SahelCrimson)
                    Column {
                        Text(
                            text = "Al-Ghālib wa-l-Maghlūb (الغالب والمغلوب)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Usage pacifique : Match de football & compétition loyale",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SahelCrimson
                        )
                        Text(
                            text = "${duel.camp1Name} (M1) vs ${duel.camp2Name} (M7)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = victorColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, victorColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "${duel.certaintyPercentage}% conv.",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = victorColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Big Winner Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = victorColor.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, victorColor.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = duel.consensusVictor.labelFr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = victorColor
                    )
                    Text(
                        text = "Score : ${duel.consensusScoreCamp1} voix pour ${duel.camp1Name} vs ${duel.consensusScoreCamp2} voix pour ${duel.camp2Name} (sur 4 méthodes)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = victorColor
                    )
                    Text(
                        text = duel.masterVerdictFr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // 1. Duel Direct (M1 vs M7)
            DuelMethodBlock(
                title = "1. Duel direct M1 vs M7 (Al-Fulk, imp. 152–153 / PDF pp. 154–155 ; Aide-mémoire p. 41)",
                victor = duel.directCombat.victor,
                body = duel.directCombat.explanationFr
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val fig1 = duel.directCombat.camp1Figure
                    val fig2 = duel.directCombat.camp2Figure
                    val res1 = NotationModelResolver.resolveFigure(fig1, activeModel, alQawlData, bulughData).primaryName
                    val res2 = NotationModelResolver.resolveFigure(fig2, activeModel, alQawlData, bulughData).primaryName

                    DuelFigureMiniCard(
                        role = "M1 (Domicile)",
                        name = duel.camp1Name,
                        figureName = res1,
                        figure = fig1,
                        notationMode = notationMode,
                        score = duel.directCombat.camp1PowerScore,
                        modifier = Modifier.weight(1f)
                    )
                    DuelFigureMiniCard(
                        role = "M7 (Extérieur)",
                        name = duel.camp2Name,
                        figureName = res2,
                        figure = fig2,
                        notationMode = notationMode,
                        score = duel.directCombat.camp2PowerScore,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. Rencontre des Armées (Impaires vs Paires)
            DuelMethodBlock(
                title = "2. Lignes d'équipes impaires vs paires (Al-Fulk, imp. 156–157 / PDF pp. 158–159 ; Kitāb, imp. 58–59)",
                victor = duel.armiesComparison.victor,
                body = duel.armiesComparison.explanationFr
            )

            // 3. Règle du reste par 9 (Al-Ghālib wa-l-Maghlūb)
            DuelMethodBlock(
                title = "3. Règle du reste par 9 (Al-Fulk, imp. 154–156 & 164 / PDF pp. 156–158 & 166 ; Bulūgh, imp. 96)",
                victor = duel.moduloNineRule.victor,
                body = "${duel.moduloNineRule.explanationFr}\n\nVers traditionnels (Al-Fulk, imp. 155 / PDF p. 157) :\n${duel.moduloNineRule.poeticVersesFr}"
            )

            // 4. Synthèse tactique & Renforts
            DuelMethodBlock(
                title = "4. Clés tactiques, M3×M9 & issue finale (Al-Fulk, imp. 154, 157–158 & 161 / PDF pp. 156, 159–160 & 163)",
                victor = duel.tacticalSynthesis.victor,
                body = duel.tacticalSynthesis.explanationFr
            )

            // Regional note and Documentary Limits note
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = duel.regionalVariantNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = duel.documentaryLimitsNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("oracle_duel_save_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sauver", maxLines = 1, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onExport,
                    modifier = Modifier
                        .weight(1.25f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("oracle_duel_export_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF / TXT", maxLines = 1, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("oracle_duel_share_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Partager", maxLines = 1, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun DuelMethodBlock(
    title: String,
    victor: DuelVictor,
    body: String,
    content: (@Composable () -> Unit)? = null
) {
    val badgeColor = when (victor) {
        DuelVictor.CAMP_1 -> Color(0xFF1B6B46)
        DuelVictor.CAMP_2 -> Color(0xFF1B4E8C)
        DuelVictor.PEACE_DRAW -> Color(0xFF9A6612)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = victor.labelFr,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            content?.invoke()
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DuelFigureMiniCard(
    role: String,
    name: String,
    figureName: String,
    figure: GeomanticFigure,
    notationMode: Int,
    score: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GeomanticFigureGlyph(
                rows = figure.rows,
                notationMode = notationMode,
                dotRadiusDp = 2.4.dp,
                modifier = Modifier.size(24.dp, 30.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = role,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = SahelCrimson
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$figureName · $score pts",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun OracleTaskinComparisonCard(
    mothers: List<GeomanticFigure>,
    activeTaskinId: String,
    isDuelMode: Boolean,
    onSelectTaskin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current

    val rows = remember(mothers, activeModel, alQawlData, bulughData) {
        OracleConsultationEngine.compareAcrossAllTaskins(
            mothers = mothers,
            model = activeModel,
            alQawlData = alQawlData,
            bulughData = bulughData
        )
    }
    if (rows.isEmpty()) return

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("oracle_taskin_comparison_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Lecture comparée selon les 9 Taskīns",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SahelCrimson
            )
            Text(
                text = "Comparez comment le même tirage (4 Mères) déplace les figures au repos, le cœur de M1, le Ḍamīr prioritaire${if (isDuelMode) " et les angles M1 vs M7" else ""}. Touchez une ligne pour basculer l’Oracle sur ce Taskīn.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            rows.forEach { row ->
                val isSelected = row.taskin.id == activeTaskinId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onSelectTaskin(row.taskin.id) }
                        .testTag("oracle_compare_taskin_${row.taskin.id}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) SahelCrimson.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) SahelCrimson else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = row.taskin.nameFr.substringBefore(" ("),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) SahelCrimson else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) SahelCrimson else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (isSelected) "Actif" else "Appliquer",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) SahelGoldRim else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = buildString {
                                append("Repos : ")
                                append(
                                    if (row.restMatchHouses.isEmpty()) "aucune"
                                    else row.restMatchHouses.joinToString(", ") { "M$it" }
                                )
                                append(" · Cœur M1 → M${row.heartHouse}")
                                row.wayHouse?.let { append(" · Point → M$it") }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = buildString {
                                append("Ḍamīr : M${row.topDamirHouse} (${row.topDamirName})")
                                if (isDuelMode) {
                                    append(" · Duel M1→M${row.camp1RelativeSeat} / M7→M${row.camp2RelativeSeat} (${row.duelAdvantageHint})")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}


