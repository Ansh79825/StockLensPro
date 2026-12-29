package com.stocklens.pro.core.model

enum class Exchange(val displayName: String, val timezone: String = "Asia/Kolkata") {
    NSE("NSE"),
    BSE("BSE"),
    GLOBAL("GLOBAL")
}

enum class DataMode(val label: String, val description: String) {
    DEMO("DEMO DATA", "Deterministic synthetic dataset for research & testing"),
    HISTORICAL("HISTORICAL", "End-of-day historical market series"),
    DELAYED("DELAYED", "Delayed market quotes from authorized provider"),
    REAL_TIME("REAL-TIME", "Live streaming data from authorized provider")
}

enum class MarketSessionStatus(val label: String) {
    PRE_OPEN("Pre-Open"),
    OPEN("Market Open"),
    POST_CLOSE("Post-Close"),
    CLOSED("Market Closed"),
    HOLIDAY("Holiday")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    AMOLED("AMOLED"),
    LIGHT("Light")
}

enum class ChartType(val label: String) {
    CANDLESTICK("Candles"),
    HEIKIN_ASHI("Heikin-Ashi"),
    OHLC("OHLC"),
    LINE("Line"),
    AREA("Area")
}

enum class ChartInterval(val code: String, val label: String, val intraday: Boolean = false) {
    M1("1m", "1m", true),
    M5("5m", "5m", true),
    M15("15m", "15m", true),
    M30("30m", "30m", true),
    H1("1h", "1H", true),
    D1("1d", "1D", false),
    W1("1w", "1W", false),
    MO1("1M", "1M", false)
}

enum class DrawingToolType(val label: String) {
    NONE("Inspect"),
    HORIZONTAL_LINE("Horizontal"),
    VERTICAL_LINE("Vertical"),
    TRENDLINE("Trendline"),
    FIBONACCI("Fibonacci")
}

enum class HeatmapPeriod(val label: String) {
    DAY("1D"),
    WEEK("1W"),
    MONTH("1M"),
    VOLUME("Rel Vol")
}

enum class IndicatorType(val label: String, val overlay: Boolean) {
    SMA_20("SMA 20", true),
    SMA_50("SMA 50", true),
    SMA_200("SMA 200", true),
    EMA_20("EMA 20", true),
    BOLLINGER("BB (20,2)", true),
    VWAP("VWAP", true),
    VOLUME("Volume", false),
    RSI("RSI (14)", false),
    MACD("MACD (12,26,9)", false),
    ATR("ATR (14)", false),
    ADX("ADX (14)", false),
    STOCHASTIC("Stoch (14,3)", false),
    OBV("OBV", false)
}
