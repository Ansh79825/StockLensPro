# StockLens Pro — System Architecture & Module Design

## 1. Overall System Architecture

```mermaid
flowchart LR
    Android["Android Client (Kotlin + Jetpack Compose)"] -->|REST / HTTPS| API["FastAPI Gateway (/api/v1)"]
    Android -->|WSS| WS["WebSocket Quote Stream (/ws/quotes)"]
    Android --> Room["Room SQLite (Offline Source of Truth)"]
    API --> Redis["Redis (Quote Cache & Rate Limiting)"]
    API --> PG["PostgreSQL (Normalized Financial Schema)"]
    API --> Providers["Provider Abstractions (Demo / Authorized APIs)"]
```

## 2. Android Module Dependency Graph

```mermaid
graph TD
    app[":app"] --> f_dash[":feature:dashboard"]
    app --> f_mkt[":feature:markets"]
    app --> f_src[":feature:search"]
    app --> f_scr[":feature:screener"]
    app --> f_det[":feature:stockdetails"]
    app --> f_wl[":feature:watchlist"]
    app --> f_pf[":feature:portfolio"]
    app --> f_an[":feature:analytics"]
    app --> f_set[":feature:settings"]

    f_mkt --> charts[":core:charts"]
    f_det --> charts
    f_pf --> charts
    f_an --> charts

    charts --> data[":core:data"]
    f_dash --> data
    f_scr --> data
    f_src --> data
    f_wl --> data
    f_set --> data

    data --> db[":core:database"]
    data --> prefs[":core:datastore"]
    data --> net[":core:network"]
    data --> common[":core:common"]
    data --> model[":core:model"]
```

## 3. Screener Execution Flow (Safe AST)

```mermaid
sequenceDiagram
    participant U as User (Screener UI)
    participant VM as ScreenerViewModel
    participant P as ScreenerExpressionParser
    participant D as Stock Universe
    U->>VM: Edit expression string
    VM->>P: parse(expression)
    alt Invalid Syntax / Unknown Field
        P-->>VM: ParseResult.Err(message)
        VM-->>U: Inline validation error (Zero execution)
    else Valid AST
        P-->>VM: ParseResult.Ok(ast)
        VM->>D: evaluate(ast, stock) for each instrument
        D-->>VM: Matching List<StockSummary>
        VM-->>U: Sorted results + match count
    end
```

## 4. Quantitative Backtesting Workflow

```mermaid
flowchart LR
    Config["BacktestConfig (Entry/Exit, Capital, SL/TP, Bps)"] --> Pre["Precompute SMA20, SMA50, RSI14"]
    Pre --> Loop["Iterate bar t = startIdx..endIdx"]
    Loop --> Exit["Evaluate Exit on close(t), Fill on open(t+1)"]
    Exit --> Entry["Evaluate Entry on close(t), Fill on open(t+1)"]
    Entry --> MTM["Mark-to-Market Equity & Benchmark"]
    MTM --> Stats["CAGR, MaxDD, Sharpe, Sortino, Win Rate, Monthly Returns"]
```

## 5. Offline-First Sync Strategy
- Room database caches stock snapshots, watchlists, portfolios, transactions, saved screeners, alerts, alert events, notes, chart drawings, bookmarks, and recent searches.
- DataStore persists theme mode (`DARK`, `AMOLED`, `LIGHT`), data mode, dashboard section visibility/order, backend URL, and paper-trading virtual cash ledger.
- Default Android configuration uses `usesCleartextTraffic="false"` for security.
