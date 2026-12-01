package io.appfactory.chromatruelab.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.chromatruelab.AppContainer
import io.appfactory.chromatruelab.SharedImageSignal
import io.appfactory.chromatruelab.ui.screens.boards.BoardsScreen
import io.appfactory.chromatruelab.ui.screens.boards.BoardsViewModel
import io.appfactory.chromatruelab.ui.screens.inspector.InspectorScreen
import io.appfactory.chromatruelab.ui.screens.inspector.InspectorViewModel
import io.appfactory.chromatruelab.ui.screens.settings.SettingsScreen
import io.appfactory.chromatruelab.ui.screens.settings.SettingsViewModel
import io.appfactory.chromatruelab.ui.screens.studio.StudioScreen
import io.appfactory.chromatruelab.ui.screens.studio.StudioViewModel
import io.appfactory.chromatruelab.ui.theme.ChromaTrueTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun ChromaTrueApp(
    container: AppContainer,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    launchModeSignal: StateFlow<String?> = MutableStateFlow(null),
    sharedImageSignal: StateFlow<SharedImageSignal?> = MutableStateFlow(null),
    onConsumeLaunchIntent: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settingsViewModel: SettingsViewModel =
        viewModel(factory = SettingsViewModel.Factory(context, container))
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    ChromaTrueTheme(dynamicColor = settingsState.settings.dynamicColorEnabled) {
        val studioViewModel: StudioViewModel = viewModel(factory = StudioViewModel.Factory(context, container))
        val inspectorViewModel: InspectorViewModel = viewModel(factory = InspectorViewModel.Factory(container))
        val boardsViewModel: BoardsViewModel = viewModel(factory = BoardsViewModel.Factory(context, container))
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        val isWide = widthSizeClass != WindowWidthSizeClass.Compact

        LaunchIntentBridge(
            launchModeSignal = launchModeSignal,
            sharedImageSignal = sharedImageSignal,
            studioViewModel = studioViewModel,
            navController = navController,
            onConsumeLaunchIntent = onConsumeLaunchIntent,
        )

        AppShellScaffold(
            navController = navController,
            isWide = isWide,
            snackbarHostState = snackbarHostState,
            studioViewModel = studioViewModel,
            inspectorViewModel = inspectorViewModel,
            boardsViewModel = boardsViewModel,
            settingsViewModel = settingsViewModel,
            modifier = modifier,
        )
    }
}

@Composable
private fun LaunchIntentBridge(
    launchModeSignal: StateFlow<String?>,
    sharedImageSignal: StateFlow<SharedImageSignal?>,
    studioViewModel: StudioViewModel,
    navController: NavHostController,
    onConsumeLaunchIntent: () -> Unit,
) {
    val launchMode by launchModeSignal.collectAsStateWithLifecycle()
    val sharedPayload by sharedImageSignal.collectAsStateWithLifecycle()

    LaunchedEffect(launchMode, sharedPayload) {
        var handled = false
        if (!launchMode.isNullOrBlank()) {
            studioViewModel.applyQuickLaunchMode(launchMode)
            navController.navigate(ChromaDestination.STUDIO.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
            }
            handled = true
        }
        sharedPayload?.let { payload ->
            studioViewModel.loadPhotoFromUri(payload.uri)
            navController.navigate(ChromaDestination.STUDIO.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
            }
            handled = true
        }
        if (handled) onConsumeLaunchIntent()
    }
}

@Composable
private fun AppShellScaffold(
    navController: NavHostController,
    isWide: Boolean,
    snackbarHostState: SnackbarHostState,
    studioViewModel: StudioViewModel,
    inspectorViewModel: InspectorViewModel,
    boardsViewModel: BoardsViewModel,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ChromaDestination.STUDIO.route
    val navigateToTab: (ChromaDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val scaffoldInsets =
        if (isWide) {
            WindowInsets.safeDrawing
        } else {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
        }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = scaffoldInsets,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!isWide) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    ChromaDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = { navigateToTab(dest) },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            label = { Text(dest.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            if (isWide) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    windowInsets = WindowInsets(0),
                ) {
                    ChromaDestination.entries.forEach { dest ->
                        NavigationRailItem(
                            selected = currentRoute == dest.route,
                            onClick = { navigateToTab(dest) },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            label = { Text(dest.label) },
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                ChromaNavHost(
                    navController = navController,
                    isWide = isWide,
                    snackbarHostState = snackbarHostState,
                    studioViewModel = studioViewModel,
                    inspectorViewModel = inspectorViewModel,
                    boardsViewModel = boardsViewModel,
                    settingsViewModel = settingsViewModel,
                    navigateToTab = navigateToTab,
                )
            }
        }
    }
}

@Composable
private fun ChromaNavHost(
    navController: NavHostController,
    isWide: Boolean,
    snackbarHostState: SnackbarHostState,
    studioViewModel: StudioViewModel,
    inspectorViewModel: InspectorViewModel,
    boardsViewModel: BoardsViewModel,
    settingsViewModel: SettingsViewModel,
    navigateToTab: (ChromaDestination) -> Unit,
) {
    NavHost(navController = navController, startDestination = ChromaDestination.STUDIO.route) {
        composable(ChromaDestination.STUDIO.route) {
            StudioScreen(
                viewModel = studioViewModel,
                isWideLayout = isWide,
                snackbarHostState = snackbarHostState,
                onNavigateToInspector = { navigateToTab(ChromaDestination.INSPECTOR) },
            )
        }
        composable(ChromaDestination.INSPECTOR.route) {
            InspectorScreen(
                viewModel = inspectorViewModel,
                isWideLayout = isWide,
                snackbarHostState = snackbarHostState,
            )
        }
        composable(ChromaDestination.BOARDS.route) {
            BoardsScreen(
                viewModel = boardsViewModel,
                snackbarHostState = snackbarHostState,
                onInspectSwatch = { navigateToTab(ChromaDestination.INSPECTOR) },
            )
        }
        composable(ChromaDestination.SETTINGS.route) {
            SettingsScreen(
                viewModel = settingsViewModel,
                snackbarHostState = snackbarHostState,
            )
        }
    }
}
