# GovAI 项目启动指南

## 服务架构（5个服务）

| 服务 | 端口 | 技术栈 | 说明 |
|------|------|--------|------|
| MySQL | 3306 | MySQL 8.0 | 数据库 |
| Redis | 6379 | Redis 7 | 缓存 |
| Backend | 8080 | Java 17 + Spring Boot 3.2 | 业务逻辑 |
| Agent Service | 8000 | Python 3.11 + FastAPI + LangChain | AI Agent |
| Frontend | 5173 | Node.js + Vue3 + Vite | 前端界面 |

## 前置条件

- **Java 17+** — 已安装 (Temurin-17.0.19)
- **Maven** — 需要安装或使用 `mvnw`（项目自带 Maven Wrapper）
- **Python 3.11** — 路径：`C:\Users\86159\AppData\Local\Programs\Python\Python311\python.exe`
- **Node.js** — 已安装 (v24.17.0)
- **MySQL 8.0** — 已安装，root 密码 `root`，数据库 `govai`
- **Redis** — 需要安装

## 配置 API Key

在 `agent-service/.env` 文件中设置 DeepSeek API Key：

```
DEEPSEEK_API_KEY=sk-你的有效API-Key
```

> 当前已配置。如果 Key 过期，编辑此文件替换新 Key 即可。

## 快速启动（各服务依次启动）

### 1. 启动 MySQL（如未启动）

```bash
# Windows 服务方式启动（推荐）
net start MySQL80

# 或 Docker 方式
docker run -d --name govai-mysql -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=govai \
  mysql:8.0
```

### 2. 启动 Redis（如未启动）

```bash
# Docker 方式
docker run -d --name govai-redis -p 6379:6379 redis:7-alpine

# 或 Windows 直接运行 redis-server.exe
redis-server.exe
```

### 3. 启动 Java 后端

```bash
cd backend

# Windows (Maven Wrapper)
.\mvnw spring-boot:run

# 或直接使用 mvn
mvn spring-boot:run

# 指定环境变量（如需要）
set DEEPSEEK_API_KEY=sk-你的key && mvn spring-boot:run
```

后端启动成功后访问：http://localhost:8080/swagger-ui.html

### 4. 启动 Agent 微服务

```bash
cd agent-service

# 确认 .env 文件中的 API Key 已正确配置
# 然后启动：
C:\Users\86159\AppData\Local\Programs\Python\Python311\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000

# 或后台运行：
nohup C:\Users\86159\AppData\Local\Programs\Python\Python311\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000 > agent.log 2>&1 &
```

Agent 启动成功后访问：http://localhost:8000/docs

### 5. 启动前端

```bash
cd frontend
npm run dev
```

前端启动成功后访问：http://localhost:5173

## 一键启动脚本

在 Git Bash 中执行：

```bash
# 1. 启动后端
cd backend && start "Backend" mvn spring-boot:run

# 2. 启动 Agent
cd agent-service && start "Agent" C:/Users/86159/AppData/Local/Programs/Python/Python311/python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000

# 3. 启动前端
cd frontend && npm run dev
```

## 健康检查

```bash
# 后端
curl http://localhost:8080/api/health

# Agent 服务
curl http://localhost:8000/health

# 前端
curl http://localhost:5173/
```

## 2025-06-25 启动时修复的问题

1. **agent-service/app/config.py**：
   - `env_file` 从 `None` 改为 `".env"` — 使配置能从 `.env` 文件读取
   - 添加了 `internal_api_key` 字段 — `.env` 中的 `INTERNAL_API_KEY` 需要对应字段
   - 添加 `extra = "ignore"` — 忽略未定义的环境变量
   - API Key 验证从硬错误改为警告 — 允许服务先启动，API 调用时再报错

2. **agent-service/.env**：
   - 从 `.env.example` 复制创建
   - 填入有效的 DeepSeek API Key

## 常见问题

| 问题 | 解决 |
|------|------|
| Agent 启动报 API Key 错误 | 检查 `agent-service/.env` 中 Key 是否有效 |
| 后端连不上 MySQL | 确保 MySQL 服务已启动，root 密码为 `root` |
| 前端 403/跨域错误 | 确保后端在 8080 端口运行 |
| 端口被占用 | `netstat -ano \| findstr <端口号>` 查看占用进程 |
