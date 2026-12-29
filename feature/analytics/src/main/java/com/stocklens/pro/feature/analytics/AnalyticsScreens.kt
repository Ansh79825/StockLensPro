package com.stocklens.pro.feature.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stocklens.pro.core.charts.DualLineChart
import com.stocklens.pro.core.charts.NormalizedComparisonChart
import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.data.StockLensRepository
import com.stocklens.pro.core.designsystem.DataModeBadge
import com.stocklens.pro.core.designsystem.MetricCell
import com.stocklens.pro.core.designsystem.PillFilterChip
import com.stocklens.pro.core.designsystem.PriceChangePill
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.designsystem.TabularNumberStyle
import com.stocklens.pro.core.designsystem.TerminalCard
import com.stocklens.pro.core.model.AlertConditionType
import com.stocklens.pro.core.model.BacktestConfig
import com.stocklens.pro.core.model.BacktestResult
import com.stocklens.pro.core.model.DataMode
import com.stocklens.pro.core.model.LensAiMessage
import com.stocklens.pro.core.model.NewsCategory
import com.stocklens.pro.core.model.OrderSide
import com.stocklens.pro.core.model.OrderType
import com.stocklens.pro.core.model.PaperAccount
import com.stocklens.pro.core.model.PriceAlert
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val repo: StockLensRepository
) : ViewModel() {
    val allStocks = repo.getAllStocks()
    val corporateActions = repo.getCorporateActions()
    val alerts = repo.alerts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val alertEvents = repo.alertEvents.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val bookmarkedNews = repo.bookmarkedNewsIds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val paperAccount = repo.paperAccount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PaperAccount())
    val paperOrders = repo.paperOrders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getNews(bookmarks: Set<String>) = repo.getNewsArticles(bookmarks)
    fun toggleBookmark(id: String, current: Boolean) { viewModelScope.launch { repo.toggleBookmark(id, current) } }
    fun runBacktest(cfg: BacktestConfig): BacktestResult = repo.runBacktest(cfg)
    fun askAi(prompt: String): LensAiMessage = repo.askLensAi(prompt)
    fun createAlert(symbol: String, type: AlertConditionType, threshold: Double, note: String) {
        viewModelScope.launch { repo.createAlert(symbol, type, threshold, note) }
    }
    fun toggleAlert(a: PriceAlert) { viewModelScope.launch { repo.toggleAlert(a) } }
    fun deleteAlert(id: String) { viewModelScope.launch { repo.deleteAlert(id) } }
    fun evaluateAlerts(onDone: (Int) -> Unit) { viewModelScope.launch { onDone(repo.evaluateAlertsNow()) } }
    fun placePaperOrder(symbol: String, side: OrderSide, type: OrderType, qty: Int, price: Double?, note: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val r = repo.placePaperOrder(symbol, side, type, qty, price, note)
            onResult(r.fold({ "Order ${it.status.label}: ${it.side} ${it.quantity} ${it.symbol}" }, { "Error: ${it.message}" }))
        }
    }
    fun resetPaper() { viewModelScope.launch { repo.resetPaperTrading() } }
    fun paperPositions(orders: List<com.stocklens.pro.core.model.PaperOrder>) = repo.computePaperPositions(orders)
}

@Composable
private fun AnalyticsHeader(title: String, subtitle: String, onBack: () -> Unit) {
    val c = StockLensUi.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = c.textPrimary) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = c.textMuted)
        }
        DataModeBadge(DataMode.DEMO)
    }
}

