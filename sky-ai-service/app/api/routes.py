from fastapi import APIRouter, HTTPException
from fastapi.responses import StreamingResponse
import json
from app.api.schemas import ChatRequest, ChatResponse, HealthResponse
from app.core.orchestrator import Orchestrator
from app.core.admin_agent import AdminAgent
from app.core.admin_tools import AdminToolExecutor
from app.clients.llm import LLMClient
from app.clients.java_backend import JavaBackendClient
from app.clients.cache import CacheClient
from app.utils.logger import logger

router = APIRouter()

# 用户端编排器
orchestrator = Orchestrator()

# 管理端 Agent
_llm_client = LLMClient()
_java_backend = JavaBackendClient()
_admin_tool_executor = AdminToolExecutor(_java_backend)
_admin_cache = CacheClient()
admin_agent = AdminAgent(_llm_client, _admin_tool_executor)


@router.get("/health", response_model=HealthResponse, tags=["系统"])
async def health_check():
    """健康检查接口"""
    return HealthResponse()


@router.post("/api/chat", response_model=ChatResponse, tags=["客服"])
async def chat(request: ChatRequest):
    """用户聊天接口 - 处理用户消息并返回 AI 回复"""
    logger.info(f"收到聊天请求: user_id={request.user_id}, session_id={request.session_id}")
    try:
        reply = await orchestrator.process(
            user_id=request.user_id,
            session_id=request.session_id,
            message=request.message,
            source=request.source,
            token=request.token,
        )
        return ChatResponse(
            session_id=request.session_id,
            reply=reply["answer"],
            intent=reply.get("intent"),
            sources=reply.get("sources"),
        )
    except Exception as e:
        logger.error(f"聊天处理失败: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail="抱歉，服务暂时繁忙，请稍后再试。")


@router.post("/api/chat/stream", tags=["客服"])
async def chat_stream(request: ChatRequest):
    """
    流式聊天接口 (SSE) — 逐字返回 LLM 生成内容。
    适用于查询/咨询类意图, Agent 操作类意图会返回完整回复。
    首字响应 < 500ms, 大幅提升用户体感。
    """
    logger.info(f"收到流式聊天请求: user_id={request.user_id}, session_id={request.session_id}")

    async def event_generator():
        try:
            async for chunk in orchestrator.process_stream(
                user_id=request.user_id,
                session_id=request.session_id,
                message=request.message,
                source=request.source,
                token=request.token,
            ):
                # SSE 格式: data: {json}\n\n
                yield f"data: {json.dumps({'content': chunk}, ensure_ascii=False)}\n\n"
            yield f"data: {json.dumps({'done': True}, ensure_ascii=False)}\n\n"
        except Exception as e:
            logger.error(f"流式聊天失败: {e}", exc_info=True)
            yield f"data: {json.dumps({'error': str(e)}, ensure_ascii=False)}\n\n"

    return StreamingResponse(
        event_generator(),
        media_type="text/event-stream",
        headers={"Cache-Control": "no-cache", "Connection": "keep-alive"},
    )


# ============================================
# 管理端 AI 助手接口
# ============================================

async def _check_admin_rate_limit(admin_id: int) -> bool:
    """管理端限流: 每分钟20次 (管理员是可信用户，额度比用户端高)"""
    rate_key = f"admin_rate:{admin_id}"
    count = await _admin_cache.redis_client.incr(rate_key)
    if count == 1:
        await _admin_cache.redis_client.expire(rate_key, 60)
    return count <= 20


@router.post("/api/admin/chat", response_model=ChatResponse, tags=["管理端AI助手"])
async def admin_chat(request: ChatRequest):
    """
    管理端 AI 助手接口 — 帮助员工查询经营数据、统计分析、生成报表。
    需要管理端 admin JWT token (通过 request.token 传入)。
    """
    logger.info(f"管理端AI请求: admin_id={request.user_id}, session_id={request.session_id}")

    # 限流检查
    if not await _check_admin_rate_limit(request.user_id):
        raise HTTPException(status_code=429, detail="请求过于频繁，请稍后再试。")

    try:
        # 获取对话历史，作为messages数组传递给Agent
        history = await _admin_cache.get_history(request.session_id, limit=10)

        answer = await admin_agent.run(
            admin_id=request.user_id,
            session_id=request.session_id,
            message=request.message,
            token=request.token,
            history=history,
        )

        # 保存对话历史
        await _admin_cache.add_message(request.session_id, "user", request.message)
        await _admin_cache.add_message(request.session_id, "assistant", answer)

        return ChatResponse(
            session_id=request.session_id,
            reply=answer,
            intent="admin_query",
            sources=["admin_agent"],
        )
    except Exception as e:
        logger.error(f"管理端AI处理失败: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail="AI助手暂时繁忙，请稍后再试。")


@router.post("/api/admin/chat/stream", tags=["管理端AI助手"])
async def admin_chat_stream(request: ChatRequest):
    """
    管理端 AI 流式接口 (SSE) — 工具调用完成后，最终回复逐字返回。
    适用于数据分析类查询，提升首字响应体验。
    """
    logger.info(f"管理端AI流式请求: admin_id={request.user_id}, session_id={request.session_id}")

    async def event_generator():
        # 限流检查
        if not await _check_admin_rate_limit(request.user_id):
            yield f"data: {json.dumps({'error': '请求过于频繁，请稍后再试。'}, ensure_ascii=False)}\n\n"
            return
        try:
            # 获取对话历史，作为messages数组传递给Agent
            history = await _admin_cache.get_history(request.session_id, limit=10)

            full_answer = ""
            async for chunk in admin_agent.run_stream(
                admin_id=request.user_id,
                session_id=request.session_id,
                message=request.message,
                token=request.token,
                history=history,
            ):
                full_answer += chunk
                yield f"data: {json.dumps({'content': chunk}, ensure_ascii=False)}\n\n"

            yield f"data: {json.dumps({'done': True}, ensure_ascii=False)}\n\n"

            # 保存对话历史
            await _admin_cache.add_message(request.session_id, "user", request.message)
            await _admin_cache.add_message(request.session_id, "assistant", full_answer)
        except Exception as e:
            logger.error(f"管理端AI流式失败: {e}", exc_info=True)
            yield f"data: {json.dumps({'error': str(e)}, ensure_ascii=False)}\n\n"

    return StreamingResponse(
        event_generator(),
        media_type="text/event-stream",
        headers={"Cache-Control": "no-cache", "Connection": "keep-alive"},
    )
