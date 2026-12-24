package com.aesoltec.khatamraml.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticElement
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.GeomanticQuality
import com.aesoltec.khatamraml.geomancy.LocalAlQawlBookData
import com.aesoltec.khatamraml.geomancy.LocalBulughBookData
import com.aesoltec.khatamraml.geomancy.LocalNotationModel
import com.aesoltec.khatamraml.geomancy.NotationModelResolver
import com.aesoltec.khatamraml.ui.theme.SahelCrimson
import com.aesoltec.khatamraml.ui.theme.SahelGoldRim
import com.aesoltec.khatamraml.ui.theme.SahelSandGold
import com.aesoltec.khatamraml.ui.theme.SahelSandOchre
import kotlin.random.Random

/**
 * Tier card displaying a horizontal row of geomantic houses in authentic RTL order
 * (e.g., Mothers M4..M1, Daughters M8..M5, Nephews M12..M9, or Court M14..M13 / M16..M15).
 */
@Composable
fun RamlTierCard(
    titleFr: String,
    titleAr: String,
    subtitle: String,
    houseIndicesRtl: List<Int>,
    houses: List<GeomanticFigure>,
    notationMode: Int,
    overriddenIndices: Set<Int>,
    editable: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onHouseTap: (Int) -> Unit,
    onHouseInspect: (Int) -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = titleFr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = titleAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (editable) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Choisir",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val activeModel = LocalNotationModel.current
                val alQawlData = LocalAlQawlBookData.current
                val bulughData = LocalBulughBookData.current
                houseIndicesRtl.forEach { idx ->
                    val fig = houses[idx]
                    val meta = GeomancyEngine.housesMeta[idx]
                    val resolved = remember(fig, activeModel, alQawlData, bulughData) {
                        NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
                    }
                    val elemColor = resolved.element.element?.let { Color(it.colorHex) }
                        ?: Color(fig.element.colorHex)
                    val isOverridden = idx in overriddenIndices
                    val canEditSlot = editable || idx in 12..13
                    RamlHouseSlot(
                        houseNumber = meta.number,
                        houseLabel = meta.nameFr.substringBefore(" /").substringBefore(" &"),
                        figure = fig,
                        primaryName = resolved.primaryName,
                        secondaryName = resolved.secondaryName,
                        notationMode = notationMode,
                        isOverridden = isOverridden,
                        editable = canEditSlot,
                        accentColor = if (isOverridden) SahelCrimson else elemColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onHouseTap(idx) },
                        onInspect = { onHouseInspect(idx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RamlHouseSlot(
    houseNumber: Int,
    houseLabel: String,
    figure: GeomanticFigure,
    primaryName: String,
    secondaryName: String,
    notationMode: Int,
    isOverridden: Boolean,
    editable: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onInspect: () -> Unit
) {
    val qualityDotColor = when (figure.quality) {
        GeomanticQuality.SAD -> Color(0xFF2E7D5B)
        GeomanticQuality.NAHS -> Color(0xFFC63D2F)
        GeomanticQuality.MUMTAZIJ -> Color(0xFFC7882E)
    }
    val slotBg = if (isOverridden) {
        SahelCrimson.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 112.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("raml_cast_house_$houseNumber")
            .semantics {
                contentDescription = "Maison $houseNumber, $primaryName, $secondaryName. " +
                    if (editable) "Appuyer pour choisir la figure." else "Appuyer pour inspecter."
            },
        shape = RoundedCornerShape(12.dp),
        color = slotBg,
        border = BorderStroke(
            width = if (isOverridden) 1.6.dp else 1.dp,
            color = if (isOverridden) SahelCrimson else accentColor.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "M$houseNumber",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isOverridden) SahelCrimson else accentColor
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(qualityDotColor)
                )
            }

            GeomanticFigureGlyph(
                rows = figure.rows,
                notationMode = notationMode,
                dotRadiusDp = 3.0.dp,
                modifier = Modifier
                    .width(34.dp)
                    .height(40.dp)
            )

            Text(
                text = primaryName,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = secondaryName,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isOverridden) "Modifié" else houseLabel,
                    fontSize = 8.sp,
                    color = if (isOverridden) SahelCrimson else MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (editable) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

/**
 * Proportion bar showing Fire / Air / Water / Earth counts across all 16 cast houses.
 */
@Composable
fun RamlElementBalanceCard(
    houses: List<GeomanticFigure>,
    modifier: Modifier = Modifier
) {
    if (houses.size < 16) return
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current
    val counts = remember(houses, activeModel, alQawlData, bulughData) {
        val resolvedElements = houses.map {
            NotationModelResolver.resolveFigure(it, activeModel, alQawlData, bulughData).element.element ?: it.element
        }
        GeomanticElement.entries.associateWith { elem -> resolvedElements.count { it == elem } }
    }
    val total = houses.size.coerceAtLeast(1).toFloat()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Équilibre des 4 Éléments (16 Maisons)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                val dominant = counts.maxByOrNull { it.value }?.key
                if (dominant != null) {
                    Text(
                        text = "Dominant : ${dominant.labelFr} (${dominant.labelAr})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(dominant.colorHex)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                GeomanticElement.entries.forEach { elem ->
                    val count = counts[elem] ?: 0
                    if (count > 0) {
                        val targetWeight = (count / total).coerceAtLeast(0.01f)
                        val animatedWeight by animateFloatAsState(targetValue = targetWeight, label = "elemWeight")
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(animatedWeight)
                                .background(Color(elem.colorHex))
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GeomanticElement.entries.forEach { elem ->
                    val count = counts[elem] ?: 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(elem.colorHex))
                        )
                        Text(
                            text = "${elem.labelFr}: $count",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Bottom sheet for picking any of the 16 canonical geomantic figures (or toggling its 4 rows)
 * for Mothers (M1–M4), Daughters (M5–M8), or Nephews (M9–M12).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamlFigurePickerSheet(
    houseIndex: Int,
    currentFigure: GeomanticFigure,
    notationMode: Int,
    onDismiss: () -> Unit,
    onSelectFigure: (GeomanticFigure) -> Unit,
    onInspectDetails: () -> Unit
) {
    val meta = GeomancyEngine.housesMeta[houseIndex]
    val isMother = houseIndex in 0..3
    val isDaughter = houseIndex in 4..7
    val isWitness = houseIndex in 12..13
    var previewFig by remember(houseIndex, currentFigure.id) { mutableStateOf(currentFigure) }
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current
    val resolvedPreview = remember(previewFig, activeModel, alQawlData, bulughData) {
        NotationModelResolver.resolveFigure(previewFig, activeModel, alQawlData, bulughData)
    }
    val rowNames = listOf("Feu", "Air", "Eau", "Terre")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Choisir M${meta.number} — ${meta.nameFr}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${meta.tierLabelFr} • ${meta.nameAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onInspectDetails,
                    modifier = Modifier.testTag("picker_inspect_btn")
                ) {
                    Icon(Icons.Default.Info, contentDescription = "Voir les correspondances")
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("picker_close_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer le sélecteur")
                }
            }

            if (!isMother) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SahelCrimson.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, SahelCrimson.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = when {
                            isDaughter -> "Mode Étude : modifier cette Fille recalculera automatiquement N3/N4 (M11–M12), les Témoins, le Juge (M15) et le Conclave (M16)."
                            isWitness -> "Calculateur du Ḍamīr : ajuster ce Témoin recalculera immédiatement le Juge (M15) et le Conclave (M16 = M15+M1)."
                            else -> "Mode Étude : modifier cette Nièce recalculera automatiquement les Témoins (M13–M14), le Juge (M15) et le Conclave (M16)."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SahelCrimson,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // Live 4-row toggle preview
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GeomanticFigureGlyph(
                        rows = previewFig.rows,
                        notationMode = notationMode,
                        dotRadiusDp = 3.8.dp,
                        modifier = Modifier.size(44.dp, 58.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${resolvedPreview.primaryName} — ${resolvedPreview.secondaryName} (${previewFig.dotCount} pts)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            previewFig.rows.forEachIndexed { rIdx, isZouj ->
                                OutlinedButton(
                                    onClick = {
                                        val nextRows = previewFig.rows.toMutableList()
                                        nextRows[rIdx] = !isZouj
                                        previewFig = GeomancyEngine.findFigureByRows(nextRows)
                                    },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("picker_row_toggle_$rIdx"),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${rowNames[rIdx]}\n${if (isZouj) "2" else "1"}",
                                        fontSize = 10.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Les 16 Figures Canoniques",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(GeomancyEngine.allFigures) { fig ->
                    val isSelected = fig.id == previewFig.id
                    val resolvedTile = remember(fig, activeModel, alQawlData, bulughData) {
                        NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
                    }
                    val elemColor = resolvedTile.element.element?.let { Color(it.colorHex) }
                        ?: Color(fig.element.colorHex)
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        label = "pickerTileBg"
                    )
                    Surface(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 76.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { previewFig = fig }
                            .testTag("picker_figure_${fig.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = bg,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) SahelCrimson else elemColor.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            GeomanticFigureGlyph(
                                rows = fig.rows,
                                notationMode = notationMode,
                                dotRadiusDp = 2.4.dp,
                                modifier = Modifier.size(32.dp, 32.dp)
                            )
                            Text(
                                text = resolvedTile.primaryName,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = resolvedTile.secondaryName,
                                fontSize = 8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onSelectFigure(previewFig) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("picker_apply_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SahelCrimson,
                    contentColor = SahelGoldRim
                )
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Appliquer ${resolvedPreview.primaryName} en M${meta.number}",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Interactive 16-strike ritual casting sheet (4 Mothers x 4 elemental lines).
 * Each tap strikes the sand to draw a single dot (Fard) or pair (Zouj) with subtle haptics.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandStrikeRitualSheet(
    notationMode: Int,
    onDismiss: () -> Unit,
    onComplete: (List<List<Boolean>>) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // 16 rows flattened: mother = idx / 4, row = idx % 4
    val strikes = remember { mutableStateListOf<Boolean>() }
    val rowNames = listOf("Feu (نار)", "Air (هواء)", "Eau (ماء)", "Terre (تراب)")

    val completedCount = strikes.size
    val isDone = completedCount >= 16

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rituel des 16 Frappes de Sable",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "ضرب الرمل • Concentrez-vous sur votre intention",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer le rituel")
                }
            }

            // Progress strip
            LinearProgressIndicator(
                progress = { completedCount / 16f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = SahelCrimson,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            // Live 4 Mothers preview (RTL: M4..M1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (mIdx in 3 downTo 0) {
                    val start = mIdx * 4
                    val motherRows = (0..3).mapNotNull { r -> strikes.getOrNull(start + r) }
                    val isActiveMother = (completedCount / 4) == mIdx && !isDone
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(100.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActiveMother) SahelSandGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (isActiveMother) 2.dp else 1.dp,
                            color = if (isActiveMother) SahelCrimson else SahelSandOchre.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "M${mIdx + 1}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isActiveMother) SahelCrimson else MaterialTheme.colorScheme.primary
                            )
                            if (motherRows.size == 4) {
                                val fig = GeomancyEngine.findFigureByRows(motherRows)
                                GeomanticFigureGlyph(
                                    rows = fig.rows,
                                    notationMode = notationMode,
                                    dotRadiusDp = 2.8.dp,
                                    modifier = Modifier.size(34.dp, 42.dp)
                                )
                                Text(
                                    text = fig.nameFr,
                                    fontSize = 8.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${motherRows.size}/4",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Big tactile strike pad
            val nextMother = (completedCount / 4) + 1
            val nextRowLabel = rowNames[completedCount % 4]
            val padScale by animateFloatAsState(
                targetValue = if (isDone) 0.96f else 1f,
                label = "padScale"
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .scale(padScale)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = !isDone) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        strikes.add(Random(System.nanoTime()).nextBoolean())
                    }
                    .testTag("sand_strike_pad"),
                shape = RoundedCornerShape(18.dp),
                color = if (isDone) MaterialTheme.colorScheme.primaryContainer else SahelCrimson,
                border = BorderStroke(1.5.dp, SahelGoldRim)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Default.AutoAwesome else Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = if (isDone) SahelCrimson else SahelGoldRim,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isDone) {
                            "Les 4 Mères sont tracées !"
                        } else {
                            "Frapper le sable ($completedCount/16)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDone) MaterialTheme.colorScheme.onPrimaryContainer else SahelGoldRim
                    )
                    Text(
                        text = if (isDone) {
                            "Validez pour générer les Filles, Nièces, Témoins et le Juge"
                        } else {
                            "Mère M$nextMother • Rang $nextRowLabel"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDone) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { strikes.clear() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sand_strike_reset_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Recommencer")
                }

                Button(
                    onClick = {
                        val grouped = strikes.chunked(4)
                        onComplete(grouped)
                    },
                    enabled = isDone,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("sand_strike_confirm_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SahelCrimson,
                        contentColor = SahelGoldRim
                    )
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Dresser le Takht", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Inspector bottom sheet displaying full canonical attributes & relations of a selected house.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamlHouseInspectorSheet(
    houseIndex: Int,
    allHouses: List<GeomanticFigure>,
    notationMode: Int,
    onDismiss: () -> Unit,
    onEditRequested: (() -> Unit)?
) {
    val fig = allHouses[houseIndex]
    val meta = GeomancyEngine.housesMeta[houseIndex]
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current
    val resolved = remember(fig, activeModel, alQawlData, bulughData) {
        NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
    }
    val matchingHouses = allHouses.indices.filter { allHouses[it].id == fig.id }.map { "M${it + 1}" }
    val elemColor = resolved.element.element?.let { Color(it.colorHex) } ?: Color(fig.element.colorHex)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val nazar = GeomancyEngine.nazar(fig)
    val nutq = GeomancyEngine.nutq(fig)
    val ittisal = GeomancyEngine.ittisal(fig)
    val infisal = GeomancyEngine.infisal(fig)
    val opposite = GeomancyEngine.oppositeFigure(fig)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Maison ${meta.number} : ${meta.nameFr}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${meta.tierLabelFr} • ${meta.nameAr} • ${meta.shortFr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer l'inspecteur")
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = elemColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.2.dp, elemColor.copy(alpha = 0.45f))
                ) {
                    GeomanticFigureGlyph(
                        rows = fig.rows,
                        notationMode = notationMode,
                        dotRadiusDp = 4.2.dp,
                        modifier = Modifier
                            .size(64.dp, 72.dp)
                            .padding(8.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "${resolved.primaryName} — ${resolved.secondaryName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            val elem = resolved.element.element
                            append("Élément : ${elem?.let { "${it.labelFr} (${it.labelAr})" } ?: "Non confirmé"}")
                            resolved.directionLabel?.let { append(" • $it") }
                            append(" • ${fig.dotCount} pts")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = elemColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Astre : ${fig.planetFr} • Signe : ${fig.zodiacFr} (${fig.zodiacAr})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${fig.quality.labelFr} • ${fig.movement.labelFr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Lettres : ${resolved.lettersAr} • Bazdaḥ : ${fig.bazdahValue} • Corps : ${fig.bodyPartFr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Passations dans le tirage (${matchingHouses.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = matchingHouses.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Rapports canoniques (Naẓar, Nuṭq, Ittiṣāl, Infiṣāl)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val resNazar = NotationModelResolver.resolveFigure(nazar, activeModel, alQawlData, bulughData)
                    val resNutq = NotationModelResolver.resolveFigure(nutq, activeModel, alQawlData, bulughData)
                    val resIttisal = NotationModelResolver.resolveFigure(ittisal, activeModel, alQawlData, bulughData)
                    val resInfisal = NotationModelResolver.resolveFigure(infisal, activeModel, alQawlData, bulughData)
                    val resOpp = NotationModelResolver.resolveFigure(opposite, activeModel, alQawlData, bulughData)
                    Text("• Naẓar (Regard) : ${resNazar.primaryName} — ${resNazar.secondaryName}", style = MaterialTheme.typography.bodySmall)
                    Text("• Nuṭq (Parole) : ${resNutq.primaryName} — ${resNutq.secondaryName}", style = MaterialTheme.typography.bodySmall)
                    Text("• Ittiṣāl (Jonction) : ${resIttisal.primaryName} — ${resIttisal.secondaryName}", style = MaterialTheme.typography.bodySmall)
                    Text("• Infiṣāl (Séparation) : ${resInfisal.primaryName} — ${resInfisal.secondaryName}", style = MaterialTheme.typography.bodySmall)
                    Text("• Opposée : ${resOpp.primaryName} — ${resOpp.secondaryName}", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (onEditRequested != null) {
                Button(
                    onClick = onEditRequested,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("inspector_edit_figure_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SahelCrimson,
                        contentColor = SahelGoldRim
                    )
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Changer la figure de M${meta.number}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