// 1. STOCK COMPARISON (UP TO 5 STOCKS)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComparisonScreen(initialSymbol: String?, onBack: () -> Unit, viewModel: AnalyticsViewModel = hiltViewModel()) {
    val c = StockLensUi.colors
    val selected = remember {
        mutableStateListOf<String>().apply {
            if (!initialSymbol.isNullOrBlank()) add(initialSymbol) else add("INFY")
            if ("TCS" !in this) add("TCS")
        }
    }
    val stocks = selected.mapNotNull { sym -> viewModel.allStocks.find { it.symbol == sym } }
    val seriesMap = stocks.associate { it.symbol to it.sparkline }

    LazyColumn(Modifier.fillMaxSize().background(c.background), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { AnalyticsHeader("Stock Comparison", "Compare up to 5 companies side-by-side", onBack) }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("INFY", "TCS", "HCLTECH", "HDFCBANK", "ICICIBANK", "RELIANCE", "SUNPHARMA", "LT", "TATAMOTORS", "ITC").forEach { sym ->
                    val active = sym in selected
                    PillFilterChip(sym, active, {
                        if (active && selected.size > 1) selected.remove(sym)
                        else if (!active && selected.size < 5) selected.add(sym)
                    })
                }
            }
        }
        item {
            TerminalCard {
                Text("Normalized Performance (Base = 100)", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(8.dp))
                NormalizedComparisonChart(seriesMap)
            }
        }
        item {
            TerminalCard {
                Text("Fundamental & Technical Matrix", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(8.dp))
                val metrics: List<Pair<String, (com.stocklens.pro.core.model.StockSummary) -> String>> = listOf(
                    "Price" to { Formatters.formatPrice(it.price) },
                    "1D %" to { Formatters.formatPercent(it.changePercent) },
                    "MCap" to { Formatters.formatMarketCapCr(it.fundamentals.marketCapCr) },
                    "P/E" to { "${Formatters.formatNumber(it.fundamentals.pe, 1)}x" },
                    "P/B" to { "${Formatters.formatNumber(it.fundamentals.pb, 1)}x" },
                    "ROE" to { Formatters.formatPercent(it.fundamentals.roe, false) },
                    "ROCE" to { Formatters.formatPercent(it.fundamentals.roce, false) },
                    "D/E" to { Formatters.formatNumber(it.fundamentals.debtToEquity) },
                    "Op Margin" to { Formatters.formatPercent(it.fundamentals.operatingMargin, false) },
                    "Rev 3Y" to { Formatters.formatPercent(it.fundamentals.revenueGrowth3Y, false) },
                    "Div Yield" to { Formatters.formatPercent(it.fundamentals.dividendYield, false) },
                    "RSI (14)" to { Formatters.formatNumber(it.technicals.rsi14, 1) }
                )
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Text("Metric", Modifier.weight(1.1f), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    stocks.forEach { s ->
                        Text(s.symbol.take(6), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = c.primary, fontWeight = FontWeight.Bold)
                    }
                }
                metrics.forEach { (label, fn) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                        Text(label, Modifier.weight(1.1f), style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                        stocks.forEach { s ->
                            Text(fn(s), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.textPrimary)
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha = 0.45f)))
                }
                Spacer(Modifier.height(6.dp))
                Text("Disclaimer: Leading a metric does not indicate the best investment.", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            }
        }
    }
}

