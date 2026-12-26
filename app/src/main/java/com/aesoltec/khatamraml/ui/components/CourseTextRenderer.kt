package com.aesoltec.khatamraml.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticElement
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.LocalAlQawlBookData
import com.aesoltec.khatamraml.geomancy.LocalBulughBookData
import com.aesoltec.khatamraml.geomancy.LocalNotationModel
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.geomancy.NotationModelResolver
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames

private val FIG_TOKEN_REGEX = Regex("""\[fig:(\d+)\]|\[\s*([12])\s*,\s*([12])\s*,\s*([12])\s*,\s*([12])\s*\]""")
private val INLINE_MD_REGEX = Regex("""(\*\*[^*\n]+?\*\*|\*[^*\n]+?\*)""")
private val NUMBERED_ITEM_REGEX = Regex("""^(\d{1,2}[.)])\s+(.*)$""")
private val SHIELD_BLOCK_REGEX = Regex("""^\[(taskin|takht):([^\]|]+)\|([^\]]+)\]$""", RegexOption.IGNORE_CASE)
private val NATURES_BLOCK_REGEX = Regex("""^\[natures(?::([^\]]+))?\]$""", RegexOption.IGNORE_CASE)
private val TEMOINS_BLOCK_REGEX = Regex("""^\[temoins(?::([^\]]+))?\]$""", RegexOption.IGNORE_CASE)

private sealed interface RichBlock {
    data class Heading(val text: String, val level: Int) : RichBlock
    data class FigureCard(val figure: GeomanticFigure, val content: String) : RichBlock
    data class ShieldBoardBlock(
        val title: String,
        val isTaskin: Boolean,
        val figures: List<GeomanticFigure>,
        val subLabels: List<String>?
    ) : RichBlock
    data class NaturesBlock(
        val title: String,
        val groups: List<Pair<GeomanticElement, List<GeomanticFigure>>>
    ) : RichBlock
    data class WitnessesBlock(
        val title: String,
        val customNote: String?
    ) : RichBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : RichBlock
    data class PipeGrid(val rows: List<List<String>>) : RichBlock
    data class BulletLine(val marker: String, val text: String, val indentLevel: Int = 0) : RichBlock
    data class Paragraph(val text: String) : RichBlock
}

private fun resolveFigureToken(match: MatchResult): GeomanticFigure? {
    val idStr = match.groupValues[1]
    if (idStr.isNotEmpty()) {
        val id = idStr.toIntOrNull() ?: return null
        return if (id in 1..16) GeomancyEngine.figureById(id) else null
    }
    val r0 = match.groupValues[2] == "2"
    val r1 = match.groupValues[3] == "2"
    val r2 = match.groupValues[4] == "2"
    val r3 = match.groupValues[5] == "2"
    return GeomancyEngine.findFigureByRows(listOf(r0, r1, r2, r3))
}

private fun parseFigureRef(token: String): GeomanticFigure? {
    val trimmed = token.trim()
    val id = trimmed.toIntOrNull()
    if (id != null && id in 1..16) return GeomancyEngine.figureById(id)
    val vecMatch = Regex("""^\[\s*([12])\s*[-,]\s*([12])\s*[-,]\s*([12])\s*[-,]\s*([12])\s*\]$""").matchEntire(trimmed)
    if (vecMatch != null) {
        return GeomancyEngine.findFigureByRows(
            listOf(
                vecMatch.groupValues[1] == "2",
                vecMatch.groupValues[2] == "2",
                vecMatch.groupValues[3] == "2",
                vecMatch.groupValues[4] == "2"
            )
        )
    }
    return null
}

