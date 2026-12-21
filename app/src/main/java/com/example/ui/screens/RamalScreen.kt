package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AiViewModel
import com.example.ui.UiState
import com.example.ui.components.GeomanticFigureGlyph
import com.example.ui.components.SahelianChevronBorder
import com.example.ui.theme.SahelCrimson
import com.example.ui.theme.SahelGoldRim
import com.example.ui.theme.SahelSandOchre

private val quickRamalTopics = listOf(
    "Voyage" to "Quel est le présage concernant mon prochain voyage ?",
    "Commerce & Rizq" to "Comment évoluera mon commerce et mon ouverture financière (Rizq) ?",
    "Santé" to "Quelle indication donnent les maisons géomantiques sur la santé et le rétablissement ?",
    "Mariage" to "Quelle est l'issue d'un projet de mariage ou d'union ?",
    "Procès / Dispute" to "Comment se terminera ce différend ou cette affaire juridique ?",
    "Nouvelle cachée" to "Quelle vérité cachée se révèle dans les Témoins et le Juge (M13–M15) ?"
)

@Composable
fun RamalScreen(viewModel: AiViewModel) {
    val ramalState by viewModel.ramalState.collectAsStateWithLifecycle()
    val activeTheme by viewModel.activeShieldTheme.collectAsStateWithLifecycle()
    val notationMode by viewModel.notationMode.collectAsStateWithLifecycle()
    var questionInput by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // En-tête Ilm al-Ramal
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SahelCrimson,
                border = BorderStroke(1.2.dp, SahelGoldRim),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        tint = SahelGoldRim,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ilm al-Ramal (علم الرمل)",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Consultation géomantique • 16 Maisons & Traités classiques",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SahelianChevronBorder(
            height = 10.dp,
            color = SahelGoldRim,
            tintBg = SahelCrimson,
            modifier = Modifier.clip(RoundedCornerShape(4.dp))
        )

        // Carte raccourci vers le Takht interactif à 16 Maisons
        val judgeFigure = activeTheme.houses.getOrNull(14)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { viewModel.setActiveTab(3) }
                .testTag("ramal_open_takht_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.2.dp, SahelSandOchre)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (judgeFigure != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.7f)),
                        modifier = Modifier.size(width = 48.dp, height = 56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                            GeomanticFigureGlyph(
                                rows = judgeFigure.rows,
                                notationMode = notationMode,
                                dotRadiusDp = 2.8.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = null,
                        tint = SahelCrimson,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Ouvrir le Takht interactif à 16 Maisons",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Thème actif : ${activeTheme.titleFr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (judgeFigure != null) {
                        Text(
                            text = "Juge (M15) : ${judgeFigure.nameAr} • ${judgeFigure.nameFr}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SahelCrimson
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Aller au Takht",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Thèmes de questions rapides
        Text(
            text = "Questions rapides",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickRamalTopics) { (chipLabel, promptText) ->
                SuggestionChip(
                    onClick = { questionInput = promptText },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ramal_topic_$chipLabel"),
                    label = { Text(chipLabel, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                )
            }
        }

        // Champ de saisie
        OutlinedTextField(
            value = questionInput,
            onValueChange = { questionInput = it },
            label = { Text("Posez votre question géomantique") },
            placeholder = { Text("Ex: Quel est l'avenir de mon voyage ou de mon commerce ?") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ramal_question_input"),
            shape = RoundedCornerShape(14.dp),
            minLines = 3
        )

        Button(
            onClick = {
                if (questionInput.isNotBlank()) {
                    viewModel.consultRamal(questionInput)
                }
            },
            enabled = ramalState !is UiState.Loading && questionInput.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("ramal_consult_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SahelCrimson,
                contentColor = SahelGoldRim
            )
        ) {
            Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Consulter les Maisons du Ramal",
                fontWeight = FontWeight.Bold
            )
        }

        // Résultat
        when (val state = ramalState) {
            is UiState.Loading -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, SahelSandOchre)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = SahelCrimson)
                        Text(
                            text = "Analyse des 16 Maisons et des figures indicatrices...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            is UiState.Success -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, SahelSandOchre),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Interprétation Géomantique & Asrars",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = state.result,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp
                        )
                    }
                }
            }
            is UiState.Error -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(
                            onClick = { if (questionInput.isNotBlank()) viewModel.consultRamal(questionInput) },
                            modifier = Modifier
                                .align(Alignment.End)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Réessayer")
                        }
                    }
                }
            }
            else -> {}
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
