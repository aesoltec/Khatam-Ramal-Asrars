package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.geomancy.GeomanticFigure
import com.example.geomancy.books.kassibo.KassiboPlateData
import com.example.geomancy.books.kassibo.KassiboPlateFigureEntry

/**
 * Planche source de Kassibo (1992), PDF p. 13 / imp. 552.
 *
 * Toutes les 16 figures tiennent simultanément dans la largeur du téléphone en disposition
 * fidèle 8–4–2–2 (droite → gauche), SANS défilement horizontal tronquant M1..M4,
 * SANS crochets de calcul ni diamant du juge, et SANS repli silencieux vers une autre figure.
 */
@Composable
fun KassiboSourcePlate(
    notationMode: Int,
    onInspect: (GeomanticFigure) -> Unit
) {
    val entries = KassiboPlateData.plate13Figures
    val byNumber = remember(entries) { entries.associateBy { it.sourceNumber } }
    var selectedEntry by remember { mutableStateOf<KassiboPlateFigureEntry?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kassibo_plate_13"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Les seize figures géomantiques dans le système au repos",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Kassibo · ${KassiboPlateData.PLATE_13_SOURCE_REF} · Disposition 8–4–2–2 (droite → gauche)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Rangée 1 : M8 → M1 — toutes les 8 figures visibles ensemble sans coupure
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            for (m in 8 downTo 1) {
                val entry = byNumber[m] ?: continue
                KassiboPlateCell(
                    entry = entry,
                    notationMode = notationMode,
                    compact = true,
                    modifier = Modifier.weight(1f),
                    onSelect = { selectedEntry = it }
                )
            }
        }

        // Rangée 2 : M12 → M9 (droite → gauche)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            for (m in 12 downTo 9) {
                val entry = byNumber[m] ?: continue
                KassiboPlateCell(
                    entry = entry,
                    notationMode = notationMode,
                    compact = false,
                    modifier = Modifier.weight(1f),
                    onSelect = { selectedEntry = it }
                )
            }
        }

        // Rangée 3 : M14 → M13 (centrées)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Spacer(modifier = Modifier.weight(0.55f))
            byNumber[14]?.let {
                KassiboPlateCell(
                    entry = it,
                    notationMode = notationMode,
                    compact = false,
                    modifier = Modifier.weight(1.35f),
                    onSelect = { sel -> selectedEntry = sel }
                )
            }
            Spacer(modifier = Modifier.weight(0.35f))
            byNumber[13]?.let {
                KassiboPlateCell(
                    entry = it,
                    notationMode = notationMode,
                    compact = false,
                    modifier = Modifier.weight(1.35f),
                    onSelect = { sel -> selectedEntry = sel }
                )
            }
            Spacer(modifier = Modifier.weight(0.55f))
        }

        // Rangée 4 : M15 (décalée vers le centre) et M16 (à droite sous M1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Spacer(modifier = Modifier.weight(1.2f))
            byNumber[15]?.let {
                KassiboPlateCell(
                    entry = it,
                    notationMode = notationMode,
                    compact = false,
                    modifier = Modifier.weight(1.25f),
                    onSelect = { sel -> selectedEntry = sel }
                )
            }
            Spacer(modifier = Modifier.weight(0.3f))
            byNumber[16]?.let {
                KassiboPlateCell(
                    entry = it,
                    notationMode = notationMode,
                    compact = false,
                    modifier = Modifier.weight(1.25f),
                    onSelect = { sel -> selectedEntry = sel }
                )
            }
        }

        Text(
            text = "Touchez une figure (M1–M16) pour consulter son ID interne, son nom canonique, ses variantes et son élément.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Note explicite sur l'omission typographique M12 Nunkoro
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("kassibo_m12_anomaly_note"),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Omission d'impression signalée",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = KassiboPlateData.M12_PRINTING_OMISSION_NOTE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }

        // Note de provenance pp. 9–10 et pp. 34–36
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Note de provenance",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Éléments et orientations : Ali Kaïtina (${KassiboPlateData.SARAKAS_PP_34_36_REF}), " +
                            "conservés tels qu’imprimés (M15 Mori Sumana : Air, orientale ; M16 Jamati Moussa : Feu, occidentale).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = KassiboPlateData.DISTINCT_TABLES_PP_9_10_NOTE,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    selectedEntry?.let { entry ->
        KassiboFigureDetailDialog(
            entry = entry,
            notationMode = notationMode,
            onInspectUniversal = {
                val fig = KassiboPlateData.resolveVerifiedFigure(entry)
                selectedEntry = null
                if (fig != null) onInspect(fig)
            },
            onDismiss = { selectedEntry = null }
        )
    }
}

