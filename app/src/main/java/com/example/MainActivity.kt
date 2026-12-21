package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AiViewModel
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.GeomanticThemeScreen
import com.example.ui.screens.KhatamScreen
import com.example.ui.screens.ManuscriptCourseScreen
import com.example.ui.screens.RamalScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // CRITICAL: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val aiViewModel: AiViewModel = viewModel()
                val selectedTab by aiViewModel.activeTab.collectAsState()

                val items = listOf(
                    Triple("Chat", Icons.AutoMirrored.Filled.Chat, 0),
                    Triple("Khatam", Icons.Default.AutoStories, 1),
                    Triple("Ramal", Icons.Default.Psychology, 2),
                    Triple("Thèmes", Icons.Default.GridOn, 3),
                    Triple("Cours", Icons.Default.MenuBook, 4),
                    Triple("Settings", Icons.Default.Settings, 5)
                )

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            items.forEach { (title, icon, index) ->
                                NavigationBarItem(
                                    icon = { Icon(icon, contentDescription = title) },
                                    label = { Text(title) },
                                    selected = selectedTab == index,
                                    onClick = { aiViewModel.setActiveTab(index) },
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
                ) { innerPadding ->
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (selectedTab) {
                            0 -> ChatScreen(aiViewModel)
                            1 -> KhatamScreen(aiViewModel)
                            2 -> RamalScreen(aiViewModel)
                            3 -> GeomanticThemeScreen(aiViewModel)
                            4 -> ManuscriptCourseScreen(aiViewModel)
                            5 -> SettingsScreen()
                        }
                    }
                }
            }
        }
    }
}