private fun parseShieldBlockLine(line: String): RichBlock.ShieldBoardBlock? {
    val m = SHIELD_BLOCK_REGEX.matchEntire(line.trim()) ?: return null
    val isTaskin = m.groupValues[1].equals("taskin", ignoreCase = true)
    val title = m.groupValues[2].trim()
    val rawSlots = m.groupValues[3].split(";").let { semi ->
        if (semi.size == 16) semi else m.groupValues[3].split(",")
    }
    if (rawSlots.size != 16) return null
    val figs = mutableListOf<GeomanticFigure>()
    val labels = mutableListOf<String>()
    var hasAnyLabel = false
    for (slot in rawSlots) {
        val parts = slot.split("=", limit = 2)
        val fig = parseFigureRef(parts[0]) ?: return null
        figs.add(fig)
        val lbl = parts.getOrNull(1)?.trim().orEmpty()
        if (lbl.isNotEmpty()) hasAnyLabel = true
        labels.add(lbl)
    }
    return RichBlock.ShieldBoardBlock(
        title = title,
        isTaskin = isTaskin,
        figures = figs,
        subLabels = if (hasAnyLabel) labels else null
    )
}

private fun parseNaturesBlockLine(line: String): RichBlock.NaturesBlock? {
    val m = NATURES_BLOCK_REGEX.matchEntire(line.trim()) ?: return null
    val payload = m.groupValues[1].trim()
    val defaultGroups = listOf(
        GeomanticElement.FEU to listOf(2, 16, 9, 1).map { GeomancyEngine.figureById(it) },
        GeomanticElement.AIR to listOf(7, 3, 11, 6).map { GeomancyEngine.figureById(it) },
        GeomanticElement.EAU to listOf(4, 5, 13, 10).map { GeomancyEngine.figureById(it) },
        GeomanticElement.TERRE to listOf(12, 14, 8, 15).map { GeomancyEngine.figureById(it) }
    )
    if (payload.isEmpty()) {
        return RichBlock.NaturesBlock("Les Quatre Natures — الطبائع الأربع", defaultGroups)
    }
    val segments = payload.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    var title = "Les Quatre Natures — الطبائع الأربع"
    val parsedGroups = mutableListOf<Pair<GeomanticElement, List<GeomanticFigure>>>()
    segments.forEach { seg ->
        if (!seg.contains("=")) {
            title = seg
        } else {
            val (keyRaw, idsRaw) = seg.split("=", limit = 2)
            val elem = when (keyRaw.trim().lowercase()) {
                "feu", "nar", "nār" -> GeomanticElement.FEU
                "air", "hawa", "hawā" -> GeomanticElement.AIR
                "eau", "ma", "mā" -> GeomanticElement.EAU
                "terre", "turab", "turāb" -> GeomanticElement.TERRE
                else -> null
            }
            val figs = idsRaw.split(",").mapNotNull { parseFigureRef(it) }
            if (elem != null && figs.isNotEmpty()) {
                parsedGroups.add(elem to figs)
            }
        }
    }
    return RichBlock.NaturesBlock(
        title = title,
        groups = if (parsedGroups.isNotEmpty()) parsedGroups else defaultGroups
    )
}

private fun parseWitnessesBlockLine(line: String): RichBlock.WitnessesBlock? {
    val m = TEMOINS_BLOCK_REGEX.matchEntire(line.trim()) ?: return null
    val payload = m.groupValues[1].trim()
    val parts = payload.split("|", limit = 2)
    val title = parts.getOrNull(0)?.trim()?.takeIf { it.isNotEmpty() }
        ?: "Les Témoins (Al-Shawāhid) & Le Juge (M15)"
    val note = parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    return RichBlock.WitnessesBlock(title = title, customNote = note)
}

private fun isTableLine(line: String): Boolean {
    val t = line.trim()
    return t.startsWith("|") && t.endsWith("|") && t.count { it == '|' } >= 2
}

private fun isTableSeparatorLine(line: String): Boolean {
    val t = line.trim().removePrefix("|").removeSuffix("|")
    if (t.isBlank()) return false
    return t.split("|").all { cell ->
        val c = cell.trim()
        c.isNotEmpty() && c.all { it == '-' || it == ':' || it == ' ' }
    }
}

private fun splitTableCells(line: String): List<String> {
    return line.trim()
        .removePrefix("|")
        .removeSuffix("|")
        .split("|")
        .map { it.trim() }
}

