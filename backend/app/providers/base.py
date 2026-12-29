"""Abstract market data provider interfaces for StockLens Pro."""
from abc import ABC, abstractmethod
from typing import Dict, List, Any


class QuoteProvider(ABC):
    @abstractmethod
    def get_quotes(self, symbols: List[str]) -> List[Dict[str, Any]]: ...


class HistoricalDataProvider(ABC):
    @abstractmethod
    def get_ohlcv(self, symbol: str, interval: str = "1d", limit: int = 250) -> List[Dict[str, Any]]: ...


class FundamentalDataProvider(ABC):
    @abstractmethod
    def get_fundamentals(self, symbol: str) -> Dict[str, Any]: ...


class CorporateActionProvider(ABC):
    @abstractmethod
    def get_actions(self, symbol: str | None = None) -> List[Dict[str, Any]]: ...


class NewsProvider(ABC):
    @abstractmethod
    def get_news(self, category: str | None = None) -> List[Dict[str, Any]]: ...


class MarketCalendarProvider(ABC):
    @abstractmethod
    def get_session_status(self) -> Dict[str, Any]: ...


class StreamingDataProvider(ABC):
    @abstractmethod
    async def subscribe(self, symbols: List[str]): ...


DEMO_STOCKS: List[Dict[str, Any]] = [
    {"symbol": "RELIANCE", "name": "Reliance Industries", "exchange": "NSE", "sector": "Energy", "price": 1285.0, "change_pct": 0.84, "marketcap": 1738500, "pe": 24.6, "pb": 2.4, "roe": 9.8, "roce": 11.4, "debttoequity": 0.42, "revenuegrowth3y": 15.2, "profitgrowth3y": 12.4, "dividendyield": 0.40, "operatingmargin": 18.2, "rsi14": 56.2, "sma20": 1272.0, "sma50": 1258.0, "sma200": 1220.0, "relativevolume": 1.18, "return1m": 3.2, "return3m": 7.4},
    {"symbol": "TCS", "name": "Tata Consultancy Services", "exchange": "NSE", "sector": "IT Services", "price": 4120.0, "change_pct": 1.12, "marketcap": 1490500, "pe": 31.2, "pb": 15.0, "roe": 48.2, "roce": 56.5, "debttoequity": 0.06, "revenuegrowth3y": 11.8, "profitgrowth3y": 10.9, "dividendyield": 1.48, "operatingmargin": 24.9, "rsi14": 59.4, "sma20": 4050.0, "sma50": 3990.0, "sma200": 3890.0, "relativevolume": 1.25, "return1m": 4.5, "return3m": 9.1},
    {"symbol": "HDFCBANK", "name": "HDFC Bank Ltd", "exchange": "NSE", "sector": "Banking", "price": 1715.0, "change_pct": 0.52, "marketcap": 1304500, "pe": 18.4, "pb": 2.9, "roe": 15.8, "roce": 14.2, "debttoequity": 0.0, "revenuegrowth3y": 19.2, "profitgrowth3y": 16.5, "dividendyield": 1.15, "operatingmargin": 29.5, "rsi14": 54.0, "sma20": 1698.0, "sma50": 1665.0, "sma200": 1612.0, "relativevolume": 1.05, "return1m": 2.8, "return3m": 6.4},
    {"symbol": "INFY", "name": "Infosys Ltd", "exchange": "NSE", "sector": "IT Services", "price": 1785.0, "change_pct": 1.45, "marketcap": 741200, "pe": 27.4, "pb": 8.7, "roe": 31.8, "roce": 38.4, "debttoequity": 0.09, "revenuegrowth3y": 12.6, "profitgrowth3y": 11.4, "dividendyield": 2.35, "operatingmargin": 21.8, "rsi14": 61.1, "sma20": 1750.0, "sma50": 1710.0, "sma200": 1640.0, "relativevolume": 1.32, "return1m": 5.1, "return3m": 11.2},
    {"symbol": "ICICIBANK", "name": "ICICI Bank Ltd", "exchange": "NSE", "sector": "Banking", "price": 1295.0, "change_pct": 0.78, "marketcap": 912800, "pe": 19.2, "pb": 3.4, "roe": 17.9, "roce": 15.6, "debttoequity": 0.0, "revenuegrowth3y": 21.5, "profitgrowth3y": 28.4, "dividendyield": 0.78, "operatingmargin": 32.1, "rsi14": 58.3, "sma20": 1278.0, "sma50": 1255.0, "sma200": 1190.0, "relativevolume": 1.12, "return1m": 3.9, "return3m": 8.6},
    {"symbol": "SUNPHARMA", "name": "Sun Pharma Inds", "exchange": "NSE", "sector": "Pharma", "price": 1845.0, "change_pct": 0.94, "marketcap": 442600, "pe": 41.2, "pb": 6.9, "roe": 16.8, "roce": 19.6, "debttoequity": 0.05, "revenuegrowth3y": 13.8, "profitgrowth3y": 22.4, "dividendyield": 0.74, "operatingmargin": 27.2, "rsi14": 62.0, "sma20": 1810.0, "sma50": 1775.0, "sma200": 1695.0, "relativevolume": 1.09, "return1m": 4.2, "return3m": 10.5},
    {"symbol": "ITC", "name": "ITC Ltd", "exchange": "NSE", "sector": "FMCG", "price": 478.0, "change_pct": -0.35, "marketcap": 598400, "pe": 28.4, "pb": 8.0, "roe": 28.2, "roce": 37.6, "debttoequity": 0.01, "revenuegrowth3y": 10.4, "profitgrowth3y": 12.8, "dividendyield": 2.88, "operatingmargin": 36.8, "rsi14": 48.2, "sma20": 480.0, "sma50": 475.0, "sma200": 462.0, "relativevolume": 0.94, "return1m": -0.8, "return3m": 2.1},
    {"symbol": "HAL", "name": "Hindustan Aeronautics", "exchange": "NSE", "sector": "Infra", "price": 4240.0, "change_pct": 2.15, "marketcap": 283500, "pe": 34.6, "pb": 9.1, "roe": 26.2, "roce": 34.8, "debttoequity": 0.0, "revenuegrowth3y": 12.4, "profitgrowth3y": 24.8, "dividendyield": 0.82, "operatingmargin": 31.2, "rsi14": 65.4, "sma20": 4120.0, "sma50": 3980.0, "sma200": 3720.0, "relativevolume": 1.64, "return1m": 8.2, "return3m": 15.6},
    {"symbol": "COALINDIA", "name": "Coal India Ltd", "exchange": "NSE", "sector": "Energy", "price": 448.0, "change_pct": 0.65, "marketcap": 276100, "pe": 7.8, "pb": 3.5, "roe": 44.5, "roce": 58.2, "debttoequity": 0.09, "revenuegrowth3y": 14.2, "profitgrowth3y": 28.6, "dividendyield": 5.75, "operatingmargin": 34.2, "rsi14": 52.8, "sma20": 445.0, "sma50": 438.0, "sma200": 425.0, "relativevolume": 1.15, "return1m": 1.8, "return3m": 4.9},
    {"symbol": "LT", "name": "Larsen & Toubro", "exchange": "NSE", "sector": "Infra", "price": 3640.0, "change_pct": -0.42, "marketcap": 500400, "pe": 36.4, "pb": 5.7, "roe": 15.6, "roce": 14.2, "debttoequity": 1.24, "revenuegrowth3y": 17.8, "profitgrowth3y": 19.4, "dividendyield": 0.78, "operatingmargin": 12.4, "rsi14": 49.5, "sma20": 3660.0, "sma50": 3610.0, "sma200": 3480.0, "relativevolume": 0.89, "return1m": -1.1, "return3m": 3.4},
]


class DemoMarketProvider(QuoteProvider):
    def get_quotes(self, symbols: List[str]) -> List[Dict[str, Any]]:
        if not symbols:
            return DEMO_STOCKS
        wanted = {s.upper() for s in symbols}
        return [s for s in DEMO_STOCKS if s["symbol"] in wanted]
