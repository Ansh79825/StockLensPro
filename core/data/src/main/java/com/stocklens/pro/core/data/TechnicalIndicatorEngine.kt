package com.stocklens.pro.core.data

import com.stocklens.pro.core.common.roundTo
import com.stocklens.pro.core.model.OHLCVBar
import com.stocklens.pro.core.model.TechnicalSnapshot
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

object TechnicalIndicatorEngine {

    fun smaSeries(values: List<Double>, period: Int): List<Double?> {
        if (period <= 0 || values.isEmpty()) return emptyList()
        val out = MutableList<Double?>(values.size) { null }
        var sum = 0.0
        for (i in values.indices) {
            sum += values[i]
            if (i >= period) sum -= values[i - period]
            if (i >= period - 1) out[i] = sum / period
        }
        return out
    }

    fun emaSeries(values: List<Double>, period: Int): List<Double?> {
        if (period <= 0 || values.size < period) return List(values.size) { null }
        val out = MutableList<Double?>(values.size) { null }
        val k = 2.0 / (period + 1)
        var ema = values.take(period).average()
        out[period - 1] = ema
        for (i in period until values.size) {
            ema = values[i] * k + ema * (1.0 - k)
            out[i] = ema
        }
        return out
    }

    fun rsiSeries(closes: List<Double>, period: Int = 14): List<Double?> {
        if (closes.size <= period) return List(closes.size) { null }
        val out = MutableList<Double?>(closes.size) { null }
        var gainSum = 0.0
        var lossSum = 0.0
        for (i in 1..period) {
            val delta = closes[i] - closes[i - 1]
            if (delta >= 0) gainSum += delta else lossSum += -delta
        }
        var avgGain = gainSum / period
        var avgLoss = lossSum / period
        out[period] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
        for (i in period + 1 until closes.size) {
            val delta = closes[i] - closes[i - 1]
            val gain = if (delta > 0) delta else 0.0
            val loss = if (delta < 0) -delta else 0.0
            avgGain = (avgGain * (period - 1) + gain) / period
            avgLoss = (avgLoss * (period - 1) + loss) / period
            out[i] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
        }
        return out
    }

    data class MacdSeries(
        val macd: List<Double?>,
        val signal: List<Double?>,
        val histogram: List<Double?>
    )

    fun macdSeries(closes: List<Double>, fast: Int = 12, slow: Int = 26, signalPeriod: Int = 9): MacdSeries {
        val emaFast = emaSeries(closes, fast)
        val emaSlow = emaSeries(closes, slow)
        val macd = closes.indices.map { i ->
            val f = emaFast[i]
            val s = emaSlow[i]
            if (f != null && s != null) f - s else null
        }
        val validMacd = macd.filterNotNull()
        val sigValues = emaSeries(validMacd, signalPeriod)
        val signal = MutableList<Double?>(closes.size) { null }
        var vi = 0
        for (i in macd.indices) {
            if (macd[i] != null) {
                signal[i] = sigValues[vi]
                vi++
            }
        }
        val histogram = closes.indices.map { i ->
            val m = macd[i]
            val s = signal[i]
            if (m != null && s != null) m - s else null
        }
        return MacdSeries(macd, signal, histogram)
    }

    data class BollingerSeries(
        val upper: List<Double?>,
        val middle: List<Double?>,
        val lower: List<Double?>
    )

    fun bollingerSeries(closes: List<Double>, period: Int = 20, multiplier: Double = 2.0): BollingerSeries {
        val middle = smaSeries(closes, period)
        val upper = MutableList<Double?>(closes.size) { null }
        val lower = MutableList<Double?>(closes.size) { null }
        for (i in period - 1 until closes.size) {
            val mid = middle[i] ?: continue
            var sqSum = 0.0
            for (j in i - period + 1..i) {
                val d = closes[j] - mid
                sqSum += d * d
            }
            val std = sqrt(sqSum / period)
            upper[i] = mid + multiplier * std
            lower[i] = mid - multiplier * std
        }
        return BollingerSeries(upper, middle, lower)
    }

    fun atrSeries(bars: List<OHLCVBar>, period: Int = 14): List<Double?> {
        if (bars.size <= period) return List(bars.size) { null }
        val tr = MutableList(bars.size) { 0.0 }
        tr[0] = bars[0].high - bars[0].low
        for (i in 1 until bars.size) {
            val pc = bars[i - 1].close
            tr[i] = max(bars[i].high - bars[i].low, max(abs(bars[i].high - pc), abs(bars[i].low - pc)))
        }
        val out = MutableList<Double?>(bars.size) { null }
        var atr = tr.subList(1, period + 1).average()
        out[period] = atr
        for (i in period + 1 until bars.size) {
            atr = (atr * (period - 1) + tr[i]) / period
            out[i] = atr
        }
        return out
    }

