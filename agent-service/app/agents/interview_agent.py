"""
LangGraph 面试 Agent —— 状态图驱动的公务员面试模拟

状态图流程：
  START
    │
    ▼
  generate_question ───→ 返回题目给用户
    │
    ▼
  evaluate ───────────→ 6维度评分 + 综合报告
    │
    ▼
  decide_followup ──┬── followup ──→ generate_followup ──→ 返回追问
                    │
                    └── end ────────→ 面试结束

每次节点执行后，状态被序列化保存，支持前端分步调用恢复。
"""

from typing import TypedDict, Literal, Annotated, Optional
from langgraph.graph import StateGraph, END
from langgraph.graph.message import add_messages
from langchain_core.messages import HumanMessage, SystemMessage, BaseMessage
import json
import logging
import operator

from app.agents.llm_factory import create_chat_model

logger = logging.getLogger(__name__)

# 追问阈值和默认值
FOLLOWUP_THRESHOLD = 80
DEFAULT_FOLLOWUP = "如果群众对处理结果仍不满意，你会如何进一步沟通并形成闭环？"


# ==================== 状态定义 ====================

class InterviewState(TypedDict):
    """面试 Agent 的共享状态 —— 在每个节点间传递"""
    # 输入
    position_category: str

    # 生成阶段
    question: str
    tips: list[str]

    # 回答阶段 (由用户填入)
    answer: str

    # 评分阶段
    score: int
    dimensions: dict[str, int]  # {"审题准确性": 85, ...}
    report: str
    follow_up: str

    # 追问阶段
    followup_answer: str
    followup_score: int
    followup_dimensions: dict[str, int]
    followup_report: str

    # 流程控制
    step: str  # "question" | "evaluated" | "followup" | "done"

    # 消息历史 (LangGraph 自动管理 add_messages reducer)
    messages: Annotated[list, add_messages]


# ==================== 预设题库（离线兜底） ====================

PRESET_QUESTIONS = {
    "综合管理": [
        {
            "question": "某地推行“最多跑一次”改革过程中，部分窗口部门反映业务量激增导致服务质量下降。对此你怎么看？",
            "tips": ["从改革初衷与执行落差的矛盾切入", "分析原因：业务流程、人员配置、技术支撑", "提出优化建议：流程再造、数字赋能、人员培训"],
        },
        {
            "question": "你所在单位要组织一次关于优化营商环境的专题调研，领导让你负责，你将如何开展？",
            "tips": ["明确调研目的和对象（企业、部门、专家）", "采用问卷+座谈+实地走访相结合的方式", "形成问题清单和建议报告，推动成果转化"],
        },
        {
            "question": "单位里两位同事因工作分工产生矛盾，影响了团队协作。作为部门负责人，你会如何处理？",
            "tips": ["分别沟通了解双方诉求和矛盾焦点", "从工作需要出发重新梳理分工", "建立定期沟通机制预防再次发生"],
        },
    ],
    "行政执法": [
        {
            "question": "在开展市容环境整治过程中，遇到流动摊贩拒不配合甚至情绪激动的情况，作为一名执法队员，你会如何处理？",
            "tips": ["保持冷静、表明身份、安抚情绪", "宣讲法律法规，说明执法依据", "坚持柔性执法与依法处置相结合"],
        },
        {
            "question": "你所在的执法部门准备推行“非现场执法”模式，领导让你先进行可行性调研，你会重点考虑哪些方面？",
            "tips": ["技术可行性：监控覆盖、数据采集、AI识别", "法律依据：执法程序合规性、证据效力", "群众接受度：宣传引导、申诉渠道"],
        },
    ],
    "公安技术": [
        {
            "question": "在推进“智慧警务”建设过程中，你认为应如何平衡技术应用与公民隐私保护之间的关系？",
            "tips": ["明确数据采集和使用的法律边界", "建立数据安全分级分类管理制度", "完善内部监督和群众监督机制"],
        },
        {
            "question": "某辖区近期电信网络诈骗案件高发，领导安排你负责制定一套精准宣传防范方案，你会如何设计？",
            "tips": ["数据分析：梳理高发类型、受害群体特征", "分类施策：针对不同群体采用差异化宣传方式", "技术反制：推广应用反诈APP，建立预警机制"],
        },
    ],
    "财政税务": [
        {
            "question": "某地政府部门预算执行率偏低，你认为可能的原因有哪些？如何改进？",
            "tips": ["原因分析：预算编制不科学、项目推进滞后、审批流程复杂", "改进建议：强化预算绩效管理、简化审批流程、加强督导"],
        },
    ],
    "基层治理": [
        {
            "question": "请结合报考岗位，谈谈你对“全心全意为人民服务”这一宗旨的理解，以及你将如何在工作中践行？",
            "tips": ["从宗旨的内涵和时代要求谈起", "结合报考岗位的具体职责来阐述", "提出具体的践行措施和工作目标"],
        },
    ],
    "default": [
        {
            "question": "请结合报考岗位，谈谈你对“全心全意为人民服务”这一宗旨的理解，以及你将如何在工作中践行？",
            "tips": ["从宗旨的内涵和时代要求谈起", "结合报考岗位的具体职责来阐述", "提出具体的践行措施和工作目标"],
        },
    ],
}


