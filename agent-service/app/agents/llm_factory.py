"""LLM 工厂 —— 统一创建 LangChain ChatModel 实例"""

from langchain_openai import ChatOpenAI
from app.config import get_settings


def create_chat_model(json_mode: bool = False) -> ChatOpenAI:
    """创建 DeepSeek (兼容 OpenAI 协议) 的 ChatModel

    Args:
        json_mode: 是否启用 JSON 结构化输出模式
    """
    settings = get_settings()

    kwargs = dict(
        model=settings.deepseek_model,
        api_key=settings.deepseek_api_key,
        base_url=settings.deepseek_base_url,
        temperature=settings.temperature,
        max_tokens=settings.max_tokens,
        timeout=settings.request_timeout,
    )

    if json_mode:
        kwargs["model_kwargs"] = {"response_format": {"type": "json_object"}}

    return ChatOpenAI(**kwargs)
