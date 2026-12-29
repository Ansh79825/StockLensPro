package com.stocklens.pro.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.common.MarketSessionUtil
import com.stocklens.pro.core.data.StockLensRepository
import com.stocklens.pro.core.designsystem.DataModeBadge
import com.stocklens.pro.core.designsystem.MarketSessionChip
import com.stocklens.pro.core.designsystem.MetricCell
import com.stocklens.pro.core.designsystem.PillFilterChip
import com.stocklens.pro.core.designsystem.PriceChangePill
import com.stocklens.pro.core.designsystem.SectionHeader
import com.stocklens.pro.core.designsystem.SparklineCanvas
import com.stocklens.pro.core.designsystem.StockLensHairlineDivider
import com.stocklens.pro.core.designsystem.StockLensSearchTriggerBar
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.designsystem.TabularNumberStyle
import com.stocklens.pro.core.designsystem.TerminalCard
import com.stocklens.pro.core.model.CorporateAction
import com.stocklens.pro.core.model.DataMode
import com.stocklens.pro.core.model.MarketBreadth
import com.stocklens.pro.core.model.MarketIndex
import com.stocklens.pro.core.model.MarketSessionStatus
import com.stocklens.pro.core.model.NewsArticle
import com.stocklens.pro.core.model.PortfolioAnalyticsSummary
import com.stocklens.pro.core.model.SectorSummary
import com.stocklens.pro.core.model.StockSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DashboardUiState(
    val indices: List<MarketIndex> = emptyList(),
    val breadth: MarketBreadth? = null,
    val sectors: List<SectorSummary> = emptyList(),
    val allStocks: List<StockSummary> = emptyList(),
    val events: List<CorporateAction> = emptyList(),
    val news: List<NewsArticle> = emptyList(),
    val watchlistStocks: List<StockSummary> = emptyList(),
    val recentStocks: List<StockSummary> = emptyList(),
    val portfolioSummary: PortfolioAnalyticsSummary? = null,
    val sectionOrder: List<String> = emptyList(),
    val hiddenSections: Set<String> = emptySet(),
    val session: MarketSessionStatus = MarketSessionStatus.CLOSED,
    val dataMode: DataMode = DataMode.DEMO
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repo: StockLensRepository
) : ViewModel() {
    val uiState: StateFlow<DashboardUiState> = combine(
        repo.userPreferences,
        repo.watchlistItems,
        repo.portfolioTransactions,
        repo.recentlyViewed
    ) { prefs, wlItems, txs, recent ->
        val stocks = repo.getAllStocks()
        val bySym = stocks.associateBy { it.symbol }
        val wlSymbols = wlItems.take(6).map { it.symbol }.distinct()
        DashboardUiState(
            indices = repo.getIndices(),
            breadth = repo.getBreadth(),
            sectors = repo.getSectors(),
            allStocks = stocks,
            events = repo.getCorporateActions().take(6),
            news = repo.getNewsArticles(emptySet()).take(4),
            watchlistStocks = wlSymbols.mapNotNull { bySym[it] },
            recentStocks = recent.mapNotNull { bySym[it] }.take(5),
            portfolioSummary = repo.calculatePortfolio(txs),
            sectionOrder = prefs.dashboardSectionOrder,
            hiddenSections = prefs.hiddenDashboardSections,
            session = MarketSessionUtil.currentNseSession(),
            dataMode = prefs.dataMode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(
            indices = repo.getIndices(),
            breadth = repo.getBreadth(),
            sectors = repo.getSectors(),
            allStocks = repo.getAllStocks(),
            events = repo.getCorporateActions().take(6),
            news = repo.getNewsArticles(emptySet()).take(4),
            session = MarketSessionUtil.currentNseSession()
        )
    )
}

@Composable
fun DashboardScreen(
    onStockClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = StockLensUi.colors
    var moverTab by remember { mutableStateOf("Gainers") }

    val movers = remember(state.allStocks, moverTab) {
        when (moverTab) {
            "Gainers" -> state.allStocks.sortedByDescending { it.changePercent }.take(6)
            "Losers" -> state.allStocks.sortedBy { it.changePercent }.take(6)
            "Active" -> state.allStocks.sortedByDescending { it.volume }.take(6)
            "Vol Spike" -> state.allStocks.sortedByDescending { it.technicals.relativeVolume }.take(6)
            "52W High" -> state.allStocks.sortedByDescending { it.technicals.distFrom52WHighPct }.take(6)
            "52W Low" -> state.allStocks.sortedBy { it.technicals.distFrom52WLowPct }.take(6)
            else -> state.allStocks.take(6)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Bar with Personalized Time-of-Day Greeting
        item {
            val greeting = remember {
                val hr = java.time.LocalTime.now(java.time.ZoneId.of("Asia/Kolkata")).hour
                when (hr) {
                    in 5..11 -> "Good morning"
                    in 12..16 -> "Good afternoon"
                    else -> "Good evening"
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(greeting, style = MaterialTheme.typography.labelMedium, color = c.textMuted)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("StockLens Pro", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
                            DataModeBadge(state.dataMode)
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MarketSessionChip(state.session)
                            Text("NSE · BSE · Global", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                        }
                    }
                    Row {
                        IconButton(onClick = { onNavigateRoute("alerts") }) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = "Alerts", tint = c.textPrimary)
                        }
                        IconButton(onClick = onSettingsClick) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = c.textPrimary)
                        }
                    }
                }
                StockLensSearchTriggerBar(
                    placeholder = "Search symbol, company, ISIN, sector…",
                    onClick = onSearchClick
                )
            }
        }

        // Quick Tools Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickToolChip("Lens AI", Icons.Outlined.AutoAwesome) { onNavigateRoute("research") }
                QuickToolChip("Backtest", Icons.Outlined.Timeline) { onNavigateRoute("backtesting") }
                QuickToolChip("Paper Trade", Icons.Rounded.School) { onNavigateRoute("papertrading") }
                QuickToolChip("Compare", Icons.AutoMirrored.Rounded.CompareArrows) { onNavigateRoute("comparison") }
                QuickToolChip("News", Icons.Rounded.Newspaper) { onNavigateRoute("news") }
            }
        }

        // Dynamic ordered sections
        val visibleOrder = state.sectionOrder.ifEmpty {
            listOf("indices", "breadth", "portfolio_preview", "movers", "sectors", "watchlist_preview", "events", "news", "recent")
        }.filter { it !in state.hiddenSections }

        visibleOrder.forEach { section ->
            when (section) {
                "indices" -> item(key = "indices") {
                    Column {
                        SectionHeader("Market Indices", subtitle = "Snapshot · DEMO mode")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.indices, key = { it.symbol }) { idx ->
                                TerminalCard(
                                    modifier = Modifier.width(154.dp),
                                    contentPadding = PaddingValues(11.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(idx.name, style = MaterialTheme.typography.labelLarge, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        if (idx.isGlobal) Text("GLB", style = MaterialTheme.typography.labelSmall, color = c.info)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        Formatters.formatNumber(idx.value, 2),
                                        style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                                        color = c.textPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        PriceChangePill(idx.changePercent, compact = true)
                                        SparklineCanvas(
                                            points = idx.sparkline,
                                            isPositive = idx.changePercent >= 0,
                                            modifier = Modifier.width(46.dp).height(20.dp),
                                            strokeWidth = 1.4.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "breadth" -> item(key = "breadth") {
                    state.breadth?.let { b ->
                        TerminalCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Market Breadth & Sentiment", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Text(
                                    "${b.sentimentLabel} (${b.sentimentScore.toInt()}/100)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (b.sentimentScore >= 52) c.positive else c.warning
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            // Advance/Decline bar
                            val total = (b.advances + b.declines + b.unchanged).coerceAtLeast(1)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            ) {
                                Box(Modifier.weight(b.advances.toFloat() / total + 0.01f).height(8.dp).background(c.positive))
                                Box(Modifier.weight(b.declines.toFloat() / total + 0.01f).height(8.dp).background(c.negative))
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MetricCell("Advances", "${b.advances}", valueColor = c.positive)
                                MetricCell("Declines", "${b.declines}", valueColor = c.negative)
                                MetricCell("A/D Ratio", Formatters.formatNumber(b.advanceDeclineRatio))
                                MetricCell("INDIA VIX", Formatters.formatNumber(b.vixValue), subtext = Formatters.formatPercent(b.vixChangePercent))
                            }
                        }
                    }
                }

                "portfolio_preview" -> item(key = "portfolio_preview") {
                    state.portfolioSummary?.let { p ->
                        if (p.holdings.isNotEmpty()) {
                            TerminalCard(onClick = { onNavigateRoute("tab_portfolio") }) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Portfolio Snapshot", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                    PriceChangePill(p.absoluteReturnPct, compact = true)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    MetricCell("Current Value", Formatters.formatBigDecimalInr(p.currentValue))
                                    MetricCell("Unrealized P&L", Formatters.formatBigDecimalInr(p.totalUnrealizedPnl), valueColor = if (p.totalUnrealizedPnl.toDouble() >= 0) c.positive else c.negative)
                                    MetricCell("XIRR", Formatters.formatPercent(p.xirrPct))
                                }
                            }
                        }
                    }
                }

                "movers" -> item(key = "movers") {
                    Column {
                        SectionHeader("Market Movers", actionLabel = "Screener", onAction = { onNavigateRoute("tab_screener") })
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Gainers", "Losers", "Active", "Vol Spike", "52W High", "52W Low").forEach { tab ->
                                PillFilterChip(tab, moverTab == tab, { moverTab = tab })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        TerminalCard(contentPadding = PaddingValues(vertical = 4.dp, horizontal = 12.dp)) {
                            movers.forEachIndexed { i, stock ->
                                StockCompactRow(stock = stock, onClick = { onStockClick(stock.symbol) })
                                if (i < movers.lastIndex) {
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha = 0.6f)))
                                }
                            }
                        }
                    }
                }

                "sectors" -> item(key = "sectors") {
                    Column {
                        SectionHeader("Sector Rotation", actionLabel = "Heatmap", onAction = { onNavigateRoute("tab_markets") })
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.sectors, key = { it.name }) { sec ->
                                TerminalCard(
                                    modifier = Modifier.width(142.dp),
                                    contentPadding = PaddingValues(10.dp),
                                    onClick = { onNavigateRoute("tab_markets") }
                                ) {
                                    Text(sec.name, style = MaterialTheme.typography.labelLarge, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    PriceChangePill(sec.change1D, compact = true)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Lead: ${sec.leadingSymbol}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                    Text("P/E: ${Formatters.formatNumber(sec.avgPe, 1)}x", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.textSecondary)
                                }
                            }
                        }
                    }
                }

                "watchlist_preview" -> item(key = "watchlist_preview") {
                    if (state.watchlistStocks.isNotEmpty()) {
                        Column {
                            SectionHeader("Watchlist Preview", actionLabel = "View all", onAction = { onNavigateRoute("tab_watchlist") })
                            TerminalCard(contentPadding = PaddingValues(vertical = 4.dp, horizontal = 12.dp)) {
                                state.watchlistStocks.forEachIndexed { idx, s ->
                                    StockCompactRow(s) { onStockClick(s.symbol) }
                                    if (idx < state.watchlistStocks.lastIndex) {
                                        Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha = 0.6f)))
                                    }
                                }
                            }
                        }
                    }
                }

                "events" -> item(key = "events") {
                    Column {
                        SectionHeader("Upcoming Corporate Events", actionLabel = "Calendars", onAction = { onNavigateRoute("news") })
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.events, key = { it.id }) { ev ->
                                TerminalCard(modifier = Modifier.width(185.dp), contentPadding = PaddingValues(10.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(ev.symbol, style = MaterialTheme.typography.labelLarge, color = c.primary)
                                        Text(ev.type, style = MaterialTheme.typography.labelSmall, color = c.warning)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(ev.details, style = MaterialTheme.typography.labelMedium, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Ex/Date: ${ev.exDate}${ev.amountOrRatio?.let { " · $it" } ?: ""}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                }
                            }
                        }
                    }
                }

                "news" -> item(key = "news") {
                    Column {
                        SectionHeader("Market Intelligence Feed", actionLabel = "All news", onAction = { onNavigateRoute("news") })
                        TerminalCard(contentPadding = PaddingValues(12.dp)) {
                            state.news.forEachIndexed { i, n ->
                                Column(Modifier.clickable { onNavigateRoute("news") }.padding(vertical = 6.dp)) {
                                    Text(n.title, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(n.source, style = MaterialTheme.typography.labelSmall, color = c.primary)
                                        Text(n.category.label, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                        Text(Formatters.formatTimestamp(n.publishedAtUtc), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                    }
                                }
                                if (i < state.news.lastIndex) {
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha = 0.6f)))
                                }
                            }
                        }
                    }
                }

                "recent" -> if (state.recentStocks.isNotEmpty()) {
                    item(key = "recent") {
                        Column {
                            SectionHeader("Recently Viewed")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.recentStocks, key = { it.symbol }) { s ->
                                    TerminalCard(modifier = Modifier.width(132.dp), contentPadding = PaddingValues(10.dp), onClick = { onStockClick(s.symbol) }) {
                                        Text(s.symbol, style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                        Text(Formatters.formatPrice(s.price), style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle), color = c.textSecondary)
                                        PriceChangePill(s.changePercent, compact = true)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Data transparency footer
        item {
            Text(
                text = "Research & paper-trading platform. Prices & fundamentals displayed in DEMO mode are deterministic synthetic figures for learning and testing — not real-time NSE/BSE quotes.",
                style = MaterialTheme.typography.labelSmall,
                color = c.textMuted,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun QuickToolChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    val c = StockLensUi.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
    }
}

@Composable
fun StockCompactRow(stock: StockSummary, onClick: () -> Unit) {
    val c = StockLensUi.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1.3f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(stock.symbol, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontSize = 14.sp)
                Text(stock.exchange.displayName, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            }
            Text(stock.companyName, style = MaterialTheme.typography.labelMedium, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SparklineCanvas(
            points = stock.sparkline,
            isPositive = stock.changePercent >= 0,
            modifier = Modifier.width(52.dp).height(24.dp),
            strokeWidth = 1.4.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(0.9f)) {
            Text(Formatters.formatPrice(stock.price), style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle), color = c.textPrimary, fontSize = 13.5.sp)
            Spacer(Modifier.height(2.dp))
            PriceChangePill(stock.changePercent, compact = true)
        }
    }
}
