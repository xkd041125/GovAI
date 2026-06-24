"""RAG 政策问答路由"""

import logging
import os
from fastapi import APIRouter, HTTPException, Header

from app.models.schemas import ChatRequest, RAGResponse
from app.agents.rag_agent import get_rag_agent
from app.tools.policy_search import rebuild_index

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/agent/rag", tags=["RAG 政策问答"])

# 内部服务 API Key（用于保护敏感端点）
_INTERNAL_API_KEY = os.environ.get("INTERNAL_API_KEY", "")


def _verify_internal_key(x_internal_key: str = Header(None, alias="X-Internal-Key")) -> None:
    """验证内部服务 API Key"""
    if _INTERNAL_API_KEY and x_internal_key != _INTERNAL_API_KEY:
        raise HTTPException(status_code=403, detail="无权限访问此端点")


@router.post("/ask", response_model=RAGResponse)
async def ask_rag(req: ChatRequest):
    """基于知识库的语义向量检索增强问答

    流程：
    1. sentence-transformers 将问题转为向量
    2. FAISS 语义相似度检索 Top-K 文档
    3. LLM 相关性评估，不相关时自动改写查询重试
    4. 基于检索到的文档生成回答，强制引用来源
    """
    try:
        agent = get_rag_agent()
        result = await agent.ask_async(req.question)
        return RAGResponse(
            answer=result["answer"],
            sources=result["sources"],
        )
    except ValueError as e:
        logger.error(f"RAG参数错误: {e}")
        raise HTTPException(status_code=400, detail=str(e))
    except Exception as e:
        logger.error(f"RAG问答失败: {e}")
        raise HTTPException(status_code=500, detail=f"AI 服务异常: {str(e)}")


@router.post("/rebuild-index")
async def rebuild_faiss_index(
    x_internal_key: str = Header(None, alias="X-Internal-Key"),
):
    """重建 FAISS 向量索引（更新政策文档后调用，需要内部 API Key）"""
    _verify_internal_key(x_internal_key)
    try:
        rebuild_index()
        return {"status": "ok", "message": "FAISS 索引已重建"}
    except Exception as e:
        logger.error(f"重建索引失败: {e}")
        raise HTTPException(status_code=500, detail=f"重建索引失败: {str(e)}")
