"""
新闻抓取工具 —— 从公开新闻源抓取真实头条
多源优先级抓取，结果缓存一天
"""

import re
import logging
import httpx
from bs4 import BeautifulSoup
from datetime import date
from typing import List, Dict, Optional

logger = logging.getLogger(__name__)

_cache: List[Dict] = []
_cache_date: Optional[str] = None


def _today() -> str:
    return date.today().isoformat()


def fetch_hot_news(max_items: int = 12) -> List[Dict[str, str]]:
    """抓取当前热点新闻，按热度排序，当日缓存"""
    global _cache, _cache_date
    today = _today()
    if _cache_date == today and _cache:
        return _cache

    news = []
    # 优先：百度热搜榜（按热度排序）
    try:
        news = _fetch_baidu_hot()
        if news:
            logger.info(f"百度热搜抓取成功: {len(news)}条")
    except Exception as e:
        logger.warning(f"百度热搜抓取失败: {e}")

    # 降级：新浪多频道抓取
    if len(news) < 5:
        try:
            sina_news = _fetch_sina_multi_channels()
            if sina_news:
                seen = {n["title"] for n in news}
                for n in sina_news:
                    if n["title"] not in seen:
                        news.append(n)
                        seen.add(n["title"])
                logger.info(f"新浪补充后共: {len(news)}条")
        except Exception as e:
            logger.warning(f"新浪多频道抓取失败: {e}")

    # 再降级：人民网/网易
    if len(news) < 5:
        for fetcher in [_fetch_people_news, _fetch_163_news]:
            try:
                extra = fetcher()
                if extra:
                    seen = {n["title"] for n in news}
                    for n in extra:
                        if n["title"] not in seen:
                            news.append(n)
                            seen.add(n["title"])
            except Exception as e:
                logger.warning(f"{fetcher.__name__} 补充失败: {e}")

    if news:
        news = news[:max_items]
        _cache = news
        _cache_date = today
    return news


def _fetch_baidu_hot() -> List[Dict[str, str]]:
    """抓取百度热搜榜，按热度排序，含标题/热度/链接/摘要"""
    url = "https://top.baidu.com/board?tab=realtime"
    resp = httpx.get(url, timeout=12,
                     headers={"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"})
    resp.encoding = "utf-8"
    soup = BeautifulSoup(resp.text, "html.parser")
    items = soup.find_all("div", class_="category-wrap_iQLoo")
    result = []
    for item in items:
        # 标题
        title_tag = item.find("div", class_="c-single-text-ellipsis")
        if not title_tag:
            continue
        title = title_tag.get_text(strip=True)
        if not title or len(title) < 4:
            continue
        # 热度
        hot_tag = item.find("div", class_="hot-index_1Bl1a")
        hot = hot_tag.get_text(strip=True) if hot_tag else "未知"
        # 链接
        a_tag = item.find("a", href=True)
        link = a_tag["href"] if a_tag else ""
        # 摘要
        desc_tag = item.find("div", class_="hot-desc_1m_jR")
        summary = desc_tag.get_text(strip=True) if desc_tag else ""
        # 清理"查看更多>""阅读全文"等无意义后缀
        for suffix in ["查看更多>", "查看全文>", "阅读全文"]:
            if summary.endswith(suffix):
                summary = summary[:-len(suffix)].strip()
        if not summary:
            summary = title
        result.append({
            "title": title,
            "summary": summary[:100],
            "category": _classify(title),
            "url": link,
            "hot": hot,
        })
    logger.info(f"百度热搜解析: {len(result)}条")
    return result


def _fetch_sina_multi_channels() -> List[Dict[str, str]]:
    """同时抓取新浪多个频道，确保覆盖时政/经济/科技/社会/文化/生态六类"""
    # lid: 2509=国内(时政) 2510=国际(时政) 2511=社会 2512=财经(经济) 2513=科技 2515=娱乐(文化)
    channels = [
        ("2509", "时政"),
        ("2511", "社会"),
        ("2512", "经济"),
        ("2513", "科技"),
        ("2515", "文化"),
    ]
    all_items = []
    seen_titles = set()
    for lid, default_cat in channels:
        try:
            url = f"https://feed.mix.sina.com.cn/api/roll/get?pageid=153&lid={lid}&k=&num=15&page=1"
            resp = httpx.get(url, timeout=10,
                             headers={"User-Agent": "Mozilla/5.0", "Referer": "https://news.sina.com.cn/"})
            data = resp.json()
            count = 0
            for entry in data.get("result", {}).get("data", []):
                title = entry.get("title", "").strip()
                if title and len(title) >= 8 and title not in seen_titles:
                    seen_titles.add(title)
                    # 优先用按标题智能分类，default_cat 兜底
                    cat = _classify(title)
                    if cat == '时政' and default_cat in ('社会', '经济', '科技', '文化'):
                        # 财经/科技/社会/文化频道里的"时政"判定可能不准，用频道分类兜底
                        cat = default_cat
                    # "生态"类新闻：在标题中含环保/碳/排放/绿色等关键词时归生态
                    if any(kw in title for kw in ['环保', '碳排放', '碳达峰', '碳中和', '生态', '绿色', '减排', '污染']):
                        cat = '生态'
                    all_items.append({
                        "title": title,
                        "summary": entry.get("intro", title)[:100],
                        "category": cat,
                        "url": entry.get("url", ""),
                        "_channel": default_cat,
                    })
                    count += 1
                    if count >= 3:
                        break
        except Exception as e:
            logger.warning(f"新浪频道 lid={lid}({default_cat}) 抓取失败: {e}")
    return all_items


