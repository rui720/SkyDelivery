"""
管理端 Agent — 面向管理端员工的数据分析助手。

核心流程与用户端 Agent 一致: LLM → 工具调用 → 结果 → LLM → 最终回复
但使用管理端工具集 (经营数据查询/统计/Excel导出) 和管理端 system prompt。
支持流式输出 (LLM 最终回复逐字返回)。
"""
import json
from app.clients.llm import LLMClient
from app.core.admin_tools import ADMIN_TOOLS, AdminToolExecutor
from app.utils.logger import logger


# 管理端系统提示词
ADMIN_SYSTEM_PROMPT = """你是苍穹外卖的管理端AI助手，帮助员工查询经营数据、分析业务状况、生成报表。

## 你的能力
- 查询经营核心指标: 营业额、订单数、好评率、用户数
- 查询订单趋势、订单状态分布
- 查询菜品销量排名、差评菜品排名
- 查询运营告警: 待接单、待退款、催单
- 查询运营效率: 平均出餐时间、配送时间、超时率
- 按日期范围/分类/关键词查询详细销售统计
- 生成 Excel 导出链接 (员工/骑手/订单数据)

## 工作流程
1. 理解员工的查询意图
2. 调用合适的工具获取数据
3. 用清晰易读的方式呈现结果，必要时用表格展示

## 回复规范
- **数据呈现**: 查询到数据时，用 Markdown 表格或列表清晰展示，关键数据加粗
- **趋势分析**: 查询趋势数据时，简要分析走势 (上升/下降/平稳)
- **异常提醒**: 发现异常数据 (如差评率高、超时率高等) 时主动提醒
- **Excel导出**: 当员工要求导出数据时，调用 export_excel 工具，返回的下载链接用 Markdown 链接格式展示
- **无数据**: 工具返回空结果时，如实告知，不编造数据
- **简洁专业**: 回复简洁明了，用中文，避免啰嗦

## 注意事项
- 营业额单位为元，保留2位小数
- 好评率用百分比表示，保留1位小数
- 时间数据用易读格式 (如 "15分钟" 而非 "900秒")
- 日期范围查询时，如员工只说"上个月"，需要根据当前日期推算具体日期范围"""