private fun cleanHeadingText(line: String): String {
    var s = line.trim()
    if (s.startsWith("###")) s = s.removePrefix("###").trim()
    else if (s.startsWith("##")) s = s.removePrefix("##").trim()
    else if (s.startsWith("#")) s = s.removePrefix("#").trim()
    if (s.startsWith("═══") && s.endsWith("═══") && s.length > 6) {
        s = s.removePrefix("═══").removeSuffix("═══").trim()
    }
    if (s.startsWith("• ") && (s.contains("CHAPITRE", true) || s.contains("BĀB", true) || s.contains("FĀ’IDA", true))) {
        s = s.removePrefix("• ").trim()
    }
    return s
}

private fun isHeadingLine(line: String): Pair<Boolean, Int> {
    val t = line.trim()
    return when {
        t.startsWith("### ") -> true to 3
        t.startsWith("## ") -> true to 2
        t.startsWith("# ") -> true to 1
        t.startsWith("═══") && t.endsWith("═══") -> true to 2
        t.matches(Regex("""^(?:•\s*)?(?:CHAPITRE|AL-BĀB|BĀB|SECTION|FAṢL|UTILITÉ|FĀ’IDA)\b.*""", RegexOption.IGNORE_CASE)) && t.length <= 160 -> true to 2
        t.matches(Regex("""^(?:PRATIQUES|LE ZIKR|NOTES FINALES|CONCLUSION)\s*:.*""", RegexOption.IGNORE_CASE)) -> true to 3
        else -> false to 0
    }
}

