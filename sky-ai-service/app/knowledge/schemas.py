from pydantic import BaseModel, Field
from typing import Optional
from datetime import datetime


class MenuItem(BaseModel):
    """菜品数据模型 (与 Java 后端同步)"""
    id: int
    name: str
    category_id: int
    category_name: Optional[str] = ""
    price: float
    description: Optional[str] = ""
    image: Optional[str] = ""
    status: int = 1  # 1: 起售, 0: 停售


class Policy(BaseModel):
    """配送政策数据模型"""
    id: int
    title: str
    content: str
    policy_type: str  # delivery_fee / delivery_range / working_hours
    updated_at: datetime


class FAQ(BaseModel):
    """常见问题数据模型"""
    id: int
    question: str
    answer: str
    category: str
    priority: int = 0