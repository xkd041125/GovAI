"""
LangChain RAG 政策问答 Agent（语义向量检索版）

完整 RAG 管道：
  1. 用户问题 → sentence-transformers 向量化
  2. FAISS 语义相似度检索 Top-K 文档
  3. 相关性评估（不足时自动改写查询重试）
  4. LLM 基于检索结果生成回答，强制引用来源
  5. 返回答案 + 结构化来源列表
"""

import json
import logging
import asyncio
from langchain_core.messages import SystemMessage, HumanMessage

from app.agents.llm_factory import create_chat_model
from app.tools.policy_search import (
    search_policy_documents_structured,
    search_policy_documents,
    rebuild_index,
)

logger = logging.getLogger(__name__)


RAG_SYSTEM_PROMPT = """你是浙江省公务员考试政策专家。请严格基于以下知识库内容回答问题，不得编造任何政策结论。

要求：
1. 如果知识库中有相关信息，直接引用并注明文档标题
2. 如果知识库中没有相关信息，必须明确告知用户「未检索到明确依据，建议查看最新公告或咨询招录单位」
3. 回答使用友好、专业的语气
4. 在回答末尾列出所引用的文档标题作为参考来源"""


def _safe_user_input(text: str) -> str:
    """安全处理用户输入，使用分隔标记防止提示注入"""
    return f"\n---用户输入开始---\n{text}\n---用户输入结束---\n"


