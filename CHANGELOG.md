# Changelog — StockLens Pro

## [1.1.0] — 2026-12-29
### Added
- Animated **StockLens Pro Splash Screen** (`SplashScreen.kt`) with custom Canvas brand mark, emerald glow, smooth scale/fade-out transition, and **Created by Ansh Gupta** creator credit.
- Matching animated splash screen & footer credit added to the interactive live web demo (`web-demo/index.html`).
- Added **Created by Ansh Gupta** credit to `SettingsScreen.kt` About card and `README.md`.
- Bumped Android app version to `1.1.0` (`versionCode = 2`).

## [1.0.0] — 2026-12-29
### Added
- Complete 18-module native Android architecture (`Kotlin` + `Jetpack Compose` + `Material 3` + `Hilt` + `Room` + `DataStore` + `Retrofit`).
- Native Compose Canvas financial charting engine (Candlestick, Heikin-Ashi, OHLC, Line, Area, pinch-zoom, pan, crosshair OHLCV HUD, SMA/EMA/BB/VWAP overlays, Volume/RSI/MACD sub-panels, drawing tools).
- Safe recursive-descent AST stock screener engine (zero raw SQL/eval) with 25+ educational preset strategies, CSV export, and saved screeners.
- Full Stock Research Terminal (Overview, Charts, Technicals, Fundamentals w/ DuPont + Piotroski F-score + Altman Z-score, Financials w/ Consolidated vs Standalone, Shareholding, Corporate Actions, Peers, News, Notes).
- Portfolio Intelligence module with `BigDecimal` weighted average cost basis, Newton-Raphson XIRR, volatility, max drawdown, Sharpe, HHI concentration, and donut allocation chart.
- Quantitative Backtesting Engine (no look-ahead bias: `close(t)` signal → `open(t+1)` fill) with brokerage/slippage bps, stop-loss/take-profit, benchmark comparison, and trade history.
- Clearly labeled Paper Trading simulator, Intelligent Alert rules, News & Corporate Event calendars, and grounded offline Lens AI research assistant.
- FastAPI + PostgreSQL + Redis + SQLAlchemy + Alembic + Docker Compose + Pytest backend.
- Interactive Live Web Demo (`web-demo/`) deployable via GitHub Pages.
- Complete engineering docs with Mermaid diagrams and Hinglish `LEARNING_GUIDE.md`.
- GitHub Actions CI/CD workflow for Android unit tests, Debug APK build, Backend pytest, and GitHub Pages deployment.
