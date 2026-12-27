package io.appfactory.chromatruelab.ui

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.chromatruelab.AppContainer
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.SharedImageSignal
import io.appfactory.chromatruelab.domain.model.AppThemeMode
import io.appfactory.chromatruelab.ui.screens.auth.AuthMode
import io.appfactory.chromatruelab.ui.screens.auth.AuthScreen
import io.appfactory.chromatruelab.ui.screens.auth.AuthViewModel
import io.appfactory.chromatruelab.ui.screens.boards.BoardsScreen
import io.appfactory.chromatruelab.ui.screens.boards.BoardsViewModel
import io.appfactory.chromatruelab.ui.screens.inspector.InspectorScreen
import io.appfactory.chromatruelab.ui.screens.inspector.InspectorViewModel
import io.appfactory.chromatruelab.ui.screens.settings.SettingsScreen
import io.appfactory.chromatruelab.ui.screens.settings.SettingsViewModel
import io.appfactory.chromatruelab.ui.screens.studio.StudioScreen
import io.appfactory.chromatruelab.ui.screens.studio.StudioViewModel
import io.appfactory.chromatruelab.ui.screens.subscription.SubscriptionScreen
import io.appfactory.chromatruelab.ui.screens.subscription.SubscriptionViewModel
import io.appfactory.chromatruelab.ui.theme.ChromaTrueTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val ROUTE_AUTH = "auth"
private const val ROUTE_SUBSCRIPTION = "subscription"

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
    val useDarkTheme =
        when (settingsState.settings.themeMode) {
            AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
        }

    val hostActivity = context as? ComponentActivity
    DisposableEffect(hostActivity, useDarkTheme) {
        if (hostActivity != null) {
            val barStyle =
                if (useDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
            runCatching { hostActivity.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle) }
        }
        onDispose {}
    }

    ChromaTrueTheme(
        darkTheme = useDarkTheme,
        dynamicColor = settingsState.settings.dynamicColorEnabled,
    ) {
        val studioViewModel: StudioViewModel = viewModel(factory = StudioViewModel.Factory(context, container))
        val inspectorViewModel: InspectorViewModel = viewModel(factory = InspectorViewModel.Factory(container))
        val boardsViewModel: BoardsViewModel = viewModel(factory = BoardsViewModel.Factory(context, container))
        val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(container))
        val subscriptionViewModel: SubscriptionViewModel =
            viewModel(factory = SubscriptionViewModel.Factory(container))

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner, subscriptionViewModel) {
            val observer =
                LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        subscriptionViewModel.refreshEntitlements()
                    }
                }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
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
            container = container,
            studioViewModel = studioViewModel,
            inspectorViewModel = inspectorViewModel,
            boardsViewModel = boardsViewModel,
            settingsViewModel = settingsViewModel,
            authViewModel = authViewModel,
            subscriptionViewModel = subscriptionViewModel,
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

@OptIn(ExperimentalComposeUiApi::class)
@Suppress("LongParameterList")
@Composable
private fun AppShellScaffold(
    navController: NavHostController,
    isWide: Boolean,
    snackbarHostState: SnackbarHostState,
    container: AppContainer,
    studioViewModel: StudioViewModel,
    inspectorViewModel: InspectorViewModel,
    boardsViewModel: BoardsViewModel,
    settingsViewModel: SettingsViewModel,
    authViewModel: AuthViewModel,
    subscriptionViewModel: SubscriptionViewModel,
    modifier: Modifier = Modifier,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ChromaDestination.STUDIO.route
    val isTopLevelRoute = ChromaDestination.entries.any { it.route == currentRoute }

    LaunchedEffect(currentRoute) {
        container.telemetryHook.logScreenView(currentRoute)
    }

    val navigateToTab: (ChromaDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val scaffoldInsets =
        if (isWide || !isTopLevelRoute) {
            WindowInsets.safeDrawing
        } else {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
        }

    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = scaffoldInsets,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!isWide && isTopLevelRoute) {
                ChromaBottomNavigationBar(currentRoute = currentRoute, onSelect = navigateToTab)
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
            if (isWide && isTopLevelRoute) {
                ChromaSideNavigationRail(currentRoute = currentRoute, onSelect = navigateToTab)
            }
            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                ChromaNavHost(
                    navController = navController,
                    isWide = isWide,
                    snackbarHostState = snackbarHostState,
                    isAuthSupported = container.accountAuthRepository.capabilities.isSignInSupported,
                    studioViewModel = studioViewModel,
                    inspectorViewModel = inspectorViewModel,
                    boardsViewModel = boardsViewModel,
                    settingsViewModel = settingsViewModel,
                    authViewModel = authViewModel,
                    subscriptionViewModel = subscriptionViewModel,
                    navigateToTab = navigateToTab,
                )
            }
        }
    }
}

