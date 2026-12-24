package com.aesoltec.khatamraml.ui.courses

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aesoltec.khatamraml.R
import com.aesoltec.khatamraml.data.CourseAssetRepository
import com.aesoltec.khatamraml.data.ManuscriptCatalog
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.data.TocSection

@Composable
fun CourseTocView(
    manuscript: ManuscriptId,
    navState: CourseNavigationState,
    onBackToLibrary: () -> Unit,
    onSelectPage: (Int) -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sections = remember(manuscript) {
        ManuscriptCatalog.tocByManuscript[manuscript].orEmpty()
    }
    val pagesMeta = remember(context, manuscript) {
        CourseAssetRepository.getAllPagesMeta(context, manuscript)
    }
    val lastPage = navState.lastPageFor(manuscript)
    val completedSet = navState.completedPagesFor(manuscript)
    val progressFraction = navState.progressFraction(manuscript)

    var tocQuery by remember(manuscript) { mutableStateOf("") }

    // By default, only the chapter containing the current resume page is expanded.
    val expandedChapters = remember(manuscript) {
        val activeSec = sections.firstOrNull { lastPage in it.startPage..it.endPage } ?: sections.firstOrNull()
        mutableStateMapOf<Int, Boolean>().apply {
            if (activeSec != null) put(activeSec.startPage, true)
        }
    }

    val filteredSections = remember(sections, pagesMeta, tocQuery) {
        val q = tocQuery.trim().lowercase()
        if (q.isEmpty()) {
            sections.map { sec -> sec to (sec.startPage..sec.endPage).toList() }
        } else {
            sections.mapNotNull { sec ->
                val secMatches = sec.frenchTitle.lowercase().contains(q) ||
                    sec.arabicTitle.lowercase().contains(q)
                val matchingPages = (sec.startPage..sec.endPage).filter { pageNum ->
                    if (secMatches) {
                        true
                    } else {
                        val meta = pagesMeta[pageNum]
                        pageNum.toString() == q ||
                            meta?.frenchTitle?.lowercase()?.contains(q) == true ||
                            meta?.arabicTitle?.lowercase()?.contains(q) == true
                    }
                }
                if (matchingPages.isNotEmpty()) sec to matchingPages else null
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Sub-header row: Back to library + book label
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackToLibrary,
                    modifier = Modifier.testTag("toc_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.nav_back),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.courses_toc_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = manuscript.titleFr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("course_toc_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Level 1: Book Summary Header
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = manuscript.titleFr,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = manuscript.titleAr,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = manuscript.authorAndEdition,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )

                        Spacer(Modifier.height(2.dp))
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${completedSet.size} / ${manuscript.totalPages} pages lues",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${sections.size} chapitres",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }

                        Button(
                            onClick = onResume,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("toc_resume_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = stringResource(R.string.courses_resume_page, lastPage))
                        }
                    }
                }
            }

            // TOC Search
            item {
                OutlinedTextField(
                    value = tocQuery,
                    onValueChange = { tocQuery = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.courses_toc_search_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (tocQuery.isNotEmpty()) {
                            IconButton(onClick = { tocQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.action_clear)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toc_search_input")
                )
            }

            // Level 2: Collapsible Chapters → Level 3: Pages
            items(filteredSections, key = { (sec, _) -> sec.startPage }) { (sec, pageNumbers) ->
                val isExpanded = tocQuery.isNotBlank() || (expandedChapters[sec.startPage] == true)
                val isCurrentChapter = lastPage in sec.startPage..sec.endPage
                val chapterReadCount = (sec.startPage..sec.endPage).count { it in completedSet }
                val chapterTotal = (sec.endPage - sec.startPage + 1).coerceAtLeast(1)

                TocChapterCard(
                    section = sec,
                    pageNumbers = pageNumbers,
                    pagesMeta = pagesMeta,
                    isExpanded = isExpanded,
                    isCurrentChapter = isCurrentChapter,
                    activePage = lastPage,
                    completedSet = completedSet,
                    chapterReadCount = chapterReadCount,
                    chapterTotal = chapterTotal,
                    onToggleExpand = {
                        expandedChapters[sec.startPage] = !isExpanded
                    },
                    onSelectPage = onSelectPage
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun TocChapterCard(
    section: TocSection,
    pageNumbers: List<Int>,
    pagesMeta: Map<Int, com.aesoltec.khatamraml.data.CoursePageMeta>,
    isExpanded: Boolean,
    isCurrentChapter: Boolean,
    activePage: Int,
    completedSet: Set<Int>,
    chapterReadCount: Int,
    chapterTotal: Int,
    onToggleExpand: () -> Unit,
    onSelectPage: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (isCurrentChapter) 1.5.dp else 1.dp,
            color = if (isCurrentChapter) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Chapter header row (clickable to expand/collapse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("toc_chapter_toggle_${section.startPage}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = section.frenchTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrentChapter) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = section.arabicTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            if (section.startPage == section.endPage) {
                                append("p. ${section.startPage}")
                            } else {
                                append("pp. ${section.startPage}–${section.endPage}")
                            }
                            append(" • $chapterReadCount/$chapterTotal lues")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) {
                        stringResource(R.string.courses_collapse_chapter)
                    } else {
                        stringResource(R.string.courses_expand_chapter)
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Collapsible Level 3: Pages
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    pageNumbers.forEach { pageNum ->
                        val meta = pagesMeta[pageNum]
                        val isRead = pageNum in completedSet
                        val isCurrent = pageNum == activePage
                        val pageLabel = meta?.frenchTitle?.takeIf { it.isNotBlank() }
                            ?: "Page $pageNum"

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectPage(pageNum) }
                                .testTag("toc_page_item_$pageNum"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRead) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.RadioButtonUnchecked
                                    },
                                    contentDescription = if (isRead) "Page lue" else "Page non lue",
                                    tint = if (isRead) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pageLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    meta?.arabicTitle?.takeIf { it.isNotBlank() }?.let { ar ->
                                        Text(
                                            text = ar,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = "p.$pageNum",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