private fun parseCourseBlocks(bodyText: String): List<RichBlock> {
    val blocks = mutableListOf<RichBlock>()
    val rawParagraphs = bodyText.split(Regex("""\n\s*\n""")).filter { it.isNotBlank() }

    for (rawPara in rawParagraphs) {
        val rawLines = rawPara.lines().filter { it.isNotBlank() }
        val lines = rawLines.map { it.trim() }
        if (lines.isEmpty()) continue

        val firstLine = lines.first()
        val firstLineFigs = FIG_TOKEN_REGEX.findAll(firstLine).mapNotNull { resolveFigureToken(it) }.toList()
        val isNumberedFigureHeading = firstLine.matches(Regex("""^\d{1,2}\.\s+.*""")) &&
            firstLine.length <= 130 &&
            !firstLine.contains("→") &&
            !firstLine.contains("Bloc", ignoreCase = true)
        val isSingleFigureSectionHeader = firstLineFigs.size == 1 && (
            isNumberedFigureHeading ||
                firstLine.startsWith("Figure", ignoreCase = true) ||
                firstLine.contains("CHAPITRE", ignoreCase = true) ||
                firstLine.contains("Discours sur", ignoreCase = true) ||
                (firstLine.startsWith("═══") && firstLine.endsWith("═══")) ||
                (firstLine.startsWith("#") && lines.size > 1)
            )

        if (isSingleFigureSectionHeader) {
            val fig = firstLineFigs.first()
            val trimmed = rawPara.trim()
            val firstMatch = FIG_TOKEN_REGEX.find(trimmed)
            val cleaned = if (firstMatch != null) {
                trimmed.removeRange(firstMatch.range)
                    .replace(Regex(""" {2,}"""), " ")
                    .replace("()", "")
                    .replace("( )", "")
                    .trim()
            } else {
                trimmed
            }
            blocks.add(RichBlock.FigureCard(figure = fig, content = cleaned))
            continue
        }

        // Parse line by line to separate headings, tables, bullets, and plain prose cleanly
        var i = 0
        val proseBuffer = mutableListOf<String>()

        fun flushProse() {
            if (proseBuffer.isNotEmpty()) {
                blocks.add(RichBlock.Paragraph(proseBuffer.joinToString(" ")))
                proseBuffer.clear()
            }
        }

        while (i < lines.size) {
            val rawLine = rawLines[i]
            val line = lines[i]
            val indentLevel = if (rawLine.startsWith("  ") || rawLine.startsWith("\t")) 1 else 0

            // Embedded 8/4/2/2 Geomantic Theme / Taskin block
            val shieldBlock = parseShieldBlockLine(line)
            if (shieldBlock != null) {
                flushProse()
                blocks.add(shieldBlock)
                i++
                continue
            }

            // Embedded Four Natures block
            val naturesBlock = parseNaturesBlockLine(line)
            if (naturesBlock != null) {
                flushProse()
                blocks.add(naturesBlock)
                i++
                continue
            }

            // Embedded Witnesses / Shawahid block
            val witnessesBlock = parseWitnessesBlockLine(line)
            if (witnessesBlock != null) {
                flushProse()
                blocks.add(witnessesBlock)
                i++
                continue
            }

            // Table block
            if (isTableLine(line)) {
                flushProse()
                val tableLines = mutableListOf<String>()
                while (i < lines.size && isTableLine(lines[i])) {
                    tableLines.add(lines[i])
                    i++
                }
                val parsedRows = tableLines.filterNot { isTableSeparatorLine(it) }.map { splitTableCells(it) }
                if (parsedRows.isNotEmpty()) {
                    val headers = parsedRows.first()
                    val dataRows = parsedRows.drop(1)
                    blocks.add(RichBlock.Table(headers = headers, rows = dataRows))
                }
                continue
            }

            // Heading line
            val (isHeading, level) = isHeadingLine(line)
            if (isHeading) {
                flushProse()
                blocks.add(RichBlock.Heading(cleanHeadingText(line), level))
                i++
                continue
            }

            // Pipe-delimited grid/Takht lines (e.g. "- M1 : ... | M2 : ... | M3 : ... | M4 : ...")
            if (!line.startsWith("|") && (line.startsWith("- ") || line.startsWith("• ")) && line.count { it == '|' } >= 2) {
                flushProse()
                val gridRows = mutableListOf<List<String>>()
                while (i < lines.size) {
                    val gl = lines[i]
                    if (!gl.startsWith("|") && (gl.startsWith("- ") || gl.startsWith("• ")) && gl.count { it == '|' } >= 2) {
                        val cleanedRow = gl.drop(2).trim().split("|").map { it.trim() }.filter { it.isNotEmpty() }
                        if (cleanedRow.isNotEmpty()) gridRows.add(cleanedRow)
                        i++
                    } else {
                        break
                    }
                }
                if (gridRows.isNotEmpty()) {
                    blocks.add(RichBlock.PipeGrid(gridRows))
                }
                continue
            }

            // Bullet line (- , • , * )
            if (line.startsWith("- ") || line.startsWith("• ") || line.startsWith("* ")) {
                flushProse()
                val content = line.drop(2).trim()
                blocks.add(RichBlock.BulletLine(marker = "•", text = content, indentLevel = indentLevel))
                i++
                continue
            }

            // Numbered list line (when part of a sequence or explicitly numbered line)
            val numMatch = NUMBERED_ITEM_REGEX.matchEntire(line)
            if (numMatch != null && (lines.size > 1 || line.length > 20)) {
                flushProse()
                blocks.add(
                    RichBlock.BulletLine(
                        marker = numMatch.groupValues[1],
                        text = numMatch.groupValues[2].trim(),
                        indentLevel = indentLevel
                    )
                )
                i++
                continue
            }

            proseBuffer.add(line)
            i++
        }
        flushProse()
    }

    return blocks
}

private data class ParsedInlineText(
    val annotated: AnnotatedString,
    val inlineContent: Map<String, InlineTextContent>,
    val hasFigures: Boolean
)