    fun adxLatest(bars: List<OHLCVBar>, period: Int = 14): Double? {
        if (bars.size <= period * 2) return null
        val plusDm = mutableListOf<Double>()
        val minusDm = mutableListOf<Double>()
        val trList = mutableListOf<Double>()
        for (i in 1 until bars.size) {
            val upMove = bars[i].high - bars[i - 1].high
            val downMove = bars[i - 1].low - bars[i].low
            plusDm.add(if (upMove > downMove && upMove > 0) upMove else 0.0)
            minusDm.add(if (downMove > upMove && downMove > 0) downMove else 0.0)
            val pc = bars[i - 1].close
            trList.add(max(bars[i].high - bars[i].low, max(abs(bars[i].high - pc), abs(bars[i].low - pc))))
        }
        var smoothTr = trList.take(period).sum()
        var smoothPlus = plusDm.take(period).sum()
        var smoothMinus = minusDm.take(period).sum()
        val dxList = mutableListOf<Double>()
        for (i in period until trList.size) {
            smoothTr = smoothTr - (smoothTr / period) + trList[i]
            smoothPlus = smoothPlus - (smoothPlus / period) + plusDm[i]
            smoothMinus = smoothMinus - (smoothMinus / period) + minusDm[i]
            if (smoothTr <= 0.0) continue
            val plusDi = 100.0 * smoothPlus / smoothTr
            val minusDi = 100.0 * smoothMinus / smoothTr
            val denom = plusDi + minusDi
            if (denom > 0.0) dxList.add(100.0 * abs(plusDi - minusDi) / denom)
        }
        if (dxList.isEmpty()) return null
        return dxList.takeLast(period).average()
    }

    fun stochasticLatest(bars: List<OHLCVBar>, period: Int = 14): Pair<Double?, Double?> {
        if (bars.size < period + 3) return null to null
        val ks = mutableListOf<Double>()
        for (i in period - 1 until bars.size) {
            val window = bars.subList(i - period + 1, i + 1)
            val low = window.minOf { it.low }
            val high = window.maxOf { it.high }
            val range = (high - low).coerceAtLeast(0.0001)
            ks.add(100.0 * (bars[i].close - low) / range)
        }
        val k = ks.lastOrNull()
        val d = if (ks.size >= 3) ks.takeLast(3).average() else k
        return k to d
    }

    fun cciLatest(bars: List<OHLCVBar>, period: Int = 20): Double? {
        if (bars.size < period) return null
        val tps = bars.takeLast(period).map { (it.high + it.low + it.close) / 3.0 }
        val smaTp = tps.average()
        val meanDev = tps.map { abs(it - smaTp) }.average()
        if (meanDev == 0.0) return 0.0
        return (tps.last() - smaTp) / (0.015 * meanDev)
    }

    fun obvSeries(bars: List<OHLCVBar>): List<Double> {
        if (bars.isEmpty()) return emptyList()
        val out = MutableList(bars.size) { 0.0 }
        for (i in 1 until bars.size) {
            out[i] = when {
                bars[i].close > bars[i - 1].close -> out[i - 1] + bars[i].volume
                bars[i].close < bars[i - 1].close -> out[i - 1] - bars[i].volume
                else -> out[i - 1]
            }
        }
        return out
    }

    fun mfiLatest(bars: List<OHLCVBar>, period: Int = 14): Double? {
        if (bars.size <= period) return null
        var posFlow = 0.0
        var negFlow = 0.0
        for (i in bars.size - period until bars.size) {
            val tp = (bars[i].high + bars[i].low + bars[i].close) / 3.0
            val prevTp = (bars[i - 1].high + bars[i - 1].low + bars[i - 1].close) / 3.0
            val mf = tp * bars[i].volume
            if (tp > prevTp) posFlow += mf else if (tp < prevTp) negFlow += mf
        }
        if (negFlow == 0.0) return 100.0
        val mr = posFlow / negFlow
        return 100.0 - (100.0 / (1.0 + mr))
    }

    fun vwapSeries(bars: List<OHLCVBar>): List<Double?> {
        if (bars.isEmpty()) return emptyList()
        var cumPv = 0.0
        var cumVol = 0.0
        return bars.map { b ->
            val tp = (b.high + b.low + b.close) / 3.0
            cumPv += tp * b.volume
            cumVol += b.volume
            if (cumVol > 0) cumPv / cumVol else null
        }
    }

    fun heikinAshi(bars: List<OHLCVBar>): List<OHLCVBar> {
        if (bars.isEmpty()) return emptyList()
        val result = mutableListOf<OHLCVBar>()
        bars.forEachIndexed { idx, b ->
            val haClose = (b.open + b.high + b.low + b.close) / 4.0
            val haOpen = if (idx == 0) (b.open + b.close) / 2.0 else (result[idx - 1].open + result[idx - 1].close) / 2.0
            val haHigh = max(b.high, max(haOpen, haClose))
            val haLow = min(b.low, min(haOpen, haClose))
            result.add(b.copy(open = haOpen, high = haHigh, low = haLow, close = haClose))
        }
        return result
    }

