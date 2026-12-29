from __future__ import annotations
import asyncio
import json
from datetime import datetime, timezone
from typing import List, Optional

from fastapi import FastAPI, HTTPException, Query, WebSocket, WebSocketDisconnect
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

from app.core.config import settings
from app.providers.base import DEMO_STOCKS, DemoMarketProvider
from app.services.screener_parser import run_screener, validate_expression

app = FastAPI(
    title=settings.app_name,
    version=settings.app_version,
    description=(
        "StockLens Pro Backend API — Indian equity research, safe AST stock screening, "
        "portfolio analytics, backtesting, alerts, and DEMO data streaming."
    ),
    openapi_url="/api/v1/openapi.json",
    docs_url="/docs",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=[o.strip() for o in settings.cors_origins.split(",") if o.strip()],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

provider = DemoMarketProvider()


class ScreenerRequest(BaseModel):
    expression: str = Field(..., max_length=512, examples=["MarketCap > 10000 Cr AND ROCE > 20 AND DebtToEquity < 0.5"])
    sort_by: str = "marketcap"
    descending: bool = True
    limit: int = Field(default=50, ge=1, le=500)


class AiQueryRequest(BaseModel):
    prompt: str = Field(..., max_length=600)


@app.get("/api/v1/health")
def health():
    return {
        "status": "ok",
        "version": settings.app_version,
        "data_mode": settings.data_mode,
        "timestamp_utc": datetime.now(timezone.utc).isoformat(),
    }


@app.get("/api/v1/markets/overview")
def market_overview():
    adv = sum(1 for s in DEMO_STOCKS if s["change_pct"] > 0)
    dec = sum(1 for s in DEMO_STOCKS if s["change_pct"] < 0)
    return {
        "data_mode": settings.data_mode,
        "session": "DEMO_SNAPSHOT",
        "indices": [
            {"symbol": "NIFTY 50", "name": "NIFTY 50", "value": 24682.40, "change": 148.65, "change_percent": 0.61},
            {"symbol": "SENSEX", "name": "BSE SENSEX", "value": 81492.15, "change": 462.30, "change_percent": 0.57},
            {"symbol": "BANKNIFTY", "name": "BANK NIFTY", "value": 52840.80, "change": 294.20, "change_percent": 0.56},
            {"symbol": "INDIAVIX", "name": "INDIA VIX", "value": 13.42, "change": -0.48, "change_percent": -3.45},
        ],
        "breadth": {
            "advances": adv,
            "declines": dec,
            "unchanged": len(DEMO_STOCKS) - adv - dec,
            "sentiment_score": round(adv / max(1, len(DEMO_STOCKS)) * 100, 1),
        },
    }


@app.get("/api/v1/stocks/search")
def search_stocks(q: str = Query(default="", max_length=80), exchange: Optional[str] = None):
    ql = q.strip().lower()
    out = []
    for s in DEMO_STOCKS:
        if exchange and exchange.upper() != "ALL" and s["exchange"].upper() != exchange.upper():
            continue
        if not ql or ql in s["symbol"].lower() or ql in s["name"].lower() or ql in s["sector"].lower():
            out.append({
                "symbol": s["symbol"],
                "name": s["name"],
                "exchange": s["exchange"],
                "sector": s["sector"],
                "price": s["price"],
                "change_percent": s["change_pct"],
            })
    return out


@app.get("/api/v1/stocks/{symbol}/quote")
def stock_quote(symbol: str):
    items = provider.get_quotes([symbol])
    if not items:
        raise HTTPException(status_code=404, detail=f"Symbol '{symbol}' not found")
    s = items[0]
    return {
        "symbol": s["symbol"],
        "name": s["name"],
        "exchange": s["exchange"],
        "price": s["price"],
        "change_percent": s["change_pct"],
        "data_mode": settings.data_mode,
        "timestamp_utc": datetime.now(timezone.utc).isoformat(),
    }


@app.post("/api/v1/screener/execute")
def execute_screener(body: ScreenerRequest):
    try:
        validate_expression(body.expression)
        matches = run_screener(body.expression, DEMO_STOCKS)
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc

    key = body.sort_by.lower()
    matches = sorted(matches, key=lambda r: r.get(key) or 0, reverse=body.descending)[: body.limit]
    return {
        "total_matches": len(matches),
        "expression": body.expression,
        "symbols": [m["symbol"] for m in matches],
        "results": matches,
        "data_mode": settings.data_mode,
    }


@app.post("/api/v1/research/lens-ai")
def lens_ai_query(body: AiQueryRequest):
    lower = body.prompt.lower()
    clauses: List[str] = []
    if "profit" in lower or "roce" in lower or "quality" in lower:
        clauses.append("ROCE > 18")
    if "debt" in lower or "safe" in lower:
        clauses.append("DebtToEquity < 0.5")
    if "growth" in lower:
        clauses.append("RevenueGrowth3Y > 12")
    if "dividend" in lower:
        clauses.append("DividendYield > 1.5")
    expr = " AND ".join(clauses) if clauses else "ROCE > 18 AND DebtToEquity < 0.5"
    matches = run_screener(expr, DEMO_STOCKS)
    return {
        "prompt": body.prompt,
        "suggested_expression": expr,
        "match_count": len(matches),
        "matched_symbols": [m["symbol"] for m in matches],
        "disclaimer": "Educational research only — not investment advice.",
        "data_mode": settings.data_mode,
        "timestamp_utc": datetime.now(timezone.utc).isoformat(),
    }


@app.websocket("/ws/quotes")
async def websocket_quotes(ws: WebSocket):
    await ws.accept()
    try:
        while True:
            payload = {
                "data_mode": "DEMO",
                "timestamp_utc": datetime.now(timezone.utc).isoformat(),
                "quotes": [
                    {"symbol": s["symbol"], "price": s["price"], "change_percent": s["change_pct"]}
                    for s in DEMO_STOCKS[:5]
                ],
            }
            await ws.send_text(json.dumps(payload))
            await asyncio.sleep(5)
    except WebSocketDisconnect:
        return
