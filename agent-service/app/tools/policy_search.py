"""
政策文档搜索工具 —— 基于 FAISS 向量检索 + 关键词兜底

启动时从 Java 后端拉取 policy_document 表数据构建 FAISS 索引。
若后端不可用，降级使用内置政策文档。
"""

import os
import logging
from typing import List, Optional
from langchain_core.tools import tool
import httpx
import numpy as np
import re

logger = logging.getLogger(__name__)

_backend_url = os.environ.get("JAVA_BACKEND_URL", "http://localhost:8080")
_internal_key = os.environ.get("INTERNAL_API_KEY", "")
_cached_policies: Optional[List[dict]] = None

# ==================== 内置知识库（降级用） ====================

BUILTIN_POLICIES = [
    {
        "title": "浙江省各级机关单位2026年度考试录用公务员公告",
        "content": "为满足全省各级机关单位补充公务员需要，根据公务员法和《浙江省公务员录用实施办法》等有关规定，浙江省公务员局决定组织实施2026年度全省各级机关单位考试录用公务员工作。2026年全省各级机关单位计划考试录用公务员5712名（含山区海岛县专项招录计划318名）。报考人员年龄18至38周岁；硕士以上应届毕业研究生年龄18至43周岁。报考省级机关单位和杭州、宁波两市市级机关单位的，均须具有2年以上基层工作经历。报名时间：2025年11月6日9时—11月11日17时。报名网址：浙江省公务员考试录用网（gwy.zjks.gov.cn）。公共科目笔试时间为2025年12月7日。考试类别分为：综合类（A卷）、基层类（B卷）、行政执法类（C卷）、优秀村干部类（D卷）。笔试包括行政职业能力测验和申论，满分均为100分。面试采用结构化面试方式进行，实行考官考生双抽签制度。面试成绩满分为100分，60分为合格线。面试时间定于2026年3月7日至8日。每个面试考评组由7名考官组成，去掉最高分和最低分后取平均分。考试总成绩按笔试成绩40%、面试成绩60%的比例合成。",
        "source": "浙江省公务员局",
        "publish_time": "2025-11-03",
        "category": "招录公告",
    },
    {
        "title": "浙江省2026年度考试录用公务员报考指南",
        "content": "本报考指南根据招考公告编制，帮助报考人员全面准确理解招考政策。2026年普通高校应届毕业生须于2026年9月30日前取得毕业证书和学位证书。硕士以上应届毕业研究生年龄放宽至18至43周岁。在职公务员、现役军人、在读非应届毕业生不得报考。基层工作经历包括：在县级及以下党政机关、企事业、村社区组织等工作的经历；以聘用劳务派遣方式在各级党政机关工作的经历；毕业离校未就业到实习见习基地参加见习的经历；军队团以下单位工作经历、退役军人服现役经历。报考省级机关和杭甬市级机关的须2年以上基层经历。职位表中专业要求参照教育部专业目录，专业名称需严格一致。不能以辅修专业报考。专业要求为不限的，符合其他条件即可报考。报考人民警察和综合执法类职位的须进行体能测评：10米×4往返跑、纵跳摸高、1000米/800米跑。2026年全省安排318名专项招录计划用于山区海岛县。",
        "source": "浙江省公务员考试录用网",
        "publish_time": "2025-11-03",
        "category": "报考指南",
    },
    {
        "title": "浙江省公务员考试面试工作实施细则",
        "content": "面试以结构化面试为主，无领导小组讨论为辅。结构化面试覆盖综合类、基层类、行政执法类等绝大多数岗位；少数法检系统岗位采用无领导小组讨论。面试实行考官、考生双抽签制度。每个面试考评组由7名考官组成，另配2名监督员、1名计时员、1名计分员。考官须持有浙江省公务员面试考官资格证书。题量为3至4道题，答题总时间为15分钟。剩余2-3分钟时工作人员举牌提醒。面试成绩满分为100分，60分为合格线。计分方式：考官独立评分，去掉一个最高分和一个最低分后取平均分。面试成绩当场公布。考试总成绩=笔试总成绩×40%+面试成绩×60%。若总成绩相同，笔试总成绩高者优先；仍相同，行测成绩高者优先。四类岗位差异化考察：A类侧重政治思想和宏观政策；B类侧重基层治理和实际问题解决；C类侧重执法场景融入；D类侧重乡村实务。答题应紧扣浙江本土特色，融入共同富裕示范区、数字化改革、千万工程等本地政策与案例。",
        "source": "浙江省公务员局",
        "publish_time": "2025-11-03",
        "category": "面试细则",
    },
    {
        "title": "公务员录用体检和考察工作规定",
        "content": "体检标准：普通职位参照《公务员录用体检通用标准（试行）》及操作手册执行。公安、监狱等人民警察职位按照《公务员录用体检特殊标准（试行）》执行。体检项目包括身高体重、视力听力、血压心率、血常规、尿常规、心电图、胸片、B超等。考生对体检结果有异议的，可在接到结论通知之日起7日内提出复检申请，复检只能进行1次。考察工作按照《公务员录用考察办法（试行）》进行，重点考察政治素质、道德品行、能力素质、学习和工作表现、遵纪守法、廉洁自律等方面，突出政治标准。考察方式采取个别谈话、实地走访、严格审核人事档案、查询社会信用记录、同考察人选面谈等。体检不合格的按总成绩排名依次递补；考察不合格的不再递补。拟录用人员名单在浙江省公务员考试录用网公示5个工作日。",
        "source": "浙江省公务员局",
        "publish_time": "2025-11-03",
        "category": "体检考察",
    },
    {
        "title": "公务员报考诚信承诺及违规处理办法",
        "content": "报考人员应当诚信报考，如实、准确、完整地填写报名信息。资格审查贯穿招录全过程，凡发现不符合资格条件的，招录机关均可取消其报考或录用资格。提供虚假报考申请材料的，一经查实即取消报考资格。伪造、变造有关证件、材料的，严肃处理。严重违纪违规行为（抄袭、伪造证件、使用通讯设备等）取消考试资格，记入诚信档案库五年。特别严重行为（串通作弊、替考、盗用他人身份证件等）取消考试资格，长期记入诚信档案库。被记入诚信档案库的考生，在记录期内不得报考浙江省公务员考试。考生对处理决定有异议的，可在15日内提出复核申请。",
        "source": "浙江省人力资源和社会保障厅",
        "publish_time": "2025-11-03",
        "category": "诚信规定",
    },
    {
        "title": "浙江省2026年度考试录用公务员职位表编制说明",
        "content": "2026年度全省计划考试录用公务员5712名（含山区海岛县专项预留318名）。职位分为三大类：综合管理类面向应届和社会人员；行政执法类面向法律、公共管理等专业；专业技术类面向计算机、财务、医学等专业。专业要求参照教育部《普通高等学校本科专业目录》和《研究生教育学科专业目录》规范设置。跨专业门类岗位可设为不限专业。省级机关原则上要求本科以上学历并取得相应学位。乡镇机关部分职位可放宽至大专学历。部分党群机关职位要求中共党员，共青团职位要求共青团员或中共党员（18至30周岁）。省级机关及杭甬市级机关（特殊职位除外）要求2年以上基层工作经历。一般职位不限户籍，部分山区海岛县职位可设本地户籍要求。报考人员可登录浙江省公务员考试录用网（gwy.zjks.gov.cn）或长三角公务员考录一体化平台（www.csjgwy.com）查询完整招考计划。",
        "source": "浙江省公务员考试录用网",
        "publish_time": "2025-11-03",
        "category": "职位说明",
    },
]

