package com.stocklens.pro.core.data

import com.stocklens.pro.core.model.BacktestConfig
import com.stocklens.pro.core.model.OHLCVBar
import com.stocklens.pro.core.model.PortfolioTransaction
import com.stocklens.pro.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class StockLensEnginesTest {

    @Test
    fun all25PresetScreenersParseAndValidate() {
        assertTrue("Expected at least 25 presets", ScreenerExpressionParser.PRESET_SCREENERS.size >= 25)
        ScreenerExpressionParser.PRESET_SCREENERS.forEach { preset ->
            val parsed = ScreenerExpressionParser.parse(preset.expression)
            assertTrue("Preset '${preset.name}' failed to parse: $parsed", parsed is ScreenerExpressionParser.ParseResult.Ok)
        }
    }

    @Test
    fun screenerParserRejectsSqlInjectionAndUnknownFields() {
        val bad1 = ScreenerExpressionParser.parse("MarketCap > 1000; DROP TABLE stocks;--")
        assertTrue(bad1 is ScreenerExpressionParser.ParseResult.Err)
        val bad2 = ScreenerExpressionParser.parse("FakeMetric > 10")
        assertTrue(bad2 is ScreenerExpressionParser.ParseResult.Err)
        val bad3 = ScreenerExpressionParser.parse("ROCE > 20 AND (PE < 30")
        assertTrue(bad3 is ScreenerExpressionParser.ParseResult.Err)
    }

    @Test
    fun screenerParserEvaluatesNestedLogicAndIndianUnits() {
        val expr = "MarketCap > 10000 Cr AND (ROCE > 20 OR ROE > 25) AND DebtToEquity < 0.5"
        val res = ScreenerExpressionParser.parse(expr) as ScreenerExpressionParser.ParseResult.Ok
        val matches = DeterministicDemoDataProvider.allStocks.filter { ScreenerExpressionParser.evaluate(res.ast, it) }
        assertTrue("Should match quality companies like TCS/INFY", matches.any { it.symbol == "TCS" })
        assertTrue(matches.all { it.fundamentals.marketCapCr > 10000 && (it.fundamentals.debtToEquity ?: 99.0) < 0.5 })
    }

    @Test
    fun technicalIndicatorFormulasAreAccurate() {
        val vals = (1..25).map { it.toDouble() }
        val sma5 = TechnicalIndicatorEngine.smaSeries(vals, 5)
        assertEquals(23.0, sma5.last()!!, 0.001)
        assertEquals(3.0, sma5[4]!!, 0.001)

        val rsiUp = TechnicalIndicatorEngine.rsiSeries(vals, 14)
        assertEquals(100.0, rsiUp.last()!!, 0.001)

        val bars = vals.mapIndexed { i, v -> OHLCVBar(i * 1000L, "D$i", v - 0.5, v + 1.0, v - 1.0, v, 1000L + i * 50) }
        val bb = TechnicalIndicatorEngine.bollingerSeries(vals, 20, 2.0)
        assertTrue(bb.upper.last()!! > bb.middle.last()!!)
        assertTrue(bb.lower.last()!! < bb.middle.last()!!)

        val ha = TechnicalIndicatorEngine.heikinAshi(bars)
        assertEquals(bars.size, ha.size)
        assertFalse(ha.last().close.isNaN())
    }

    @Test
    fun portfolioCalculatorHandlesBigDecimalAndXirr() {
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val txs = listOf(
            PortfolioTransaction("1", "p", "INFY", TransactionType.BUY, BigDecimal("10"), BigDecimal("1500"), BigDecimal("10"), now - 365 * day),
            PortfolioTransaction("2", "p", "INFY", TransactionType.SELL, BigDecimal("4"), BigDecimal("1700"), BigDecimal("10"), now - 100 * day),
            PortfolioTransaction("3", "p", "INFY", TransactionType.DIVIDEND, BigDecimal("6"), BigDecimal("20"), BigDecimal.ZERO, now - 30 * day)
        )
        val summary = PortfolioCalculator.calculate(txs, DeterministicDemoDataProvider.allStocks.associateBy { it.symbol })
        assertEquals(BigDecimal("6.00"), summary.holdings.first().quantity)
        assertEquals(BigDecimal("120.00"), summary.totalDividends)
        assertTrue("Realized PnL should be positive", summary.totalRealizedPnl > BigDecimal.ZERO)
        assertNotNull(summary.xirrPct)
    }

    @Test
    fun backtestingEngineProducesValidCurvesWithoutNaN() {
        val res = BacktestingEngine.run(
            BacktestConfig(
                strategyName = "Test SMA",
                entryExpression = "SMA20 CROSSES ABOVE SMA50",
                exitExpression = "SMA20 CROSSES BELOW SMA50",
                initialCapital = 100_000.0
            ),
            DeterministicDemoDataProvider.dailySeriesMap
        )
        assertTrue(res.equityCurve.isNotEmpty())
        assertTrue(res.maxDrawdownPct <= 0.0)
        assertFalse(res.sharpeRatio.isNaN())
        assertFalse(res.cagrPct.isNaN())
    }

    @Test
    fun lensAiConvertsNaturalLanguageToValidScreenerQuery() {
        val msg = LensAiEngine.respond("Find companies with strong profitability, low debt, and consistent revenue growth", DeterministicDemoDataProvider.allStocks)
        assertNotNull(msg.suggestedScreenerExpression)
        val parsed = ScreenerExpressionParser.parse(msg.suggestedScreenerExpression!!)
        assertTrue(parsed is ScreenerExpressionParser.ParseResult.Ok)
    }
}
