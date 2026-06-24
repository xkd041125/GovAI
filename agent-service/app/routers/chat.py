"""通用聊天路由"""

import logging
from fastapi import APIRouter, HTTPException

from app.models.schemas import ChatRequest, ChatResponse
from app.agents.chat_agent import get_chat_agent

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/agent/chat", tags=["通用 AI 聊天"])


@router.post("", response_model=ChatResponse)
async def chat(req: ChatRequest):
    """通用 AI 对话（支持多轮历史）"""
    try:
        agent = get_chat_agent()
        history = None
        if req.history:
            history = [{"role": h.role, "content": h.content} for h in req.history]
        answer = await agent.chat(req.question, history)
        return ChatResponse(answer=answer)
    except Exception as e:
        logger.error(f"AI聊天失败: {e}")
        raise HTTPException(status_code=500, detail=f"AI 服务异常: {str(e)}")