# ==================== 文档加载 ====================

def _fetch_policies_from_backend() -> List[dict]:
    try:
        url = f"{_backend_url}/api/internal/policy-documents"
        headers = {"X-Internal-Key": _internal_key} if _internal_key else {}
        with httpx.Client(timeout=10) as client:
            resp = client.get(url, headers=headers)
        if resp.status_code != 200:
            logger.warning(f"后端文档接口返回非200: {resp.status_code}")
            return []
        data = resp.json()
        docs = data.get("data", []) if isinstance(data, dict) else []
        if not docs:
            return []
        policies = []
        for doc in docs:
            policies.append({
                "title": doc.get("title", ""),
                "content": doc.get("content", ""),
                "source": doc.get("source", ""),
                "publish_time": doc.get("publishTime", ""),
                "category": doc.get("category", ""),
            })
        logger.info(f"从后端同步了 {len(policies)} 篇政策文档")
        return policies
    except httpx.ConnectError:
        logger.warning(f"无法连接后端 ({_backend_url})，使用内置文档")
    except Exception as e:
        logger.warning(f"从后端拉取文档失败: {e}")
    return []

def _get_policies() -> List[dict]:
    global _cached_policies
    if _cached_policies is not None:
        return _cached_policies
    backend_policies = _fetch_policies_from_backend()
    if backend_policies:
        _cached_policies = backend_policies
    else:
        _cached_policies = BUILTIN_POLICIES
    return _cached_policies

def clear_policy_cache():
    global _cached_policies
    _cached_policies = None

# ==================== FAISS ====================

