package com.aesoltec.khatamraml.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aesoltec.khatamraml.khatam.KhatamSquareResult
import com.aesoltec.khatamraml.khatam.MagicSquareVerifier
import com.aesoltec.khatamraml.ui.theme.SahelCrimson
import com.aesoltec.khatamraml.ui.theme.SahelGoldRim
import com.aesoltec.khatamraml.ui.theme.SahelSandOchre
import com.aesoltec.khatamraml.ui.theme.SahelSandShadow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Emblème authentique du Sceau de Salomon (Khatam Souleyman) en pourpre royal et or.
 * Étoile à 8 branches entrelacée (Rub el Hizb) avec double anneau solaire.
 */
@Composable
fun SealOfSolomonEmblem(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 44.dp
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rOuter = size.minDimension * 0.46f
        val rSquare = rOuter * 0.80f

        // Halo doré discret
        drawCircle(
            color = SahelGoldRim.copy(alpha = 0.22f),
            radius = rOuter * 1.06f,
            center = Offset(cx, cy)
        )

        // Cercle de fond pourpre royal
        drawCircle(
            color = SahelCrimson,
            radius = rOuter,
            center = Offset(cx, cy)
        )

        // Double anneau or
        drawCircle(
            color = SahelGoldRim,
            radius = rOuter,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6.dp.toPx())
        )
        drawCircle(
            color = SahelGoldRim.copy(alpha = 0.55f),
            radius = rOuter * 0.87f,
            center = Offset(cx, cy),
            style = Stroke(width = 0.9.dp.toPx())
        )

        // Deux carrés entrelacés à 45° (Rub el Hizb)
        fun rotatedSquarePath(angleOffsetRad: Double): Path {
            return Path().apply {
                for (i in 0 until 4) {
                    val angle = angleOffsetRad + i * (PI / 2.0)
                    val px = cx + (rSquare * cos(angle)).toFloat()
                    val py = cy + (rSquare * sin(angle)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
        }

        val strokePx = 1.5.dp.toPx()
        drawPath(
            path = rotatedSquarePath(PI / 4.0),
            color = SahelGoldRim,
            style = Stroke(width = strokePx)
        )
        drawPath(
            path = rotatedSquarePath(0.0),
            color = SahelGoldRim,
            style = Stroke(width = strokePx)
        )

        // Petit octogone / cercle sacré central
        drawCircle(
            color = SahelGoldRim.copy(alpha = 0.20f),
            radius = rOuter * 0.28f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = SahelGoldRim,
            radius = rOuter * 0.14f,
            center = Offset(cx, cy)
        )
    }
}

private fun formatNum(value: Int, useArabicNumerals: Boolean): String {
    val raw = value.toString()
    return if (useArabicNumerals) MagicSquareVerifier.toArabicIndic(raw) else raw
}

/**
 * Tableau interactif du carré magique (Wafq / Khatam Souleyman) sur tablette de sable doré du Sahel.
 * Permet d'inspecter chaque case, de surligner ligne/colonne/diagonale, et affiche la vérification réelle.
 */
@Composable
fun KhatamSquareBoard(
    result: KhatamSquareResult,
    useArabicNumerals: Boolean,
    onToggleNumerals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val n = result.gridSize.coerceIn(3, 7)
    val verification = result.verification
    var selectedCell by remember(result.cells) { mutableStateOf<Pair<Int, Int>?>(null) }
    var replayTrigger by remember(result.cells) { mutableIntStateOf(0) }
    var visibleCells by remember(result.cells) { mutableIntStateOf(n * n) }
    LaunchedEffect(replayTrigger) {
        if (replayTrigger > 0) {
            visibleCells = 0
            for (i in 1..(n * n)) {
                kotlinx.coroutines.delay(if (n >= 6) 35L else 75L)
                visibleCells = i
            }
        }
    }

    val sandTabletBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFEBD09C),
                Color(0xFFDAB173),
                Color(0xFFC89654)
            )
        )
    }

    val sandInk = Color(0xFF221409)
    val sandInkMuted = Color(0xFF4F341D)
    val validGreen = Color(0xFF1F6A3B)
    val warnAmber = Color(0xFF9E470A)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("khatam_square_board"),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(2.dp, SahelSandOchre),
        shadowElevation = 6.dp,
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(sandTabletBrush)
                .drawBehind {
                    // Grain minéral déterministe subtil évoquant le sable fin du Sahel
                    var seed = 4219
                    val grainLight = Color(0xFFFDEBC8).copy(alpha = 0.24f)
                    val grainDark = Color(0xFF5D3717).copy(alpha = 0.14f)
                    repeat(180) {
                        seed = (seed * 1103515245 + 12345) and 0x7fffffff
                        val gx = (seed % 1000) / 1000f * size.width
                        seed = (seed * 1103515245 + 12345) and 0x7fffffff
                        val gy = (seed % 1000) / 1000f * size.height
                        val gr = if (seed % 3 == 0) 1.5f else 0.9f
                        drawCircle(
                            color = if (seed % 2 == 0) grainLight else grainDark,
                            radius = gr,
                            center = Offset(gx, gy)
                        )
                    }
                    // Double filet intérieur gravé
                    val inset = 8.dp.toPx()
                    drawRect(
                        color = SahelCrimson.copy(alpha = 0.35f),
                        topLeft = Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(
                            size.width - inset * 2,
                            size.height - inset * 2
                        ),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
        ) {
            SahelianChevronBorder(
                height = 12.dp,
                color = SahelGoldRim,
                tintBg = SahelCrimson
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // En-tête : Sceau + Titres + Toggle ١٢٣ / 123
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SealOfSolomonEmblem(sizeDp = 42.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = result.titleAr,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = SahelCrimson,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = result.titleFr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = sandInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleNumerals)
                            .testTag("khatam_numerals_toggle"),
                        shape = RoundedCornerShape(10.dp),
                        color = SahelCrimson,
                        border = BorderStroke(1.2.dp, SahelGoldRim)
                    ) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (useArabicNumerals) "123" else "١٢٣",
                                color = SahelGoldRim,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Badge de vérification mathématique authentique
                val statusColor = if (verification.isPerfect) validGreen else warnAmber
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (verification.isPerfect) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = if (verification.isPerfect) "Carré vérifié" else "Vérification partielle",
                            tint = statusColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (verification.isPerfect) {
                                    "Constante magique = ${formatNum(result.magicConstant, useArabicNumerals)} vérifiée"
                                } else {
                                    "Constante attendue ${formatNum(result.magicConstant, useArabicNumerals)} (sommes réelles affichées)"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                            Text(
                                text = buildString {
                                    append("Grille ${n}×${n} • Lettre ${result.fawatihLetterAr}")
                                    append(if (verification.hasDistinctCells) " • Cases distinctes ✓" else " • Doublons détectés")
                                },
                                fontSize = 11.sp,
                                color = sandInkMuted
                            )
                        }
                        TextButton(
                            onClick = { replayTrigger++ },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Animer", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SahelCrimson)
                        }
                    }
                }

                // Matrice interactive N×N avec sommes de lignes, colonnes et diagonales
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF4B2B13).copy(alpha = 0.12f))
                        .border(1.5.dp, SahelCrimson.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val selR = selectedCell?.first
                    val selC = selectedCell?.second
                    val selOnMainDiag = selR != null && selC != null && selR == selC
                    val selOnAntiDiag = selR != null && selC != null && (selR + selC == n - 1)

                    for (r in 0 until n) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (c in 0 until n) {
                                val value = result.valueAt(r, c)
                                val isSelected = selR == r && selC == c
                                val inHighlightAxis = (selR == r || selC == c) ||
                                    (selOnMainDiag && r == c) ||
                                    (selOnAntiDiag && (r + c == n - 1))

                                val cellBg = when {
                                    isSelected -> SahelCrimson
                                    inHighlightAxis -> SahelGoldRim.copy(alpha = 0.65f)
                                    else -> Color(0xFFF6E3BF).copy(alpha = 0.85f)
                                }
                                val cellTextColor = if (isSelected) SahelGoldRim else sandInk
                                val cellBorder = when {
                                    isSelected -> BorderStroke(2.dp, SahelGoldRim)
                                    inHighlightAxis -> BorderStroke(1.2.dp, SahelCrimson.copy(alpha = 0.7f))
                                    else -> BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.75f))
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            selectedCell = if (isSelected) null else (r to c)
                                        }
                                        .testTag("khatam_cell_${r}_${c}"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = cellBg,
                                    border = cellBorder
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 1.dp, vertical = 6.dp)
                                    ) {
                                        val isRevealed = (r * n + c) < visibleCells
                                        Text(
                                            text = if (isRevealed) formatNum(value, useArabicNumerals) else "·",
                                            color = cellTextColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = when (n) {
                                                3 -> 19.sp
                                                4 -> 15.sp
                                                5 -> 13.sp
                                                6 -> 11.5.sp
                                                else -> 10.sp
                                            },
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Somme de la ligne à droite
                            val rowSum = verification.rowSums.getOrElse(r) { 0 }
                            val rowOk = rowSum == result.magicConstant
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (rowOk) validGreen.copy(alpha = 0.16f)
                                        else warnAmber.copy(alpha = 0.22f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatNum(rowSum, useArabicNumerals),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rowOk) validGreen else warnAmber,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Ligne inférieure des sommes de colonnes + coin Σ
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (c in 0 until n) {
                            val colSum = verification.colSums.getOrElse(c) { 0 }
                            val colOk = colSum == result.magicConstant
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (colOk) validGreen.copy(alpha = 0.16f)
                                        else warnAmber.copy(alpha = 0.22f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatNum(colSum, useArabicNumerals),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (colOk) validGreen else warnAmber,
                                    maxLines = 1
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(SahelCrimson.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Σ",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SahelCrimson
                            )
                        }
                    }
                }

                // Badges des deux diagonales
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val mainOk = verification.mainDiagSum == result.magicConstant
                    val antiOk = verification.antiDiagSum == result.magicConstant
                    DiagonalSumBadge(
                        label = "↘ Diagonale 1",
                        sumText = formatNum(verification.mainDiagSum, useArabicNumerals),
                        isValid = mainOk,
                        validColor = validGreen,
                        warnColor = warnAmber,
                        modifier = Modifier.weight(1f)
                    )
                    DiagonalSumBadge(
                        label = "↙ Diagonale 2",
                        sumText = formatNum(verification.antiDiagSum, useArabicNumerals),
                        isValid = antiOk,
                        validColor = validGreen,
                        warnColor = warnAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Inspecteur de case sélectionnée
                val sel = selectedCell
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF3E220D).copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Information case",
                            tint = SahelCrimson,
                            modifier = Modifier.size(16.dp)
                        )
                        if (sel != null) {
                            val (r, c) = sel
                            val v = result.valueAt(r, c)
                            val parity = if (v % 2 == 0) "Pair (Zouj)" else "Impair (Fard)"
                            val rSum = verification.rowSums.getOrElse(r) { 0 }
                            val cSum = verification.colSums.getOrElse(c) { 0 }
                            Text(
                                text = "Case L${r + 1}·C${c + 1} = ${formatNum(v, useArabicNumerals)} ($parity) • Σ ligne ${formatNum(rSum, useArabicNumerals)} • Σ col ${formatNum(cSum, useArabicNumerals)}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = sandInk
                            )
                        } else {
                            Text(
                                text = "Touchez une case pour surligner sa ligne, colonne, diagonale et sa parité.",
                                fontSize = 11.5.sp,
                                color = sandInkMuted
                            )
                        }
                    }
                }
            }

            SahelianChevronBorder(
                height = 12.dp,
                color = SahelGoldRim,
                tintBg = SahelCrimson
            )
        }
    }
}

@Composable
private fun DiagonalSumBadge(
    label: String,
    sumText: String,
    isValid: Boolean,
    validColor: Color,
    warnColor: Color,
    modifier: Modifier = Modifier
) {
    val accent = if (isValid) validColor else warnColor
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = Color(0xFF3A2411),
                fontWeight = FontWeight.Medium
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isValid) "$sumText ✓" else sumText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }
    }
}
