package com.stocklens.pro.core.model

data class MarketIndex(
    val symbol: String,
    val name: String,
    val exchange: Exchange,
    val value: Double,
    val change: Double,
    val changePercent: Double,
    val open: Double,
    val high: Double,
    val low: Double,
    val previousClose: Double,
    val sparkline: List<Double>,
    val isGlobal: Boolean = false,
    val timestampUtc: Long = 0L,
    val dataMode: DataMode = DataMode.DEMO
)

data class MarketBreadth(
    val advances: Int,
    val declines: Int,
    val unchanged: Int,
    val high52WCount: Int,
    val low52WCount: Int,
    val sentimentScore: Double,
    val sentimentLabel: String,
    val vixValue: Double,
    val vixChangePercent: Double
) {
    val advanceDeclineRatio: Double
        get() = if (declines == 0) advances.toDouble() else advances.toDouble() / declines.toDouble()
}

data class SectorSummary(
    val name: String,
    val change1D: Double,
    val change1W: Double,
    val change1M: Double,
    val benchmarkAlpha1M: Double,
    val marketCapCr: Double,
    val avgPe: Double,
    val advances: Int,
    val declines: Int,
    val leadingSymbol: String,
    val laggingSymbol: String
)

data class OHLCVBar(
    val timestampMillis: Long,
    val dateLabel: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
)

data class FundamentalMetrics(
    val marketCapCr: Double,
    val enterpriseValueCr: Double?,
    val pe: Double?,
    val forwardPe: Double?,
    val pb: Double?,
    val ps: Double?,
    val peg: Double?,
    val evEbitda: Double?,
    val eps: Double?,
    val epsGrowth1Y: Double?,
    val roe: Double?,
    val roce: Double?,
    val roa: Double?,
    val roic: Double?,
    val debtToEquity: Double?,
    val interestCoverage: Double?,
    val currentRatio: Double?,
    val quickRatio: Double?,
    val grossMargin: Double?,
    val operatingMargin: Double?,
    val netMargin: Double?,
    val ebitdaMargin: Double?,
    val revenueGrowth1Y: Double?,
    val revenueGrowth3Y: Double?,
    val profitGrowth1Y: Double?,
    val profitGrowth3Y: Double?,
    val freeCashFlowCr: Double?,
    val fcfYield: Double?,
    val dividendYield: Double?,
    val dividendPayout: Double?,
    val promoterHolding: Double?,
    val promoterPledge: Double?,
    val fiiHolding: Double?,
    val diiHolding: Double?,
    val institutionalChangeQoQ: Double?
)

data class TechnicalSnapshot(
    val rsi14: Double?,
    val macd: Double?,
    val macdSignal: Double?,
    val macdHistogram: Double?,
    val sma20: Double?,
    val sma50: Double?,
    val sma200: Double?,
    val ema20: Double?,
    val ema50: Double?,
    val bbUpper: Double?,
    val bbMiddle: Double?,
    val bbLower: Double?,
    val atr14: Double?,
    val adx14: Double?,
    val stochasticK: Double?,
    val stochasticD: Double?,
    val cci20: Double?,
    val obv: Double?,
    val mfi14: Double?,
    val vwap: Double?,
    val relativeVolume: Double,
    val historicalVolatility30D: Double,
    val distFrom52WHighPct: Double,
    val distFrom52WLowPct: Double,
    val return1W: Double,
    val return1M: Double,
    val return3M: Double,
    val return6M: Double,
    val return1Y: Double,
    val goldenCross: Boolean,
    val deathCross: Boolean,
    val volumeBreakout: Boolean,
    val priceBreakout: Boolean
)

data class StockSummary(
    val symbol: String,
    val isin: String,
    val companyName: String,
    val exchange: Exchange,
    val sector: String,
    val industry: String,
    val price: Double,
    val previousClose: Double,
    val change: Double,
    val changePercent: Double,
    val open: Double,
    val high: Double,
    val low: Double,
    val volume: Long,
    val avgVolume: Long,
    val high52W: Double,
    val low52W: Double,
    val weekChangePercent: Double,
    val monthChangePercent: Double,
    val sparkline: List<Double>,
    val fundamentals: FundamentalMetrics,
    val technicals: TechnicalSnapshot,
    val website: String,
    val description: String,
    val dataMode: DataMode = DataMode.DEMO,
    val lastUpdatedUtc: Long = 0L,
    val isGapUp: Boolean = false,
    val isGapDown: Boolean = false
)

data class FinancialStatementRow(
    val period: String,
    val isConsolidated: Boolean,
    val revenueCr: Double,
    val operatingExpenseCr: Double,
    val ebitdaCr: Double,
    val depreciationCr: Double,
    val ebitCr: Double,
    val interestCr: Double,
    val taxCr: Double,
    val netProfitCr: Double,
    val eps: Double,
    val totalAssetsCr: Double,
    val equityCr: Double,
    val totalDebtCr: Double,
    val cashCr: Double,
    val currentAssetsCr: Double,
    val currentLiabilitiesCr: Double,
    val operatingCashFlowCr: Double,
    val capexCr: Double,
    val freeCashFlowCr: Double
)

data class ShareholdingRecord(
    val quarter: String,
    val promoterPct: Double,
    val fiiPct: Double,
    val diiPct: Double,
    val publicPct: Double,
    val pledgedPct: Double
)

data class CorporateAction(
    val id: String,
    val symbol: String,
    val companyName: String,
    val type: String, // Dividend, Split, Bonus, Earnings, AGM, IPO
    val exDate: String,
    val details: String,
    val amountOrRatio: String? = null
)

data class DuPontBreakdown(
    val netProfitMargin: Double,
    val assetTurnover: Double,
    val equityMultiplier: Double,
    val computedRoe: Double
)

data class PiotroskiResult(
    val score: Int,
    val maxScore: Int = 9,
    val criteria: List<Pair<String, Boolean>>
)

data class AltmanZResult(
    val zScore: Double,
    val zone: String,
    val variant: String,
    val disclaimer: String
)

data class FundamentalAnalytics(
    val dupont: DuPontBreakdown?,
    val piotroski: PiotroskiResult?,
    val altmanZ: AltmanZResult?,
    val revenueCagr3Y: Double?,
    val profitCagr3Y: Double?,
    val fcfConversionPct: Double?,
    val valuationNote: String
)

data class StockDetail(
    val summary: StockSummary,
    val barsDaily: List<OHLCVBar>,
    val barsIntraday: List<OHLCVBar>,
    val quarterlyResults: List<FinancialStatementRow>,
    val annualResults: List<FinancialStatementRow>,
    val standaloneAnnualResults: List<FinancialStatementRow>,
    val shareholding: List<ShareholdingRecord>,
    val corporateActions: List<CorporateAction>,
    val peers: List<StockSummary>,
    val analytics: FundamentalAnalytics,
    val note: String = ""
)

data class ChartDrawing(
    val id: String,
    val symbol: String,
    val type: DrawingToolType,
    val startIndex: Int,
    val startPrice: Double,
    val endIndex: Int,
    val endPrice: Double,
    val label: String = ""
)
