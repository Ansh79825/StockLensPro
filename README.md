# StockLens Pro — Advanced Stock Market Intelligence Platform

> **Created by Ansh Gupta** · **Educational Research & Paper-Trading Platform** for the Indian Equity Market (NSE/BSE), designed for global extensibility.

[![StockLens Pro CI/CD](https://github.com/Ansh79825/StockLensPro/actions/workflows/ci.yml/badge.svg)](https://github.com/Ansh79825/StockLensPro/actions/workflows/ci.yml)

## Quick Links

- **Live Interactive Web Demo (GitHub Pages):** https://ansh79825.github.io/StockLensPro/
- **Android APK Download (Latest Release):** https://github.com/Ansh79825/StockLensPro/releases/latest
- **Complete Technical Deep-Dive & Tech Stack PDF (54 Pages, Hinglish — Every File + Full Stack):** [docs/StockLens_Pro_Complete_Technical_DeepDive_Guide.pdf](docs/StockLens_Pro_Complete_Technical_DeepDive_Guide.pdf)
- **Hinglish Explanation PDF (Non-Technical + Stock Terms):** [docs/StockLens_Pro_Complete_Hinglish_Guide.pdf](docs/StockLens_Pro_Complete_Hinglish_Guide.pdf) ([Direct PDF Download](https://github.com/Ansh79825/StockLensPro/releases/download/v1.1.0/StockLens_Pro_Complete_Hinglish_Guide.pdf))
- **Hinglish Learning Guide (Developer Markdown):** [docs/LEARNING_GUIDE.md](docs/LEARNING_GUIDE.md)
- **Architecture & Mermaid Diagrams:** [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)

## Overview

StockLens Pro is a native **Kotlin + Jetpack Compose + Material 3** Android stock market intelligence terminal backed by a **FastAPI + PostgreSQL + Redis + SQLAlchemy + Alembic** backend.

### Core Highlights
- **18 Gradle Modules** enforcing Clean Architecture boundaries (`:core:model`, `:core:common`, `:core:designsystem`, `:core:database`, `:core:datastore`, `:core:network`, `:core:data`, `:core:charts`, `:feature:*`, `:app`).
- **Native Jetpack Compose Canvas Charting Engine** — Candlestick, Heikin-Ashi, OHLC, Line, Area, pinch-to-zoom, horizontal pan, crosshair HUD, SMA/EMA/Bollinger/VWAP overlays, Volume/RSI/MACD sub-panels, and persistent drawing tools (Horizontal, Vertical, Trendline, Fibonacci).
- **Safe AST Stock Screener Engine** — Recursive-descent lexer, parser, validator, and evaluator supporting `AND`, `OR`, `NOT`, nested parentheses, `BETWEEN`, `CROSSES ABOVE/BELOW`, metric-to-metric comparisons, and Indian units (`Cr`, `L`, `K`, `%`). **Never executes raw SQL or arbitrary code.** Includes **25+ educational presets**.
- **Research Terminal** — Overview, Charts, Technicals, Fundamentals (DuPont 3-Factor, Piotroski F-Score, Altman Z-Score), Financials (Consolidated/Standalone, Annual/Quarterly), Shareholding, Corporate Actions, Peers, News, and offline Research Notes.
- **Portfolio Intelligence** — `BigDecimal` weighted average cost basis, realized/unrealized P&L, dividends, Newton-Raphson **XIRR**, annualized volatility, max drawdown, Sharpe ratio, HHI concentration, sector allocation donut chart, and CSV export.
- **Quantitative Backtesting Engine** — Signal on `close(t)`, execution on `open(t+1)` to prevent look-ahead bias, brokerage & slippage bps, stop-loss/take-profit, benchmark comparison, Sharpe/Sortino, drawdown curve, and trade log.
- **Paper Trading Simulator** — Clearly labeled virtual-money environment with Market/Limit/Stop orders, brokerage caps, positions, and trading journal.
- **Lens AI Research Assistant** — Grounded offline natural-language-to-AST screener query converter and educational concept explainer with citations & timestamps (no API key required).
- **Premium Design System** — Default **Midnight Navy + Emerald Dark**, **AMOLED Black**, and **Clean Light** themes with tabular numerals (`tnum`).
- **Transparent Data Modes** — Explicitly separates `DEMO`, `HISTORICAL`, `DELAYED`, and `REAL-TIME`. Synthetic demo data is **never** presented as live market prices.

## Architecture Diagram

```mermaid
flowchart TD
    UI["Feature Modules (Compose Screens + ViewModels)"] --> DATA[":core:data (Repositories + Engines)"]
    UI --> CHARTS[":core:charts (Compose Canvas Engine)"]
    UI --> DS[":core:designsystem (Themes + Tokens)"]
    DATA --> DB[":core:database (Room Offline Cache)"]
    DATA --> DS_PREF[":core:datastore (Preferences)"]
    DATA --> NET[":core:network (Retrofit + OkHttp)"]
    DATA --> MODEL[":core:model (Pure Domain Models)"]
    NET --> API["FastAPI Backend (PostgreSQL + Redis + WebSocket)"]
```

## Local Setup (Windows)

### Android App
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio1\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
gradle :core:data:testDebugUnitTest :app:assembleDebug
```
Or open `StockLensPro/` directly in Android Studio and press Run.

### FastAPI Backend (Docker)
```powershell
docker compose -f infrastructure/docker-compose.yml up --build
```
- API Docs: `http://localhost:8000/docs`
- Health Check: `http://localhost:8000/api/v1/health`
- Android Emulator URL: `http://10.0.2.2:8000/api/v1/`

## Disclaimer
StockLens Pro is an educational financial research and paper-trading platform. It does **not** execute real-money trades or provide personalized investment advice. Demo figures are deterministic synthetic values for development and testing.
