import pytest
from fastapi.testclient import TestClient
from app.main import app
from app.services.screener_parser import validate_expression, run_screener
from app.providers.base import DEMO_STOCKS

client = TestClient(app)


def test_health_endpoint():
    r = client.get("/api/v1/health")
    assert r.status_code == 200
    assert r.json()["status"] == "ok"
    assert r.json()["data_mode"] == "DEMO"


def test_market_overview():
    r = client.get("/api/v1/markets/overview")
    assert r.status_code == 200
    body = r.json()
    assert len(body["indices"]) >= 3
    assert "breadth" in body


def test_screener_ast_valid_and_safe():
    res = run_screener("MarketCap > 100000 Cr AND ROCE > 20 AND DebtToEquity < 0.5", DEMO_STOCKS)
    syms = {x["symbol"] for x in res}
    assert "TCS" in syms
    assert "INFY" in syms

    with pytest.raises(ValueError):
        validate_expression("__import__('os').system('ls')")

    with pytest.raises(ValueError):
        validate_expression("UnknownField > 10")


def test_screener_api_rejects_bad_expr():
    r = client.post("/api/v1/screener/execute", json={"expression": "FakeMetric > 10"})
    assert r.status_code == 400


def test_lens_ai_endpoint():
    r = client.post("/api/v1/research/lens-ai", json={"prompt": "Find quality companies with low debt and growth"})
    assert r.status_code == 200
    assert "ROCE > 18" in r.json()["suggested_expression"]
