# StockLens Pro — Implementation Task Tracker

> Last updated: 2026-12-29

## Phase 0 — Workspace Inspection & Planning
- [x] Inspect workspace and development tools
- [x] Identify JDK 25 (Android Studio1 JBR), Android SDK 37, Gradle 9.9.4
- [x] Note environment blockers: Python executable unavailable locally (WindowsApps stub), Docker unavailable locally
- [x] Check GitHub authentication (`Ansh79825` connected via plugin `gh`)
- [x] Define 18-module Clean Architecture layout

## Phase 1 — Foundation
- [x] Initialize Gradle project, version catalog, settings, properties
- [x] `:core:model` — Pure domain models
- [x] `:core:common` — Indian formatters (₹, Cr, Lakh), MarketSessionUtil, Dispatchers
- [x] `:core:designsystem` — Dark (default), Light, AMOLED Black themes, Emerald accent, tabular numerals, reusable UI components
- [x] `:core:database` — Room database (14 entities), DAOs, Hilt DI
- [x] `:core:datastore` — Preferences DataStore
- [x] `:core:network` — Retrofit API contract, OkHttp client (redacted logging), DTOs
- [x] `:core:data` — Deterministic demo dataset (60+ NSE/BSE stocks), analytical engines, repository, Hilt DI

## Phase 2 — Functional Market Experience
- [x] `:core:charts` — Native Compose Canvas charting engine (Candlestick, Heikin-Ashi, OHLC, Line, Area, pinch-zoom, pan, crosshair, overlays, sub-panels, drawing tools, Treemap, Donut, DualLine, NormalizedComparison)
- [x] `:feature:dashboard` — Market intelligence dashboard (customizable section order)
- [x] `:feature:search` — Debounced fuzzy global search
- [x] `:feature:markets` — Markets overview, interactive treemap heatmap, sector intelligence

## Phase 3 — Advanced Screener Engine
- [x] Safe recursive-descent AST expression lexer, parser, validator, evaluator (zero raw SQL!)
- [x] Fixed tokenizer bug for whitespace before Indian unit suffixes (`10000 Cr`)
- [x] 25 educational preset strategies with exact rules and explanations
- [x] `:feature:screener` — Expression editor, visual clause chips, sorting, compact/expanded density, saved screeners CRUD, CSV export

## Phase 4 — Research Terminal
- [x] `:feature:stockdetails` — 9-tab terminal (Overview, Charts, Technicals, Fundamentals, Financials, Shareholding, Actions, Peers, News) + offline Notes + Watchlist/Alert/Compare actions
- [x] DuPont 3-factor, Piotroski F-score (9 criteria), Altman Z-score (banking exclusion note), 3Y CAGRs
- [x] Drawing tools (Horizontal, Vertical, Trendline, Fibonacci) persisted in Room
- [x] Stock comparison (up to 5 stocks) in `:feature:analytics`

## Phase 5 — Portfolio & Watchlists
- [x] `:feature:watchlist` — Multiple static & dynamic screener watchlists, reorder, tags, offline persistence
- [x] `:feature:portfolio` — Manual buy/sell/dividend entry, CSV export, BigDecimal weighted average cost, XIRR (Newton-Raphson), volatility, max drawdown, Sharpe, HHI, donut allocation, equity curve
- [x] `:feature:settings` — Theme switcher (Dark/Light/AMOLED), Demo Auth, Dashboard visibility toggles, Backend URL, Haptics

## Phase 6 — Quantitative Features
- [x] Quantitative backtesting engine (no look-ahead bias: close(t) -> open(t+1), brokerage/slippage bps, SL/TP, benchmark, Sharpe/Sortino)
- [x] Paper trading simulator (prominent PAPER TRADING badges, market/limit/stop orders, journal, P&L)

## Phase 7 — Intelligence & Integrations
- [x] Intelligent alerts engine (cooldown protection, history, evaluator)
- [x] Financial news & corporate event calendars (bookmarks, category filters)
- [x] Lens AI research assistant (offline NL -> validated screener AST, grounded ratio/stock explanations, citations)

## Phase 8 — Backend, Web Demo, Testing, CI/CD & Docs
- [x] Complete FastAPI + PostgreSQL + Redis + SQLAlchemy + Alembic backend + Docker Compose + Pytest suite (unverified locally due to missing Python/Docker; runs in GitHub Actions CI)
- [x] Interactive web demo (`web-demo/index.html`) for GitHub Pages live demo
- [x] Android unit tests executed and passing: **7/7 PASSED** (`StockLensEnginesTest`)
- [x] Full 18-module Debug APK compiled locally: **20.29 MB** (`app/build/outputs/apk/debug/app-debug.apk`)
- [x] GitHub Actions CI/CD workflow (`.github/workflows/ci.yml`)
- [x] Complete engineering docs with Mermaid diagrams + Hinglish `docs/LEARNING_GUIDE.md`
- [ ] Push to GitHub (`Ansh79825/StockLensPro`), enable GitHub Pages live demo, publish Release APK download link
