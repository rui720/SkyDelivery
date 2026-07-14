"""
主动任务: 催付、评价提醒服务。
监听订单事件，在合适的时机向用户推送提醒。
"""
from app.clients.message_queue import MessageQueueClient
from app.utils.logger import logger


class ReminderService:
    """
    提醒服务:
    - 催付: 用户下单后未支付超过 15 分钟, 推送催付提醒
    - 评价: 订单送达后 1 小时, 推送评价邀请
    """

    def __init__(self):
        self.mq_client = MessageQueueClient()

    async def send_payment_reminder(self, order_id: int, user_id: int):
        """发送催付提醒"""
        message = {
            "type": "payment_reminder",
            "user_id": user_id,
            "order_id": order_id,
            "content": f"您的外卖订单 #{order_id} 还未支付，请及时付款以免订单取消~",
        }
        await self.mq_client.publish("notification.user", message)
        logger.info("催付提醒已发送: order_id=%s, user_id=%s", order_id, user_id)

    async def send_review_invitation(self, order_id: int, user_id: int):
        """发送评价邀请"""
        message = {
            "type": "review_invitation",
            "user_id": user_id,
            "order_id": order_id,
            "content": f"您的外卖订单 #{order_id} 已送达，给个评价吧~",
        }
        await self.mq_client.publish("notification.user", message)
        logger.info("评价邀请已发送: order_id=%s, user_id=%s", order_id, user_id)