# GovAI 浙江省公务员智能备考与岗位推荐系统

前后端分离的毕业设计项目，集成 **LangChain + LangGraph AI Agent** 实现智能备考辅助。

## 技术架构

```
Vue3 前端 (Element Plus)
    │
    ▼
Java Spring Boot 后端 (业务逻辑 / CRUD)
    │
    ├──→ MySQL (用户、岗位、政策文档...)
    │
    └──→ Python Agent 微服务 (LangChain + LangGraph)
              │
              └──→ DeepSeek API (deepseek-chat)
```

| 层级 | 技术栈 |
|------|--------|
| 前端 | Vue 3 + Element Plus + Vite + Pinia |
| 后端 | Java 17 + Spring Boot 3.2 + MyBatis-Plus |
| AI Agent | Python 3.11 + FastAPI + LangChain 0.3 + LangGraph 0.3 |
| LLM | DeepSeek (deepseek-chat) |
| 数据库 | MySQL 8.0 |
| 部署 | Docker Compose |

## 功能模块

- **备考工作台**：用户画像、学习概览
- **岗位推荐**：两阶段筛选（硬性条件过滤 + 加权评分），含风险等级
- **数据分析**：招录趋势、城市竞争热度、报录比预测
- **RAG 政策问答**：LangChain 检索增强生成，政策文档搜索 + 来源引用
- **AI 面试**：LangGraph 状态图驱动，题目生成 → 多维度评分 → 智能追问
- **刷题错题**：行测题目练习，错题本管理
- **管理后台**：岗位/政策/题库 CRUD，向量化管理

## AI Agent 架构

```
agent-service/
├── app/
│   ├── main.py                    # FastAPI 入口
│   ├── config.py                  # 配置管理
│   ├── agents/
│   │   ├── interview_agent.py     # LangGraph 面试 Agent (StateGraph)
│   │   ├── rag_agent.py           # LangChain RAG 问答 Agent
│   │   └── chat_agent.py          # ReAct 通用聊天 Agent
│   ├── tools/
│   │   └── policy_search.py       # 政策文档搜索工具
│   ├── models/
│   │   └── schemas.py             # Pydantic 数据模型
│   └── routers/
│       ├── interview.py           # 面试 API (/agent/interview/*)
│       ├── rag.py                 # RAG API (/agent/rag/*)
│       └── chat.py                # 聊天 API (/agent/chat/*)
├── Dockerfile
├── requirements.txt
└── .env.example
```

### LangGraph 面试 Agent 状态图

```
START → generate_question → evaluate → decide_followup
                                          ├── followup → generate_followup → END
                                          └── end → END
```

每个节点由 LangGraph 的 StateGraph 管理，状态在节点间传递，支持：
- 题目生成（LLM 生成 + 预设题库降级）
- 6 维度评分（审题准确性/逻辑结构/内容充实度/岗位匹配度/表达规范性/应变创新）
- 条件追问（分数 < 80 时自动触发）

## 本地运行

### 1. 配置 API Key

```bash
export DEEPSEEK_API_KEY=sk-your-real-api-key
```

### 2. Docker Compose（推荐）

```bash
docker-compose up -d
```

访问：
- 前端：http://localhost
- Java 后端：http://localhost:8080/swagger-ui.html
- Agent 微服务：http://localhost:8000/docs

### 3. 手动启动

```bash
# 1) 启动 MySQL
docker run -d --name govai-mysql -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=govai \
  mysql:8.0

# 2) 初始化数据库
mysql -h localhost -u root -proot govai < database/init.sql

# 3) 启动 Java 后端
cd backend
mvn spring-boot:run

# 4) 启动 Agent 微服务
cd agent-service
pip install -r requirements.txt
cp .env.example .env  # 编辑 .env 填入 API Key
python -m app.main

# 5) 启动前端
cd frontend
npm install
npm run dev
```

## 降级策略

| 场景 | 一级方案 | 二级方案 | 三级方案 |
|------|----------|----------|----------|
| 面试出题 | Agent 微服务 (LangGraph) | DeepSeek 直调 | 预设题库 |
| 面试评分 | Agent 微服务 (LangGraph) | DeepSeek 直调 | 规则评分 |
| RAG 问答 | Agent 微服务 (LangChain) | 本地 RAG + DeepSeek | 原文片段返回 |
| 通用聊天 | Agent 微服务 (ReAct) | DeepSeek 直调 | 错误提示 |

每一级不可用时自动降级到下一级，保证服务可用。

## 答辩演示建议

1. 工作台展示系统整体功能
2. 修改个人画像 → 岗位推荐，讲解硬性过滤 + 加权评分
3. 数据分析：年度趋势和竞争预测
4. RAG 政策问答："计算机专业可以报哪些岗位？"展示来源引用
5. AI 面试：生成题目 → 提交回答 → 查看雷达图评分报告
6. 刷题错题：作答 → 解析 → 错题本
