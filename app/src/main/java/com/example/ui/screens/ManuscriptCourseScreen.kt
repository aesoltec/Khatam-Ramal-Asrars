package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ManuscriptCatalog
import com.example.data.ManuscriptId
import com.example.data.PageVisual
import com.example.geomancy.GeomancyEngine
import com.example.ui.AiViewModel
import com.example.geomancy.GeomanticFigure
import com.example.ui.components.GeomanticFigureGlyph
import com.example.ui.components.GeomanticShieldBoard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManuscriptCourseScreen(viewModel: AiViewModel) {
    val notationMode by viewModel.notationMode.collectAsStateWithLifecycle()

    var selectedManuscript by remember { mutableStateOf(ManuscriptId.BULUGH) }
    val pageByManuscript = remember {
        mutableStateMapOf(
            ManuscriptId.MADAAN to 1,
            ManuscriptId.FALK to 1,
            ManuscriptId.BULUGH to 1,
            ManuscriptId.KITAB_196 to 1,
            ManuscriptId.KHATAM to 1
        )
    }
    val completedPagesByManuscript = remember {
        mutableStateMapOf<ManuscriptId, Set<Int>>()
    }

    var showTocSheet by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val currentPageNum = (pageByManuscript[selectedManuscript] ?: 1).coerceIn(1, selectedManuscript.totalPages)
    val pageContent = remember(context, selectedManuscript, currentPageNum) {
        ManuscriptCatalog.buildPage(context, selectedManuscript, currentPageNum)
    }
    val tocSections = remember(selectedManuscript) {
        ManuscriptCatalog.tocByManuscript[selectedManuscript].orEmpty()
    }
    val completedSet = completedPagesByManuscript[selectedManuscript].orEmpty()
    val isCurrentCompleted = currentPageNum in completedSet

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + TOC Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Cours & Manuscrits",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = { showTocSheet = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("open_toc_sheet_btn"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Table des matières", style = MaterialTheme.typography.labelMedium)
            }
        }

        // 5 Manuscript Tabs with exact PDF page counts
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(ManuscriptId.entries) { ms ->
                val isSel = ms == selectedManuscript
                FilterChip(
                    selected = isSel,
                    onClick = { selectedManuscript = ms },
                    label = {
                        Text(
                            text = ms.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("manuscript_tab_${ms.name}")
                )
            }
        }

        // Page Navigation Bar with Jump Dialog & Progress
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (currentPageNum > 1) pageByManuscript[selectedManuscript] = currentPageNum - 1
                    },
                    enabled = currentPageNum > 1,
                    modifier = Modifier.testTag("prev_page_btn")
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Page précédente")
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { showJumpDialog = true }
                        .testTag("jump_to_page_btn"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Page $currentPageNum / ${selectedManuscript.totalPages}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${completedSet.size} lues • Appuyer pour aller à une page",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        if (currentPageNum < selectedManuscript.totalPages) {
                            pageByManuscript[selectedManuscript] = currentPageNum + 1
                        }
                    },
                    enabled = currentPageNum < selectedManuscript.totalPages,
                    modifier = Modifier.testTag("next_page_btn")
                ) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Page suivante")
                }
            }
        }

        // Main Manuscript Page Content + Embedded Interactive Visual
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(14.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = pageContent.arabicTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = pageContent.frenchTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Bookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = pageContent.originalReference,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider()
                }

                pageContent.visual?.let { visual ->
                    item {
                        EmbeddedPageVisualCard(
                            visual = visual,
                            notationMode = notationMode,
                            onOpenShieldInTakht = { theme -> viewModel.openShieldInTakht(theme) },
                            onOpenTakhtTab = { viewModel.setActiveTab(3) }
                        )
                    }
                }

                item {
                    CourseRichBodyText(
                        bodyText = pageContent.bodyText,
                        notationMode = notationMode
                    )
                }

                item {
                    OutlinedButton(
                        onClick = {
                            val updated = if (isCurrentCompleted) {
                                completedSet - currentPageNum
                            } else {
                                completedSet + currentPageNum
                            }
                            completedPagesByManuscript[selectedManuscript] = updated
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("toggle_page_completed_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isCurrentCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isCurrentCompleted) Color(0xFF2E7D5B) else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (isCurrentCompleted) "Page assimilée ✓" else "Marquer cette page comme assimilée")
                    }
                }
            }
        }
    }

    // Table of Contents ModalBottomSheet
    if (showTocSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTocSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Table des matières — ${selectedManuscript.titleFr}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${selectedManuscript.titleAr} • ${selectedManuscript.totalPages} pages PDF",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(tocSections) { sec ->
                        val isActiveSec = currentPageNum in sec.startPage..sec.endPage
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("toc_section_${sec.startPage}")
                                .clickable {
                                    pageByManuscript[selectedManuscript] = sec.startPage
                                    showTocSheet = false
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isActiveSec) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = if (isActiveSec) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sec.arabicTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = sec.frenchTitle,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (sec.startPage == sec.endPage) "p.${sec.startPage}" else "pp.${sec.startPage}–${sec.endPage}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Quick Page Jump Dialog
    if (showJumpDialog) {
        var input by remember(currentPageNum) { mutableStateOf(currentPageNum.toString()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Aller à la page (1–${selectedManuscript.totalPages})") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { raw -> input = raw.filter { it.isDigit() } },
                    label = { Text("Numéro de page PDF") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val target = input.toIntOrNull()?.coerceIn(1, selectedManuscript.totalPages)
                    if (target != null) {
                        pageByManuscript[selectedManuscript] = target
                    }
                    showJumpDialog = false
                }) {
                    Text("Ouvrir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun EmbeddedPageVisualCard(
    visual: PageVisual,
    notationMode: Int,
    onOpenShieldInTakht: (com.example.geomancy.GeomanticShieldTheme) -> Unit,
    onOpenTakhtTab: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (visual) {
                is PageVisual.WorkedShield -> {
                    Text(
                        text = "${visual.theme.titleAr} — ${visual.theme.titleFr}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    GeomanticShieldBoard(
                        houses = visual.theme.houses,
                        notationMode = notationMode,
                        compact = true
                    )
                    Button(
                        onClick = { onOpenShieldInTakht(visual.theme) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("open_in_takht_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ouvrir dans le Takht complet")
                    }
                }

                is PageVisual.TaskinStrip -> {
                    Text(
                        text = "${visual.taskin.nameAr} — ${visual.taskin.nameFr}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = visual.taskin.ruleSummaryFr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // RTL 16-slot compact strip: 8..1 then 16..9
                    listOf(8 downTo 1, 16 downTo 9).forEach { range ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (h in range) {
                                val fig = GeomancyEngine.figureById(visual.taskin.figureIds[h - 1])
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "$h",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = Color(fig.element.colorHex)
                                        )
                                        GeomanticFigureGlyph(
                                            rows = fig.rows,
                                            notationMode = notationMode,
                                            dotRadiusDp = 2.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenTakhtTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Voir tous les 8 Tasaqīn dans le Takht")
                    }
                }

                is PageVisual.FiguresPlate -> {
                    Text(
                        text = "Planche des 16 Figures Canoniques (1 → 16)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    GeomancyEngine.allFigures.chunked(4).forEach { rowFigs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rowFigs.forEach { fig ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${fig.id}. ${fig.nameAr}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        GeomanticFigureGlyph(
                                            rows = fig.rows,
                                            notationMode = notationMode,
                                            dotRadiusDp = 2.2.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(28.dp)
                                        )
                                        Text(
                                            text = fig.lettersAr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                is PageVisual.NisabMatrixPreview -> {
                    val sample = GeomancyEngine.allFigures[1] // Al-Ihyan
                    Text(
                        text = "Table des Rapports — جدول النسب (Bulugh p. 93)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val cols = listOf(
                        "طالب" to sample,
                        "نظر" to GeomancyEngine.nazar(sample),
                        "نطق" to GeomancyEngine.nutq(sample),
                        "إتصال" to GeomancyEngine.ittisal(sample),
                        "إنفصال" to GeomancyEngine.infisal(sample),
                        "شاهد" to GeomancyEngine.shahid(sample)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        cols.forEach { (label, f) ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(
                                    modifier = Modifier.padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), fontWeight = FontWeight.Bold)
                                    GeomanticFigureGlyph(
                                        rows = f.rows,
                                        notationMode = notationMode,
                                        dotRadiusDp = 2.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(26.dp)
                                    )
                                    Text(f.tradName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenTakhtTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Ouvrir la Table Nisab complète (16 × 10)")
                    }
                }

                is PageVisual.LetterGridPlate -> {
                    Text(
                        text = visual.titleAr,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${visual.titleFr} • ${visual.caption}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    visual.rows.forEach { rowPairs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            rowPairs.forEach { (letters, figId) ->
                                val f = GeomancyEngine.figureById(figId)
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = letters,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1
                                        )
                                        GeomanticFigureGlyph(
                                            rows = f.rows,
                                            notationMode = notationMode,
                                            dotRadiusDp = 1.9.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                is PageVisual.BazdahNumbersPlate -> {
                    Text(
                        text = "أعداد الأشكال (بزدح والمضاعفات — ص ٥٠ مطبوع / ٥١ PDF)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val bazdahTriangular = listOf(1, 3, 6, 10, 15, 21, 28, 36, 45, 55, 66, 78, 91, 105, 120, 136)
                    val printedBottom = listOf(3, 6, 9, 12, 15, 18, 12, 24, 27, 30, 33, 36, 39, 42, 45, 48)
                    val itemsRtl = listOf((9 downTo 0), (15 downTo 10))
                    itemsRtl.forEach { range ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (idx in range) {
                                val fig = GeomancyEngine.allFigures[idx]
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 1.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        GeomanticFigureGlyph(
                                            rows = fig.rows,
                                            notationMode = notationMode,
                                            dotRadiusDp = 1.7.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(22.dp)
                                        )
                                        Text(
                                            text = "${bazdahTriangular[idx]}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${printedBottom[idx]}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                is PageVisual.KhatamGridPlate -> {
                    Text(
                        text = "جدول الخواتم (٧ × ٧) — حروف الفواتح السبعة",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val fawatih = listOf("ف", "ج", "ش", "ث", "ظ", "خ", "ز")
                    for (r in 0 until 7) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (c in 0 until 7) {
                                val letter = fawatih[(r + c) % 7]
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(5.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = letter,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                is PageVisual.AbjadPlate -> {
                    Text(
                        text = "Correspondances des 28 Lettres Abjad & Taskīn al-Ḥurūf",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    GeomancyEngine.abjadLetters.take(16).chunked(4).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            row.forEach { ab ->
                                val f = GeomancyEngine.figureById(ab.figureId)
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("${ab.letter} (${ab.value})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        Text(f.nameFr, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                is PageVisual.FigureSpotlight -> {
                    Text(
                        text = visual.caption,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visual.figures.forEach { fig ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = fig.nameAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(fig.element.colorHex),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    GeomanticFigureGlyph(
                                        rows = fig.rows,
                                        notationMode = notationMode,
                                        dotRadiusDp = 2.6.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                    )
                                    Text(
                                        text = fig.nameFr,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${fig.element.labelFr} • ${fig.lettersAr}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                is PageVisual.HouseClassificationPlate -> {
                    Text(
                        text = "تصنيف البيوت الستة عشر — الأوتاد والمائل والسواقط والموازين",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Bāb 2 & 3 : Les 4 Classes cardinales des Maisons (Bulūgh p. 9–10 imp.)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val categories = listOf(
                        Triple("الأوتاد (Awtād / Piliers)", "M1, M4, M7, M10 • Les 4 angles directeurs de la vie", listOf(1, 4, 7, 10)),
                        Triple("المائل (Mā'il / Succédentes)", "M2, M5, M8, M11 • Les 4 appuis et prolongements", listOf(2, 5, 8, 11)),
                        Triple("السواقط (Sawāqiṭ / Cadentes)", "M3, M6, M9, M12 • Les 4 déclins et épreuves", listOf(3, 6, 9, 12)),
                        Triple("الموازين (Mawāzīn / Balances)", "M13, M14, M15, M16 • Les 4 arbitres du jugement", listOf(13, 14, 15, 16))
                    )
                    categories.forEach { (catTitle, catDesc, houseNums) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(catTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(catDesc, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    houseNums.forEach { h ->
                                        val meta = GeomancyEngine.housesMeta[h - 1]
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("M$h", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                Text(meta.nameAr, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(meta.shortFr, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is PageVisual.CardinalDirectionsPlate -> {
                    Text(
                        text = "الجهات الأربع والطبائع والمدد الزمنية وأعداد بزدح",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Bāb 6 & 7 : Les 4 Directions, Éléments et Délais (Bulūgh p. 11–12 imp.)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val quads = listOf(
                        DirectionInfo("الشرق (Est / Orient)", "نار (Feu)", "ساعات (Heures)", Color(0xFFD32F2F), listOf(2, 5, 8, 15)),
                        DirectionInfo("الغرب (Ouest / Occident)", "هواء (Air)", "أيام (Jours)", Color(0xFF00897B), listOf(3, 4, 1, 6)),
                        DirectionInfo("الشمال (Nord)", "تراب (Terre)", "سنين (Années)", Color(0xFF8D6E63), listOf(10, 11, 12, 13)),
                        DirectionInfo("الجنوب (Sud)", "ماء (Eau)", "شهور (Mois)", Color(0xFF1E88E5), listOf(5, 7, 14, 16))
                    )
                    quads.chunked(2).forEach { rowQuads ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowQuads.forEach { d ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    color = d.color.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, d.color.copy(alpha = 0.4f))
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(d.direction, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = d.color)
                                        Text("${d.element} • Délais : ${d.timeUnit}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = MaterialTheme.colorScheme.onSurface)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            d.figIds.forEach { fId ->
                                                val fig = GeomancyEngine.figureById(fId)
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    GeomanticFigureGlyph(
                                                        rows = fig.rows,
                                                        notationMode = notationMode,
                                                        dotRadiusDp = 1.7.dp,
                                                        modifier = Modifier.width(18.dp).height(24.dp)
                                                    )
                                                    Text(fig.nameAr, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is PageVisual.DamirExtractionSchema -> {
                    Text(
                        text = "مخطط استخراج الضمير وسير النقطة (الباب العاشر — ص ١٤–١٧)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Bāb 10 : Cheminement de la pensée secrète à partir du Juge M15",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "١. نقطة النار في الميزان (M15 — Le Juge)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF1E88E5).copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, Color(0xFF1E88E5).copy(alpha = 0.4f))
                                ) {
                                    Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("جهة اليمين (Droite)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF1E88E5))
                                        Text("M15 ➔ M13 (Témoin Droit)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp))
                                        Text("➔ M9 ou M10 (Nièces)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp))
                                        Text("➔ M1..M4 (الأمهات)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), fontWeight = FontWeight.Bold)
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF00897B).copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, Color(0xFF00897B).copy(alpha = 0.4f))
                                ) {
                                    Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("جهة الشمال (Gauche)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF00897B))
                                        Text("M15 ➔ M14 (Témoin Gauche)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp))
                                        Text("➔ M11 ou M12 (Nièces)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp))
                                        Text("➔ M5..M8 (البنات)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("قاعدة الاستقرار والتوليد (Reconstitution de la pointe) :", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text("• Si arrêt dans les Mères (M1–M4) : engendrer avec la Maison 5 (M5)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp))
                                    Text("• Si arrêt dans les Filles (M5–M8) : engendrer avec la Maison 1 (M1)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp))
                                    Text("• La figure résultante ramène directement à la Maison du Ḍamīr", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                is PageVisual.AddadPairsPlate -> {
                    Text(
                        text = "الأشكال المتضادة (الأضداد الثمانية — الباب ١٥ و ١٦)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Bāb 15 & 16 : Les 8 Paires d'Opposés canoniques (Bulūgh p. 24–27 imp.)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val pairs = listOf(
                        1 to 2,   // Jawdala <-> Ihyan
                        3 to 4,   // Rayat <-> Bayad
                        5 to 10,  // Nasra Kharija <-> Nasra Dakhila
                        8 to 11,  // Utba Kharija <-> Utba Dakhila
                        1 to 6,   // Naqi al-Khad <-> Uqla
                        7 to 12,  // Inkis <-> Humra
                        15 to 14, // Tariq <-> Ijtima
                        13 to 16  // Jamaa <-> Qabd Dakhil
                    )
                    pairs.chunked(2).forEach { pairChunk ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pairChunk.forEach { (idA, idB) ->
                                val fA = GeomancyEngine.figureById(idA)
                                val fB = GeomancyEngine.figureById(idB)
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                            Text(fA.nameAr, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), fontWeight = FontWeight.Bold, maxLines = 1)
                                            GeomanticFigureGlyph(rows = fA.rows, notationMode = notationMode, dotRadiusDp = 1.8.dp, modifier = Modifier.width(18.dp).height(24.dp))
                                            Text(fA.nameFr, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(" ضد ", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                            Text(fB.nameAr, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), fontWeight = FontWeight.Bold, maxLines = 1)
                                            GeomanticFigureGlyph(rows = fB.rows, notationMode = notationMode, dotRadiusDp = 1.8.dp, modifier = Modifier.width(18.dp).height(24.dp))
                                            Text(fB.nameFr, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is PageVisual.MuthallathDamirPlate -> {
                    Text(
                        text = "خاتم المثلث لاستخراج الضمير (ص ٥٢–٥٣ مطبوع / ٥٣–٥٤ PDF)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Khātam 3×3 : Le Carré Harmonique du Ḍamīr (Maison 5 au centre)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val grid3x3 = listOf(
                        listOf("٤", "٩", "٢"),
                        listOf("٣", "٥ (الضمير)", "٧"),
                        listOf("٨", "١", "٦")
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            grid3x3.forEachIndexed { rIdx, rowItems ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    rowItems.forEachIndexed { cIdx, cellText ->
                                        val isCenter = rIdx == 1 && cIdx == 1
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isCenter) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            border = if (isCenter) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                                        ) {
                                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = cellText,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isCenter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "• Al-Bayt al-Awsaṭ (Case 5) : représente la pensée secrète (al-Ḍamīr).\n• Règle de Bulūgh : totaliser les points des 16 figures modulo 16 ou 9, et projeter sur le Khātam pour isoler la figure et la maison révélatrice.",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is PageVisual.SahihKadhibPlate -> {
                    Text(
                        text = "أشكال الصدق والكذب (الصحيح ٦ والكاذب ١٠ — ص ٩٥ مطبوع)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Bulūgh p. 95 : Les 6 Figures de Vérité et les 10 Figures de Mensonge",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val sahihIds = listOf(2, 4, 5, 10, 11, 13)
                    val kadhibIds = listOf(1, 3, 6, 7, 8, 9, 12, 14, 15, 16)

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF2E7D5B).copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color(0xFF2E7D5B).copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("figures du récit véridique — للصحيح (6 figures)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D5B))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                sahihIds.forEach { fId ->
                                    val fig = GeomancyEngine.figureById(fId)
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        GeomanticFigureGlyph(rows = fig.rows, notationMode = notationMode, dotRadiusDp = 1.7.dp, modifier = Modifier.width(18.dp).height(24.dp))
                                        Text(fig.nameAr, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFD32F2F).copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color(0xFFD32F2F).copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("figures du récit mensonger — للكاذب (10 figures)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
                            kadhibIds.chunked(5).forEach { rowIds ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    rowIds.forEach { fId ->
                                        val fig = GeomancyEngine.figureById(fId)
                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                            GeomanticFigureGlyph(rows = fig.rows, notationMode = notationMode, dotRadiusDp = 1.7.dp, modifier = Modifier.width(18.dp).height(24.dp))
                                            Text(fig.nameAr, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is PageVisual.KhusumaTrialSchema -> {
                    Text(
                        text = "مخطط الخصومة والمحاكمة في الرمل (ص ٩٦–٩٧ مطبوع)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Bulūgh p. 97 : Disposition du Procès, Demandeur, Défendeur et Juge",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ) {
                                Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("الحاكم / القاضي (Le Juge & Arbitre) : Maison 10", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("Détient le pouvoir, le verdict et la décision suprême", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF1E88E5).copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, Color(0xFF1E88E5).copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("المُدّعي (Demandeur)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF1E88E5))
                                        Text("• M1 : Sa personne physique\n• M15 : Son appui & balance", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp))
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFD32F2F).copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, Color(0xFFD32F2F).copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("المُدّعى عليه (Adversaire)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
                                        Text("• M7 : L'opposant déclaré\n• M16 : L'issue suprême", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp))
                                    }
                                }
                            }
                            Text(
                                text = "Règle : Celui dont la figure domine en noblesse élémentaire ou se répète en M10 emporte le verdict du procès.",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is PageVisual.KhatamSevenDaysPlate -> {
                    Text(
                        text = "الخواتم السبعة لأيام الأسبوع — خاتم سليمان عليه السلام",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Les 7 Sceaux Journaliers, Anges, Planètes et Lettres des Fawātiḥ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val days = listOf(
                        KhatamDayInfo("الأحد (Dimanche)", "روقيائيل (Rūqiyā’īl)", "الشمس (Soleil)", "ف (Fā’)", 1),
                        KhatamDayInfo("الإثنين (Lundi)", "جبرائيل (Jibrā’īl)", "القمر (Lune)", "ج (Jīm)", 2),
                        KhatamDayInfo("الثلاثاء (Mardi)", "سمسمائيل (Samsamā’īl)", "المريخ (Mars)", "ش (Shīn)", 3),
                        KhatamDayInfo("الأربعاء (Mercredi)", "ميكائيل (Mīkā’īl)", "عطارد (Mercure)", "ث (Thā’)", 4),
                        KhatamDayInfo("الخميس (Jeudi)", "صرفيائيل (Ṣarfiyā’īl)", "المشتري (Jupiter)", "ظ (Ẓā’)", 5),
                        KhatamDayInfo("الجمعة (Vendredi)", "عنيائيل (‘Anyā’īl)", "الزهرة (Vénus)", "خ (Khā’)", 6),
                        KhatamDayInfo("السبت (Samedi)", "كسفيائيل (Kasfiyā’īl)", "زحل (Saturne)", "ز (Zāy)", 7)
                    )
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        days.forEach { d ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1.2f)) {
                                        Text(d.dayName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text("${d.angel} • ${d.planet}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "حرف ${d.fatihLetter} • خاتم ${d.sealNum}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

private data class DirectionInfo(
    val direction: String,
    val element: String,
    val timeUnit: String,
    val color: Color,
    val figIds: List<Int>
)

private data class KhatamDayInfo(
    val dayName: String,
    val angel: String,
    val planet: String,
    val fatihLetter: String,
    val sealNum: Int
)

@Composable
fun CourseRichBodyText(
    bodyText: String,
    notationMode: Int
) {
    val paragraphs = remember(bodyText) {
        bodyText.split("\n\n").filter { it.isNotBlank() }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        paragraphs.forEach { paragraph ->
            val trimmed = paragraph.trim()
            val figMatch = remember(trimmed) {
                Regex("""\[fig:(\d+)\]""").find(trimmed)
            }
            val isFigHeader = figMatch != null && (
                trimmed.matches(Regex("""^\d+\.\s+.*\[fig:\d+\].*""", RegexOption.DOT_MATCHES_ALL)) ||
                trimmed.startsWith("Figure", ignoreCase = true) ||
                (trimmed.contains("CHAPITRE", ignoreCase = true) && trimmed.lines().first().contains("[fig:"))
            )

            if (isFigHeader && figMatch != null) {
                val figId = figMatch.groupValues[1].toIntOrNull() ?: 1
                val fig = GeomancyEngine.figureById(figId)
                val cleanParagraph = trimmed.replace(figMatch.value, "").trim()
                FigureSectionCard(
                    figure = fig,
                    content = cleanParagraph,
                    notationMode = notationMode
                )
            } else if (trimmed.contains("[fig:")) {
                ParagraphWithInlineFigures(
                    text = trimmed,
                    notationMode = notationMode
                )
            } else {
                Text(
                    text = trimmed,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun FigureSectionCard(
    figure: GeomanticFigure,
    content: String,
    notationMode: Int
) {
    val elementColor = Color(figure.element.colorHex)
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
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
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
                            text = figure.nameAr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = elementColor
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = elementColor.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = figure.element.labelFr,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = elementColor,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = "${figure.nameFr} (${figure.tradName}) • Lettres : ${figure.lettersAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (content.isNotBlank()) {
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ParagraphWithInlineFigures(
    text: String,
    notationMode: Int
) {
    val lines = remember(text) { text.lines() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        lines.forEach { line ->
            val trimmedLine = line.trim()
            val figMatch = Regex("""\[fig:(\d+)\]""").find(trimmedLine)
            if (figMatch != null) {
                val figId = figMatch.groupValues[1].toIntOrNull() ?: 1
                val fig = GeomancyEngine.figureById(figId)
                val cleanLine = trimmedLine.replace(figMatch.value, "").trim()
                val elementColor = Color(fig.element.colorHex)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, elementColor.copy(alpha = 0.4f))
                        ) {
                            GeomanticFigureGlyph(
                                rows = fig.rows,
                                notationMode = notationMode,
                                dotRadiusDp = 1.8.dp,
                                modifier = Modifier
                                    .padding(horizontal = 3.dp, vertical = 2.dp)
                                    .width(18.dp)
                                    .height(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${fig.nameAr} (${fig.nameFr})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = elementColor
                            )
                            if (cleanLine.isNotBlank()) {
                                Text(
                                    text = cleanLine,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = trimmedLine,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
