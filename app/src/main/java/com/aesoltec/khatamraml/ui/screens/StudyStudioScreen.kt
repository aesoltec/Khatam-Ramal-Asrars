package com.aesoltec.khatamraml.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.ui.AiViewModel

@Composable
fun StudyStudioScreen(
    viewModel: AiViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Flashcards, 1 = Favoris, 2 = Notes
    val flashcards by viewModel.flashcards.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val annotations by viewModel.allAnnotations.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("study_studio_screen")
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Cartes (${flashcards.size})") },
                icon = { Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Favoris (${bookmarks.size})") },
                icon = { Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Notes (${annotations.size})") },
                icon = { Icon(Icons.Default.NoteAlt, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        when (selectedTab) {
            0 -> FlashcardTrainerPane(
                flashcards = flashcards,
                onReview = { card, q -> viewModel.reviewFlashcard(card, q) }
            )
            1 -> BookmarksPane(
                bookmarks = bookmarks,
                onOpen = { bm ->
                    if (bm.itemType == "PAGE" && bm.manuscriptId.isNotBlank()) {
                        runCatching { ManuscriptId.valueOf(bm.manuscriptId) }.getOrNull()?.let { ms ->
                            viewModel.openCourseReference(ms, bm.pdfPage)
                        }
                    } else if (bm.itemType == "FIGURE") {
                        viewModel.openFiguresDictionary()
                    }
                },
                onDelete = { id -> viewModel.deleteBookmark(id) }
            )
            2 -> AnnotationsPane(
                annotations = annotations,
                onOpen = { ann ->
                    runCatching { ManuscriptId.valueOf(ann.manuscriptId) }.getOrNull()?.let { ms ->
                        viewModel.openCourseReference(ms, ann.pdfPage)
                    }
                },
                onDelete = { id -> viewModel.deleteAnnotation(id) }
            )
        }
    }
}

@Composable
private fun FlashcardTrainerPane(
    flashcards: List<com.aesoltec.khatamraml.data.db.FlashcardEntity>,
    onReview: (com.aesoltec.khatamraml.data.db.FlashcardEntity, Int) -> Unit
) {
    var revealed by remember { mutableStateOf(false) }
    var cardCursor by remember { mutableIntStateOf(0) }
    val now = System.currentTimeMillis()
    val dueCards = remember(flashcards) {
        val due = flashcards.filter { it.nextReviewMs <= now }
        due.ifEmpty { flashcards }
    }
    val currentCard = dueCards.getOrNull(cardCursor % dueCards.size.coerceAtLeast(1))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (currentCard == null) {
            Text(
                "Aucune carte de révision disponible pour le moment.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Répétition espacée · ${currentCard.category}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${dueCards.size} à réviser",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable { revealed = !revealed }
                .testTag("flashcard_active_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = currentCard.prompt,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(20.dp))
                if (revealed) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = currentCard.answer,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Source : ${currentCard.sourceRef}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Touchez la carte pour révéler la réponse",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!revealed) {
            Button(
                onClick = { revealed = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("flashcard_reveal_btn")
            ) {
                Text("Révéler la réponse")
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onReview(currentCard, 1)
                        revealed = false
                        cardCursor++
                    },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                ) { Text("À revoir") }
                FilledTonalButton(
                    onClick = {
                        onReview(currentCard, 3)
                        revealed = false
                        cardCursor++
                    },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                ) { Text("Difficile") }
                Button(
                    onClick = {
                        onReview(currentCard, 5)
                        revealed = false
                        cardCursor++
                    },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                ) { Text("Acquis") }
            }
        }
    }
}

@Composable
private fun BookmarksPane(
    bookmarks: List<com.aesoltec.khatamraml.data.db.BookmarkEntity>,
    onOpen: (com.aesoltec.khatamraml.data.db.BookmarkEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    if (bookmarks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "Aucun favori enregistré. Utilisez l'icône signet dans la Recherche, le Dictionnaire des figures ou le Lecteur de cours.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(bookmarks, key = { it.id }) { bm ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(bm) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bm.titleFr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${bm.itemType} • ${bm.subtitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDelete(bm.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Supprimer ce favori")
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnotationsPane(
    annotations: List<com.aesoltec.khatamraml.data.db.CourseAnnotationEntity>,
    onOpen: (com.aesoltec.khatamraml.data.db.CourseAnnotationEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    if (annotations.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "Aucune note d'étude pour le moment. Ouvrez une page dans la Bibliothèque et touchez l'icône Note.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(annotations, key = { it.id }) { ann ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(ann) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "${ann.manuscriptId} · p. ${ann.printedPage.ifBlank { ann.pdfPage.toString() }}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (ann.highlightText.isNotBlank()) {
                            Text("« ${ann.highlightText} »", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (ann.noteText.isNotBlank()) {
                            Text(ann.noteText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { onDelete(ann.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Supprimer cette note")
                    }
                }
            }
        }
    }
}