// 2. QUANTITATIVE BACKTESTING ENGINE
@Composable
fun BacktestingScreen(onBack: () -> Unit, viewModel: AnalyticsViewModel = hiltViewModel()) {
    val c = StockLensUi.colors
    var strategy by remember { mutableStateOf("SMA 20/50 Crossover") }
    var capital by remember { mutableStateOf("100000") }
    var stopLoss by remember { mutableStateOf("8") }
    var takeProfit by remember { mutableStateOf("20") }
    var result by remember {
        mutableStateOf(
            viewModel.runBacktest(
                BacktestConfig(
                    strategyName = "SMA 20/50 Crossover",
                    entryExpression = "SMA20 CROSSES ABOVE SMA50",
                    exitExpression = "SMA20 CROSSES BELOW SMA50"
                )
            )
        )
    }

    LazyColumn(Modifier.fillMaxSize().background(c.background), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { AnalyticsHeader("Quantitative Backtester", "No look-ahead bias · close(t) → open(t+1)", onBack) }
        item {
            TerminalCard {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillFilterChip("SMA 20/50 Cross", strategy.startsWith("SMA"), { strategy = "SMA 20/50 Crossover" })
                    PillFilterChip("RSI Mean Reversion", strategy.startsWith("RSI"), { strategy = "RSI Mean Reversion" })
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(capital, { capital = it }, label = { Text("Capital ₹") }, modifier = Modifier.weight(1.2f), singleLine = true)
                    OutlinedTextField(stopLoss, { stopLoss = it }, label = { Text("SL %") }, modifier = Modifier.weight(0.7f), singleLine = true)
                    OutlinedTextField(takeProfit, { takeProfit = it }, label = { Text("TP %") }, modifier = Modifier.weight(0.7f), singleLine = true)
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val entry = if (strategy.startsWith("RSI")) "RSI14 < 40" else "SMA20 CROSSES ABOVE SMA50"
                        val exit = if (strategy.startsWith("RSI")) "RSI14 > 68" else "SMA20 CROSSES BELOW SMA50"
                        result = viewModel.runBacktest(
                            BacktestConfig(
                                strategyName = strategy,
                                entryExpression = entry,
                                exitExpression = exit,
                                initialCapital = capital.toDoubleOrNull() ?: 100_000.0,
                                stopLossPct = stopLoss.toDoubleOrNull() ?: 8.0,
                                takeProfitPct = takeProfit.toDoubleOrNull() ?: 20.0
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Run Backtest Simulation") }
            }
        }
        item {
            TerminalCard {
                Text("Performance Metrics (${result.config.strategyName})", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricCell("Total Ret", Formatters.formatPercent(result.totalReturnPct), valueColor = if (result.totalReturnPct >= 0) c.positive else c.negative)
                    MetricCell("Benchmark", Formatters.formatPercent(result.benchmarkReturnPct))
                    MetricCell("CAGR", Formatters.formatPercent(result.cagrPct))
                    MetricCell("Max DD", Formatters.formatPercent(result.maxDrawdownPct), valueColor = c.negative)
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricCell("Sharpe", Formatters.formatNumber(result.sharpeRatio))
                    MetricCell("Sortino", Formatters.formatNumber(result.sortinoRatio))
                    MetricCell("Win Rate", "${result.winRatePct}%")
                    MetricCell("Trades", "${result.totalTrades}")
                }
            }
        }
        if (result.equityCurve.size >= 2) {
            item {
                TerminalCard {
                    DualLineChart(result.equityCurve, result.benchmarkCurve, "Strategy", "Equal-Wt Benchmark")
                }
            }
        }
        item {
            TerminalCard {
                Text(result.limitationsNote, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            }
        }
        items(result.trades.take(15)) { tr ->
            TerminalCard(contentPadding = PaddingValues(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("${tr.symbol} · ${tr.exitReason}", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                        Text("${tr.entryDate} → ${tr.exitDate} · Qty ${tr.quantity}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(Formatters.formatPrice(tr.netPnl), style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle), color = if (tr.netPnl >= 0) c.positive else c.negative)
                        PriceChangePill(tr.returnPct, compact = true)
                    }
                }
            }
        }
    }
}

// 3. PAPER TRADING SIMULATOR
@Composable
fun PaperTradingScreen(onBack: () -> Unit, viewModel: AnalyticsViewModel = hiltViewModel()) {
    val c = StockLensUi.colors
    val account by viewModel.paperAccount.collectAsStateWithLifecycle()
    val orders by viewModel.paperOrders.collectAsStateWithLifecycle()
    val positions = viewModel.paperPositions(orders)

    var symbol by remember { mutableStateOf("INFY") }
    var side by remember { mutableStateOf(OrderSide.BUY) }
    var type by remember { mutableStateOf(OrderType.MARKET) }
    var qty by remember { mutableStateOf("10") }
    var limitPrice by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    LazyColumn(Modifier.fillMaxSize().background(c.background), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { AnalyticsHeader("Paper Trading Simulator", "VIRTUAL MONEY ONLY · No real brokerage", onBack) }
        item {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(c.warningBg).padding(10.dp)) {
                Text("PAPER TRADING ENVIRONMENT — Simulated fills use DEMO prices and ₹0.05% virtual brokerage (capped ₹20).", style = MaterialTheme.typography.labelSmall, color = c.warning, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            TerminalCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricCell("Virtual Cash", Formatters.formatPrice(account.availableCash))
                    MetricCell("Starting", Formatters.formatPrice(account.initialCash))
                    MetricCell("Fees Paid", Formatters.formatPrice(account.totalFeesPaid))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { viewModel.resetPaper(); feedback = "Virtual account reset to ₹10,00,000." }) { Text("Reset Account") }
            }
        }
        item {
            TerminalCard {
                Text("Place Virtual Order", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrderSide.entries.forEach { s -> PillFilterChip(s.label, side == s, { side = s }) }
                    OrderType.entries.forEach { ot -> PillFilterChip(ot.label, type == ot, { type = ot }) }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(symbol, { symbol = it.uppercase() }, label = { Text("Symbol") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(qty, { qty = it }, label = { Text("Qty") }, modifier = Modifier.weight(0.7f), singleLine = true)
                }
                if (type != OrderType.MARKET) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(limitPrice, { limitPrice = it }, label = { Text("Trigger/Limit Price ₹") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(note, { note = it }, label = { Text("Trading Journal Note") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        viewModel.placePaperOrder(symbol, side, type, qty.toIntOrNull() ?: 0, limitPrice.toDoubleOrNull(), note) { msg -> feedback = msg }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (side == OrderSide.BUY) c.positive else c.negative),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Submit PAPER ${side.label} Order") }
                feedback?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = c.primary, modifier = Modifier.padding(top = 6.dp)) }
            }
        }
        if (positions.isNotEmpty()) {
            item { Text("Open Virtual Positions (${positions.size})", style = MaterialTheme.typography.titleMedium, color = c.textPrimary) }
            items(positions, key = { it.symbol }) { p ->
                TerminalCard(contentPadding = PaddingValues(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("${p.symbol} · ${p.quantity} sh", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Text("Avg ${Formatters.formatPrice(p.avgPrice)} · LTP ${Formatters.formatPrice(p.currentPrice)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.textMuted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(Formatters.formatPrice(p.unrealizedPnl), style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle), color = if (p.unrealizedPnl >= 0) c.positive else c.negative)
                            PriceChangePill(p.unrealizedPnlPct, compact = true)
                        }
                    }
                }
            }
        }
        if (orders.isNotEmpty()) {
            item { Text("Order History & Journal", style = MaterialTheme.typography.titleMedium, color = c.textPrimary) }
            items(orders.take(15), key = { it.id }) { o ->
                TerminalCard(contentPadding = PaddingValues(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("${o.side} ${o.quantity} ${o.symbol} (${o.orderType.label})", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                            if (o.journalNote.isNotBlank()) Text(o.journalNote, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        }
                        Text(o.status.label, style = MaterialTheme.typography.labelMedium, color = if (o.status.name == "FILLED") c.positive else c.warning)
                    }
                }
            }
        }
    }
}

// 4. ALERTS MANAGER
@Composable
fun AlertsScreen(onBack: () -> Unit, viewModel: AnalyticsViewModel = hiltViewModel()) {
    val c = StockLensUi.colors
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val events by viewModel.alertEvents.collectAsStateWithLifecycle()
    var sym by remember { mutableStateOf("INFY") }
    var cond by remember { mutableStateOf(AlertConditionType.PRICE_ABOVE) }
    var threshold by remember { mutableStateOf("1800") }
    var evalMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(Modifier.fillMaxSize().background(c.background), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { AnalyticsHeader("Intelligent Alerts", "Cooldown-protected rule engine", onBack) }
        item {
            TerminalCard {
                Text("Create Alert Rule", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AlertConditionType.entries.take(7).forEach { ct ->
                        PillFilterChip(ct.label, cond == ct, { cond = ct })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(sym, { sym = it.uppercase() }, label = { Text("Symbol") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(threshold, { threshold = it }, label = { Text("Value") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.createAlert(sym, cond, threshold.toDoubleOrNull() ?: 0.0, "") },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                    ) { Text("Add Alert") }
                    OutlinedButton(onClick = {
                        viewModel.evaluateAlerts { count -> evalMsg = "Evaluated rules: $count new alert(s) triggered." }
                    }) { Text("Evaluate Now") }
                }
                evalMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = c.primary, modifier = Modifier.padding(top = 6.dp)) }
            }
        }
        items(alerts, key = { it.id }) { a ->
            TerminalCard(contentPadding = PaddingValues(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("${a.symbol} · ${a.conditionType.label}", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text("Threshold: ${a.threshold} · Cooldown ${a.cooldownMinutes}m", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    }
                    Switch(checked = a.enabled, onCheckedChange = { viewModel.toggleAlert(a) })
                    IconButton(onClick = { viewModel.deleteAlert(a.id) }) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = c.negative) }
                }
            }
        }
        if (events.isNotEmpty()) {
            item { Text("Trigger History", style = MaterialTheme.typography.titleMedium, color = c.textPrimary) }
            items(events, key = { it.id }) { ev ->
                TerminalCard(contentPadding = PaddingValues(10.dp)) {
                    Text(ev.message, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                    Text(Formatters.formatTimestamp(ev.triggeredAtUtc), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                }
            }
        }
    }
}

// 5. NEWS & CORPORATE EVENTS CALENDAR
@Composable
fun NewsScreen(onBack: () -> Unit, viewModel: AnalyticsViewModel = hiltViewModel()) {
    val c = StockLensUi.colors
    val bookmarks by viewModel.bookmarkedNews.collectAsStateWithLifecycle()
    var cat by remember { mutableStateOf(NewsCategory.ALL) }
    var mode by remember { mutableStateOf("News") }
    val articles = viewModel.getNews(bookmarks).filter { cat == NewsCategory.ALL || it.category == cat }

    LazyColumn(Modifier.fillMaxSize().background(c.background), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { AnalyticsHeader("News & Event Calendars", "Attributed demo feed & corporate calendar", onBack) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillFilterChip("News Feed", mode == "News", { mode = "News" })
                PillFilterChip("Corporate Calendar", mode == "Events", { mode = "Events" })
            }
        }
        if (mode == "News") {
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NewsCategory.entries.forEach { nc -> PillFilterChip(nc.label, cat == nc, { cat = nc }) }
                }
            }
            items(articles, key = { it.id }) { n ->
                TerminalCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${n.source} · ${n.category.label}", style = MaterialTheme.typography.labelSmall, color = c.primary)
                        IconButton(onClick = { viewModel.toggleBookmark(n.id, n.isBookmarked) }) {
                            Icon(if (n.isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder, "Bookmark", tint = if (n.isBookmarked) c.primary else c.textMuted)
                        }
                    }
                    Text(n.title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(n.summary, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Text("Tags: ${n.relatedSymbols.joinToString(", ")} · ${Formatters.formatTimestamp(n.publishedAtUtc)}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                }
            }
        } else {
            items(viewModel.corporateActions, key = { it.id }) { ev ->
                TerminalCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${ev.symbol} · ${ev.type}", style = MaterialTheme.typography.titleMedium, color = c.primary)
                        Text(ev.exDate, style = MaterialTheme.typography.labelMedium, color = c.warning)
                    }
                    Text(ev.details, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                    ev.amountOrRatio?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = c.textSecondary) }
                }
            }
        }
    }
}

// 6. LENS AI FINANCIAL RESEARCH ASSISTANT
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResearchAiScreen(onBack: () -> Unit, onStockClick: (String) -> Unit, viewModel: AnalyticsViewModel = hiltViewModel()) {
    val c = StockLensUi.colors
    var input by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(viewModel.askAi("help"))
    }

    Column(Modifier.fillMaxSize().background(c.background).padding(14.dp)) {
        AnalyticsHeader("Lens AI Research", "Grounded offline assistant · Citations included", onBack)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "Find companies with strong profitability, low debt, and growth",
                "Compare INFY and TCS",
                "Explain ROCE vs ROE"
            ).forEach { prompt ->
                PillFilterChip(prompt.take(28) + "…", false, {
                    messages.add(LensAiMessage("u_${messages.size}", true, prompt, timestampUtc = System.currentTimeMillis()))
                    messages.add(viewModel.askAi(prompt))
                })
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages, key = { it.id }) { m ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (m.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    TerminalCard(contentPadding = PaddingValues(12.dp)) {
                        Text(if (m.isUser) "You" else "Lens AI", style = MaterialTheme.typography.labelSmall, color = if (m.isUser) c.info else c.primary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(3.dp))
                        Text(m.content, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                        m.suggestedScreenerExpression?.let { expr ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                expr,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = c.info,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(c.background).padding(8.dp)
                            )
                        }
                        if (m.citations.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Sources: ${m.citations.joinToString(" · ")}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask about ratios, stocks, or screening rules…") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        val txt = input.trim()
                        input = ""
                        messages.add(LensAiMessage("u_${messages.size}", true, txt, timestampUtc = System.currentTimeMillis()))
                        messages.add(viewModel.askAi(txt))
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Send", tint = c.primary)
            }
        }
    }
}
