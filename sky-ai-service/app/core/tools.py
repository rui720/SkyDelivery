"""
Agent 工具定义模块 — DeepSeek Function Calling 工具列表 + 工具执行器。

每个工具包含:
1. JSON Schema 定义 (name/description/parameters) — 传给 DeepSeek 的 tools 参数
2. 执行逻辑 — 由 ToolExecutor 分发到 JavaBackendClient 对应方法

注意: token (用户 JWT) 由系统从会话注入, 不暴露给 LLM,
因此不出现在工具参数 schema 中, 而是在 ToolExecutor.execute() 调用时传入。
"""
import json
from app.clients.java_backend import JavaBackendClient
from app.utils.logger import logger


# ============================================
# DeepSeek Function Calling 工具列表 (12个)
# 格式遵循 OpenAI 兼容的 Function Calling 规范
# ============================================
AGENT_TOOLS = [
    # 1. 搜索菜品
    {
        "type": "function",
        "function": {
            "name": "search_dishes",
            "description": "按名称搜索菜品，返回菜品列表(含ID、名称、价格、描述)",
            "parameters": {
                "type": "object",
                "properties": {
                    "keyword": {
                        "type": "string",
                        "description": "菜品名称关键词，如'麻辣香锅'"
                    }
                },
                "required": ["keyword"]
            }
        }
    },
    # 2. 查询购物车
    {
        "type": "function",
        "function": {
            "name": "get_cart_list",
            "description": "查询当前用户的购物车商品列表",
            "parameters": {
                "type": "object",
                "properties": {},
                "required": []
            }
        }
    },
    # 3. 加购物车
    {
        "type": "function",
        "function": {
            "name": "add_to_cart",
            "description": "将指定菜品加入购物车",
            "parameters": {
                "type": "object",
                "properties": {
                    "dish_id": {
                        "type": "integer",
                        "description": "菜品ID"
                    },
                    "number": {
                        "type": "integer",
                        "description": "添加数量, 默认为1"
                    }
                },
                "required": ["dish_id", "number"]
            }
        }
    },
    # 4. 清空购物车
    {
        "type": "function",
        "function": {
            "name": "clear_cart",
            "description": "清空当前用户的购物车所有商品",
            "parameters": {
                "type": "object",
                "properties": {},
                "required": []
            }
        }
    },
    # 5. 查询订单列表
    {
        "type": "function",
        "function": {
            "name": "get_order_list",
            "description": "查询用户的订单列表, 可按状态筛选。状态码: 1=待付款, 2=待接单, 3=已接单, 4=派送中, 5=已完成, 6=已取消",
            "parameters": {
                "type": "object",
                "properties": {
                    "status": {
                        "type": "integer",
                        "description": "订单状态码 (1=待付款, 2=待接单, 3=已接单, 4=派送中, 5=已完成, 6=已取消)。不传则查询全部"
                    }
                },
                "required": []
            }
        }
    },
    # 6. 查询订单详情
    {
        "type": "function",
        "function": {
            "name": "get_order_detail",
            "description": "根据订单ID查询订单详情(含商品明细、金额、状态、地址等)",
            "parameters": {
                "type": "object",
                "properties": {
                    "order_id": {
                        "type": "integer",
                        "description": "订单ID"
                    }
                },
                "required": ["order_id"]
            }
        }
    },
    # 7. 提交订单
    {
        "type": "function",
        "function": {
            "name": "submit_order",
            "description": "提交订单(下单), 需要提供收货地址、支付方式和商品列表",
            "parameters": {
                "type": "object",
                "properties": {
                    "address_book_id": {
                        "type": "integer",
                        "description": "收货地址ID"
                    },
                    "pay_method": {
                        "type": "integer",
                        "description": "支付方式: 1=微信支付, 2=支付宝"
                    },
                    "items": {
                        "type": "array",
                        "description": "订单商品列表",
                        "items": {
                            "type": "object",
                            "properties": {
                                "dishId": {"type": "integer", "description": "菜品ID"},
                                "number": {"type": "integer", "description": "购买数量"},
                                "amount": {"type": "number", "description": "单项金额(单价*数量)"},
                                "name": {"type": "string", "description": "菜品名称"},
                                "image": {"type": "string", "description": "菜品图片URL"}
                            },
                            "required": ["dishId", "number", "amount", "name"]
                        }
                    },
                    "remark": {
                        "type": "string",
                        "description": "订单备注, 如'少放辣'"
                    },
                    "amount": {
                        "type": "number",
                        "description": "订单总金额"
                    }
                },
                "required": ["address_book_id", "pay_method", "items", "amount"]
            }
        }
    },
    # 8. 取消订单
    {
        "type": "function",
        "function": {
            "name": "cancel_order",
            "description": "取消指定订单",
            "parameters": {
                "type": "object",
                "properties": {
                    "order_id": {
                        "type": "integer",
                        "description": "要取消的订单ID"
                    }
                },
                "required": ["order_id"]
            }
        }
    },
    # 9. 申请退款
    {
        "type": "function",
        "function": {
            "name": "apply_refund",
            "description": "对指定订单申请退款, 需提供退款原因",
            "parameters": {
                "type": "object",
                "properties": {
                    "order_id": {
                        "type": "integer",
                        "description": "要退款的订单ID"
                    },
                    "reason": {
                        "type": "string",
                        "description": "退款原因, 如'菜品不新鲜'"
                    }
                },
                "required": ["order_id", "reason"]
            }
        }
    },
    # 10. 提交评价
    {
        "type": "function",
        "function": {
            "name": "submit_review",
            "description": "对已完成订单提交评价",
            "parameters": {
                "type": "object",
                "properties": {
                    "order_id": {
                        "type": "integer",
                        "description": "订单ID"
                    },
                    "rating": {
                        "type": "integer",
                        "description": "评分 (1-5分, 5分为满分)"
                    },
                    "content": {
                        "type": "string",
                        "description": "评价内容"
                    }
                },
                "required": ["order_id", "rating", "content"]
            }
        }
    },
    # 11. 查询默认地址
    {
        "type": "function",
        "function": {
            "name": "get_default_address",
            "description": "查询当前用户的默认收货地址",
            "parameters": {
                "type": "object",
                "properties": {},
                "required": []
            }
        }
    },
    # 12. 查询骑手实时位置
    {
        "type": "function",
        "function": {
            "name": "get_rider_location",
            "description": "查询订单对应的骑手实时位置(经纬度、距离、预计送达时间)",
            "parameters": {
                "type": "object",
                "properties": {
                    "order_id": {
                        "type": "integer",
                        "description": "订单ID"
                    }
                },
                "required": ["order_id"]
            }
        }
    },
]


