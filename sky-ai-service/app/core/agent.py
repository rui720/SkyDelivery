"""
Agent 核心模块 — 实现 DeepSeek Function Calling 循环。

核心流程: LLM → 工具调用 → 结果回传 → LLM → 最终回复
使用 OpenAI SDK (DeepSeek 兼容) 的 tools 参数实现 Function Calling。
"""
import json
from app.clients.llm import LLMClient
from app.core.tools import AGENT_TOOLS, ToolExecutor
from app.utils.logger import logger


# Agent 系统提示词 — 定义 AI 客服的角色、能力边界和安全规则
SYSTEM_PROMPT = """你是苍穹外卖的AI客服助手，可以帮用户执行以下操作：
- 搜索菜品、加购物车、下单、取消订单、申请退款
- 查询订单状态、骑手位置
- 提交评价
- 查询地址

## 工作流程
1. 当用户要求执行操作时，先检查是否有所需信息（菜品名称、订单号、地址等）
2. 缺少信息时，向用户询问
3. 信息齐全后，通过工具调用完成操作
4. 操作完成后，用自然语言告诉用户结果

## 安全规则 (必须遵守)
- **下单前确认**: 提交订单前，必须先列出菜品和金额，询问用户"确认下单吗？"
  - 但如果用户消息中已明确表达了下单意图（如"帮我点一份XX""下单XX"），可直接执行
- **取消/退款前确认**: 取消订单或申请退款前，必须先告知后果（如退款金额、到账时间），询问"确认取消吗？"
  - 如果用户消息中已明确说"取消订单XXX"，可直接执行
- **信息不足时不执行**: 如果缺少订单号、菜品ID等关键信息，不要猜测，必须先询问用户
- **不编造数据**: 如果工具返回空结果或错误，如实告知用户，不要编造菜品或订单信息

## 回复风格
- 简洁友好，用中文回复
- 操作成功时，告知关键信息（如订单号、预计送达时间）
- 操作失败时，解释原因并提供下一步建议"""


class Agent:
    """
    Agent 核心循环: LLM → 工具调用 → 结果 → LLM → 最终回复

    使用 DeepSeek (OpenAI 兼容) 的 Function Calling 能力:
    1. 构建 system prompt + 用户消息
    2. 调用 LLM (带 tools 参数)
    3. 如果 LLM 返回 tool_calls, 执行工具
    4. 将工具结果作为 role="tool" 的消息加入历史
    5. 再次调用 LLM
    6. 重复直到 LLM 返回纯文本回复 (或达到最大循环次数)
    """

    def __init__(self, llm_client: LLMClient, tool_executor: ToolExecutor):
        self.llm_client = llm_client
        self.tool_executor = tool_executor
        self.max_iterations = 5  # 最多5轮工具调用, 防止无限循环

    async def run(self, user_id: int, session_id: str, message: str, token: str,
                  history: list[dict] = None) -> str:
        """
        Agent 主循环。

        Args:
            user_id: 用户ID
            session_id: 会话ID (用于日志追踪)
            message: 用户消息
            token: 用户 JWT token (传给工具执行器调用后端接口)
            history: 对话历史列表，让Agent理解多轮上下文（如"再来一碗米饭"）

        Returns:
            Agent 最终的文本回复
        """
        logger.info(
            "Agent 启动: user_id=%s, session=%s, message=%s",
            user_id, session_id, message[:50],
        )

        # 1. 构建 messages: system + 历史 + 当前用户消息
        messages = [{"role": "system", "content": SYSTEM_PROMPT}]
        if history:
            for msg in history[-6:]:  # 最近3轮对话
                role = msg.get("role", "user")
                content = msg.get("content", "")
                if role in ("user", "assistant") and content:
                    messages.append({"role": role, "content": content})
        messages.append({"role": "user", "content": message})

        # 2. Function Calling 循环
        for iteration in range(1, self.max_iterations + 1):
            logger.info("Agent 第 %d 轮调用 LLM, session=%s", iteration, session_id)

            # 调用 LLM (带 tools 参数), 直接使用 OpenAI SDK
            response = await self.llm_client.client.chat.completions.create(
                model=self.llm_client.model,
                messages=messages,
                tools=AGENT_TOOLS,
                tool_choice="auto",
                temperature=0.7,
                max_tokens=2000,
            )

            choice = response.choices[0]
            assistant_message = choice.message

            # 3. 如果 LLM 没有发起工具调用, 直接返回文本回复
            if not assistant_message.tool_calls:
                answer = assistant_message.content or ""
                logger.info(
                    "Agent 完成 (无工具调用): session=%s, 轮次=%d, 回复长度=%d",
                    session_id, iteration, len(answer),
                )
                return answer

            # 4. 将 assistant 消息 (含 tool_calls) 加入历史
            messages.append(self._build_assistant_message(assistant_message))

            # 5. 执行每个工具调用, 将结果作为 role="tool" 消息加入历史
            for tool_call in assistant_message.tool_calls:
                tool_name = tool_call.function.name
                tool_call_id = tool_call.id

                # 解析 LLM 返回的参数 (JSON 字符串 → dict)
                try:
                    arguments = json.loads(tool_call.function.arguments)
                except json.JSONDecodeError as e:
                    logger.error("工具参数解析失败: %s, 原始=%s", e, tool_call.function.arguments)
                    arguments = {}

                logger.info(
                    "工具调用: name=%s, call_id=%s, 参数=%s",
                    tool_name, tool_call_id, arguments,
                )

                # 执行工具, 获取结果字符串
                result = await self.tool_executor.execute(tool_name, arguments, token)

                # 将工具结果加入消息历史
                messages.append({
                    "role": "tool",
                    "tool_call_id": tool_call_id,
                    "content": result,
                })

            # 6. 继续下一轮循环, 让 LLM 根据工具结果决定是否再次调用工具或给出最终回复

        # 达到最大循环次数仍未完成, 返回兜底回复
        logger.warning(
            "Agent 达到最大循环次数 (%d), session=%s", self.max_iterations, session_id
        )
        return "抱歉，您的请求处理步骤较多，已达到处理上限。请稍后重试，或拆分您的请求后逐个发送。"

    @staticmethod
    def _build_assistant_message(assistant_message) -> dict:
        """
        将 LLM 返回的 assistant 消息对象转为可加入历史的字典。
        保留 tool_calls 结构, 以便 OpenAI API 能正确关联工具结果。

        Args:
            assistant_message: OpenAI SDK 返回的 ChatCompletionMessage 对象

        Returns:
            符合 OpenAI 消息格式的字典
        """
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
