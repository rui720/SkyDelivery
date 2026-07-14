"""
sky-ai-service — 苍穹外卖 AI 智能客服微服务
"""
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from app.api.routes import router
from app.utils.logger import logger
from app.utils.config import settings

app = FastAPI(
    title="Sky AI Customer Service",
    description="苍穹外卖 AI 智能客服微服务 — 基于事件驱动架构的 RAG 对话系统",
    version="1.0.0",
)

# CORS 配置 — 允许 front / user-front / rider-front 跨域访问
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# 注册路由
app.include_router(router)

# 事件监听器引用 (MQ 启用后才初始化)
_listener = None


@app.on_event("startup")
async def startup():
    """服务启动"""
    logger.info("sky-ai-service 启动中...")

    if settings.mq_enabled:
        # 消息队列启用时才启动事件监听器
        from app.events.listener import EventListener
        global _listener
        _listener = EventListener()
        await _listener.start()
        logger.info("事件监听器已启动")
    else:
        logger.warning("消息队列未启用 (MQ_ENABLED=false), 跳过事件监听器。核心对话功能不受影响。")

    logger.info("sky-ai-service 启动完成 → http://%s:%d", settings.service_host, settings.service_port)


@app.on_event("shutdown")
async def shutdown():
    """服务关闭时: 清理资源"""
    global _listener
    logger.info("sky-ai-service 关闭中...")
    if _listener:
        await _listener.close()
