package com.aesoltec.khatamraml

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aesoltec.khatamraml.data.AppThemeMode
import com.aesoltec.khatamraml.geomancy.LocalAlQawlBookData
import com.aesoltec.khatamraml.geomancy.LocalBulughBookData
import com.aesoltec.khatamraml.geomancy.LocalNotationModel
import com.aesoltec.khatamraml.ui.AiViewModel
import com.aesoltec.khatamraml.ui.MainDestination
import com.aesoltec.khatamraml.ui.MoreSubScreen
import com.aesoltec.khatamraml.ui.screens.ChatScreen
import com.aesoltec.khatamraml.ui.screens.DamirGuideScreen
import com.aesoltec.khatamraml.ui.screens.FiguresDictionaryScreen
import com.aesoltec.khatamraml.ui.screens.GeomanticThemeScreen
import com.aesoltec.khatamraml.ui.screens.GlobalSearchScreen
import com.aesoltec.khatamraml.ui.screens.KhatamScreen
import com.aesoltec.khatamraml.ui.screens.ManuscriptCourseScreen
import com.aesoltec.khatamraml.ui.screens.MoreMenuScreen
import com.aesoltec.khatamraml.ui.screens.OracleScreen
import com.aesoltec.khatamraml.ui.screens.RamlScreen
import com.aesoltec.khatamraml.ui.screens.ReferencesScreen
import com.aesoltec.khatamraml.ui.screens.SettingsScreen
import com.aesoltec.khatamraml.ui.screens.StudyStudioScreen
import com.aesoltec.khatamraml.ui.theme.MyApplicationTheme

