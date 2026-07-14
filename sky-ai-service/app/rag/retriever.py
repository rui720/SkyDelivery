import asyncio
from app.clients.vector_store import VectorStoreClient
from app.utils.logger import logger


# 查询扩展同义词表 (不需要 LLM, 零延迟)
_QUERY_SYNONYMS: dict[str, list[str]] = {
    "配送费": ["运费", "配送成本", "起送价"],
    "配送范围": ["配送距离", "配送区域", "送餐范围"],
    "配送时间": ["送达时间", "预计送达", "多久送到"],
    "退款": ["退单", "退货", "取消订单"],
    "投诉": ["举报", "意见反馈", "不满意"],
    "优惠": ["折扣", "满减", "红包", "优惠券"],
    "评价": ["评分", "打分", "评论"],
    "营业时间": ["营业", "开门", "关门", "营业时段"],
    "支付": ["付款", "结账", "支付方式"],
}


def _expand_query(query: str) -> list[str]:
    """
    查询扩展: 根据同义词表生成扩展查询。
    原始查询 + 匹配到的同义词 → 多查询合并检索, 提高召回率。
    """
    queries = [query]
    for keyword, synonyms in _QUERY_SYNONYMS.items():
        if keyword in query:
            queries.extend(synonyms)
    return queries[:5]  # 最多 5 个查询, 避免过多检索


class Retriever:
    """
    向量检索封装 — 从 Chroma 知识库中检索与用户问题最相关的文档片段。
    支持跨多个 collection 检索 (sky_menus / sky_policies / sky_faqs)。
    优化: 查询扩展 + 多查询合并 + 结果去重。
    """

    COLLECTIONS = ["sky_menus", "sky_policies", "sky_faqs"]

    def __init__(self):
        self.vector_store = VectorStoreClient()

    async def search(self, query: str, top_k: int = 3, collections: list[str] = None) -> list[dict]:
        """
        检索与 query 最相关的 top_k 条知识片段。
        优化: 查询扩展 → 多查询并行检索 → 合并去重 → 取 top_k。
        """
        target_collections = collections or self.COLLECTIONS
        expanded_queries = _expand_query(query)
        logger.info("RAG 检索: query='%s', expanded=%d, top_k=%d", query[:50], len(expanded_queries), top_k)

        # 并行检索所有查询 × 所有 collection
        tasks = []
        for q in expanded_queries:
            for coll in target_collections:
                tasks.append(self._search_collection_async(coll, q, top_k))

        results_groups = await asyncio.gather(*tasks, return_exceptions=True)

        # 合并所有结果
        all_results = []
        for group in results_groups:
            if isinstance(group, list):
                all_results.extend(group)

        # 去重 (按 content 去重, 保留分数最高的)
        seen_content: dict[str, dict] = {}
        for item in all_results:
            content = item.get("content", "")
            if content not in seen_content or item["score"] > seen_content[content]["score"]:
                seen_content[content] = item

        # 按相似度分数排序, 取 top_k
        deduped = list(seen_content.values())
        deduped.sort(key=lambda x: x.get("score", 0.0), reverse=True)
        final_results = deduped[:top_k]

        logger.info("RAG 检索完成: 检索 %d 条, 去重后 %d 条, 返回 %d 条",
                     len(all_results), len(deduped), len(final_results))
        return final_results

    async def _search_collection_async(self, collection_name: str, query: str, k: int) -> list[dict]:
        """异步检索单个 collection"""
        try:
            return await asyncio.to_thread(self._search_collection, collection_name, query, k)
        except Exception as e:
            logger.error(f"检索 collection {collection_name} 失败: {e}")
            return []

    def _search_collection(self, collection_name: str, query: str, k: int) -> list[dict]:
        """在指定 collection 中检索 (同步方法)"""
        try:
            collection = self.vector_store.client.get_or_create_collection(
                name=collection_name,
                embedding_function=self.vector_store.embedding_fn,
                metadata={"hnsw:space": "cosine"}
            )

            if collection.count() == 0:
                return []

            results = collection.query(
                query_texts=[query],
                n_results=k
            )

            formatted = []
            if results and results['documents']:
                for i, doc in enumerate(results['documents'][0]):
                    metadata = results['metadatas'][0][i] if results['metadatas'] else {}
                    distance = results['distances'][0][i] if results['distances'] else 0.0
                    formatted.append({
                        "content": doc,
                        "metadata": metadata,
                        "score": max(0.0, 1.0 - distance),
                        "source": metadata.get("source", collection_name),
                        "collection": collection_name,
                    })
            return formatted
        except Exception as e:
            logger.error(f"检索 collection {collection_name} 失败: {e}")
            return []
