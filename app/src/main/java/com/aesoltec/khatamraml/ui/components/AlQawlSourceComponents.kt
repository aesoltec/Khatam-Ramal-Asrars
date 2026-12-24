package com.aesoltec.khatamraml.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aesoltec.khatamraml.geomancy.GeomancyData
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticElement
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.VerificationStatus
import com.aesoltec.khatamraml.geomancy.books.al_qawl.AlQawlBookData
import com.aesoltec.khatamraml.geomancy.books.al_qawl.AlQawlElementTable
import com.aesoltec.khatamraml.geomancy.books.al_qawl.AlQawlFigureLetterNote
import com.aesoltec.khatamraml.geomancy.books.al_qawl.GeomancyDataAlQawl

/**
 * Tableau synoptique vérifié d'Al-Qawl al-Jāmi‘ (PDF p. 5) :
 * - Ordre strictement imprimé : Est/Feu à droite → Nord/Eau à gauche (4 colonnes × 4 rangées).
 * - Aucun numéro 1..16 ni ID interne affiché dans les cases.
 * - Au clic : fiche complète avec ID interne, nom canonique, lettres Abjad, variante ID 3
 *   et comparaison avec le référentiel universel.
 */
@Composable
fun AlQawlSynopticTableP5Card(
    data: AlQawlBookData,
    notationMode: Int,
    onInspectUniversal: (GeomanticFigure) -> Unit
) {
    val table: AlQawlElementTable = data.defaultElementTable ?: return
    val entryById = remember(table) { table.printedEntries.associateBy { it.figureId } }
    val differences = remember(data) { GeomancyDataAlQawl.elementDifferencesFromUniversal(data) }
    val diffIds = remember(differences) { differences.map { it.figureId }.toSet() }

    // Ordre visuel gauche -> droite à l'écran = Nord/Eau, Ouest/Air, Sud/Terre, Est/Feu
    // (donc Est/Feu est à droite et Nord/Eau est à gauche, fidèle au scan PDF p. 5).
    val columnsLeftToRight = remember {
        listOf(
            GeomanticElement.EAU,
            GeomanticElement.AIR,
            GeomanticElement.TERRE,
            GeomanticElement.FEU
        )
    }

    var selectedCell by remember { mutableStateOf<Pair<GeomanticElement, AlQawlFigureLetterNote>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("al_qawl_table_p5"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "الفصل الثالث — صفات الأشكال وما يخصها",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Al-Qawl al-Jāmi‘ · PDF p. 5 (vérifié) · Est/Feu à droite → Nord/Eau à gauche · Touchez une case pour voir l'ID interne, le nom canonique et les lettres Abjad.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // En-têtes des 4 colonnes (Direction / Élément)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            columnsLeftToRight.forEach { elem ->
                val elemColor = Color(elem.colorHex)
                val dirLabel = table.directions[elem] ?: ""
                val dirAr = dirLabel.substringBefore(" ").trim()
                val dirFr = dirLabel.substringAfter("(", "").substringBefore(")").trim()
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = elemColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, elemColor.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = dirAr,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = elemColor,
                            maxLines = 1
                        )
                        Text(
                            text = elem.labelAr,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = if (dirFr.isNotEmpty()) "${elem.labelFr} · $dirFr" else elem.labelFr,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4 rangées × 4 colonnes strictement identiques au scan (aucun numéro 1..16 ni ID interne affiché)
        for (rowIdx in 0 until 4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                columnsLeftToRight.forEach { elem ->
                    val figId = table.groups[elem]?.getOrNull(rowIdx)
                    val entry = figId?.let { entryById[it] }
                    val figure = figId?.let { GeomancyEngine.figureById(it) }
                    if (entry != null && figure != null) {
                        val elemColor = Color(elem.colorHex)
                        val hasVariantNote = entry.note.isNotBlank()
                        val differsFromUniversal = entry.figureId in diffIds
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 82.dp)
                                .testTag("al_qawl_p5_cell_${entry.figureId}")
                                .clickable { selectedCell = elem to entry },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (differsFromUniversal) 1.4.dp else 1.dp,
                                color = if (hasVariantNote) {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.75f)
                                } else {
                                    elemColor.copy(alpha = if (differsFromUniversal) 0.75f else 0.4f)
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 3.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Bold
                                            )
                                        ) {
                                            append(entry.printedLettersAr)
                                        }
                                        append(" ")
                                        withStyle(
                                            SpanStyle(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        ) {
                                            append(entry.printedNameAr)
                                        }
                                        if (hasVariantNote) {
                                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.tertiary)) {
                                                append(" *")
                                            }
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                GeomanticFigureGlyph(
                                    rows = figure.rows,
                                    notationMode = notationMode,
                                    dotRadiusDp = 2.4.dp,
                                    inkColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .width(26.dp)
                                        .height(34.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Alerte sur les différences d'éléments par rapport au référentiel universel
        if (differences.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("al_qawl_p5_diff_alert"),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Différences d'éléments avec le référentiel universel",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Différences d'éléments avec le référentiel universel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        differences.forEach { diff ->
                            val universalLabel = diff.universalElement?.labelFr ?: "Inconnu"
                            Text(
                                text = "• ${diff.printedNameAr} (${diff.patternCode}, ID ${diff.figureId}) : ${diff.bookElement.labelFr} ici vs $universalLabel en universel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Note de variante traditionnelle pour ID 3 (VERIFIED avec note)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Note sur variante traditionnelle",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "* ${GeomancyDataAlQawl.ID3_VARIANT_NOTE}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    selectedCell?.let { (elem, entry) ->
        val fig = remember(entry.figureId) { GeomancyEngine.figureById(entry.figureId) }
        val directionLabel = table.directions[elem] ?: ""
        AlQawlFigureDetailDialog(
            entry = entry,
            figure = fig,
            bookElement = elem,
            directionLabel = directionLabel,
            verificationStatus = table.verificationStatus,
            notationMode = notationMode,
            onInspectUniversal = {
                selectedCell = null
                onInspectUniversal(fig)
            },
            onDismiss = { selectedCell = null }
        )
    }
}

@Composable
private fun AlQawlFigureDetailDialog(
    entry: AlQawlFigureLetterNote,
    figure: GeomanticFigure,
    bookElement: GeomanticElement,
    directionLabel: String,
    verificationStatus: VerificationStatus,
    notationMode: Int,
    onInspectUniversal: () -> Unit,
    onDismiss: () -> Unit
) {
    val universal = remember(figure.id) {
        GeomancyData.resolveElement(figure.id, bookClassification = null)
    }
    val elementColor = Color(bookElement.colorHex)
    val differs = universal.element != bookElement

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GeomanticFigureGlyph(
                    rows = figure.rows,
                    notationMode = notationMode,
                    dotRadiusDp = 2.8.dp,
                    inkColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .width(28.dp)
                        .height(38.dp)
                )
                Column {
                    Text(
                        text = "${entry.printedLettersAr} — ${entry.printedNameAr}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Al-Qawl al-Jāmi‘ · PDF p. 5",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AlQawlDetailRow("Nom imprimé (source)", entry.printedNameAr)
                AlQawlDetailRow(
                    "Lettres Abjad imprimées",
                    entry.printedLettersAr,
                    valueColor = MaterialTheme.colorScheme.error
                )
                AlQawlDetailRow("Tracé à 4 niveaux", entry.patternCode)
                AlQawlDetailRow("ID interne", "ID ${figure.id}")
                AlQawlDetailRow(
                    "Nom canonique (Liste A)",
                    figure.canonicalName.ifBlank { figure.tradName }
                )
                if (figure.aliases.isNotEmpty()) {
                    AlQawlDetailRow("Alias canoniques", figure.aliases.joinToString(", "))
                }
                AlQawlDetailRow(
                    "Élément & direction (p. 5)",
                    "${bookElement.labelFr} (${bookElement.labelAr}) · $directionLabel",
                    valueColor = elementColor
                )
                AlQawlDetailRow("Statut de vérification", verificationStatus.labelFr)

                if (differs) {
                    val univLabel = universal.element?.labelFr ?: "Inconnu (${universal.provenance.labelFr})"
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Écart avec le référentiel universel : ${bookElement.labelFr} dans Al-Qawl p. 5 vs $univLabel en universel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                if (entry.note.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = entry.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onInspectUniversal) {
                Text("Fiche complète")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fermer")
            }
        }
    )
}

@Composable
private fun AlQawlDetailRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
    }
}
