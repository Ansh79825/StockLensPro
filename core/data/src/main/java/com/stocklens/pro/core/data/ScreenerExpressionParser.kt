package com.stocklens.pro.core.data

import com.stocklens.pro.core.model.ScreenerPreset
import com.stocklens.pro.core.model.StockSummary
import kotlin.math.abs

/**
 * Safe recursive-descent lexer, parser, validator, and AST evaluator for StockLens Pro screener queries.
 * NEVER executes raw SQL, JS, reflection, or arbitrary code.
 */
object ScreenerExpressionParser {

    val SUPPORTED_FIELDS: List<Pair<String, String>> = listOf(
        "MarketCap" to "Market Cap (Cr)",
        "Price" to "Price (₹)",
        "ChangePct" to "1D Change %",
        "PE" to "P/E Ratio",
        "ForwardPE" to "Forward P/E",
        "PB" to "P/B Ratio",
        "PS" to "P/S Ratio",
        "PEG" to "PEG Ratio",
        "EVEBITDA" to "EV / EBITDA",
        "EPS" to "EPS (₹)",
        "EPSGrowth" to "EPS Growth 1Y %",
        "ROE" to "ROE %",
        "ROCE" to "ROCE %",
        "ROA" to "ROA %",
        "ROIC" to "ROIC %",
        "DebtToEquity" to "Debt / Equity",
        "InterestCoverage" to "Interest Coverage",
        "CurrentRatio" to "Current Ratio",
        "QuickRatio" to "Quick Ratio",
        "GrossMargin" to "Gross Margin %",
        "OperatingMargin" to "Operating Margin %",
        "NetMargin" to "Net Margin %",
        "EBITDAMargin" to "EBITDA Margin %",
        "RevenueGrowth1Y" to "Revenue Growth 1Y %",
        "RevenueGrowth3Y" to "Revenue Growth 3Y %",
        "ProfitGrowth1Y" to "Profit Growth 1Y %",
        "ProfitGrowth3Y" to "Profit Growth 3Y %",
        "FreeCashFlow" to "Free Cash Flow (Cr)",
        "FCFYield" to "FCF Yield %",
        "DividendYield" to "Dividend Yield %",
        "DividendPayout" to "Dividend Payout %",
        "PromoterHolding" to "Promoter Holding %",
        "PromoterPledge" to "Promoter Pledge %",
        "FIIHolding" to "FII Holding %",
        "DIIHolding" to "DII Holding %",
        "InstitutionalChange" to "Institutional Δ QoQ %",
        "RSI14" to "RSI (14)",
        "MACD" to "MACD",
        "MACDHistogram" to "MACD Histogram",
        "SMA20" to "SMA 20",
        "SMA50" to "SMA 50",
        "SMA200" to "SMA 200",
        "EMA20" to "EMA 20",
        "ATR14" to "ATR (14)",
        "ADX14" to "ADX (14)",
        "StochK" to "Stochastic %K",
        "CCI20" to "CCI (20)",
        "MFI14" to "MFI (14)",
        "RelativeVolume" to "Relative Volume (x)",
        "Volatility30D" to "Volatility 30D %",
        "DistFrom52WHigh" to "Dist from 52W High %",
        "DistFrom52WLow" to "Dist from 52W Low %",
        "Return1W" to "Return 1W %",
        "Return1M" to "Return 1M %",
        "Return3M" to "Return 3M %",
        "Return1Y" to "Return 1Y %",
        "GoldenCross" to "Golden Cross (0/1)",
        "DeathCross" to "Death Cross (0/1)",
        "VolumeBreakout" to "Volume Breakout (0/1)",
        "PriceBreakout" to "Price Breakout (0/1)"
    )

    private val FIELD_KEYS_LOWER = SUPPORTED_FIELDS.associate { it.first.lowercase() to it.first }

    sealed class Expr {
        data class And(val left: Expr, val right: Expr) : Expr()
        data class Or(val left: Expr, val right: Expr) : Expr()
        data class Not(val inner: Expr) : Expr()
        data class Compare(val left: Operand, val op: String, val right: Operand) : Expr()
        data class Between(val target: Operand, val low: Operand, val high: Operand) : Expr()
    }

    sealed class Operand {
        data class NumberLit(val value: Double) : Operand()
        data class FieldRef(val name: String) : Operand()
        data class Mul(val left: Operand, val right: Operand) : Operand()
    }

