from pydantic import BaseModel, Field
from typing import Optional
from datetime import datetime


# ========== 聊天请求/响应 ==========

class ChatRequest(BaseModel):
    """用户聊天请求"""
    user_id: int = Field(..., description="用户 ID")
    session_id: str = Field(..., description="会话 ID")
    message: str = Field(..., min_length=1, max_length=2000, description="用户消息")
    source: str = Field(default="user-front", description="消息来源: user-front / rider-front / front")
    token: str = Field(default="", description="用户 JWT token, Agent 操作时需要")


class ChatResponse(BaseModel):
    """AI 客服回复"""
    session_id: str = Field(..., description="会话 ID")
    reply: str = Field(..., description="回复内容")
    intent: Optional[str] = Field(default=None, description="识别到的意图")
    sources: Optional[list[str]] = Field(default=None, description="知识来源引用")


# ========== 健康检查 ==========

class HealthResponse(BaseModel):
    """健康检查响应"""
    status: str = "ok"
    version: str = "1.0.0"
    timestamp: datetime = Field(default_factory=datetime.now)