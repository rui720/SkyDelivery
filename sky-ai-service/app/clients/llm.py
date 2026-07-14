"""
LLM 大模型客户端 — 对接 DeepSeek API。
"""
import httpx
from openai import AsyncOpenAI
from app.utils.config import settings
from app.utils.logger import logger


class LLMClient:
    """
    LLM 客户端:
    - chat: 发送对话消息并获取回复
    对接 DeepSeek API (OpenAI 兼容接口)
    """

    def __init__(self, api_key: str = "", model: str = ""):
        self.api_key = api_key or settings.llm_api_key
        self.model = model or settings.llm_model
        self.base_url = settings.llm_base_url

        # 创建不自用代理的 httpx 客户端 (避免梯子代理干扰)
        http_client = httpx.AsyncClient(proxy=None, timeout=60.0)
        self.client = AsyncOpenAI(
            api_key=self.api_key,
            base_url=self.base_url,
            http_client=http_client
        )
        logger.info("LLM 客户端初始化: model=%s, base_url=%s", self.model, self.base_url)

    #普通对话（无流式输出）
    async def chat(self, session_id: str, prompt: list[dict]) -> str:
        """调用大模型生成回复"""
        logger.info("LLM 调用: session=%s, model=%s, messages=%d", session_id, self.model, len(prompt))
        try:
            response = await self.client.chat.completions.create(
                model=self.model,
                messages=prompt,
                temperature=0.7,
                max_tokens=2000
            )
            answer = response.choices[0].message.content
            logger.info("LLM 回复生成完成: length=%d", len(answer))
            return answer
        except Exception as e:
            logger.error(f"LLM 调用失败: {e}")
            return "抱歉，服务暂时繁忙，请稍后再试。"

    #单次调用（用于意图识别等轻量任务）
    async def chat_single(self, prompt: str, temperature: float = 0.0, max_tokens: int = 50) -> str:
        """
        单次调用 (用于意图识别等轻量任务)
        temperature=0 保证结果稳定
        """
        try:
            response = await self.client.chat.completions.create(
                model=self.model,
                messages=[{"role": "user", "content": prompt}],
                temperature=temperature,
                max_tokens=max_tokens
            )
            return response.choices[0].message.content.strip()
        except Exception as e:
            logger.error(f"LLM 单次调用失败: {e}")
            return ""

    #流式对话（逐字输出）
    async def stream_chat(self, prompt: list[dict]):
        """
        流式调用 LLM, 逐字 yield 返回内容。
        用于 SSE 流式输出, 提升用户体感速度 (首字 < 500ms)。
        """
        try:
            stream = await self.client.chat.completions.create(
                model=self.model,
                messages=prompt,
                temperature=0.7,
                max_tokens=2000,
                stream=True,  # 开启流式
            )
            async for chunk in stream:
                if chunk.choices and chunk.choices[0].delta.content:
                    yield chunk.choices[0].delta.content
        except Exception as e:
            logger.error(f"LLM 流式调用失败: {e}")
            yield "抱歉，服务暂时繁忙，请稍后再试。"
