package com.stocklens.pro.core.data

import com.stocklens.pro.core.common.roundTo
import com.stocklens.pro.core.model.AltmanZResult
import com.stocklens.pro.core.model.DuPontBreakdown
import com.stocklens.pro.core.model.FinancialStatementRow
import com.stocklens.pro.core.model.FundamentalAnalytics
import com.stocklens.pro.core.model.FundamentalMetrics
import com.stocklens.pro.core.model.PiotroskiResult
import kotlin.math.pow

object FundamentalAnalyticsEngine {

    fun analyze(
        sector: String,
        fundamentals: FundamentalMetrics,
        annualRows: List<FinancialStatementRow>
    ): FundamentalAnalytics {
        val current = annualRows.lastOrNull()
        val prev = if (annualRows.size >= 2) annualRows[annualRows.size - 2] else null
        val threeYearsAgo = if (annualRows.size >= 4) annualRows[annualRows.size - 4] else annualRows.firstOrNull()

        val dupont = if (current != null && current.revenueCr > 0 && current.totalAssetsCr > 0 && current.equityCr > 0) {
            val npm = current.netProfitCr / current.revenueCr
            val turnover = current.revenueCr / current.totalAssetsCr
            val multiplier = current.totalAssetsCr / current.equityCr
            DuPontBreakdown(
                netProfitMargin = (npm * 100.0).roundTo(2),
                assetTurnover = turnover.roundTo(2),
                equityMultiplier = multiplier.roundTo(2),
                computedRoe = (npm * turnover * multiplier * 100.0).roundTo(2)
            )
        } else null

        val piotroski = if (current != null && prev != null && current.totalAssetsCr > 0 && prev.totalAssetsCr > 0) {
            val roaCurr = current.netProfitCr / current.totalAssetsCr
            val roaPrev = prev.netProfitCr / prev.totalAssetsCr
            val levCurr = current.totalDebtCr / current.totalAssetsCr
            val levPrev = prev.totalDebtCr / prev.totalAssetsCr
            val crCurr = if (current.currentLiabilitiesCr > 0) current.currentAssetsCr / current.currentLiabilitiesCr else 0.0
            val crPrev = if (prev.currentLiabilitiesCr > 0) prev.currentAssetsCr / prev.currentLiabilitiesCr else 0.0
            val gmCurr = if (current.revenueCr > 0) (current.revenueCr - current.operatingExpenseCr) / current.revenueCr else 0.0
            val gmPrev = if (prev.revenueCr > 0) (prev.revenueCr - prev.operatingExpenseCr) / prev.revenueCr else 0.0
            val atCurr = if (current.totalAssetsCr > 0) current.revenueCr / current.totalAssetsCr else 0.0
            val atPrev = if (prev.totalAssetsCr > 0) prev.revenueCr / prev.totalAssetsCr else 0.0
            val criteria = listOf(
                "Positive Net Profit (ROA > 0)" to (roaCurr > 0),
                "Positive Operating Cash Flow" to (current.operatingCashFlowCr > 0),
                "ROA Improving YoY" to (roaCurr > roaPrev),
                "Cash Flow > Net Profit (Accruals)" to (current.operatingCashFlowCr > current.netProfitCr),
                "Lower Leverage (Debt/Assets)" to (levCurr <= levPrev),
                "Higher Current Ratio" to (crCurr >= crPrev),
                "No Share Dilution (Assumed proxy)" to true,
                "Higher Operating Margin" to (gmCurr >= gmPrev),
                "Higher Asset Turnover" to (atCurr >= atPrev)
            )
            PiotroskiResult(score = criteria.count { it.second }, criteria = criteria)
        } else null

        val isFinancial = sector.contains("Bank", true) || sector.contains("Financ", true)
        val altmanZ = if (current != null && !isFinancial && current.totalAssetsCr > 0 && current.totalDebtCr + current.currentLiabilitiesCr > 0) {
            val workingCapital = current.currentAssetsCr - current.currentLiabilitiesCr
            val retainedEarningsProxy = current.equityCr * 0.68
            val totalLiabilities = (current.totalDebtCr + current.currentLiabilitiesCr).coerceAtLeast(1.0)
            val x1 = workingCapital / current.totalAssetsCr
            val x2 = retainedEarningsProxy / current.totalAssetsCr
            val x3 = current.ebitCr / current.totalAssetsCr
            val x4 = fundamentals.marketCapCr / totalLiabilities
            val x5 = current.revenueCr / current.totalAssetsCr
            val z = (1.2 * x1 + 1.4 * x2 + 3.3 * x3 + 0.6 * x4 + 1.0 * x5).roundTo(2)
            val zone = when {
                z >= 2.99 -> "Safe Zone"
                z >= 1.81 -> "Grey Zone"
                else -> "Distress Zone"
            }
            AltmanZResult(
                zScore = z,
                zone = zone,
                variant = "Original Manufacturing Z-Score (adapted proxy)",
                disclaimer = "Educational model; retained earnings uses equity proxy. Do not treat as credit rating."
            )
        } else if (isFinancial) {
            AltmanZResult(
                zScore = 0.0,
                zone = "N/A (Financials)",
                variant = "Not applicable to Banks/NBFCs",
                disclaimer = "Altman Z-Score is designed for non-financial corporates; evaluate CAR, GNPA, NNPA, and NIM instead."
            )
        } else null

        fun cagr(start: Double?, end: Double?, years: Double): Double? {
            if (start == null || end == null || start <= 0 || end <= 0 || years <= 0) return null
            return (((end / start).pow(1.0 / years) - 1.0) * 100.0).roundTo(2)
        }

        val years = (annualRows.size - 1).coerceAtLeast(1).coerceAtMost(3).toDouble()
        val revCagr = cagr(threeYearsAgo?.revenueCr, current?.revenueCr, years)
        val patCagr = cagr(threeYearsAgo?.netProfitCr, current?.netProfitCr, years)
        val fcfConv = if (current != null && current.netProfitCr > 0) {
            (current.freeCashFlowCr / current.netProfitCr * 100.0).roundTo(1)
        } else null

        val peVal = fundamentals.pe
        val valNote = when {
            peVal == null -> "P/E unavailable or negative earnings."
            peVal < 15 -> "Trading at a lower earnings multiple (<15x); inspect cyclicality and growth durability."
            peVal <= 30 -> "Moderate earnings multiple (15x–30x); compare with historical range and peer ROE/growth."
            else -> "Elevated earnings multiple (>30x); market is pricing in strong future growth."
        }

        return FundamentalAnalytics(
            dupont = dupont,
            piotroski = piotroski,
            altmanZ = altmanZ,
            revenueCagr3Y = revCagr,
            profitCagr3Y = patCagr,
            fcfConversionPct = fcfConv,
            valuationNote = valNote
        )
    }
}
