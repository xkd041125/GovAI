"""Pydantic 数据模型 —— 与 Java 端 DTO 对齐"""

from typing import Optional, List, Dict, Literal
from pydantic import BaseModel, Field, field_validator

# 岗位类别白名单
VALID_POSITION_CATEGORIES = {"综合管理", "行政执法", "公安技术", "基层治理", "财政税务", "统计分析"}


# ==================== 通用聊天 ====================

class ChatMessage(BaseModel):
    role: Literal["user", "assistant", "system"] = Field(description="角色")
    content: str = Field(description="消息内容")


class ChatRequest(BaseModel):
    question: str = Field(min_length=1, max_length=2000, description="用户问题")
    history: Optional[List[ChatMessage]] = Field(default=None, max_length=20, description="历史消息")


class ChatResponse(BaseModel):
    answer: str = Field(description="AI 回答")


# ==================== RAG 政策问答 ====================

class SourceInfo(BaseModel):
    title: str
    source: str
    publish_time: str = ""
    excerpt: str = ""


class RAGResponse(BaseModel):
    answer: str
    sources: List[SourceInfo] = []


# ==================== 面试 ====================

class InterviewQuestionRequest(BaseModel):
    position_category: str = Field(default="综合管理", min_length=1, max_length=50, description="岗位类别")

    @field_validator("position_category")
    @classmethod
    def validate_category(cls, v: str) -> str:
        if v not in VALID_POSITION_CATEGORIES:
            raise ValueError(f"无效的岗位类别: {v}，允许值: {VALID_POSITION_CATEGORIES}")
        return v


class InterviewQuestionResponse(BaseModel):
    position_name: str
    question: str
    tips: List[str] = []


class InterviewEvaluateRequest(BaseModel):
    question: str = Field(min_length=1, max_length=5000)
    answer: str = Field(min_length=1, max_length=10000)
    position_category: str = Field(default="综合管理", max_length=50)

    @field_validator("position_category")
    @classmethod
    def validate_category(cls, v: str) -> str:
        if v not in VALID_POSITION_CATEGORIES:
            raise ValueError(f"无效的岗位类别: {v}，允许值: {VALID_POSITION_CATEGORIES}")
        return v


class InterviewResultResponse(BaseModel):
    position_name: str
    question: str
    score: int = Field(ge=0, le=100)
    dimensions: Dict[str, int] = {}
    follow_up: str = ""
    report: str = ""


class InterviewFollowupRequest(BaseModel):
    question: str = Field(min_length=1, max_length=5000)
    answer: str = Field(min_length=1, max_length=10000)
    previous_score: int = Field(default=0, ge=0, le=100)
    position_category: str = Field(default="综合管理", max_length=50)

    @field_validator("position_category")
    @classmethod
    def validate_category(cls, v: str) -> str:
        if v not in VALID_POSITION_CATEGORIES:
            raise ValueError(f"无效的岗位类别: {v}，允许值: {VALID_POSITION_CATEGORIES}")
        return v


class FollowUpResponse(BaseModel):
    follow_up: str