@Composable
private fun rememberParsedInlineText(
    rawText: String,
    notationMode: Int,
    baseColor: Color,
    boldColor: Color = baseColor
): ParsedInlineText {
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current
    return remember(rawText, notationMode, activeModel, alQawlData, bulughData, baseColor, boldColor) {
        val localizedText = WestAfricanFigureNames.localizeCourseText(rawText, activeModel)
        val figuresMap = linkedMapOf<String, GeomanticFigure>()
        val annotated = buildAnnotatedString {
            var cursor = 0
            val figMatches = FIG_TOKEN_REGEX.findAll(localizedText).toList()

            fun appendStyledSegment(segment: String) {
                var mdCursor = 0
                for (md in INLINE_MD_REGEX.findAll(segment)) {
                    if (md.range.first > mdCursor) {
                        append(segment.substring(mdCursor, md.range.first))
                    }
                    val token = md.value
                    if (token.startsWith("**") && token.endsWith("**") && token.length > 4) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                            append(token.substring(2, token.length - 2))
                        }
                    } else if (token.startsWith("*") && token.endsWith("*") && token.length > 2) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(token.substring(1, token.length - 1))
                        }
                    } else {
                        append(token)
                    }
                    mdCursor = md.range.last + 1
                }
                if (mdCursor < segment.length) {
                    append(segment.substring(mdCursor))
                }
            }

            figMatches.forEachIndexed { idx, match ->
                if (match.range.first > cursor) {
                    appendStyledSegment(localizedText.substring(cursor, match.range.first))
                }
                val fig = resolveFigureToken(match)
                if (fig != null) {
                    val inlineId = "inline_fig_${idx}_${fig.id}"
                    figuresMap[inlineId] = fig
                    val resolved = NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
                    append(" ")
                    appendInlineContent(inlineId, "[${resolved.primaryName}]")
                } else {
                    append(match.value)
                }
                cursor = match.range.last + 1
            }

            if (cursor < localizedText.length) {
                appendStyledSegment(localizedText.substring(cursor))
            }
        }

        val inlineContent = figuresMap.mapValues { (_, fig) ->
            val resolved = NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
            val effectiveElem = resolved.element.element ?: fig.element
            val elementColor = Color(effectiveElem.colorHex)
            InlineTextContent(
                placeholder = Placeholder(
                    width = 20.sp,
                    height = 25.sp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                )
            ) {
                val isSand = notationMode == 2
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isSand) Color(0xFFE7CA95) else elementColor.copy(alpha = 0.10f),
                    border = BorderStroke(
                        0.8.dp,
                        if (isSand) Color(0xFFC7882E).copy(alpha = 0.65f) else elementColor.copy(alpha = 0.40f)
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    GeomanticFigureGlyph(
                        rows = fig.rows,
                        notationMode = notationMode,
                        dotRadiusDp = 1.6.dp,
                        onSandSurface = isSand,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                    )
                }
            }
        }

        ParsedInlineText(
            annotated = annotated,
            inlineContent = inlineContent,
            hasFigures = figuresMap.isNotEmpty()
        )
    }
}

@Composable
private fun InlineRichText(
    text: String,
    notationMode: Int,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.onSurface,
    boldColor: Color = color,
    modifier: Modifier = Modifier
) {
    val parsed = rememberParsedInlineText(
        rawText = text,
        notationMode = notationMode,
        baseColor = color,
        boldColor = boldColor
    )
    val effectiveStyle = if (parsed.hasFigures) {
        style.copy(lineHeight = maxOf(style.lineHeight.value, 31f).sp)
    } else {
        style
    }
    Text(
        text = parsed.annotated,
        inlineContent = parsed.inlineContent,
        style = effectiveStyle,
        color = color,
        modifier = modifier
    )
}

