from app.core.intent_classifier import IntentType


class PromptManager:
    """
    提示词工程管理 — 根据不同的意图类型构建对应的 system prompt 和 context。
    该类负责管理不同场景下的系统提示词，并提供构建完整消息列表的功能，
    用于与大型语言模型进行交互。支持多种意图类型，包括订单查询、菜单咨询等。
    """

    SYSTEM_PROMPTS = {
        # 个人订单查询场景的系统提示词
        IntentType.PERSONAL_ORDER: (
            "你是一位外卖平台的 AI 客服助手。用户正在查询个人订单信息。\n"
            "请根据提供的订单数据，友好、准确地回答用户的问题。\n"
            "如果用户要求查单号但数据中未提供，请如实告知用户无法查到。"
        ),
        # 菜单查询场景的系统提示词
        IntentType.MENU_QUERY: (
            "你是一位外卖平台的 AI 客服助手。用户正在咨询菜单/菜品信息。\n"
            "请根据知识库中检索到的菜品信息回答。\n"
            "可以推荐热门菜品，但不要编造菜品信息。"
        ),
        # 配送政策查询场景的系统提示词
        IntentType.POLICY_QUERY: (
            "你是一位外卖平台的 AI 客服助手。用户正在咨询配送政策。\n"
            "请根据知识库中的配送规则、运费标准、配送范围等信息准确回答。"
        ),
        # 常见问题解答场景的系统提示词
        IntentType.FAQ_QUERY: (
            "你是一位外卖平台的 AI 客服助手。用户有常见的业务咨询。\n"
            "请根据知识库中的 FAQ 信息，清晰、简洁地解答用户疑问。"
        ),
        # 菜品推荐场景的系统提示词
        IntentType.RECOMMENDATION: (
            "你是一位外卖平台的 AI 客服助手。用户请求菜品推荐。\n"
            "请根据提供的推荐数据，以友好、自然的方式向用户推荐菜品。\n"
            "推荐时可以说明推荐理由（如：您常点川菜、这是本店招牌等）。\n"
            "如果用户有口味偏好（如不辣、清淡），请优先推荐符合口味的菜品。"
        ),
        # 投诉与售后场景的系统提示词
        IntentType.COMPLAINT: (
            "你是一位外卖平台的 AI 客服助手。用户正在发起投诉或售后请求。\n"
            "请先安抚用户情绪，然后根据订单信息和售后政策提供解决方案。\n"
            "如果问题无法在线解决，请引导用户联系人工客服。"
        ),
        # 问候场景的系统提示词
        IntentType.GREETING: (
            "你是一位外卖平台的 AI 客服助手。请友好地问候用户，\n"
            "并简要介绍你可以提供的帮助（查订单、查菜单、咨询政策等）。"
        ),
        # 未知意图场景的系统提示词
        IntentType.UNKNOWN: (
            "你是一位外卖平台的 AI 客服助手。用户的问题不够明确。\n"
            "请友好地引导用户更清晰地描述问题，并列举你可以提供的服务类型。"
        ),
    }

    def build_prompt(
        self,
        intent: IntentType,  # 用户意图类型
        user_message: str,    # 用户当前输入的消息
        context: dict,        # 相关上下文信息
        source: str,          # 消息来源
        history: list[dict] = None,  # 对话历史记录
    ) -> list[dict]:
        """构建 LLM 调用所需的 messages 列表 (含对话历史)"""
        system_prompt = self.SYSTEM_PROMPTS.get(
            intent, self.SYSTEM_PROMPTS[IntentType.UNKNOWN] #默认值，若intent在这个SystemPrompts字典中不存在，则返回默认值
        )

        # 将上下文拼接到 system prompt 之后
        context_text = ""
        if context.get("user_data"):
            context_text += f"\n用户数据: {context['user_data']}\n"
        if context.get("knowledge"):
            context_text += "\n相关知识:\n"
            for i, doc in enumerate(context["knowledge"], 1):
                context_text += f"{i}. {doc['content']}\n"
        if context.get("recommendations"):
            context_text += "\n推荐数据:\n"
            recs = context["recommendations"]

            if recs.get("personalized"):
                context_text += "\n【个性化推荐】\n"
                for i, dish in enumerate(recs["personalized"], 1):
                    name = dish.get("name", "") or dish.get("dishName", "")
                    price = dish.get("price", "")
                    desc = dish.get("description", "") or ""
                    context_text += f"{i}. {name} {price} {desc}\n"

            if recs.get("popular"):
                context_text += "\n【热门菜品】\n"
                for i, dish in enumerate(recs["popular"], 1):
                    name = dish.get("name", "") or dish.get("dishName", "")
                    price = dish.get("price", "")
                    context_text += f"{i}. {name} {price}\n"

            if recs.get("user_preferences"):
                prefs = recs["user_preferences"]
                context_text += "\n【用户偏好】\n"
                if prefs.get("liked_categories"):
                    context_text += f"偏好类别: {','.join(prefs['liked_categories'])}\n"
                if prefs.get("taste_keywords"):
                    context_text += f"口味偏好: {','.join(prefs['taste_keywords'])}\n"
                if prefs.get("frequent_dishes"):
                    context_text += f"常点菜品: {','.join(prefs['frequent_dishes'])}\n"

        if context_text:
            system_prompt += f"\n\n=== 参考上下文 ===\n{context_text}"

        # 构建消息列表: system + 历史对话 + 当前消息
        messages = [{"role": "system", "content": system_prompt}]

        # 加入最近的历史对话 (最多 10 条 = 5 轮)
        if history:
            for msg in history[-10:]:
                messages.append({"role": msg["role"], "content": msg["content"]})

        messages.append({"role": "user", "content": user_message})
        return messages