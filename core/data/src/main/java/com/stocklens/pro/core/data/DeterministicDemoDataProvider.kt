package com.stocklens.pro.core.data

import com.stocklens.pro.core.common.roundTo
import com.stocklens.pro.core.model.CorporateAction
import com.stocklens.pro.core.model.DataMode
import com.stocklens.pro.core.model.Exchange
import com.stocklens.pro.core.model.FinancialStatementRow
import com.stocklens.pro.core.model.FundamentalMetrics
import com.stocklens.pro.core.model.MarketBreadth
import com.stocklens.pro.core.model.MarketIndex
import com.stocklens.pro.core.model.NewsArticle
import com.stocklens.pro.core.model.NewsCategory
import com.stocklens.pro.core.model.OHLCVBar
import com.stocklens.pro.core.model.SectorSummary
import com.stocklens.pro.core.model.ShareholdingRecord
import com.stocklens.pro.core.model.StockDetail
import com.stocklens.pro.core.model.StockSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Deterministic DEMO dataset for Indian equity research (NSE/BSE).
 * Clearly flagged as DataMode.DEMO everywhere — NEVER misrepresented as live market prices.
 */
object DeterministicDemoDataProvider {

    private data class SeedSpec(
        val symbol: String,
        val name: String,
        val exchange: Exchange,
        val sector: String,
        val industry: String,
        val basePrice: Double,
        val marketCapCr: Double,
        val pe: Double?,
        val roe: Double,
        val roce: Double,
        val de: Double,
        val revG3Y: Double,
        val patG3Y: Double,
        val divYield: Double,
        val opMargin: Double,
        val promoter: Double,
        val pledge: Double,
        val fii: Double,
        val dii: Double,
        val drift: Double,
        val vol: Double
    )

    private val dateFmt = DateTimeFormatter.ofPattern("dd MMM")

