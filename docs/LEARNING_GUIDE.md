# StockLens Pro — Complete Engineering Learning Guide (Hinglish)

> Ye guide **StockLens Pro ke actual implemented code** ko beginner-friendly Hinglish mein explain karti hai. Koi generic Android theory nahi — har path, class, aur flow asli project se liya gaya hai!

---

## 1. `:core:model` — Pure Domain Models

- **Ye module kya karta hai?** Poore app ke data blueprints (models & enums) yahan rakhe gaye hain — jaise `StockSummary`, `OHLCVBar`, `FundamentalMetrics`, `TechnicalSnapshot`, `PortfolioTransaction`, `BacktestResult`.
- **Iski zarurat kyu hai?** Agar saare models ek hi `:app` module mein hote, to `:core:database`, `:core:network`, aur `:feature:screener` ek dusre se ulajh jaate. `:core:model` kisi Android class par depend nahi karta — isliye ye ultra-fast aur clean hai.
- **Files:**
  - `core/model/src/main/java/com/stocklens/pro/core/model/Enums.kt`
  - `core/model/src/main/java/com/stocklens/pro/core/model/MarketModels.kt`
  - `core/model/src/main/java/com/stocklens/pro/core/model/FeatureModels.kt`
- **Alternative:** Single-module models (simple chhote apps ke liye theek, par fintech scale par messy ho jaata hai).

---

## 2. `:core:common` — Formatters, Market Session & Helpers

- **Ye module kya karta hai?** Indian financial formatting (`₹`, `Cr`, `Lakh`, signed `%`), `Asia/Kolkata` market session status (`PRE_OPEN`, `OPEN`, `POST_CLOSE`, `CLOSED`, `HOLIDAY`), CSV escaping, aur Hilt `DispatchersModule`.
- **Actual File:** `core/common/src/main/java/com/stocklens/pro/core/common/Formatters.kt`
- **Industry Tip:** Financial apps mein Indian numbering (`₹1,73,850 Cr`) aur IST timezone handling centralized hona chahiye warna alag screens par alag formats dikhte hain.

---

## 3. `:core:designsystem` — Premium Terminal Theme & Tokens

- **Ye module kya karta hai?** StockLens Pro ka visual identity: **Dark (default Midnight Navy)**, **AMOLED Black**, aur **Clean Light** themes + Emerald Green accent + Tabular Numerals (`fontFeatureSettings = "tnum"`).
- **Tabular Numerals kyu zaroori hain?** Jab price `1785.11` se `1788.90` change hota hai, normal fonts mein digits hilte (jitter) hain. `tnum` se har digit ki width fixed rehti hai — bilkul Bloomberg/TradingView jaisa feel!
- **Files:** `core/designsystem/src/main/java/com/stocklens/pro/core/designsystem/Theme.kt` aur `Components.kt`.

---

## 4. `:core:database` — Room Offline Source of Truth

- **Ye module kya karta hai?** SQLite ke upar type-safe Room database (`StockLensDatabase`) banata hai. Isme 14 entities hain: `cached_stocks`, `saved_screeners`, `watchlists`, `watchlist_items`, `portfolios`, `portfolio_transactions`, `paper_orders`, `price_alerts`, `alert_events`, `research_notes`, `recent_searches`, `bookmarked_news`, `chart_drawings`, `recently_viewed`.
- **Offline caching kaise kaam karti hai?** `StockLensRepository` app start hote hi stocks ko Room mein upsert karta hai aur saare user actions Room `Flow` ke through real-time UI ko update karte hain.
- **Files:** `core/database/src/main/java/com/stocklens/pro/core/database/Entities.kt` & `StockLensDatabase.kt`.

---

## 5. `:core:datastore` — User Preferences Persistence

- **Ye module kya karta hai?** Light/Dark/AMOLED theme, dashboard section ordering/visibility, API URL, guest/email auth state, aur paper-trading virtual cash ledger ko asynchronously store karta hai (SharedPreferences ka modern replacement).
- **File:** `core/datastore/src/main/java/com/stocklens/pro/core/datastore/UserPreferencesDataSource.kt`

---

## 6. `:core:data` — Brain of StockLens Pro (Engines + Repository)

Is module mein saara core financial intelligence hai:

1. **`ScreenerExpressionParser.kt`** — Safe recursive-descent lexer + parser + AST evaluator.
   - Example: `MarketCap > 10000 Cr AND ROCE > 20 AND DebtToEquity < 0.5`
   - **Security:** Ye user input ko kabhi SQL ya `eval()` mein nahi dalta! Pehle tokens banta hai, phir AST tree validate karta hai, phir sirf whitelist metrics ke against evaluate karta hai.
   - Includes **25+ educational preset screeners**.
