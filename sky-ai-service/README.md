# sky-ai-service — 苍穹外卖 AI 智能客服微服务

基于事件驱动架构的 AI 智能客服系统，为苍穹外卖提供智能对话、知识检索、主动提醒等能力。

## 系统架构

```
用户端 (front / user-front / rider-front)
        │
        ▼ HTTP/WebSocket
┌─────────────────┐
│   FastAPI 服务   │  ← sky-ai-service
│  (Python AI层)   │
└────────┬────────┘
         │ 事件驱动
         ▼
┌─────────────────┐
│  消息队列(MQ)    │  ← Kafka / RabbitMQ
└────────┬────────┘
         │
┌────────▼────────┐
│  Java 后端服务   │  ← sky-take-out (rear-end)
│  (核心业务层)    │
└─────────────────┘
```

## 分层说明

| 层级 | 模块 | 职责 |
|------|------|------|
| API 层 | `app/api/` | HTTP 接口: 聊天、健康检查 |
| 编排层 | `app/core/` | 意图识别 → 路由分发 → 结果组装 |
| RAG 层 | `app/rag/` | 向量检索 + 提示词工程 |
| 事件层 | `app/events/` | MQ 监听 → 事件分发 |
| 知识层 | `app/knowledge/` | 知识库增量更新 |
| 主动层 | `app/proactive/` | 催付、评价提醒、异常告警 |
| 客户端 | `app/clients/` | MQ / 向量库 / 缓存 / LLM / 后端 API |

## 快速启动

```bash
# 安装依赖
pip install -r requirements.txt

# 启动服务
uvicorn app.main:app --reload --port 8000

# 访问 API 文档
# http://localhost:8000/docs
```

## 初始化知识库

```bash
python scripts/init_knowledge_base.py
```

## 环境变量

参考 `.env` 文件配置 LLM API Key、消息队列地址、数据库地址等。

## Docker 部署

```bash
docker build -t sky-ai-service .
docker run -p 8000:8000 --env-file .env sky-ai-service
```