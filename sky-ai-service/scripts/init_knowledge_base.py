"""
首次全量初始化脚本 — 初始化 Chroma 向量知识库。
数据来源:
  1. 菜品: 优先从 Java 后端拉取, 后端不可用时使用种子数据
  2. 政策: 从 seed_data/policies.json 读取
  3. FAQ: 从 seed_data/faqs.json 读取

用法:
  cd sky-ai-service
  python -m scripts.init_knowledge_base
"""
import asyncio
import json
import os
from app.clients.java_backend import JavaBackendClient
from app.clients.vector_store import VectorStoreClient
from app.utils.config import settings
from app.utils.logger import logger


async def load_seed_menus() -> list[dict]:
    """从种子数据加载菜品"""
    path = os.path.join(settings.seed_data_path, "menus.json")
    if os.path.exists(path):
        with open(path, "r", encoding="utf-8") as f:
            return json.load(f)
    return []


async def load_seed_policies() -> list[dict]:
    """从种子数据加载政策"""
    path = os.path.join(settings.seed_data_path, "policies.json")
    if os.path.exists(path):
        with open(path, "r", encoding="utf-8") as f:
            return json.load(f)
    return []


async def load_seed_faqs() -> list[dict]:
    """从种子数据加载 FAQ"""
    path = os.path.join(settings.seed_data_path, "faqs.json")
    if os.path.exists(path):
        with open(path, "r", encoding="utf-8") as f:
            return json.load(f)
    return []


async def init_menus(java_client: JavaBackendClient, vector_store: VectorStoreClient):
    """初始化菜品知识库"""
    logger.info("===== 初始化菜品知识库 =====")
    # 优先从后端拉取
    menus = await java_client.fetch_all_menus()

    if not menus:
        logger.warning("后端菜品拉取失败或为空, 使用种子数据")
        menus = await load_seed_menus()

    if not menus:
        logger.error("无菜品数据可用, 跳过菜品初始化")
        return

    documents = []
    metadatas = []
    ids = []

    for m in menus:
        dish_id = m.get("id")
        name = m.get("name", "")
        price = m.get("price", "")
        description = m.get("description", "") or ""
        category = m.get("categoryName", "") or m.get("category", "")

        # 拼接向量化的文本
        text = f"{name} ¥{price} {category} {description}".strip()

        documents.append(text)
        metadatas.append({
            "source": "menu",
            "entity_id": dish_id,
            "name": name,
            "price": price,
            "category": category,
        })
        ids.append(f"menu_{dish_id}")

    vector_store.upsert(
        collection_name="sky_menus",
        documents=documents,
        metadatas=metadatas,
        ids=ids,
    )
    logger.info("菜品已写入: %d 条", len(menus))


async def init_policies(vector_store: VectorStoreClient):
    """初始化政策知识库"""
    logger.info("===== 初始化政策知识库 =====")
    policies = await load_seed_policies()

    if not policies:
        logger.warning("无政策种子数据, 跳过")
        return

    documents = []
    metadatas = []
    ids = []

    for p in policies:
        title = p.get("title", "")
        content = p.get("content", "")
        policy_type = p.get("policy_type", "")

        documents.append(f"{title}\n{content}")
        metadatas.append({
            "source": "policy",
            "entity_id": p.get("id"),
            "title": title,
            "policy_type": policy_type,
        })
        ids.append(f"policy_{p['id']}")

    vector_store.upsert(
        collection_name="sky_policies",
        documents=documents,
        metadatas=metadatas,
        ids=ids,
    )
    logger.info("政策已写入: %d 条", len(policies))


async def init_faqs(vector_store: VectorStoreClient):
    """初始化 FAQ 知识库"""
    logger.info("===== 初始化 FAQ 知识库 =====")
    faqs = await load_seed_faqs()

    if not faqs:
        logger.warning("无 FAQ 种子数据, 跳过")
        return

    documents = []
    metadatas = []
    ids = []

    for f in faqs:
        question = f.get("question", "")
        answer = f.get("answer", "")
        category = f.get("category", "")

        documents.append(f"Q: {question}\nA: {answer}")
        metadatas.append({
            "source": "faq",
            "entity_id": f.get("id"),
            "question": question,
            "category": category,
        })
        ids.append(f"faq_{f['id']}")

    vector_store.upsert(
        collection_name="sky_faqs",
        documents=documents,
        metadatas=metadatas,
        ids=ids,
    )
    logger.info("FAQ 已写入: %d 条", len(faqs))


async def init_knowledge_base():
    """主流程: 初始化所有知识库 collection"""
    logger.info("========== 开始初始化知识库 ==========")

    java_client = JavaBackendClient()
    vector_store = VectorStoreClient()

    # 1. 菜品 (后端拉取 / 种子数据)
    await init_menus(java_client, vector_store)

    # 2. 政策 (种子数据)
    await init_policies(vector_store)

    # 3. FAQ (种子数据)
    await init_faqs(vector_store)

    await java_client.close()

    # 汇总
    logger.info("========== 知识库初始化完成 ==========")
    logger.info("菜品数量: %d", vector_store.count("sky_menus"))
    logger.info("政策数量: %d", vector_store.count("sky_policies"))
    logger.info("FAQ 数量: %d", vector_store.count("sky_faqs"))


if __name__ == "__main__":
    asyncio.run(init_knowledge_base())
