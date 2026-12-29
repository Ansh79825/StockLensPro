from sqlalchemy import (
    Boolean, Column, DateTime, ForeignKey, Index, Integer, Numeric, String, Text, UniqueConstraint
)
from sqlalchemy.orm import declarative_base, relationship
from datetime import datetime, timezone

Base = declarative_base()


def utcnow():
    return datetime.now(timezone.utc)


class Exchange(Base):
    __tablename__ = "exchanges"
    id = Column(Integer, primary_key=True)
    code = Column(String(16), unique=True, nullable=False)
    name = Column(String(120), nullable=False)
    timezone = Column(String(64), default="Asia/Kolkata", nullable=False)


class Sector(Base):
    __tablename__ = "sectors"
    id = Column(Integer, primary_key=True)
    name = Column(String(80), unique=True, nullable=False)


class Industry(Base):
    __tablename__ = "industries"
    id = Column(Integer, primary_key=True)
    name = Column(String(120), unique=True, nullable=False)
    sector_id = Column(Integer, ForeignKey("sectors.id"), nullable=False)


class Company(Base):
    __tablename__ = "companies"
    id = Column(Integer, primary_key=True)
    name = Column(String(200), nullable=False)
    isin = Column(String(20), unique=True, nullable=False)
    sector_id = Column(Integer, ForeignKey("sectors.id"))
    industry_id = Column(Integer, ForeignKey("industries.id"))
    website = Column(String(255))
    description = Column(Text)


class Instrument(Base):
    __tablename__ = "instruments"
    id = Column(Integer, primary_key=True)
    symbol = Column(String(32), nullable=False, index=True)
    exchange_id = Column(Integer, ForeignKey("exchanges.id"), nullable=False)
    company_id = Column(Integer, ForeignKey("companies.id"), nullable=False)
    data_mode = Column(String(16), default="DEMO", nullable=False)
    __table_args__ = (UniqueConstraint("symbol", "exchange_id", name="uq_symbol_exchange"),)


class MarketQuote(Base):
    __tablename__ = "market_quotes"
    id = Column(Integer, primary_key=True)
    instrument_id = Column(Integer, ForeignKey("instruments.id"), nullable=False, unique=True)
    price = Column(Numeric(18, 4), nullable=False)
    previous_close = Column(Numeric(18, 4), nullable=False)
    open_price = Column(Numeric(18, 4), nullable=False)
    high_price = Column(Numeric(18, 4), nullable=False)
    low_price = Column(Numeric(18, 4), nullable=False)
    volume = Column(Integer, nullable=False, default=0)
    change_percent = Column(Numeric(10, 4), nullable=False, default=0)
    updated_at_utc = Column(DateTime(timezone=True), default=utcnow, nullable=False)


class HistoricalOHLCV(Base):
    __tablename__ = "historical_ohlcv"
    id = Column(Integer, primary_key=True)
    instrument_id = Column(Integer, ForeignKey("instruments.id"), nullable=False)
    interval = Column(String(8), nullable=False, default="1d")
    bar_time_utc = Column(DateTime(timezone=True), nullable=False)
    open = Column(Numeric(18, 4), nullable=False)
    high = Column(Numeric(18, 4), nullable=False)
    low = Column(Numeric(18, 4), nullable=False)
    close = Column(Numeric(18, 4), nullable=False)
    volume = Column(Integer, nullable=False)
    __table_args__ = (
        UniqueConstraint("instrument_id", "interval", "bar_time_utc", name="uq_ohlcv_bar"),
        Index("ix_ohlcv_lookup", "instrument_id", "interval", "bar_time_utc"),
    )


class FundamentalMetric(Base):
    __tablename__ = "fundamental_metrics"
    id = Column(Integer, primary_key=True)
    instrument_id = Column(Integer, ForeignKey("instruments.id"), nullable=False, unique=True)
    market_cap_cr = Column(Numeric(18, 2), nullable=False)
    pe = Column(Numeric(12, 4))
    pb = Column(Numeric(12, 4))
    roe = Column(Numeric(10, 4))
    roce = Column(Numeric(10, 4))
    debt_to_equity = Column(Numeric(10, 4))
    revenue_growth_3y = Column(Numeric(10, 4))
    profit_growth_3y = Column(Numeric(10, 4))
    dividend_yield = Column(Numeric(10, 4))
    operating_margin = Column(Numeric(10, 4))
    updated_at_utc = Column(DateTime(timezone=True), default=utcnow, nullable=False)


class User(Base):
    __tablename__ = "users"
    id = Column(Integer, primary_key=True)
    email = Column(String(255), unique=True, nullable=False, index=True)
    password_hash = Column(String(255), nullable=False)
    is_active = Column(Boolean, default=True, nullable=False)
    created_at_utc = Column(DateTime(timezone=True), default=utcnow, nullable=False)


class SavedScreener(Base):
    __tablename__ = "saved_screeners"
    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, ForeignKey("users.id"), nullable=False, index=True)
    name = Column(String(120), nullable=False)
    expression = Column(Text, nullable=False)
    description = Column(Text, default="")
    created_at_utc = Column(DateTime(timezone=True), default=utcnow, nullable=False)


class Portfolio(Base):
    __tablename__ = "portfolios"
    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, ForeignKey("users.id"), nullable=False, index=True)
    name = Column(String(120), nullable=False)
    created_at_utc = Column(DateTime(timezone=True), default=utcnow, nullable=False)


class PortfolioTransaction(Base):
    __tablename__ = "portfolio_transactions"
    id = Column(Integer, primary_key=True)
    portfolio_id = Column(Integer, ForeignKey("portfolios.id"), nullable=False, index=True)
    symbol = Column(String(32), nullable=False)
    tx_type = Column(String(16), nullable=False)  # BUY | SELL | DIVIDEND
    quantity = Column(Numeric(18, 6), nullable=False)
    price = Column(Numeric(18, 4), nullable=False)
    fees = Column(Numeric(18, 4), default=0, nullable=False)
    tx_date_utc = Column(DateTime(timezone=True), default=utcnow, nullable=False)
    note = Column(Text, default="")


class AlertRule(Base):
    __tablename__ = "alerts"
    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, ForeignKey("users.id"), nullable=False, index=True)
    symbol = Column(String(32), nullable=False)
    condition_type = Column(String(32), nullable=False)
    threshold = Column(Numeric(18, 4), nullable=False)
    cooldown_minutes = Column(Integer, default=60, nullable=False)
    enabled = Column(Boolean, default=True, nullable=False)
    last_triggered_utc = Column(DateTime(timezone=True))
    created_at_utc = Column(DateTime(timezone=True), default=utcnow, nullable=False)


class BacktestJob(Base):
    __tablename__ = "backtest_jobs"
    id = Column(String(64), primary_key=True)
    user_id = Column(Integer, ForeignKey("users.id"))
    strategy_name = Column(String(120), nullable=False)
    status = Column(String(24), default="COMPLETED", nullable=False)
    config_json = Column(Text, nullable=False)
    result_json = Column(Text)
    created_at_utc = Column(DateTime(timezone=True), default=utcnow, nullable=False)
