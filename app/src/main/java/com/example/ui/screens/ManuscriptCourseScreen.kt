package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.geomancy.books.kassibo.KassiboPlateData
import com.example.data.CoursePageKey
import com.example.data.ManuscriptCatalog
import com.example.data.ManuscriptId
import com.example.data.PageVisual
import com.example.geomancy.DataProvenance
import com.example.geomancy.GeomancyData
import com.example.geomancy.GeomancyEngine
import com.example.geomancy.GeomanticElement
import com.example.geomancy.GeomanticFigure
import com.example.geomancy.VerificationStatus
import com.example.geomancy.books.bulugh.BulughBookData
import com.example.geomancy.books.bulugh.GeomancyDataBulugh
import com.example.ui.AiViewModel
import com.example.ui.courses.CourseDestination
import com.example.ui.courses.CourseLibraryView
import com.example.ui.courses.CourseReaderView
import com.example.ui.courses.CourseTocView
import com.example.ui.components.FigurePlateDetailDialog
import com.example.ui.components.GeomanticFigureGlyph
import com.example.ui.components.GeomanticShieldBoard
import com.example.ui.components.RichNaturesPlateCard
import com.example.ui.components.RichWitnessesSchemaCard

@Composable
fun ManuscriptCourseScreen(
    viewModel: AiViewModel,
    onListStateCreated: ((CoursePageKey, LazyListState) -> Unit)? = null
) {
    val notationMode by viewModel.notationMode.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val navState = viewModel.courseNavState
    val context = LocalContext.current

    when (val dest = navState.destination) {
        is CourseDestination.Library -> {
            CourseLibraryView(
                navState = navState,
                onResumeBook = { ms ->
                    navState.resumeLastRead(ms)
                    viewModel.persistCourseProgress()
                },
                onOpenToc = { ms ->
                    navState.openToc(ms)
                    viewModel.persistCourseProgress()
                },
                onOpenBook = { ms ->
                    navState.openBookReader(ms, restoreSavedScroll = true)
                    viewModel.persistCourseProgress()
                }
            )
        }

        is CourseDestination.Toc -> {
            BackHandler {
                navState.openLibrary()
                viewModel.persistCourseProgress()
            }
            CourseTocView(
                manuscript = dest.manuscript,
                navState = navState,
                onBackToLibrary = {
                    navState.openLibrary()
                    viewModel.persistCourseProgress()
                },
                onSelectPage = { pageNum ->
                    navState.jumpToPage(
                        manuscript = dest.manuscript,
                        targetPage = pageNum,
                        restoreSavedScroll = true
                    )
                    viewModel.persistCourseProgress()
                },
                onResume = {
                    navState.resumeLastRead(dest.manuscript)
                    viewModel.persistCourseProgress()
                }
            )
        }

        is CourseDestination.Reader -> {
            val ms = dest.manuscript
            val pdfPage = dest.pdfPage.coerceIn(1, ms.totalPages)
            val currentPageKey = remember(ms, pdfPage) { CoursePageKey(ms, pdfPage) }
            val bulughData = remember(context, ms) {
                if (ms == ManuscriptId.BULUGH) GeomancyDataBulugh.load(context) else null
            }
            val bulughFigureResolver = remember(bulughData) {
                if (bulughData != null) {
                    { id: Int -> GeomancyDataBulugh.resolveFigure(id, bulughData) }
                } else {
                    { id: Int -> GeomancyEngine.figureById(id) }
                }
            }
            val pageContent = remember(context, ms, pdfPage) {
                ManuscriptCatalog.buildPage(context, ms, pdfPage)
            }

            BackHandler {
                navState.openToc(ms)
                viewModel.persistCourseProgress()
            }

            CourseReaderView(
                manuscript = ms,
                pdfPage = pdfPage,
                pageContent = pageContent,
                navState = navState,
                themeMode = themeMode,
                notationMode = notationMode,
                figureResolver = bulughFigureResolver,
                provenanceContent = if (bulughData != null && pdfPage in BULUGH_AUDIT_PDF_PAGES) {
                    {
                        BulughProvenanceCard(
                            pdfPage = pdfPage,
                            bookData = bulughData
                        )
                    }
                } else {
                    null
                },
                visualContent = pageContent.visual?.let { visual ->
                    {
                        EmbeddedPageVisualCard(
                            visual = visual,
                            isKassiboPlate = ms == ManuscriptId.KASSIBO && pdfPage == 13,
                            pdfPage = pdfPage,
                            notationMode = notationMode,
                            onOpenShieldInTakht = { theme -> viewModel.openShieldInTakht(theme) },
                            onOpenTakhtTab = { viewModel.setActiveTab(3) },
                            bulughData = bulughData
                        )
                    }
                },
                onSetThemeMode = { viewModel.setThemeMode(it) },
                onBackToLibrary = { leavingScroll ->
                    navState.openLibrary(leavingScroll = currentPageKey to leavingScroll)
                    viewModel.persistCourseProgress()
                },
                onOpenToc = { leavingScroll ->
                    navState.openToc(ms, leavingScroll = currentPageKey to leavingScroll)
                    viewModel.persistCourseProgress()
                },
                onGoPrevious = { leavingScroll ->
                    navState.goPrevious(leavingScroll = leavingScroll)
                    viewModel.persistCourseProgress()
                },
                onGoNext = { leavingScroll ->
                    navState.goNext(leavingScroll = leavingScroll)
                    viewModel.persistCourseProgress()
                },
                onJumpToPage = { target, leavingScroll ->
                    navState.jumpToPage(
                        manuscript = ms,
                        targetPage = target,
                        restoreSavedScroll = true,
                        leavingScroll = currentPageKey to leavingScroll
                    )
                    viewModel.persistCourseProgress()
                },
                onToggleCompleted = {
                    navState.togglePageCompleted(ms, pdfPage)
                    viewModel.persistCourseProgress()
                },
                onPersistProgress = {
                    viewModel.persistCourseProgress()
                },
                onListStateCreated = onListStateCreated
            )
        }
    }
}


