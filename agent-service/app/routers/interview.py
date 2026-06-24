"""面试路由 —— 暴露 LangGraph 面试 Agent 的 API"""

import logging
from fastapi import APIRouter, HTTPException

from app.models.schemas import (
    InterviewQuestionRequest,
    InterviewQuestionResponse,
    InterviewEvaluateRequest,
    InterviewResultResponse,
    InterviewFollowupRequest,
    FollowUpResponse,
)
from app.agents.interview_agent import get_interview_app

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/agent/interview", tags=["AI 面试"])


@router.post("/question", response_model=InterviewQuestionResponse)
async def generate_question(req: InterviewQuestionRequest):
    """生成结构化面试题"""
    try:
        graph = get_interview_app()
        initial_state = {
            "position_category": req.position_category,
            "step": "init",
        }
        result = await graph.ainvoke(initial_state)

        return InterviewQuestionResponse(
            position_name=req.position_category,
            question=result.get("question", ""),
            tips=result.get("tips", []),
        )
    except Exception as e:
        logger.error(f"生成面试题失败: {e}")
        raise HTTPException(status_code=500, detail=f"AI 服务异常: {str(e)}")


@router.post("/evaluate", response_model=InterviewResultResponse)
async def evaluate_answer(req: InterviewEvaluateRequest):
    """对用户回答进行多维度评分"""
    try:
        graph = get_interview_app()
        # 从 "question" 状态开始，注入用户回答后运行 evaluate 节点
        state = {
            "position_category": req.position_category,
            "question": req.question,
            "answer": req.answer,
            "step": "question",
        }
        result = await graph.ainvoke(state)

        return InterviewResultResponse(
            position_name=req.position_category,
            question=req.question,
            score=result.get("score", 0),
            dimensions=result.get("dimensions", {}),
            follow_up=result.get("follow_up", ""),
            report=result.get("report", ""),
        )
    except Exception as e:
        logger.error(f"面试评分失败: {e}")
        raise HTTPException(status_code=500, detail=f"AI 服务异常: {str(e)}")


@router.post("/followup", response_model=FollowUpResponse)
async def generate_followup(req: InterviewFollowupRequest):
    """基于上一轮回答生成针对性追问"""
    try:
        graph = get_interview_app()
        state = {
            "position_category": req.position_category,
            "question": req.question,
            "answer": req.answer,
            "score": req.previous_score,
            "step": "evaluated",
        }
        result = await graph.ainvoke(state)

        return FollowUpResponse(
            follow_up=result.get("follow_up", "如果群众对处理结果仍不满意，你会如何进一步沟通并形成闭环？"),
        )
    except Exception as e:
        logger.error(f"生成追问失败: {e}")
        raise HTTPException(status_code=500, detail=f"AI 服务异常: {str(e)}")