def _dedup_and_balance(news: List[Dict[str, str]]) -> List[Dict[str, str]]:
    """按类别平衡：保证每类至少1条（如有），每类最多3条，按 时政→经济→科技→社会 顺序排列"""
    by_cat: Dict[str, List[Dict[str, str]]] = {"时政": [], "经济": [], "科技": [], "社会": [], "文化": [], "生态": []}
    others = []
    for n in news:
        cat = n.get("category", "时政")
        if cat in by_cat:
            by_cat[cat].append(n)
        else:
            others.append(n)
    result = []
    for cat in ["时政", "经济", "科技", "社会", "文化", "生态"]:
        result.extend(by_cat[cat][:4])
    result.extend(others[:2])
    return result


def _fetch_sina_news_legacy() -> List[Dict[str, str]]:
    """新浪新闻滚动 - 国内最新（单频道，作为降级方案）"""
    try:
        url = "https://feed.mix.sina.com.cn/api/roll/get?pageid=153&lid=2509&k=&num=20&page=1"
        resp = httpx.get(url, timeout=10,
                         headers={"User-Agent": "Mozilla/5.0", "Referer": "https://news.sina.com.cn/"})
        data = resp.json()
        items = []
        seen = set()
        for entry in data.get("result", {}).get("data", []):
            title = entry.get("title", "").strip()
            if title and len(title) >= 8 and title not in seen:
                seen.add(title)
                items.append({
                    "title": title,
                    "summary": entry.get("intro", title)[:100],
                    "category": _classify(title),
                    "url": entry.get("url", "")
                })
            if len(items) >= 8:
                break
        return items
    except Exception as e:
        logger.warning(f"新浪抓取失败: {e}")
        return []


def _fetch_people_news() -> List[Dict[str, str]]:
    """人民网要闻"""
    try:
        resp = httpx.get("https://www.people.com.cn/", timeout=10, follow_redirects=True,
                         headers={"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"})
        # 人民网用 GB2312
        if resp.encoding and 'gb' in resp.encoding.lower():
            pass
        else:
            resp.encoding = 'gb2312' if 'gb2312' in str(resp.content[:200]) else 'utf-8'

        soup = BeautifulSoup(resp.text, 'html.parser')
        items = []
        seen = set()

        # 优先查找 news 区域
        for selector in ['.news', '.hdNews', '.p2j_list', '.left', '.fl']:
            for container in soup.select(selector):
                for a in container.find_all('a'):
                    title = a.get_text(strip=True)
                    href = a.get('href', '')
                    if len(title) >= 8 and title not in seen:
                        seen.add(title)
                        items.append({
                            "title": title,
                            "summary": title,
                            "category": _classify(title),
                            "url": _resolve_url(href, "https://www.people.com.cn/")
                        })
                    if len(items) >= 8:
                        return items

        # 全局搜索
        for a in soup.find_all('a'):
            title = a.get_text(strip=True)
            href = a.get('href', '')
            if len(title) >= 10 and title not in seen:
                seen.add(title)
                items.append({
                    "title": title,
                    "summary": title,
                    "category": _classify(title),
                    "url": _resolve_url(href, "https://www.people.com.cn/")
                })
            if len(items) >= 8:
                break
        return items
    except Exception as e:
        logger.warning(f"人民网抓取失败: {e}")
        return []


def _fetch_163_news() -> List[Dict[str, str]]:
    """网易新闻头条"""
    try:
        resp = httpx.get("https://news.163.com/", timeout=10, follow_redirects=True,
                         headers={"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"})
        soup = BeautifulSoup(resp.text, 'html.parser')
        items = []
        seen = set()

        for a in soup.find_all('a'):
            title = a.get_text(strip=True)
            href = a.get('href', '')
            if len(title) >= 8 and title not in seen:
                seen.add(title)
                items.append({
                    "title": title,
                    "summary": title,
                    "category": _classify(title),
                    "url": _resolve_url(href, "https://news.163.com/")
                })
            if len(items) >= 8:
                break
        return items
    except Exception as e:
        logger.warning(f"网易抓取失败: {e}")
        return []


def _resolve_url(href: str, base: str) -> str:
    """解析相对URL为绝对URL，空或无效返回空字符串"""
    if not href:
        return ""
    href = href.strip()
    if not href or href == "#" or href.startswith("javascript"):
        return ""
    if href.startswith("http"):
        return href
    if href.startswith("//"):
        return "https:" + href
    # 相对路径
    from urllib.parse import urljoin
    return urljoin(base, href)


def _classify(text: str) -> str:
    """自动分类"""
    kw_map = {
        '时政': ['习近平', '国务院', '中央', '政府', '政策', '改革', '治理', '党建', '外交', '会议', '人大', '政协'],
        '经济': ['经济', 'GDP', '增长', '产业', '贸易', '金融', '投资', '消费', '市场', '制造', '企业'],
        '科技': ['科技', 'AI', '人工智能', '芯片', '5G', '数字', '互联网', '航天', '卫星', '创新', '新能源', '电池'],
        '社会': ['民生', '就业', '教育', '医疗', '养老', '住房', '交通', '安全', '食品', '高考', '毕业'],
        '文化': ['文化', '历史', '传统', '非遗', '旅游', '艺术', '文学', '博物馆', '电影', '音乐'],
        '生态': ['生态', '环境', '碳中和', '绿色', '污染', '气候', '能源', '低碳', '环保'],
    }
    for cat, kws in kw_map.items():
        if any(kw in text for kw in kws):
            return cat
    return '时政'