    private val seeds: List<SeedSpec> = listOf(
        // IT & Technology
        SeedSpec("INFY", "Infosys Ltd", Exchange.NSE, "IT Services", "Software Consulting", 1785.0, 741200.0, 27.4, 31.8, 38.4, 0.09, 12.6, 11.4, 2.35, 21.8, 14.8, 0.0, 34.2, 36.1, 0.0005, 0.015),
        SeedSpec("TCS", "Tata Consultancy Services", Exchange.NSE, "IT Services", "Enterprise IT", 4120.0, 1490500.0, 31.2, 48.2, 56.5, 0.06, 11.8, 10.9, 1.48, 24.9, 71.8, 0.0, 12.5, 11.2, 0.0004, 0.013),
        SeedSpec("HCLTECH", "HCL Technologies", Exchange.NSE, "IT Services", "Digital Engineering", 1690.0, 458400.0, 26.8, 24.6, 30.2, 0.08, 13.4, 12.8, 3.10, 19.2, 60.8, 0.0, 19.1, 15.0, 0.0006, 0.016),
        SeedSpec("WIPRO", "Wipro Ltd", Exchange.NSE, "IT Services", "IT Consulting", 545.0, 284900.0, 23.1, 15.4, 18.2, 0.22, 7.2, 4.8, 0.92, 16.5, 72.9, 0.0, 7.3, 8.6, 0.0002, 0.017),
        SeedSpec("TECHM", "Tech Mahindra", Exchange.NSE, "IT Services", "Telecom IT", 1595.0, 155900.0, 34.5, 13.8, 16.9, 0.11, 8.1, 6.4, 2.15, 11.8, 35.1, 0.0, 24.4, 29.8, 0.0004, 0.019),
        SeedSpec("PERSISTENT", "Persistent Systems", Exchange.NSE, "IT Services", "Product Engineering", 5420.0, 83500.0, 58.2, 25.1, 31.4, 0.05, 29.4, 34.2, 0.55, 17.6, 30.7, 0.0, 24.8, 26.3, 0.0012, 0.022),
        SeedSpec("COFORGE", "Coforge Ltd", Exchange.NSE, "IT Services", "Cloud Services", 7180.0, 47800.0, 49.0, 23.4, 28.9, 0.12, 22.8, 24.1, 0.95, 16.9, 0.0, 0.0, 41.2, 46.8, 0.0010, 0.023),
        SeedSpec("KPITTECH", "KPIT Technologies", Exchange.NSE, "IT Services", "Auto Software", 1480.0, 40500.0, 55.4, 29.8, 36.2, 0.04, 34.5, 42.1, 0.45, 20.4, 39.5, 0.0, 21.8, 16.2, 0.0009, 0.025),
        // Banking & Financials
        SeedSpec("HDFCBANK", "HDFC Bank Ltd", Exchange.NSE, "Banking", "Private Bank", 1715.0, 1304500.0, 18.4, 15.8, 14.2, 0.0, 19.2, 16.5, 1.15, 29.5, 0.0, 0.0, 47.6, 34.8, 0.0003, 0.013),
        SeedSpec("ICICIBANK", "ICICI Bank Ltd", Exchange.NSE, "Banking", "Private Bank", 1295.0, 912800.0, 19.2, 17.9, 15.6, 0.0, 21.5, 28.4, 0.78, 32.1, 0.0, 0.0, 45.2, 44.1, 0.0008, 0.014),
        SeedSpec("SBIN", "State Bank of India", Exchange.NSE, "Banking", "Public Bank", 842.0, 751600.0, 10.6, 18.4, 13.8, 0.0, 16.8, 31.2, 1.62, 24.4, 57.5, 0.0, 11.2, 23.8, 0.0007, 0.017),
        SeedSpec("KOTAKBANK", "Kotak Mahindra Bank", Exchange.NSE, "Banking", "Private Bank", 1810.0, 359800.0, 19.8, 14.6, 13.2, 0.0, 16.4, 18.2, 0.14, 30.8, 25.9, 0.0, 36.4, 24.2, 0.0002, 0.015),
        SeedSpec("AXISBANK", "Axis Bank Ltd", Exchange.NSE, "Banking", "Private Bank", 1185.0, 366200.0, 13.8, 16.8, 14.0, 0.0, 18.5, 26.8, 0.12, 28.9, 8.2, 0.0, 52.4, 31.6, 0.0005, 0.016),
        SeedSpec("INDUSINDBK", "IndusInd Bank", Exchange.NSE, "Banking", "Private Bank", 1040.0, 81000.0, 9.8, 14.2, 12.1, 0.0, 15.2, 21.4, 1.45, 25.2, 16.5, 0.0, 34.8, 29.4, -0.0003, 0.022),
        SeedSpec("BAJFINANCE", "Bajaj Finance Ltd", Exchange.NSE, "Financials", "NBFC", 7240.0, 448200.0, 29.4, 21.2, 12.6, 3.4, 26.8, 24.5, 0.50, 36.2, 54.7, 0.0, 20.6, 14.9, 0.0006, 0.018),
        SeedSpec("JIOFIN", "Jio Financial Services", Exchange.NSE, "Financials", "Digital NBFC", 328.0, 208400.0, 118.0, 1.8, 2.1, 0.02, 14.0, 12.0, 0.0, 62.0, 47.1, 0.0, 16.8, 12.4, 0.0004, 0.024),
        // Energy, Oil & Power
        SeedSpec("RELIANCE", "Reliance Industries", Exchange.NSE, "Energy", "Conglomerate", 1285.0, 1738500.0, 24.6, 9.8, 11.4, 0.42, 15.2, 12.4, 0.40, 18.2, 50.3, 0.0, 21.8, 17.6, 0.0004, 0.014),
        SeedSpec("ONGC", "Oil & Natural Gas Corp", Exchange.NSE, "Energy", "Upstream Oil", 268.0, 337100.0, 7.2, 14.6, 15.8, 0.38, 12.4, 18.9, 4.65, 22.8, 58.9, 0.0, 8.2, 20.4, 0.0005, 0.019),
        SeedSpec("NTPC", "NTPC Ltd", Exchange.NSE, "Power", "Power Generation", 386.0, 374200.0, 17.8, 13.4, 10.6, 1.45, 13.8, 14.2, 2.12, 28.4, 51.1, 0.0, 18.2, 26.8, 0.0008, 0.017),
        SeedSpec("POWERGRID", "Power Grid Corp", Exchange.NSE, "Power", "Transmission", 318.0, 295800.0, 18.6, 18.2, 12.4, 1.38, 6.2, 7.8, 3.55, 86.2, 51.3, 0.0, 29.4, 15.8, 0.0006, 0.015),
        SeedSpec("TATAPOWER", "Tata Power Co", Exchange.NSE, "Power", "Integrated Power", 422.0, 134800.0, 34.2, 11.8, 10.2, 1.62, 16.4, 21.2, 0.48, 19.6, 46.9, 0.0, 9.8, 16.2, 0.0007, 0.022),
        SeedSpec("COALINDIA", "Coal India Ltd", Exchange.NSE, "Energy", "Mining", 448.0, 276100.0, 7.8, 44.5, 58.2, 0.09, 14.2, 28.6, 5.75, 34.2, 63.1, 0.0, 8.9, 22.8, 0.0005, 0.018),
        // Auto & Mobility
        SeedSpec("TATAMOTORS", "Tata Motors Ltd", Exchange.NSE, "Auto", "PV & EV", 865.0, 318400.0, 9.6, 32.4, 19.8, 0.96, 19.8, 42.5, 0.70, 14.2, 42.6, 0.0, 18.4, 16.9, 0.0003, 0.023),
        SeedSpec("MARUTI", "Maruti Suzuki India", Exchange.NSE, "Auto", "Passenger Vehicles", 12180.0, 382900.0, 26.4, 16.8, 21.2, 0.02, 18.4, 28.2, 1.02, 13.6, 58.2, 0.0, 19.2, 18.4, 0.0005, 0.015),
        SeedSpec("M&M", "Mahindra & Mahindra", Exchange.NSE, "Auto", "SUV & Tractors", 2940.0, 365600.0, 28.2, 19.4, 16.8, 0.85, 22.4, 29.5, 0.72, 16.4, 18.6, 0.0, 41.2, 26.8, 0.0010, 0.018),
        SeedSpec("BAJAJ-AUTO", "Bajaj Auto Ltd", Exchange.NSE, "Auto", "Two Wheelers", 9420.0, 262900.0, 31.8, 27.6, 35.8, 0.05, 16.2, 21.8, 0.86, 20.1, 55.0, 0.0, 14.2, 9.4, 0.0007, 0.017),
        SeedSpec("EICHERMOT", "Eicher Motors Ltd", Exchange.NSE, "Auto", "Premium Bikes", 4860.0, 133200.0, 31.4, 22.8, 29.4, 0.02, 20.2, 24.6, 1.05, 26.8, 49.1, 0.0, 26.8, 12.2, 0.0006, 0.018),
        // FMCG & Consumer
        SeedSpec("HINDUNILVR", "Hindustan Unilever", Exchange.NSE, "FMCG", "Personal Care", 2460.0, 577900.0, 55.8, 20.4, 27.8, 0.03, 7.8, 8.2, 1.72, 23.8, 61.9, 0.0, 12.8, 13.4, 0.0001, 0.012),
        SeedSpec("ITC", "ITC Ltd", Exchange.NSE, "FMCG", "Diversified FMCG", 478.0, 598400.0, 28.4, 28.2, 37.6, 0.01, 10.4, 12.8, 2.88, 36.8, 0.0, 0.0, 40.6, 44.2, 0.0004, 0.012),
        SeedSpec("NESTLEIND", "Nestle India Ltd", Exchange.NSE, "FMCG", "Packaged Food", 2320.0, 223600.0, 69.5, 98.4, 122.0, 0.08, 11.6, 13.2, 1.18, 24.2, 62.8, 0.0, 11.8, 9.6, 0.0002, 0.014),
        SeedSpec("BRITANNIA", "Britannia Industries", Exchange.NSE, "FMCG", "Bakery & Food", 5180.0, 124800.0, 56.2, 54.6, 49.2, 0.56, 9.2, 11.4, 1.42, 18.8, 50.6, 0.0, 17.8, 15.6, 0.0002, 0.014),
        SeedSpec("TITAN", "Titan Company Ltd", Exchange.NSE, "Consumer", "Jewellery & Watches", 3360.0, 298200.0, 82.4, 32.8, 25.4, 0.92, 24.2, 22.8, 0.32, 10.8, 52.9, 0.0, 18.4, 11.2, 0.0005, 0.017),
        SeedSpec("TRENT", "Trent Ltd", Exchange.NSE, "Consumer", "Fashion Retail", 6840.0, 243100.0, 148.0, 31.4, 28.2, 0.44, 48.6, 62.4, 0.05, 16.4, 37.0, 0.0, 27.6, 14.2, 0.0014, 0.024),
        SeedSpec("DMART", "Avenue Supermarts", Exchange.NSE, "Consumer", "Grocery Retail", 3840.0, 249800.0, 88.2, 14.2, 19.6, 0.04, 22.4, 19.8, 0.0, 8.2, 74.6, 0.0, 8.8, 8.2, 0.0003, 0.019),
        // Pharma & Healthcare
        SeedSpec("SUNPHARMA", "Sun Pharma Inds", Exchange.NSE, "Pharma", "Specialty Pharma", 1845.0, 442600.0, 41.2, 16.8, 19.6, 0.05, 13.8, 22.4, 0.74, 27.2, 54.5, 0.0, 18.0, 18.2, 0.0009, 0.014),
        SeedSpec("DRREDDY", "Dr. Reddy's Labs", Exchange.NSE, "Pharma", "Generics", 1290.0, 107600.0, 19.8, 19.4, 24.6, 0.08, 14.2, 26.8, 0.62, 26.8, 26.6, 0.0, 28.6, 22.4, 0.0006, 0.016),
        SeedSpec("CIPLA", "Cipla Ltd", Exchange.NSE, "Pharma", "Respiratory Pharma", 1510.0, 121900.0, 26.4, 15.8, 20.4, 0.02, 10.6, 19.2, 0.86, 25.4, 33.4, 0.0, 26.4, 24.8, 0.0007, 0.015),
        SeedSpec("DIVISLAB", "Divi's Laboratories", Exchange.NSE, "Pharma", "API Manufacturing", 5740.0, 152400.0, 79.4, 12.6, 16.4, 0.0, 11.4, 8.8, 0.52, 28.6, 51.9, 0.0, 17.8, 19.2, 0.0008, 0.018),
        SeedSpec("APOLLOHOSP", "Apollo Hospitals", Exchange.NSE, "Pharma", "Healthcare Delivery", 6980.0, 100300.0, 86.2, 15.2, 17.8, 0.54, 16.8, 24.2, 0.24, 13.8, 29.3, 14.2, 44.6, 19.4, 0.0008, 0.017),
        // Metals, Cement & Infra
        SeedSpec("TATASTEEL", "Tata Steel Ltd", Exchange.NSE, "Metals", "Integrated Steel", 148.0, 184800.0, 32.4, 6.2, 8.4, 0.94, 8.4, 5.2, 2.42, 11.4, 33.2, 0.0, 19.6, 22.8, 0.0001, 0.022),
        SeedSpec("JSWSTEEL", "JSW Steel Ltd", Exchange.NSE, "Metals", "Steel", 955.0, 233500.0, 29.8, 11.4, 12.6, 1.08, 14.2, 9.6, 0.78, 16.2, 44.8, 16.2, 25.4, 10.6, 0.0003, 0.020),
        SeedSpec("HINDALCO", "Hindalco Industries", Exchange.NSE, "Metals", "Aluminium & Copper", 648.0, 145600.0, 13.2, 11.8, 12.4, 0.58, 15.8, 18.4, 0.54, 12.6, 34.6, 0.0, 26.8, 24.6, 0.0006, 0.021),
        SeedSpec("LT", "Larsen & Toubro", Exchange.NSE, "Infra", "Engineering & EPC", 3640.0, 500400.0, 36.4, 15.6, 14.2, 1.24, 17.8, 19.4, 0.78, 12.4, 0.0, 0.0, 23.4, 38.6, 0.0007, 0.015),
        SeedSpec("ULTRACEMCO", "UltraTech Cement", Exchange.NSE, "Infra", "Cement", 11380.0, 328600.0, 46.8, 11.8, 14.2, 0.18, 14.6, 12.4, 0.62, 18.8, 60.0, 0.0, 18.2, 13.8, 0.0005, 0.015),
        SeedSpec("ADANIPORTS", "Adani Ports & SEZ", Exchange.NSE, "Infra", "Ports & Logistics", 1265.0, 273200.0, 27.6, 18.2, 14.6, 0.86, 22.8, 24.2, 0.48, 59.4, 65.9, 0.0, 15.2, 12.4, 0.0006, 0.024),
        // Telecom & Chemicals & Mid/Small Caps
        SeedSpec("BHARTIARTL", "Bharti Airtel Ltd", Exchange.NSE, "Telecom", "Wireless Telecom", 1620.0, 922800.0, 54.6, 16.4, 14.8, 2.38, 14.2, 48.0, 0.50, 52.8, 53.1, 0.0, 24.2, 19.4, 0.0010, 0.015),
        SeedSpec("PIDILITIND", "Pidilite Industries", Exchange.NSE, "Chemicals", "Adhesives", 3080.0, 156600.0, 78.2, 22.6, 29.8, 0.04, 16.2, 18.6, 0.52, 22.4, 69.8, 0.0, 11.6, 8.8, 0.0004, 0.015),
        SeedSpec("SRF", "SRF Ltd", Exchange.NSE, "Chemicals", "Specialty Chemicals", 2420.0, 71700.0, 48.4, 12.4, 14.8, 0.42, 14.8, 11.2, 0.30, 19.8, 50.3, 0.0, 19.4, 16.8, 0.0002, 0.019),
        SeedSpec("DEEPAKNTR", "Deepak Nitrite", Exchange.NSE, "Chemicals", "Chemical Intermediates", 2590.0, 35300.0, 41.2, 17.6, 22.4, 0.06, 19.4, 14.2, 0.28, 15.8, 49.2, 0.0, 7.6, 12.4, 0.0003, 0.021),
        SeedSpec("DIXON", "Dixon Technologies", Exchange.NSE, "Consumer", "EMS Electronics", 15840.0, 94800.0, 142.0, 26.4, 34.2, 0.14, 42.6, 48.2, 0.03, 4.2, 32.8, 0.0, 21.8, 22.4, 0.0015, 0.028),
        SeedSpec("ZOMATO", "Zomato Ltd", Exchange.NSE, "Consumer", "Digital Platforms", 268.0, 236800.0, 184.0, 3.8, 4.6, 0.04, 52.4, 88.0, 0.0, 4.8, 0.0, 0.0, 52.6, 19.2, 0.0013, 0.027),
        SeedSpec("HAL", "Hindustan Aeronautics", Exchange.NSE, "Infra", "Aerospace & Defence", 4240.0, 283500.0, 34.6, 26.2, 34.8, 0.0, 12.4, 24.8, 0.82, 31.2, 71.6, 0.0, 11.8, 10.6, 0.0011, 0.024),
        SeedSpec("BEL", "Bharat Electronics", Exchange.NSE, "Infra", "Defence Electronics", 296.0, 216300.0, 46.2, 24.8, 32.4, 0.0, 14.6, 26.2, 0.74, 24.8, 51.1, 0.0, 17.4, 22.8, 0.0010, 0.022),
        SeedSpec("IRCTC", "IRCTC Ltd", Exchange.NSE, "Consumer", "Travel Platforms", 832.0, 66560.0, 52.4, 36.8, 48.2, 0.02, 28.6, 32.4, 0.78, 34.2, 62.4, 0.0, 7.8, 13.4, 0.0002, 0.020),
        SeedSpec("CDSL", "CDSL India Ltd", Exchange.NSE, "Financials", "Market Infrastructure", 1640.0, 34280.0, 62.8, 29.4, 39.2, 0.0, 29.2, 34.6, 0.72, 61.4, 15.0, 0.0, 14.2, 18.6, 0.0012, 0.025),
        SeedSpec("BSE", "BSE Ltd", Exchange.BSE, "Financials", "Stock Exchange", 5120.0, 69200.0, 68.4, 24.8, 31.6, 0.0, 36.8, 54.2, 0.30, 54.8, 0.0, 0.0, 16.4, 12.8, 0.0014, 0.029),
        SeedSpec("VBL", "Varun Beverages", Exchange.NSE, "FMCG", "Beverages", 612.0, 198400.0, 72.6, 31.2, 29.4, 0.56, 28.4, 38.6, 0.18, 22.6, 62.7, 0.0, 25.4, 4.8, 0.0009, 0.021),
        SeedSpec("KAYNES", "Kaynes Technology", Exchange.NSE, "Infra", "Industrial IoT EMS", 6120.0, 39100.0, 118.0, 12.8, 16.4, 0.22, 44.2, 52.8, 0.0, 14.8, 57.8, 0.0, 14.6, 12.8, 0.0013, 0.028),
        SeedSpec("ASTRAL", "Astral Ltd", Exchange.NSE, "Infra", "Building Pipes", 1680.0, 45100.0, 78.4, 18.6, 24.2, 0.05, 19.2, 17.8, 0.22, 16.8, 54.1, 0.0, 21.2, 12.6, 0.0002, 0.019),
        SeedSpec("LALPATHLAB", "Dr. Lal PathLabs", Exchange.NSE, "Pharma", "Diagnostics", 3040.0, 25400.0, 61.2, 20.4, 26.8, 0.06, 11.2, 12.6, 0.78, 27.6, 53.9, 0.0, 25.2, 11.4, 0.0005, 0.018)
    )

