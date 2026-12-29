package com.stocklens.pro.core.data

import com.stocklens.pro.core.common.roundTo
import com.stocklens.pro.core.model.PortfolioAnalyticsSummary
import com.stocklens.pro.core.model.PortfolioHolding
import com.stocklens.pro.core.model.PortfolioTransaction
import com.stocklens.pro.core.model.StockSummary
import com.stocklens.pro.core.model.TransactionType
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

object PortfolioCalculator {
    private val mc = MathContext(12, RoundingMode.HALF_UP)

    fun calculate(
        transactions: List<PortfolioTransaction>,
        stocksBySymbol: Map<String, StockSummary>
    ): PortfolioAnalyticsSummary {
        val sorted = transactions.sortedBy { it.dateEpochMillis }
        val qtyMap = mutableMapOf<String, BigDecimal>()
        val costBasisMap = mutableMapOf<String, BigDecimal>()
        var realizedPnl = BigDecimal.ZERO
        var totalDividends = BigDecimal.ZERO

        for (tx in sorted) {
            when (tx.type) {
                TransactionType.BUY -> {
                    val prevQty = qtyMap.getOrDefault(tx.symbol, BigDecimal.ZERO)
                    val prevCost = costBasisMap.getOrDefault(tx.symbol, BigDecimal.ZERO)
                    val addedCost = tx.quantity.multiply(tx.price, mc).add(tx.fees, mc)
                    qtyMap[tx.symbol] = prevQty.add(tx.quantity, mc)
                    costBasisMap[tx.symbol] = prevCost.add(addedCost, mc)
                }
                TransactionType.SELL -> {
                    val prevQty = qtyMap.getOrDefault(tx.symbol, BigDecimal.ZERO)
                    val prevCost = costBasisMap.getOrDefault(tx.symbol, BigDecimal.ZERO)
                    if (prevQty > BigDecimal.ZERO) {
                        val sellQty = tx.quantity.min(prevQty)
                        val avgCost = prevCost.divide(prevQty, mc)
                        val costRemoved = avgCost.multiply(sellQty, mc)
                        val proceeds = sellQty.multiply(tx.price, mc).subtract(tx.fees, mc)
                        realizedPnl = realizedPnl.add(proceeds.subtract(costRemoved, mc), mc)
                        qtyMap[tx.symbol] = prevQty.subtract(sellQty, mc)
                        costBasisMap[tx.symbol] = (prevCost.subtract(costRemoved, mc)).max(BigDecimal.ZERO)
                    }
                }
                TransactionType.DIVIDEND -> {
                    totalDividends = totalDividends.add(tx.quantity.multiply(tx.price, mc), mc)
                }
            }
        }

        val rawHoldings = qtyMap.filter { it.value > BigDecimal.ZERO }.map { (sym, qty) ->
            val stock = stocksBySymbol[sym]
            val invested = costBasisMap.getOrDefault(sym, BigDecimal.ZERO)
            val avgCost = if (qty > BigDecimal.ZERO) invested.divide(qty, mc) else BigDecimal.ZERO
            val currPrice = BigDecimal.valueOf(stock?.price ?: avgCost.toDouble())
            val currValue = qty.multiply(currPrice, mc)
            val unrealized = currValue.subtract(invested, mc)
            val unrealizedPct = if (invested > BigDecimal.ZERO) {
                unrealized.divide(invested, mc).toDouble() * 100.0
            } else 0.0
            val dailyChange = BigDecimal.valueOf(stock?.change ?: 0.0).multiply(qty, mc)
            Triple(sym, stock?.sector ?: "Other", PortfolioHolding(
                symbol = sym,
                companyName = stock?.companyName ?: sym,
                sector = stock?.sector ?: "Other",
                quantity = qty.setScale(2, RoundingMode.HALF_UP),
                avgCost = avgCost.setScale(2, RoundingMode.HALF_UP),
                currentPrice = currPrice.setScale(2, RoundingMode.HALF_UP),
                investedAmount = invested.setScale(2, RoundingMode.HALF_UP),
                currentValue = currValue.setScale(2, RoundingMode.HALF_UP),
                unrealizedPnl = unrealized.setScale(2, RoundingMode.HALF_UP),
                unrealizedPnlPct = unrealizedPct.roundTo(2),
                dailyPnl = dailyChange.setScale(2, RoundingMode.HALF_UP),
                weightPct = 0.0
            ))
        }

        val totalInvested = rawHoldings.fold(BigDecimal.ZERO) { acc, h -> acc.add(h.third.investedAmount, mc) }
        val totalCurrent = rawHoldings.fold(BigDecimal.ZERO) { acc, h -> acc.add(h.third.currentValue, mc) }
        val totalUnrealized = totalCurrent.subtract(totalInvested, mc)
        val totalDaily = rawHoldings.fold(BigDecimal.ZERO) { acc, h -> acc.add(h.third.dailyPnl, mc) }

        val holdings = rawHoldings.map { (_, _, h) ->
            val w = if (totalCurrent > BigDecimal.ZERO) {
                h.currentValue.divide(totalCurrent, mc).toDouble() * 100.0
            } else 0.0
            h.copy(weightPct = w.roundTo(2))
        }.sortedByDescending { it.currentValue }

        val absReturn = if (totalInvested > BigDecimal.ZERO) {
            totalUnrealized.add(realizedPnl, mc).add(totalDividends, mc)
                .divide(totalInvested, mc).toDouble() * 100.0
        } else 0.0

        val sectorTotals = mutableMapOf<String, Double>()
        holdings.forEach { h ->
            sectorTotals[h.sector] = (sectorTotals[h.sector] ?: 0.0) + h.weightPct
        }
        val sectorAllocation = sectorTotals.entries
            .map { it.key to it.value.roundTo(2) }
            .sortedByDescending { it.second }

        val hhi = holdings.sumOf { (it.weightPct / 100.0).pow(2) } * 10_000.0

        // Compute XIRR via Newton-Raphson
        val cashFlows = mutableListOf<Pair<Long, Double>>()
        sorted.forEach { tx ->
            when (tx.type) {
                TransactionType.BUY -> cashFlows.add(tx.dateEpochMillis to -(tx.quantity.multiply(tx.price, mc).add(tx.fees, mc)).toDouble())
                TransactionType.SELL -> cashFlows.add(tx.dateEpochMillis to (tx.quantity.multiply(tx.price, mc).subtract(tx.fees, mc)).toDouble())
                TransactionType.DIVIDEND -> cashFlows.add(tx.dateEpochMillis to tx.quantity.multiply(tx.price, mc).toDouble())
            }
        }
        if (totalCurrent > BigDecimal.ZERO) {
            cashFlows.add(System.currentTimeMillis() to totalCurrent.toDouble())
        }
        val xirr = computeXirr(cashFlows)?.times(100.0)?.roundTo(2)

        // Build synthetic equity curve from holding sparklines
        val sparkLen = holdings.mapNotNull { stocksBySymbol[it.symbol]?.sparkline?.size }.minOrNull() ?: 0
        val equityCurve = if (sparkLen >= 2) {
            (0 until sparkLen).map { i ->
                val v = holdings.sumOf { h ->
                    val s = stocksBySymbol[h.symbol]
                    val p = s?.sparkline?.getOrNull(i) ?: h.currentPrice.toDouble()
                    p * h.quantity.toDouble()
                }
                "T-${sparkLen - 1 - i}" to v.roundTo(2)
            }
        } else {
            emptyList()
        }

        // Risk metrics from equity curve
        val (vol, maxDd, sharpe) = computeRiskMetrics(equityCurve.map { it.second })

        return PortfolioAnalyticsSummary(
            investedCapital = totalInvested.setScale(2, RoundingMode.HALF_UP),
            currentValue = totalCurrent.setScale(2, RoundingMode.HALF_UP),
            totalRealizedPnl = realizedPnl.setScale(2, RoundingMode.HALF_UP),
            totalUnrealizedPnl = totalUnrealized.setScale(2, RoundingMode.HALF_UP),
            totalDividends = totalDividends.setScale(2, RoundingMode.HALF_UP),
            dailyPnl = totalDaily.setScale(2, RoundingMode.HALF_UP),
            absoluteReturnPct = absReturn.roundTo(2),
            xirrPct = xirr,
            twrPct = absReturn.roundTo(2),
            volatilityAnnualPct = vol,
            maxDrawdownPct = maxDd,
            sharpeRatio = sharpe,
            benchmarkReturnPct = 14.2, // Demo NIFTY 50 reference window
            hhiConcentration = hhi.roundTo(0),
            sectorAllocation = sectorAllocation,
            equityCurve = equityCurve,
            holdings = holdings,
            methodologyNote = "Cost basis uses Weighted Average Cost (BigDecimal). XIRR uses Newton-Raphson over actual transaction dates. Volatility/Sharpe use 6.5% risk-free proxy."
        )
    }

