package com.stocklens.pro.core.data

import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.model.LensAiMessage
import com.stocklens.pro.core.model.StockSummary
import java.util.UUID

/**
 * Grounded offline Lens AI financial research engine.
 * Converts natural language prompts into validated screener AST queries and explains financial metrics
 * strictly from available dataset values — never fabricates prices or gives buy/sell advice.
 */
object LensAiEngine {

    fun respond(
        userPrompt: String,
        stocks: List<StockSummary>
    ): LensAiMessage {
        val q = userPrompt.trim()
        val lower = q.lowercase()
        val now = System.currentTimeMillis()
        val mentioned = stocks.filter {
            lower.contains(it.symbol.lowercase()) || lower.contains(it.companyName.lowercase().substringBefore(" "))
        }.take(3)

        // 1. Natural language → Screener query conversion
        if (lower.contains("find") || lower.contains("screen") || lower.contains("filter") ||
            lower.contains("companies with") || lower.contains("stocks with") || lower.contains("strong profitability")
        ) {
            val clauses = mutableListOf<String>()
            val notes = mutableListOf<String>()
            if (lower.contains("profitability") || lower.contains("quality") || lower.contains("roce") || lower.contains("roe")) {
                clauses.add("ROCE > 18")
                clauses.add("ROE > 15")
                notes.add("Profitability mapped to ROCE > 18% and ROE > 15%.")
            }
            if (lower.contains("low debt") || lower.contains("debt free") || lower.contains("safe")) {
                clauses.add("DebtToEquity < 0.5")
                notes.add("Low debt mapped to Debt/Equity < 0.5.")
            }
            if (lower.contains("growth") || lower.contains("consistent")) {
                clauses.add("RevenueGrowth3Y > 12")
                clauses.add("ProfitGrowth3Y > 12")
                notes.add("Growth mapped to 3Y Revenue & Profit CAGR > 12%.")
            }
            if (lower.contains("cheap") || lower.contains("value") || lower.contains("undervalued") || lower.contains("low pe")) {
                clauses.add("PE < 22")
                notes.add("Value mapped to P/E < 22x.")
            }
            if (lower.contains("dividend") || lower.contains("income")) {
                clauses.add("DividendYield > 1.8")
                notes.add("Dividend screen set to Yield > 1.8%.")
            }
            if (lower.contains("oversold") || lower.contains("rsi")) {
                clauses.add("RSI14 < 40")
                notes.add("Oversold mapped to RSI(14) < 40.")
            }
            if (lower.contains("momentum") || lower.contains("breakout")) {
                clauses.add("Return3M > 8")
                clauses.add("Price > SMA50")
                notes.add("Momentum mapped to 3M Return > 8% and Price > SMA50.")
            }
            if (lower.contains("large")) clauses.add("MarketCap > 100000 Cr")
            if (lower.contains("mid")) clauses.add("MarketCap BETWEEN 25000 AND 120000")
            if (lower.contains("small")) clauses.add("MarketCap < 25000 Cr")
            if (clauses.isEmpty()) {
                clauses.addAll(listOf("ROCE > 18", "DebtToEquity < 0.6", "RevenueGrowth3Y > 10"))
                notes.add("Applied balanced quality-growth defaults.")
            }
            val expr = clauses.joinToString(" AND ")
            val astResult = ScreenerExpressionParser.parse(expr)
            val matchCount = if (astResult is ScreenerExpressionParser.ParseResult.Ok) {
                stocks.count { ScreenerExpressionParser.evaluate(astResult.ast, it) }
            } else 0
            val sampleSymbols = if (astResult is ScreenerExpressionParser.ParseResult.Ok) {
                stocks.filter { ScreenerExpressionParser.evaluate(astResult.ast, it) }.take(5).joinToString(", ") { it.symbol }
            } else ""

            return LensAiMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                content = buildString {
                    appendLine("Converted your criteria into a validated screener expression ($matchCount matches in DEMO universe):")
                    appendLine()
                    appendLine("Assumptions:")
                    notes.forEach { appendLine("• $it") }
                    if (sampleSymbols.isNotEmpty()) {
                        appendLine()
                        appendLine("Top matches: $sampleSymbols")
                    }
                    appendLine()
                    append("Note: Passing a screen is for research discovery only, not a buy/sell recommendation.")
                },
                suggestedScreenerExpression = expr,
                citations = listOf("StockLens Screener AST Engine", "DEMO Universe (${stocks.size} stocks)"),
                timestampUtc = now
            )
        }

