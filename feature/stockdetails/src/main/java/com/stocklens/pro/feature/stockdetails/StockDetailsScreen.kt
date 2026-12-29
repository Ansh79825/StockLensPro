package com.stocklens.pro.feature.stockdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stocklens.pro.core.charts.InteractiveFinancialChart
import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.data.StockLensRepository
import com.stocklens.pro.core.designsystem.DataModeBadge
import com.stocklens.pro.core.designsystem.ErrorStateView
import com.stocklens.pro.core.designsystem.MetricCell
import com.stocklens.pro.core.designsystem.PillFilterChip
import com.stocklens.pro.core.designsystem.PriceChangePill
import com.stocklens.pro.core.designsystem.SectionHeader
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.designsystem.TabularNumberStyle
import com.stocklens.pro.core.designsystem.TerminalCard
import com.stocklens.pro.core.model.AlertConditionType
import com.stocklens.pro.core.model.ChartDrawing
import com.stocklens.pro.core.model.ChartType
import com.stocklens.pro.core.model.DrawingToolType
import com.stocklens.pro.core.model.IndicatorType
import com.stocklens.pro.core.model.StockDetail
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StockDetailsViewModel @Inject constructor(
    private val repo: StockLensRepository
) : ViewModel() {
    fun loadStock(symbol: String): StockDetail? = repo.getStockDetail(symbol)
    fun markViewed(symbol: String) { viewModelScope.launch { repo.markViewed(symbol) } }

    fun isWatchlisted(symbol: String): Flow<Boolean> = repo.watchlistItems.map { items ->
        items.any { it.symbol.equals(symbol, true) }
    }

    fun toggleWatchlist(symbol: String, currentlyIn: Boolean) {
        viewModelScope.launch {
            if (currentlyIn) repo.removeFromWatchlist("wl_core", symbol)
            else repo.addToWatchlist("wl_core", symbol, "Research", "")
        }
    }

    fun observeNote(symbol: String): Flow<String> = repo.observeNote(symbol)
    fun saveNote(symbol: String, text: String) { viewModelScope.launch { repo.saveNote(symbol, text) } }

    fun observeDrawings(symbol: String): Flow<List<ChartDrawing>> = repo.observeDrawings(symbol)
    fun addDrawing(d: ChartDrawing) { viewModelScope.launch { repo.addDrawing(d) } }
    fun deleteDrawing(id: String) { viewModelScope.launch { repo.deleteDrawing(id) } }

    fun addQuickAlert(symbol: String, price: Double) {
        viewModelScope.launch {
            repo.createAlert(symbol, AlertConditionType.PRICE_ABOVE, price * 1.03, "Quick +3% alert")
        }
    }

    fun newsFor(symbol: String) = repo.getNewsArticles(emptySet()).filter {
        symbol in it.relatedSymbols || it.category.name == "MARKET"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockDetailsScreen(
    symbol: String,
    onBack: () -> Unit,
    onStockClick: (String) -> Unit,
    onCompareClick: (String) -> Unit,
    viewModel: StockDetailsViewModel = hiltViewModel()
) {
    val c = StockLensUi.colors
    val detail = remember(symbol) { viewModel.loadStock(symbol) }
    val inWatchlist by remember(symbol) { viewModel.isWatchlisted(symbol) }.collectAsStateWithLifecycle(false)
    val savedNote by remember(symbol) { viewModel.observeNote(symbol) }.collectAsStateWithLifecycle("")
    val drawings by remember(symbol) { viewModel.observeDrawings(symbol) }.collectAsStateWithLifecycle(emptyList())

    LaunchedEffect(symbol) { viewModel.markViewed(symbol) }

    if (detail == null) {
        Column(Modifier.fillMaxSize().background(c.background).padding(16.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = c.textPrimary) }
            ErrorStateView("Instrument '$symbol' not found in current dataset.", onRetry = onBack)
        }
        return
    }

    val s = detail.summary
    val f = s.fundamentals
    val t = s.technicals
    val tabs = listOf("Overview", "Charts", "Technicals", "Fundamentals", "Financials", "Shareholding", "Actions", "Peers", "News")
    var activeTab by remember { mutableStateOf("Overview") }
    var chartType by remember { mutableStateOf(ChartType.CANDLESTICK) }
    var useIntraday by remember { mutableStateOf(false) }
    var enabledIndicators by remember { mutableStateOf(setOf(IndicatorType.SMA_20, IndicatorType.VOLUME)) }
    var drawingTool by remember { mutableStateOf(DrawingToolType.NONE) }
    var consolidated by remember { mutableStateOf(true) }
    var showQuarterly by remember { mutableStateOf(false) }
    var noteDraft by remember(savedNote) { mutableStateOf(savedNote) }
    var alertBanner by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = c.textPrimary)
                }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(s.symbol, style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
                        DataModeBadge(s.dataMode)
                    }
                    Text("${s.companyName} · ${s.exchange.displayName}", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                }
                IconButton(onClick = { viewModel.toggleWatchlist(s.symbol, inWatchlist) }) {
                    Icon(
                        if (inWatchlist) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        "Watchlist",
                        tint = if (inWatchlist) c.primary else c.textPrimary
                    )
                }
                IconButton(onClick = { viewModel.addQuickAlert(s.symbol, s.price); alertBanner = true }) {
                    Icon(Icons.Outlined.NotificationsActive, "Quick Alert", tint = c.textPrimary)
                }
                IconButton(onClick = { onCompareClick(s.symbol) }) {
                    Icon(Icons.Rounded.CompareArrows, "Compare", tint = c.textPrimary)
                }
            }
            if (alertBanner) {
                Text("Created +3% alert for ${s.symbol}. View in Alerts.", style = MaterialTheme.typography.labelSmall, color = c.positive, modifier = Modifier.padding(start = 12.dp))
            }
        }

        // Price Hero
        item {
            TerminalCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(Formatters.formatPrice(s.price), style = MaterialTheme.typography.headlineLarge.merge(TabularNumberStyle), color = c.textPrimary)
                        Text(
                            "${Formatters.formatSignedChange(s.change)} (${Formatters.formatPercent(s.changePercent)}) · Prev Close ${Formatters.formatPrice(s.previousClose)}",
                            style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                            color = if (s.change >= 0) c.positive else c.negative
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(s.sector, style = MaterialTheme.typography.labelLarge, color = c.info)
                        Text(s.industry, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    }
                }
                Spacer(Modifier.height(10.dp))
                // 52W Range Bar
                val rangePct = ((s.price - s.low52W) / (s.high52W - s.low52W).coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("52W L: ${Formatters.formatPrice(s.low52W)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.textMuted)
                    Text("52W H: ${Formatters.formatPrice(s.high52W)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.textMuted)
                }
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(c.surfaceMuted)) {
                    Box(Modifier.fillMaxWidth(rangePct).height(5.dp).clip(RoundedCornerShape(3.dp)).background(c.primary))
                }
            }
        }

        // Tabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEach { tab ->
                    PillFilterChip(tab, activeTab == tab, { activeTab = tab })
                }
            }
        }

        when (activeTab) {
            "Overview" -> {
                item {
                    TerminalCard {
                        Text("Key Metrics", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MetricCell("Open", Formatters.formatPrice(s.open))
                            MetricCell("High", Formatters.formatPrice(s.high))
                            MetricCell("Low", Formatters.formatPrice(s.low))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MetricCell("Market Cap", Formatters.formatMarketCapCr(f.marketCapCr))
                            MetricCell("P/E Ratio", "${Formatters.formatNumber(f.pe)}x")
                            MetricCell("P/B Ratio", "${Formatters.formatNumber(f.pb)}x")
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MetricCell("ROE", Formatters.formatPercent(f.roe, false))
                            MetricCell("ROCE", Formatters.formatPercent(f.roce, false))
                            MetricCell("Volume", Formatters.formatVolume(s.volume))
                        }
                    }
                }
                item {
                    InteractiveFinancialChart(
                        symbol = s.symbol,
                        rawBars = detail.barsDaily.takeLast(90),
                        chartType = ChartType.AREA,
                        enabledIndicators = setOf(IndicatorType.SMA_20),
                        drawingTool = DrawingToolType.NONE,
                        drawings = emptyList(),
                        onAddDrawing = {},
                        chartHeight = 190.dp
                    )
                }
                item {
                    TerminalCard {
                        Text("About ${s.companyName}", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(s.description, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Text("ISIN: ${s.isin} · Website: ${s.website}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    }
                }
                item {
                    TerminalCard {
                        Text("Research Notes (Offline Persisted)", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            placeholder = { Text("Add your thesis, risks, valuation thoughts…") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.saveNote(s.symbol, noteDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                        ) { Text("Save Note") }
                    }
                }
            }

            "Charts" -> {
                item {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillFilterChip("1D Bars", !useIntraday, { useIntraday = false })
                        PillFilterChip("5m Intraday", useIntraday, { useIntraday = true })
                        ChartType.entries.forEach { ct ->
                            PillFilterChip(ct.label, chartType == ct, { chartType = ct })
                        }
                    }
                }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            IndicatorType.SMA_20, IndicatorType.SMA_50, IndicatorType.SMA_200,
                            IndicatorType.EMA_20, IndicatorType.BOLLINGER, IndicatorType.VWAP,
                            IndicatorType.VOLUME, IndicatorType.RSI, IndicatorType.MACD
                        ).forEach { ind ->
                            PillFilterChip(ind.label, ind in enabledIndicators, {
                                enabledIndicators = if (ind in enabledIndicators) enabledIndicators - ind else enabledIndicators + ind
                            })
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DrawingToolType.entries.forEach { dt ->
                            PillFilterChip(dt.label, drawingTool == dt, { drawingTool = dt })
                        }
                    }
                }
                item {
                    InteractiveFinancialChart(
                        symbol = s.symbol,
                        rawBars = if (useIntraday) detail.barsIntraday else detail.barsDaily,
                        chartType = chartType,
                        enabledIndicators = enabledIndicators,
                        drawingTool = drawingTool,
                        drawings = drawings,
                        onAddDrawing = { viewModel.addDrawing(it) },
                        chartHeight = 290.dp
                    )
                }
                if (drawings.isNotEmpty()) {
                    item {
                        TerminalCard {
                            Text("Saved Drawings (${drawings.size})", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            drawings.forEach { d ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(d.label.ifBlank { d.type.label }, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                    IconButton(onClick = { viewModel.deleteDrawing(d.id) }) {
                                        Icon(Icons.Rounded.Delete, "Delete drawing", tint = c.negative, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Technicals" -> {
                item {
                    TerminalCard {
                        Text("Technical Indicators Snapshot", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        val rows = listOf(
                            "RSI (14)" to Formatters.formatNumber(t.rsi14),
                            "MACD" to Formatters.formatNumber(t.macd),
                            "MACD Signal" to Formatters.formatNumber(t.macdSignal),
                            "SMA 20 / 50 / 200" to "${Formatters.formatNumber(t.sma20, 0)} / ${Formatters.formatNumber(t.sma50, 0)} / ${Formatters.formatNumber(t.sma200, 0)}",
                            "EMA 20" to Formatters.formatNumber(t.ema20),
                            "Bollinger U/L" to "${Formatters.formatNumber(t.bbUpper, 0)} / ${Formatters.formatNumber(t.bbLower, 0)}",
                            "ATR (14)" to Formatters.formatNumber(t.atr14),
                            "ADX (14)" to Formatters.formatNumber(t.adx14),
                            "Stochastic %K / %D" to "${Formatters.formatNumber(t.stochasticK, 1)} / ${Formatters.formatNumber(t.stochasticD, 1)}",
                            "CCI (20)" to Formatters.formatNumber(t.cci20),
                            "MFI (14)" to Formatters.formatNumber(t.mfi14),
                            "VWAP (Intraday)" to Formatters.formatPrice(t.vwap),
                            "Relative Volume" to "${Formatters.formatNumber(t.relativeVolume)}x",
                            "30D Volatility" to Formatters.formatPercent(t.historicalVolatility30D, false),
                            "1W / 1M / 3M / 1Y" to "${Formatters.formatPercent(t.return1W)} / ${Formatters.formatPercent(t.return1M)} / ${Formatters.formatPercent(t.return3M)} / ${Formatters.formatPercent(t.return1Y)}"
                        )
                        rows.forEachIndexed { idx, (k, v) ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                Text(v, style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle), color = c.textPrimary)
                            }
                            if (idx < rows.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha = 0.5f)))
                        }
                    }
                }
            }

            "Fundamentals" -> {
                item {
                    val a = detail.analytics
                    TerminalCard {
                        Text("Valuation & Quality Analytics", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(a.valuationNote, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MetricCell("Rev 3Y CAGR", Formatters.formatPercent(a.revenueCagr3Y, false))
                            MetricCell("PAT 3Y CAGR", Formatters.formatPercent(a.profitCagr3Y, false))
                            MetricCell("FCF / PAT", Formatters.formatPercent(a.fcfConversionPct, false))
                        }
                    }
                }
                detail.analytics.dupont?.let { dp ->
                    item {
                        TerminalCard {
                            Text("DuPont 3-Factor ROE Breakdown", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Text("ROE = Net Margin × Asset Turnover × Equity Multiplier", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MetricCell("Net Margin", Formatters.formatPercent(dp.netProfitMargin, false))
                                MetricCell("Asset Turn.", "${dp.assetTurnover}x")
                                MetricCell("Eq. Mult.", "${dp.equityMultiplier}x")
                                MetricCell("ROE", Formatters.formatPercent(dp.computedRoe, false), valueColor = c.primary)
                            }
                        }
                    }
                }
                detail.analytics.piotroski?.let { p ->
                    item {
                        TerminalCard {
                            Text("Piotroski F-Score: ${p.score} / ${p.maxScore}", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Spacer(Modifier.height(6.dp))
                            p.criteria.forEach { (label, passed) ->
                                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (passed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        null,
                                        tint = if (passed) c.positive else c.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(label, style = MaterialTheme.typography.bodyMedium, color = if (passed) c.textPrimary else c.textMuted)
                                }
                            }
                        }
                    }
                }
                detail.analytics.altmanZ?.let { z ->
                    item {
                        TerminalCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Altman Z-Score", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Text(z.zone, style = MaterialTheme.typography.labelLarge, color = if (z.zone.contains("Safe")) c.positive else c.warning)
                            }
                            Text(if (z.zScore > 0) "Score: ${z.zScore} · ${z.variant}" else z.variant, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                            Spacer(Modifier.height(4.dp))
                            Text(z.disclaimer, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                        }
                    }
                }
            }

            "Financials" -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillFilterChip("Annual", !showQuarterly, { showQuarterly = false })
                        PillFilterChip("Quarterly", showQuarterly, { showQuarterly = true })
                        PillFilterChip("Consolidated", consolidated, { consolidated = true })
                        PillFilterChip("Standalone", !consolidated, { consolidated = false })
                    }
                }
                item {
                    val rows = when {
                        showQuarterly -> detail.quarterlyResults
                        consolidated -> detail.annualResults
                        else -> detail.standaloneAnnualResults
                    }
                    TerminalCard {
                        Text(if (showQuarterly) "Quarterly Results (₹ Cr)" else "Annual Results (₹ Cr)", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth()) {
                            Text("Period", Modifier.weight(1.1f), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            Text("Rev", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            Text("EBITDA", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            Text("PAT", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            Text("FCF", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                        }
                        Spacer(Modifier.height(6.dp))
                        rows.forEach { r ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                Text(r.period, Modifier.weight(1.1f), style = MaterialTheme.typography.labelMedium, color = c.textPrimary, fontWeight = FontWeight.SemiBold)
                                Text(Formatters.formatNumber(r.revenueCr, 0), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle), color = c.textSecondary)
                                Text(Formatters.formatNumber(r.ebitdaCr, 0), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle), color = c.textSecondary)
                                Text(Formatters.formatNumber(r.netProfitCr, 0), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle), color = c.positive)
                                Text(Formatters.formatNumber(r.freeCashFlowCr, 0), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle), color = c.info)
                            }
                            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha = 0.5f)))
                        }
                    }
                }
            }

            "Shareholding" -> {
                item {
                    TerminalCard {
                        Text("Shareholding Pattern (%)", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        detail.shareholding.forEach { sh ->
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(sh.quarter, style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                    Text("Pledge: ${Formatters.formatPercent(sh.pledgedPct, false)}", style = MaterialTheme.typography.labelSmall, color = if (sh.pledgedPct > 5) c.warning else c.textMuted)
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    MetricCell("Promoter", "${sh.promoterPct}%")
                                    MetricCell("FII", "${sh.fiiPct}%")
                                    MetricCell("DII", "${sh.diiPct}%")
                                    MetricCell("Public", "${sh.publicPct}%")
                                }
                            }
                            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha = 0.5f)))
                        }
                    }
                }
            }

            "Actions" -> {
                item {
                    TerminalCard {
                        Text("Corporate Actions", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        detail.corporateActions.forEach { ev ->
                            Column(Modifier.padding(vertical = 8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(ev.type, style = MaterialTheme.typography.labelLarge, color = c.primary)
                                    Text("Ex-Date: ${ev.exDate}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                }
                                Text(ev.details, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                                ev.amountOrRatio?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = c.warning) }
                            }
                        }
                    }
                }
            }

            "Peers" -> {
                item {
                    SectionHeader("${s.sector} Peers")
                    TerminalCard(contentPadding = PaddingValues(12.dp)) {
                        detail.peers.forEachIndexed { i, p ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onStockClick(p.symbol) }.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.symbol, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                    Text("P/E ${Formatters.formatNumber(p.fundamentals.pe, 1)}x · ROCE ${Formatters.formatPercent(p.fundamentals.roce, false)}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(Formatters.formatPrice(p.price), style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle), color = c.textPrimary)
                                    PriceChangePill(p.changePercent, compact = true)
                                }
                            }
                            if (i < detail.peers.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha = 0.5f)))
                        }
                    }
                }
            }

            "News" -> {
                item {
                    val items = viewModel.newsFor(s.symbol)
                    TerminalCard {
                        Text("Related Market Intelligence", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        items.forEach { n ->
                            Column(Modifier.padding(vertical = 8.dp)) {
                                Text(n.title, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary, fontWeight = FontWeight.Medium)
                                Text(n.summary, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                Text("${n.source} · ${Formatters.formatTimestamp(n.publishedAtUtc)}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            }
                            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha = 0.5f)))
                        }
                    }
                }
            }
        }
    }
}