    sealed class ParseResult {
        data class Ok(val ast: Expr) : ParseResult()
        data class Err(val message: String) : ParseResult()
    }

    private sealed class Token {
        data class Ident(val text: String) : Token()
        data class Num(val value: Double) : Token()
        data class Op(val text: String) : Token()
        data object LParen : Token()
        data object RParen : Token()
        data object EOF : Token()
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch == '(' -> { tokens.add(Token.LParen); i++ }
                ch == ')' -> { tokens.add(Token.RParen); i++ }
                ch == '*' -> { tokens.add(Token.Op("*")); i++ }
                ch == '>' || ch == '<' || ch == '=' || ch == '!' -> {
                    if (i + 1 < input.length && input[i + 1] == '=') {
                        tokens.add(Token.Op("$ch="))
                        i += 2
                    } else {
                        tokens.add(Token.Op("$ch"))
                        i++
                    }
                }
                ch.isDigit() || (ch == '-' && i + 1 < input.length && (input[i + 1].isDigit() || input[i + 1] == '.')) -> {
                    val start = i
                    if (ch == '-') i++
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) i++
                    val raw = input.substring(start, i)
                    val num = raw.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number: $raw")
                    // Consume optional whitespace + unit suffix (Cr, L, K, %)
                    val beforeSpace = i
                    while (i < input.length && input[i].isWhitespace()) i++
                    val restStart = i
                    while (i < input.length && (input[i].isLetter() || input[i] == '%')) i++
                    val suffix = input.substring(restStart, i).lowercase()
                    val multiplier = when (suffix) {
                        "cr", "%" -> 1.0 // MarketCap & FCF already stored in Cr
                        "l", "lakh" -> 0.01
                        "k" -> 0.0001
                        else -> {
                            i = beforeSpace
                            1.0
                        }
                    }
                    tokens.add(Token.Num(num * multiplier))
                }
                ch.isLetter() || ch == '_' -> {
                    val start = i
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) i++
                    tokens.add(Token.Ident(input.substring(start, i)))
                }
                else -> throw IllegalArgumentException("Unexpected character '$ch' at position $i")
            }
        }
        tokens.add(Token.EOF)
        return tokens
    }

    fun parse(expression: String): ParseResult {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return ParseResult.Err("Expression cannot be empty.")
        return try {
            val tokens = tokenize(trimmed)
            val parser = Parser(tokens)
            val ast = parser.parseOr()
            if (parser.peek() != Token.EOF) {
                ParseResult.Err("Unexpected token: ${parser.peek()}")
            } else {
                ParseResult.Ok(ast)
            }
        } catch (e: Exception) {
            ParseResult.Err(e.message ?: "Invalid screener expression.")
        }
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0
        fun peek(): Token = tokens.getOrElse(pos) { Token.EOF }
        fun next(): Token = tokens.getOrElse(pos++) { Token.EOF }

        fun parseOr(): Expr {
            var left = parseAnd()
            while (matchKeyword("OR")) {
                left = Expr.Or(left, parseAnd())
            }
            return left
        }

        private fun parseAnd(): Expr {
            var left = parseNot()
            while (matchKeyword("AND")) {
                left = Expr.And(left, parseNot())
            }
            return left
        }

        private fun parseNot(): Expr {
            if (matchKeyword("NOT")) return Expr.Not(parseNot())
            return parsePrimary()
        }

        private fun parsePrimary(): Expr {
            if (peek() == Token.LParen) {
                next()
                val inner = parseOr()
                if (next() != Token.RParen) throw IllegalArgumentException("Expected closing ')'")
                return inner
            }
            val left = parseOperand()
            if (matchKeyword("BETWEEN")) {
                val low = parseOperand()
                if (!matchKeyword("AND")) throw IllegalArgumentException("Expected AND in BETWEEN expression")
                val high = parseOperand()
                return Expr.Between(left, low, high)
            }
            if (matchKeyword("CROSSES")) {
                val dir = when {
                    matchKeyword("ABOVE") -> "CROSSES_ABOVE"
                    matchKeyword("BELOW") -> "CROSSES_BELOW"
                    else -> throw IllegalArgumentException("Expected ABOVE or BELOW after CROSSES")
                }
                return Expr.Compare(left, dir, parseOperand())
            }
            val opTok = next()
            if (opTok !is Token.Op || opTok.text == "*") {
                throw IllegalArgumentException("Expected comparison operator (>, <, >=, <=, =, !=, BETWEEN), got $opTok")
            }
            val right = parseOperand()
            return Expr.Compare(left, opTok.text, right)
        }

        private fun parseOperand(): Operand {
            var left = parseAtom()
            while (peek() == Token.Op("*")) {
                next()
                left = Operand.Mul(left, parseAtom())
            }
            return left
        }

        private fun parseAtom(): Operand {
            return when (val t = next()) {
                is Token.Num -> Operand.NumberLit(t.value)
                is Token.Ident -> {
                    val canonical = FIELD_KEYS_LOWER[t.text.lowercase()]
                        ?: throw IllegalArgumentException("Unknown metric '${t.text}'. Check supported fields.")
                    Operand.FieldRef(canonical)
                }
                else -> throw IllegalArgumentException("Expected metric name or number, got $t")
            }
        }

        private fun matchKeyword(kw: String): Boolean {
            val t = peek()
            if (t is Token.Ident && t.text.equals(kw, ignoreCase = true)) {
                pos++
                return true
            }
            return false
        }
    }

    fun evaluate(ast: Expr, stock: StockSummary): Boolean {
        return when (ast) {
            is Expr.And -> evaluate(ast.left, stock) && evaluate(ast.right, stock)
            is Expr.Or -> evaluate(ast.left, stock) || evaluate(ast.right, stock)
            is Expr.Not -> !evaluate(ast.inner, stock)
            is Expr.Between -> {
                val v = evalOperand(ast.target, stock) ?: return false
                val lo = evalOperand(ast.low, stock) ?: return false
                val hi = evalOperand(ast.high, stock) ?: return false
                v in lo..hi
            }
            is Expr.Compare -> {
                val l = evalOperand(ast.left, stock) ?: return false
                val r = evalOperand(ast.right, stock) ?: return false
                when (ast.op) {
                    ">" -> l > r
                    ">=" -> l >= r
                    "<" -> l < r
                    "<=" -> l <= r
                    "=" -> abs(l - r) < 1e-6
                    "!=" -> abs(l - r) >= 1e-6
                    "CROSSES_ABOVE" -> l > r && l <= r * 1.05
                    "CROSSES_BELOW" -> l < r && l >= r * 0.95
                    else -> false
                }
            }
        }
    }

    private fun evalOperand(op: Operand, s: StockSummary): Double? = when (op) {
        is Operand.NumberLit -> op.value
        is Operand.Mul -> {
            val l = evalOperand(op.left, s) ?: return null
            val r = evalOperand(op.right, s) ?: return null
            l * r
        }
        is Operand.FieldRef -> getFieldValue(s, op.name)
    }

    fun getFieldValue(s: StockSummary, field: String): Double? {
        val f = s.fundamentals
        val t = s.technicals
        return when (field) {
            "MarketCap" -> f.marketCapCr
            "Price" -> s.price
            "ChangePct" -> s.changePercent
            "PE" -> f.pe
            "ForwardPE" -> f.forwardPe
            "PB" -> f.pb
            "PS" -> f.ps
            "PEG" -> f.peg
            "EVEBITDA" -> f.evEbitda
            "EPS" -> f.eps
            "EPSGrowth" -> f.epsGrowth1Y
            "ROE" -> f.roe
            "ROCE" -> f.roce
            "ROA" -> f.roa
            "ROIC" -> f.roic
            "DebtToEquity" -> f.debtToEquity
            "InterestCoverage" -> f.interestCoverage
            "CurrentRatio" -> f.currentRatio
            "QuickRatio" -> f.quickRatio
            "GrossMargin" -> f.grossMargin
            "OperatingMargin" -> f.operatingMargin
            "NetMargin" -> f.netMargin
            "EBITDAMargin" -> f.ebitdaMargin
            "RevenueGrowth1Y" -> f.revenueGrowth1Y
            "RevenueGrowth3Y" -> f.revenueGrowth3Y
            "ProfitGrowth1Y" -> f.profitGrowth1Y
            "ProfitGrowth3Y" -> f.profitGrowth3Y
            "FreeCashFlow" -> f.freeCashFlowCr
            "FCFYield" -> f.fcfYield
            "DividendYield" -> f.dividendYield
            "DividendPayout" -> f.dividendPayout
            "PromoterHolding" -> f.promoterHolding
            "PromoterPledge" -> f.promoterPledge
            "FIIHolding" -> f.fiiHolding
            "DIIHolding" -> f.diiHolding
            "InstitutionalChange" -> f.institutionalChangeQoQ
            "RSI14" -> t.rsi14
            "MACD" -> t.macd
            "MACDHistogram" -> t.macdHistogram
            "SMA20" -> t.sma20
            "SMA50" -> t.sma50
            "SMA200" -> t.sma200
            "EMA20" -> t.ema20
            "ATR14" -> t.atr14
            "ADX14" -> t.adx14
            "StochK" -> t.stochasticK
            "CCI20" -> t.cci20
            "MFI14" -> t.mfi14
            "RelativeVolume" -> t.relativeVolume
            "Volatility30D" -> t.historicalVolatility30D
            "DistFrom52WHigh" -> t.distFrom52WHighPct
            "DistFrom52WLow" -> t.distFrom52WLowPct
            "Return1W" -> t.return1W
            "Return1M" -> t.return1M
            "Return3M" -> t.return3M
            "Return1Y" -> t.return1Y
            "GoldenCross" -> if (t.goldenCross) 1.0 else 0.0
            "DeathCross" -> if (t.deathCross) 1.0 else 0.0
            "VolumeBreakout" -> if (t.volumeBreakout) 1.0 else 0.0
            "PriceBreakout" -> if (t.priceBreakout) 1.0 else 0.0
            else -> null
        }
    }

    val PRESET_SCREENERS: List<ScreenerPreset> = listOf(
        ScreenerPreset("value", "Classic Value", "Value", "PE < 18 AND PB < 3.0 AND ROE > 14 AND DebtToEquity < 0.8", "Reasonable valuation paired with solid return on equity and conservative leverage.", "Low multiples alone can signal value traps; inspect earnings durability and cash flows."),
        ScreenerPreset("growth", "High Growth Compounders", "Growth", "RevenueGrowth3Y > 15 AND ProfitGrowth3Y > 18 AND ROCE > 18", "Consistent multi-year top-line and bottom-line expansion with strong capital returns.", "Verify whether growth is organic and supported by operating cash flows."),
        ScreenerPreset("quality", "Coffee Can Quality", "Quality", "MarketCap > 10000 Cr AND ROCE > 20 AND RevenueGrowth3Y > 12 AND DebtToEquity < 0.5", "Large, established businesses with durable capital efficiency and strong balance sheets.", "Passing quality screens never guarantees future returns; valuation still matters."),
        ScreenerPreset("dividend", "Dividend Aristocrats", "Income", "DividendYield > 2.2 AND DividendPayout BETWEEN 20 AND 75 AND FreeCashFlow > 0", "Income-oriented companies with sustainable payout ratios backed by free cash flow.", "Exceptionally high yields may reflect falling share prices or one-off dividends."),
        ScreenerPreset("low_debt", "Virtually Debt-Free", "Safety", "DebtToEquity < 0.15 AND InterestCoverage > 10 AND CurrentRatio > 1.5", "Fortress balance sheets with minimal debt burden and strong liquidity buffers.", "Conservative leverage reduces distress risk during downturns."),
        ScreenerPreset("high_roce", "High ROCE Leaders", "Quality", "ROCE > 22 AND OperatingMargin > 16 AND MarketCap > 5000 Cr", "Efficient capital allocators converting invested capital into strong operating profits.", "Compare ROCE across industry peers; asset-light sectors naturally score higher."),
        ScreenerPreset("high_roe", "High ROE Champions", "Quality", "ROE > 20 AND DebtToEquity < 0.7 AND ProfitGrowth1Y > 10", "Strong return on shareholder equity without excessive financial leverage.", "Cross-check DuPont breakdown to confirm ROE comes from margins/turnover, not debt."),
        ScreenerPreset("cash_rich", "Cash-Rich Free Cash Flow", "Cash Flow", "FCFYield > 3.0 AND FreeCashFlow > 500 Cr AND DebtToEquity < 0.5", "Companies generating substantial free cash flow relative to market value.", "Strong FCF funds dividends, buybacks, debt reduction, and organic expansion."),
        ScreenerPreset("momentum", "Momentum Leaders", "Technical", "Return3M > 8 AND Return1M > 2 AND Price > SMA50 AND RSI14 BETWEEN 52 AND 75", "Stocks exhibiting sustained relative strength across medium-term trend windows.", "Momentum strategies can experience sharp reversals during regime shifts."),
        ScreenerPreset("golden_cross", "Golden Cross (50/200)", "Technical", "SMA50 > SMA200 AND Price > SMA50 AND RelativeVolume > 1.1", "Bullish long-term moving average alignment confirming upward trend structure.", "Moving averages lag price action; confirm with broader market breadth."),
        ScreenerPreset("death_cross", "Death Cross Watch", "Technical", "SMA50 < SMA200 AND Price < SMA50", "Bearish long-term moving average structure for risk monitoring.", "Useful for reviewing downtrend risk or studying mean-reversion setups."),
        ScreenerPreset("rsi_oversold", "RSI Oversold Bounce", "Technical", "RSI14 < 38 AND ROE > 12 AND DebtToEquity < 1.0", "Fundamental survivors experiencing short-term technical pullback.", "Oversold stocks can stay oversold in strong downtrends."),
        ScreenerPreset("rsi_overbought", "RSI Overbought Zone", "Technical", "RSI14 > 68 AND Return1M > 5", "Extended short-term momentum candidates worth risk-reviewing.", "Strong trends can hold high RSI readings for extended periods."),
        ScreenerPreset("vol_breakout", "Volume Breakout", "Technical", "RelativeVolume > 1.5 AND ChangePct > 1.5", "Elevated institutional/market participation accompanied by positive price movement.", "Confirm whether volume surge reflects durable news or one-day event."),
        ScreenerPreset("price_breakout", "20-Day Price Breakout", "Technical", "PriceBreakout = 1 AND Price > SMA20 AND RelativeVolume > 1.1", "Price pushing above its recent 20-day resistance ceiling.", "Watch for false breakouts that quickly close back inside the range."),
        ScreenerPreset("high_52w", "Near 52-Week High", "Technical", "DistFrom52WHigh > -6 AND ROCE > 14", "Strong stocks trading within 6% of their annual highs.", "52-week highs often attract trend-following flows but require discipline."),
        ScreenerPreset("low_52w", "Near 52-Week Low", "Value", "DistFrom52WLow < 18 AND FreeCashFlow > 0", "Beaten-down businesses trading near annual lows while still FCF positive.", "Carefully evaluate why the market is discounting the stock."),
        ScreenerPreset("smallcap_growth", "Small-Cap Growth", "Size", "MarketCap < 25000 Cr AND RevenueGrowth3Y > 18 AND ProfitGrowth3Y > 18", "Emerging high-growth businesses with smaller market capitalization.", "Small-caps carry higher volatility, liquidity risk, and execution risk."),
        ScreenerPreset("midcap_growth", "Mid-Cap Compounders", "Size", "MarketCap BETWEEN 25000 AND 120000 Cr AND ROCE > 16 AND RevenueGrowth3Y > 12", "Mid-sized businesses transitioning into category leaders.", "Balances growth runway with stronger governance than micro-caps."),
        ScreenerPreset("largecap_quality", "Large-Cap Core Quality", "Size", "MarketCap > 100000 Cr AND ROE > 14 AND PromoterPledge < 5", "Blue-chip franchises with high liquidity and minimal promoter pledging.", "Core portfolio research starting point for conservative investors."),
        ScreenerPreset("margin_expansion", "High Operating Margins", "Quality", "OperatingMargin > 20 AND NetMargin > 12 AND GrossMargin > 35", "Businesses demonstrating pricing power and structural moat economics.", "Track whether margins are expanding or normalizing toward historical averages."),
        ScreenerPreset("inst_buying", "Institutional Accumulation", "Ownership", "InstitutionalChange > 0.3 AND FIIHolding > 10 AND DIIHolding > 8", "Stocks witnessing rising combined FII and DII ownership QoQ.", "Institutional ownership is lagged quarterly data, not real-time flow."),
        ScreenerPreset("fcf_growth", "FCF Yield + Growth", "Cash Flow", "FCFYield > 2.5 AND RevenueGrowth3Y > 10 AND OperatingMargin > 14", "Healthy balance between growth reinvestment and cash generation.", "Helpful for avoiding profit-only accounting distortions."),
        ScreenerPreset("low_vol", "Low Volatility Compounders", "Safety", "Volatility30D < 26 AND ROE > 14 AND DividendYield > 0.8", "Lower-beta compounders displaying smoother price paths.", "Defensive names may lag during aggressive risk-on rallies."),
        ScreenerPreset("turnaround", "Turnaround Candidates", "Special", "ProfitGrowth1Y > 25 AND Return1M > 0 AND DebtToEquity < 1.2", "Companies delivering sharp YoY earnings recovery with controlled debt.", "Confirm improvement persists over multiple consecutive quarters.")
    )
}
