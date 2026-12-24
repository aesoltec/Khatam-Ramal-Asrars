package com.aesoltec.khatamraml.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aesoltec.khatamraml.R
import com.aesoltec.khatamraml.data.LocalRamlStore
import com.aesoltec.khatamraml.data.SavedRamlReading
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.ui.theme.SahelCrimson
import com.aesoltec.khatamraml.ui.theme.SahelGoldRim
import com.aesoltec.khatamraml.ui.theme.SahelSandOchre

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamlHistorySheet(
    readings: List<SavedRamlReading>,
    notationMode: Int,
    onDismiss: () -> Unit,
    onLoadReading: (SavedRamlReading) -> Unit,
    onShareReading: (SavedRamlReading) -> Unit,
    onDeleteReading: (String) -> Unit,
    onExportAll: (() -> Unit)? = null,
    onExportReading: ((SavedRamlReading) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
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
                    Icon(Icons.Default.History, contentDescription = null, tint = SahelCrimson)
                    Column {
                        Text(
                            text = "Historique local (${readings.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Tirages conservés uniquement sur cet appareil",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("history_close_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer l'historique")
                }
            }

            if (readings.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Aucun tirage enregistré pour le moment.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Les interprétations IA terminées sont sauvegardées automatiquement, ou appuyez sur Enregistrer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                if (onExportAll != null) {
                    OutlinedButton(
                        onClick = onExportAll,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("history_export_all_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.export_all_history_label),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(readings, key = { it.id }) { reading ->
                        val judgeFig = reading.houseIds.getOrNull(14)?.let { GeomancyEngine.figureById(it) }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_item_${reading.id}"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (judgeFig != null) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.5f))
                                        ) {
                                            GeomanticFigureGlyph(
                                                rows = judgeFig.rows,
                                                notationMode = notationMode,
                                                dotRadiusDp = 2.6.dp,
                                                modifier = Modifier
                                                    .size(38.dp, 46.dp)
                                                    .padding(4.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = reading.titleFr.ifBlank { "Tirage Ilm al-Raml" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = LocalRamlStore.formatTimestampFr(reading.timestampMs),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (judgeFig != null) {
                                            Text(
                                                text = "Juge (M15) : ${judgeFig.nameAr} • ${judgeFig.nameFr}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SahelCrimson
                                            )
                                        }
                                    }
                                }

                                if (reading.question.isNotBlank()) {
                                    Text(
                                        text = "« ${reading.question} »",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else if (reading.interpretationText.isNotBlank()) {
                                    Text(
                                        text = reading.interpretationText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { onLoadReading(reading) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("history_load_${reading.id}"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SahelCrimson,
                                            contentColor = SahelGoldRim
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Charger", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    if (onExportReading != null) {
                                        IconButton(
                                            onClick = { onExportReading(reading) },
                                            modifier = Modifier.testTag("history_export_item_${reading.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.Download,
                                                contentDescription = stringResource(R.string.export_reading_desc),
                                                tint = SahelCrimson
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onShareReading(reading) },
                                        modifier = Modifier.testTag("history_share_${reading.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Share,
                                            contentDescription = "Partager ce tirage",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteReading(reading.id) },
                                        modifier = Modifier.testTag("history_delete_${reading.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Supprimer ce tirage",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