class ToolExecutor:
    """
    工具执行器: 根据 LLM 返回的工具名和参数, 调用 JavaBackendClient 对应方法。
    所有方法都需要传 token (用户 JWT), 由系统从会话上下文注入。
    """

    def __init__(self, java_backend: JavaBackendClient):
        self.java_backend = java_backend

    async def execute(self, tool_name: str, arguments: dict, token: str) -> str:
        """
        执行工具调用, 返回结果 JSON 字符串。

        Args:
            tool_name: 工具名称 (对应 AGENT_TOOLS 中的 function.name)
            arguments: LLM 解析出的参数字典 (不含 token)
            token: 用户 JWT token, 由系统注入

        Returns:
            工具执行结果的 JSON 字符串
        """
        logger.info("工具执行: %s, 参数=%s", tool_name, arguments)
        try:
            result = await self._dispatch(tool_name, arguments, token)
            return json.dumps(result, ensure_ascii=False, default=str)
        except Exception as e:
            logger.error("工具执行异常: %s, 错误=%s", tool_name, e)
            return json.dumps(
                {"code": 500, "msg": f"工具执行失败: {str(e)}"},
                ensure_ascii=False,
            )

    async def _dispatch(self, tool_name: str, arguments: dict, token: str):
        """根据工具名分发到对应的 JavaBackendClient 方法"""
        if tool_name == "search_dishes":
            # 1. 搜索菜品
            return await self.java_backend.search_dishes(
                keyword=arguments["keyword"],
                token=token,
            )

        elif tool_name == "get_cart_list":
            # 2. 查询购物车
            return await self.java_backend.get_cart_list(token=token)

        elif tool_name == "add_to_cart":
            # 3. 加购物车
            return await self.java_backend.add_to_cart(
                dish_id=arguments["dish_id"],
                number=arguments.get("number", 1),
                token=token,
            )

        elif tool_name == "clear_cart":
            # 4. 清空购物车
            return await self.java_backend.clear_cart(token=token)

        elif tool_name == "get_order_list":
            # 5. 查询订单列表
            return await self.java_backend.get_order_list(
                token=token,
                status=arguments.get("status"),
            )

        elif tool_name == "get_order_detail":
            # 6. 查询订单详情
            return await self.java_backend.get_order_detail(
                order_id=arguments["order_id"],
                token=token,
            )

        elif tool_name == "submit_order":
            # 7. 提交订单
            return await self.java_backend.submit_order(
                address_book_id=arguments["address_book_id"],
                pay_method=arguments["pay_method"],
                items=arguments["items"],
                token=token,
                remark=arguments.get("remark", ""),
                amount=arguments.get("amount", 0),
            )

        elif tool_name == "cancel_order":
            # 8. 取消订单
            return await self.java_backend.cancel_order(
                order_id=arguments["order_id"],
                token=token,
            )

        elif tool_name == "apply_refund":
            # 9. 申请退款
            return await self.java_backend.apply_refund(
                order_id=arguments["order_id"],
                reason=arguments["reason"],
                token=token,
            )

        elif tool_name == "submit_review":
            # 10. 提交评价
            return await self.java_backend.submit_review(
                order_id=arguments["order_id"],
                rating=arguments["rating"],
                content=arguments["content"],
                token=token,
            )

        elif tool_name == "get_default_address":
            # 11. 查询默认地址
            return await self.java_backend.get_default_address(token=token)

        elif tool_name == "get_rider_location":
            # 12. 查询骑手实时位置
            return await self.java_backend.get_rider_location(
                order_id=arguments["order_id"],
                token=token,
            )

        else:
            # 未知工具
            logger.warning("未知工具: %s", tool_name)
            return {"code": 404, "msg": f"未知工具: {tool_name}"}
