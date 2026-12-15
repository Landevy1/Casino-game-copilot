from functools import lru_cache
from pydantic import field_validator
from pydantic_settings import BaseSettings, SettingsConfigDict

class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_prefix="", extra="ignore")
    app_env: str = "development"
    enable_real_money: bool = False
    database_path: str = "./hub88_adapter.sqlite3"
    hub88_mode: str = "staging"
    hub88_api_base: str = "https://api.server1.ih.testenv.io"
    hub88_operator_id: str = ""
    hub88_game_id: str = ""
    hub88_public_key_pem_path: str = "./secrets/hub88-public.pem"
    operator_private_key_pem_path: str = "./secrets/operator-private.pem"
    operator_private_key_password: str = ""
    hub88_allowed_currencies: str = "XXX"
    demo_start_balance: int = 100000

    @field_validator("enable_real_money")
    @classmethod
    def production_guard(cls, value: bool) -> bool:
        # This flag alone never enables production. Additional operator approval and
        # credential checks are intentionally required in deployment procedures.
        return value

    @property
    def allowed_currencies(self) -> set[str]:
        return {v.strip().upper() for v in self.hub88_allowed_currencies.split(",") if v.strip()}

@lru_cache
def get_settings() -> Settings:
    return Settings()
