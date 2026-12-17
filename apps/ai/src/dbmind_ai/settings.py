from functools import lru_cache

from pydantic import SecretStr
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Configuration for the AI service.

    This service never receives customer database credentials. It reads schema metadata and
    telemetry, and runs queries, only through the API's internal tool endpoints.
    """

    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    api_base_url: str = "http://localhost:8080"
    internal_api_token: SecretStr = SecretStr("change-me")
    anthropic_api_key: SecretStr | None = None


@lru_cache
def get_settings() -> Settings:
    return Settings()
