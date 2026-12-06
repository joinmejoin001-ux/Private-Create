package com.syntheticsignals.ai

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.syntheticsignals.ai.notifications.SignalNotificationHelper
import com.syntheticsignals.ai.ui.screens.AppSettingsScreen
import com.syntheticsignals.ai.ui.screens.HomeDashboardScreen
import com.syntheticsignals.ai.ui.screens.LiveSignalsScreen
import com.syntheticsignals.ai.ui.screens.MarketChartScreen
import com.syntheticsignals.ai.ui.screens.MarketsScreen
import com.syntheticsignals.ai.ui.screens.NotificationSettingsScreen
import com.syntheticsignals.ai.ui.screens.PerformanceStatsScreen
import com.syntheticsignals.ai.ui.screens.SignalDetailsScreen
import com.syntheticsignals.ai.ui.screens.SignalHistoryScreen
import com.syntheticsignals.ai.ui.theme.SyntheticSignalsTheme
import com.syntheticsignals.ai.ui.theme.TradingColors
import com.syntheticsignals.ai.ui.viewmodel.MainViewModel

sealed class AppRoute(val route: String, val title: String) {
    data object Home : AppRoute("home", "Synthetic Signals AI")
    data object Markets : AppRoute("markets", "Markets")
    data object MarketChart : AppRoute("chart", "Market Chart")
    data object LiveSignals : AppRoute("signals", "Live Signals")
    data object SignalDetails : AppRoute("signal_details/{signalId}", "Signal Details") {
        fun create(signalId: Long): String = "signal_details/$signalId"
    }
    data object Performance : AppRoute("performance", "Performance")
    data object History : AppRoute("history", "Signal History")
    data object NotificationSettings : AppRoute("notification_settings", "Notifications")
    data object AppSettings : AppRoute("app_settings", "Settings")
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialSignalId = intent?.getLongExtra(SignalNotificationHelper.EXTRA_SIGNAL_ID, -1L) ?: -1L
        setContent {
            SyntheticSignalsTheme {
                SyntheticSignalsRoot(
                    viewModel = viewModel,
                    initialSignalId = initialSignalId.takeIf { it > 0L }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyntheticSignalsRoot(
    viewModel: MainViewModel,
    initialSignalId: Long?
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasNotifPermission by remember {
        mutableStateOf(viewModel.notificationHelper.hasNotificationPermission())
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) viewModel.setNotificationsEnabled(true)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.startFeed()
                Lifecycle.Event.ON_STOP -> viewModel.stopFeed()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopFeed()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoute.Home.route

    val topLevelRoutes = setOf(
        AppRoute.Home.route,
        AppRoute.Markets.route,
        AppRoute.LiveSignals.route,
        AppRoute.Performance.route,
        AppRoute.AppSettings.route
    )

    val title = when {
        currentRoute == AppRoute.Home.route -> AppRoute.Home.title
        currentRoute == AppRoute.Markets.route -> AppRoute.Markets.title
        currentRoute == AppRoute.MarketChart.route -> AppRoute.MarketChart.title
        currentRoute == AppRoute.LiveSignals.route -> AppRoute.LiveSignals.title
        currentRoute.startsWith("signal_details") -> AppRoute.SignalDetails.title
        currentRoute == AppRoute.Performance.route -> AppRoute.Performance.title
        currentRoute == AppRoute.History.route -> AppRoute.History.title
        currentRoute == AppRoute.NotificationSettings.route -> AppRoute.NotificationSettings.title
        currentRoute == AppRoute.AppSettings.route -> AppRoute.AppSettings.title
        else -> AppRoute.Home.title
    }

    Scaffold(
        containerColor = TradingColors.Canvas,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = TradingColors.Surface,
                    titleContentColor = TradingColors.TextPrimary
                ),
                title = {
                    Text(text = title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                },
                navigationIcon = {
                    if (!topLevelRoutes.contains(currentRoute)) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TradingColors.TextPrimary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(AppRoute.MarketChart.route) }) {
                        Icon(Icons.Default.CandlestickChart, contentDescription = "Chart", tint = TradingColors.TextSecondary)
                    }
                    IconButton(onClick = { navController.navigate(AppRoute.History.route) }) {
                        Icon(Icons.Default.History, contentDescription = "History", tint = TradingColors.TextSecondary)
                    }
                    IconButton(onClick = { navController.navigate(AppRoute.NotificationSettings.route) }) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = TradingColors.TextSecondary)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = TradingColors.Surface) {
                val navItems = listOf(
                    Triple(AppRoute.Home, "Home", Icons.Default.Dashboard),
                    Triple(AppRoute.Markets, "Markets", Icons.Default.ShowChart),
                    Triple(AppRoute.LiveSignals, "Signals", Icons.Default.Bolt),
                    Triple(AppRoute.Performance, "Stats", Icons.Default.Assessment),
                    Triple(AppRoute.AppSettings, "Settings", Icons.Default.Settings)
                )
                navItems.forEach { (route, label, icon) ->
                    NavigationBarItem(
                        selected = currentRoute == route.route,
                        onClick = {
                            navController.navigate(route.route) {
                                popUpTo(AppRoute.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TradingColors.AccentSky,
                            selectedTextColor = TradingColors.AccentSky,
                            unselectedIconColor = TradingColors.TextMuted,
                            unselectedTextColor = TradingColors.TextMuted,
                            indicatorColor = TradingColors.SurfaceElevated
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (initialSignalId != null) AppRoute.SignalDetails.create(initialSignalId) else AppRoute.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppRoute.Home.route) {
                HomeDashboardScreen(
                    state = uiState,
                    onSelectStrategy = viewModel::selectStrategy,
                    onOpenMarkets = { navController.navigate(AppRoute.Markets.route) },
                    onOpenFullChart = { navController.navigate(AppRoute.MarketChart.route) },
                    onOpenSignalDetails = { sig ->
                        val id = if (sig.id > 0L) sig.id else -1L
                        navController.navigate(AppRoute.SignalDetails.create(id))
                    },
                    onReconnect = viewModel::startFeed
                )
            }
            composable(AppRoute.Markets.route) {
                MarketsScreen(
                    state = uiState,
                    onSelectMarket = { name ->
                        viewModel.selectMarket(name)
                        navController.navigate(AppRoute.Home.route)
                    }
                )
            }
            composable(AppRoute.MarketChart.route) {
                MarketChartScreen(state = uiState)
            }
            composable(AppRoute.LiveSignals.route) {
                LiveSignalsScreen(
                    state = uiState,
                    onSelectStrategy = viewModel::selectStrategy,
                    onOpenSignalDetails = { sig ->
                        val id = if (sig.id > 0L) sig.id else -1L
                        navController.navigate(AppRoute.SignalDetails.create(id))
                    }
                )
            }
            composable(
                route = AppRoute.SignalDetails.route,
                arguments = listOf(navArgument("signalId") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("signalId") ?: -1L
                val dbSignal by viewModel.observeSignalById(id).collectAsStateWithLifecycle(initialValue = null)
                val resolved = if (id > 0L) dbSignal else uiState.currentSignal
                SignalDetailsScreen(signal = resolved)
            }
            composable(AppRoute.Performance.route) {
                PerformanceStatsScreen(state = uiState)
            }
            composable(AppRoute.History.route) {
                SignalHistoryScreen(
                    state = uiState,
                    onOpenSignalDetails = { sig ->
                        navController.navigate(AppRoute.SignalDetails.create(sig.id))
                    }
                )
            }
            composable(AppRoute.NotificationSettings.route) {
                NotificationSettingsScreen(
                    state = uiState,
                    hasPermission = hasNotifPermission,
                    onRequestPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onToggleEnabled = viewModel::setNotificationsEnabled,
                    onToggleBuy = viewModel::setNotifyBuy,
                    onToggleSell = viewModel::setNotifySell,
                    onToggleMarket = viewModel::toggleFollowedMarket
                )
            }
            composable(AppRoute.AppSettings.route) {
                AppSettingsScreen(
                    state = uiState,
                    onSelectStrategy = viewModel::selectStrategy,
                    onToggleAutoReconnect = viewModel::setAutoReconnect,
                    onToggleEma = viewModel::setShowEmaOverlays,
                    onOpenNotifications = { navController.navigate(AppRoute.NotificationSettings.route) },
                    onClearHistory = viewModel::clearHistory
                )
            }
        }
    }
}
