"""
全局配置管理 — 基于 pydantic-settings 从 .env 读取配置。
"""
from pydantic_settings import BaseSettings



class Settings(BaseSettings):
    """应用配置"""
    # FastAPI 服务
    service_host: str = "0.0.0.0"
    service_port: int = 8000
    service_name: str = "sky-ai-service"
    log_level: str = "INFO"

    # LLM 配置 (DeepSeek)
    llm_api_key: str = ""
    llm_model: str = "deepseek-chat"
    llm_base_url: str = "https://api.deepseek.com/v1"

    # 嵌入模型配置 (HuggingFace 格式, 由 sentence-transformers 加载, GPU 加速)
    embedding_model: str = "BAAI/bge-large-zh-v1.5"
    embedding_device: str = "cuda"

    # 消息队列
    mq_broker_url: str = "amqp://guest:guest@localhost:5672/"
    mq_enabled: bool = False  # 暂时禁用, 先跑通核心对话

    # 向量数据库 (Chroma 持久化模式)
    chroma_host: str = "localhost"
    chroma_port: int = 8001
    chroma_collection: str = "sky_knowledge"
    chroma_data_path: str = "./chroma_data"

    # 缓存 (Redis)
    redis_url: str = "redis://localhost:6379/0"

    # Java 后端
    java_backend_url: str = "http://localhost:8080"

    # 知识库种子数据路径
    seed_data_path: str = "./seed_data"

    #环境变量配置
    model_config = {"env_file": ".env", "env_file_encoding": "utf-8"}


# 全局单例
settings = Settings()