        // 2. Compare two or more mentioned stocks
        if (mentioned.size >= 2) {
            val table = mentioned.joinToString("\n\n") { s ->
                "${s.symbol} (${s.sector})\n• Price: ${Formatters.formatPrice(s.price)} (${Formatters.formatPercent(s.changePercent)})\n• MCap: ${Formatters.formatMarketCapCr(s.fundamentals.marketCapCr)} | P/E: ${Formatters.formatNumber(s.fundamentals.pe)}\n• ROE: ${Formatters.formatPercent(s.fundamentals.roe, false)} | ROCE: ${Formatters.formatPercent(s.fundamentals.roce, false)} | D/E: ${Formatters.formatNumber(s.fundamentals.debtToEquity)}\n• 3Y Rev CAGR: ${Formatters.formatPercent(s.fundamentals.revenueGrowth3Y, false)} | RSI(14): ${Formatters.formatNumber(s.technicals.rsi14)}"
            }
            return LensAiMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                content = "Side-by-side factual snapshot (DEMO data):\n\n$table\n\nInterpretation: Compare profitability alongside valuation multiples and balance-sheet leverage within the same sector. No single ratio identifies the best investment.",
                citations = mentioned.map { "${it.symbol} DEMO Snapshot" },
                timestampUtc = now
            )
        }

        // 3. Single stock summary
        if (mentioned.size == 1) {
            val s = mentioned.first()
            return LensAiMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                content = buildString {
                    appendLine("${s.companyName} (${s.symbol} · ${s.exchange}) — Research Snapshot")
                    appendLine("• Price: ${Formatters.formatPrice(s.price)} (${Formatters.formatPercent(s.changePercent)} today)")
                    appendLine("• Valuation: P/E ${Formatters.formatNumber(s.fundamentals.pe)}x · P/B ${Formatters.formatNumber(s.fundamentals.pb)}x · EV/EBITDA ${Formatters.formatNumber(s.fundamentals.evEbitda)}x")
                    appendLine("• Quality: ROE ${Formatters.formatPercent(s.fundamentals.roe, false)} · ROCE ${Formatters.formatPercent(s.fundamentals.roce, false)} · Op Margin ${Formatters.formatPercent(s.fundamentals.operatingMargin, false)}")
                    appendLine("• Balance Sheet: D/E ${Formatters.formatNumber(s.fundamentals.debtToEquity)} · FCF ${Formatters.formatMarketCapCr(s.fundamentals.freeCashFlowCr)}")
                    appendLine("• Technicals: RSI(14) ${Formatters.formatNumber(s.technicals.rsi14)} · 1M ${Formatters.formatPercent(s.technicals.return1M)} · 1Y ${Formatters.formatPercent(s.technicals.return1Y)}")
                    appendLine()
                    append("Distinction: All numbers above are deterministic DEMO facts. Consult audited filings before making investment decisions.")
                },
                citations = listOf("${s.symbol} DEMO Financials", "TechnicalIndicatorEngine"),
                timestampUtc = now
            )
        }

        // 4. Financial concepts explanations
        if (lower.contains("roce") || lower.contains("roe") || lower.contains("dupont")) {
            return LensAiMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                content = "ROCE vs ROE & DuPont Analysis:\n• ROCE = EBIT / Capital Employed — measures operating return on both equity and debt.\n• ROE = Net Profit / Shareholder Equity — can be boosted by leverage.\n• DuPont breaks ROE into 3 factors: Net Margin × Asset Turnover × Equity Multiplier.\n\nEducational tip: For non-financial companies, compare ROCE against cost of capital and check that Debt/Equity stays conservative.",
                citations = listOf("StockLens Educational Library"),
                timestampUtc = now
            )
        }
        if (lower.contains("rsi") || lower.contains("macd") || lower.contains("bollinger") || lower.contains("technical")) {
            return LensAiMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                content = "Core Technical Indicators:\n• RSI(14): Momentum oscillator (0–100). Readings <30 suggest oversold pressure; >70 suggest overbought momentum.\n• MACD(12,26,9): Trend-following spread between 12 and 26 EMAs with a 9-period signal line.\n• Bollinger Bands(20,2): Volatility envelope 2 standard deviations around SMA(20).\n\nAlways pair technical signals with risk controls and fundamental context.",
                citations = listOf("TechnicalIndicatorEngine Methodology"),
                timestampUtc = now
            )
        }
        if (lower.contains("piotroski") || lower.contains("altman") || lower.contains("z-score")) {
            return LensAiMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                content = "Quality & Distress Models:\n• Piotroski F-Score (0–9): Tests profitability, leverage/liquidity, and operating efficiency trends YoY.\n• Altman Z-Score: Estimates balance-sheet distress risk for manufacturing/non-financial firms (Safe ≥ 2.99, Grey 1.81–2.99, Distress < 1.81).\n\nLimitation: Altman Z-Score is NOT applicable to Banks or NBFCs.",
                citations = listOf("FundamentalAnalyticsEngine"),
                timestampUtc = now
            )
        }

        // 5. Default helpful prompt
        return LensAiMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            content = "I am Lens AI (grounded offline mode — no API key required).\nTry asking:\n• \"Find companies with strong profitability, low debt, and consistent revenue growth\"\n• \"Compare INFY and TCS\"\n• \"Explain HDFCBANK\"\n• \"Explain ROCE vs ROE and DuPont analysis\"\n• \"Explain RSI and MACD\"\n\nWhen connected to the FastAPI backend with an optional AI key, Lens AI can also summarize authorized filings.",
            citations = listOf("StockLens Local Grounding Engine"),
            timestampUtc = now
        )
    }
}
