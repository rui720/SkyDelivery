"""
事件发布测试脚本 — 模拟 Java 后端向消息队列发送事件消息。
"""
import asyncio
import json
from app.clients.message_queue import MessageQueueClient


async def send_test_events():
    mq = MessageQueueClient()

    # 模拟: 订单状态变更
    await mq.publish("order.status.changed", {
        "type": "order_status_changed",
        "data": {
            "user_id": 1001,
            "order_id": 88888,
            "status": "delivered",
        }
    })

    # 模拟: 菜单更新
    await mq.publish("knowledge.menu.updated", {
        "type": "knowledge_updated",
        "data": {
            "action": "update",
            "entity_type": "menu",
            "entity_id": 42,
            "content": {
                "text": "鱼香肉丝盖浇饭，¥22.00，含肉丝、木耳、胡萝卜、青椒",
                "metadata": {"price": 22.0, "category": "盖浇饭"},
            },
        }
    })

    # 模拟: 配送异常
    await mq.publish("rider.delivery.alert", {
        "type": "rider_alert",
        "data": {
            "order_id": 88888,
            "rider_id": 201,
            "reason": "骑手停留超时",
        }
    })

    print("测试事件已发送完毕")


if __name__ == "__main__":
    asyncio.run(send_test_events())