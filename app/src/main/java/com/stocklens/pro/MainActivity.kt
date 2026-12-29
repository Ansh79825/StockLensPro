package com.stocklens.pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.PieChartOutline
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.stocklens.pro.core.data.StockLensRepository
import com.stocklens.pro.core.designsystem.StockLensHairlineDivider
import com.stocklens.pro.core.designsystem.StockLensMotion
import com.stocklens.pro.core.designsystem.StockLensTheme
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.model.UserPreferences
import com.stocklens.pro.feature.analytics.AlertsScreen
import com.stocklens.pro.feature.analytics.BacktestingScreen
import com.stocklens.pro.feature.analytics.ComparisonScreen
import com.stocklens.pro.feature.analytics.NewsScreen
import com.stocklens.pro.feature.analytics.PaperTradingScreen
import com.stocklens.pro.feature.analytics.ResearchAiScreen
import com.stocklens.pro.feature.dashboard.DashboardScreen
import com.stocklens.pro.feature.markets.MarketsScreen
import com.stocklens.pro.feature.portfolio.PortfolioScreen
import com.stocklens.pro.feature.screener.ScreenerScreen
import com.stocklens.pro.feature.search.SearchScreen
import com.stocklens.pro.feature.settings.SettingsScreen
import com.stocklens.pro.feature.stockdetails.StockDetailsScreen
import com.stocklens.pro.feature.watchlist.WatchlistScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private data class TopTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val PrimaryTabs = listOf(
    TopTab("tab_dashboard", "Home", Icons.Outlined.Dashboard, Icons.Rounded.Dashboard),
    TopTab("tab_markets", "Markets", Icons.Outlined.Analytics, Icons.Rounded.Analytics),
    TopTab("tab_screener", "Screener", Icons.Outlined.FilterList, Icons.Rounded.FilterList),
    TopTab("tab_watchlist", "Watchlist", Icons.Outlined.BookmarkBorder, Icons.Rounded.Bookmark),
    TopTab("tab_portfolio", "Portfolio", Icons.Outlined.PieChartOutline, Icons.Rounded.PieChart)
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var repository: StockLensRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by repository.userPreferences.collectAsState(initial = UserPreferences())
            var showSplash by remember { mutableStateOf(true) }
            StockLensTheme(themeMode = prefs.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    StockLensAppShell()
                    StockLensSplashScreen(
                        visible = showSplash,
                        onFinished = { showSplash = false }
                    )
                }
            }
        }
    }
}

private fun navigateToTab(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun StockLensAppShell() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showPrimaryNav = PrimaryTabs.any { it.route == currentRoute }
    val c = StockLensUi.colors
    val haptics = LocalHapticFeedback.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(c.background)) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = c.background,
            bottomBar = {
                if (showPrimaryNav && !useRail) {
                    Column(modifier = Modifier.fillMaxWidth().background(c.surface)) {
                        StockLensHairlineDivider(alpha = 0.85f)
                        NavigationBar(
                            containerColor = c.surface,
                            tonalElevation = 0.dp
                        ) {
                            PrimaryTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        navigateToTab(navController, tab.route)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.icon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = c.primary,
                                        selectedTextColor = c.primary,
                                        unselectedIconColor = c.textMuted,
                                        unselectedTextColor = c.textMuted,
                                        indicatorColor = c.primaryMuted
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (showPrimaryNav && useRail) {
                    NavigationRail(
                        containerColor = c.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        PrimaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    navigateToTab(navController, tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, fontSize = 11.sp) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = c.primary,
                                    selectedTextColor = c.primary,
                                    unselectedIconColor = c.textMuted,
                                    unselectedTextColor = c.textMuted,
                                    indicatorColor = c.primaryMuted
                                )
                            )
                        }
                    }
                    Box(modifier = Modifier.width(0.8.dp).fillMaxHeight().background(c.border))
                }

                NavHost(
                    navController = navController,
                    startDestination = "tab_dashboard",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    enterTransition = { StockLensMotion.ScreenEnter },
                    exitTransition = { StockLensMotion.ScreenExit },
                    popEnterTransition = { StockLensMotion.ScreenPopEnter },
                    popExitTransition = { StockLensMotion.ScreenPopExit }
                ) {
                    composable("tab_dashboard") {
                        DashboardScreen(
                            onStockClick = { sym -> navController.navigate("stock/$sym") },
                            onSearchClick = { navController.navigate("search") },
                            onSettingsClick = { navController.navigate("settings") },
                            onNavigateRoute = { route ->
                                if (route.startsWith("tab_")) navigateToTab(navController, route)
                                else navController.navigate(route)
                            }
                        )
                    }
                    composable("tab_markets") {
                        MarketsScreen(onStockClick = { sym -> navController.navigate("stock/$sym") })
                    }
                    composable("tab_screener") {
                        ScreenerScreen(onStockClick = { sym -> navController.navigate("stock/$sym") })
                    }
                    composable("tab_watchlist") {
                        WatchlistScreen(onStockClick = { sym -> navController.navigate("stock/$sym") })
                    }
                    composable("tab_portfolio") {
                        PortfolioScreen(onStockClick = { sym -> navController.navigate("stock/$sym") })
                    }
                    composable("search") {
                        SearchScreen(
                            onBack = { navController.popBackStack() },
                            onStockClick = { sym -> navController.navigate("stock/$sym") }
                        )
                    }
                    composable(
                        route = "stock/{symbol}",
                        arguments = listOf(navArgument("symbol") { type = NavType.StringType })
                    ) { entry ->
                        val symbol = entry.arguments?.getString("symbol") ?: "INFY"
                        StockDetailsScreen(
                            symbol = symbol,
                            onBack = { navController.popBackStack() },
                            onStockClick = { sym -> navController.navigate("stock/$sym") },
                            onCompareClick = { sym -> navController.navigate("comparison?symbol=$sym") }
                        )
                    }
                    composable("settings") {
                        SettingsScreen(onBack = { navController.popBackStack() })
                    }
                    composable(
                        route = "comparison?symbol={symbol}",
                        arguments = listOf(navArgument("symbol") { type = NavType.StringType; nullable = true; defaultValue = null })
                    ) { entry ->
                        ComparisonScreen(
                            initialSymbol = entry.arguments?.getString("symbol"),
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("backtesting") {
                        BacktestingScreen(onBack = { navController.popBackStack() })
                    }
                    composable("papertrading") {
                        PaperTradingScreen(onBack = { navController.popBackStack() })
                    }
                    composable("alerts") {
                        AlertsScreen(onBack = { navController.popBackStack() })
                    }
                    composable("news") {
                        NewsScreen(onBack = { navController.popBackStack() })
                    }
                    composable("research") {
                        ResearchAiScreen(
                            onBack = { navController.popBackStack() },
                            onStockClick = { sym -> navController.navigate("stock/$sym") }
                        )
                    }
                }
            }
        }
    }
}