    private val stockCache: Map<String, StockDetail> by lazy {
        seeds.associate { spec ->
            val detail = buildDetail(spec)
            spec.symbol to detail
        }
    }

    val allStocks: List<StockSummary> by lazy {
        stockCache.values.map { it.summary }.sortedByDescending { it.fundamentals.marketCapCr }
    }

    val dailySeriesMap: Map<String, List<OHLCVBar>> by lazy {
        stockCache.mapValues { it.value.barsDaily }
    }

    fun getStockDetail(symbol: String): StockDetail? {
        val detail = stockCache[symbol.uppercase()] ?: return null
        val peers = allStocks
            .filter { it.sector == detail.summary.sector && it.symbol != detail.summary.symbol }
            .take(6)
        return detail.copy(peers = peers)
    }

    private fun buildDetail(spec: SeedSpec): StockDetail {
        val seedHash = spec.symbol.fold(17L) { acc, c -> acc * 31L + c.code }
        val rng = Random(seedHash)
        val totalBars = 265
        val today = LocalDate.of(2026, 12, 29)
        val bars = mutableListOf<OHLCVBar>()
        var price = spec.basePrice * (0.82 + rng.nextDouble() * 0.22)

        for (i in totalBars - 1 downTo 0) {
            val d = today.minusDays((i * 7L) / 5L)
            val shock = (rng.nextDouble() - 0.5) * 2.0 * spec.vol
            val open = price
            val close = max(10.0, open * (1.0 + spec.drift + shock))
            val wickUp = abs(rng.nextDouble()) * spec.vol * 0.7 * max(open, close)
            val wickDn = abs(rng.nextDouble()) * spec.vol * 0.7 * min(open, close)
            val high = max(open, close) + wickUp
            val low = max(5.0, min(open, close) - wickDn)
            val baseVol = (spec.marketCapCr / spec.basePrice * 1800.0).coerceIn(150_000.0, 28_000_000.0)
            val volume = (baseVol * (0.55 + rng.nextDouble() * 1.45)).toLong()
            bars.add(
                OHLCVBar(
                    timestampMillis = d.toEpochDay() * 86_400_000L,
                    dateLabel = d.format(dateFmt),
                    open = open.roundTo(2),
                    high = high.roundTo(2),
                    low = low.roundTo(2),
                    close = close.roundTo(2),
                    volume = volume
                )
            )
            price = close
        }

        // Intraday 40 bars (5m)
        val intraday = mutableListOf<OHLCVBar>()
        var ip = bars.last().open
        val lastDay = bars.last().timestampMillis
        for (k in 0 until 40) {
            val move = (rng.nextDouble() - 0.49) * 0.004
            val o = ip
            val c = max(5.0, o * (1.0 + move))
            val h = max(o, c) * (1.0 + rng.nextDouble() * 0.002)
            val l = min(o, c) * (1.0 - rng.nextDouble() * 0.002)
            val mins = 9 * 60 + 15 + k * 5
            intraday.add(
                OHLCVBar(
                    timestampMillis = lastDay + mins * 60_000L,
                    dateLabel = "%02d:%02d".format(mins / 60, mins % 60),
                    open = o.roundTo(2),
                    high = h.roundTo(2),
                    low = l.roundTo(2),
                    close = c.roundTo(2),
                    volume = (bars.last().volume / 45L * (0.6 + rng.nextDouble())).toLong().coerceAtLeast(1000L)
                )
            )
            ip = c
        }

        val last = bars.last()
        val prev = bars[bars.size - 2]
        val change = (last.close - prev.close).roundTo(2)
        val changePct = ((change / prev.close) * 100.0).roundTo(2)
        val avgVol = bars.takeLast(20).map { it.volume }.average().toLong().coerceAtLeast(1L)
        val high52W = bars.takeLast(252).maxOf { it.high }.roundTo(2)
        val low52W = bars.takeLast(252).minOf { it.low }.roundTo(2)
        val technicals = TechnicalIndicatorEngine.buildSnapshot(bars, intraday)

        val eps = spec.pe?.let { if (it > 0) (last.close / it).roundTo(2) else null }
        val pb = (spec.pe ?: 20.0) * (spec.roe / 100.0)
        val annualRevBase = (spec.marketCapCr / ((spec.pe ?: 22.0) * 0.14)).coerceAtLeast(1200.0)
        val annualRows = (2023..2026).mapIndexed { idx, year ->
            val g = Math.pow(1.0 + spec.revG3Y / 100.0, (idx - 3).toDouble())
            val rev = (annualRevBase * g).roundTo(1)
            val opExp = (rev * (1.0 - spec.opMargin / 100.0)).roundTo(1)
            val ebitda = (rev - opExp).roundTo(1)
            val dep = (rev * 0.04).roundTo(1)
            val ebit = (ebitda - dep).roundTo(1)
            val interest = (ebit * (spec.de / (spec.de + 4.0)).coerceIn(0.02, 0.35)).roundTo(1)
            val pbt = (ebit - interest).coerceAtLeast(10.0)
            val tax = (pbt * 0.25).roundTo(1)
            val net = (pbt - tax).roundTo(1)
            val eq = (net / (spec.roe / 100.0).coerceAtLeast(0.02)).roundTo(1)
            val debt = (eq * spec.de).roundTo(1)
            val assets = (eq + debt + rev * 0.18).roundTo(1)
            val ocf = (net * 1.12 + dep * 0.6).roundTo(1)
            val capex = (rev * 0.055).roundTo(1)
            FinancialStatementRow(
                period = "FY$year",
                isConsolidated = true,
                revenueCr = rev,
                operatingExpenseCr = opExp,
                ebitdaCr = ebitda,
                depreciationCr = dep,
                ebitCr = ebit,
                interestCr = interest,
                taxCr = tax,
                netProfitCr = net,
                eps = ((eps ?: 15.0) * Math.pow(1.0 + spec.patG3Y / 100.0, (idx - 3).toDouble())).roundTo(2),
                totalAssetsCr = assets,
                equityCr = eq,
                totalDebtCr = debt,
                cashCr = (eq * 0.14).roundTo(1),
                currentAssetsCr = (assets * 0.38).roundTo(1),
                currentLiabilitiesCr = (assets * 0.21).roundTo(1),
                operatingCashFlowCr = ocf,
                capexCr = capex,
                freeCashFlowCr = (ocf - capex).roundTo(1)
            )
        }
        val standaloneAnnual = annualRows.map { r ->
            r.copy(
                isConsolidated = false,
                revenueCr = (r.revenueCr * 0.86).roundTo(1),
                netProfitCr = (r.netProfitCr * 0.89).roundTo(1),
                freeCashFlowCr = (r.freeCashFlowCr * 0.90).roundTo(1)
            )
        }
        val latestA = annualRows.last()
        val quarters = listOf("Q1 FY26", "Q2 FY26", "Q3 FY26", "Q4 FY26").mapIndexed { i, q ->
            val factor = 0.23 + i * 0.015
            latestA.copy(
                period = q,
                revenueCr = (latestA.revenueCr * factor).roundTo(1),
                operatingExpenseCr = (latestA.operatingExpenseCr * factor).roundTo(1),
                ebitdaCr = (latestA.ebitdaCr * factor).roundTo(1),
                ebitCr = (latestA.ebitCr * factor).roundTo(1),
                netProfitCr = (latestA.netProfitCr * factor).roundTo(1),
                eps = (latestA.eps * factor).roundTo(2),
                freeCashFlowCr = (latestA.freeCashFlowCr * factor).roundTo(1)
            )
        }

        val fundamentals = FundamentalMetrics(
            marketCapCr = spec.marketCapCr,
            enterpriseValueCr = (spec.marketCapCr + latestA.totalDebtCr - latestA.cashCr).roundTo(1),
            pe = spec.pe,
            forwardPe = spec.pe?.let { (it * 0.88).roundTo(1) },
            pb = pb.roundTo(2),
            ps = (spec.marketCapCr / latestA.revenueCr.coerceAtLeast(1.0)).roundTo(2),
            peg = if (spec.pe != null && spec.patG3Y > 0) (spec.pe / spec.patG3Y).roundTo(2) else null,
            evEbitda = ((spec.marketCapCr + latestA.totalDebtCr) / latestA.ebitdaCr.coerceAtLeast(1.0)).roundTo(2),
            eps = eps,
            epsGrowth1Y = (spec.patG3Y * 0.92).roundTo(1),
            roe = spec.roe,
            roce = spec.roce,
            roa = (latestA.netProfitCr / latestA.totalAssetsCr * 100.0).roundTo(2),
            roic = (spec.roce * 0.88).roundTo(1),
            debtToEquity = spec.de,
            interestCoverage = if (latestA.interestCr > 0) (latestA.ebitCr / latestA.interestCr).roundTo(1) else 99.0,
            currentRatio = (latestA.currentAssetsCr / latestA.currentLiabilitiesCr.coerceAtLeast(1.0)).roundTo(2),
            quickRatio = ((latestA.currentAssetsCr * 0.72) / latestA.currentLiabilitiesCr.coerceAtLeast(1.0)).roundTo(2),
            grossMargin = (spec.opMargin + 19.5).coerceAtMost(82.0).roundTo(1),
            operatingMargin = spec.opMargin,
            netMargin = (latestA.netProfitCr / latestA.revenueCr * 100.0).roundTo(1),
            ebitdaMargin = (spec.opMargin + 3.0).roundTo(1),
            revenueGrowth1Y = (spec.revG3Y * (0.85 + rng.nextDouble() * 0.3)).roundTo(1),
            revenueGrowth3Y = spec.revG3Y,
            profitGrowth1Y = (spec.patG3Y * (0.82 + rng.nextDouble() * 0.35)).roundTo(1),
            profitGrowth3Y = spec.patG3Y,
            freeCashFlowCr = latestA.freeCashFlowCr,
            fcfYield = (latestA.freeCashFlowCr / spec.marketCapCr * 100.0).roundTo(2),
            dividendYield = spec.divYield,
            dividendPayout = if (spec.divYield > 0) (spec.divYield * (spec.pe ?: 20.0)).coerceAtMost(85.0).roundTo(1) else 0.0,
            promoterHolding = spec.promoter,
            promoterPledge = spec.pledge,
            fiiHolding = spec.fii,
            diiHolding = spec.dii,
            institutionalChangeQoQ = ((rng.nextDouble() - 0.4) * 1.8).roundTo(2)
        )

        val analytics = FundamentalAnalyticsEngine.analyze(spec.sector, fundamentals, annualRows)
        val shareholding = listOf("Q1 FY26", "Q2 FY26", "Q3 FY26", "Q4 FY26").mapIndexed { i, q ->
            val fii = (spec.fii + (i - 2) * 0.35).coerceIn(0.0, 70.0).roundTo(2)
            val dii = (spec.dii + (i - 1) * 0.25).coerceIn(0.0, 60.0).roundTo(2)
            val pub = (100.0 - spec.promoter - fii - dii).coerceAtLeast(1.0).roundTo(2)
            ShareholdingRecord(q, spec.promoter, fii, dii, pub, spec.pledge)
        }

        val corpActions = listOf(
            CorporateAction("${spec.symbol}_div", spec.symbol, spec.name, "Dividend", "14 Feb 2027", "Interim dividend consideration", if (spec.divYield > 0) "₹${(last.close * spec.divYield / 100.0 / 2.0).roundTo(1)}/sh" else null),
            CorporateAction("${spec.symbol}_ern", spec.symbol, spec.name, "Earnings", "22 Jan 2027", "Q3 FY27 financial results announcement", null)
        )

        val isinSuffix = abs(seedHash % 99999).toString().padStart(5, '0')
        val summary = StockSummary(
            symbol = spec.symbol,
            isin = "INE${isinSuffix}A01018",
            companyName = spec.name,
            exchange = spec.exchange,
            sector = spec.sector,
            industry = spec.industry,
            price = last.close,
            previousClose = prev.close,
            change = change,
            changePercent = changePct,
            open = last.open,
            high = last.high,
            low = last.low,
            volume = last.volume,
            avgVolume = avgVol,
            high52W = high52W,
            low52W = low52W,
            weekChangePercent = technicals.return1W,
            monthChangePercent = technicals.return1M,
            sparkline = bars.takeLast(30).map { it.close },
            fundamentals = fundamentals,
            technicals = technicals,
            website = "https://www.${spec.symbol.lowercase().replace("-", "").replace("&", "")}.in",
            description = "${spec.name} operates in the ${spec.sector} sector (${spec.industry}) with diversified domestic and global operations. Figures shown use StockLens Pro deterministic DEMO data.",
            dataMode = DataMode.DEMO,
            lastUpdatedUtc = System.currentTimeMillis(),
            isGapUp = last.open > prev.high * 1.002,
            isGapDown = last.open < prev.low * 0.998
        )

        return StockDetail(
            summary = summary,
            barsDaily = bars,
            barsIntraday = intraday,
            quarterlyResults = quarters,
            annualResults = annualRows,
            standaloneAnnualResults = standaloneAnnual,
            shareholding = shareholding,
            corporateActions = corpActions,
            peers = emptyList(),
            analytics = analytics
        )
    }

