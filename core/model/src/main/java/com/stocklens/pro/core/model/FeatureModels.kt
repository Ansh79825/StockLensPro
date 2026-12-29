package com.stocklens.pro.core.model

import java.math.BigDecimal

// Screener models
enum class ScreenerOperator(val symbol: String) {
    GT(">"),
    GTE(">="),
    LT("<"),
    LTE("<="),
    EQ("="),
    NEQ("!="),
    BETWEEN("BETWEEN"),
    CROSSES_ABOVE("CROSSES ABOVE"),
    CROSSES_BELOW("CROSSES BELOW")
}

data class ScreenerFilterCondition(
    val id: String,
    val field: String,
    val operator: ScreenerOperator,
    val value: String,
    val secondValue: String? = null
)

data class ScreenerPreset(
    val id: String,
    val name: String,
    val category: String,
    val expression: String,
    val description: String,
    val educationalNote: String
)

data class SavedScreener(
    val id: String,
    val name: String,
    val expression: String,
    val description: String = "",
    val createdAtUtc: Long,
    val updatedAtUtc: Long,
    val lastMatchCount: Int = 0
)

enum class ScreenerSortField(val label: String) {
    MARKET_CAP("Market Cap"),
    PRICE("Price"),
    CHANGE_PCT("1D %"),
    PE("P/E"),
    ROCE("ROCE"),
    ROE("ROE"),
    REVENUE_GROWTH_3Y("Rev 3Y"),
    DEBT_TO_EQUITY("D/E"),
    RSI("RSI 14"),
    VOLUME("Volume"),
    DIVIDEND_YIELD("Div Yield")
}

// Watchlist models
data class Watchlist(
    val id: String,
    val name: String,
    val isDynamic: Boolean = false,
    val dynamicExpression: String? = null,
    val createdAtUtc: Long
)

data class WatchlistItem(
    val watchlistId: String,
    val symbol: String,
    val sortOrder: Int,
    val tag: String = "",
    val note: String = "",
    val addedAtUtc: Long
)

// Portfolio models
enum class TransactionType(val label: String) {
    BUY("Buy"),
    SELL("Sell"),
    DIVIDEND("Dividend")
}

data class Portfolio(
    val id: String,
    val name: String,
    val description: String = "",
    val createdAtUtc: Long
)

data class PortfolioTransaction(
    val id: String,
    val portfolioId: String,
    val symbol: String,
    val type: TransactionType,
    val quantity: BigDecimal,
    val price: BigDecimal,
    val fees: BigDecimal = BigDecimal.ZERO,
    val dateEpochMillis: Long,
    val note: String = ""
)

data class PortfolioHolding(
    val symbol: String,
    val companyName: String,
    val sector: String,
    val quantity: BigDecimal,
    val avgCost: BigDecimal,
    val currentPrice: BigDecimal,
    val investedAmount: BigDecimal,
    val currentValue: BigDecimal,
    val unrealizedPnl: BigDecimal,
    val unrealizedPnlPct: Double,
    val dailyPnl: BigDecimal,
    val weightPct: Double
)

data class PortfolioAnalyticsSummary(
    val investedCapital: BigDecimal,
    val currentValue: BigDecimal,
    val totalRealizedPnl: BigDecimal,
    val totalUnrealizedPnl: BigDecimal,
    val totalDividends: BigDecimal,
    val dailyPnl: BigDecimal,
    val absoluteReturnPct: Double,
    val xirrPct: Double?,
    val twrPct: Double?,
    val volatilityAnnualPct: Double?,
    val maxDrawdownPct: Double?,
    val sharpeRatio: Double?,
    val benchmarkReturnPct: Double?,
    val hhiConcentration: Double,
    val sectorAllocation: List<Pair<String, Double>>,
    val equityCurve: List<Pair<String, Double>>,
    val holdings: List<PortfolioHolding>,
    val methodologyNote: String
)

// Backtesting models
data class BacktestConfig(
    val strategyName: String,
    val entryExpression: String,
    val exitExpression: String,
    val initialCapital: Double = 100_000.0,
    val positionSizePct: Double = 20.0,
    val maxPositions: Int = 5,
    val brokerageBps: Double = 10.0,
    val slippageBps: Double = 5.0,
    val stopLossPct: Double = 8.0,
    val takeProfitPct: Double = 20.0,
    val universeSymbols: List<String> = emptyList(),
    val lookbackDays: Int = 240
)

data class BacktestTrade(
    val symbol: String,
    val entryDate: String,
    val exitDate: String,
    val entryPrice: Double,
    val exitPrice: Double,
    val quantity: Int,
    val netPnl: Double,
    val returnPct: Double,
    val exitReason: String
)

