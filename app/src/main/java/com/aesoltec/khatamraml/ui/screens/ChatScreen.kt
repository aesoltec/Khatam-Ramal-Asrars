package com.aesoltec.khatamraml.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.khatamraml.R
import com.aesoltec.khatamraml.ui.AiViewModel
import com.aesoltec.khatamraml.ui.ChatMessage
import com.aesoltec.khatamraml.ui.UiState
import com.aesoltec.khatamraml.ui.theme.SahelCrimson
import com.aesoltec.khatamraml.ui.theme.SahelGoldRim
import com.aesoltec.khatamraml.ui.theme.SahelSandOchre

private data class DomainPersona(val shortLabel: String, val fullName: String)

private val domainPersonas = listOf(
    DomainPersona("Raml", "Maître Raml (علم الرمل)"),
    DomainPersona("Khatam", "Savant Khatam (الأوفاق)"),
    DomainPersona("Fātiḥa", "Guide Fātiḥa & Zikr"),
    DomainPersona("Abjad", "Lettres & Abjad (الحروف)"),
    DomainPersona("Manuscrits", "Pédagogue Manuscrits")
)

@Composable
fun ChatScreen(viewModel: AiViewModel) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val activeTheme by viewModel.activeShieldTheme.collectAsStateWithLifecycle()
    val includeCast by viewModel.includeCastInChat.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var selectedPersonaIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Domain-authentic personas bar + clear button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedPersonaIdx,
                edgePadding = 0.dp,
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background
            ) {
                domainPersonas.forEachIndexed { idx, persona ->
                    Tab(
                        selected = selectedPersonaIdx == idx,
                        onClick = {
                            selectedPersonaIdx = idx
                            viewModel.setPersona(persona.fullName)
                        },
                        modifier = Modifier.testTag("chat_persona_$idx"),
                        text = {
                            Text(
                                text = persona.shortLabel,
                                maxLines = 1,
                                fontWeight = if (selectedPersonaIdx == idx) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }
            IconButton(
                onClick = { viewModel.clearChat() },
                modifier = Modifier.testTag("chat_clear_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.chat_clear_desc),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Chat Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                if (message.text.isNotBlank()) {
                    ChatBubble(message = message)
                }
            }
            if (chatState is UiState.Loading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.4f)),
                            modifier = Modifier.padding(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = SahelCrimson
                                )
                                Text(
                                    text = stringResource(R.string.chat_thinking),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Error display
        if (chatState is UiState.Error) {
            Text(
                text = (chatState as UiState.Error).message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Toggleable active Raml cast context pill
        val judgeFig = activeTheme.houses.getOrNull(14)
        FilterChip(
            selected = includeCast,
            onClick = { viewModel.setIncludeCastInChat(!includeCast) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = {
                val suffix = if (judgeFig != null) " (M15 : ${judgeFig.nameFr})" else ""
                Text(
                    text = stringResource(R.string.chat_include_cast) + suffix,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium
                )
            },
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("chat_include_cast_chip")
        )

        // Input Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(stringResource(R.string.chat_placeholder)) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input"),
                shape = RoundedCornerShape(22.dp),
                maxLines = 4
            )

            FilledIconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        viewModel.sendMessage(inputText)
                        inputText = ""
                    }
                },
                enabled = inputText.isNotBlank() && chatState !is UiState.Loading,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_btn"),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = SahelCrimson,
                    contentColor = SahelGoldRim
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.chat_send_desc)
                )
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.isUser
    val backgroundColor = if (isUser) {
        SahelCrimson
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (isUser) {
        SahelGoldRim
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = backgroundColor,
            border = if (isUser) null else BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.35f)),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Text(
                text = message.text,
                color = contentColor,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