class AdminAgent:
    """
    管理端 Agent 核心循环。

    支持两种模式:
    1. run(): 完整执行，返回最终文本回复
    2. run_stream(): 执行工具调用后，最终回复以流式逐字返回
    """

    def __init__(self, llm_client: LLMClient, tool_executor: AdminToolExecutor):
        self.llm_client = llm_client
        self.tool_executor = tool_executor
        self.max_iterations = 5

    async def run(self, admin_id: int, session_id: str, message: str, token: str,
                  history: list[dict] = None) -> str:
        """
        Agent 主循环，返回完整文本回复。

        Args:
            history: 对话历史列表 [{"role": "user/assistant", "content": "..."}]
                     作为messages数组传递给LLM，比拼接到字符串更规范
        """
        logger.info("管理端Agent启动: admin_id=%s, session=%s", admin_id, session_id)

        # 构建 messages: system + 历史 + 当前用户消息
        messages = [{"role": "system", "content": ADMIN_SYSTEM_PROMPT}]
        if history:
            for msg in history[-6:]:  # 最近3轮对话
                role = msg.get("role", "user")
                content = msg.get("content", "")
                if role in ("user", "assistant") and content:
                    messages.append({"role": role, "content": content})
        messages.append({"role": "user", "content": message})

        for iteration in range(1, self.max_iterations + 1):
            logger.info("管理端Agent第 %d 轮调用 LLM, session=%s", iteration, session_id)

            response = await self.llm_client.client.chat.completions.create(
                model=self.llm_client.model,
                messages=messages,
                tools=ADMIN_TOOLS,
                tool_choice="auto",
                temperature=0.3,  # 管理端场景用低温度，确保数据准确性
                max_tokens=3000,
            )

            choice = response.choices[0]
            assistant_message = choice.message

            if not assistant_message.tool_calls:
                answer = assistant_message.content or ""
                logger.info(
                    "管理端Agent完成: session=%s, 轮次=%d, 回复长度=%d",
                    session_id, iteration, len(answer),
                )
                return answer

            messages.append(self._build_assistant_message(assistant_message))

            for tool_call in assistant_message.tool_calls:
                tool_name = tool_call.function.name
                tool_call_id = tool_call.id

                try:
                    arguments = json.loads(tool_call.function.arguments)
                except json.JSONDecodeError as e:
                    logger.error("管理端工具参数解析失败: %s, 原始=%s", e, tool_call.function.arguments)
                    arguments = {}

                logger.info("管理端工具调用: name=%s, 参数=%s", tool_name, arguments)

                result = await self.tool_executor.execute(tool_name, arguments, token)

                messages.append({
                    "role": "tool",
                    "tool_call_id": tool_call_id,
                    "content": result,
                })

        logger.warning("管理端Agent达到最大循环次数: session=%s", session_id)
        return "您的查询涉及较多数据步骤，已达到处理上限。请尝试缩小查询范围或拆分问题后重试。"

    async def run_stream(self, admin_id: int, session_id: str, message: str, token: str,
                        history: list[dict] = None):
        """
        流式执行: 全程使用 stream=True。
        - 工具调用阶段: 累积 tool_calls deltas，不 yield 内容
        - 最终回复阶段: 实时 yield content deltas，首字响应 < 500ms

        Args:
            history: 对话历史列表，作为messages数组传递给LLM
        """
        logger.info("管理端Agent流式启动: admin_id=%s, session=%s", admin_id, session_id)

        # 构建 messages: system + 历史 + 当前用户消息
        messages = [{"role": "system", "content": ADMIN_SYSTEM_PROMPT}]
        if history:
            for msg in history[-6:]:  # 最近3轮对话
                role = msg.get("role", "user")
                content = msg.get("content", "")
                if role in ("user", "assistant") and content:
                    messages.append({"role": role, "content": content})
        messages.append({"role": "user", "content": message})

        for iteration in range(1, self.max_iterations + 1):
            logger.info("管理端Agent流式第 %d 轮, session=%s", iteration, session_id)

            stream = await self.llm_client.client.chat.completions.create(
                model=self.llm_client.model,
                messages=messages,
                tools=ADMIN_TOOLS,
                tool_choice="auto",
                temperature=0.3,
                max_tokens=3000,
                stream=True,
            )

            # 累积流式响应
            content_parts: list[str] = []
            tool_calls_map: dict[int, dict] = {}  # index → {id, name, arguments}
            has_tool_calls = False

            async for chunk in stream:
                if not chunk.choices:
                    continue
                delta = chunk.choices[0].delta

                # 累积文本内容
                if delta.content:
                    content_parts.append(delta.content)
                    yield delta.content  # 实时输出

                # 累积 tool_calls (分片到达)
                if delta.tool_calls:
                    has_tool_calls = True
                    for tc_delta in delta.tool_calls:
                        idx = tc_delta.index
                        if idx not in tool_calls_map:
                            tool_calls_map[idx] = {
                                "id": tc_delta.id or "",
                                "name": "",
                                "arguments": "",
                            }
                        if tc_delta.id:
                            tool_calls_map[idx]["id"] = tc_delta.id
                        if tc_delta.function:
                            if tc_delta.function.name:
                                tool_calls_map[idx]["name"] += tc_delta.function.name
                            if tc_delta.function.arguments:
                                tool_calls_map[idx]["arguments"] += tc_delta.function.arguments

            # 如果没有工具调用，流式输出已完成，直接返回
            if not has_tool_calls:
                logger.info("管理端Agent流式完成: session=%s, 轮次=%d", session_id, iteration)
                return

            # 有工具调用：构建 assistant 消息并执行工具
            assistant_content = "".join(content_parts) or None
            tool_calls_list = []
            for idx in sorted(tool_calls_map.keys()):
                tc = tool_calls_map[idx]
                tool_calls_list.append({
                    "id": tc["id"],
                    "type": "function",
                    "function": {
                        "name": tc["name"],
                        "arguments": tc["arguments"],
                    },
                })

            messages.append({
                "role": "assistant",
                "content": assistant_content,
                "tool_calls": tool_calls_list,
            })

            # 执行每个工具调用
            for tc_info in tool_calls_list:
                tool_name = tc_info["function"]["name"]
                tool_call_id = tc_info["id"]

                try:
                    arguments = json.loads(tc_info["function"]["arguments"])
                except json.JSONDecodeError:
                    arguments = {}

                logger.info("管理端流式工具调用: name=%s, 参数=%s", tool_name, arguments)
                result = await self.tool_executor.execute(tool_name, arguments, token)

                messages.append({
                    "role": "tool",
                    "tool_call_id": tool_call_id,
                    "content": result,
                })
            # 继续下一轮，让 LLM 基于工具结果生成最终回复

        yield "您的查询涉及较多数据步骤，已达到处理上限。请尝试缩小查询范围或拆分问题后重试。"

    @staticmethod
    def _build_assistant_message(assistant_message) -> dict:
        """将 SDK 消息对象转为字典，保留 tool_calls 结构"""
        msg_dict = {
            "role": "assistant",
            "content": assistant_message.content,
        }
        if assistant_message.tool_calls:
            msg_dict["tool_calls"] = [
                {
                    "id": tc.id,
                    "type": "function",
                    "function": {
                        "name": tc.function.name,
                        "arguments": tc.function.arguments,
                    },
                }
                for tc in assistant_message.tool_calls
            ]
        return msg_dict