# ==================== 节点函数 ====================

_SYSTEM_PROMPT_INTERVIEWER = "你是一名资深的浙江省公务员面试考官，请严格按照JSON格式输出。"


def _generate_question_prompt(category: str) -> str:
    return (
        f"请为浙江省公务员面试生成一道{category}类别的结构化面试题。"
        f"题目应符合该类别岗位特点，侧重考察综合分析能力、组织协调能力或应急处突能力。\n"
        f"请以JSON格式返回，包含以下字段：\n"
        f'{{"question": "面试题目", "tips": ["提示1", "提示2", "提示3"]}}\n'
        f"岗位类别：{category}"
    )


def _evaluate_prompt(question: str, answer: str, category: str) -> str:
    return (
        f"请对以下公务员面试回答进行评分。\n\n"
        f"题目：{question}\n\n"
        f"考生回答：{answer}\n\n"
        f"岗位类别：{category}\n\n"
        f"评分维度及权重：\n"
        f"1. 审题准确性（20%）：是否准确理解题目要求\n"
        f"2. 逻辑结构（20%）：回答层次是否清晰，逻辑是否严密\n"
        f"3. 内容充实度（20%）：论据是否充分，对策是否可行\n"
        f"4. 岗位匹配度（15%）：是否体现岗位所需的素养\n"
        f"5. 表达规范性（15%）：语言表达是否规范流畅\n"
        f"6. 应变创新（10%）：是否有创新性思维和灵活应变\n\n"
        f"请按以下JSON格式输出评分结果（每项满分100分）：\n"
        f'{{"dimensions": {{"审题准确性": 85, "逻辑结构": 80, "内容充实度": 75, '
        f'"岗位匹配度": 80, "表达规范性": 78, "应变创新": 70}}, '
        f'"totalScore": 78, "report": "综合评语...", "followUp": "追问问题..."}}'
    )


# ==================== Graph 构建 ====================

def build_interview_graph() -> StateGraph:
    """构建面试状态图"""

    workflow = StateGraph(InterviewState)

    # 添加节点
    workflow.add_node("generate_question", _node_generate_question)
    workflow.add_node("evaluate", _node_evaluate)
    workflow.add_node("generate_followup", _node_generate_followup)

    # 设置入口
    workflow.set_entry_point("generate_question")

    # 边：生成题目 → 评估（用户回答后触发）
    workflow.add_edge("generate_question", "evaluate")

    # 条件边：评估后决定是否追问
    workflow.add_conditional_edges(
        "evaluate",
        _should_followup,
        {
            "followup": "generate_followup",
            "end": END,
        },
    )

    # 追问后结束
    workflow.add_edge("generate_followup", END)

    return workflow.compile()


# ==================== 节点实现 ====================

def _node_generate_question(state: InterviewState) -> dict:
    """节点: 生成面试题目"""
    category = state.get("position_category", "综合管理")

    # 先尝试用 LLM 生成
    try:
        llm = create_chat_model(json_mode=True)
        prompt = _generate_question_prompt(category)
        response = llm.invoke([
            SystemMessage(content=_SYSTEM_PROMPT_INTERVIEWER),
            HumanMessage(content=prompt),
        ])
        data = json.loads(response.content)
        return {
            "question": data.get("question", ""),
            "tips": data.get("tips", []),
            "step": "question",
            "messages": [response],
        }
    except (json.JSONDecodeError, KeyError, ValueError) as e:
        logger.warning(f"LLM生成题目失败，使用预设题库: {e}")
        questions = PRESET_QUESTIONS.get(category, PRESET_QUESTIONS["default"])
        import random
        q = random.choice(questions)
        return {
            "question": q["question"],
            "tips": q["tips"],
            "step": "question",
        }


