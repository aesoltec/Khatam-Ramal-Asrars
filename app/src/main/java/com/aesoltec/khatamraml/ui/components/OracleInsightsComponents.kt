package com.aesoltec.khatamraml.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aesoltec.khatamraml.data.db.DuelCalibrationSummary
import com.aesoltec.khatamraml.geomancy.DuelVictor
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.MultiTaskinConvergenceMatrix
import com.aesoltec.khatamraml.geomancy.OracleDuelAnalysis
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames

/**
 * Heat-map convergence matrix displaying Ḍamīr consensus across all Taskīns simultaneously.
 */
@Composable
fun MultiTaskinMatrixCard(
    matrix: MultiTaskinConvergenceMatrix,
    selectedTaskinId: String,
    onSelectTaskin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val consensusMeta = GeomancyEngine.housesMeta.getOrNull(matrix.consensusHouse - 1)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("multi_taskin_matrix_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.GridOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Matrice Multi-Taskīn du Ḍamīr",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Consensus : M${matrix.consensusHouse} (${consensusMeta?.nameFr.orEmpty()}) — ${matrix.consensusPct}% (${matrix.consensusVoteCount}/${matrix.cells.size} Taskīns)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (matrix.hasDivergence) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Divergence détectée : Sahel pointe M${matrix.westAfricanHouse} · Classiques pointent M${matrix.classicalConsensusHouse}.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            val maxVotes = (matrix.houseHeatCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
            matrix.cells.forEach { cell ->
                val heatFraction = (matrix.houseHeatCounts[cell.damirHouse] ?: 1).toFloat() / maxVotes.toFloat()
                val isSelected = cell.taskin.id == selectedTaskinId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onSelectTaskin(cell.taskin.id) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.05f + heatFraction * 0.14f)
                    },
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cell.taskin.nameFr,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${WestAfricanFigureNames.nameForId(cell.damirFigure.id)} • Repos: ${cell.restMatchCount} • Cœur: M${cell.heartHouse}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            Text(
                                text = "M${cell.damirHouse}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Head-to-head Duel visual power bar + outcome recording & empirical calibration stats.
 */
@Composable
fun DuelPowerAndCalibrationCard(
    duel: OracleDuelAnalysis,
    summary: DuelCalibrationSummary,
    onRecordOutcome: (actualOutcome: String, notes: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showOutcomeDialog by remember { mutableStateOf(false) }
    var noteInput by remember { mutableStateOf("") }
    var recordedToast by remember { mutableStateOf(false) }

    val totalScore = (duel.consensusScoreCamp1 + duel.consensusScoreCamp2).coerceAtLeast(1)
    val camp1Ratio = duel.consensusScoreCamp1.toFloat() / totalScore.toFloat()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("duel_calibration_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Rapport de forces & Calibration empirique",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Head-to-head bar
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${duel.camp1Name} (${duel.consensusScoreCamp1})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${duel.camp2Name} (${duel.consensusScoreCamp2})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .weight(camp1Ratio.coerceIn(0.08f, 0.92f))
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                )
                Box(
                    modifier = Modifier
                        .weight((1f - camp1Ratio).coerceIn(0.08f, 0.92f))
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.tertiary)
                )
            }

            // Record outcome button
            OutlinedButton(
                onClick = {
                    recordedToast = false
                    showOutcomeDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("duel_record_outcome_btn")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Enregistrer l’issue réelle (calibration)")
            }

            if (recordedToast) {
                Text(
                    text = "Issue réelle sauvegardée dans le journal local ✓",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Historical stats
            if (summary.totalRecorded > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Fiabilité observée (${summary.totalRecorded} confrontations)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                listOf(
                    summary.consensusAccuracy,
                    summary.directAccuracy,
                    summary.armiesAccuracy,
                    summary.mod9Accuracy,
                    summary.m3m9Accuracy
                ).forEach { stat ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stat.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(96.dp))
                        LinearProgressIndicator(
                            progress = { stat.accuracyPct / 100f },
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            "${stat.accuracyPct}% (${stat.correct}/${stat.total})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                Text(
                    text = "Aucune confrontation vérifiée encore enregistrée. Enregistrez les résultats réels pour calculer la fiabilité par Taskīn et par règle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showOutcomeDialog) {
        AlertDialog(
            onDismissRequest = { showOutcomeDialog = false },
            title = { Text("Résultat réel du Duel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Prédit : ${when (duel.consensusVictor) {
                            DuelVictor.CAMP_1 -> duel.camp1Name
                            DuelVictor.CAMP_2 -> duel.camp2Name
                            DuelVictor.PEACE_DRAW -> "Match nul"
                        }}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Note ou score réel (optionnel)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onRecordOutcome("CAMP1", noteInput)
                            recordedToast = true
                            noteInput = ""
                            showOutcomeDialog = false
                        },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) { Text("Victoire : ${duel.camp1Name}") }
                    Button(
                        onClick = {
                            onRecordOutcome("CAMP2", noteInput)
                            recordedToast = true
                            noteInput = ""
                            showOutcomeDialog = false
                        },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                    ) { Text("Victoire : ${duel.camp2Name}") }
                    OutlinedButton(
                        onClick = {
                            onRecordOutcome("DRAW", noteInput)
                            recordedToast = true
                            noteInput = ""
                            showOutcomeDialog = false
                        },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) { Text("Match nul / Égalité") }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showOutcomeDialog = false }) { Text("Annuler") }
            }
        )
    }
}