_vector_store = None
_embedding_model = None

def _get_embedding_model():
    global _embedding_model
    if _embedding_model is None:
        from sentence_transformers import SentenceTransformer
        model_name = os.environ.get("EMBEDDING_MODEL", "paraphrase-multilingual-MiniLM-L12-v2")
        _embedding_model = SentenceTransformer(model_name)
    return _embedding_model

def _get_vector_store():
    global _vector_store
    if _vector_store is None:
        from langchain_community.vectorstores import FAISS
        from langchain_core.documents import Document
        model = _get_embedding_model()

        class STEmbeddings:
            def embed_documents(self, texts):
                return model.encode(texts, normalize_embeddings=True).tolist()
            def embed_query(self, text):
                return model.encode([text], normalize_embeddings=True)[0].tolist()

        embeddings = STEmbeddings()
        index_path = os.environ.get("FAISS_INDEX_PATH", "data/faiss_index")
        if os.path.exists(index_path):
            try:
                _vector_store = FAISS.load_local(index_path, embeddings)
                logger.info(f"FAISS 索引已从磁盘加载: {index_path}")
                return _vector_store
            except Exception as e:
                logger.warning(f"加载磁盘索引失败({e})，将重建索引")

        docs = []
        for i, policy in enumerate(_get_policies()):
            text = f"{policy['title']}\n{policy['content'][:500]}"
            metadata = {
                "title": policy["title"], "source": policy["source"],
                "publish_time": policy["publish_time"], "category": policy["category"],
                "doc_index": i, "full_content": policy["content"],
            }
            docs.append(Document(page_content=text, metadata=metadata))
        _vector_store = FAISS.from_documents(docs, embeddings)
        try:
            os.makedirs(os.path.dirname(index_path) or ".", exist_ok=True)
            _vector_store.save_local(index_path)
        except:
            pass
    return _vector_store

def _semantic_search(query: str, top_k: int = 5) -> List[dict]:
    try:
        vector_store = _get_vector_store()
        results = vector_store.similarity_search_with_score(query, k=top_k)
        docs = []
        for doc, score in results:
            relevance = max(0, 1 - score / 2)
            docs.append({
                "title": doc.metadata.get("title", ""),
                "full_content": doc.metadata.get("full_content", ""),
                "source": doc.metadata.get("source", ""),
                "publish_time": doc.metadata.get("publish_time", ""),
                "excerpt": doc.metadata.get("full_content", "")[:300] + "..." if len(doc.metadata.get("full_content", "")) > 300 else doc.metadata.get("full_content", ""),
                "relevance": round(relevance, 3),
            })
        return docs
    except:
        return []

def _keyword_search(query: str, top_k: int = 5) -> List[dict]:
    results = []
    keywords = set(re.findall(r'[一-鿿]+|[a-zA-Z]+|\d+', query))
    if not keywords:
        keywords = set(query)
    for doc in _get_policies():
        text = doc["title"] + doc["content"]
        score = sum(1 for k in keywords if k in text) / max(len(keywords), 1)
        if score > 0:
            results.append((score, doc))
    results.sort(key=lambda x: x[0], reverse=True)
    return [{"title": d["title"], "full_content": d["content"], "source": d["source"],
             "publish_time": d["publish_time"],
             "excerpt": d["content"][:300] + "..." if len(d["content"]) > 300 else d["content"],
             "relevance": round(s, 3)} for s, d in results[:top_k]]

def search_policy_documents(query: str) -> str:
    docs = _semantic_search(query, top_k=3)
    if not docs:
        return "未检索到相关政策文档。建议查看浙江省公务员考试录用网获取最新信息。"
    parts = []
    for i, doc in enumerate(docs, 1):
        parts.append(f"【文档{i}】{doc['title']}\n来源：{doc['source']} | 发布时间：{doc['publish_time']}\n摘要：{doc['excerpt']}")
    return "\n\n".join(parts)

def search_policy_documents_structured(query: str, top_k: int = 5) -> List[dict]:
    docs = _semantic_search(query, top_k=top_k)
    if docs:
        return docs
    return _keyword_search(query, top_k)

def rebuild_index():
    import shutil
    global _vector_store
    _vector_store = None
    clear_policy_cache()
    index_path = os.environ.get("FAISS_INDEX_PATH", "data/faiss_index")
    if os.path.exists(index_path):
        shutil.rmtree(index_path, ignore_errors=True)
    _get_vector_store()
    logger.info("FAISS 索引已重建")

@tool
def search_policy_documents_tool(query: str) -> str:
    """搜索浙江省公务员考试相关政策文档。"""
    return search_policy_documents(query)