@Composable
private fun EmbeddedPageVisualCard(
    visual: PageVisual,
    isKassiboPlate: Boolean = false,
    pdfPage: Int = 0,
    notationMode: Int,
    onOpenShieldInTakht: (com.example.geomancy.GeomanticShieldTheme) -> Unit,
    onOpenTakhtTab: () -> Unit,
    bulughData: BulughBookData? = null
) {
    var inspectedFigure by remember { mutableStateOf<GeomanticFigure?>(null) }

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
                    val sourceTaskin = bulughData?.taskins?.firstOrNull {
                        pdfPage in it.pdfPages && it.verificationStatus == VerificationStatus.VERIFIED && it.figureIds.size == 16
                    }
                    val taskinFigures = remember(visual.taskin, sourceTaskin) {
                        val ids = if (bulughData != null) sourceTaskin?.figureIds.orEmpty() else visual.taskin.figureIds
                        ids.map { GeomancyEngine.figureById(it) }
                    }
                    if (taskinFigures.isEmpty()) {
                        Text("Taskīn de cette page à vérifier sur le PDF. Voir les références et anomalies signalées.",
                            style = MaterialTheme.typography.bodySmall)
                        return@Column
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (sourceTaskin != null) "${sourceTaskin.nameAr} — ${sourceTaskin.nameFr}" else "${visual.taskin.nameAr} — ${visual.taskin.nameFr}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "Taskīn • suite",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = sourceTaskin?.let { it.constructionRule + "\n" + it.usageRule } ?: visual.taskin.ruleSummaryFr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GeomanticShieldBoard(
                        houses = taskinFigures,
                        notationMode = notationMode,
                        compact = true,
                        isTaskinLayout = true,
                        useManuscriptNames = true,
                        onHouseClick = { idx -> inspectedFigure = taskinFigures.getOrNull(idx) }
                    )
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
                    if (isKassiboPlate) {
                        KassiboSourcePlate(notationMode) { inspectedFigure = it }
                    } else {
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
                    val orderedSlots = remember(visual.rows) {
                        val firstTier = visual.rows.getOrNull(0).orEmpty().reversed()
                        val secondTier = visual.rows.getOrNull(1).orEmpty().reversed()
                        firstTier + secondTier
                    }
                    val slotFigures = remember(orderedSlots) {
                        orderedSlots.map { (_, figId) -> GeomancyEngine.figureById(figId) }
                    }
                    val slotLetters = remember(orderedSlots) {
                        orderedSlots.map { (letters, _) -> letters }
                    }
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
                    if (slotFigures.size == 16) {
                        GeomanticShieldBoard(
                            houses = slotFigures,
                            notationMode = notationMode,
                            compact = true,
                            isTaskinLayout = true,
                            useManuscriptNames = true,
                            slotSubLabels = slotLetters,
                            onHouseClick = { idx -> inspectedFigure = slotFigures.getOrNull(idx) }
                        )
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
                        DirectionInfo("الشرق (Est / Orient)", "نار (Feu)", "ساعات (Heures)", Color(GeomanticElement.FEU.colorHex), listOf(2, 16, 9, 1)),
                        DirectionInfo("الغرب (Ouest / Occident)", "هواء (Air)", "أيام (Jours)", Color(GeomanticElement.AIR.colorHex), listOf(7, 3, 11, 6)),
                        DirectionInfo("الشمال (Nord)", "تراب (Terre)", "سنين (Années)", Color(GeomanticElement.TERRE.colorHex), listOf(12, 14, 8, 15)),
                        DirectionInfo("الجنوب (Sud)", "ماء (Eau)", "شهور (Mois)", Color(GeomanticElement.EAU.colorHex), listOf(4, 5, 13, 10))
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
                        1 to 4,   // Al-Jawdala <-> Al-Bayad
                        2 to 3,   // Al-Ihyan <-> Rayat al-Farah
                        5 to 7,   // Naqi al-Khad <-> Al-Humra
                        6 to 8,   // Utba Kharija <-> Al-Ankis
                        9 to 12,  // Nasra Kharija <-> Nasra Dakhila
                        10 to 11, // Al-Uqla <-> Al-Ijtima
                        13 to 15, // Al-Tariq <-> Al-Jamaa
                        14 to 16  // Qabd Kharij <-> Qabd Dakhil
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
                is PageVisual.FourNaturesPlate -> {
                    val bulughTable = bulughData?.defaultElementTable
                    val groups = remember(bulughData, bulughTable) {
                        if (bulughData != null && bulughTable != null) {
                            ELEMENT_DISPLAY_ORDER.mapNotNull { elem ->
                                val ids = bulughTable.groups[elem] ?: return@mapNotNull null
                                elem to ids.map { GeomancyDataBulugh.resolveFigure(it, bulughData) }
                            }
                        } else {
                            listOf(
                                GeomanticElement.FEU to listOf(2, 16, 9, 1).map { GeomancyEngine.figureById(it) },
                                GeomanticElement.AIR to listOf(7, 3, 11, 6).map { GeomancyEngine.figureById(it) },
                                GeomanticElement.EAU to listOf(4, 5, 13, 10).map { GeomancyEngine.figureById(it) },
                                GeomanticElement.TERRE to listOf(12, 14, 8, 15).map { GeomancyEngine.figureById(it) }
                            )
                        }
                    }
                    RichNaturesPlateCard(
                        title = if (bulughTable != null) {
                            "Les Quatre Natures — الطبائع الأربع (Bāb 5 • vérifié p. ${bulughTable.printedPage} imp.)"
                        } else {
                            "Les Quatre Natures — الطبائع الأربع"
                        },
                        groups = groups,
                        notationMode = notationMode,
                        onInspectFigure = { inspectedFigure = it }
                    )
                }

                is PageVisual.WitnessesSchema -> {
                    RichWitnessesSchemaCard(
                        title = "Les Témoins (Al-Shawāhid) & Le Juge (M15)"
                    )
                }

                is PageVisual.WitnessesAndNaturesPlate -> {
                    val bulughTable = bulughData?.defaultElementTable
                    val groups = remember(bulughData, bulughTable) {
                        if (bulughData != null && bulughTable != null) {
                            ELEMENT_DISPLAY_ORDER.mapNotNull { elem ->
                                val ids = bulughTable.groups[elem] ?: return@mapNotNull null
                                elem to ids.map { GeomancyDataBulugh.resolveFigure(it, bulughData) }
                            }
                        } else {
                            listOf(
                                GeomanticElement.FEU to listOf(2, 16, 9, 1).map { GeomancyEngine.figureById(it) },
                                GeomanticElement.AIR to listOf(7, 3, 11, 6).map { GeomancyEngine.figureById(it) },
                                GeomanticElement.EAU to listOf(4, 5, 13, 10).map { GeomancyEngine.figureById(it) },
                                GeomanticElement.TERRE to listOf(12, 14, 8, 15).map { GeomancyEngine.figureById(it) }
                            )
                        }
                    }
                    RichWitnessesSchemaCard(
                        title = "Les Témoins (Al-Shawāhid) & Le Juge (M15)"
                    )
                    RichNaturesPlateCard(
                        title = if (bulughTable != null) {
                            "Les Quatre Natures — الطبائع الأربع (Bāb 5 • vérifié p. ${bulughTable.printedPage} imp.)"
                        } else {
                            "Les Quatre Natures — الطبائع الأربع (Bāb 5)"
                        },
                        groups = groups,
                        notationMode = notationMode,
                        onInspectFigure = { inspectedFigure = it }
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

private val BULUGH_AUDIT_PDF_PAGES = setOf(10, 11, 12, 13, 18, 19, 50, 57, 58)

private val ELEMENT_DISPLAY_ORDER = listOf(
    GeomanticElement.FEU,
    GeomanticElement.AIR,
    GeomanticElement.EAU,
    GeomanticElement.TERRE
)

@Composable
private fun BulughProvenanceCard(
    pdfPage: Int,
    bookData: BulughBookData
) {
    val matchingTaskins = remember(pdfPage, bookData) {
        bookData.taskins.filter { pdfPage in it.pdfPages }
    }
    val matchingMappings = remember(pdfPage, bookData) {
        val marker = "PDF p. $pdfPage"
        bookData.letterMappings.filter { mapping ->
            mapping.sourceRef.contains(marker)
        }
    }
    val matchingPending = remember(pdfPage, bookData) {
        bookData.pendingVerifications.filter { pdfPage in it.pdfPages }
    }
    val showElementsSummary = pdfPage == 10 && bookData.defaultElementTable != null
    val hasAnomaly = matchingTaskins.any { it.verificationStatus == VerificationStatus.PRINTING_ANOMALY } ||
        matchingMappings.any { it.verificationStatus == VerificationStatus.PRINTING_ANOMALY } ||
        matchingPending.isNotEmpty()

    if (!showElementsSummary && matchingTaskins.isEmpty() && matchingMappings.isEmpty() && matchingPending.isEmpty()) {
        return
    }

    val containerColor = if (hasAnomaly) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
    }
    val accentColor = if (hasAnomaly) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.secondary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bulugh_provenance_card"),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (hasAnomaly) Icons.Default.Warning else Icons.Default.Info,
                    contentDescription = if (hasAnomaly) "Anomalie ou vérification en attente" else "Provenance vérifiée",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Sources & vérifications — Bulūgh al-Amal",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (showElementsSummary) {
                val explicitVerifiedCount = remember(bookData) {
                    (1..16).count { id ->
                        val resolved = GeomancyDataBulugh.resolveElement(id, bookData)
                        resolved.provenance == DataProvenance.BOOK_EXPLICIT &&
                            resolved.status == VerificationStatus.VERIFIED
                    }
                }
                val overridesSummary = remember(bookData) {
                    (1..16).mapNotNull { id ->
                        val fallback = GeomancyData.resolveElement(id, null)
                        val book = GeomancyDataBulugh.resolveElement(id, bookData)
                        if (fallback.element != book.element) {
                            val fromLabel = fallback.element?.labelFr ?: "Inconnu"
                            val toLabel = book.element?.labelFr ?: "Inconnu"
                            "ID $id : $fromLabel → $toLabel"
                        } else {
                            null
                        }
                    }.joinToString(", ")
                }
                Text(
                    text = "$explicitVerifiedCount/16 figures explicitement classées (prioritaires sur le secours universel).",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (overridesSummary.isNotEmpty()) {
                    Text(
                        text = "Priorité livre vs secours : $overridesSummary",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            matchingTaskins.forEach { taskin ->
                Text(
                    text = "• ${taskin.nameFr} — ${taskin.verificationStatus.labelFr}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (taskin.verificationStatus == VerificationStatus.PRINTING_ANOMALY) {
                        FontWeight.SemiBold
                    } else {
                        FontWeight.Normal
                    },
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            matchingMappings.forEach { mapping ->
                Text(
                    text = "• ${mapping.labelFr} — ${mapping.verificationStatus.labelFr}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (mapping.verificationStatus == VerificationStatus.PRINTING_ANOMALY) {
                        FontWeight.SemiBold
                    } else {
                        FontWeight.Normal
                    },
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            matchingPending.forEach { pending ->
                Text(
                    text = "En attente : ${pending.description}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}



@Composable
private fun KassiboSourcePlate(
    notationMode: Int,
    onInspect: (GeomanticFigure) -> Unit
) {
    Text("Les seize figures — Kassibo, PDF p. 13 / imp. 552",
        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary)
    Text("Numéros de la planche originale. Lecture de droite à gauche.",
        style = MaterialTheme.typography.bodySmall)
    KassiboPlateData.plate13Figures.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row.asReversed().forEach { entry ->
                val figure = KassiboPlateData.resolveVerifiedFigure(entry)
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { if (figure != null) onInspect(figure) },
                    enabled = figure != null
                ) {
                    Column(Modifier.padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${entry.sourceNumber}. ${entry.sourceName}",
                            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        if (figure != null) {
                            GeomanticFigureGlyph(rows = figure.rows, notationMode = notationMode,
                                dotRadiusDp = 2.2.dp, modifier = Modifier.fillMaxWidth().height(34.dp))
                        } else {
                            Text("Tracé à vérifier", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
    Text(KassiboPlateData.DISTINCT_TABLES_PP_9_10_NOTE, style = MaterialTheme.typography.bodySmall)
}
