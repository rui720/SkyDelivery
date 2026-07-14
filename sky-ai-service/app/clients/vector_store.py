"""
向量数据库客户端 — 封装 Chroma 的增删查改操作。
嵌入模型使用 sentence-transformers 加载 (GPU 加速 via PyTorch CUDA)。
"""
import os

# 设置 HuggingFace 环境变量 (在导入前设置)
os.environ.setdefault("HF_HUB_DISABLE_SYMLINKS_WARNING", "1")
os.environ.setdefault("HF_HUB_DISABLE_TELEMETRY", "1")

import chromadb
from chromadb.config import Settings as ChromaSettings
from chromadb.api.types import EmbeddingFunction, Documents, Embeddings
from sentence_transformers import SentenceTransformer
from app.utils.config import settings
from app.utils.logger import logger


class BgeEmbeddingFunction(EmbeddingFunction):
    """
    自定义嵌入函数: 使用 sentence-transformers 加载 bge-large-zh-v1.5
    使用 snapshot_download + local_dir_use_symlinks=False 绕过 Windows 符号链接权限问题
    """

    def __init__(self, model_name: str, device: str = "cuda"):
        logger.info("加载嵌入模型: %s (device=%s)", model_name, device)
        # 如果是 HuggingFace repo ID, 先下载到本地目录 (不用符号链接)
        if "/" in model_name and not os.path.exists(model_name):
            from huggingface_hub import snapshot_download
            local_dir = os.path.join("model", model_name.split("/")[-1])
            logger.info("从 HuggingFace 下载模型到: %s", local_dir)
            model_path = snapshot_download(
                repo_id=model_name,
                local_dir=local_dir,
                local_dir_use_symlinks=False  # 关键: 使用文件复制而非符号链接
            )
            logger.info("模型下载完成: %s", model_path)
        else:
            model_path = model_name
        self.model = SentenceTransformer(model_path, device=device)
        logger.info("嵌入模型加载完成, 维度=%d", self.model.get_sentence_embedding_dimension())

    def __call__(self, input: Documents) -> Embeddings:
        """将文本列表转换为向量列表"""
        embeddings = self.model.encode(
            input,
            normalize_embeddings=True,  # bge 模型需要归一化
            convert_to_numpy=True
        )
        return embeddings.tolist()

    def name(self) -> str:
        return "bge-large-zh-v1.5"


class VectorStoreClient:
    """
    向量数据库客户端 (Chroma 持久化模式):
    - similarity_search: 根据 query 检索最相似的文档
    - upsert: 新增或更新文档
    - delete: 按 ID 删除文档

    嵌入模型: bge-large-zh-v1.5 (通过 sentence-transformers 加载, GPU 加速)
    """

    def __init__(self, collection_name: str = ""):
        self.collection_name = collection_name or settings.chroma_collection
        self.data_path = settings.chroma_data_path

        # 初始化嵌入模型 (自定义, GPU 加速)
        logger.info("初始化嵌入模型: %s (device=%s)", settings.embedding_model, settings.embedding_device)
        self.embedding_fn = BgeEmbeddingFunction(
            model_name=settings.embedding_model,
            device=settings.embedding_device,
        )

        # 初始化 ChromaDB 持久化客户端
        logger.info("初始化 ChromaDB: path=%s, collection=%s", self.data_path, self.collection_name)
        self.client = chromadb.PersistentClient(
            path=self.data_path,
            settings=ChromaSettings(anonymized_telemetry=False)
        )

        # 获取或创建 collection
        self.collection = self.client.get_or_create_collection(
            name=self.collection_name,
            embedding_function=self.embedding_fn,
            metadata={"hnsw:space": "cosine"}
        )
        logger.info("ChromaDB 初始化完成: collection=%s, 当前文档数=%d",
                   self.collection_name, self.collection.count())

    def similarity_search(self, query: str, k: int = 3) -> list[dict]:
        """向量相似度检索"""
        logger.info("向量检索: query='%s', k=%d", query[:50], k)
        try:
            results = self.collection.query(
                query_texts=[query],
                n_results=k
            )

            # 格式化返回结果
            formatted_results = []
            if results and results['documents']:
                for i, doc in enumerate(results['documents'][0]):
                    metadata = results['metadatas'][0][i] if results['metadatas'] else {}
                    distance = results['distances'][0][i] if results['distances'] else 0.0
                    formatted_results.append({
                        "content": doc,
                        "metadata": metadata,
                        "score": max(0.0, 1.0 - distance),  # cosine distance -> similarity score
                        "source": metadata.get("source", "unknown")
                    })

            logger.info("向量检索完成: 返回 %d 条结果", len(formatted_results))
            return formatted_results
        except Exception as e:
            logger.error("向量检索失败: %s", e)
            return []

    def upsert(self, collection_name: str, documents: list[str], metadatas: list[dict], ids: list[str]):
        """新增或更新文档"""
        logger.info("向量 upsert: collection=%s, count=%d", collection_name, len(documents))
        try:
            # 如果指定了不同的 collection，则获取或创建
            if collection_name != self.collection_name:
                collection = self.client.get_or_create_collection(
                    name=collection_name,
                    embedding_function=self.embedding_fn,
                    metadata={"hnsw:space": "cosine"}
                )
            else:
                collection = self.collection

            collection.upsert(
                documents=documents,
                metadatas=metadatas,
                ids=ids
            )
            logger.info("向量 upsert 完成: %d 条文档", len(documents))
        except Exception as e:
            logger.error("向量 upsert 失败: %s", e)

    def delete(self, collection_name: str, ids: list[str]):
        """删除文档"""
        logger.info("向量 delete: collection=%s, ids=%s", collection_name, ids)
        try:
            if collection_name != self.collection_name:
                collection = self.client.get_collection(
                    name=collection_name,
                    embedding_function=self.embedding_fn
                )
            else:
                collection = self.collection

            collection.delete(ids=ids)
            logger.info("向量 delete 完成: %d 条文档", len(ids))
        except Exception as e:
            logger.error("向量 delete 失败: %s", e)

    def count(self, collection_name: str = "") -> int:
        """查询集合文档数"""
        try:
            if collection_name and collection_name != self.collection_name:
                collection = self.client.get_collection(
                    name=collection_name,
                    embedding_function=self.embedding_fn
                )
            else:
                collection = self.collection
            return collection.count()
        except Exception as e:
            logger.error("查询文档数失败: %s", e)
            return 0
