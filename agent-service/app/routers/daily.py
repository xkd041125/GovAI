"""
每日推荐路由 —— 真实新闻抓取 + AI润色 + 成语推荐
GET /agent/daily → 返回今日的成语和时事热点
"""

import json
import logging
from datetime import date

from fastapi import APIRouter
from pydantic import BaseModel
from typing import List, Optional

from app.tools.news_scraper import fetch_hot_news

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/agent/daily", tags=["每日推荐"])

# 简单内存缓存
_cache: Optional[dict] = None
_cache_date: Optional[str] = None


class IdiomDTO(BaseModel):
    word: str
    pinyin: str
    source: str
    meaning: str
    example: str


class HotTopicDTO(BaseModel):
    id: str = ""
    title: str
    summary: str
    category: str = "时政"
    url: str = ""
    hot: str = ""


class DailyResponse(BaseModel):
    date: str
    idiom: IdiomDTO
    hotTopics: List[HotTopicDTO]
    source: str = "web_scraped"  # web_scraped | ai_generated | fallback


@router.get("", response_model=DailyResponse)
async def get_daily():
    """获取今日推荐：成语 + 时事热点（来自真实新闻源）"""
    global _cache, _cache_date

    today = date.today().isoformat()

    # 当日缓存
    if _cache_date == today and _cache:
        return _cache

    # 1. 抓取真实新闻
    raw_news = fetch_hot_news(max_items=8)
    source = "web_scraped" if raw_news else "ai_generated"

    # 2. 用 DeepSeek 润色
    try:
        result = await _generate_with_ai(today, raw_news)
        result["source"] = source
    except Exception as e:
        logger.error(f"AI生成每日推荐失败: {e}")
        result = _build_fallback(today, raw_news)

    # 缓存
    _cache = result
    _cache_date = today

    return result


async def _generate_with_ai(today: str, raw_news: List[dict]) -> dict:
    """调用 DeepSeek 生成成语推荐 + 润色新闻"""
    from langchain_openai import ChatOpenAI
    from app.config import get_settings

    settings = get_settings()
    llm = ChatOpenAI(
        model=settings.deepseek_model,
        api_key=settings.deepseek_api_key,
        base_url=settings.deepseek_base_url,
        temperature=0.3,
        max_tokens=4096,
    )

    # 构建新闻上下文
    news_context = ""
    if raw_news:
        news_items = "\n".join([
            f"[{i+1}] 标题: {n['title']}\n    分类: {n.get('category', _classify_news(n['title']))}\n    热度: {n.get('hot', '未知')}\n    链接: {n.get('url', '')}\n    摘要: {n.get('summary', n['title'])[:80]}"
            for i, n in enumerate(raw_news[:8])
        ])
        news_context = f"""
今日从百度热搜榜抓取到的真实热点新闻（已按热度排序，含热度值与原文链接）：
{news_items}

## 强制要求
1. hotTopics 数量严格为 5 条，从上方清单中**按热度从高到低**选取前 5 条
2. 每条热点的 title 字段必须**完全等于**所选用新闻的标题
3. 每条热点的 url 字段必须**完全等于**所选用新闻的链接（逐字符复制）
4. category 字段必须填写"时政"、"经济"、"科技"、"社会"、"文化"、"生态" 之一（根据标题内容判断）
5. summary 在原新闻基础上扩充，加入公考关联分析（60-100字）
6. 保留 hot 字段，填写对应的热度值
"""
    else:
        news_context = """
（今日未抓到实时新闻，请根据你最新的知识，提供近期中国政治、经济、社会领域的真实热点事件。url 留空字符串。）
"""

    prompt = f"""日期：{today}

你是一位资深的浙江省公务员考试备考指导专家。

## 任务

### 1. 每日成语
推荐一个与公务员考试（申论/面试）高度相关的实用成语。

### 2. 时事热点
{news_context}

## 输出格式（严格JSON，不要markdown代码块）

{{
  "idiom": {{
    "word": "成语",
    "pinyin": "拼音",
    "source": "出处",
    "meaning": "释义（80-120字，含申论/面试应用）",
    "example": "公文/面试中的例句"
  }},
  "hotTopics": [
    {{
      "id": "topic-0",
      "title": "热点标题",
      "summary": "热点摘要（60-100字，点明事件本质和公考关联）",
      "category": "时政/经济/科技/社会/文化/生态",
      "hot": "热度值",
      "url": "原文链接"
    }}
  ]
}}

## 要求
- 成语必须真实，出自典籍
- 热点必须包含具体事件，不要泛泛而谈
- **hotTopics 数组必须包含 5 个对象**，少于5个视为失败
- 语言精炼专业，适合公务员考生"""

    try:
        response = llm.invoke(prompt)
        text = response.content if hasattr(response, 'content') else str(response)

        # 清理 JSON
        text = text.strip()
        if text.startswith("```"):
            text = text[text.index("\n") + 1:]
            if text.endswith("```"):
                text = text[:-3].strip()

        data = json.loads(text)
        topics = data.get("hotTopics", [])

        # 后处理：回填 url/hot/category（AI 可能未保留这些字段）
        if raw_news:
            for i, topic in enumerate(topics):
                title = topic.get("title", "")
                matched = None
                for news in raw_news:
                    news_title = news.get("title", "")
                    if news_title == title or title in news_title or news_title in title:
                        matched = news
                        break
                if matched:
                    if not topic.get("url"):
                        topic["url"] = matched.get("url", "")
                    if not topic.get("hot"):
                        topic["hot"] = matched.get("hot", "")
                    if not topic.get("category"):
                        topic["category"] = matched.get("category", "时政")

        return {
            "date": today,
            "idiom": data.get("idiom", {}),
            "hotTopics": topics,
            "source": "web_scraped" if raw_news else "ai_generated"
        }
    except Exception as e:
        logger.error(f"解析AI响应失败: {e}")
        raise


