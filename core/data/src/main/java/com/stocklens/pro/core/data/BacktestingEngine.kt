package com.stocklens.pro.core.data

import com.stocklens.pro.core.common.roundTo
import com.stocklens.pro.core.model.BacktestConfig
import com.stocklens.pro.core.model.BacktestResult
import com.stocklens.pro.core.model.BacktestTrade
import com.stocklens.pro.core.model.OHLCVBar
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Deterministic quantitative backtesting engine.
 * Prevents look-ahead bias by evaluating signals at bar `t` close and filling orders at bar `t+1` open.
 */
object BacktestingEngine {

    private data class OpenPosition(
        val symbol: String,
        val entryDate: String,
        val entryPrice: Double,
        val quantity: Int,
        val entryCost: Double
    )

    fun run(
        config: BacktestConfig,
        seriesBySymbol: Map<String, List<OHLCVBar>>
    ): BacktestResult {
        val universe = if (config.universeSymbols.isNotEmpty()) {
            seriesBySymbol.filterKeys { it in config.universeSymbols }
        } else {
            seriesBySymbol.entries.take(10).associate { it.key to it.value }
        }

        val alignedLen = universe.values.minOfOrNull { it.size } ?: 0
        val startIdx = max(55, alignedLen - config.lookbackDays)
        val endIdx = alignedLen - 1
        if (universe.isEmpty() || endIdx <= startIdx + 5) {
            return emptyResult(config)
        }

        // Precompute SMA20/SMA50/RSI14 per symbol
        val sma20Map = mutableMapOf<String, List<Double?>>()
        val sma50Map = mutableMapOf<String, List<Double?>>()
        val rsiMap = mutableMapOf<String, List<Double?>>()
        universe.forEach { (sym, bars) ->
            val closes = bars.map { it.close }
            sma20Map[sym] = TechnicalIndicatorEngine.smaSeries(closes, 20)
            sma50Map[sym] = TechnicalIndicatorEngine.smaSeries(closes, 50)
            rsiMap[sym] = TechnicalIndicatorEngine.rsiSeries(closes, 14)
        }

        val totalFeeRate = (config.brokerageBps + config.slippageBps) / 10_000.0
        var cash = config.initialCapital
        val openPositions = mutableMapOf<String, OpenPosition>()
        val trades = mutableListOf<BacktestTrade>()
        val equityCurve = mutableListOf<Double>()
        val benchmarkCurve = mutableListOf<Double>()
        val benchmarkStartPrices = universe.mapValues { (_, bars) -> bars[startIdx].close.coerceAtLeast(1.0) }
        val monthlyFirst = mutableMapOf<String, Double>()
        val monthlyLast = mutableMapOf<String, Double>()

        val useRsiStrategy = config.entryExpression.contains("RSI", ignoreCase = true)

        for (t in startIdx until endIdx) {
            // 1. Evaluate exits on existing positions using bar t close, execute on t+1 open
            val toExit = mutableListOf<Pair<String, String>>()
            openPositions.forEach { (sym, pos) ->
                val bars = universe[sym] ?: return@forEach
                val close = bars[t].close
                val pnlPct = (close - pos.entryPrice) / pos.entryPrice * 100.0
                val s20 = sma20Map[sym]?.getOrNull(t)
                val s50 = sma50Map[sym]?.getOrNull(t)
                val r = rsiMap[sym]?.getOrNull(t)
                val reason = when {
                    pnlPct <= -config.stopLossPct -> "Stop-Loss"
                    pnlPct >= config.takeProfitPct -> "Take-Profit"
                    useRsiStrategy && (r ?: 50.0) > 68.0 -> "RSI Exit"
                    !useRsiStrategy && s20 != null && s50 != null && s20 < s50 -> "MA Cross Exit"
                    t == endIdx - 1 -> "End of Test"
                    else -> null
                }
                if (reason != null) toExit.add(sym to reason)
            }
            toExit.forEach { (sym, reason) ->
                val pos = openPositions.remove(sym) ?: return@forEach
                val fillBar = universe[sym]!![t + 1]
                val exitPrice = fillBar.open * (1.0 - config.slippageBps / 10_000.0)
                val proceeds = exitPrice * pos.quantity * (1.0 - config.brokerageBps / 10_000.0)
                cash += proceeds
                val netPnl = proceeds - pos.entryCost
                trades.add(
                    BacktestTrade(
                        symbol = sym,
                        entryDate = pos.entryDate,
                        exitDate = fillBar.dateLabel,
                        entryPrice = pos.entryPrice.roundTo(2),
                        exitPrice = exitPrice.roundTo(2),
                        quantity = pos.quantity,
                        netPnl = netPnl.roundTo(2),
                        returnPct = ((netPnl / pos.entryCost) * 100.0).roundTo(2),
                        exitReason = reason
                    )
                )
            }

            // 2. Evaluate entries without look-ahead bias
            if (openPositions.size < config.maxPositions && t < endIdx - 1) {
                universe.forEach { (sym, bars) ->
                    if (openPositions.size >= config.maxPositions || openPositions.containsKey(sym)) return@forEach
                    val s20 = sma20Map[sym]?.getOrNull(t) ?: return@forEach
                    val s50 = sma50Map[sym]?.getOrNull(t) ?: return@forEach
                    val prevS20 = sma20Map[sym]?.getOrNull(t - 1) ?: return@forEach
                    val prevS50 = sma50Map[sym]?.getOrNull(t - 1) ?: return@forEach
                    val rsi = rsiMap[sym]?.getOrNull(t) ?: 50.0

                    val enter = if (useRsiStrategy) {
                        rsi < 40.0 && bars[t].close > s50 * 0.92
                    } else {
                        prevS20 <= prevS50 && s20 > s50
                    }

                    if (enter) {
                        val nextOpen = bars[t + 1].open
                        val alloc = min(cash, config.initialCapital * (config.positionSizePct / 100.0))
                        val effectivePrice = nextOpen * (1.0 + totalFeeRate)
                        val qty = (alloc / effectivePrice).toInt()
                        if (qty > 0 && qty * effectivePrice <= cash) {
                            val cost = qty * effectivePrice
                            cash -= cost
                            openPositions[sym] = OpenPosition(
                                symbol = sym,
                                entryDate = bars[t + 1].dateLabel,
                                entryPrice = nextOpen,
                                quantity = qty,
                                entryCost = cost
                            )
                        }
                    }
                }
            }

            // 3. Mark-to-market equity & benchmark
            val positionsValue = openPositions.entries.sumOf { (sym, pos) ->
                universe[sym]!![t].close * pos.quantity
            }
            val equity = cash + positionsValue
            equityCurve.add(equity.roundTo(2))

            val benchVal = config.initialCapital * universe.entries.map { (sym, bars) ->
                bars[t].close / benchmarkStartPrices[sym]!!
            }.average()
            benchmarkCurve.add(benchVal.roundTo(2))

            val monthKey = universe.values.first()[t].dateLabel.takeLast(6)
            monthlyFirst.putIfAbsent(monthKey, equity)
            monthlyLast[monthKey] = equity
        }

        val finalEq = equityCurve.lastOrNull() ?: config.initialCapital
        val finalBench = benchmarkCurve.lastOrNull() ?: config.initialCapital
        val totalReturn = ((finalEq - config.initialCapital) / config.initialCapital * 100.0).roundTo(2)
        val benchReturn = ((finalBench - config.initialCapital) / config.initialCapital * 100.0).roundTo(2)
        val years = max(0.25, equityCurve.size / 252.0)
        val cagr = (((finalEq / config.initialCapital).pow(1.0 / years) - 1.0) * 100.0).roundTo(2)

        var peak = equityCurve.firstOrNull() ?: config.initialCapital
        var maxDd = 0.0
        val ddCurve = equityCurve.map { v ->
            if (v > peak) peak = v
            val dd = if (peak > 0) (v - peak) / peak * 100.0 else 0.0
            if (dd < maxDd) maxDd = dd
            dd.roundTo(2)
        }

        val dailyRets = (1 until equityCurve.size).map { i ->
            (equityCurve[i] - equityCurve[i - 1]) / equityCurve[i - 1].coerceAtLeast(1.0)
        }
        val meanRet = if (dailyRets.isNotEmpty()) dailyRets.average() else 0.0
        val std = if (dailyRets.size > 1) {
            sqrt(dailyRets.sumOf { (it - meanRet).pow(2) } / (dailyRets.size - 1))
        } else 0.0
        val negRets = dailyRets.filter { it < 0 }
        val downStd = if (negRets.size > 1) sqrt(negRets.sumOf { it * it } / negRets.size) else std
        val sharpe = if (std > 0) ((meanRet * 252.0 - 0.065) / (std * sqrt(252.0))).roundTo(2) else 0.0
        val sortino = if (downStd > 0) ((meanRet * 252.0 - 0.065) / (downStd * sqrt(252.0))).roundTo(2) else 0.0

        val wins = trades.filter { it.netPnl > 0 }
        val losses = trades.filter { it.netPnl <= 0 }
        val winRate = if (trades.isNotEmpty()) (wins.size.toDouble() / trades.size * 100.0).roundTo(1) else 0.0
        val grossWin = wins.sumOf { it.netPnl }
        val grossLoss = abs(losses.sumOf { it.netPnl })
        val profitFactor = if (grossLoss > 0) (grossWin / grossLoss).roundTo(2) else if (grossWin > 0) 9.99 else 0.0
        val avgTradeRet = if (trades.isNotEmpty()) trades.map { it.returnPct }.average().roundTo(2) else 0.0

        val monthlyReturns = monthlyFirst.keys.associateWith { k ->
            val f = monthlyFirst[k] ?: config.initialCapital
            val l = monthlyLast[k] ?: f
            ((l - f) / f * 100.0).roundTo(2)
        }

        return BacktestResult(
            id = UUID.randomUUID().toString(),
            config = config,
            totalReturnPct = totalReturn,
            benchmarkReturnPct = benchReturn,
            cagrPct = cagr,
            maxDrawdownPct = maxDd.roundTo(2),
            sharpeRatio = sharpe,
            sortinoRatio = sortino,
            winRatePct = winRate,
            profitFactor = profitFactor,
            avgTradeReturnPct = avgTradeRet,
            totalTrades = trades.size,
            equityCurve = equityCurve,
            benchmarkCurve = benchmarkCurve,
            drawdownCurve = ddCurve,
            monthlyReturns = monthlyReturns,
            trades = trades,
            limitationsNote = "Simulated on synthetic DEMO daily OHLCV bars. Signals evaluate on close(t), execute on open(t+1). Survivorship bias and corporate actions are simplified. Historical performance never guarantees future returns.",
            executedAtUtc = System.currentTimeMillis()
        )
    }

    private fun emptyResult(config: BacktestConfig) = BacktestResult(
        id = UUID.randomUUID().toString(),
        config = config,
        totalReturnPct = 0.0,
        benchmarkReturnPct = 0.0,
        cagrPct = 0.0,
        maxDrawdownPct = 0.0,
        sharpeRatio = 0.0,
        sortinoRatio = 0.0,
        winRatePct = 0.0,
        profitFactor = 0.0,
        avgTradeReturnPct = 0.0,
        totalTrades = 0,
        equityCurve = emptyList(),
        benchmarkCurve = emptyList(),
        drawdownCurve = emptyList(),
        monthlyReturns = emptyMap(),
        trades = emptyList(),
        limitationsNote = "Insufficient historical bars for selected backtest window.",
        executedAtUtc = System.currentTimeMillis()
    )
}
