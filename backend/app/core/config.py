from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    app_name: str = "StockLens Pro API"
    app_version: str = "1.0.0"
    data_mode: str = "DEMO"
    database_url: str = "sqlite:///./stocklens_dev.db"
    redis_url: str = "redis://localhost:6379/0"
    jwt_secret_key: str = "DEV_ONLY_OVERRIDE_IN_PRODUCTION"
    jwt_algorithm: str = "HS256"
    access_token_expire_minutes: int = 60
    cors_origins: str = "http://localhost:3000,http://10.0.2.2:8000"
    market_data_provider: str = "demo"
    market_data_api_key: str = ""
    ai_provider_api_key: str = ""

    class Config:
        env_file = ".env"


settings = Settings()
