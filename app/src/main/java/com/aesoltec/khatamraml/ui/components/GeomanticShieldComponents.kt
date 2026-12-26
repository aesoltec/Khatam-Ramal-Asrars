package com.aesoltec.khatamraml.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticElement
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.HouseMeta
import com.aesoltec.khatamraml.geomancy.LocalAlQawlBookData
import com.aesoltec.khatamraml.geomancy.LocalBulughBookData
import com.aesoltec.khatamraml.geomancy.LocalNotationModel
import com.aesoltec.khatamraml.geomancy.NotationModelResolver

/**
 * Dessine une figure géomantique authentique à 4 rangs (Feu, Air, Eau, Terre).
 * notationMode = 0 : Points colorés par élément (style moderne pédagogique).
 * notationMode = 1 : Points & Traits de manuscrit (• = 1 point, — = 2 points).
 * notationMode = 2 : Cupules creusées dans le sable doré du Sahel (relief 3D).
 */
@Composable
fun GeomanticFigureGlyph(
    rows: List<Boolean>,
    notationMode: Int = 0,
    modifier: Modifier = Modifier,
    dotRadiusDp: Dp = 3.2.dp,
    inkColor: Color = MaterialTheme.colorScheme.onSurface,
    onSandSurface: Boolean = false
) {
    val elementColors = remember {
        listOf(
            Color(GeomanticElement.FEU.colorHex),
            Color(GeomanticElement.AIR.colorHex),
            Color(GeomanticElement.EAU.colorHex),
            Color(GeomanticElement.TERRE.colorHex)
        )
    }

    Canvas(modifier = modifier) {
        val radiusPx = dotRadiusDp.toPx()
        val verticalPad = radiusPx * 1.3f
        val usableH = (size.height - 2 * verticalPad).coerceAtLeast(12f)
        val stepY = usableH / 3f
        val cx = size.width / 2f
        val spreadX = minOf(size.width * 0.24f, radiusPx * 2.2f).coerceAtLeast(radiusPx * 1.6f)
        val needsSandBacking = notationMode == 2 && !onSandSurface

        if (needsSandBacking) {
            val cr = 4.dp.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFE9CD98), Color(0xFFD2A565))
                ),
                cornerRadius = CornerRadius(cr, cr)
            )
            drawRoundRect(
                color = Color(0xFFA6722B).copy(alpha = 0.72f),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = 0.9.dp.toPx())
            )
        }

        rows.take(4).forEachIndexed { idx, isZouj ->
            val y = verticalPad + idx * stepY
            when (notationMode) {
                1 -> {
                    // Mode Traits & Points manuscrits (• / —)
                    if (isZouj) {
                        val halfLine = minOf(size.width * 0.34f, radiusPx * 3.2f).coerceAtLeast(radiusPx * 2.2f)
                        drawLine(
                            color = inkColor,
                            start = Offset(cx - halfLine, y),
                            end = Offset(cx + halfLine, y),
                            strokeWidth = (radiusPx * 1.15f).coerceAtLeast(2.2f),
                            cap = StrokeCap.Round
                        )
                    } else {
                        drawCircle(color = inkColor, radius = radiusPx * 0.95f, center = Offset(cx, y))
                    }
                }
                2 -> {
                    // Mode Sable du Sahel : Cupules creusées avec crête éclairée & ombre profonde
                    val sandHighlight = Color(0xFFFDEBC8)
                    val sandRimShadow = Color(0xFF5C3515)
                    val sandDepression = Color(0xFF221208)
                    val r = radiusPx * 1.02f
                    val points = if (isZouj) listOf(cx - spreadX, cx + spreadX) else listOf(cx)
                    points.forEach { px ->
                        // Crête lumineuse inférieure (lumière rasante du désert venant du haut)
                        drawCircle(color = sandHighlight.copy(alpha = 0.62f), radius = r * 1.28f, center = Offset(px, y + 0.9f))
                        // Rebord supérieur ombré de la cupule
                        drawCircle(color = sandRimShadow.copy(alpha = 0.82f), radius = r * 1.18f, center = Offset(px, y - 0.8f))
                        // Fond creux sombre dans le sable
                        drawCircle(color = sandDepression, radius = r, center = Offset(px, y))
                    }
                }
                else -> {
                    // Mode 0 : Points colorés par Élément
                    val color = elementColors[idx]
                    if (isZouj) {
                        drawCircle(color = color.copy(alpha = 0.20f), radius = radiusPx * 1.45f, center = Offset(cx - spreadX, y))
                        drawCircle(color = color, radius = radiusPx, center = Offset(cx - spreadX, y))
                        drawCircle(color = color.copy(alpha = 0.20f), radius = radiusPx * 1.45f, center = Offset(cx + spreadX, y))
                        drawCircle(color = color, radius = radiusPx, center = Offset(cx + spreadX, y))
                    } else {
                        drawCircle(color = color.copy(alpha = 0.22f), radius = radiusPx * 1.45f, center = Offset(cx, y))
                        drawCircle(color = color, radius = radiusPx, center = Offset(cx, y))
                    }
                }
            }
        }
    }
}