private data class NavDestinationSpec(
    val destination: MainDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PRIMARY_DESTINATIONS = listOf(
    NavDestinationSpec(
        destination = MainDestination.COURS,
        labelRes = R.string.nav_cours,
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_dest_cours"
    ),
    NavDestinationSpec(
        destination = MainDestination.RAML,
        labelRes = R.string.nav_raml,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_dest_raml"
    ),
    NavDestinationSpec(
        destination = MainDestination.ORACLE,
        labelRes = R.string.nav_oracle,
        selectedIcon = Icons.Filled.Visibility,
        unselectedIcon = Icons.Outlined.Visibility,
        testTag = "nav_dest_oracle"
    ),
    NavDestinationSpec(
        destination = MainDestination.TAKHT,
        labelRes = R.string.nav_themes,
        selectedIcon = Icons.Filled.GridView,
        unselectedIcon = Icons.Outlined.GridView,
        testTag = "nav_dest_takht"
    ),
    NavDestinationSpec(
        destination = MainDestination.MORE,
        labelRes = R.string.nav_more,
        selectedIcon = Icons.Filled.Apps,
        unselectedIcon = Icons.Outlined.Apps,
        testTag = "nav_dest_more"
    )
)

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
            AppRootContent(viewModel = aiViewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRootContent(viewModel: AiViewModel) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val notationModel by viewModel.notationModel.collectAsStateWithLifecycle()
    val alQawlBookData by viewModel.alQawlBookData.collectAsStateWithLifecycle()
    val bulughBookData by viewModel.bulughBookData.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    CompositionLocalProvider(
        LocalNotationModel provides notationModel,
        LocalAlQawlBookData provides alQawlBookData,
        LocalBulughBookData provides bulughBookData
    ) {
    MyApplicationTheme(darkTheme = useDarkTheme) {
        val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
        val moreSubScreen by viewModel.moreSubScreen.collectAsStateWithLifecycle()
        var showThemeMenu by remember { mutableStateOf(false) }

        val inMoreSubScreen = currentDestination == MainDestination.MORE &&
            moreSubScreen != MoreSubScreen.NONE

        BackHandler(enabled = inMoreSubScreen) {
            viewModel.openMoreSubScreen(MoreSubScreen.NONE)
        }

        val topBarTitle = if (inMoreSubScreen) {
            when (moreSubScreen) {
                MoreSubScreen.DAMIR_GUIDE -> stringResource(R.string.topbar_damir)
                MoreSubScreen.REFERENCES -> stringResource(R.string.topbar_references)
                MoreSubScreen.SEARCH -> stringResource(R.string.topbar_search)
                MoreSubScreen.FIGURES_DICT -> stringResource(R.string.topbar_figures_dict)
                MoreSubScreen.STUDY_STUDIO -> stringResource(R.string.topbar_study_studio)
                MoreSubScreen.KHATAM -> stringResource(R.string.topbar_khatam)
                MoreSubScreen.CHAT -> stringResource(R.string.topbar_chat)
                MoreSubScreen.SETTINGS -> stringResource(R.string.settings_title)
                MoreSubScreen.NONE -> stringResource(R.string.topbar_more)
            }
        } else {
            when (currentDestination) {
                MainDestination.COURS -> stringResource(R.string.topbar_cours)
                MainDestination.RAML -> stringResource(R.string.topbar_raml)
                MainDestination.ORACLE -> stringResource(R.string.topbar_oracle)
                MainDestination.TAKHT -> stringResource(R.string.topbar_themes)
                MainDestination.MORE -> stringResource(R.string.topbar_more)
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = topBarTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        if (inMoreSubScreen) {
                            IconButton(
                                onClick = { viewModel.openMoreSubScreen(MoreSubScreen.NONE) },
                                modifier = Modifier.testTag("more_sub_back_btn")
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
                        Box {
                            IconButton(
                                onClick = { showThemeMenu = true },
                                modifier = Modifier.testTag("topbar_theme_menu_btn")
                            ) {
                                Icon(
                                    imageVector = when (themeMode) {
                                        AppThemeMode.LIGHT -> Icons.Default.LightMode
                                        AppThemeMode.DARK -> Icons.Default.DarkMode
                                        AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                    },
                                    contentDescription = stringResource(R.string.theme_menu_desc),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            DropdownMenu(
                                expanded = showThemeMenu,
                                onDismissRequest = { showThemeMenu = false }
                            ) {
                                val options = listOf(
                                    Triple(AppThemeMode.LIGHT, R.string.theme_light, Icons.Default.LightMode),
                                    Triple(AppThemeMode.DARK, R.string.theme_dark, Icons.Default.DarkMode),
                                    Triple(AppThemeMode.SYSTEM, R.string.theme_system, Icons.Default.BrightnessAuto)
                                )
                                options.forEach { (mode, labelRes, icon) ->
                                    val selected = themeMode == mode
                                    DropdownMenuItem(
                                        text = { Text(stringResource(labelRes)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            viewModel.setThemeMode(mode)
                                            showThemeMenu = false
                                        },
                                        modifier = Modifier.testTag("theme_menu_item_${mode.storageKey}")
                                    )
                                }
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
                if (!inMoreSubScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        PRIMARY_DESTINATIONS.forEach { spec ->
                            val selected = currentDestination == spec.destination
                            val label = stringResource(spec.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(spec.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag(spec.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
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
                    .padding(innerPadding),
                color = MaterialTheme.colorScheme.background
            ) {
                when (currentDestination) {
                    MainDestination.COURS -> ManuscriptCourseScreen(viewModel)
                    MainDestination.RAML -> RamlScreen(viewModel)
                    MainDestination.ORACLE -> OracleScreen(viewModel)
                    MainDestination.TAKHT -> GeomanticThemeScreen(viewModel)
                    MainDestination.MORE -> when (moreSubScreen) {
                        MoreSubScreen.NONE -> MoreMenuScreen(
                            viewModel = viewModel,
                            onOpenOracle = { viewModel.openOracleSpace() },
                            onOpenReferences = { viewModel.openMoreSubScreen(MoreSubScreen.REFERENCES) },
                            onOpenDamirGuide = { viewModel.openMoreSubScreen(MoreSubScreen.DAMIR_GUIDE) },
                            onOpenKhatam = { viewModel.openMoreSubScreen(MoreSubScreen.KHATAM) },
                            onOpenChat = { viewModel.openMoreSubScreen(MoreSubScreen.CHAT) },
                            onOpenSettings = { viewModel.openMoreSubScreen(MoreSubScreen.SETTINGS) }
                        )
                        MoreSubScreen.DAMIR_GUIDE -> DamirGuideScreen(viewModel)
                        MoreSubScreen.REFERENCES -> ReferencesScreen(viewModel)
                        MoreSubScreen.SEARCH -> GlobalSearchScreen(viewModel)
                        MoreSubScreen.FIGURES_DICT -> FiguresDictionaryScreen(viewModel)
                        MoreSubScreen.STUDY_STUDIO -> StudyStudioScreen(viewModel)
                        MoreSubScreen.KHATAM -> KhatamScreen(viewModel)
                        MoreSubScreen.CHAT -> ChatScreen(viewModel)
                        MoreSubScreen.SETTINGS -> SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
    }
}