2. **`TechnicalIndicatorEngine.kt`** — Accurate formulas for SMA, EMA, Wilder's RSI(14), MACD(12,26,9), Bollinger Bands(20,2), ATR(14), ADX(14), Stochastic, CCI(20), OBV, MFI(14), VWAP, 30D Volatility, aur Heikin-Ashi.
3. **`FundamentalAnalyticsEngine.kt`** — DuPont 3-factor ROE decomposition, Piotroski F-Score (9 criteria), Altman Z-Score (with bank/NBFC exclusion disclaimer), aur 3Y CAGR.
4. **`PortfolioCalculator.kt`** — `BigDecimal` weighted average cost basis (floating-point rounding bugs avoid karne ke liye!), realized/unrealized P&L, dividends, Newton-Raphson **XIRR**, annualized volatility, max drawdown, Sharpe ratio, aur HHI concentration.
5. **`BacktestingEngine.kt`** — **Look-ahead bias prevention:** signal `close(t)` par calculate hota hai aur order `open(t+1)` par fill hota hai! Brokerage + slippage bps, stop-loss, take-profit aur equal-weight benchmark ke saath.
6. **`LensAiEngine.kt`** — Natural language query ko validated screener AST mein convert karta hai (zero API key needed!).
7. **`StockLensRepository.kt`** — Single Source of Truth jo Room, DataStore aur Demo provider ko connect karta hai. Hilt `@Singleton` + `@Inject constructor(...)` se har ViewModel mein inject hota hai.

---

## 7. `:core:charts` — Native Compose Canvas Charting Engine

- **Ye module kya karta hai?** Koi third-party chart wrapper nahi — poora Candlestick, Heikin-Ashi, OHLC, Line, Area chart pure **Jetpack Compose `Canvas`** se likha gaya hai!
- **Gestures:** `detectTransformGestures` se pinch-zoom & horizontal pan, `detectTapGestures` se crosshair OHLCV inspection aur drawing tools (Horizontal, Vertical, Trendline, Fibonacci retracement).
- **Sub-panels:** Volume histogram, RSI(14) with 30/70 guides, MACD histogram & line.
- **Files:** `core/charts/src/main/java/com/stocklens/pro/core/charts/FinancialChart.kt` & `AnalyticsCharts.kt`.

---

## 8. ViewModel + StateFlow + Hilt Data Flow Example

1. User Screener screen kholta hai -> `hiltViewModel()` automatically `ScreenerViewModel` deta hai.
2. Hilt `StockLensRepository` inject karta hai.
3. User expression edit karta hai -> `expression: MutableStateFlow<String>` update hoti hai.
4. `combine(...)` operator automatically validate + AST execute + sort + search-within-results karta hai.
5. Result `StateFlow<ScreenerUiState>` ke through `collectAsStateWithLifecycle()` ko milta hai.
6. Compose sirf changed rows recompose karta hai!

---

## 9. FastAPI Backend (`backend/`)

- `app/main.py`: Versioned REST endpoints (`/api/v1/health`, `/api/v1/markets/overview`, `/api/v1/stocks/search`, `/api/v1/stocks/{symbol}/quote`, `/api/v1/screener/execute`, `/api/v1/research/lens-ai`) + WebSocket `/ws/quotes`.
- `app/services/screener_parser.py`: Python `ast` module se safe parser (calls/imports/attributes strictly blocked!).
- `app/db/models.py`: Normalized PostgreSQL SQLAlchemy schema (`Numeric` decimals for money, UTC timestamps, composite indexes).
- `tests/test_api.py`: Automated Pytest suite.

---

## 10. Practice Exercises (Khud try karke seekhein!)

1. **Add a new Screener Preset:** `ScreenerExpressionParser.kt` ke `PRESET_SCREENERS` list mein apni strategy add karo (e.g. `PE < 15 AND DividendYield > 3 AND PromoterPledge < 1`).
2. **Add a new Technical Indicator Overlay:** `FinancialChart.kt` mein `EMA 50` overlay add karo `TechnicalIndicatorEngine.emaSeries(closes, 50)` use karke.
3. **Add a new Portfolio Metric:** `PortfolioCalculator.kt` mein Beta or Dividend Yield % on cost add karke UI card mein dikhao.
4. **Run Unit Tests:** `gradle :core:data:testDebugUnitTest` run karke sabhi 7 test cases pass hote dekho.