/**
 * Médaillon losange talismanique royal en pourpre et or, inspiré du tracé traditionnel sahélo-saharien.
 */
@Composable
fun SahelianTalismanDiamond(
    figure: GeomanticFigure,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 46.dp
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val halfW = size.width * 0.46f
        val halfH = size.height * 0.46f

        val diamondPath = Path().apply {
            moveTo(cx, cy - halfH)
            lineTo(cx + halfW, cy)
            lineTo(cx, cy + halfH)
            lineTo(cx - halfW, cy)
            close()
        }

        // Fond pourpre royal
        drawPath(diamondPath, color = Color(0xFF7E1528))

        // Liseré or précieux
        drawPath(diamondPath, color = Color(0xFFF5C869), style = Stroke(width = 2.dp.toPx()))

        val innerPath = Path().apply {
            moveTo(cx, cy - halfH * 0.86f)
            lineTo(cx + halfW * 0.86f, cy)
            lineTo(cx, cy + halfH * 0.86f)
            lineTo(cx - halfW * 0.86f, cy)
            close()
        }
        drawPath(innerPath, color = Color(0xFFF5C869).copy(alpha = 0.55f), style = Stroke(width = 0.9.dp.toPx()))

        // Points dorés de la figure
        val usableH = halfH * 1.25f
        val stepY = usableH / 3.2f
        val startY = cy - usableH / 2f
        val dotR = 1.9.dp.toPx()
        val spread = 3.8.dp.toPx()

        figure.rows.take(4).forEachIndexed { idx, isZouj ->
            val y = startY + idx * stepY
            if (isZouj) {
                drawCircle(Color(0xFFFDE8C0), radius = dotR, center = Offset(cx - spread, y))
                drawCircle(Color(0xFFFDE8C0), radius = dotR, center = Offset(cx + spread, y))
            } else {
                drawCircle(Color(0xFFFDE8C0), radius = dotR, center = Offset(cx, y))
            }
        }
    }
}

/**
 * Frise géométrique traditionnelle sahélo-saharienne (chevrons et losanges gravés).
 */
@Composable
fun SahelianChevronBorder(
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    color: Color = Color(0xFFC7882E),
    tintBg: Color = Color(0xFF26180E)
) {
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val stroke = 1.4.dp.toPx()
        val h = size.height
        val stepW = h * 1.25f
        val count = (size.width / stepW).toInt() + 1

        drawRect(color = tintBg)

        for (i in 0 until count) {
            val x0 = i * stepW
            val xMid = x0 + stepW / 2f
            val xEnd = x0 + stepW
            drawLine(color = color.copy(alpha = 0.75f), start = Offset(x0, h), end = Offset(xMid, 0f), strokeWidth = stroke)
            drawLine(color = color.copy(alpha = 0.75f), start = Offset(xMid, 0f), end = Offset(xEnd, h), strokeWidth = stroke)
            drawLine(color = color.copy(alpha = 0.45f), start = Offset(xMid, h * 0.45f), end = Offset(xMid, h), strokeWidth = stroke * 0.8f)
        }
        drawLine(color = color, start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = stroke)
        drawLine(color = color, start = Offset(0f, h), end = Offset(size.width, h), strokeWidth = stroke)
    }
}

/**
 * Plateau complet du Bouclier / Takht à 16 Maisons en sens traditionnel Droite → Gauche (RTL) :
 * - Étage I : [M8] [M7] [M6] [M5] [M4] [M3] [M2] [M1]
 * - Étage II : [M12] [M11] [M10] [M9]
 * - Étage III : [M14 Gauche] [M13 Droit]
 * - Étage IV : [M15 Juge] — M15 + M1 — [M16 Conclave]
 */
