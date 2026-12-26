package com.aesoltec.khatamraml.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.khatamraml.R
import com.aesoltec.khatamraml.data.AppThemeMode
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.ui.AiViewModel

@Composable
fun MoreMenuScreen(
    viewModel: AiViewModel,
    onOpenDamirGuide: () -> Unit,
    onOpenKhatam: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenOracle: () -> Unit = { viewModel.openOracleSpace() },
    onOpenReferences: () -> Unit = { viewModel.openReferencesScreen() },
    onOpenSearch: () -> Unit = { viewModel.openSearchScreen() },
    onOpenFiguresDict: () -> Unit = { viewModel.openFiguresDictionary() },
    onOpenStudyStudio: () -> Unit = { viewModel.openStudyStudio() }
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val notationMode by viewModel.notationMode.collectAsStateWithLifecycle()
    val notationModel by viewModel.notationModel.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("more_menu_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Section 1: Outils spirituels
        item {
            MenuSectionBlock(title = stringResource(R.string.more_section_tools)) {
                MoreMenuRow(
                    icon = Icons.Default.Explore,
                    title = stringResource(R.string.more_damir_title),
                    subtitle = stringResource(R.string.more_damir_sub),
                    testTag = "more_item_damir_guide",
                    onClick = onOpenDamirGuide
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                MoreMenuRow(
                    icon = Icons.Default.AutoStories,
                    title = stringResource(R.string.more_khatam_title),
                    subtitle = stringResource(R.string.more_khatam_sub),
                    testTag = "more_item_khatam",
                    onClick = onOpenKhatam
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                MoreMenuRow(
                    icon = Icons.AutoMirrored.Filled.Chat,
                    title = stringResource(R.string.more_chat_title),
                    subtitle = stringResource(R.string.more_chat_sub),
                    testTag = "more_item_chat",
                    onClick = onOpenChat
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                MoreMenuRow(
                    icon = Icons.Default.Visibility,
                    title = stringResource(R.string.more_oracle_title),
                    subtitle = stringResource(R.string.more_oracle_sub),
                    testTag = "more_item_oracle",
                    onClick = onOpenOracle
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                MoreMenuRow(
                    icon = Icons.Default.GridView,
                    title = stringResource(R.string.more_references_title),
                    subtitle = stringResource(R.string.more_references_sub),
                    testTag = "more_item_references",
                    onClick = onOpenReferences
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                MoreMenuRow(
                    icon = Icons.Default.Search,
                    title = stringResource(R.string.more_search_title),
                    subtitle = stringResource(R.string.more_search_sub),
                    testTag = "more_item_search",
                    onClick = onOpenSearch
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                MoreMenuRow(
                    icon = Icons.Default.Style,
                    title = stringResource(R.string.more_figures_dict_title),
                    subtitle = stringResource(R.string.more_figures_dict_sub),
                    testTag = "more_item_figures_dict",
                    onClick = onOpenFiguresDict
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                MoreMenuRow(
                    icon = Icons.Default.Quiz,
                    title = stringResource(R.string.more_study_studio_title),
                    subtitle = stringResource(R.string.more_study_studio_sub),
                    testTag = "more_item_study_studio",
                    onClick = onOpenStudyStudio
                )
            }
        }

        // Section 2: Lecture & apparence
        item {
            MenuSectionBlock(title = stringResource(R.string.more_section_appearance)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.more_theme_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val themeOptions = listOf(
                            Triple(AppThemeMode.LIGHT, R.string.theme_light, Icons.Default.LightMode),
                            Triple(AppThemeMode.DARK, R.string.theme_dark, Icons.Default.DarkMode),
                            Triple(AppThemeMode.SYSTEM, R.string.theme_system, Icons.Default.BrightnessAuto)
                        )
                        themeOptions.forEach { (mode, labelRes, icon) ->
                            val selected = themeMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setThemeMode(mode) }
                                    .testTag("more_theme_${mode.storageKey}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = stringResource(R.string.more_notation_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val notations = listOf(
                        2 to "Sable Sahel",
                        1 to "Manuscrit",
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
                                onClick = { viewModel.setNotationMode(mode) },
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
                                    .testTag("more_notation_$mode"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = stringResource(R.string.settings_notation_model_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                onClick = { viewModel.setNotationModel(model) },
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
                                    .testTag("more_notation_model_${model.storageKey}"),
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

        // Section 3: Application
        item {
            MenuSectionBlock(title = stringResource(R.string.more_section_app)) {
                MoreMenuRow(
                    icon = Icons.Default.Settings,
                    title = stringResource(R.string.more_settings_title),
                    subtitle = stringResource(R.string.more_settings_sub),
                    testTag = "more_item_settings",
                    onClick = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun MenuSectionBlock(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(10.dp)
                    .size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
