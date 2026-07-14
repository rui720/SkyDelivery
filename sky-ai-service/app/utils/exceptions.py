class AIServiceException(Exception):
    """AI 服务基础异常"""
    def __init__(self, message: str, code: int = 500):
        self.message = message
        self.code = code
        super().__init__(self.message)


class IntentClassificationError(AIServiceException):
    """意图识别失败"""
    def __init__(self, message: str = "意图识别失败"):
        super().__init__(message, code=4001)


class RAGRetrievalError(AIServiceException):
    """RAG 检索失败"""
    def __init__(self, message: str = "知识库检索失败"):
        super().__init__(message, code=4002)


class LLMServiceError(AIServiceException):
    """LLM 调用失败"""
    def __init__(self, message: str = "大模型服务异常"):
        super().__init__(message, code=4003)


class JavaBackendError(AIServiceException):
    """Java 后端接口调用失败"""
    def __init__(self, message: str = "后端服务异常"):
        super().__init__(message, code=4004)


class MessageQueueError(AIServiceException):
    """消息队列操作失败"""
    def __init__(self, message: str = "消息队列异常"):
        super().__init__(message, code=4005)


class CacheError(AIServiceException):
    """缓存操作失败"""
    def __init__(self, message: str = "缓存服务异常"):
        super().__init__(message, code=4006)


class VectorStoreError(AIServiceException):
    """向量数据库操作失败"""
    def __init__(self, message: str = "向量数据库异常"):
        super().__init__(message, code=4007)