@Composable
fun GeomanticShieldBoard(
    houses: List<GeomanticFigure>,
    notationMode: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    isTaskinLayout: Boolean = false,
    useManuscriptNames: Boolean = false,
    slotSubLabels: List<String>? = null,
    highlightedFigureId: Int? = null,
    highlightedHouseNumbers: Set<Int> = emptySet(),
    selectedHouseNumber: Int? = null,
    sourceNames: List<String>? = null,
    sourceGlyphRows: Map<Int, List<Int>> = emptyMap(),
    onHouseClick: (houseIndex0Based: Int) -> Unit = {}
) {
    if (houses.size < 16) return
    val isSandMode = notationMode == 2
    val lineColor = if (isSandMode) Color(0xFF6E421B).copy(alpha = 0.72f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    val judge = houses.getOrElse(14) { GeomancyEngine.allFigures[14] }
    val boardShape = RoundedCornerShape(if (compact) 10.dp else 13.dp)

    val sandBackgroundModifier = if (isSandMode) {
        Modifier
            .clip(boardShape)
            .drawBehind {
                // Dégradé de sable doré du Sahel
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFE9CD98),
                            Color(0xFFD7AD6F),
                            Color(0xFFC59453)
                        )
                    )
                )
                // Grain fin de sable déterministe (sans allocation)
                val step = 14f
                var seed = 17
                var y = 6f
                while (y < size.height) {
                    var x = 6f
                    while (x < size.width) {
                        seed = (seed * 1103515245 + 12345) and 0x7fffffff
                        val dx = (seed % 11) - 5f
                        seed = (seed * 1103515245 + 12345) and 0x7fffffff
                        val dy = (seed % 11) - 5f
                        val isLight = (seed and 1) == 0
                        drawCircle(
                            color = if (isLight) Color(0xFFFDEBC8).copy(alpha = 0.18f) else Color(0xFF5A3415).copy(alpha = 0.12f),
                            radius = if ((seed and 3) == 0) 1.5f else 0.9f,
                            center = Offset(x + dx, y + dy)
                        )
                        x += step
                    }
                    y += step
                }
                // Double cadre gravé traditionnel sahélien
                val outerInset = 3.dp.toPx()
                val innerInset = 6.dp.toPx()
                drawRoundRect(
                    color = Color(0xFF7A491E).copy(alpha = 0.72f),
                    topLeft = Offset(outerInset, outerInset),
                    size = Size(size.width - outerInset * 2, size.height - outerInset * 2),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFFF5C869).copy(alpha = 0.65f),
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }
            .padding(if (compact) 8.dp else 10.dp)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(sandBackgroundModifier),
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
    ) {
        if (!compact) {
            // Header Takht du Sahel (médaillon du juge réservé au thème divinatoire)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (isTaskinLayout) "تـسـكـيـن الـرمـل • 8/4/2/2" else "تـخـت الـرمـل • سـاحـل",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isSandMode) Color(0xFF22150B) else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isTaskinLayout) {
                            "Suite ordonnée 8 / 4 / 2 / 2 · droite → gauche"
                        } else {
                            "Thème des 16 maisons · lecture de droite à gauche"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = if (isSandMode) Color(0xFF4C3016) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!isTaskinLayout) {
                    SahelianTalismanDiamond(
                        figure = judge,
                        sizeDp = 38.dp
                    )
                }
            }
            HorizontalDivider(
                color = if (isSandMode) Color(0xFF7A491E).copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                thickness = 1.dp
            )
            Spacer(Modifier.height(2.dp))
        }

        if (isTaskinLayout) {
            // Disposition universelle 8 / 4 / 2 / 2 (droite → gauche) pour les Taskīns,
            // sans crochets de dérivation XOR ni formule M15+M1 afin de ne pas confondre ordre fixe et calcul.
            val dividerColor = if (isSandMode) Color(0xFF7A491E).copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)

            // Rangée 1 : 8 cases (8 → 1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
            ) {
                for (slotNum in 8 downTo 1) {
                    val idx = slotNum - 1
                    ShieldHouseCell(
                        houseNumber = slotNum,
                        meta = GeomancyEngine.housesMeta[idx],
                        figure = houses[idx],
                        notationMode = notationMode,
                        compact = compact,
                        isTaskinSlot = true,
                        useManuscriptName = useManuscriptNames,
                        subLabel = slotSubLabels?.getOrNull(idx),
                        displayNameOverride = sourceNames?.getOrNull(idx),
                        sourceRows = sourceGlyphRows[idx + 1],
                        isHighlighted = highlightedFigureId == houses[idx].id || slotNum in highlightedHouseNumbers,
                        isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[idx].id) ||
                            (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && slotNum !in highlightedHouseNumbers),
                        isSelected = selectedHouseNumber == slotNum,
                        modifier = Modifier.weight(1f),
                        onClick = { onHouseClick(idx) }
                    )
                }
            }

            HorizontalDivider(color = dividerColor, thickness = 0.8.dp, modifier = Modifier.padding(vertical = if (compact) 2.dp else 3.dp))

            // Rangée 2 : 4 cases (12 → 9)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
            ) {
                for (slotNum in 12 downTo 9) {
                    val idx = slotNum - 1
                    ShieldHouseCell(
                        houseNumber = slotNum,
                        meta = GeomancyEngine.housesMeta[idx],
                        figure = houses[idx],
                        notationMode = notationMode,
                        compact = compact,
                        isTaskinSlot = true,
                        useManuscriptName = useManuscriptNames,
                        subLabel = slotSubLabels?.getOrNull(idx),
                        displayNameOverride = sourceNames?.getOrNull(idx),
                        sourceRows = sourceGlyphRows[idx + 1],
                        isHighlighted = highlightedFigureId == houses[idx].id || slotNum in highlightedHouseNumbers,
                        isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[idx].id) ||
                            (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && slotNum !in highlightedHouseNumbers),
                        isSelected = selectedHouseNumber == slotNum,
                        modifier = Modifier.weight(1f),
                        onClick = { onHouseClick(idx) }
                    )
                }
            }

            HorizontalDivider(color = dividerColor, thickness = 0.8.dp, modifier = Modifier.padding(vertical = if (compact) 2.dp else 3.dp))

            // Rangée 3 : 2 cases (14, 13)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(0.6f))
                ShieldHouseCell(
                    houseNumber = 14,
                    meta = GeomancyEngine.housesMeta[13],
                    figure = houses[13],
                    notationMode = notationMode,
                    compact = compact,
                    wideLabel = true,
                    isTaskinSlot = true,
                    useManuscriptName = useManuscriptNames,
                    subLabel = slotSubLabels?.getOrNull(13),
                    displayNameOverride = sourceNames?.getOrNull(13),
                    sourceRows = sourceGlyphRows[13 + 1],
                    isHighlighted = highlightedFigureId == houses[13].id || 14 in highlightedHouseNumbers,
                    isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[13].id) ||
                        (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && 14 !in highlightedHouseNumbers),
                    isSelected = selectedHouseNumber == 14,
                    modifier = Modifier.weight(3.2f),
                    onClick = { onHouseClick(13) }
                )
                Spacer(modifier = Modifier.weight(0.4f))
                ShieldHouseCell(
                    houseNumber = 13,
                    meta = GeomancyEngine.housesMeta[12],
                    figure = houses[12],
                    notationMode = notationMode,
                    compact = compact,
                    wideLabel = true,
                    isTaskinSlot = true,
                    useManuscriptName = useManuscriptNames,
                    subLabel = slotSubLabels?.getOrNull(12),
                    displayNameOverride = sourceNames?.getOrNull(12),
                    sourceRows = sourceGlyphRows[12 + 1],
                    isHighlighted = highlightedFigureId == houses[12].id || 13 in highlightedHouseNumbers,
                    isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[12].id) ||
                        (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && 13 !in highlightedHouseNumbers),
                    isSelected = selectedHouseNumber == 13,
                    modifier = Modifier.weight(3.2f),
                    onClick = { onHouseClick(12) }
                )
                Spacer(modifier = Modifier.weight(0.6f))
            }

            HorizontalDivider(color = dividerColor, thickness = 0.8.dp, modifier = Modifier.padding(vertical = if (compact) 2.dp else 3.dp))

            // Rangée 4 : 2 cases (15 centrée, 16 à droite) sans étiquette de calcul M15+M1
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(3.1f))
                ShieldHouseCell(
                    houseNumber = 15,
                    meta = GeomancyEngine.housesMeta[14],
                    figure = houses[14],
                    notationMode = notationMode,
                    compact = compact,
                    wideLabel = false,
                    isTaskinSlot = true,
                    useManuscriptName = useManuscriptNames,
                    subLabel = slotSubLabels?.getOrNull(14),
                    displayNameOverride = sourceNames?.getOrNull(14),
                    sourceRows = sourceGlyphRows[14 + 1],
                    isHighlighted = highlightedFigureId == houses[14].id || 15 in highlightedHouseNumbers,
                    isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[14].id) ||
                        (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && 15 !in highlightedHouseNumbers),
                    isSelected = selectedHouseNumber == 15,
                    modifier = Modifier.weight(1.8f),
                    onClick = { onHouseClick(14) }
                )
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "15 · 16",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 7.5.sp else 8.5.sp),
                        color = if (isSandMode) Color(0xFF4C2810).copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
                ShieldHouseCell(
                    houseNumber = 16,
                    meta = GeomancyEngine.housesMeta[15],
                    figure = houses[15],
                    notationMode = notationMode,
                    compact = compact,
                    wideLabel = false,
                    isTaskinSlot = true,
                    useManuscriptName = useManuscriptNames,
                    subLabel = slotSubLabels?.getOrNull(15),
                    displayNameOverride = sourceNames?.getOrNull(15),
                    sourceRows = sourceGlyphRows[15 + 1],
                    isHighlighted = highlightedFigureId == houses[15].id || 16 in highlightedHouseNumbers,
                    isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[15].id) ||
                        (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && 16 !in highlightedHouseNumbers),
                    isSelected = selectedHouseNumber == 16,
                    modifier = Modifier.weight(1.8f),
                    onClick = { onHouseClick(15) }
                )
            }
        } else {
            // Tier 1: M8 down to M1 (RTL)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
            ) {
                for (hNum in 8 downTo 1) {
                    val idx = hNum - 1
                    ShieldHouseCell(
                        houseNumber = hNum,
                        meta = GeomancyEngine.housesMeta[idx],
                        figure = houses[idx],
                        notationMode = notationMode,
                        compact = compact,
                        isTaskinSlot = false,
                        useManuscriptName = useManuscriptNames,
                        subLabel = slotSubLabels?.getOrNull(idx),
                        displayNameOverride = sourceNames?.getOrNull(idx),
                        sourceRows = sourceGlyphRows[idx + 1],
                        isHighlighted = highlightedFigureId == houses[idx].id || hNum in highlightedHouseNumbers,
                        isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[idx].id) ||
                            (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && hNum !in highlightedHouseNumbers),
                        isSelected = selectedHouseNumber == hNum,
                        modifier = Modifier.weight(1f),
                        onClick = { onHouseClick(idx) }
                    )
                }
            }

            // Bracket lines Tier 1 (8) -> Tier 2 (4)
            ShieldBracketConnectors(pairCount = 4, lineColor = lineColor, height = if (compact) 10.dp else 14.dp)

            // Tier 2: M12 down to M9 (RTL)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
            ) {
                for (hNum in 12 downTo 9) {
                    val idx = hNum - 1
                    ShieldHouseCell(
                        houseNumber = hNum,
                        meta = GeomancyEngine.housesMeta[idx],
                        figure = houses[idx],
                        notationMode = notationMode,
                        compact = compact,
                        isTaskinSlot = false,
                        useManuscriptName = useManuscriptNames,
                        subLabel = slotSubLabels?.getOrNull(idx),
                        displayNameOverride = sourceNames?.getOrNull(idx),
                        sourceRows = sourceGlyphRows[idx + 1],
                        isHighlighted = highlightedFigureId == houses[idx].id || hNum in highlightedHouseNumbers,
                        isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[idx].id) ||
                            (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && hNum !in highlightedHouseNumbers),
                        isSelected = selectedHouseNumber == hNum,
                        modifier = Modifier.weight(1f),
                        onClick = { onHouseClick(idx) }
                    )
                }
            }

            // Bracket lines Tier 2 (4) -> Tier 3 (2)
            ShieldBracketConnectors(pairCount = 2, lineColor = lineColor, height = if (compact) 10.dp else 14.dp)

            // Tier 3: M14 (Left Witness) & M13 (Right Witness), centered under M12-M11 and M10-M9
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(0.6f))
                ShieldHouseCell(
                    houseNumber = 14,
                    meta = GeomancyEngine.housesMeta[13],
                    figure = houses[13],
                    notationMode = notationMode,
                    compact = compact,
                    wideLabel = true,
                    isTaskinSlot = false,
                    useManuscriptName = useManuscriptNames,
                    subLabel = slotSubLabels?.getOrNull(13),
                    displayNameOverride = sourceNames?.getOrNull(13),
                    sourceRows = sourceGlyphRows[13 + 1],
                    isHighlighted = highlightedFigureId == houses[13].id || 14 in highlightedHouseNumbers,
                    isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[13].id) ||
                        (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && 14 !in highlightedHouseNumbers),
                    isSelected = selectedHouseNumber == 14,
                    modifier = Modifier.weight(3.2f),
                    onClick = { onHouseClick(13) }
                )
                Spacer(modifier = Modifier.weight(0.4f))
                ShieldHouseCell(
                    houseNumber = 13,
                    meta = GeomancyEngine.housesMeta[12],
                    figure = houses[12],
                    notationMode = notationMode,
                    compact = compact,
                    wideLabel = true,
                    isTaskinSlot = false,
                    useManuscriptName = useManuscriptNames,
                    subLabel = slotSubLabels?.getOrNull(12),
                    displayNameOverride = sourceNames?.getOrNull(12),
                    sourceRows = sourceGlyphRows[12 + 1],
                    isHighlighted = highlightedFigureId == houses[12].id || 13 in highlightedHouseNumbers,
                    isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[12].id) ||
                        (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && 13 !in highlightedHouseNumbers),
                    isSelected = selectedHouseNumber == 13,
                    modifier = Modifier.weight(3.2f),
                    onClick = { onHouseClick(12) }
                )
                Spacer(modifier = Modifier.weight(0.6f))
            }

            // Bracket lines Tier 3 (M14 & M13) -> Tier 4 (M15 centered at 50%)
            ShieldBracketConnectors(pairCount = 1, lineColor = lineColor, height = if (compact) 10.dp else 14.dp)

            // Tier 4: M15 (Judge) centered; M16 (Conclave) on same row aligned right below M1
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(3.1f))
                ShieldHouseCell(
                    houseNumber = 15,
                    meta = GeomancyEngine.housesMeta[14],
                    figure = houses[14],
                    notationMode = notationMode,
                    compact = compact,
                    wideLabel = false,
                    isTaskinSlot = false,
                    useManuscriptName = useManuscriptNames,
                    subLabel = slotSubLabels?.getOrNull(14),
                    displayNameOverride = sourceNames?.getOrNull(14),
                    sourceRows = sourceGlyphRows[14 + 1],
                    isHighlighted = highlightedFigureId == houses[14].id || 15 in highlightedHouseNumbers,
                    isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[14].id) ||
                        (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && 15 !in highlightedHouseNumbers),
                    isSelected = selectedHouseNumber == 15,
                    modifier = Modifier.weight(1.8f),
                    onClick = { onHouseClick(14) }
                )
                Column(
                    modifier = Modifier
                        .weight(1.3f)
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "M15+M1",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 7.5.sp else 8.5.sp),
                        color = if (isSandMode) Color(0xFF4C2810) else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(top = 2.dp),
                        thickness = 1.5.dp,
                        color = lineColor
                    )
                }
                ShieldHouseCell(
                    houseNumber = 16,
                    meta = GeomancyEngine.housesMeta[15],
                    figure = houses[15],
                    notationMode = notationMode,
                    compact = compact,
                    wideLabel = false,
                    isTaskinSlot = false,
                    useManuscriptName = useManuscriptNames,
                    subLabel = slotSubLabels?.getOrNull(15),
                    displayNameOverride = sourceNames?.getOrNull(15),
                    sourceRows = sourceGlyphRows[15 + 1],
                    isHighlighted = highlightedFigureId == houses[15].id || 16 in highlightedHouseNumbers,
                    isDimmed = (highlightedFigureId != null && highlightedFigureId != houses[15].id) ||
                        (highlightedFigureId == null && highlightedHouseNumbers.isNotEmpty() && 16 !in highlightedHouseNumbers),
                    isSelected = selectedHouseNumber == 16,
                    modifier = Modifier.weight(1.8f),
                    onClick = { onHouseClick(15) }
                )
            }
        }

        if (!compact) {
            Spacer(Modifier.height(6.dp))
            SahelianChevronBorder(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (isSandMode) Color(0xFFE5A93C) else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                tintBg = if (isSandMode) Color(0xFF2A1A0E) else MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
private fun ShieldBracketConnectors(
    pairCount: Int,
    lineColor: Color,
    height: Dp
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val colWidth = size.width / pairCount
        val stroke = 2.dp.toPx() * 0.65f
        val midY = size.height * 0.55f
        for (i in 0 until pairCount) {
            val leftCenter = colWidth * i + colWidth * 0.25f
            val rightCenter = colWidth * i + colWidth * 0.75f
            val midX = (leftCenter + rightCenter) / 2f
            drawLine(lineColor, Offset(leftCenter, 0f), Offset(leftCenter, midY), strokeWidth = stroke)
            drawLine(lineColor, Offset(rightCenter, 0f), Offset(rightCenter, midY), strokeWidth = stroke)
            drawLine(lineColor, Offset(leftCenter, midY), Offset(rightCenter, midY), strokeWidth = stroke)
            drawLine(lineColor, Offset(midX, midY), Offset(midX, size.height), strokeWidth = stroke)
        }
    }
}

@Composable
private fun ShieldHouseCell(
    houseNumber: Int,
    meta: HouseMeta,
    figure: GeomanticFigure,
    notationMode: Int,
    compact: Boolean,
    wideLabel: Boolean = false,
    isTaskinSlot: Boolean = false,
    useManuscriptName: Boolean = false,
    subLabel: String? = null,
    displayNameOverride: String? = null,
    sourceRows: List<Int>? = null,
    isHighlighted: Boolean,
    isDimmed: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current
    val isLockedSource = displayNameOverride != null || useManuscriptName
    val resolved = remember(figure, activeModel, alQawlData, bulughData, isLockedSource) {
        if (isLockedSource) null
        else NotationModelResolver.resolveFigure(figure, activeModel, alQawlData, bulughData)
    }

    val isSandMode = notationMode == 2
    val effectiveElement = resolved?.element?.element ?: figure.element
    val elementColor = if (isSandMode) Color(0xFF7E1528) else Color(effectiveElement.colorHex)
    val bgColor = when {
        isSelected -> if (isSandMode) Color(0xFFF7E2BA).copy(alpha = 0.78f) else MaterialTheme.colorScheme.primaryContainer
        isHighlighted -> if (isSandMode) Color(0xFFF2D49C).copy(alpha = 0.62f) else elementColor.copy(alpha = 0.16f)
        else -> if (isSandMode) Color(0xFFEBD0A0).copy(alpha = 0.36f) else elementColor.copy(alpha = 0.08f)
    }
    val border = when {
        isSelected -> BorderStroke(2.dp, if (isSandMode) Color(0xFF7E1528) else MaterialTheme.colorScheme.primary)
        isHighlighted -> BorderStroke(1.8.dp, if (isSandMode) Color(0xFF7E1528).copy(alpha = 0.85f) else elementColor)
        else -> BorderStroke(1.dp, if (isSandMode) Color(0xFF7A491E).copy(alpha = 0.45f) else elementColor.copy(alpha = 0.42f))
    }
    val displayLabel = when {
        displayNameOverride != null -> displayNameOverride
        useManuscriptName && wideLabel -> "${figure.nameAr} • ${figure.nameFr}"
        useManuscriptName -> figure.nameFr
        resolved != null && wideLabel -> "${resolved.primaryName} • ${resolved.secondaryName}"
        resolved != null -> resolved.primaryName
        wideLabel -> "${figure.nameFr} • ${figure.tradName}"
        else -> figure.tradName
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = if (compact) 68.dp else 80.dp)
            .alpha(if (isDimmed) 0.42f else 1f)
            .testTag("shield_house_$houseNumber")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(if (compact) 6.dp else 9.dp),
        color = bgColor,
        border = border
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 2.dp else 3.dp, vertical = if (compact) 3.dp else 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isTaskinSlot) "$houseNumber" else "M$houseNumber",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.sp else 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isSandMode) Color(0xFF5E2212) else elementColor,
                maxLines = 1
            )
            if (wideLabel && !compact && !isTaskinSlot) {
                Text(
                    text = meta.nameAr,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (isSandMode) Color(0xFF422611) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            val glyphInk = if (isSandMode) Color(0xFF30200D) else MaterialTheme.colorScheme.onSurface
            if (sourceRows != null) {
                // Certains tracés imprimés ne correspondent pas à quatre rangées canoniques.
                Canvas(Modifier.width(if (compact) 26.dp else 32.dp)
                    .height(if (compact) 28.dp else 34.dp).padding(vertical = 3.dp)) {
                    sourceRows.forEachIndexed { index, count ->
                        val y = size.height * (index + 0.5f) / sourceRows.size
                        val xs = if (count == 2) listOf(0.32f, 0.68f) else listOf(0.5f)
                        xs.forEach { x ->
                            drawCircle(glyphInk, (size.width * 0.075f).coerceAtMost(2.7.dp.toPx()),
                                Offset(size.width * x, y))
                        }
                    }
                }
            } else {
                GeomanticFigureGlyph(
                    rows = figure.rows,
                    notationMode = notationMode,
                    dotRadiusDp = if (compact) 2.2.dp else 2.7.dp,
                    inkColor = glyphInk,
                    onSandSurface = isSandMode,
                    modifier = Modifier
                        .width(if (compact) 26.dp else 32.dp)
                        .height(if (compact) 28.dp else 34.dp)
                        .padding(vertical = 2.dp)
                )
            }
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 7.5.sp else 8.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isSandMode) Color(0xFF7E1528) else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = displayLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 7.2.sp else 8.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (isSandMode) Color(0xFF22150B) else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun HouseDetailCard(
    houseIndex: Int,
    allHouses: List<GeomanticFigure>,
    notationMode: Int,
    onClose: () -> Unit,
    onFilterPassation: (Int) -> Unit
) {
    val houseMeta = GeomancyEngine.housesMeta[houseIndex]
    val fig = allHouses[houseIndex]
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current
    val resolved = remember(fig, activeModel, alQawlData, bulughData) {
        NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
    }
    val effectiveElem = resolved.element.element
    val matchingHouses = allHouses.indices.filter { allHouses[it].id == fig.id }.map { "M${it + 1}" }
    val elemColor = effectiveElem?.let { Color(it.colorHex) } ?: Color(fig.element.colorHex)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("house_detail_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, elemColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Maison ${houseMeta.number} : ${houseMeta.nameFr}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${houseMeta.nameAr} • ${houseMeta.shortFr} • Modèle : ${activeModel.labelFr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_house_detail")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer le détail")
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = elemColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, elemColor.copy(alpha = 0.4f))
                ) {
                    GeomanticFigureGlyph(
                        rows = fig.rows,
                        notationMode = notationMode,
                        dotRadiusDp = 4.dp,
                        modifier = Modifier
                            .size(64.dp, 68.dp)
                            .padding(8.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${resolved.primaryName} — ${resolved.secondaryName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append("Élément : ${effectiveElem?.let { "${it.labelFr} (${it.labelAr})" } ?: "Non confirmé"}")
                            resolved.directionLabel?.let { append(" • $it") }
                            append(" • Astre : ${fig.planetFr}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Signe : ${fig.zodiacFr} (${fig.zodiacAr}) • Lettres : ${resolved.lettersAr} • Bazdaḥ : ${fig.bazdahValue}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${fig.quality.labelFr} • ${fig.movement.labelFr} • ${fig.dotCount} pts • ${fig.bodyPartFr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = elemColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Passations (${matchingHouses.size}) : ${matchingHouses.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { onFilterPassation(fig.id) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("highlight_passation_btn")
                ) {
                    Text("Surligner")
                }
            }
        }
    }
}