@Composable
private fun ChromaBottomNavigationBar(
    currentRoute: String,
    onSelect: (ChromaDestination) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        ChromaDestination.entries.forEach { dest ->
            NavigationBarItem(
                selected = currentRoute == dest.route,
                onClick = { onSelect(dest) },
                modifier = Modifier.testTag("nav_tab_${dest.route}"),
                icon = { Icon(dest.icon, contentDescription = null) },
                label = { Text(stringResource(dest.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun ChromaSideNavigationRail(
    currentRoute: String,
    onSelect: (ChromaDestination) -> Unit,
) {
    NavigationRail(
        modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        windowInsets = WindowInsets(0),
    ) {
        ChromaDestination.entries.forEach { dest ->
            NavigationRailItem(
                selected = currentRoute == dest.route,
                onClick = { onSelect(dest) },
                modifier = Modifier.testTag("nav_tab_${dest.route}"),
                icon = { Icon(dest.icon, contentDescription = null) },
                label = { Text(stringResource(dest.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun ChromaNavHost(
    navController: NavHostController,
    isWide: Boolean,
    snackbarHostState: SnackbarHostState,
    isAuthSupported: Boolean,
    studioViewModel: StudioViewModel,
    inspectorViewModel: InspectorViewModel,
    boardsViewModel: BoardsViewModel,
    settingsViewModel: SettingsViewModel,
    authViewModel: AuthViewModel,
    subscriptionViewModel: SubscriptionViewModel,
    navigateToTab: (ChromaDestination) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val openAuth: () -> Unit = {
        if (isAuthSupported) {
            authViewModel.configureMode(AuthMode.SIGN_IN)
            navController.navigate(ROUTE_AUTH) { launchSingleTop = true }
        }
    }
    val openPlans: () -> Unit = {
        navController.navigate(ROUTE_SUBSCRIPTION) { launchSingleTop = true }
    }

    NavHost(navController = navController, startDestination = ChromaDestination.STUDIO.route) {
        composable(ChromaDestination.STUDIO.route) {
            StudioScreen(
                viewModel = studioViewModel,
                isWideLayout = isWide,
                snackbarHostState = snackbarHostState,
                onNavigateToInspector = { navigateToTab(ChromaDestination.INSPECTOR) },
                onNavigateToPlans = openPlans,
            )
        }
        composable(ChromaDestination.INSPECTOR.route) {
            InspectorScreen(
                viewModel = inspectorViewModel,
                isWideLayout = isWide,
                snackbarHostState = snackbarHostState,
                onNavigateToPlans = openPlans,
            )
        }
        composable(ChromaDestination.BOARDS.route) {
            BoardsScreen(
                viewModel = boardsViewModel,
                snackbarHostState = snackbarHostState,
                onInspectSwatch = { navigateToTab(ChromaDestination.INSPECTOR) },
                onNavigateToStudio = { navigateToTab(ChromaDestination.STUDIO) },
                onNavigateToAuth = openAuth,
                onNavigateToPlans = openPlans,
            )
        }
        composable(ChromaDestination.SETTINGS.route) {
            SettingsScreen(
                viewModel = settingsViewModel,
                snackbarHostState = snackbarHostState,
                onNavigateToAuth = openAuth,
                onNavigateToReauth = { provider, email ->
                    if (isAuthSupported) {
                        authViewModel.configureMode(AuthMode.REAUTH, email, provider)
                        navController.navigate(ROUTE_AUTH) { launchSingleTop = true }
                    }
                },
                onNavigateToPlans = openPlans,
            )
        }
        composable(ROUTE_AUTH) {
            AuthScreen(
                viewModel = authViewModel,
                onContinueOffline = { navController.popBackStack() },
                onAuthSucceeded = {
                    navController.popBackStack()
                    scope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.auth_snackbar_signed_in))
                    }
                },
                onAccountDeletedAfterReauth = {
                    navController.popBackStack()
                    scope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.auth_snackbar_account_deleted))
                    }
                },
            )
        }
        composable(ROUTE_SUBSCRIPTION) {
            SubscriptionScreen(viewModel = subscriptionViewModel, onBack = { navController.popBackStack() })
        }
    }
}
