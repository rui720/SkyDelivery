"""
RAG 检索模块测试
"""
import pytest
from app.rag.retriever import Retriever
from app.rag.prompt_manager import PromptManager
from app.core.intent_classifier import IntentType


@pytest.mark.asyncio
async def test_retriever_search():
    retriever = Retriever()
    results = await retriever.search("鱼香肉丝", top_k=3)
    assert isinstance(results, list)


def test_build_prompt():
    pm = PromptManager()
    messages = pm.build_prompt(
        intent=IntentType.MENU_QUERY,
        user_message="有什么推荐的菜",
        context={"knowledge": [{"content": "鱼香肉丝盖浇饭 ¥22", "score": 0.95}]},
        source="user-front",
    )
    assert len(messages) == 2
    assert messages[0]["role"] == "system"
    assert messages[1]["role"] == "user"