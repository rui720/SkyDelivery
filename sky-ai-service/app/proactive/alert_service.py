"""
主动任务: 配送超时、异常告警服务。
监听骑手配送事件，发现异常时触发告警。
"""
from app.clients.message_queue import MessageQueueClient
from app.utils.logger import logger


class AlertService:
    """
    告警服务:
    - 配送超时: 预计送达时间已过但未完成配送
    - 配送异常: 骑手长时间未移动 / 订单异常取消
    """

    def __init__(self):
        self.mq_client = MessageQueueClient()

    async def trigger_delivery_timeout_alert(self, order_id: int, rider_id: int):
        """配送超时告警"""
        logger.warning("配送超时告警: order_id=%s, rider_id=%s", order_id, rider_id)
        message = {
            "type": "delivery_timeout",
            "order_id": order_id,
            "rider_id": rider_id,
            "severity": "warning",
        }
        await self.mq_client.publish("alert.admin", message)

    async def trigger_abnormal_alert(self, order_id: int, reason: str):
        """配送异常告警"""
        logger.error("配送异常告警: order_id=%s, reason=%s", order_id, reason)
        message = {
            "type": "delivery_abnormal",
            "order_id": order_id,
            "reason": reason,
            "severity": "critical",
        }
        await self.mq_client.publish("alert.admin", message)