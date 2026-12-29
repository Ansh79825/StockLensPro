# StockLens Pro — Security, Data Licensing & Testing Notes

## Security Controls
- Zero hardcoded API credentials or secrets in source code.
- Safe recursive-descent AST screener parsers (both Kotlin and Python) — **zero raw SQL or `eval()`**.
- Android `usesCleartextTraffic="false"` and `allowBackup="false"`.
- OkHttp logging redacts `Authorization` and `Cookie` headers.
- Monetary portfolio values use `BigDecimal` (Android) and `Numeric(18, 4)` (PostgreSQL).
- Environment variables configured via `.env.example` (`.env` is gitignored).

## Data Modes & Licensing Transparency
1. `DEMO` — Default mode. Deterministic synthetic dataset of 60+ NSE/BSE research instruments. Clearly badged across every screen.
2. `HISTORICAL` — Intended for licensed EOD OHLCV imports.
3. `DELAYED` — Intended for authorized delayed market feeds.
4. `REAL-TIME` — Intended for authorized broker/exchange streaming feeds with valid API credentials.

## Testing Strategy
- Android JVM unit tests in `core/data/src/test/.../StockLensEnginesTest.kt`:
  - All 25 preset screeners parse validly
  - SQL injection / unknown fields rejected
  - Nested logic & Indian `Cr` units evaluated
  - Technical indicator formulas (SMA, RSI, Bollinger Bands, Heikin-Ashi)
  - Portfolio `BigDecimal` math, dividends, realized P&L, XIRR
  - Backtesting curves, drawdown <= 0, no NaN
  - Lens AI natural-language-to-AST conversion
- Backend Pytest suite in `backend/tests/test_api.py`.
- CI/CD automated via `.github/workflows/ci.yml`.
