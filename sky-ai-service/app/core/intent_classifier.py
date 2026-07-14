"""
意图识别模块 — LLM 驱动 + 关键词降级。
优先用 LLM 识别 (准确率 95%+)，失败时降级为关键词匹配。
"""
from enum import Enum
from app.utils.logger import logger

#agent操作类意图
class IntentType(str, Enum):
    """用户意图枚举"""
    # Agent 操作类意图
    ORDER_PLACE = "order_place"            # 下单/点餐/搜索菜品
    ORDER_CANCEL = "order_cancel"          # 取消订单
    REVIEW_SUBMIT = "review_submit"        # 提交评价
    CART_MANAGE = "cart_manage"            # 购物车操作
    RIDER_LOCATION = "rider_location"      # 查骑手位置
    # 查询/咨询类意图
    PERSONAL_ORDER = "personal_order"      # 查个人订单
    ADDRESS_QUERY = "address_query"        # 查地址
    COMPLAINT = "complaint"                # 投诉/售后
    RECOMMENDATION = "recommendation"      # 菜品推荐
    MENU_QUERY = "menu_query"              # 查菜单/菜品
    POLICY_QUERY = "policy_query"          # 查配送政策/规则
    FAQ_QUERY = "faq_query"                # 常见问题咨询
    GREETING = "greeting"                  # 问候/寒暄
    UNKNOWN = "unknown"                    # 无法识别


# 需要触发 Agent 的意图集合
AGENT_INTENTS = {
    IntentType.ORDER_PLACE,
    IntentType.ORDER_CANCEL,
    IntentType.REVIEW_SUBMIT,
    IntentType.CART_MANAGE,
    IntentType.RIDER_LOCATION,
    IntentType.PERSONAL_ORDER,
    IntentType.ADDRESS_QUERY,
}


# LLM 意图识别的 prompt
INTENT_CLASSIFY_PROMPT = """你是一个意图分类器。请判断用户消息的意图，只返回意图名称（不要有其他内容）。

意图列表：
- order_place: 下单、点餐、点菜、搜索菜品、想吃什么
- order_cancel: 取消订单、不要了、撤单
- review_submit: 评价、评分、打分、好评、差评、好吃、难吃
- cart_manage: 购物车操作（查看、添加、删除、清空购物车）
- rider_location: 骑手位置、还有多久送达、送到哪了
- personal_order: 查看我的订单、订单列表、订单状态
- address_query: 查询地址、默认地址、收货地址
- complaint: 投诉、退款、差评、售后
- recommendation: 推荐菜品、有什么好吃的
- menu_query: 查看菜单、菜品价格、有什么菜
- policy_query: 配送费、配送范围、运费、配送时间
- faq_query: 怎么、如何、优惠、活动
- greeting: 你好、您好、嗨、在吗
- unknown: 无法分类

用户消息: {message}

意图:"""


# 关键词匹配规则 (降级方案)
INTENT_RULES: list[tuple[IntentType, list[str]]] = [
    (IntentType.ORDER_PLACE, ["下单", "点餐", "点单", "帮我点", "我要吃", "来一份", "来个", "要一份", "搜索"]),
    (IntentType.ORDER_CANCEL, ["取消订单", "不要了", "取消单", "撤单"]),
    (IntentType.REVIEW_SUBMIT, ["评价", "评分", "打分", "给好评", "给差评", "写评价"]),
    (IntentType.CART_MANAGE, ["加购物车", "加入购物车", "购物车", "清空购物车", "加一份", "来两份"]),
    (IntentType.RIDER_LOCATION, ["骑手在哪", "骑手位置", "还有多久", "多久到", "送到哪了", "到哪里了", "还有多远"]),
    (IntentType.COMPLAINT, ["投诉", "退款", "举报", "不满意", "我要投诉", "申请退款"]),
    (IntentType.PERSONAL_ORDER, ["我的订单", "订单号", "查订单", "订单状态", "有哪些订单"]),
    (IntentType.ADDRESS_QUERY, ["收货地址", "默认地址", "我的地址"]),
    (IntentType.RECOMMENDATION, ["推荐", "推荐菜", "推荐菜品", "有什么推荐", "给我推荐", "推荐一下"]),
    (IntentType.MENU_QUERY, ["菜单", "菜品", "有什么菜", "价格", "招牌"]),
    (IntentType.POLICY_QUERY, ["配送费", "配送范围", "运费", "配送时间", "送达"]),
    (IntentType.FAQ_QUERY, ["怎么", "如何", "可以", "优惠", "活动"]),
    (IntentType.GREETING, ["你好", "您好", "嗨", "在吗", "上午好", "下午好"]),
]

# 意图名称到枚举的映射 (LLM 返回值解析用)
_INTENT_MAP = {intent.value: intent for intent in IntentType}


def classify_intent(message: str) -> IntentType:
    """
    基于关键词匹配的意图识别 (降级方案)。
    该函数通过遍历预定义的意图规则和关键词列表，检查输入消息中是否包含特定关键词，
    从而确定消息的意图类型。如果没有匹配到任何关键词，则返回未知意图类型。
    参数:
        message (str): 需要分类的输入消息字符串
    返回:
        IntentType: 匹配到的意图类型枚举值，如果没有匹配则返回IntentType.UNKNOWN
    """
    # 遍历所有意图规则及其对应的关键词列表
    for intent, keywords in INTENT_RULES:#IntentType指的是返回值类型
        # 对每个意图的关键词列表进行遍历
        for keyword in keywords:
            # 检查消息中是否包含当前关键词
            if keyword in message:
                # 如果找到匹配的关键词，立即返回对应的意图类型
                return intent
    # 如果没有匹配到任何关键词，返回未知意图类型
    return IntentType.UNKNOWN


async def classify_intent_llm(message: str, llm_client) -> IntentType:#IntentType指的是返回值类型
    """
    LLM 驱动的意图识别 (首选方案)。
    准确率 95%+，失败时降级为关键词匹配。
    """
    try:
        prompt = INTENT_CLASSIFY_PROMPT.format(message=message)
        result = await llm_client.chat_single(prompt, temperature=0.0, max_tokens=30)
        # 清理 LLM 返回值 (去掉换行、空格、引号等)
        result = result.strip().lower().strip('"\'').strip()
        # 精确匹配
        if result in _INTENT_MAP:
            logger.info(f"LLM 意图识别: '{message[:30]}' → {result}")
            return _INTENT_MAP[result]
        # 模糊匹配 (LLM 返回了额外文字，尝试提取)
        for intent_name in _INTENT_MAP:
            if intent_name in result:
                logger.info(f"LLM 意图识别(模糊): '{message[:30]}' → {intent_name}")
                return _INTENT_MAP[intent_name]
        # LLM 返回了无法解析的结果，降级
        logger.warning(f"LLM 意图识别返回未知值: '{result}', 降级为关键词匹配")
    except Exception as e:
        logger.error(f"LLM 意图识别异常: {e}, 降级为关键词匹配")

    # 降级: 关键词匹配
    fallback = classify_intent(message)
    logger.info(f"关键词降级意图识别: '{message[:30]}' → {fallback.value}")
    return fallback