@Composable
fun ManualMothersComposerDialog(
    initialMothers: List<GeomanticFigure>,
    notationMode: Int,
    onDismiss: () -> Unit,
    onRandomize: () -> Unit,
    onConfirm: (m1: GeomanticFigure, m2: GeomanticFigure, m3: GeomanticFigure, m4: GeomanticFigure) -> Unit
) {
    val selected = remember {
        mutableStateListOf(
            initialMothers.getOrElse(0) { GeomancyEngine.allFigures[1] },
            initialMothers.getOrElse(1) { GeomancyEngine.allFigures[15] },
            initialMothers.getOrElse(2) { GeomancyEngine.allFigures[11] },
            initialMothers.getOrElse(3) { GeomancyEngine.allFigures[14] }
        )
    }
    var activeMotherIdx by remember { mutableIntStateOf(0) }
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Composer les 4 Mères (M1–M4)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Sélectionne une Mère (M1 à M4) puis choisis sa figure ou bascule ses 4 rangs (1 ou 2 points).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Mother tabs M1..M4
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (i in 0..3) {
                        val isSel = activeMotherIdx == i
                        val resolvedMother = remember(selected[i], activeModel, alQawlData, bulughData) {
                            NotationModelResolver.resolveFigure(selected[i], activeModel, alQawlData, bulughData)
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { activeMotherIdx = i },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "M${i + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = resolvedMother.primaryName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Direct 4-row bit toggle for active mother
                val activeFig = selected[activeMotherIdx]
                val resolvedActive = remember(activeFig, activeModel, alQawlData, bulughData) {
                    NotationModelResolver.resolveFigure(activeFig, activeModel, alQawlData, bulughData)
                }
                val rowNames = listOf("Feu", "Air", "Eau", "Terre")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GeomanticFigureGlyph(
                        rows = activeFig.rows,
                        notationMode = notationMode,
                        dotRadiusDp = 4.dp,
                        modifier = Modifier.size(48.dp, 60.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${resolvedActive.primaryName} (${resolvedActive.secondaryName})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            activeFig.rows.forEachIndexed { rIdx, isZouj ->
                                OutlinedButton(
                                    onClick = {
                                        val nextRows = activeFig.rows.toMutableList()
                                        nextRows[rIdx] = !isZouj
                                        selected[activeMotherIdx] = GeomancyEngine.findFigureByRows(nextRows)
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(
                                        text = "${rowNames[rIdx]}\n${if (isZouj) "2" else "1"}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick pick from 16 figures
                Text("Ou choisir parmi les 16 figures :", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GeomancyEngine.allFigures) { fig ->
                        val isMatch = fig.id == activeFig.id
                        val resolvedTile = remember(fig, activeModel, alQawlData, bulughData) {
                            NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
                        }
                        Surface(
                            modifier = Modifier
                                .width(64.dp)
                                .defaultMinSize(minHeight = 64.dp)
                                .clickable { selected[activeMotherIdx] = fig },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isMatch) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (isMatch) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Column(
                                modifier = Modifier.padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                GeomanticFigureGlyph(
                                    rows = fig.rows,
                                    notationMode = notationMode,
                                    dotRadiusDp = 2.4.dp,
                                    modifier = Modifier.size(36.dp, 32.dp)
                                )
                                Text(
                                    text = resolvedTile.primaryName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected[0], selected[1], selected[2], selected[3]) },
                modifier = Modifier.testTag("confirm_custom_mothers")
            ) {
                Text("Générer le Takht")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        onRandomize()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("randomize_mothers_btn")
                ) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Aléatoire")
                }
                TextButton(onClick = onDismiss) {
                    Text("Annuler")
                }
            }
        }
    )
}


/** Un Taskīn conserve ses figures et leur ordre en disposition universelle 8 / 4 / 2 / 2 (droite → gauche). */
@Composable
fun TaskinSequenceBoard(
    figures: List<GeomanticFigure>,
    notationMode: Int,
    labels: List<String>? = null,
    onFigureClick: (Int) -> Unit = {}
) {
    GeomanticShieldBoard(
        houses = figures,
        notationMode = notationMode,
        isTaskinLayout = true,
        useManuscriptNames = false,
        slotSubLabels = labels,
        onHouseClick = onFigureClick
    )
}

/** Planche de référence des 16 figures canoniques (grille 2 colonnes, sans arbre de dérivation). */
@Composable
fun CanonicalFiguresReferenceGrid(
    figures: List<GeomanticFigure>,
    notationMode: Int,
    modifier: Modifier = Modifier,
    onFigureClick: (GeomanticFigure) -> Unit
) {
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        figures.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { fig ->
                    val resolved = remember(fig, activeModel, alQawlData, bulughData) {
                        NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
                    }
                    val primaryName = resolved.primaryName
                    val aliasText = if (activeModel == com.aesoltec.khatamraml.geomancy.NotationModel.SAHEL) {
                        fig.aliases.filter { it.isNotBlank() && !it.equals(primaryName, ignoreCase = true) }
                            .joinToString(" · ")
                    } else {
                        resolved.lettersAr
                    }
                    val elemLabel = resolved.element.element?.let { elem ->
                        resolved.directionLabel?.substringBefore(" ")?.let { dir -> "${elem.labelFr} · $dir" }
                            ?: elem.labelFr
                    } ?: "Non confirmé"
                    val elemColor = resolved.element.element?.let { Color(it.colorHex) }
                        ?: MaterialTheme.colorScheme.outline
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 76.dp)
                            .testTag("figure_plate_${fig.id}")
                            .clickable { onFigureClick(fig) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, elemColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            ) {
                                GeomanticFigureGlyph(
                                    rows = fig.rows,
                                    notationMode = notationMode,
                                    dotRadiusDp = 2.6.dp,
                                    inkColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(44.dp)
                                        .padding(4.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "ID ${fig.id}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = fig.binaryCode,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = primaryName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (aliasText.isNotEmpty()) {
                                    Text(
                                        text = aliasText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${resolved.secondaryName} · $elemLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = elemColor,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
