package com.aesoltec.khatamraml.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aesoltec.khatamraml.R
import com.aesoltec.khatamraml.geomancy.DamirEngine
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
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
 * Calculateur interactif du Ḍamīr intégré à l'écran de consultation :
 * Étape 1 : Sélection des 4 Mères (M1–M4)
 * Étape 2 : Sélection / ajustement des 2 Témoins (M13–M14) avec recalcul instantané de M15 & M16
 * Étape 3 : Détermination complète du Ḍamīr (Convergence, Voie du Point, Sahel & Calculs)
 */
@Composable
fun RamlDamirCalculatorCard(
    activeHouses: List<GeomanticFigure>,
    notationMode: Int,
    onApplyToCast: (
        m1: GeomanticFigure,
        m2: GeomanticFigure,
        m3: GeomanticFigure,
        m4: GeomanticFigure,
        customM13: GeomanticFigure?,
        customM14: GeomanticFigure?
    ) -> Unit,
    onOpenDamirGuide: () -> Unit,
    onExportDamirReport: ((com.aesoltec.khatamraml.geomancy.DamirConsultationReport) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current

    var expanded by remember { mutableStateOf(true) }
    var currentStep by remember { mutableIntStateOf(0) } // 0=Mères, 1=Témoins, 2=Ḍamīr
    var activeMotherIdx by remember { mutableIntStateOf(0) } // 0..3
    var activeWitnessSlot by remember { mutableIntStateOf(12) } // 12=M13, 13=M14

    val mothers = remember {
        mutableStateListOf(
            activeHouses.getOrElse(0) { GeomancyEngine.figureById(14) },
            activeHouses.getOrElse(1) { GeomancyEngine.figureById(5) },
            activeHouses.getOrElse(2) { GeomancyEngine.figureById(9) },
            activeHouses.getOrElse(3) { GeomancyEngine.figureById(16) }
        )
    }
    var customM13 by remember { mutableStateOf<GeomanticFigure?>(null) }
    var customM14 by remember { mutableStateOf<GeomanticFigure?>(null) }

    val baseShield = remember(mothers[0].id, mothers[1].id, mothers[2].id, mothers[3].id) {
        GeomancyEngine.buildShieldFromMothers(mothers[0], mothers[1], mothers[2], mothers[3])
    }
    val effectiveShield = remember(baseShield, customM13?.id, customM14?.id) {
        val list = baseShield.toMutableList()
        if (customM13 != null && customM13!!.id != list[12].id) list[12] = customM13!!
        if (customM14 != null && customM14!!.id != list[13].id) list[13] = customM14!!
        if (list[12].id != baseShield[12].id || list[13].id != baseShield[13].id) {
            list[14] = GeomancyEngine.combineFigures(list[12], list[13])
            list[15] = GeomancyEngine.combineFigures(list[14], list[0])
        }
        list.toList()
    }
    val hasWitnessOverride = customM13 != null && customM13!!.id != baseShield[12].id ||
        customM14 != null && customM14!!.id != baseShield[13].id
    val damirReport = remember(effectiveShield) { DamirEngine.analyze(effectiveShield) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("raml_damir_calculator_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, SahelCrimson.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("raml_damir_calc_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SahelCrimson.copy(alpha = 0.12f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = null,
                        tint = SahelCrimson,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.raml_damir_calc_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.raml_damir_calc_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Réduire le calculateur" else "Déplier le calculateur",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Step selector pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val stepLabels = listOf("1. Mères M1–M4", "2. Témoins M13–M14", "3. Ḍamīr")
                        stepLabels.forEachIndexed { idx, label ->
                            val selected = currentStep == idx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { currentStep = idx }
                                    .testTag("damir_calc_step_${idx + 1}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) SahelCrimson else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) SahelGoldRim else SahelSandOchre.copy(alpha = 0.4f)
                                )
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) SahelGoldRim else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    when (currentStep) {
                        0 -> {
                            // STEP 1: Mothers M1..M4
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (activeHouses.size >= 4) {
                                            for (i in 0..3) mothers[i] = activeHouses[i]
                                            customM13 = null
                                            customM14 = null
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("damir_calc_sync_cast_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Tirage actif", fontSize = 12.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val r = Random(System.nanoTime())
                                        for (i in 0..3) {
                                            mothers[i] = GeomancyEngine.findFigureByRows(List(4) { r.nextBoolean() })
                                        }
                                        customM13 = null
                                        customM14 = null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("damir_calc_randomize_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Aléatoire", fontSize = 12.sp, maxLines = 1)
                                }
                            }

                            // 4 Mother selector slots in RTL order (M4..M1)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (mIdx in 3 downTo 0) {
                                    val fig = mothers[mIdx]
                                    val isSel = activeMotherIdx == mIdx
                                    val res = remember(fig, activeModel, alQawlData, bulughData) {
                                        NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
                                    }
                                    val elemColor = res.element.element?.let { Color(it.colorHex) }
                                        ?: Color(fig.element.colorHex)
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 90.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { activeMotherIdx = mIdx }
                                            .testTag("damir_calc_mother_slot_${mIdx + 1}"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        border = BorderStroke(
                                            width = if (isSel) 2.dp else 1.dp,
                                            color = if (isSel) SahelCrimson else elemColor.copy(alpha = 0.45f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "M${mIdx + 1}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) SahelCrimson else elemColor
                                            )
                                            GeomanticFigureGlyph(
                                                rows = fig.rows,
                                                notationMode = notationMode,
                                                dotRadiusDp = 2.6.dp,
                                                modifier = Modifier.size(30.dp, 36.dp)
                                            )
                                            Text(
                                                text = res.primaryName,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }

                            // 4-row bit toggle for active Mother
                            val curMother = mothers[activeMotherIdx]
                            val resolvedMother = remember(curMother, activeModel, alQawlData, bulughData) {
                                NotationModelResolver.resolveFigure(curMother, activeModel, alQawlData, bulughData)
                            }
                            RowBitTogglePanel(
                                houseLabel = "M${activeMotherIdx + 1} : ${resolvedMother.primaryName} (${curMother.binaryCode})",
                                rows = curMother.rows,
                                notationMode = notationMode,
                                tagPrefix = "damir_calc_mother_row",
                                onToggleRow = { rIdx ->
                                    val next = curMother.rows.toMutableList()
                                    next[rIdx] = !next[rIdx]
                                    mothers[activeMotherIdx] = GeomancyEngine.findFigureByRows(next)
                                    customM13 = null
                                    customM14 = null
                                }
                            )

                            // 16-figure picker grid (4x4 static grid for nested scroll compatibility)
                            FigureCompactGrid4x4(
                                selectedFigureId = curMother.id,
                                notationMode = notationMode,
                                tagPrefix = "damir_calc_pick_fig",
                                onPick = { fig ->
                                    mothers[activeMotherIdx] = fig
                                    customM13 = null
                                    customM14 = null
                                }
                            )

                            // Derived Daughters/Nephews summary pill
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = buildString {
                                        append("Filles dérivées (M5–M8) : ")
                                        append((4..7).joinToString(" · ") { i ->
                                            val f = baseShield[i]
                                            NotationModelResolver.resolveFigure(f, activeModel, alQawlData, bulughData).primaryName
                                        })
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }

                            Button(
                                onClick = { currentStep = 1 },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("damir_calc_next_to_witnesses_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SahelCrimson,
                                    contentColor = SahelGoldRim
                                )
                            ) {
                                Text("Étape 2 : Témoins (M13–M14) →", fontWeight = FontWeight.Bold)
                            }
                        }

                        1 -> {
                            // STEP 2: Witnesses (M13 & M14) + Live M15 & M16 preview
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Témoins dérivés de M9–M12 (modifiables si besoin)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasWitnessOverride) {
                                    TextButton(
                                        onClick = {
                                            customM13 = null
                                            customM14 = null
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("damir_calc_reset_witnesses_btn")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Canonique", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Witness RTL pair: M14 (Left) & M13 (Right)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    13 to "Témoin Gauche (M14)",
                                    12 to "Témoin Droit (M13)"
                                ).forEach { (idx, title) ->
                                    val fig = effectiveShield[idx]
                                    val isSel = activeWitnessSlot == idx
                                    val isModified = fig.id != baseShield[idx].id
                                    val res = remember(fig, activeModel, alQawlData, bulughData) {
                                        NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 104.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { activeWitnessSlot = idx }
                                            .testTag("damir_calc_witness_slot_${idx + 1}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        border = BorderStroke(
                                            width = if (isSel) 2.dp else 1.dp,
                                            color = if (isSel) SahelCrimson else SahelSandOchre.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (isModified) "$title • Modifié" else title,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isModified || isSel) SahelCrimson else MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            GeomanticFigureGlyph(
                                                rows = fig.rows,
                                                notationMode = notationMode,
                                                dotRadiusDp = 3.2.dp,
                                                modifier = Modifier.size(36.dp, 44.dp)
                                            )
                                            Text(
                                                text = "${res.primaryName} (${fig.binaryCode})",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Live M15 (Judge) & M16 (Conclave) readout
                            val judge = effectiveShield[14]
                            val conclave = effectiveShield[15]
                            val resJudge = remember(judge, activeModel, alQawlData, bulughData) {
                                NotationModelResolver.resolveFigure(judge, activeModel, alQawlData, bulughData)
                            }
                            val resConclave = remember(conclave, activeModel, alQawlData, bulughData) {
                                NotationModelResolver.resolveFigure(conclave, activeModel, alQawlData, bulughData)
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("damir_calc_judge_preview"),
                                shape = RoundedCornerShape(10.dp),
                                color = SahelSandGold.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, SahelSandGold.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GeomanticFigureGlyph(
                                        rows = judge.rows,
                                        notationMode = notationMode,
                                        dotRadiusDp = 2.8.dp,
                                        modifier = Modifier.size(34.dp, 40.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Juge M15 (M13+M14) : ${resJudge.primaryName} (${judge.dotCount} pts · ${if (judge.dotCount % 2 == 0) "Pair ✓" else "Impair"})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Conclave M16 (M15+M1) : ${resConclave.primaryName} (${conclave.binaryCode})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            val activeWFig = effectiveShield[activeWitnessSlot]
                            val resW = remember(activeWFig, activeModel, alQawlData, bulughData) {
                                NotationModelResolver.resolveFigure(activeWFig, activeModel, alQawlData, bulughData)
                            }
                            RowBitTogglePanel(
                                houseLabel = "Ajuster M${activeWitnessSlot + 1} : ${resW.primaryName} (${activeWFig.binaryCode})",
                                rows = activeWFig.rows,
                                notationMode = notationMode,
                                tagPrefix = "damir_calc_witness_row",
                                onToggleRow = { rIdx ->
                                    val next = activeWFig.rows.toMutableList()
                                    next[rIdx] = !next[rIdx]
                                    val newFig = GeomancyEngine.findFigureByRows(next)
                                    if (activeWitnessSlot == 12) customM13 = newFig else customM14 = newFig
                                }
                            )

                            FigureCompactGrid4x4(
                                selectedFigureId = activeWFig.id,
                                notationMode = notationMode,
                                tagPrefix = "damir_calc_witness_pick_fig",
                                onPick = { fig ->
                                    if (activeWitnessSlot == 12) customM13 = fig else customM14 = fig
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { currentStep = 0 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("damir_calc_back_to_mothers_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("← Mères")
                                }
                                Button(
                                    onClick = { currentStep = 2 },
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("damir_calc_next_to_result_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SahelCrimson,
                                        contentColor = SahelGoldRim
                                    )
                                ) {
                                    Text("Calculer le Ḍamīr →", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        else -> {
                            // STEP 3: Determined Damir Synthesis & Apply Action
                            val top = damirReport.convergenceRanking.firstOrNull()
                            val way = damirReport.wayOfPoint
                            val sahel = damirReport.sahel
                            val arith = damirReport.arithmetic

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("damir_calc_result_summary"),
                                shape = RoundedCornerShape(12.dp),
                                color = SahelCrimson.copy(alpha = 0.08f),
                                border = BorderStroke(1.2.dp, SahelCrimson.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (top != null) {
                                        val resTop = remember(top.figure, activeModel, alQawlData, bulughData) {
                                            NotationModelResolver.resolveFigure(top.figure, activeModel, alQawlData, bulughData)
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            GeomanticFigureGlyph(
                                                rows = top.figure.rows,
                                                notationMode = notationMode,
                                                dotRadiusDp = 3.4.dp,
                                                modifier = Modifier.size(38.dp, 46.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Ḍamīr convergent : M${top.houseNumber} (${top.houseMeta.nameFr})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SahelCrimson
                                                )
                                                Text(
                                                    text = "${resTop.primaryName} · ${top.aliKaitinaLabel} (${top.score} pts)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        top.reasonsFr.forEach { reason ->
                                            Text(
                                                text = "• $reason",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    Text(
                                        text = "Voie du Point (Sayr al-Nuqṭa) : ${way.summaryFr}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Sahel & Calculs : Ancre M${sahel.primaryAnchorHouse} • M1–4 % 12 = M${arith.mothersMod12House} • M1–15 % 12 = M${arith.shieldMod12House} • Tirchī = ${arith.tirchiFigure.nameFr}" +
                                            (arith.falkTargetHouse?.let { " • Al-Falk p.360 = M$it" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onApplyToCast(
                                            mothers[0],
                                            mothers[1],
                                            mothers[2],
                                            mothers[3],
                                            customM13,
                                            customM14
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("damir_calc_apply_shield_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SahelCrimson,
                                        contentColor = SahelGoldRim
                                    )
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Appliquer au tirage", fontWeight = FontWeight.Bold, maxLines = 1)
                                }

                                OutlinedButton(
                                    onClick = {
                                        onApplyToCast(
                                            mothers[0],
                                            mothers[1],
                                            mothers[2],
                                            mothers[3],
                                            customM13,
                                            customM14
                                        )
                                        onOpenDamirGuide()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("damir_calc_open_guide_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Guide", maxLines = 1)
                                }
                            }

                            if (onExportDamirReport != null) {
                                OutlinedButton(
                                    onClick = { onExportDamirReport(damirReport) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("damir_calc_export_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.7f))
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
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
                }
            }
        }
    }
}

@Composable
private fun RowBitTogglePanel(
    houseLabel: String,
    rows: List<Boolean>,
    notationMode: Int,
    tagPrefix: String,
    onToggleRow: (Int) -> Unit
) {
    val rowNames = listOf("Feu", "Air", "Eau", "Terre")
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GeomanticFigureGlyph(
                rows = rows,
                notationMode = notationMode,
                dotRadiusDp = 3.2.dp,
                modifier = Modifier.size(36.dp, 48.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = houseLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    rows.forEachIndexed { rIdx, isZouj ->
                        OutlinedButton(
                            onClick = { onToggleRow(rIdx) },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("${tagPrefix}_$rIdx"),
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
}

@Composable
private fun FigureCompactGrid4x4(
    selectedFigureId: Int,
    notationMode: Int,
    tagPrefix: String,
    onPick: (GeomanticFigure) -> Unit
) {
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        GeomancyEngine.allFigures.chunked(4).forEach { rowFigs ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                rowFigs.forEach { fig ->
                    val isSel = fig.id == selectedFigureId
                    val res = remember(fig, activeModel, alQawlData, bulughData) {
                        NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
                    }
                    val elemColor = res.element.element?.let { Color(it.colorHex) }
                        ?: Color(fig.element.colorHex)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 60.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPick(fig) }
                            .testTag("${tagPrefix}_${fig.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            width = if (isSel) 1.8.dp else 1.dp,
                            color = if (isSel) SahelCrimson else elemColor.copy(alpha = 0.35f)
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
                                dotRadiusDp = 2.1.dp,
                                modifier = Modifier.size(26.dp, 28.dp)
                            )
                            Text(
                                text = res.primaryName,
                                fontSize = 8.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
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