def _node_evaluate(state: InterviewState) -> dict:
    """节点: 评分评估"""
    question = state.get("question", "")
    answer = state.get("answer", "")
    category = state.get("position_category", "综合管理")

    # 先尝试 LLM 评分
    try:
        llm = create_chat_model(json_mode=True)
        prompt = _evaluate_prompt(question, answer, category)
        response = llm.invoke([
            SystemMessage(content=_SYSTEM_PROMPT_INTERVIEWER),
            HumanMessage(content=prompt),
        ])
        data = json.loads(response.content)

        dimensions = data.get("dimensions", {})
        total_score = data.get("totalScore", 0)
        report = data.get("report", "")
        follow_up = data.get("followUp", "")

        return {
            "score": total_score,
            "dimensions": dimensions,
            "report": report,
            "follow_up": follow_up,
            "step": "evaluated",
            "messages": [response],
        }
    except (json.JSONDecodeError, KeyError, ValueError) as e:
        logger.warning(f"LLM评分失败，使用规则评分降级: {e}")
        return _fallback_evaluate(answer, question, category)


def _fallback_evaluate(answer: str, question: str, category: str) -> dict:
    """规则评分降级（对齐 Java 端逻辑）"""
    length = len(answer) if answer else 0

    has_structure = any(w in answer for w in ["首先", "其次", "再次", "最后", "第一", "第二", "第三"])
    structure_bonus = 12 if has_structure else 4

    has_public_words = any(w in answer for w in ["群众", "服务", "依法", "效率", "公平", "责任", "沟通"])
    public_bonus = 12 if has_public_words else 5

    content_score = min(30, length // 8)
    total_score = min(96, 45 + structure_bonus + public_bonus + content_score)

    dimensions = {
        "审题准确性": min(95, total_score + 2),
        "逻辑结构": min(95, 58 + structure_bonus * 3),
        "内容充实度": min(95, 55 + content_score),
        "岗位匹配度": min(95, 60 + public_bonus * 2),
        "表达规范性": min(95, total_score - 3),
        "应变创新": min(85, total_score - 5),
    }

    report = (
        "回答结构较完整，能够体现公共服务意识。建议继续补充具体措施和结果反馈机制。"
        if total_score >= 80
        else "回答具备基本方向，但层次和细节不足。建议使用表态、分析、措施、总结的结构展开。"
    )

    return {
        "score": total_score,
        "dimensions": dimensions,
        "report": report,
        "follow_up": DEFAULT_FOLLOWUP,
        "step": "evaluated",
    }


def _node_generate_followup(state: InterviewState) -> dict:
    """节点: 生成追问"""
    question = state.get("question", "")
    answer = state.get("answer", "")
    score = state.get("score", 0)

    try:
        llm = create_chat_model()
        prompt = (
            f"基于以下面试题和回答，生成一道有针对性的追问问题。"
            f"要求追问应针对回答中较薄弱的方面，考察考生的深度思考和应变能力。\n"
            f"原题目：{question}\n考生回答：{answer}\n上一轮评分：{score}\n"
            f"请只输出追问问题本身，不要加其他内容。"
        )
        response = llm.invoke([
            SystemMessage(content=_SYSTEM_PROMPT_INTERVIEWER),
            HumanMessage(content=prompt),
        ])
        return {
            "follow_up": response.content.strip(),
            "step": "followup",
            "messages": [response],
        }
    except (json.JSONDecodeError, KeyError, ValueError) as e:
        logger.warning(f"LLM追问生成失败: {e}")
        return {
            "follow_up": DEFAULT_FOLLOWUP,
            "step": "followup",
        }


def _should_followup(state: InterviewState) -> Literal["followup", "end"]:
    """条件边: 根据评分决定是否需要追问"""
    score = state.get("score", 0)
    # 分数低于80分时触发追问，帮助考生提升
    if score < FOLLOWUP_THRESHOLD:
        return "followup"
    return "end"


# ==================== 单例 Graph（带编译缓存） ====================

_interview_app = None


def get_interview_app():
    """获取编译后的面试 Graph 实例（单例）"""
    global _interview_app
    if _interview_app is None:
        _interview_app = build_interview_graph()
    return _interview_app