    fun computeXirr(cashFlows: List<Pair<Long, Double>>): Double? {
        if (cashFlows.size < 2) return null
        val hasPos = cashFlows.any { it.second > 0 }
        val hasNeg = cashFlows.any { it.second < 0 }
        if (!hasPos || !hasNeg) return null
        val t0 = cashFlows.minOf { it.first }
        val millisPerYear = 365.25 * 24.0 * 3600.0 * 1000.0
        var rate = 0.12
        repeat(80) {
            var f = 0.0
            var df = 0.0
            for ((ts, cf) in cashFlows) {
                val years = (ts - t0) / millisPerYear
                val denom = (1.0 + rate).pow(years)
                if (denom.isNaN() || denom == 0.0 || denom.isInfinite()) return null
                f += cf / denom
                df -= years * cf / (denom * (1.0 + rate))
            }
            if (abs(f) < 1e-6) return rate.coerceIn(-0.99, 5.0)
            if (abs(df) < 1e-9) return null
            val next = rate - f / df
            if (next <= -0.99 || next > 10.0 || next.isNaN()) return null
            rate = next
        }
        return rate.coerceIn(-0.99, 5.0)
    }

    private fun computeRiskMetrics(curve: List<Double>): Triple<Double?, Double?, Double?> {
        if (curve.size < 5) return Triple(null, null, null)
        val rets = (1 until curve.size).mapNotNull { i ->
            if (curve[i - 1] > 0 && curve[i] > 0) ln(curve[i] / curve[i - 1]) else null
        }
        if (rets.size < 3) return Triple(null, null, null)
        val mean = rets.average()
        val std = sqrt(rets.sumOf { (it - mean).pow(2) } / (rets.size - 1))
        val annVol = (std * sqrt(252.0) * 100.0).roundTo(2)
        val annRet = mean * 252.0
        val sharpe = if (std > 0) ((annRet - 0.065) / (std * sqrt(252.0))).roundTo(2) else 0.0
        var peak = curve.first()
        var maxDd = 0.0
        for (v in curve) {
            if (v > peak) peak = v
            if (peak > 0) {
                val dd = (v - peak) / peak * 100.0
                if (dd < maxDd) maxDd = dd
            }
        }
        return Triple(annVol, maxDd.roundTo(2), sharpe)
    }
}
