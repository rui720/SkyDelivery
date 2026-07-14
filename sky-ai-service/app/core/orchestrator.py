from app.core.intent_classifier import classify_intent_llm, classify_intent, IntentType, AGENT_INTENTS
from app.core.recommender import Recommender
from app.core.agent import Agent
from app.core.tools import ToolExecutor
from app.rag.retriever import Retriever
from app.rag.prompt_manager import PromptManager
from app.clients.llm import LLMClient
from app.clients.cache import CacheClient
from app.clients.java_backend import JavaBackendClient
from app.utils.logger import logger


class Orchestrator:
    """
    主流程编排器：
    1. 接收用户消息 + token
    2. 意图识别 (LLM 驱动)
    3. Agent 操作 / RAG 检索 / 推荐 / 闲聊
    4. 对话记忆 (Redis 存储历史)
    5. 调用 LLM → 返回结果
    """

    def __init__(self):
        self.retriever = Retriever()
        self.prompt_manager = PromptManager()
        self.llm_client = LLMClient()
        self.cache_client = CacheClient()
        self.java_backend = JavaBackendClient()
        self.recommender = Recommender()
        # Agent 初始化
        tool_executor = ToolExecutor(self.java_backend)
        self.agent = Agent(self.llm_client, tool_executor)

#常规处理
    async def process(
        self, user_id: int, session_id: str, message: str, source: str,
        token: str = "",
    ) -> dict:
        # 1. 意图识别 (LLM 驱动, 失败降级为关键词)
        intent = await classify_intent_llm(message, self.llm_client)
        logger.info(f"意图识别结果: {intent.value}, user_id={user_id}")

        # 2. 获取对话历史 (多轮对话记忆)
        history = await self.cache_client.get_history(session_id, limit=10)

        # 3. 根据意图分发
        # Agent 操作类意图 → 交给 Agent 处理 (Function Calling)
        if intent in AGENT_INTENTS:
            # Agent 限流: 同一用户每分钟最多 5 次操作
            rate_key = f"agent_rate:{user_id}"
            try:
                count = await self.cache_client.redis_client.incr(rate_key)
                if count == 1:
                    await self.cache_client.redis_client.expire(rate_key, 60)
                if count > 5:
                    logger.warning(f"Agent 限流: user_id={user_id}, count={count}")
                    answer = "您的操作过于频繁，请稍后再试（每分钟最多5次操作）。"
                    await self.cache_client.add_message(session_id, "user", message)
                    await self.cache_client.add_message(session_id, "assistant", answer)
                    return {"answer": answer, "intent": intent.value, "sources": ["rate_limit"]}
            except Exception as e:
                logger.error(f"限流检查失败: {e}")

            logger.info(f"触发 Agent: intent={intent.value}")
            answer = await self.agent.run(
                user_id=user_id,
                session_id=session_id,
                message=message,
                token=token,
                history=history,
            )
            # 保存对话历史
            await self.cache_client.add_message(session_id, "user", message)
            await self.cache_client.add_message(session_id, "assistant", answer)
            return {
                "answer": answer,
                "intent": intent.value,
                "sources": ["agent"],
            }

        # 查询/咨询类意图 → RAG + LLM (带对话历史)
        context = await self._retrieve_context(intent, user_id, message)

        prompt = self.prompt_manager.build_prompt(
            intent=intent,
            user_message=message,
            context=context,
            source=source,
            history=history,
        )

        answer = await self.llm_client.chat(
            session_id=session_id,
            prompt=prompt,
        )

        # 保存对话历史
        await self.cache_client.add_message(session_id, "user", message)
        await self.cache_client.add_message(session_id, "assistant", answer)

        return {
            "answer": answer,
            "intent": intent.value,
            "sources": context.get("sources", []),
        }

#流式处理
    async def process_stream(
        self, user_id: int, session_id: str, message: str, source: str,
        token: str = "",
    ):
        """
        流式处理 — 逐字 yield 返回 LLM 内容 (SSE)。
        Agent 操作类意图不支持流式, 会一次性返回完整回复。
        """
        # 意图识别
        intent = await classify_intent_llm(message, self.llm_client)
        logger.info(f"流式意图: {intent.value}, user_id={user_id}")

        # Agent 操作不支持流式
        if intent in AGENT_INTENTS:
            answer = await self.agent.run(
                user_id=user_id, session_id=session_id, message=message, token=token,
            )
            await self.cache_client.add_message(session_id, "user", message)
            await self.cache_client.add_message(session_id, "assistant", answer)
            yield answer
            return

        # 查询/咨询类 → 流式输出
        history = await self.cache_client.get_history(session_id, limit=10)
        context = await self._retrieve_context(intent, user_id, message)
        prompt = self.prompt_manager.build_prompt(
            intent=intent, user_message=message, context=context, source=source, history=history,
        )

        full_answer = ""
        async for chunk in self.llm_client.stream_chat(prompt):
            full_answer += chunk
            yield chunk

        # 保存对话历史
        await self.cache_client.add_message(session_id, "user", message)
        await self.cache_client.add_message(session_id, "assistant", full_answer)
#上下文检索
    async def _retrieve_context(
        self, intent: IntentType, user_id: int, message: str
    ) -> dict:
        """根据意图类型检索上下文 (查询/咨询类意图)"""
        context: dict = {"sources": []}

        if intent == IntentType.PERSONAL_ORDER:
            user_data = await self.cache_client.get_user_data(user_id)
            if user_data:
                context["user_data"] = user_data
                context["sources"].append("cache")
            else:
                user_data = await self.java_backend.fetch_user_info(user_id)
                context["user_data"] = user_data
                context["sources"].append("java_backend")

        elif intent in (IntentType.MENU_QUERY, IntentType.POLICY_QUERY, IntentType.FAQ_QUERY):
            docs = await self.retriever.search(message, top_k=3)
            context["knowledge"] = docs
            context["sources"].append("rag")

        elif intent == IntentType.RECOMMENDATION:
            recommendations = await self.recommender.recommend(user_id)
            context["recommendations"] = recommendations
            context["sources"].append("recommendation")

        elif intent == IntentType.COMPLAINT:
            user_data = await self.cache_client.get_user_data(user_id)
            if user_data:
                context["user_data"] = user_data
            docs = await self.retriever.search("售后 退款 投诉", top_k=2)
            context["knowledge"] = docs
            context["sources"].extend(["cache", "rag"])

        return context
