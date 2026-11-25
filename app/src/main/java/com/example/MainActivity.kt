package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.ui.components.TopStatusBar
import com.example.ui.screens.ChartsScreen
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.MarketsScreen
import com.example.ui.screens.PortfolioScreen
import com.example.ui.screens.TradeHubScreen
import com.example.ui.theme.LocalOmniColors
import com.example.ui.theme.OmniRateTheme
import com.example.ui.viewmodel.OmniRateViewModel
import kotlinx.coroutines.launch

const val ROUTE_CONVERTER = "converter"
const val ROUTE_MARKETS = "markets"
const val ROUTE_CHARTS = "charts"
const val ROUTE_PORTFOLIO = "portfolio"
const val ROUTE_TRADE_HUB = "trade_hub"

private data class OmniNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val omniDestinations = listOf(
    OmniNavDestination(
        route = ROUTE_CONVERTER,
        label = "Convert",
        selectedIcon = Icons.Filled.CurrencyExchange,
        unselectedIcon = Icons.Outlined.CurrencyExchange
    ),
    OmniNavDestination(
        route = ROUTE_MARKETS,
        label = "Markets",
        selectedIcon = Icons.Filled.CandlestickChart,
        unselectedIcon = Icons.Outlined.CandlestickChart
    ),
    OmniNavDestination(
        route = ROUTE_CHARTS,
        label = "Charts",
        selectedIcon = Icons.Filled.ShowChart,
        unselectedIcon = Icons.Outlined.ShowChart
    ),
    OmniNavDestination(
        route = ROUTE_PORTFOLIO,
        label = "Portfolio",
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet
    ),
    OmniNavDestination(
        route = ROUTE_TRADE_HUB,
        label = "Hub",
        selectedIcon = Icons.Filled.AccountBalance,
        unselectedIcon = Icons.Outlined.AccountBalance
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val viewModel: OmniRateViewModel = viewModel()
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            OmniRateTheme(darkTheme = preferences.isDarkMode) {
                OmniRateAppShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun OmniRateAppShell(viewModel: OmniRateViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_CONVERTER

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val baseAmountText by viewModel.baseAmountText.collectAsStateWithLifecycle()
    val quoteAmountText by viewModel.quoteAmountText.collectAsStateWithLifecycle()
    val pinnedItems by viewModel.pinnedComparisonItems.collectAsStateWithLifecycle()
    val pinnedCodes by viewModel.pinnedCodes.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val marketSearchQuery by viewModel.marketSearchQuery.collectAsStateWithLifecycle()
    val marketQuotes by viewModel.marketQuotes.collectAsStateWithLifecycle()
    val chartTimeframe by viewModel.chartTimeframe.collectAsStateWithLifecycle()
    val chartSeries by viewModel.chartSeries.collectAsStateWithLifecycle()
    val isChartLoading by viewModel.isChartLoading.collectAsStateWithLifecycle()
    val portfolioSummary by viewModel.portfolioSummary.collectAsStateWithLifecycle()
    val sessionClock by viewModel.sessionClock.collectAsStateWithLifecycle()
    val alerts by viewModel.rateAlerts.collectAsStateWithLifecycle()
    val triggeredBanners by viewModel.inAppTriggeredAlerts.collectAsStateWithLifecycle()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()
    val usdRates by viewModel.usdRates.collectAsStateWithLifecycle()
    val hubIntelligenceState by viewModel.hubIntelligenceState.collectAsStateWithLifecycle()
    val pairIntelligenceState by viewModel.pairIntelligenceState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val converterMidRate = remember(preferences.baseCurrency, preferences.quoteCurrency, usdRates) {
        viewModel.getMidRate(preferences.baseCurrency, preferences.quoteCurrency)
    }
    val chartSpotRate = remember(preferences.chartBaseCurrency, preferences.chartQuoteCurrency, usdRates) {
        viewModel.getMidRate(preferences.chartBaseCurrency, preferences.chartQuoteCurrency)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp
        val omniColors = LocalOmniColors.current

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopStatusBar(
                    syncStatus = syncStatus,
                    isDarkMode = preferences.isDarkMode,
                    onRefreshClick = { viewModel.syncRatesNow() },
                    onToggleThemeClick = { viewModel.toggleDarkMode() }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 4.dp
                    ) {
                        omniDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = omniColors.textMuted,
                                    unselectedTextColor = omniColors.textMuted
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        omniDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = omniColors.textMuted,
                                    unselectedTextColor = omniColors.textMuted
                                ),
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_CONVERTER
                    ) {
                        composable(ROUTE_CONVERTER) {
                            ConverterScreen(
                                preferences = preferences,
                                baseAmountText = baseAmountText,
                                quoteAmountText = quoteAmountText,
                                midRate = converterMidRate,
                                pinnedItems = pinnedItems,
                                pinnedCodes = pinnedCodes.toSet(),
                                onBaseAmountChange = viewModel::onBaseAmountChanged,
                                onQuoteAmountChange = viewModel::onQuoteAmountChanged,
                                onSwapCurrencies = viewModel::swapConverterCurrencies,
                                onSelectBaseCurrency = viewModel::setBaseCurrency,
                                onSelectQuoteCurrency = viewModel::setQuoteCurrency,
                                onSpreadChange = viewModel::setSpreadPercent,
                                onTogglePinnedCurrency = viewModel::togglePinnedComparison,
                                onShowMessage = ::showMessage
                            )
                        }

                        composable(ROUTE_MARKETS) {
                            MarketsScreen(
                                selectedCategory = selectedCategory,
                                searchQuery = marketSearchQuery,
                                quotes = marketQuotes,
                                onSelectCategory = viewModel::selectMarketCategory,
                                onSearchChange = viewModel::onMarketSearchChanged,
                                onToggleWatchlist = viewModel::toggleWatchlist,
                                onOpenChart = { base, quote ->
                                    viewModel.selectChartPair(base, quote)
                                    navigateToTab(ROUTE_CHARTS)
                                }
                            )
                        }

                        composable(ROUTE_CHARTS) {
                            ChartsScreen(
                                chartBase = preferences.chartBaseCurrency,
                                chartQuote = preferences.chartQuoteCurrency,
                                liveSpotRate = chartSpotRate,
                                timeframe = chartTimeframe,
                                series = chartSeries,
                                isLoading = isChartLoading,
                                pairIntelligenceState = pairIntelligenceState,
                                onSelectPair = viewModel::selectChartPair,
                                onSelectTimeframe = viewModel::selectChartTimeframe,
                                onQuickSetAlert = { base, quote, spot ->
                                    viewModel.addRateAlert(base, quote, spot, isAbove = true)
                                    showMessage("Alert armed for $base/$quote")
                                    navigateToTab(ROUTE_TRADE_HUB)
                                },
                                onFetchPairIntelligence = viewModel::fetchPairIntelligence
                            )
                        }

                        composable(ROUTE_PORTFOLIO) {
                            PortfolioScreen(
                                summary = portfolioSummary,
                                syncStatus = syncStatus,
                                onSelectBaseCurrency = viewModel::setPortfolioBaseCurrency,
                                onUpsertHolding = { code, amt, note ->
                                    viewModel.upsertPortfolioHolding(code, amt, note)
                                    showMessage("Saved $code holding")
                                },
                                onDeleteHolding = { code ->
                                    viewModel.deletePortfolioHolding(code)
                                    showMessage("Removed $code from portfolio")
                                },
                                onShowMessage = ::showMessage
                            )
                        }

                        composable(ROUTE_TRADE_HUB) {
                            TradeHubScreen(
                                sessionClock = sessionClock,
                                alerts = alerts,
                                triggeredBanners = triggeredBanners,
                                hasNotificationPermission = hasNotificationPermission,
                                initialAlertBase = preferences.baseCurrency,
                                initialAlertQuote = preferences.quoteCurrency,
                                hubIntelligenceState = hubIntelligenceState,
                                getSpotRate = { b, q -> viewModel.getMidRate(b, q) },
                                onPermissionResult = viewModel::refreshNotificationPermission,
                                onAddAlert = { b, q, target, isAbove ->
                                    viewModel.addRateAlert(b, q, target, isAbove)
                                    showMessage("Alert armed for $b/$q")
                                },
                                onRearmAlert = viewModel::rearmAlert,
                                onDeleteAlert = viewModel::deleteAlert,
                                onDismissBanner = viewModel::dismissTriggeredAlertBanner,
                                onRunBackgroundCheck = {
                                    viewModel.triggerBackgroundAlertWorkerTest()
                                    showMessage("Running background FX alert sync...")
                                },
                                onFetchIntelligence = viewModel::fetchHubIntelligence
                            )
                        }
                    }
                }
            }
        }
    }
}
