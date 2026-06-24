"""
GovAI Agent 微服务 —— FastAPI 入口

提供基于 LangChain + LangGraph 的 AI Agent 能力：
- /agent/chat      — 通用对话 (ReAct Agent + 工具调用)
- /agent/rag/ask   — RAG 政策问答 (检索增强生成)
- /agent/interview — 面试模拟 (LangGraph 状态图编排)
"""

import logging
from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.config import get_settings
from app.routers import chat, rag, interview

# 日志
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s: %(message)s",
)
logger = logging.getLogger(__name__)


@asynccontextmanager
async def lifespan(app: FastAPI):
    """应用生命周期"""
    logger.info("🚀 GovAI Agent Service 启动中...")
    settings = get_settings()
    logger.info(f"   DeepSeek 模型: {settings.deepseek_model}")
    logger.info(f"   API 地址: {settings.deepseek_base_url}")
    logger.info(f"   Java 后端: {settings.java_backend_url}")
    yield
    logger.info("👋 GovAI Agent Service 关闭")


app = FastAPI(
    title="GovAI Agent Service",
    description="浙江省公务员智能备考系统 - AI Agent 微服务 (LangChain + LangGraph)",
    version="2.0.0",
    lifespan=lifespan,
)

# CORS —— 允许前端和 Java 后端跨域访问
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# 注册路由
app.include_router(chat.router)
app.include_router(rag.router)
app.include_router(interview.router)


@app.get("/health")
async def health_check():
    """健康检查端点"""
    settings = get_settings()
    return {
        "status": "ok",
        "service": "GovAI Agent Service",
        "version": "2.0.0",
        "model": settings.deepseek_model,
    }


if __name__ == "__main__":
    import uvicorn
    settings = get_settings()
    uvicorn.run(
        "app.main:app",
        host="0.0.0.0",
        port=settings.agent_service_port,
        reload=True,
    )
