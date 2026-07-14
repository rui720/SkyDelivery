"""
事件处理器 — 根据事件类型将数据分发到知识库更新器或缓存更新器。
"""
from app.knowledge.updater import KnowledgeUpdater
from app.clients.cache import CacheClient
from app.clients.java_backend import JavaBackendClient
from app.utils.logger import logger


class EventHandler:
    """
    事件处理器:
    - "knowledge.*" 事件 -> KnowledgeUpdater (更新 Chroma 向量库)
    - "order.*" 事件 -> CacheClient (更新 Redis 用户缓存)
    - "rider.*" 事件 -> 触发主动告警
    """

    def __init__(self):
        self.knowledge_updater = KnowledgeUpdater()
        self.cache_client = CacheClient()
        self.java_backend = JavaBackendClient()

    async def handle(self, topic: str, event: dict):
        event_type = event.get("type", "")
        data = event.get("data", {})

        if topic.startswith("knowledge."):
            await self._handle_knowledge_event(topic, data)

        elif topic.startswith("order."):
            await self._handle_order_event(topic, data)

        elif topic.startswith("rider."):
            await self._handle_rider_event(topic, data)

        else:
            logger.warning("未知事件主题: %s", topic)

    async def _handle_knowledge_event(self, topic: str, data: dict):
        """知识库变更事件"""
        action = data.get("action")  # create / update / delete
        entity_type = data.get("entity_type")  # menu / policy / faq
        entity_id = data.get("entity_id")
        content = data.get("content")

        if action == "create" or action == "update":
            await self.knowledge_updater.upsert(entity_type, entity_id, content)
        elif action == "delete":
            await self.knowledge_updater.delete(entity_type, entity_id)

        logger.info("知识库已更新: topic=%s, action=%s, entity=%s", topic, action, entity_type)

    async def _handle_order_event(self, topic: str, data: dict):
        """订单状态变更事件 — 刷新 Redis 缓存"""
        user_id = data.get("userId") or data.get("user_id")
        if user_id:
            user_data = await self.java_backend.fetch_user_info(user_id)
            await self.cache_client.set_user_data(user_id, user_data)
            logger.info("用户缓存已刷新: user_id=%s", user_id)

    async def _handle_rider_event(self, topic: str, data: dict):
        """骑手配送异常事件 — 记录日志待后续告警"""
        logger.warning("配送异常事件: %s", data)