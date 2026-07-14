"""
知识库更新器 — 处理 Chroma 向量库中知识片段的增删改。
"""
from app.clients.vector_store import VectorStoreClient
from app.utils.logger import logger


class KnowledgeUpdater:
    """
    知识库更新器:
    - 通过事件驱动接收 Java 后端推送的知识变更
    - 对 Chroma 向量库执行 upsert / delete 操作
    - 支持按 entity_type 分类管理: menu / policy / faq
    """

    COLLECTION_MAP = {
        "menu": "sky_menus",
        "policy": "sky_policies",
        "faq": "sky_faqs",
    }

    def __init__(self):
        self.vector_store = VectorStoreClient()

    async def upsert(self, entity_type: str, entity_id: int, content: dict):
        """新增或更新知识片段"""
        collection = self.COLLECTION_MAP.get(entity_type)
        if not collection:
            logger.warning("未知知识类型: %s", entity_type)
            return

        text = content.get("text", "")
        metadata = {
            "source": entity_type,
            "entity_id": entity_id,
            **content.get("metadata", {}),
        }
        doc_id = f"{entity_type}_{entity_id}"

        self.vector_store.upsert(
            collection_name=collection,
            documents=[text],
            metadatas=[metadata],
            ids=[doc_id],
        )
        logger.info("知识 upsert 成功: collection=%s, id=%s", collection, doc_id)

    async def delete(self, entity_type: str, entity_id: int):
        """删除知识片段"""
        collection = self.COLLECTION_MAP.get(entity_type)
        if not collection:
            return

        doc_id = f"{entity_type}_{entity_id}"
        self.vector_store.delete(collection_name=collection, ids=[doc_id])
        logger.info("知识删除成功: collection=%s, id=%s", collection, doc_id)