    fun getIndices(): List<MarketIndex> {
        val now = System.currentTimeMillis()
        fun spark(base: Double, pct: Double, seed: Int): List<Double> {
            val r = Random(seed)
            var v = base / (1.0 + pct / 100.0)
            return List(24) {
                v *= 1.0 + (r.nextDouble() - 0.46) * 0.004 + (pct / 100.0) / 24.0
                v.roundTo(2)
            }
        }
        return listOf(
            MarketIndex("NIFTY 50", "NIFTY 50", Exchange.NSE, 24682.40, 148.65, 0.61, 24590.10, 24728.80, 24552.00, 24533.75, spark(24682.4, 0.61, 1), false, now),
            MarketIndex("SENSEX", "BSE SENSEX", Exchange.BSE, 81492.15, 462.30, 0.57, 81140.00, 81612.90, 81020.40, 81029.85, spark(81492.15, 0.57, 2), false, now),
            MarketIndex("BANKNIFTY", "BANK NIFTY", Exchange.NSE, 52840.80, 294.20, 0.56, 52610.00, 52988.40, 52490.20, 52546.60, spark(52840.8, 0.56, 3), false, now),
            MarketIndex("NIFTYNXT50", "NIFTY NEXT 50", Exchange.NSE, 71240.30, -184.50, -0.26, 71420.00, 71510.20, 71080.00, 71424.80, spark(71240.3, -0.26, 4), false, now),
            MarketIndex("MIDCAP100", "NIFTY MIDCAP 100", Exchange.NSE, 57892.10, 312.40, 0.54, 57620.00, 58014.50, 57510.80, 57579.70, spark(57892.1, 0.54, 5), false, now),
            MarketIndex("SMALLCAP100", "NIFTY SMALLCAP 100", Exchange.NSE, 18945.65, -42.80, -0.23, 18990.00, 19084.20, 18890.50, 18988.45, spark(18945.65, -0.23, 6), false, now),
            MarketIndex("INDIAVIX", "INDIA VIX", Exchange.NSE, 13.42, -0.48, -3.45, 13.88, 14.12, 13.18, 13.90, spark(13.42, -3.45, 7), false, now),
            MarketIndex("SPX", "S&P 500", Exchange.GLOBAL, 6012.45, 28.10, 0.47, 5990.00, 6024.80, 5984.10, 5984.35, spark(6012.45, 0.47, 8), true, now),
            MarketIndex("NDX", "NASDAQ 100", Exchange.GLOBAL, 21428.90, 152.30, 0.72, 21310.00, 21488.00, 21265.00, 21276.60, spark(21428.9, 0.72, 9), true, now),
            MarketIndex("N225", "NIKKEI 225", Exchange.GLOBAL, 39812.00, -112.40, -0.28, 39920.00, 40010.00, 39720.00, 39924.40, spark(39812.0, -0.28, 10), true, now)
        )
    }

