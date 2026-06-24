"""
通用聊天 Agent —— 带工具调用的 ReAct Agent
"""

from langgraph.prebuilt import create_react_agent
from langchain_core.prompts import ChatPromptTemplate, MessagesPlaceholder

from app.agents.llm_factory import create_chat_model
from app.tools.policy_search import search_policy_documents


SYSTEM_PROMPT = """你是一位浙江省公务员考试智能助手，擅长解答公务员考试相关问题。

你可以使用以下工具：
- search_policy_documents: 搜索政策文档获取官方信息

要求：
1. 优先使用搜索工具获取准确信息，不要编造
2. 如果搜索未找到相关信息，诚实告知用户并建议查看官方渠道
3. 回答友好、专业，适当使用emoji增加亲和力"""


class ChatAgent:
    """通用聊天 Agent —— LangGraph ReAct 模式"""

    def __init__(self):
        self.llm = create_chat_model()
        self.tools = [search_policy_documents]
        self.agent = create_react_agent(
            model=self.llm,
            tools=self.tools,
            prompt=SYSTEM_PROMPT,
        )

    async def chat(self, question: str, history: list[dict] | None = None) -> str:
        """执行一次对话

        Args:
            question: 用户当前问题
            history: 历史消息 [{"role": "user/assistant", "content": "..."}]

        Returns:
            AI 回答文本
        """
        messages = []

        # 添加历史消息
        if history:
            for msg in history:
                role = msg.get("role", "user")
                content = msg.get("content", "")
                if role == "user":
                    from langchain_core.messages import HumanMessage
                    messages.append(HumanMessage(content=content))
                else:
                    from langchain_core.messages import AIMessage
                    messages.append(AIMessage(content=content))

        # 添加当前问题
        from langchain_core.messages import HumanMessage
        messages.append(HumanMessage(content=question))

        try:
            result = await self.agent.ainvoke({"messages": messages})
            # 取最后一条 AI 消息
            last_msg = result["messages"][-1]
            return last_msg.content
        except Exception as e:
            return f"抱歉，AI 服务暂时不可用，请稍后重试。错误信息：{str(e)}"


# 单例
_chat_agent = None


def get_chat_agent() -> ChatAgent:
    global _chat_agent
    if _chat_agent is None:
        _chat_agent = ChatAgent()
    return _chat_agent
