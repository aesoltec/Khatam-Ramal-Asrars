package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppThemeMode
import com.example.ui.AiViewModel
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.GeomanticThemeScreen
import com.example.ui.screens.KhatamScreen
import com.example.ui.screens.ManuscriptCourseScreen
import com.example.ui.screens.RamalScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val aiViewModel: AiViewModel = viewModel()
            LaunchedEffect(Unit) {
                aiViewModel.initStorage(applicationContext)
            }

            val themeMode by aiViewModel.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            MyApplicationTheme(darkTheme = useDarkTheme) {
                val selectedTab by aiViewModel.activeTab.collectAsStateWithLifecycle()
                var showSettings by remember { mutableStateOf(false) }

                BackHandler(enabled = showSettings) {
                    showSettings = false
                }

                val items = listOf(
                    Triple(stringResource(R.string.nav_chat), Icons.AutoMirrored.Filled.Chat, 0),
                    Triple(stringResource(R.string.nav_khatam), Icons.Default.AutoStories, 1),
                    Triple(stringResource(R.string.nav_ramal), Icons.Default.Psychology, 2),
                    Triple(stringResource(R.string.nav_themes), Icons.Default.GridOn, 3),
                    Triple(stringResource(R.string.nav_cours), Icons.Default.MenuBook, 4)
                )

                val topBarTitle = if (showSettings) {
                    stringResource(R.string.settings_title)
                } else {
                    when (selectedTab) {
                        0 -> stringResource(R.string.topbar_chat)
                        1 -> stringResource(R.string.topbar_khatam)
                        2 -> stringResource(R.string.topbar_ramal)
                        3 -> stringResource(R.string.topbar_themes)
                        else -> stringResource(R.string.topbar_cours)
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = topBarTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            },
                            navigationIcon = {
                                if (showSettings) {
                                    IconButton(
                                        onClick = { showSettings = false },
                                        modifier = Modifier.testTag("settings_back_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(R.string.nav_back),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            actions = {
                                if (!showSettings) {
                                    IconButton(
                                        onClick = { showSettings = true },
                                        modifier = Modifier.testTag("topbar_settings_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = stringResource(R.string.nav_settings),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    },
                    bottomBar = {
                        if (!showSettings) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ) {
                                items.forEach { (title, icon, index) ->
                                    NavigationBarItem(
                                        icon = { Icon(icon, contentDescription = title) },
                                        label = { Text(title, maxLines = 1) },
                                        selected = selectedTab == index,
                                        onClick = { aiViewModel.setActiveTab(index) },
                                        modifier = Modifier.testTag("nav_tab_$index"),
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showSettings) {
                            SettingsScreen(viewModel = aiViewModel)
                        } else {
                            when (selectedTab) {
                                0 -> ChatScreen(aiViewModel)
                                1 -> KhatamScreen(aiViewModel)
                                2 -> RamalScreen(aiViewModel)
                                3 -> GeomanticThemeScreen(aiViewModel)
                                4 -> ManuscriptCourseScreen(aiViewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