    fun getMarketBreadth(): MarketBreadth {
        val adv = allStocks.count { it.changePercent > 0 }
        val dec = allStocks.count { it.changePercent < 0 }
        val unch = allStocks.size - adv - dec
        val ratio = adv.toDouble() / allStocks.size.coerceAtLeast(1)
        val score = (ratio * 100.0).roundTo(1)
        val label = when {
            score >= 65 -> "Bullish"
            score >= 52 -> "Constructive"
            score >= 42 -> "Neutral"
            else -> "Cautious"
        }
        return MarketBreadth(
            advances = adv,
            declines = dec,
            unchanged = unch,
            high52WCount = allStocks.count { it.technicals.distFrom52WHighPct > -3.0 },
            low52WCount = allStocks.count { it.technicals.distFrom52WLowPct < 8.0 },
            sentimentScore = score,
            sentimentLabel = label,
            vixValue = 13.42,
            vixChangePercent = -3.45
        )
    }

    fun getSectorSummaries(): List<SectorSummary> {
        return allStocks.groupBy { it.sector }.map { (sector, list) ->
            val sorted1D = list.sortedByDescending { it.changePercent }
            val avg1D = list.map { it.changePercent }.average().roundTo(2)
            val avg1W = list.map { it.weekChangePercent }.average().roundTo(2)
            val avg1M = list.map { it.monthChangePercent }.average().roundTo(2)
            val pes = list.mapNotNull { it.fundamentals.pe }
            SectorSummary(
                name = sector,
                change1D = avg1D,
                change1W = avg1W,
                change1M = avg1M,
                benchmarkAlpha1M = (avg1M - 1.8).roundTo(2),
                marketCapCr = list.sumOf { it.fundamentals.marketCapCr },
                avgPe = if (pes.isNotEmpty()) pes.average().roundTo(1) else 0.0,
                advances = list.count { it.changePercent > 0 },
                declines = list.count { it.changePercent < 0 },
                leadingSymbol = sorted1D.first().symbol,
                laggingSymbol = sorted1D.last().symbol
            )
        }.sortedByDescending { it.change1D }
    }