@Composable
private fun KassiboPlateCell(
    entry: KassiboPlateFigureEntry,
    notationMode: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (KassiboPlateFigureEntry) -> Unit
) {
    val resolvedFigure = remember(entry) { KassiboPlateData.resolveVerifiedFigure(entry) }
    val elementColor = entry.element?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.outline
    val hasAnomaly = entry.printingAnomalyNote != null

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = if (compact) 72.dp else 94.dp)
            .testTag("kassibo_plate_m${entry.sourceNumber}")
            .clickable { onSelect(entry) },
        shape = RoundedCornerShape(if (compact) 7.dp else 10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (hasAnomaly) 1.5.dp else 1.dp,
            color = if (hasAnomaly) {
                MaterialTheme.colorScheme.tertiary
            } else {
                elementColor.copy(alpha = 0.55f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 2.dp else 4.dp,
                vertical = if (compact) 4.dp else 6.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp)
        ) {
            if (compact) {
                Text(
                    text = "M${entry.sourceNumber}" + if (hasAnomaly) "*" else "",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = elementColor,
                    maxLines = 1
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "M${entry.sourceNumber}" + if (hasAnomaly) "*" else "",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = elementColor,
                        maxLines = 1
                    )
                    Text(
                        text = entry.verifiedFigureId?.let { "ID $it" } ?: "?",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            if (resolvedFigure != null) {
                GeomanticFigureGlyph(
                    rows = resolvedFigure.rows,
                    notationMode = notationMode,
                    dotRadiusDp = if (compact) 1.9.dp else 2.2.dp,
                    inkColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .width(if (compact) 18.dp else 24.dp)
                        .height(if (compact) 24.dp else 30.dp)
                )
            } else {
                Text(
                    text = "?",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Text(
                text = entry.sourceName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 7.5.sp else 9.sp,
                    lineHeight = if (compact) 9.sp else 11.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (compact) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            if (!compact) {
                Text(
                    text = buildString {
                        append(entry.verifiedFourLevelPattern)
                        entry.element?.let { append(" · ${it.labelFr}") }
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.8.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                entry.orientation?.let { dir ->
                    Text(
                        text = dir,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                        color = elementColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun KassiboFigureDetailDialog(
    entry: KassiboPlateFigureEntry,
    notationMode: Int,
    onInspectUniversal: () -> Unit,
    onDismiss: () -> Unit
) {
    val resolvedFigure = remember(entry) { KassiboPlateData.resolveVerifiedFigure(entry) }
    val elementColor = entry.element?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.outline

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (resolvedFigure != null) {
                    GeomanticFigureGlyph(
                        rows = resolvedFigure.rows,
                        notationMode = notationMode,
                        dotRadiusDp = 2.8.dp,
                        inkColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .width(28.dp)
                            .height(38.dp)
                    )
                }
                Column {
                    Text(
                        text = "M${entry.sourceNumber} — ${entry.sourceName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = entry.sourcePageRef,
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
                DetailRow("Nom imprimé (source)", entry.sourceName)
                DetailRow("Nom canonique (Liste A)", entry.canonicalName)
                if (entry.canonicalAliases.isNotEmpty()) {
                    DetailRow("Alias canoniques", entry.canonicalAliases.joinToString(", "))
                }
                if (entry.sourceVariants.isNotEmpty()) {
                    DetailRow("Variantes chez Kassibo", entry.sourceVariants.joinToString(", "))
                }
                DetailRow("Tracé à 4 niveaux", entry.verifiedFourLevelPattern)
                DetailRow(
                    "ID interne (vérifié)",
                    entry.verifiedFigureId?.let { id ->
                        resolvedFigure?.let { "ID $id (${it.nameFr} / ${it.nameAr})" } ?: "ID $id"
                    } ?: "Non vérifié"
                )
                entry.element?.let { elem ->
                    DetailRow(
                        "Élément (Ali Kaïtina)",
                        "${elem.labelFr} (${entry.orientation ?: "orientation non précisée"})",
                        valueColor = elementColor
                    )
                    DetailRow("Source élément", entry.elementSourceRef)
                }
                entry.printingAnomalyNote?.let { anomaly ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = anomaly,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (resolvedFigure != null) {
                TextButton(onClick = onInspectUniversal) {
                    Text("Fiche complète")
                }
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
private fun DetailRow(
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

/**
 * Tableau I d'Ez Zenati (Kassibo, PDF p. 9 / imp. 548).
 * Distinct de la page 10 et de la planche 13.
 */
@Composable
fun KassiboEzZenatiTableCard(
    notationMode: Int,
    onInspect: (GeomanticFigure) -> Unit
) {
    val rows = KassiboPlateData.ezZenatiTableP9

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kassibo_table_p9"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "I. Tableau comparatif d’Ez Zenati",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Kassibo · ${KassiboPlateData.TABLE_9_SOURCE_REF} · 16 tracés à quatre niveaux (faites glisser le tableau →).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Row(
                modifier = Modifier.padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("N°", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                Text("Tracé", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(56.dp))
                Text("ID int.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
                Text("Nom du signe", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(122.dp))
                Text("Maison en ordre normal", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(165.dp))
                Text("Élément & orientation", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(104.dp))
                Text("Planète / jour / métal", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(140.dp))
                Text("Tradition arabe", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(155.dp))
            }
            HorizontalDivider()

            rows.forEach { row ->
                val resolved = remember(row) { KassiboPlateData.resolveVerifiedFigureById(row.verifiedFigureId) }
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .then(
                            if (resolved != null) {
                                Modifier.clickable { onInspect(resolved) }
                            } else {
                                Modifier
                            }
                        )
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        row.romanNumber,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(34.dp)
                    )
                    Row(
                        modifier = Modifier.width(56.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (resolved != null) {
                            GeomanticFigureGlyph(
                                rows = resolved.rows,
                                notationMode = notationMode,
                                dotRadiusDp = 1.8.dp,
                                inkColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .width(16.dp)
                                    .height(22.dp)
                            )
                        }
                        Text(row.fourLevelPattern, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp))
                    }
                    Text(
                        text = row.verifiedFigureId?.toString() ?: "—",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.width(44.dp)
                    )
                    Text(row.signName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.width(122.dp))
                    Text(row.houseNameAndMeaning, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(165.dp))
                    Text(
                        row.elementAndOrientation,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (row.orderNumber == 3) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (row.orderNumber == 3) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(104.dp)
                    )
                    Text(row.planetDayMetal, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(140.dp))
                    Text(row.arabicTraditionName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(155.dp))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }
        Text(
            text = "Note : en ligne III (2111), Kassibo imprime « Otba ed dakhel » et « vent et est » (conservés tels quels). " +
                "En ligne XII, « Nacrat ed dakhel » (Nouhoun) confirme le tracé complet 2211.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Tableaux II (« Noms des signes ») & III (« Tableau d’Ali Kaïtina »),
 * Kassibo PDF p. 10 / imp. 549 — distincts du tableau p. 9 et de la planche p. 13.
 */
@Composable
fun KassiboPage10TablesCard() {
    var selectedTab by remember { mutableIntStateOf(0) }
    val rows = KassiboPlateData.page10ComparisonRows

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kassibo_table_p10"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Tableaux II & III : Noms des signes et Ali Kaïtina",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Kassibo · ${KassiboPlateData.TABLE_10_SOURCE_REF} · Distinct du tableau d’Ez Zenati (p. 9) et de la planche 13.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("II. Noms des signes") },
                modifier = Modifier.testTag("kassibo_p10_tab_names")
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("III. Ali Kaïtina") },
                modifier = Modifier.testTag("kassibo_p10_tab_kaitina")
            )
        }

        Column(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (selectedTab == 0) {
                Row(
                    modifier = Modifier.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("#", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
                    Text("Latin (Europe)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(126.dp))
                    Text("Khasso (Sissoko)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(136.dp))
                    Text("Bamanan (Lab. & Trav.)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(126.dp))
                    Text("Ali Kaïtina (col. II)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp))
                    Text("Maison astro.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(126.dp))
                }
                HorizontalDivider()
                rows.forEach { row ->
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("${row.orderNumber}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(26.dp))
                        Text(row.latinName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(126.dp))
                        Text(row.sissokoKhassoName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(136.dp))
                        Text(row.bamananLabouretName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(126.dp))
                        Text(row.aliKaitinaCol2Name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.width(120.dp))
                        Text(row.astrologicalHouse, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(126.dp))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            } else {
                Row(
                    modifier = Modifier.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("#", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
                    Text("Maison (Ali Kaïtina)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(210.dp))
                    Text("Nom du signe (col. III)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(145.dp))
                }
                HorizontalDivider()
                rows.forEach { row ->
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("${row.orderNumber}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(26.dp))
                        Text(row.aliKaitinaHouse, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(210.dp))
                        Text(row.aliKaitinaCol3Name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.width(145.dp))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
        Text(
            text = "Variantes imprimées préservées telles quelles entre les deux tableaux de la page 10 " +
                "(ex. #1 Dianfa Almamy / Janfa almami ; #8 Mankussi / Mankusi ; #10 Mansa Solomani / Mansa Souleymani ; " +
                "#15 Mori Zumana / Mori Soumana).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
