"""
事件处理模块测试
"""
import pytest
from app.events.handlers import EventHandler
from app.core.intent_classifier import classify_intent, IntentType
from app.clients.llm import LLMClient


@pytest.mark.asyncio
async def test_order_event_handling():
    handler = EventHandler()
    event = {
        "type": "order_status_changed",
        "data": {"user_id": 1001, "order_id": 88888, "status": "delivered"},
    }
    # 验证不抛出异常即可
    await handler.handle("order.status.changed", event)


def test_intent_classification():
    """
    测试意图分类函数classify_intent的各种输入情况
    此函数包含多个测试用例，用于验证classify_intent函数对不同用户输入的意图识别准确性
    """
    # 测试用户查询个人订单意图
    assert classify_intent("我想查一下我的订单") == IntentType.PERSONAL_ORDER
    # 测试用户查询菜单意图
    assert classify_intent("今天有什么好吃的推荐") == IntentType.MENU_QUERY
    # 测试用户查询配送政策意图
    assert classify_intent("配送费多少钱") == IntentType.POLICY_QUERY
    # 测试用户打招呼意图
    assert classify_intent("你好") == IntentType.GREETING
    # 测试无法识别的意图
    assert classify_intent("完全不相干的内容xxxx") == IntentType.UNKNOWN


@pytest.mark.asyncio
async def test_stream_chat():
    """测试 LLM 流式输出是否能正常返回内容"""
    client = LLMClient()

    # 准备一个简单的对话 prompt
    prompt = [
        {"role": "system", "content": "你是一个智能助手，用简洁的话回答问题。"},
        {"role": "user", "content": "用一句话介绍 DeepSeek 是什么。"}
    ]

    # 收集流式输出的所有片段
    chunks = []
    async for chunk in client.stream_chat(prompt):
        chunks.append(chunk)
        print(chunk, end="")  # 可以实时打印查看效果

    # 拼接完整回复
    full_response = "".join(chunks)

    # 验证：至少返回了一些内容，且长度大于 0
    assert len(full_response) > 0
    assert len(chunks) > 0  # 确保至少有 1 个 chunk

    print(f"\n完整回复（长度 {len(full_response)}）: {full_response}")