    fun historicalVolatility30D(closes: List<Double>): Double {
        if (closes.size < 20) return 0.0
        val tail = closes.takeLast(31)
        val returns = (1 until tail.size).mapNotNull { i ->
            if (tail[i - 1] > 0 && tail[i] > 0) ln(tail[i] / tail[i - 1]) else null
        }
        if (returns.size < 2) return 0.0
        val mean = returns.average()
        val variance = returns.sumOf { (it - mean).pow(2) } / (returns.size - 1)
        return (sqrt(variance) * sqrt(252.0) * 100.0).roundTo(2)
    }

    fun buildSnapshot(bars: List<OHLCVBar>, intradayBars: List<OHLCVBar>): TechnicalSnapshot {
        val closes = bars.map { it.close }
        val sma20 = smaSeries(closes, 20)
        val sma50 = smaSeries(closes, 50)
        val sma200 = smaSeries(closes, 200)
        val ema20 = emaSeries(closes, 20)
        val ema50 = emaSeries(closes, 50)
        val rsi = rsiSeries(closes, 14)
        val macd = macdSeries(closes)
        val bb = bollingerSeries(closes)
        val atr = atrSeries(bars)
        val (stochK, stochD) = stochasticLatest(bars)
        val obv = obvSeries(bars)
        val last = bars.last()
        val avgVol = bars.takeLast(20).map { it.volume }.average().coerceAtLeast(1.0)
        val relVol = (last.volume / avgVol).roundTo(2)
        val high52W = bars.takeLast(252).maxOf { it.high }
        val low52W = bars.takeLast(252).minOf { it.low }
        val prev50 = if (sma50.size >= 5) sma50[sma50.size - 5] else null
        val prev200 = if (sma200.size >= 5) sma200[sma200.size - 5] else null
        val cur50 = sma50.lastOrNull()
        val cur200 = sma200.lastOrNull()
        val golden = cur50 != null && cur200 != null && prev50 != null && prev200 != null &&
            ((prev50 <= prev200 && cur50 > cur200) || (cur50 > cur200 && cur50 / cur200 < 1.035))
        val death = cur50 != null && cur200 != null && prev50 != null && prev200 != null &&
            ((prev50 >= prev200 && cur50 < cur200) || (cur50 < cur200 && cur200 / cur50 < 1.035))

        fun ret(days: Int): Double {
            if (closes.size <= days) return 0.0
            val base = closes[closes.size - 1 - days]
            return if (base > 0) ((closes.last() - base) / base * 100.0).roundTo(2) else 0.0
        }

        val prev20High = if (bars.size > 21) bars.subList(bars.size - 21, bars.size - 1).maxOf { it.high } else high52W
        val vwapVal = if (intradayBars.isNotEmpty()) vwapSeries(intradayBars).lastOrNull() else null

        return TechnicalSnapshot(
            rsi14 = rsi.lastOrNull()?.roundTo(2),
            macd = macd.macd.lastOrNull()?.roundTo(2),
            macdSignal = macd.signal.lastOrNull()?.roundTo(2),
            macdHistogram = macd.histogram.lastOrNull()?.roundTo(2),
            sma20 = sma20.lastOrNull()?.roundTo(2),
            sma50 = cur50?.roundTo(2),
            sma200 = cur200?.roundTo(2),
            ema20 = ema20.lastOrNull()?.roundTo(2),
            ema50 = ema50.lastOrNull()?.roundTo(2),
            bbUpper = bb.upper.lastOrNull()?.roundTo(2),
            bbMiddle = bb.middle.lastOrNull()?.roundTo(2),
            bbLower = bb.lower.lastOrNull()?.roundTo(2),
            atr14 = atr.lastOrNull()?.roundTo(2),
            adx14 = adxLatest(bars)?.roundTo(2),
            stochasticK = stochK?.roundTo(2),
            stochasticD = stochD?.roundTo(2),
            cci20 = cciLatest(bars)?.roundTo(2),
            obv = obv.lastOrNull()?.roundTo(0),
            mfi14 = mfiLatest(bars)?.roundTo(2),
            vwap = vwapVal?.roundTo(2),
            relativeVolume = relVol,
            historicalVolatility30D = historicalVolatility30D(closes),
            distFrom52WHighPct = if (high52W > 0) ((last.close - high52W) / high52W * 100.0).roundTo(2) else 0.0,
            distFrom52WLowPct = if (low52W > 0) ((last.close - low52W) / low52W * 100.0).roundTo(2) else 0.0,
            return1W = ret(5),
            return1M = ret(21),
            return3M = ret(63),
            return6M = ret(126),
            return1Y = ret(min(251, closes.size - 1)),
            goldenCross = golden,
            deathCross = death,
            volumeBreakout = relVol >= 1.6 && last.close > last.open,
            priceBreakout = last.close >= prev20High * 0.995
        )
    }
}
