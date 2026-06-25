"""应用配置 —— 从环境变量加载"""

import os
from pydantic_settings import BaseSettings
from pydantic import Field, field_validator
from functools import lru_cache


class Settings(BaseSettings):
    """全局配置，从环境变量读取"""

    # DeepSeek
    deepseek_api_key: str = Field(default="", validation_alias="DEEPSEEK_API_KEY")
    deepseek_base_url: str = "https://api.deepseek.com/v1"
    deepseek_model: str = "deepseek-chat"

    # 服务
    agent_service_port: int = 8000

    # Java 后端
    java_backend_url: str = "http://localhost:8080"

    # LLM 参数
    temperature: float = 0.3
    max_tokens: int = 2048
    request_timeout: int = 60

    # Embedding 模型
    embedding_model: str = "paraphrase-multilingual-MiniLM-L12-v2"

    @field_validator("deepseek_api_key")
    @classmethod
    def validate_api_key(cls, v: str) -> str:
        if not v or v == "sk-your-api-key-here":
            import warnings
            warnings.warn(
                "⚠️  DEEPSEEK_API_KEY 未配置，Agent 服务的 LLM 调用将不可用。"
                "请在 agent-service/.env 文件中设置有效的 API Key。"
            )
        return v

    # 内部服务通信密钥
    internal_api_key: str = "govai-internal-key"

    class Config:
        env_file = ".env"
        env_file_encoding = "utf-8"
        extra = "ignore"


@lru_cache()
def get_settings() -> Settings:
    return Settings()