data class BacktestResult(
    val id: String,
    val config: BacktestConfig,
    val totalReturnPct: Double,
    val benchmarkReturnPct: Double,
    val cagrPct: Double,
    val maxDrawdownPct: Double,
    val sharpeRatio: Double,
    val sortinoRatio: Double,
    val winRatePct: Double,
    val profitFactor: Double,
    val avgTradeReturnPct: Double,
    val totalTrades: Int,
    val equityCurve: List<Double>,
    val benchmarkCurve: List<Double>,
    val drawdownCurve: List<Double>,
    val monthlyReturns: Map<String, Double>,
    val trades: List<BacktestTrade>,
    val limitationsNote: String,
    val executedAtUtc: Long
)

// Paper trading models
enum class OrderSide(val label: String) { BUY("BUY"), SELL("SELL") }
enum class OrderType(val label: String) { MARKET("Market"), LIMIT("Limit"), STOP("Stop") }
enum class OrderStatus(val label: String) { OPEN("Open"), FILLED("Filled"), CANCELLED("Cancelled") }

data class PaperOrder(
    val id: String,
    val symbol: String,
    val side: OrderSide,
    val orderType: OrderType,
    val quantity: Int,
    val triggerPrice: Double?,
    val filledPrice: Double?,
    val brokerage: Double,
    val status: OrderStatus,
    val journalNote: String = "",
    val createdAtUtc: Long,
    val filledAtUtc: Long? = null
)

data class PaperPosition(
    val symbol: String,
    val quantity: Int,
    val avgPrice: Double,
    val currentPrice: Double,
    val unrealizedPnl: Double,
    val unrealizedPnlPct: Double
)

data class PaperAccount(
    val initialCash: Double = 1_000_000.0,
    val availableCash: Double = 1_000_000.0,
    val realizedPnl: Double = 0.0,
    val totalFeesPaid: Double = 0.0
)

// Alerts models
enum class AlertConditionType(val label: String) {
    PRICE_ABOVE("Price Above"),
    PRICE_BELOW("Price Below"),
    CHANGE_PCT_ABOVE("% Gain Above"),
    CHANGE_PCT_BELOW("% Drop Below"),
    VOLUME_SPIKE("Volume Spike (x Avg)"),
    RSI_BELOW("RSI Below"),
    RSI_ABOVE("RSI Above"),
    WEEK_52_HIGH("Near 52W High"),
    WEEK_52_LOW("Near 52W Low"),
    SCREENER_MATCH("Screener Match"),
    EARNINGS("Upcoming Earnings")
}

data class PriceAlert(
    val id: String,
    val symbol: String,
    val conditionType: AlertConditionType,
    val threshold: Double,
    val cooldownMinutes: Int = 60,
    val enabled: Boolean = true,
    val lastTriggeredUtc: Long? = null,
    val note: String = "",
    val createdAtUtc: Long
)

data class AlertEvent(
    val id: String,
    val alertId: String,
    val symbol: String,
    val message: String,
    val triggeredAtUtc: Long
)

// News models
enum class NewsCategory(val label: String) {
    ALL("All"),
    MARKET("Market"),
    COMPANY("Company"),
    SECTOR("Sector"),
    RESULTS("Results"),
    POLICY("Policy")
}

data class NewsArticle(
    val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val url: String,
    val category: NewsCategory,
    val relatedSymbols: List<String>,
    val publishedAtUtc: Long,
    val isBookmarked: Boolean = false
)

// Lens AI models
data class LensAiMessage(
    val id: String,
    val isUser: Boolean,
    val content: String,
    val suggestedScreenerExpression: String? = null,
    val citations: List<String> = emptyList(),
    val timestampUtc: Long,
    val isGroundedDemo: Boolean = true
)

// User / Settings models
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dataMode: DataMode = DataMode.DEMO,
    val dashboardSectionOrder: List<String> = DEFAULT_DASHBOARD_SECTIONS,
    val hiddenDashboardSections: Set<String> = emptySet(),
    val defaultChartType: ChartType = ChartType.CANDLESTICK,
    val defaultIndicators: Set<IndicatorType> = setOf(IndicatorType.SMA_20, IndicatorType.VOLUME),
    val apiBaseUrl: String = "http://10.0.2.2:8000/api/v1/",
    val userEmail: String? = null,
    val isGuest: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val offlineModeBannerEnabled: Boolean = true,
    val privacyMode: Boolean = false
) {
    companion object {
        val DEFAULT_DASHBOARD_SECTIONS = listOf(
            "indices",
            "breadth",
            "portfolio_preview",
            "movers",
            "sectors",
            "watchlist_preview",
            "events",
            "news",
            "recent"
        )
    }
}
