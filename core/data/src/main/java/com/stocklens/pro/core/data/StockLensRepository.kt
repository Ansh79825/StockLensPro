package com.stocklens.pro.core.data

import com.stocklens.pro.core.common.escapeCsv
import com.stocklens.pro.core.database.AlertEventEntity
import com.stocklens.pro.core.database.BookmarkedNewsEntity
import com.stocklens.pro.core.database.CachedStockEntity
import com.stocklens.pro.core.database.ChartDrawingEntity
import com.stocklens.pro.core.database.PaperOrderEntity
import com.stocklens.pro.core.database.PortfolioEntity
import com.stocklens.pro.core.database.PortfolioTransactionEntity
import com.stocklens.pro.core.database.PriceAlertEntity
import com.stocklens.pro.core.database.RecentSearchEntity
import com.stocklens.pro.core.database.RecentlyViewedEntity
import com.stocklens.pro.core.database.ResearchNoteEntity
import com.stocklens.pro.core.database.SavedScreenerEntity
import com.stocklens.pro.core.database.StockLensDao
import com.stocklens.pro.core.database.WatchlistEntity
import com.stocklens.pro.core.database.WatchlistItemEntity
import com.stocklens.pro.core.datastore.UserPreferencesDataSource
import com.stocklens.pro.core.model.AlertConditionType
import com.stocklens.pro.core.model.AlertEvent
import com.stocklens.pro.core.model.BacktestConfig
import com.stocklens.pro.core.model.BacktestResult
import com.stocklens.pro.core.model.ChartDrawing
import com.stocklens.pro.core.model.ChartType
import com.stocklens.pro.core.model.CorporateAction
import com.stocklens.pro.core.model.DataMode
import com.stocklens.pro.core.model.DrawingToolType
import com.stocklens.pro.core.model.IndicatorType
import com.stocklens.pro.core.model.LensAiMessage
import com.stocklens.pro.core.model.MarketBreadth
import com.stocklens.pro.core.model.MarketIndex
import com.stocklens.pro.core.model.NewsArticle
import com.stocklens.pro.core.model.OrderSide
import com.stocklens.pro.core.model.OrderStatus
import com.stocklens.pro.core.model.OrderType
import com.stocklens.pro.core.model.PaperAccount
import com.stocklens.pro.core.model.PaperOrder
import com.stocklens.pro.core.model.PaperPosition
import com.stocklens.pro.core.model.Portfolio
import com.stocklens.pro.core.model.PortfolioAnalyticsSummary
import com.stocklens.pro.core.model.PortfolioTransaction
import com.stocklens.pro.core.model.PriceAlert
import com.stocklens.pro.core.model.SavedScreener
import com.stocklens.pro.core.model.SectorSummary
import com.stocklens.pro.core.model.StockDetail
import com.stocklens.pro.core.model.StockSummary
import com.stocklens.pro.core.model.ThemeMode
import com.stocklens.pro.core.model.TransactionType
import com.stocklens.pro.core.model.UserPreferences
import com.stocklens.pro.core.model.Watchlist
import com.stocklens.pro.core.model.WatchlistItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StockLensRepository @Inject constructor(
    private val dao: StockLensDao,
    private val prefs: UserPreferencesDataSource
) {
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        initScope.launch { seedDefaultsIfEmpty() }
    }

    private suspend fun seedDefaultsIfEmpty() {
        val now = System.currentTimeMillis()
        // Cache stocks in Room for offline-first proof
        val cachedEntities = DeterministicDemoDataProvider.allStocks.map { s ->
            CachedStockEntity(
                symbol = s.symbol,
                companyName = s.companyName,
                exchange = s.exchange.name,
                sector = s.sector,
                price = s.price,
                changePercent = s.changePercent,
                marketCapCr = s.fundamentals.marketCapCr,
                updatedAtUtc = now
            )
        }
        dao.upsertCachedStocks(cachedEntities)

        if (dao.observeWatchlists().first().isEmpty()) {
            val coreId = "wl_core"
            val techId = "wl_tech"
            dao.upsertWatchlist(WatchlistEntity(coreId, "Core Compounders", false, null, now))
            dao.upsertWatchlist(WatchlistEntity(techId, "High ROCE Screener", true, "ROCE > 22 AND DebtToEquity < 0.5", now + 1))
            listOf("HDFCBANK", "INFY", "TCS", "RELIANCE", "SUNPHARMA", "LT").forEachIndexed { idx, sym ->
                dao.upsertWatchlistItem(WatchlistItemEntity(coreId, sym, idx, "Core", "Research candidate", now))
            }
        }

        if (dao.observePortfolios().first().isEmpty()) {
            val pId = "pf_main"
            dao.upsertPortfolio(PortfolioEntity(pId, "Core Equity Research", "Sample demo portfolio for analytics", now))
            val day = 86_400_000L
            listOf(
                PortfolioTransactionEntity("tx1", pId, "INFY", "BUY", "25", "1520.00", "25.00", now - 280 * day, "Initial research lot"),
                PortfolioTransactionEntity("tx2", pId, "HDFCBANK", "BUY", "20", "1580.00", "25.00", now - 240 * day, "Banking core"),
                PortfolioTransactionEntity("tx3", pId, "SUNPHARMA", "BUY", "18", "1490.00", "20.00", now - 200 * day, "Pharma allocation"),
                PortfolioTransactionEntity("tx4", pId, "LT", "BUY", "10", "3290.00", "25.00", now - 160 * day, "Infra proxy"),
                PortfolioTransactionEntity("tx5", pId, "TCS", "BUY", "8", "3780.00", "25.00", now - 120 * day, "IT bellwether"),
                PortfolioTransactionEntity("tx6", pId, "INFY", "DIVIDEND", "25", "20.00", "0.00", now - 60 * day, "Interim dividend")
            ).forEach { dao.upsertTransaction(it) }
        }

        if (dao.observeSavedScreeners().first().isEmpty()) {
            dao.upsertSavedScreener(
                SavedScreenerEntity(
                    id = "scr_demo_1",
                    name = "Quality + Low Debt",
                    expression = "ROCE > 20 AND DebtToEquity < 0.5 AND RevenueGrowth3Y > 12",
                    description = "Balanced capital efficiency screen",
                    createdAtUtc = now,
                    updatedAtUtc = now,
                    lastMatchCount = executeScreener("ROCE > 20 AND DebtToEquity < 0.5 AND RevenueGrowth3Y > 12").size
                )
            )
        }

        if (dao.observeAlerts().first().isEmpty()) {
            dao.upsertAlert(PriceAlertEntity("al1", "INFY", AlertConditionType.RSI_BELOW.name, 40.0, 60, true, null, "Pullback watch", now))
            dao.upsertAlert(PriceAlertEntity("al2", "HDFCBANK", AlertConditionType.PRICE_ABOVE.name, 1750.0, 60, true, null, "Resistance watch", now))
            dao.upsertAlert(PriceAlertEntity("al3", "RELIANCE", AlertConditionType.VOLUME_SPIKE.name, 1.5, 120, true, null, "Institutional activity", now))
        }
    }

    // Preferences
    val userPreferences: Flow<UserPreferences> = prefs.preferences
    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setDataMode(mode: DataMode) = prefs.setDataMode(mode)
    suspend fun setDashboardOrder(order: List<String>) = prefs.setDashboardOrder(order)
    suspend fun toggleDashboardSection(id: String) = prefs.toggleSectionVisibility(id)
    suspend fun setDefaultChartType(type: ChartType) = prefs.setDefaultChartType(type)
    suspend fun setDefaultIndicators(set: Set<IndicatorType>) = prefs.setDefaultIndicators(set)
    suspend fun setHaptics(enabled: Boolean) = prefs.setHaptics(enabled)
    suspend fun setPrivacyMode(enabled: Boolean) = prefs.setPrivacyMode(enabled)
    suspend fun setApiBaseUrl(url: String) = prefs.setApiBaseUrl(url)
    suspend fun signInDemoEmail(email: String) = prefs.setAuthSession(email.trim(), false)
    suspend fun continueAsGuest() = prefs.setAuthSession(null, true)

    // Market & Stocks
    fun getIndices(): List<MarketIndex> = DeterministicDemoDataProvider.getIndices()
    fun getBreadth(): MarketBreadth = DeterministicDemoDataProvider.getMarketBreadth()
    fun getSectors(): List<SectorSummary> = DeterministicDemoDataProvider.getSectorSummaries()
    fun getAllStocks(): List<StockSummary> = DeterministicDemoDataProvider.allStocks
    fun getStockDetail(symbol: String): StockDetail? = DeterministicDemoDataProvider.getStockDetail(symbol)
    fun getCorporateActions(): List<CorporateAction> = DeterministicDemoDataProvider.getAllCorporateActions()

    fun searchStocks(query: String, exchangeFilter: String? = null): List<StockSummary> {
        val q = query.trim().lowercase()
        val base = getAllStocks().filter { exchangeFilter == null || exchangeFilter == "ALL" || it.exchange.name == exchangeFilter }
        if (q.isEmpty()) return base.take(25)
        return base.mapNotNull { s ->
            val score = when {
                s.symbol.lowercase() == q -> 100
                s.symbol.lowercase().startsWith(q) -> 90
                s.companyName.lowercase().startsWith(q) -> 80
                s.symbol.lowercase().contains(q) -> 70
                s.companyName.lowercase().contains(q) -> 60
                s.isin.lowercase().contains(q) -> 55
                s.sector.lowercase().contains(q) -> 45
                s.industry.lowercase().contains(q) -> 40
                fuzzyContains(s.companyName.lowercase(), q) || fuzzyContains(s.symbol.lowercase(), q) -> 25
                else -> 0
            }
            if (score > 0) score to s else null
        }.sortedByDescending { it.first }.map { it.second }
    }

    private fun fuzzyContains(text: String, pattern: String): Boolean {
        if (pattern.length < 3) return false
        var pi = 0
        for (ch in text) {
            if (ch == pattern[pi]) {
                pi++
                if (pi == pattern.length) return true
            }
        }
        return false
    }

    // Recent Searches & Recently Viewed
    val recentSearches: Flow<List<String>> = dao.observeRecentSearches().map { list -> list.map { it.query } }
    suspend fun addRecentSearch(query: String) {
        if (query.isNotBlank()) dao.upsertRecentSearch(RecentSearchEntity(query.trim(), System.currentTimeMillis()))
    }
    suspend fun clearRecentSearches() = dao.clearRecentSearches()

    val recentlyViewed: Flow<List<String>> = dao.observeRecentlyViewed().map { list -> list.map { it.symbol } }
    suspend fun markViewed(symbol: String) = dao.upsertRecentlyViewed(RecentlyViewedEntity(symbol, System.currentTimeMillis()))

    // Notes
    fun observeNote(symbol: String): Flow<String> = dao.observeNote(symbol).map { it?.content ?: "" }
    suspend fun saveNote(symbol: String, content: String) = dao.upsertNote(ResearchNoteEntity(symbol, content, System.currentTimeMillis()))

    // Chart Drawings
    fun observeDrawings(symbol: String): Flow<List<ChartDrawing>> = dao.observeChartDrawings(symbol).map { list ->
        list.map {
            ChartDrawing(
                id = it.id,
                symbol = it.symbol,
                type = runCatching { DrawingToolType.valueOf(it.type) }.getOrDefault(DrawingToolType.HORIZONTAL_LINE),
                startIndex = it.startIndex,
                startPrice = it.startPrice,
                endIndex = it.endIndex,
                endPrice = it.endPrice,
                label = it.label
            )
        }
    }
    suspend fun addDrawing(d: ChartDrawing) {
        dao.upsertChartDrawing(ChartDrawingEntity(d.id, d.symbol, d.type.name, d.startIndex, d.startPrice, d.endIndex, d.endPrice, d.label))
    }
    suspend fun deleteDrawing(id: String) = dao.deleteChartDrawing(id)

    // Screener
    fun executeScreener(expression: String): List<StockSummary> {
        val parsed = ScreenerExpressionParser.parse(expression)
        return if (parsed is ScreenerExpressionParser.ParseResult.Ok) {
            getAllStocks().filter { ScreenerExpressionParser.evaluate(parsed.ast, it) }
        } else emptyList()
    }

    fun validateScreener(expression: String): String? {
        return when (val r = ScreenerExpressionParser.parse(expression)) {
            is ScreenerExpressionParser.ParseResult.Ok -> null
            is ScreenerExpressionParser.ParseResult.Err -> r.message
        }
    }

    val savedScreeners: Flow<List<SavedScreener>> = dao.observeSavedScreeners().map { list ->
        list.map { SavedScreener(it.id, it.name, it.expression, it.description, it.createdAtUtc, it.updatedAtUtc, it.lastMatchCount) }
    }

    suspend fun saveScreener(name: String, expression: String, description: String = "", id: String? = null) {
        val now = System.currentTimeMillis()
        val matches = executeScreener(expression).size
        dao.upsertSavedScreener(
            SavedScreenerEntity(
                id = id ?: UUID.randomUUID().toString(),
                name = name.trim(),
                expression = expression.trim(),
                description = description.trim(),
                createdAtUtc = now,
                updatedAtUtc = now,
                lastMatchCount = matches
            )
        )
    }

    suspend fun deleteScreener(id: String) = dao.deleteSavedScreener(id)

    fun exportStocksCsv(stocks: List<StockSummary>): String {
        val header = "Symbol,Company,Exchange,Sector,Price,ChangePct,MarketCapCr,PE,PB,ROE,ROCE,DebtToEquity,RSI14"
        val rows = stocks.map { s ->
            listOf(
                s.symbol, s.companyName, s.exchange.name, s.sector,
                s.price, s.changePercent, s.fundamentals.marketCapCr,
                s.fundamentals.pe ?: "", s.fundamentals.pb ?: "",
                s.fundamentals.roe ?: "", s.fundamentals.roce ?: "",
                s.fundamentals.debtToEquity ?: "", s.technicals.rsi14 ?: ""
            ).joinToString(",") { it.toString().escapeCsv() }
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    // Watchlists
    val watchlists: Flow<List<Watchlist>> = dao.observeWatchlists().map { list ->
        list.map { Watchlist(it.id, it.name, it.isDynamic, it.dynamicExpression, it.createdAtUtc) }
    }

    val watchlistItems: Flow<List<WatchlistItem>> = dao.observeAllWatchlistItems().map { list ->
        list.map { WatchlistItem(it.watchlistId, it.symbol, it.sortOrder, it.tag, it.note, it.addedAtUtc) }
    }

    suspend fun createWatchlist(name: String, dynamicExpr: String? = null) {
        dao.upsertWatchlist(
            WatchlistEntity(
                id = UUID.randomUUID().toString(),
                name = name.trim(),
                isDynamic = !dynamicExpr.isNullOrBlank(),
                dynamicExpression = dynamicExpr?.takeIf { it.isNotBlank() },
                createdAtUtc = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteWatchlist(id: String) = dao.deleteWatchlist(id)

    suspend fun addToWatchlist(watchlistId: String, symbol: String, tag: String = "", note: String = "") {
        val items = dao.observeAllWatchlistItems().first().filter { it.watchlistId == watchlistId }
        val nextOrder = (items.maxOfOrNull { it.sortOrder } ?: -1) + 1
        dao.upsertWatchlistItem(WatchlistItemEntity(watchlistId, symbol, nextOrder, tag, note, System.currentTimeMillis()))
    }

    suspend fun removeFromWatchlist(watchlistId: String, symbol: String) = dao.deleteWatchlistItem(watchlistId, symbol)

    suspend fun moveWatchlistItem(watchlistId: String, symbol: String, direction: Int) {
        val items = dao.observeAllWatchlistItems().first()
            .filter { it.watchlistId == watchlistId }
            .sortedBy { it.sortOrder }
            .toMutableList()
        val idx = items.indexOfFirst { it.symbol == symbol }
        val target = idx + direction
        if (idx < 0 || target !in items.indices) return
        val swapped = items[idx]
        items[idx] = items[target]
        items[target] = swapped
        items.forEachIndexed { i, it -> dao.upsertWatchlistItem(it.copy(sortOrder = i)) }
    }

    // Portfolios
    val portfolios: Flow<List<Portfolio>> = dao.observePortfolios().map { list ->
        list.map { Portfolio(it.id, it.name, it.description, it.createdAtUtc) }
    }

    val portfolioTransactions: Flow<List<PortfolioTransaction>> = dao.observeAllTransactions().map { list ->
        list.map {
            PortfolioTransaction(
                id = it.id,
                portfolioId = it.portfolioId,
                symbol = it.symbol,
                type = runCatching { TransactionType.valueOf(it.type) }.getOrDefault(TransactionType.BUY),
                quantity = it.quantity.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                price = it.price.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                fees = it.fees.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                dateEpochMillis = it.dateEpochMillis,
                note = it.note
            )
        }
    }

    fun calculatePortfolio(transactions: List<PortfolioTransaction>): PortfolioAnalyticsSummary {
        return PortfolioCalculator.calculate(transactions, getAllStocks().associateBy { it.symbol })
    }

    suspend fun createPortfolio(name: String, description: String = "") {
        dao.upsertPortfolio(PortfolioEntity(UUID.randomUUID().toString(), name.trim(), description.trim(), System.currentTimeMillis()))
    }

    suspend fun addTransaction(
        portfolioId: String,
        symbol: String,
        type: TransactionType,
        quantity: BigDecimal,
        price: BigDecimal,
        fees: BigDecimal = BigDecimal.ZERO,
        note: String = ""
    ) {
        dao.upsertTransaction(
            PortfolioTransactionEntity(
                id = UUID.randomUUID().toString(),
                portfolioId = portfolioId,
                symbol = symbol.uppercase(),
                type = type.name,
                quantity = quantity.toPlainString(),
                price = price.toPlainString(),
                fees = fees.toPlainString(),
                dateEpochMillis = System.currentTimeMillis(),
                note = note
            )
        )
    }

    suspend fun deleteTransaction(id: String) = dao.deleteTransaction(id)

    fun exportPortfolioCsv(transactions: List<PortfolioTransaction>): String {
        val header = "Date,Symbol,Type,Quantity,Price,Fees,Note"
        val rows = transactions.map { t ->
            listOf(t.dateEpochMillis, t.symbol, t.type.name, t.quantity, t.price, t.fees, t.note)
                .joinToString(",") { it.toString().escapeCsv() }
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    // Backtesting
    fun runBacktest(config: BacktestConfig): BacktestResult {
        return BacktestingEngine.run(config, DeterministicDemoDataProvider.dailySeriesMap)
    }

    // Paper Trading
    val paperAccount: Flow<PaperAccount> = prefs.paperCashFlow.map { (cash, realized, fees) ->
        PaperAccount(initialCash = 1_000_000.0, availableCash = cash, realizedPnl = realized, totalFeesPaid = fees)
    }

    val paperOrders: Flow<List<PaperOrder>> = dao.observePaperOrders().map { list ->
        list.map {
            PaperOrder(
                id = it.id,
                symbol = it.symbol,
                side = runCatching { OrderSide.valueOf(it.side) }.getOrDefault(OrderSide.BUY),
                orderType = runCatching { OrderType.valueOf(it.orderType) }.getOrDefault(OrderType.MARKET),
                quantity = it.quantity,
                triggerPrice = it.triggerPrice,
                filledPrice = it.filledPrice,
                brokerage = it.brokerage,
                status = runCatching { OrderStatus.valueOf(it.status) }.getOrDefault(OrderStatus.FILLED),
                journalNote = it.journalNote,
                createdAtUtc = it.createdAtUtc,
                filledAtUtc = it.filledAtUtc
            )
        }
    }

    suspend fun placePaperOrder(
        symbol: String,
        side: OrderSide,
        orderType: OrderType,
        quantity: Int,
        limitPrice: Double?,
        journalNote: String
    ): Result<PaperOrder> {
        if (quantity <= 0) return Result.failure(IllegalArgumentException("Quantity must be greater than 0"))
        val stock = getAllStocks().find { it.symbol.equals(symbol, true) }
            ?: return Result.failure(IllegalArgumentException("Unknown symbol: $symbol"))
        val fillPrice = if (orderType == OrderType.MARKET) stock.price else (limitPrice ?: stock.price)
        val shouldFill = when (orderType) {
            OrderType.MARKET -> true
            OrderType.LIMIT -> (side == OrderSide.BUY && stock.price <= fillPrice) || (side == OrderSide.SELL && stock.price >= fillPrice)
            OrderType.STOP -> (side == OrderSide.BUY && stock.price >= fillPrice) || (side == OrderSide.SELL && stock.price <= fillPrice)
        }
        val notional = fillPrice * quantity
        val brokerage = (notional * 0.0005).coerceAtMost(20.0)
        val (cash, realized, fees) = prefs.paperCashFlow.first()

        if (shouldFill) {
            if (side == OrderSide.BUY && cash < notional + brokerage) {
                return Result.failure(IllegalArgumentException("Insufficient virtual cash"))
            }
            val newCash = if (side == OrderSide.BUY) cash - notional - brokerage else cash + notional - brokerage
            prefs.updatePaperCash(newCash, realized, fees + brokerage)
        }

        val now = System.currentTimeMillis()
        val order = PaperOrder(
            id = UUID.randomUUID().toString(),
            symbol = stock.symbol,
            side = side,
            orderType = orderType,
            quantity = quantity,
            triggerPrice = limitPrice,
            filledPrice = if (shouldFill) fillPrice else null,
            brokerage = brokerage,
            status = if (shouldFill) OrderStatus.FILLED else OrderStatus.OPEN,
            journalNote = journalNote,
            createdAtUtc = now,
            filledAtUtc = if (shouldFill) now else null
        )
        dao.upsertPaperOrder(
            PaperOrderEntity(
                order.id, order.symbol, order.side.name, order.orderType.name, order.quantity,
                order.triggerPrice, order.filledPrice, order.brokerage, order.status.name,
                order.journalNote, order.createdAtUtc, order.filledAtUtc
            )
        )
        return Result.success(order)
    }

    suspend fun resetPaperTrading() {
        dao.clearPaperOrders()
        prefs.updatePaperCash(1_000_000.0, 0.0, 0.0)
    }

    fun computePaperPositions(orders: List<PaperOrder>): List<PaperPosition> {
        val qtyMap = mutableMapOf<String, Int>()
        val costMap = mutableMapOf<String, Double>()
        orders.filter { it.status == OrderStatus.FILLED }.sortedBy { it.createdAtUtc }.forEach { o ->
            val p = o.filledPrice ?: return@forEach
            val prevQ = qtyMap.getOrDefault(o.symbol, 0)
            val prevC = costMap.getOrDefault(o.symbol, 0.0)
            if (o.side == OrderSide.BUY) {
                qtyMap[o.symbol] = prevQ + o.quantity
                costMap[o.symbol] = prevC + p * o.quantity
            } else {
                val sold = minOf(prevQ, o.quantity)
                val avg = if (prevQ > 0) prevC / prevQ else 0.0
                qtyMap[o.symbol] = (prevQ - sold).coerceAtLeast(0)
                costMap[o.symbol] = (prevC - avg * sold).coerceAtLeast(0.0)
            }
        }
        val bySym = getAllStocks().associateBy { it.symbol }
        return qtyMap.filter { it.value > 0 }.map { (sym, q) ->
            val avg = costMap.getOrDefault(sym, 0.0) / q
            val curr = bySym[sym]?.price ?: avg
            val pnl = (curr - avg) * q
            val pct = if (avg > 0) (curr - avg) / avg * 100.0 else 0.0
            PaperPosition(sym, q, avg, curr, pnl, pct)
        }
    }

    // Alerts
    val alerts: Flow<List<PriceAlert>> = dao.observeAlerts().map { list ->
        list.map {
            PriceAlert(
                it.id, it.symbol,
                runCatching { AlertConditionType.valueOf(it.conditionType) }.getOrDefault(AlertConditionType.PRICE_ABOVE),
                it.threshold, it.cooldownMinutes, it.enabled, it.lastTriggeredUtc, it.note, it.createdAtUtc
            )
        }
    }

    val alertEvents: Flow<List<AlertEvent>> = dao.observeAlertEvents().map { list ->
        list.map { AlertEvent(it.id, it.alertId, it.symbol, it.message, it.triggeredAtUtc) }
    }

    suspend fun createAlert(symbol: String, type: AlertConditionType, threshold: Double, note: String = "") {
        dao.upsertAlert(
            PriceAlertEntity(UUID.randomUUID().toString(), symbol.uppercase(), type.name, threshold, 60, true, null, note, System.currentTimeMillis())
        )
    }

    suspend fun toggleAlert(alert: PriceAlert) {
        dao.upsertAlert(
            PriceAlertEntity(alert.id, alert.symbol, alert.conditionType.name, alert.threshold, alert.cooldownMinutes, !alert.enabled, alert.lastTriggeredUtc, alert.note, alert.createdAtUtc)
        )
    }

    suspend fun deleteAlert(id: String) = dao.deleteAlert(id)

    suspend fun evaluateAlertsNow(): Int {
        val stocks = getAllStocks().associateBy { it.symbol }
        val active = dao.observeAlerts().first().filter { it.enabled }
        val now = System.currentTimeMillis()
        var triggered = 0
        for (a in active) {
            val s = stocks[a.symbol] ?: continue
            val type = runCatching { AlertConditionType.valueOf(a.conditionType) }.getOrNull() ?: continue
            val hit = when (type) {
                AlertConditionType.PRICE_ABOVE -> s.price >= a.threshold
                AlertConditionType.PRICE_BELOW -> s.price <= a.threshold
                AlertConditionType.CHANGE_PCT_ABOVE -> s.changePercent >= a.threshold
                AlertConditionType.CHANGE_PCT_BELOW -> s.changePercent <= a.threshold
                AlertConditionType.VOLUME_SPIKE -> s.technicals.relativeVolume >= a.threshold
                AlertConditionType.RSI_BELOW -> (s.technicals.rsi14 ?: 50.0) <= a.threshold
                AlertConditionType.RSI_ABOVE -> (s.technicals.rsi14 ?: 50.0) >= a.threshold
                AlertConditionType.WEEK_52_HIGH -> s.technicals.distFrom52WHighPct >= -3.0
                AlertConditionType.WEEK_52_LOW -> s.technicals.distFrom52WLowPct <= 6.0
                AlertConditionType.SCREENER_MATCH, AlertConditionType.EARNINGS -> true
            }
            val cooldownMs = a.cooldownMinutes * 60_000L
            val lastTrig = a.lastTriggeredUtc
            if (hit && (lastTrig == null || now - lastTrig > cooldownMs)) {
                triggered++
                dao.upsertAlert(a.copy(lastTriggeredUtc = now))
                dao.upsertAlertEvent(
                    AlertEventEntity(UUID.randomUUID().toString(), a.id, a.symbol, "${a.symbol} triggered ${type.label} (${a.threshold})", now)
                )
            }
        }
        return triggered
    }

    // News & Bookmarks
    val bookmarkedNewsIds: Flow<Set<String>> = dao.observeBookmarkedNews().map { list -> list.map { it.articleId }.toSet() }
    fun getNewsArticles(bookmarked: Set<String>): List<NewsArticle> {
        return DeterministicDemoDataProvider.getNewsArticles().map { it.copy(isBookmarked = it.id in bookmarked) }
    }
    suspend fun toggleBookmark(articleId: String, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) dao.deleteBookmark(articleId)
        else dao.upsertBookmark(BookmarkedNewsEntity(articleId, System.currentTimeMillis()))
    }

    // Lens AI
    fun askLensAi(prompt: String): LensAiMessage {
        return LensAiEngine.respond(prompt, getAllStocks())
    }
}