@Composable
fun CourseRichBodyText(
    bodyText: String,
    notationMode: Int,
    figureResolver: (Int) -> GeomanticFigure = { GeomancyEngine.figureById(it) }
) {
    val blocks = remember(bodyText) { parseCourseBlocks(bodyText) }
    var inspectedFigure by remember(bodyText) { mutableStateOf<GeomanticFigure?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is RichBlock.Heading -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(20.dp)
                                    .background(
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(2.dp)
                                    )
                            )
                            InlineRichText(
                                text = block.text,
                                notationMode = notationMode,
                                style = if (block.level <= 2) {
                                    MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 22.sp
                                    )
                                } else {
                                    MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 21.sp
                                    )
                                },
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is RichBlock.FigureCard -> {
                    RichFigureSectionCard(
                        figure = block.figure,
                        content = block.content,
                        notationMode = notationMode
                    )
                }

                is RichBlock.ShieldBoardBlock -> {
                    val resolvedBlock = remember(block, figureResolver) {
                        block.copy(figures = block.figures.map { figureResolver(it.id) })
                    }
                    RichShieldBoardBlockCard(
                        block = resolvedBlock,
                        notationMode = notationMode,
                        onInspectFigure = { inspectedFigure = it }
                    )
                }

                is RichBlock.NaturesBlock -> {
                    val resolvedGroups = remember(block, figureResolver) {
                        block.groups.map { (elem, figs) -> elem to figs.map { figureResolver(it.id) } }
                    }
                    RichNaturesPlateCard(
                        title = block.title,
                        groups = resolvedGroups,
                        notationMode = notationMode,
                        onInspectFigure = { inspectedFigure = it }
                    )
                }

                is RichBlock.WitnessesBlock -> {
                    RichWitnessesSchemaCard(
                        title = block.title,
                        customNote = block.customNote
                    )
                }

                is RichBlock.Table -> {
                    RichCourseTable(
                        headers = block.headers,
                        rows = block.rows,
                        notationMode = notationMode
                    )
                }

                is RichBlock.PipeGrid -> {
                    RichPipeGrid(
                        rows = block.rows,
                        notationMode = notationMode
                    )
                }

                is RichBlock.BulletLine -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (4 + block.indentLevel * 16).dp, end = 2.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (block.indentLevel > 0 && block.marker == "•") "◦" else block.marker,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 24.sp
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.widthIn(min = 14.dp)
                        )
                        InlineRichText(
                            text = block.text,
                            notationMode = notationMode,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            boldColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is RichBlock.Paragraph -> {
                    InlineRichText(
                        text = block.text,
                        notationMode = notationMode,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        boldColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    inspectedFigure?.let { fig ->
        FigurePlateDetailDialog(
            figure = fig,
            notationMode = notationMode,
            onDismiss = { inspectedFigure = null }
        )
    }
}

@Composable
private fun RichShieldBoardBlockCard(
    block: RichBlock.ShieldBoardBlock,
    notationMode: Int,
    onInspectFigure: (GeomanticFigure) -> Unit
) {
    val activeModel = LocalNotationModel.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = WestAfricanFigureNames.localizeCourseText(block.title, activeModel),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = if (block.isTaskin) "Taskīn 8/4/2/2" else "Takht 8/4/2/2",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            GeomanticShieldBoard(
                houses = block.figures,
                notationMode = notationMode,
                compact = true,
                isTaskinLayout = block.isTaskin,
                useManuscriptNames = false,
                slotSubLabels = block.subLabels,
                onHouseClick = { idx -> onInspectFigure(block.figures[idx]) }
            )
            Text(
                text = "Lecture de droite à gauche (1 → 16) • Appuie sur une figure pour voir sa fiche.",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun RichNaturesPlateCard(
    title: String,
    groups: List<Pair<GeomanticElement, List<GeomanticFigure>>>,
    notationMode: Int,
    onInspectFigure: (GeomanticFigure) -> Unit
) {
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            groups.forEach { (element, figs) ->
                val elemColor = Color(element.colorHex)
                val humorFr = if (activeModel == NotationModel.SAHEL) {
                    when (element) {
                        GeomanticElement.FEU -> "Bile jaune • Foyers / Cuisines"
                        GeomanticElement.AIR -> "Sang • Hauteur / Vent"
                        GeomanticElement.EAU -> "Flegme • Puits / Sources"
                        GeomanticElement.TERRE -> "Bile noire • Sol / Enfouissement"
                    }
                } else {
                    when (element) {
                        GeomanticElement.FEU -> "Bile jaune (الصفراء) • Foyers / Cuisines"
                        GeomanticElement.AIR -> "Sang (الدم) • Hauteur / Vent"
                        GeomanticElement.EAU -> "Flegme (البلغم) • Puits / Sources"
                        GeomanticElement.TERRE -> "Bile noire (السوداء) • Sol / Enfouissement"
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = elemColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, elemColor.copy(alpha = 0.40f))
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${element.labelFr} (${element.labelAr})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = elemColor
                            )
                            Text(
                                text = humorFr,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // RTL display (4th figure on left, 1st figure on right, matching Arabic manuscript)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            figs.reversed().forEach { fig ->
                                val isSand = notationMode == 2
                                val resolved = remember(fig, activeModel, alQawlData, bulughData) {
                                    NotationModelResolver.resolveFigure(fig, activeModel, alQawlData, bulughData)
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 62.dp)
                                        .clickable { onInspectFigure(fig) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSand) Color(0xFFE7CA95) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.8.dp, elemColor.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        GeomanticFigureGlyph(
                                            rows = fig.rows,
                                            notationMode = notationMode,
                                            dotRadiusDp = 2.1.dp,
                                            onSandSurface = isSand,
                                            modifier = Modifier
                                                .width(24.dp)
                                                .height(26.dp)
                                        )
                                        Text(
                                            text = resolved.primaryName,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSand) Color(0xFF22150B) else elemColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                        val subCaption = if (activeModel == NotationModel.SAHEL) {
                                            "ID ${fig.id} · ${fig.binaryCode}"
                                        } else {
                                            resolved.directionLabel?.substringBefore(" ")?.let { dir ->
                                                "${resolved.secondaryName} · $dir"
                                            } ?: resolved.secondaryName
                                        }
                                        Text(
                                            text = subCaption,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                                            color = if (isSand) Color(0xFF4C3016) else MaterialTheme.colorScheme.onSurfaceVariant,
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
        }
    }
}

@Composable
fun RichWitnessesSchemaCard(
    title: String,
    customNote: String? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            // Tiered Triangle: M14 (Left Witness) & M13 (Right Witness) -> M15 (Judge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(GeomanticElement.AIR.colorHex).copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Color(GeomanticElement.AIR.colorHex).copy(alpha = 0.40f))
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("M14 • الشاهد الأيسر", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(GeomanticElement.AIR.colorHex))
                        Text("Témoin Gauche (Futur)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), textAlign = TextAlign.Center)
                        Text("M11 + M12", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(GeomanticElement.FEU.colorHex).copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Color(GeomanticElement.FEU.colorHex).copy(alpha = 0.40f))
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("M13 • الشاهد الأيمن", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(GeomanticElement.FEU.colorHex))
                        Text("Témoin Droit (Passé)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), textAlign = TextAlign.Center)
                        Text("M9 + M10", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "↓  M15 • القاضي / الحاكم (Le Juge = M13 + M14)  ↓",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Arbitre suprême qui tranche toute divergence entre les deux Témoins",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = customNote ?: "Chaîne des Témoins par la 3e maison : M1 → M3 → M5 → M7",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "• Accord Témoins + Juge + M11 (Bonheur) = réalisation certaine, si Dieu le veut.\n• Contradiction du Juge (M15) = issue incertaine, partielle ou différée.",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RichCourseTable(
    headers: List<String>,
    rows: List<List<String>>,
    notationMode: Int
) {
    val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
    val useHorizontalScroll = colCount > 3

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        val tableContent: @Composable () -> Unit = {
            Column(modifier = if (useHorizontalScroll) Modifier.width(IntrinsicSize.Max) else Modifier.fillMaxWidth()) {
                // Header row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (c in 0 until colCount) {
                        val cellText = headers.getOrElse(c) { "" }
                        val cellModifier = if (useHorizontalScroll) {
                            Modifier.widthIn(min = 96.dp, max = 180.dp)
                        } else {
                            Modifier.weight(1f)
                        }
                        InlineRichText(
                            text = cellText,
                            notationMode = notationMode,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 19.sp
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = cellModifier
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                rows.forEachIndexed { rIdx, rowCells ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (rIdx % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                else Color.Transparent
                            )
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in 0 until colCount) {
                            val cellText = rowCells.getOrElse(c) { "" }
                            val cellModifier = if (useHorizontalScroll) {
                                Modifier.widthIn(min = 96.dp, max = 180.dp)
                            } else {
                                Modifier.weight(1f)
                            }
                            InlineRichText(
                                text = cellText,
                                notationMode = notationMode,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = cellModifier
                            )
                        }
                    }
                    if (rIdx < rows.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }

        if (useHorizontalScroll) {
            Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                tableContent()
            }
        } else {
            tableContent()
        }
    }
}

@Composable
private fun RichPipeGrid(
    rows: List<List<String>>,
    notationMode: Int
) {
    val maxCols = rows.maxOfOrNull { it.size } ?: 1
    val useScroll = maxCols > 4

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        val gridContent: @Composable () -> Unit = {
            Column(
                modifier = (if (useScroll) Modifier.width(IntrinsicSize.Max) else Modifier.fillMaxWidth())
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                rows.forEach { cells ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        cells.forEach { cell ->
                            Surface(
                                modifier = if (useScroll) Modifier.widthIn(min = 104.dp, max = 165.dp) else Modifier.weight(1f),
                                shape = RoundedCornerShape(7.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)) {
                                    InlineRichText(
                                        text = cell,
                                        notationMode = notationMode,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (useScroll) {
            Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                gridContent()
            }
        } else {
            gridContent()
        }
    }
}

@Composable
private fun RichFigureSectionCard(
    figure: GeomanticFigure,
    content: String,
    notationMode: Int
) {
    val activeModel = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current
    val resolved = remember(figure, activeModel, alQawlData, bulughData) {
        NotationModelResolver.resolveFigure(figure, activeModel, alQawlData, bulughData)
    }
    val effectiveElem = resolved.element.element
    val elementColor = effectiveElem?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.outline
    val elemBadgeText = effectiveElem?.let { elem ->
        resolved.directionLabel?.substringBefore(" ")?.let { dir -> "${elem.labelFr} · $dir" }
            ?: elem.labelFr
    } ?: "Non confirmé"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = elementColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, elementColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val isSand = notationMode == 2
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSand) Color(0xFFE7CA95) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, elementColor.copy(alpha = 0.45f)),
                    modifier = Modifier.padding(2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GeomanticFigureGlyph(
                            rows = figure.rows,
                            notationMode = notationMode,
                            dotRadiusDp = 2.4.dp,
                            onSandSurface = isSand,
                            modifier = Modifier
                                .width(24.dp)
                                .height(32.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = resolved.primaryName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = elementColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = elementColor.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = elemBadgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = elementColor,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                maxLines = 1
                            )
                        }
                    }
                    val cardSubtitle = if (activeModel == NotationModel.SAHEL) {
                        val aliases = figure.aliases.filter { it.isNotBlank() && !it.equals(resolved.primaryName, ignoreCase = true) }
                        val aliasPart = if (aliases.isNotEmpty()) aliases.joinToString(" · ") + " • " else ""
                        "${aliasPart}ID ${figure.id} • ${figure.binaryCode} • ${figure.dotCount} pts"
                    } else {
                        "${resolved.secondaryName} • Lettres : ${resolved.lettersAr}"
                    }
                    Text(
                        text = cardSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (content.isNotBlank()) {
                val subBlocks = remember(content) {
                    content.lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    subBlocks.forEach { line ->
                        if (line.startsWith("- ") || line.startsWith("• ") || line.startsWith("* ")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = elementColor
                                )
                                InlineRichText(
                                    text = line.drop(2).trim(),
                                    notationMode = notationMode,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            InlineRichText(
                                text = cleanHeadingText(line),
                                notationMode = notationMode,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
