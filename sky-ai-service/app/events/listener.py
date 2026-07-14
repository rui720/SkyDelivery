"""
事件监听器 — 通过消息队列（Kafka/RabbitMQ）监听 Java 后端推送的业务事件。
"""
import json
from app.clients.message_queue import MessageQueueClient
from app.events.handlers import EventHandler
from app.utils.logger import logger


class EventListener:
    """
    消息队列监听器:
    - 监听管理端发起的菜品/政策/优惠等变更事件 -> 更新 RAG 知识库
    - 监听订单状态变更事件 -> 更新 Redis 用户缓存, 触发主动提醒
    """

    TOPICS = [
        "order.status.changed",     # 订单状态变更
        "knowledge.menu.updated",   # 菜单更新
        "knowledge.policy.updated", # 政策更新
        "knowledge.faq.updated",    # FAQ 更新
        "rider.delivery.alert",     # 配送异常
    ]

    def __init__(self):
        self.mq_client = MessageQueueClient()
        self.handler = EventHandler()

    async def start(self):
        """启动监听 — 订阅所有业务 Topic"""
        logger.info("事件监听器启动, 订阅 topics: %s", self.TOPICS)
        for topic in self.TOPICS:
            await self.mq_client.subscribe(topic, self._on_message)

    async def close(self):
        """关闭监听器 — 释放 MQ 连接"""
        logger.info("事件监听器关闭中...")
        await self.mq_client.close()

    async def _on_message(self, topic: str, raw: bytes):
        """收到消息后的回调分发"""
        try:
            event = json.loads(raw.decode("utf-8"))
            logger.info("收到事件: topic=%s, event_type=%s", topic, event.get("type"))
            await self.handler.handle(topic, event)
        except Exception as e:
            logger.error("事件处理失败: topic=%s, error=%s", topic, e, exc_info=True)