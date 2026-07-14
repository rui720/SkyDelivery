from collections import Counter
from typing import List, Dict, Any

from app.clients.java_backend import JavaBackendClient
from app.rag.retriever import Retriever
from app.utils.logger import logger


class Recommender:
    """
    推荐模块：基于用户行为数据和语义检索生成个性化菜品推荐
    
    推荐策略：
    1. 基于历史订单：统计用户购买过的菜品，找出偏好类别
    2. 基于评价数据：用户打高分的菜品所属类别权重更高
    3. 基于热门排行：结合店铺销量排名做热门推荐
    4. 基于语义检索：根据用户偏好关键词做相似菜品匹配
    
    返回格式：
    {
        "personalized": [...],  // 个性化推荐 (基于用户历史)
        "popular": [...],       // 热门推荐 (基于销量)
        "similar": [...]        // 相似推荐 (基于语义匹配)
    }
    """

    def __init__(self):
        self.java_backend = JavaBackendClient()
        self.retriever = Retriever()

    async def recommend(self, user_id: int, top_n: int = 5) -> Dict[str, Any]:
        """
        生成综合推荐结果
        
        :param user_id: 用户ID
        :param top_n: 每种推荐类型返回数量
        :return: 推荐结果字典
        """
        logger.info(f"生成推荐: user_id={user_id}, top_n={top_n}")

        # 并行获取多源数据
        orders_task = self.java_backend.fetch_user_order_history(user_id)
        reviews_task = self.java_backend.fetch_user_reviews(user_id)
        hot_task = self.java_backend.fetch_hot_dishes()

        orders = await orders_task
        reviews = await reviews_task
        hot_dishes = await hot_task

        # 1. 个性化推荐：基于用户购买历史和评价偏好
        personalized = self._build_personalized_recommendation(
            orders, reviews, hot_dishes, top_n
        )

        # 2. 热门推荐：直接取销量排名
        popular = self._build_popular_recommendation(hot_dishes, top_n)

        # 3. 相似推荐：基于用户偏好的语义匹配
        user_preferences = self._extract_user_preferences(orders, reviews)
        similar = await self._build_similar_recommendation(user_preferences, top_n)

        return {
            "personalized": personalized,
            "popular": popular,
            "similar": similar,
            "user_preferences": user_preferences,
        }

    def _extract_user_preferences(self, orders: List[Dict], reviews: List[Dict]) -> Dict[str, Any]:
        """
        从订单和评价中提取用户偏好
        
        :return: 用户偏好字典，包含喜欢的菜品、类别、口味关键词等
        """
        preferences = {
            "liked_dishes": [],
            "liked_categories": [],
            "disliked_dishes": [],
            "taste_keywords": [],
        }

        # 从订单中提取购买过的菜品和类别
        dish_counter = Counter()
        category_counter = Counter()

        for order in orders:
            if "details" in order:
                for detail in order["details"]:
                    dish_name = detail.get("dishName", "") or detail.get("name", "")
                    category = detail.get("category", "") or detail.get("dishCategory", "")
                    
                    if dish_name:
                        dish_counter[dish_name] += 1
                    if category:
                        category_counter[category] += 1

        # 从评价中提取喜欢/不喜欢的菜品和口味关键词
        for review in reviews:
            rating = review.get("rating", 0)
            dish_name = review.get("dishName", "") or review.get("dish_name", "")
            content = review.get("content", "")

            if rating >= 4 and dish_name:
                preferences["liked_dishes"].append(dish_name)
            elif rating <= 2 and dish_name:
                preferences["disliked_dishes"].append(dish_name)

            # 简单的口味关键词提取（实际生产中可用 NLP）
            taste_terms = ["辣", "微辣", "不辣", "清淡", "酸甜", "咸", "麻", "香"]
            for term in taste_terms:
                if term in content:
                    preferences["taste_keywords"].append(term)

        # 按购买频率排序的偏好类别
        preferences["liked_categories"] = [cat for cat, _ in category_counter.most_common(3)]
        preferences["frequent_dishes"] = [dish for dish, _ in dish_counter.most_common(5)]

        return preferences

    def _build_personalized_recommendation(
        self,
        orders: List[Dict],
        reviews: List[Dict],
        hot_dishes: List[Dict],
        top_n: int,
    ) -> List[Dict]:
        """
        构建个性化推荐列表
        
        策略：根据用户购买频率和评价偏好，从热门菜品中筛选
        """
        preferences = self._extract_user_preferences(orders, reviews)
        liked_categories = preferences["liked_categories"]
        liked_dishes = preferences["liked_dishes"]
        disliked_dishes = preferences["disliked_dishes"]
        frequent_dishes = preferences["frequent_dishes"]

        recommended = []
        seen_dishes = set(frequent_dishes) | set(disliked_dishes)

        for dish in hot_dishes:
            if len(recommended) >= top_n:
                break

            dish_name = dish.get("name", "") or dish.get("dishName", "")
            category = dish.get("category", "") or dish.get("dishCategory", "")

            # 跳过已购买过或明确不喜欢的菜品
            if dish_name in seen_dishes:
                continue

            # 优先推荐用户偏好类别的菜品
            if category in liked_categories:
                recommended.append(dish)
                seen_dishes.add(dish_name)

        # 如果偏好类别推荐不够，补充其他热门菜品
        for dish in hot_dishes:
            if len(recommended) >= top_n:
                break

            dish_name = dish.get("name", "") or dish.get("dishName", "")
            if dish_name not in seen_dishes:
                recommended.append(dish)
                seen_dishes.add(dish_name)

        return recommended[:top_n]

    def _build_popular_recommendation(self, hot_dishes: List[Dict], top_n: int) -> List[Dict]:
        """
        构建热门推荐列表
        """
        return hot_dishes[:top_n]

    async def _build_similar_recommendation(
        self, user_preferences: Dict[str, Any], top_n: int
    ) -> List[Dict]:
        """
        构建相似推荐列表
        
        策略：基于用户偏好的菜品名称和口味关键词做语义检索
        """
        # 构建查询关键词
        query_terms = []
        if user_preferences.get("frequent_dishes"):
            query_terms.extend(user_preferences["frequent_dishes"][:3])
        if user_preferences.get("liked_dishes"):
            query_terms.extend(user_preferences["liked_dishes"][:2])
        if user_preferences.get("taste_keywords"):
            query_terms.extend(user_preferences["taste_keywords"])

        if not query_terms:
            return []

        # 组合查询
        query = " ".join(query_terms)
        results = await self.retriever.search(query, top_k=top_n * 2)

        # 去重并返回
        seen = set()
        similar = []
        for doc in results:
            dish_name = doc.get("name", "") or doc.get("dishName", "")
            if dish_name and dish_name not in seen:
                seen.add(dish_name)
                similar.append(doc)
                if len(similar) >= top_n:
                    break

        return similar