class RAGAgent:
    """语义向量检索 RAG Agent

    使用 FAISS + sentence-transformers 进行语义检索，
    LangChain ChatModel 进行生成，支持查询改写和相关性评估。
    """

    def __init__(self):
        self.llm = create_chat_model()
        self.json_llm = create_chat_model(json_mode=True)

    def ask(self, question: str) -> dict:
        """同步执行 RAG 问答管道（供非异步上下文调用）"""
        return self._ask_sync(question)

    async def ask_async(self, question: str) -> dict:
        """异步执行 RAG 问答管道（供 FastAPI 路由调用）"""
        return await self._ask_async_impl(question)

    def _ask_sync(self, question: str) -> dict:
        """同步 RAG 管道实现"""
        # Phase 1: 语义向量检索
        docs = search_policy_documents_structured(question, top_k=5)
        if not docs:
            return {
                "answer": "未检索到明确依据，建议查看最新公告或咨询招录单位。",
                "sources": [],
            }

        # Phase 2: 相关性评估
        relevant_docs = self._filter_relevant(question, docs)
        if not relevant_docs:
            rewritten = self._rewrite_query(question)
            docs = search_policy_documents_structured(rewritten, top_k=5)
            relevant_docs = self._filter_relevant(question, docs)

        if not relevant_docs:
            return {
                "answer": "未检索到明确依据，建议查看最新公告或咨询招录单位。",
                "sources": [],
            }

        # Phase 3 & 4: 生成 + 来源
        context = self._build_context(relevant_docs)
        answer = self._generate_answer(question, context)
        sources = self._build_sources(relevant_docs)

        return {"answer": answer, "sources": sources}

    async def _ask_async_impl(self, question: str) -> dict:
        """异步 RAG 管道实现"""
        # Phase 1: 语义向量检索（同步 I/O，在 executor 中运行）
        loop = asyncio.get_event_loop()
        docs = await loop.run_in_executor(
            None, search_policy_documents_structured, question, 5
        )
        if not docs:
            return {
                "answer": "未检索到明确依据，建议查看最新公告或咨询招录单位。",
                "sources": [],
            }

        # Phase 2: 相关性评估（异步 LLM 调用）
        relevant_docs = await self._filter_relevant_async(question, docs)
        if not relevant_docs:
            rewritten = await self._rewrite_query_async(question)
            docs = await loop.run_in_executor(
                None, search_policy_documents_structured, rewritten, 5
            )
            relevant_docs = await self._filter_relevant_async(question, docs)

        if not relevant_docs:
            return {
                "answer": "未检索到明确依据，建议查看最新公告或咨询招录单位。",
                "sources": [],
            }

        # Phase 3 & 4: 生成 + 来源（异步 LLM 调用）
        context = self._build_context(relevant_docs)
        answer = await self._generate_answer_async(question, context)
        sources = self._build_sources(relevant_docs)

        return {"answer": answer, "sources": sources}

    def _filter_relevant(self, question: str, docs: list[dict]) -> list[dict]:
        """用 LLM 评估检索结果相关性，过滤掉不相关的文档"""
        if len(docs) <= 3:
            return [d for d in docs if d.get("relevance", 0) > 0.05]

        candidates = []
        for i, doc in enumerate(docs):
            candidates.append(f"[{i}] {doc['title']}: {doc['excerpt'][:200]}")

        prompt = (
            f"用户问题：{_safe_user_input(question)}"
            f"以下是从知识库检索到的文档片段，请判断每条是否与问题相关：\n"
            + "\n".join(candidates) +
            f"\n\n请返回JSON数组，列出相关的文档序号（从0开始）：\n"
            f'{{"relevant_ids": [0, 2, 3], "reason": "简要说明"}}'
        )

        try:
            response = self.json_llm.invoke([
                SystemMessage(content="你是信息检索评估专家，严格按JSON格式输出。"),
                HumanMessage(content=prompt),
            ])
            result = json.loads(response.content)
            relevant_ids = set(result.get("relevant_ids", list(range(len(docs)))))
            return [d for i, d in enumerate(docs) if i in relevant_ids]
        except (json.JSONDecodeError, KeyError, ValueError) as e:
            logger.warning(f"相关性评估失败，按阈值过滤: {e}")
            return [d for d in docs if d.get("relevance", 0) > 0.08]

    async def _filter_relevant_async(self, question: str, docs: list[dict]) -> list[dict]:
        """异步版本的相关性评估"""
        if len(docs) <= 3:
            return [d for d in docs if d.get("relevance", 0) > 0.05]

        candidates = []
        for i, doc in enumerate(docs):
            candidates.append(f"[{i}] {doc['title']}: {doc['excerpt'][:200]}")

        prompt = (
            f"用户问题：{_safe_user_input(question)}"
            f"以下是从知识库检索到的文档片段，请判断每条是否与问题相关：\n"
            + "\n".join(candidates) +
            f"\n\n请返回JSON数组，列出相关的文档序号（从0开始）：\n"
            f'{{"relevant_ids": [0, 2, 3], "reason": "简要说明"}}'
        )

        try:
            response = await self.json_llm.ainvoke([
                SystemMessage(content="你是信息检索评估专家，严格按JSON格式输出。"),
                HumanMessage(content=prompt),
            ])
            result = json.loads(response.content)
            relevant_ids = set(result.get("relevant_ids", list(range(len(docs)))))
            return [d for i, d in enumerate(docs) if i in relevant_ids]
        except (json.JSONDecodeError, KeyError, ValueError) as e:
            logger.warning(f"相关性评估失败，按阈值过滤: {e}")
            return [d for d in docs if d.get("relevance", 0) > 0.08]

    def _rewrite_query(self, question: str) -> str:
        """改写查询以改善向量检索效果"""
        prompt = (
            f"请将以下用户问题改写为一个简洁的搜索查询，"
            f"提取核心关键词，用于在政策文档库中进行语义检索：\n"
            f"原始问题：{_safe_user_input(question)}"
            f"请只输出改写后的查询文本，不要加其他内容。"
        )
        try:
            response = self.llm.invoke([HumanMessage(content=prompt)])
            return response.content.strip()
        except Exception as e:
            logger.warning(f"查询改写失败: {e}")
            return question

    async def _rewrite_query_async(self, question: str) -> str:
        """异步版本查询改写"""
        prompt = (
            f"请将以下用户问题改写为一个简洁的搜索查询，"
            f"提取核心关键词，用于在政策文档库中进行语义检索：\n"
            f"原始问题：{_safe_user_input(question)}"
            f"请只输出改写后的查询文本，不要加其他内容。"
        )
        try:
            response = await self.llm.ainvoke([HumanMessage(content=prompt)])
            return response.content.strip()
        except Exception as e:
            logger.warning(f"查询改写失败: {e}")
            return question

    def _build_context(self, docs: list[dict]) -> str:
        """将检索到的文档拼接为 LLM 上下文"""
        parts = []
        for i, doc in enumerate(docs, 1):
            parts.append(
                f"【文档{i}】标题：{doc['title']}\n"
                f"来源：{doc['source']}\n"
                f"发布时间：{doc.get('publish_time', '')}\n"
                f"内容：{doc.get('full_content', doc.get('excerpt', ''))}"
            )
        return "\n\n".join(parts)

    def _generate_answer(self, question: str, context: str) -> str:
        """基于检索上下文调用 LLM 生成回答"""
        system_msg = f"{RAG_SYSTEM_PROMPT}\n\n=== 知识库内容 ===\n{context}\n=== 知识库结束 ==="
        try:
            response = self.llm.invoke([
                SystemMessage(content=system_msg),
                HumanMessage(content=f"用户问题：{_safe_user_input(question)}请严格基于知识库内容回答，注明引用来源。"),
            ])
            return response.content
        except Exception as e:
            logger.error(f"LLM 生成回答失败: {e}")
            return (
                f"AI 模型暂不可用，以下为知识库原文片段供参考：\n\n"
                f"{context[:800]}...\n\n"
                f"建议查看浙江省公务员考试录用网获取最新信息。"
            )

    async def _generate_answer_async(self, question: str, context: str) -> str:
        """异步版本生成回答"""
        system_msg = f"{RAG_SYSTEM_PROMPT}\n\n=== 知识库内容 ===\n{context}\n=== 知识库结束 ==="
        try:
            response = await self.llm.ainvoke([
                SystemMessage(content=system_msg),
                HumanMessage(content=f"用户问题：{_safe_user_input(question)}请严格基于知识库内容回答，注明引用来源。"),
            ])
            return response.content
        except Exception as e:
            logger.error(f"LLM 生成回答失败: {e}")
            return (
                f"AI 模型暂不可用，以下为知识库原文片段供参考：\n\n"
                f"{context[:800]}...\n\n"
                f"建议查看浙江省公务员考试录用网获取最新信息。"
            )

    def _build_sources(self, docs: list[dict]) -> list[dict]:
        """构建结构化的来源信息列表"""
        sources = []
        for doc in docs:
            full = doc.get("full_content", doc.get("excerpt", ""))
            sources.append({
                "title": doc["title"],
                "source": doc.get("source", "浙江省公务员考试录用网"),
                "publish_time": doc.get("publish_time", ""),
                "excerpt": full[:200] + "..." if len(full) > 200 else full,
            })
        return sources


# ==================== 单例 ====================

_rag_agent = None


def get_rag_agent() -> RAGAgent:
    global _rag_agent
    if _rag_agent is None:
        _rag_agent = RAGAgent()
    return _rag_agent