    fun getAllCorporateActions(): List<CorporateAction> {
        val extras = listOf(
            CorporateAction("split_demo", "TRENT", "Trent Ltd", "Split", "05 Mar 2027", "Board review for face value split", "1:5"),
            CorporateAction("bonus_demo", "HAL", "Hindustan Aeronautics", "Bonus", "18 Mar 2027", "Potential bonus issue study", "1:1"),
            CorporateAction("ipo_demo", "DEMO_TECH", "Apex Semiconductor India (IPO)", "IPO", "09 Feb 2027", "Upcoming mainboard IPO (Demo Calendar)", "₹420–₹445")
        )
        return stockCache.values.flatMap { it.corporateActions }.take(14) + extras
    }

    fun getNewsArticles(): List<NewsArticle> {
        val now = System.currentTimeMillis()
        val h = 3_600_000L
        return listOf(
            NewsArticle("n1", "IT majors highlight steady BFSI cloud pipeline ahead of Q3 results", "Management commentary points to gradual recovery in discretionary technology spending across North America and Europe.", "MarketWire Demo", "https://example.com/news/n1", NewsCategory.SECTOR, listOf("INFY", "TCS", "HCLTECH"), now - 1 * h),
            NewsArticle("n2", "Private banks report resilient deposit growth and stable asset quality", "Credit-to-deposit ratios moderated across large private lenders while net interest margins held within guided bands.", "FinDesk Demo", "https://example.com/news/n2", NewsCategory.RESULTS, listOf("HDFCBANK", "ICICIBANK", "AXISBANK"), now - 2 * h),
            NewsArticle("n3", "RBI liquidity commentary keeps benchmark yields range-bound", "Bond market participants monitor inflation print and system liquidity conditions ahead of the next policy review.", "MacroPulse Demo", "https://example.com/news/n3", NewsCategory.POLICY, listOf("SBIN", "BAJFINANCE"), now - 4 * h),
            NewsArticle("n4", "Defence and aerospace orderbooks reach multi-year highs", "Indigenization push continues to strengthen multi-year revenue visibility for domestic defence electronics manufacturers.", "EquityBrief Demo", "https://example.com/news/n4", NewsCategory.COMPANY, listOf("HAL", "BEL", "LT"), now - 6 * h),
            NewsArticle("n5", "Indian equity indices hold constructive breadth as VIX eases", "Advance-decline ratio remained healthy across large- and mid-cap baskets while volatility cooled below 14.", "MarketWire Demo", "https://example.com/news/n5", NewsCategory.MARKET, listOf("RELIANCE", "HDFCBANK", "INFY"), now - 8 * h),
            NewsArticle("n6", "EV and SUV dispatches drive strong YoY volume momentum in auto", "Domestic passenger vehicle makers report healthy order queues led by utility vehicles and hybrid models.", "AutoTrack Demo", "https://example.com/news/n6", NewsCategory.SECTOR, listOf("M&M", "TATAMOTORS", "MARUTI"), now - 12 * h),
            NewsArticle("n7", "Specialty pharma exports boost margins for Indian drugmakers", "Complex generics and US specialty portfolios offset price erosion in commoditized oral solid lines.", "HealthFin Demo", "https://example.com/news/n7", NewsCategory.RESULTS, listOf("SUNPHARMA", "DRREDDY", "CIPLA"), now - 16 * h),
            NewsArticle("n8", "Electronics manufacturing services scale capacity under PLI scheme", "Domestic EMS leaders accelerate backward integration for smartphones, wearables, and industrial IoT modules.", "TechLedger Demo", "https://example.com/news/n8", NewsCategory.COMPANY, listOf("DIXON", "KAYNES"), now - 22 * h)
        )
    }
}