def _classify_news(title: str) -> str:
    kw_map = {
        '时政': ['习近平', '国务院', '中央', '政府', '政策', '法规', '会议', '改革', '治理', '党建', '外交'],
        '经济': ['经济', 'GDP', '增长', '产业', '贸易', '金融', '投资', '消费', '市场', '制造'],
        '科技': ['科技', 'AI', '人工智能', '芯片', '5G', '数字', '互联网', '航天', '创新', '新能源'],
        '社会': ['民生', '就业', '教育', '医疗', '养老', '住房', '交通', '安全', '食品'],
        '文化': ['文化', '历史', '传统', '非遗', '旅游', '艺术', '博物馆'],
        '生态': ['生态', '环境', '碳中和', '绿色', '污染', '气候', '能源'],
    }
    for cat, kws in kw_map.items():
        if any(kw in title for kw in kws):
            return cat
    return '时政'


def _build_fallback(today: str, raw_news: Optional[List[dict]] = None) -> dict:
    """降级方案：有真实新闻用真实新闻，没有就用静态数据"""
    if raw_news:
        topics = [{
            "id": f"topic-{i}",
            "title": n["title"],
            "summary": n.get("summary", n["title"]),
            "category": n.get("category", _classify_news(n["title"])),
            "url": n.get("url", ""),
            "hot": n.get("hot", "")
        } for i, n in enumerate(raw_news[:5])]
    else:
        topics = [
            {"id": "topic-0", "title": "浙江省深化'千万工程'推进乡村振兴", "summary": "浙江持续推进新时代美丽乡村建设，打造共同富裕示范区样板，为全国乡村振兴提供浙江经验。", "category": "时政", "url": "", "hot": ""},
            {"id": "topic-1", "title": "数字中国建设加速推进", "summary": "国家数据局发布多项政策，加快公共数据开放共享和AI基础设施建设，数字政府服务水平持续提升。", "category": "科技", "url": "", "hot": ""},
            {"id": "topic-2", "title": "高校毕业生基层就业新政出台", "summary": "人社部联合多部门推出基层岗位扩容计划，引导毕业生到城乡基层就业，公务员招录向应届生倾斜。", "category": "社会", "url": "", "hot": ""},
            {"id": "topic-3", "title": "生态文明建设迈上新台阶", "summary": "全国多地推进碳达峰碳中和目标，绿色低碳转型成效显著，美丽中国建设取得新进展。", "category": "生态", "url": "", "hot": ""},
            {"id": "topic-4", "title": "文化传承与创新融合发展", "summary": "各地加强非物质文化遗产保护传承，推动中华优秀传统文化创造性转化、创新性发展。", "category": "文化", "url": "", "hot": ""},
        ]

    return {
        "date": today,
        "idiom": {
            "word": "脚踏实地",
            "pinyin": "jiǎo tà shí dì",
            "source": "宋·邵伯温《邵氏闻见录》",
            "meaning": "比喻做事踏实认真，不浮夸。申论中常用于论述务实作风，面试中可表达工作态度。",
            "example": "基层干部要脚踏实地，深入群众，把工作做到老百姓的心坎上。"
        },
        "hotTopics": topics,
        "source": "fallback"
    }
