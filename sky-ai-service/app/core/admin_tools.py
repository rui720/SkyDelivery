"""
管理端 Agent 工具定义 — DeepSeek Function Calling 工具列表 + 执行器。

面向管理端员工的 AI 助手工具，用于查询经营数据、统计信息、生成 Excel 导出链接。
所有工具调用使用管理端 admin JWT token (由系统注入，不暴露给 LLM)。
"""
import json
from app.clients.java_backend import JavaBackendClient
from app.utils.logger import logger


# ============================================
# 管理端 Function Calling 工具列表 (8个)
# ============================================
ADMIN_TOOLS = [
    # 1. 经营统计
    {
        "type": "function",
        "function": {
            "name": "get_dashboard_stats",
            "description": "获取经营核心统计数据，包含今日营业额、订单数、好评率、用户数等关键指标",
            "parameters": {
                "type": "object",
                "properties": {},
                "required": []
            }
        }
    },
    # 2. 订单趋势
    {
        "type": "function",
        "function": {
            "name": "get_order_trend",
            "description": "查询近N天的订单数量趋势，用于分析订单走势",
            "parameters": {
                "type": "object",
                "properties": {
                    "days": {
                        "type": "integer",
                        "description": "查询近几天的趋势，默认7天"
                    }
                },
                "required": []
            }
        }
    },
    # 3. 订单状态分布
    {
        "type": "function",
        "function": {
            "name": "get_order_status",
            "description": "获取当前各状态订单数量分布(待付款/待接单/已接单/派送中/已完成/已取消)",
            "parameters": {
                "type": "object",
                "properties": {},
                "required": []
            }
        }
    },
    # 4. 菜品销量排名
    {
        "type": "function",
        "function": {
            "name": "get_dish_ranking",
            "description": "获取菜品销量排行榜，了解哪些菜品卖得最好",
            "parameters": {
                "type": "object",
                "properties": {},
                "required": []
            }
        }
    },
    # 5. 差评菜品排名
    {
        "type": "function",
        "function": {
            "name": "get_bad_dish_ranking",
            "description": "获取差评最多的菜品排名，用于排查菜品质量问题",
            "parameters": {
                "type": "object",
                "properties": {
                    "top": {
                        "type": "integer",
                        "description": "返回前N条，默认10"
                    }
                },
                "required": []
            }
        }
    },
    # 6. 告警数据
    {
        "type": "function",
        "function": {
            "name": "get_alert_data",
            "description": "获取运营告警数据，包含待接单数、待退款数、催单数等需要立即处理的事项",
            "parameters": {
                "type": "object",
                "properties": {},
                "required": []
            }
        }
    },
    # 7. 运营效率
    {
        "type": "function",
        "function": {
            "name": "get_efficiency",
            "description": "获取运营效率数据，包含平均出餐时间、平均配送时间、超时率等",
            "parameters": {
                "type": "object",
                "properties": {},
                "required": []
            }
        }
    },
    # 8. 数据统计
    {
        "type": "function",
        "function": {
            "name": "get_statistics",
            "description": "按日期范围/分类/关键词查询详细的销售统计数据，支持单品和区间统计",
            "parameters": {
                "type": "object",
                "properties": {
                    "mode": {
                        "type": "string",
                        "description": "统计模式: single=按日统计, range=区间汇总, category=按分类统计",
                        "enum": ["single", "range", "category"]
                    },
                    "start_date": {
                        "type": "string",
                        "description": "开始日期，格式 yyyy-MM-dd，如 2025-01-01"
                    },
                    "end_date": {
                        "type": "string",
                        "description": "结束日期，格式 yyyy-MM-dd，如 2025-01-31"
                    },
                    "keyword": {
                        "type": "string",
                        "description": "菜品名称关键词，用于筛选特定菜品"
                    }
                },
                "required": []
            }
        }
    },
    # 9. Excel导出
    {
        "type": "function",
        "function": {
            "name": "export_excel",
            "description": "生成Excel导出下载链接，支持导出员工数据、骑手数据、订单记录。返回一个URL，用户点击即可下载",
            "parameters": {
                "type": "object",
                "properties": {
                    "export_type": {
                        "type": "string",
                        "description": "导出类型: employees=员工数据, riders=骑手数据, orders=订单记录",
                        "enum": ["employees", "riders", "orders"]
                    }
                },
                "required": ["export_type"]
            }
        }
    },
]


class AdminToolExecutor:
    """
    管理端工具执行器: 根据 LLM 返回的工具名和参数，调用 JavaBackendClient 管理端方法。
    所有方法需要 admin token (由系统从会话上下文注入)。
    """

    def __init__(self, java_backend: JavaBackendClient):
        self.java_backend = java_backend

    async def execute(self, tool_name: str, arguments: dict, token: str) -> str:
        """执行工具调用，返回结果 JSON 字符串"""
        logger.info("管理端工具执行: %s, 参数=%s", tool_name, arguments)
        try:
            result = await self._dispatch(tool_name, arguments, token)
            return json.dumps(result, ensure_ascii=False, default=str)
        except Exception as e:
            logger.error("管理端工具执行异常: %s, 错误=%s", tool_name, e)
            return json.dumps(
                {"code": 500, "msg": f"工具执行失败: {str(e)}"},
                ensure_ascii=False,
            )

    async def _dispatch(self, tool_name: str, arguments: dict, token: str):
        """根据工具名分发到对应的 JavaBackendClient 管理端方法"""
        if tool_name == "get_dashboard_stats":
            return await self.java_backend.admin_get_stats(token=token)

        elif tool_name == "get_order_trend":
            return await self.java_backend.admin_get_order_trend(
                token=token,
                days=arguments.get("days", 7),
            )

        elif tool_name == "get_order_status":
            return await self.java_backend.admin_get_order_status(token=token)

        elif tool_name == "get_dish_ranking":
            return await self.java_backend.admin_get_dish_ranking(token=token)

        elif tool_name == "get_bad_dish_ranking":
            return await self.java_backend.admin_get_bad_dish_ranking(
                token=token,
                top=arguments.get("top", 10),
            )

        elif tool_name == "get_alert_data":
            return await self.java_backend.admin_get_alert_data(token=token)

        elif tool_name == "get_efficiency":
            return await self.java_backend.admin_get_efficiency(token=token)

        elif tool_name == "get_statistics":
            return await self.java_backend.admin_get_statistics(
                token=token,
                mode=arguments.get("mode", "single"),
                start_date=arguments.get("start_date"),
                end_date=arguments.get("end_date"),
                category_id=arguments.get("category_id"),
                keyword=arguments.get("keyword"),
            )

        elif tool_name == "export_excel":
            export_type = arguments["export_type"]
            url = self.java_backend.admin_get_excel_url(export_type)
            return {
                "code": 200,
                "msg": f"已生成{export_type}导出链接",
                "download_url": url,
                "export_type": export_type,
            }

        else:
            logger.warning("未知管理端工具: %s", tool_name)
            return {"code": 404, "msg": f"未知工具: {tool_name}"}
