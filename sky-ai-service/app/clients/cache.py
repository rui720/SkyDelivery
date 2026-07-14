"""
缓存客户端 — 封装 Redis 的增删查改操作。
"""
import json
from typing import Optional
import redis.asyncio as redis
from app.utils.config import settings
from app.utils.logger import logger


class CacheClient:
    """
    缓存客户端 (Redis):
    - get_user_data: 获取用户缓存数据
    - set_user_data: 设置用户缓存数据并设置 TTL
    - delete: 删除缓存键
    """

    def __init__(self, redis_url: str = ""):
        self.redis_url = redis_url or settings.redis_url
        self.redis_client = redis.from_url(self.redis_url, decode_responses=True)
        logger.info("缓存客户端初始化: redis=%s", self.redis_url)

    async def get_user_data(self, user_id: int) -> Optional[dict]:
        """从 Redis 获取用户数据"""
        key = f"user:{user_id}"
        logger.info("缓存查询: key=%s", key)
        try:
            data = await self.redis_client.get(key)
            if data:
                return json.loads(data)
            return None
        except Exception as e:
            logger.error("缓存查询失败: %s", e)
            return None

    async def set_user_data(self, user_id: int, data: dict, ttl: int = 3600):
        """写入用户数据到 Redis (默认 TTL 1 小时)"""
        key = f"user:{user_id}"
        logger.info("缓存写入: key=%s, ttl=%d", key, ttl)
        try:
            await self.redis_client.setex(
                key,
                ttl,
                json.dumps(data, ensure_ascii=False)
            )
        except Exception as e:
            logger.error("缓存写入失败: %s", e)

    async def delete(self, key: str):
        """删除缓存"""
        logger.info("缓存删除: key=%s", key)
        try:
            await self.redis_client.delete(key)
        except Exception as e:
            logger.error("缓存删除失败: %s", e)

    # ============================================
    # 对话历史管理 (基于 Redis List)
    # ============================================

    async def add_message(self, session_id: str, role: str, content: str, ttl: int = 1800):
        """
        添加一条对话消息到历史记录。
        role: "user" / "assistant" / "system"
        TTL 默认 30 分钟 (超时自动清理)
        """
        key = f"chat:{session_id}"
        message = json.dumps({"role": role, "content": content}, ensure_ascii=False)
        try:
            await self.redis_client.rpush(key, message)
            await self.redis_client.expire(key, ttl)
        except Exception as e:
            logger.error("对话历史写入失败: %s", e)

    async def get_history(self, session_id: str, limit: int = 10) -> list[dict]:
        """
        获取最近 limit 条对话历史。
        返回 [{"role": "user", "content": "..."}, {"role": "assistant", "content": "..."}, ...]
        """
        key = f"chat:{session_id}"
        try:
            messages = await self.redis_client.lrange(key, -limit, -1)
            return [json.loads(m) for m in messages]
        except Exception as e:
            logger.error("对话历史读取失败: %s", e)
            return []

    async def clear_history(self, session_id: str):
        """清空对话历史"""
        key = f"chat:{session_id}"
        try:
            await self.redis_client.delete(key)
        except Exception as e:
            logger.error("对话历史清理失败: %s", e)

    async def close(self):
        """关闭 Redis 连接"""
        await self.redis_client.close()
        logger.info("Redis 连接已关闭")
