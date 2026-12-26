package com.aesoltec.khatamraml.ui.courses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.aesoltec.khatamraml.R
import com.aesoltec.khatamraml.data.AppThemeMode
import com.aesoltec.khatamraml.data.CoursePageKey
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.data.ManuscriptPageContent
import com.aesoltec.khatamraml.data.PageScrollPosition
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.LocalNotationModel
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.ui.components.CourseRichBodyText

private val PARAGRAPH_SPLIT_REGEX = Regex("""\n\s*\n""")

private fun splitBodyIntoBlocks(bodyText: String): List<String> =
    bodyText.split(PARAGRAPH_SPLIT_REGEX)
        .map { it.trim() }
        .filter { it.isNotEmpty() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseReaderView(
    manuscript: ManuscriptId,
    pdfPage: Int,
    pageContent: ManuscriptPageContent,
    navState: CourseNavigationState,
    themeMode: AppThemeMode,
    notationMode: Int,
    figureResolver: (Int) -> GeomanticFigure,
    provenanceContent: (@Composable () -> Unit)?,
    visualContent: (@Composable () -> Unit)?,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetNotationMode: (Int) -> Unit = {},
    notationModel: NotationModel = LocalNotationModel.current,
    onSetNotationModel: (NotationModel) -> Unit = {},
    onBackToLibrary: (PageScrollPosition) -> Unit,
    onOpenToc: (PageScrollPosition) -> Unit,
    onGoPrevious: (PageScrollPosition) -> Unit,
    onGoNext: (PageScrollPosition) -> Unit,
    onJumpToPage: (Int, PageScrollPosition) -> Unit,
    onToggleCompleted: () -> Unit,
    onPersistProgress: () -> Unit,
    onListStateCreated: ((CoursePageKey, LazyListState) -> Unit)? = null,
    isBookmarked: Boolean = false,
    onToggleBookmark: (() -> Unit)? = null,
    onAddAnnotation: ((highlightText: String, noteText: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val pageKey = remember(manuscript, pdfPage) { CoursePageKey(manuscript, pdfPage) }
    val completedSet = navState.completedPagesFor(manuscript)
    val isCurrentCompleted = pdfPage in completedSet
    val progressFraction = navState.progressFraction(manuscript)
    val paragraphs = remember(pageKey, pageContent.bodyText) {
        splitBodyIntoBlocks(pageContent.bodyText)
    }

    var showJumpDialog by remember { mutableStateOf(false) }
    var showPrefsSheet by remember { mutableStateOf(false) }
    var showAnnotationDialog by remember { mutableStateOf(false) }

    // Holds a synchronous getter pointing to the ACTIVE page's LazyListState.
    // Every navigation button reads it BEFORE mutating CourseNavigationState.
    val activeScrollReader = remember {
        object {
            var read: () -> PageScrollPosition = { PageScrollPosition.TOP }
            var alreadySavedForLeave: Boolean = false
        }
    }

    fun captureCurrentScroll(): PageScrollPosition {
        activeScrollReader.alreadySavedForLeave = true
        return activeScrollReader.read()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Reader top toolbar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onBackToLibrary(captureCurrentScroll()) },
                        modifier = Modifier.testTag("reader_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = manuscript.titleFr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = pageContent.section.frenchTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (onToggleBookmark != null) {
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier.testTag("reader_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = if (isBookmarked) "Retirer des favoris" else "Ajouter aux favoris",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (onAddAnnotation != null) {
                        IconButton(
                            onClick = { showAnnotationDialog = true },
                            modifier = Modifier.testTag("reader_add_note_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.NoteAdd,
                                contentDescription = "Ajouter une note",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = { onOpenToc(captureCurrentScroll()) },
                        modifier = Modifier.testTag("reader_toc_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = stringResource(R.string.courses_toc),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = { showPrefsSheet = true },
                        modifier = Modifier.testTag("reader_prefs_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.TextFields,
                            contentDescription = stringResource(R.string.courses_reader_prefs),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }
        }

        // CRITICAL: key(pageKey) guarantees a brand-new LazyListState per (manuscript, pdfPage).
        // The previous page's LazyListState is NEVER reused.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            key(pageKey) {
                val pending = navState.pendingScrollRequest?.takeIf { it.pageKey == pageKey }
                val initialPos = remember(pageKey) {
                    when {
                        pending != null -> pending.position
                        else -> PageScrollPosition.TOP
                    }
                }
                val listState = rememberLazyListState(
                    initialFirstVisibleItemIndex = initialPos.firstVisibleItemIndex,
                    initialFirstVisibleItemScrollOffset = initialPos.firstVisibleItemScrollOffset
                )
                var hasSettled by remember(pageKey) { mutableStateOf(pending == null) }
                val isContentLoaded = true

                SideEffect {
                    activeScrollReader.alreadySavedForLeave = false
                    activeScrollReader.read = {
                        PageScrollPosition(
                            firstVisibleItemIndex = listState.firstVisibleItemIndex,
                            firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset
                        )
                    }
                    onListStateCreated?.invoke(pageKey, listState)
                }

                // Restore scroll AFTER content is composed/laid out so clamping never loses the offset.
                LaunchedEffect(pageKey, isContentLoaded, pending?.token) {
                    val req = pending
                    if (req != null) {
                        withFrameNanos { }
                        val maxIdx = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                        val targetIdx = req.position.firstVisibleItemIndex.coerceIn(0, maxIdx)
                        val targetOffset = if (targetIdx == req.position.firstVisibleItemIndex) {
                            req.position.firstVisibleItemScrollOffset.coerceAtLeast(0)
                        } else {
                            0
                        }
                        listState.scrollToItem(targetIdx, targetOffset)
                        navState.consumeScrollRequest(req.token)
                    }
                    hasSettled = true
                }

                // Save scroll position if the reader leaves via bottom tab switching or lifecycle dispose.
                DisposableEffect(pageKey) {
                    onDispose {
                        if (hasSettled && !activeScrollReader.alreadySavedForLeave) {
                            navState.saveScrollSnapshot(
                                pageKey,
                                PageScrollPosition(
                                    firstVisibleItemIndex = listState.firstVisibleItemIndex,
                                    firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset
                                )
                            )
                            onPersistProgress()
                        }
                    }
                }

                val baseDensity = LocalDensity.current
                val scaledDensity = remember(baseDensity, navState.readerFontScale) {
                    Density(
                        density = baseDensity.density,
                        fontScale = baseDensity.fontScale * navState.readerFontScale
                    )
                }

                CompositionLocalProvider(LocalDensity provides scaledDensity) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .testTag("course_reader_list"),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Page editorial header
                        item(key = "header_${pageKey.storageKey}") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (pageContent.arabicTitle.isNotBlank()) {
                                    Text(
                                        text = pageContent.arabicTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = pageContent.frenchTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = pageContent.originalReference,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    AssistChip(
                                        onClick = { showPrefsSheet = true },
                                        label = {
                                            Text(
                                                text = "Modèle : ${notationModel.labelFr}",
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("reader_active_notation_model_badge")
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }

                        if (provenanceContent != null) {
                            item(key = "provenance_${pageKey.storageKey}") {
                                provenanceContent()
                            }
                        }

                        if (visualContent != null) {
                            item(key = "visual_${pageKey.storageKey}") {
                                visualContent()
                            }
                        }

                        // Individual paragraph blocks for accurate scroll index & offset restoration
                        itemsIndexed(
                            items = paragraphs,
                            key = { idx, _ -> "para_${pageKey.storageKey}_$idx" }
                        ) { _, blockText ->
                            CourseRichBodyText(
                                bodyText = blockText,
                                notationMode = notationMode,
                                figureResolver = figureResolver
                            )
                        }

                        // Completion toggle button
                        item(key = "complete_${pageKey.storageKey}") {
                            OutlinedButton(
                                onClick = onToggleCompleted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("toggle_page_completed_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isCurrentCompleted) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                )
                            ) {
                                Icon(
                                    imageVector = if (isCurrentCompleted) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (isCurrentCompleted) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isCurrentCompleted) {
                                        stringResource(R.string.courses_page_completed)
                                    } else {
                                        stringResource(R.string.courses_mark_completed)
                                    },
                                    color = if (isCurrentCompleted) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                        }

                        item(key = "footer_space_${pageKey.storageKey}") {
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }

        // Bottom Reader Pager Bar: Précédent | p. X / Y | Suivant
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onGoPrevious(captureCurrentScroll()) },
                        enabled = pdfPage > 1,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("prev_page_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = stringResource(R.string.courses_prev),
                            maxLines = 1
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showJumpDialog = true }
                            .testTag("jump_to_page_btn"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "p. $pdfPage / ${manuscript.totalPages}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${completedSet.size} lues",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = { onGoNext(captureCurrentScroll()) },
                        enabled = pdfPage < manuscript.totalPages,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("next_page_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.courses_next),
                            maxLines = 1
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // Quick Jump Dialog
    if (showJumpDialog) {
        var input by remember(pdfPage) { mutableStateOf(pdfPage.toString()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Aller à la page (1–${manuscript.totalPages})") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { raw -> input = raw.filter { it.isDigit() } },
                    label = { Text("Numéro de page PDF") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jump_page_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = input.toIntOrNull()?.coerceIn(1, manuscript.totalPages)
                        if (target != null) {
                            onJumpToPage(target, captureCurrentScroll())
                        }
                        showJumpDialog = false
                    },
                    modifier = Modifier.testTag("jump_page_confirm_btn")
                ) {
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

    // Reader Preferences ModalBottomSheet (Theme + Font size + Notation style + Notation model)
    if (showPrefsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPrefsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.courses_reader_prefs),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Theme selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.more_theme_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val themes = listOf(
                            Triple(AppThemeMode.LIGHT, R.string.theme_light, Icons.Default.LightMode),
                            Triple(AppThemeMode.DARK, R.string.theme_dark, Icons.Default.DarkMode),
                            Triple(AppThemeMode.SYSTEM, R.string.theme_system, Icons.Default.BrightnessAuto)
                        )
                        themes.forEach { (mode, labelRes, icon) ->
                            val selected = themeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSetThemeMode(mode) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("reader_theme_${mode.storageKey}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                // Font scale selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.courses_font_size_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val sizes = listOf(
                        0.9f to stringResource(R.string.courses_font_small),
                        1.0f to stringResource(R.string.courses_font_normal),
                        1.15f to stringResource(R.string.courses_font_large)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sizes.forEach { (scale, label) ->
                            val selected = kotlin.math.abs(navState.readerFontScale - scale) < 0.03f
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    navState.setFontScale(scale)
                                    onPersistProgress()
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("reader_font_${(scale * 100).toInt()}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                // Figure notation selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.more_notation_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val notations = listOf(
                        2 to "Sable ✦",
                        1 to "• / —",
                        0 to "Éléments"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        notations.forEach { (mode, label) ->
                            val selected = notationMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSetNotationMode(mode) },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("reader_notation_$mode"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                // Reference Notation Model selector (Sahel, Al-Qawl, Traditional Taskin)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_notation_model_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NotationModel.entries.forEach { model ->
                            val selected = notationModel == model
                            val shortLabel = when (model) {
                                NotationModel.SAHEL -> "Sahel"
                                NotationModel.AL_QAWL -> "Al-Qawl"
                                NotationModel.TRADITIONAL_TASKIN -> "Taskīn trad."
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { onSetNotationModel(model) },
                                label = {
                                    Text(
                                        text = shortLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("reader_notation_model_${model.storageKey}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAnnotationDialog && onAddAnnotation != null) {
        var excerpt by remember(pageKey) { mutableStateOf("") }
        var note by remember(pageKey) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAnnotationDialog = false },
            title = { Text("Ajouter une note — p. $pdfPage") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = excerpt,
                        onValueChange = { excerpt = it },
                        label = { Text("Extrait ou passage (optionnel)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Votre annotation personnelle") },
                        modifier = Modifier.fillMaxWidth().testTag("reader_note_input"),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddAnnotation(excerpt.trim(), note.trim())
                        showAnnotationDialog = false
                    },
                    enabled = excerpt.isNotBlank() || note.isNotBlank(),
                    modifier = Modifier.testTag("reader_note_save_btn")
                ) { Text("Enregistrer") }
            },
            dismissButton = {
                TextButton(onClick = { showAnnotationDialog = false }) { Text("Annuler") }
            }
        )
    }
}
