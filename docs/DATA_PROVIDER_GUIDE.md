# StockLens Pro — Market Data Provider Guide

## Provider Abstractions
The FastAPI backend defines clean abstract interfaces in `backend/app/providers/base.py`:
- `QuoteProvider`
- `HistoricalDataProvider`
- `FundamentalDataProvider`
- `CorporateActionProvider`
- `NewsProvider`
- `MarketCalendarProvider`
- `StreamingDataProvider`

## Supported Data Modes
| Mode | Meaning | Default |
|---|---|---|
| `DEMO` | Deterministic synthetic NSE/BSE dataset for dev/testing | Yes |
| `HISTORICAL` | End-of-day licensed historical bars | Configurable |
| `DELAYED` | Delayed market feed from an authorized provider | Requires API key |
| `REAL-TIME` | Live WebSocket stream from an authorized exchange/broker API | Requires API key |

## Before Connecting Any Real Provider
Verify:
1. Official API documentation and NSE/BSE coverage
2. Rate limits and free-tier restrictions
3. Real-time vs delayed latency guarantees
4. Redistribution and commercial usage rights (do NOT scrape restricted sites)
5. Environment variable injection (`MARKET_DATA_API_KEY` inside `.env`, never hardcoded)
