"""
Java 后端 API 客户端 — 查询 + 写操作 (Agent 工具调用)。
所有接口路径已对齐 Java 后端实际 Controller。
写操作需要用户 JWT token (通过 Authorization header 传递)。
"""
import httpx
from typing import Optional
from app.utils.config import settings
from app.utils.logger import logger


class JavaBackendClient:
    """
    Java 后端 HTTP API 客户端:
    - 查询类: 菜品/订单/评价/地址/骑手位置
    - 写操作: 加购物车/下单/取消/退款/评价 (需要 token)
    """

    def __init__(self, base_url: str = ""):
        self.base_url = base_url or settings.java_backend_url
        self.client = httpx.AsyncClient(base_url=self.base_url, timeout=10.0, proxy=None)
        logger.info("Java 后端客户端初始化: base_url=%s", self.base_url)

    def _headers(self, token: str = "") -> dict:
        """构建请求头, 带上用户 JWT token"""
        headers = {"Content-Type": "application/json"}
        if token:
            headers["Authorization"] = f"Bearer {token}"
        return headers

    # ============================================
    # 查询类 (知识库初始化用, 不需要 token)
    # ============================================

    async def fetch_user_info(self, user_id: int) -> Optional[dict]:
        """查询用户信息 (通过订单历史推断)"""
        logger.info("Java 后端查询用户(通过订单): user_id=%s", user_id)
        try:
            response = await self.client.get(
                "/api/user/order/page",
                params={"page": 1, "pageSize": 1, "userId": user_id}
            )
            if response.status_code == 200:
                data = response.json()
                return {
                    "user_id": user_id,
                    "has_orders": bool(data.get("data", {}).get("records")),
                }
        except Exception as e:
            logger.error(f"Java 后端查询用户失败: {e}")
        return None

    async def fetch_all_menus(self) -> list[dict]:
        """拉取全量菜品 (冷启动初始化用)"""
        logger.info("Java 后端拉取全量菜品")
        try:
            cat_resp = await self.client.get("/api/user/dish/category/list")
            categories = []
            if cat_resp.status_code == 200:
                categories = cat_resp.json().get("data", [])

            all_dishes = []
            if categories:
                for cat in categories:
                    cat_id = cat.get("id")
                    if cat_id is None:
                        continue
                    resp = await self.client.get(
                        "/api/user/dish/list",
                        params={"categoryId": cat_id}
                    )
                    if resp.status_code == 200:
                        dishes = resp.json().get("data", [])
                        for d in dishes:
                            d["categoryName"] = cat.get("name", "")
                        all_dishes.extend(dishes)
            else:
                logger.warning("无法获取分类列表, 菜品拉取为空")

            logger.info("拉取菜品完成: %d 条", len(all_dishes))
            return all_dishes
        except Exception as e:
            logger.error(f"Java 后端拉取菜品失败: {e}")
        return []

    async def fetch_user_order_history(self, user_id: int) -> list[dict]:
        """获取用户订单历史 (最近 10 个订单)"""
        logger.info("Java 后端获取用户订单历史: user_id=%s", user_id)
        try:
            response = await self.client.get(
                "/api/user/order/page",
                params={"page": 1, "pageSize": 10, "userId": user_id}
            )
            if response.status_code == 200:
                data = response.json()
                return data.get("data", {}).get("records", [])
        except Exception as e:
            logger.error(f"Java 后端获取订单历史失败: {e}")
        return []

    async def fetch_user_reviews(self, user_id: int) -> list[dict]:
        """获取用户评价记录"""
        logger.info("Java 后端获取用户评价: user_id=%s", user_id)
        try:
            response = await self.client.get(
                "/api/user/review/list",
                params={"userId": user_id}
            )
            if response.status_code == 200:
                return response.json().get("data", [])
        except Exception as e:
            logger.error(f"Java 后端获取评价失败: {e}")
        return []

    async def fetch_hot_dishes(self, top_n: int = 10) -> list[dict]:
        """获取热门菜品排行"""
        logger.info("Java 后端获取热门菜品排行")
        try:
            response = await self.client.get("/api/dashboard/dishRanking")
            if response.status_code == 200:
                dishes = response.json().get("data", [])
                return dishes[:top_n]
        except Exception as e:
            logger.error(f"Java 后端获取热门菜品失败: {e}")
        return []

    # ============================================
    # Agent 工具: 菜品查询 (需要 token)
    # ============================================

    async def search_dishes(self, keyword: str, token: str) -> list[dict]:
        """
        按名称搜索菜品 (Agent 工具)
        后端接口: GET /api/user/dish/list?name={keyword}
        """
        logger.info("Agent 工具 - 搜索菜品: keyword=%s", keyword)
        try:
            resp = await self.client.get(
                "/api/user/dish/list",
                params={"name": keyword},
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                dishes = resp.json().get("data", [])
                # 精简返回, 只保留关键字段
                return [
                    {
                        "id": d.get("id"),
                        "name": d.get("name"),
                        "price": d.get("price"),
                        "description": d.get("description", ""),
                    }
                    for d in dishes[:10]  # 最多返回10条
                ]
        except Exception as e:
            logger.error(f"搜索菜品失败: {e}")
        return []

    # ============================================
    # Agent 工具: 购物车管理 (需要 token)
    # ============================================

    async def get_cart_list(self, token: str) -> list[dict]:
        """查询购物车列表 (Agent 工具)"""
        logger.info("Agent 工具 - 查询购物车")
        try:
            resp = await self.client.get(
                "/api/user/cart/list",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data", [])
        except Exception as e:
            logger.error(f"查询购物车失败: {e}")
        return []

    async def add_to_cart(self, dish_id: int, number: int, token: str,
                          setmeal_id: int = None, dish_flavor: str = None) -> dict:
        """添加商品到购物车 (Agent 工具)"""
        logger.info("Agent 工具 - 加购物车: dish_id=%s, number=%s", dish_id, number)
        try:
            body = {"dishId": dish_id, "number": number}
            if setmeal_id:
                body["setmealId"] = setmeal_id
            if dish_flavor:
                body["dishFlavor"] = dish_flavor
            resp = await self.client.post(
                "/api/user/cart/add",
                json=body,
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json()
        except Exception as e:
            logger.error(f"加购物车失败: {e}")
        return {"code": 500, "msg": "加购物车失败"}

    async def clear_cart(self, token: str) -> dict:
        """清空购物车 (Agent 工具)"""
        logger.info("Agent 工具 - 清空购物车")
        try:
            resp = await self.client.delete(
                "/api/user/cart/clear",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json()
        except Exception as e:
            logger.error(f"清空购物车失败: {e}")
        return {"code": 500, "msg": "清空购物车失败"}

    # ============================================
    # Agent 工具: 订单管理 (需要 token)
    # ============================================

    async def get_order_list(self, token: str, status: int = None) -> list[dict]:
        """查询用户订单列表 (Agent 工具)"""
        logger.info("Agent 工具 - 查询订单列表: status=%s", status)
        try:
            params = {"page": 1, "pageSize": 10}
            if status is not None:
                params["status"] = status
            resp = await self.client.get(
                "/api/user/order/page",
                params=params,
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data", {}).get("records", [])
        except Exception as e:
            logger.error(f"查询订单列表失败: {e}")
        return []

    async def get_order_detail(self, order_id: int, token: str) -> Optional[dict]:
        """查询订单详情 (Agent 工具)"""
        logger.info("Agent 工具 - 查询订单详情: order_id=%s", order_id)
        try:
            resp = await self.client.get(
                f"/api/user/order/detail/{order_id}",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data")
        except Exception as e:
            logger.error(f"查询订单详情失败: {e}")
        return None

    async def submit_order(self, address_book_id: int, pay_method: int,
                           items: list[dict], token: str,
                           remark: str = "", amount: float = 0) -> dict:
        """
        提交订单 (Agent 工具)
        items: [{"dishId": 10, "number": 2, "amount": 39.8, "name": "麻辣香锅", "image": "..."}]
        """
        logger.info("Agent 工具 - 提交订单: address_id=%s, items=%d", address_book_id, len(items))
        try:
            body = {
                "addressBookId": address_book_id,
                "payMethod": pay_method,
                "remark": remark,
                "items": items,
                "amount": amount,
            }
            resp = await self.client.post(
                "/api/user/order/submit",
                json=body,
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json()
        except Exception as e:
            logger.error(f"提交订单失败: {e}")
        return {"code": 500, "msg": "提交订单失败"}

    async def cancel_order(self, order_id: int, token: str) -> dict:
        """取消订单 (Agent 工具)"""
        logger.info("Agent 工具 - 取消订单: order_id=%s", order_id)
        try:
            resp = await self.client.put(
                f"/api/user/order/cancel/{order_id}",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json()
        except Exception as e:
            logger.error(f"取消订单失败: {e}")
        return {"code": 500, "msg": "取消订单失败"}

    async def apply_refund(self, order_id: int, reason: str, token: str,
                           images: str = "") -> dict:
        """申请退款 (Agent 工具)"""
        logger.info("Agent 工具 - 申请退款: order_id=%s", order_id)
        try:
            resp = await self.client.put(
                f"/api/user/order/refund/{order_id}",
                json={"reason": reason, "images": images},
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json()
        except Exception as e:
            logger.error(f"申请退款失败: {e}")
        return {"code": 500, "msg": "申请退款失败"}

    # ============================================
    # Agent 工具: 评价管理 (需要 token)
    # ============================================

    async def submit_review(self, order_id: int, rating: int, content: str,
                            token: str, dish_id: int = None) -> dict:
        """提交评价 (Agent 工具)"""
        logger.info("Agent 工具 - 提交评价: order_id=%s, rating=%s", order_id, rating)
        try:
            body = {
                "orderId": order_id,
                "rating": rating,
                "content": content,
                "images": "",
            }
            if dish_id:
                body["dishId"] = dish_id
            resp = await self.client.post(
                "/api/user/review/submit",
                json=body,
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json()
        except Exception as e:
            logger.error(f"提交评价失败: {e}")
        return {"code": 500, "msg": "提交评价失败"}

    # ============================================
    # Agent 工具: 地址管理 (需要 token)
    # ============================================

    async def get_address_list(self, token: str) -> list[dict]:
        """查询地址列表 (Agent 工具)"""
        logger.info("Agent 工具 - 查询地址列表")
        try:
            resp = await self.client.get(
                "/api/user/address/list",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data", [])
        except Exception as e:
            logger.error(f"查询地址列表失败: {e}")
        return []

    async def get_default_address(self, token: str) -> Optional[dict]:
        """查询默认地址 (Agent 工具)"""
        logger.info("Agent 工具 - 查询默认地址")
        try:
            resp = await self.client.get(
                "/api/user/address/default",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data")
        except Exception as e:
            logger.error(f"查询默认地址失败: {e}")
        return None

    # ============================================
    # Agent 工具: 骑手位置 (需要 token)
    # ============================================

    async def get_rider_location(self, order_id: int, token: str) -> Optional[dict]:
        """
        获取骑手实时位置 (Agent 工具)
        返回: {latitude, longitude, distance, estimated_time}
        """
        logger.info("Agent 工具 - 查询骑手位置: order_id=%s", order_id)
        try:
            resp = await self.client.get(
                f"/api/user/order/rider-location/{order_id}",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data")
        except Exception as e:
            logger.error(f"查询骑手位置失败: {e}")
        return None

    # ============================================
    # 管理端数据查询 (需要 admin token)
    # ============================================

    async def admin_get_stats(self, token: str) -> Optional[dict]:
        """管理端: 经营统计 (营业额/订单数/好评率等核心指标)"""
        logger.info("管理端工具 - 经营统计")
        try:
            resp = await self.client.get(
                "/api/dashboard/stats",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data")
        except Exception as e:
            logger.error(f"管理端查询统计失败: {e}")
        return None

    async def admin_get_order_trend(self, token: str, days: int = 7) -> list[dict]:
        """管理端: 订单趋势 (近N天)"""
        logger.info("管理端工具 - 订单趋势: days=%s", days)
        try:
            resp = await self.client.get(
                "/api/dashboard/orderTrend",
                params={"days": days},
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data", [])
        except Exception as e:
            logger.error(f"管理端查询订单趋势失败: {e}")
        return []

    async def admin_get_order_status(self, token: str) -> list[dict]:
        """管理端: 订单状态分布"""
        logger.info("管理端工具 - 订单状态分布")
        try:
            resp = await self.client.get(
                "/api/dashboard/orderStatus",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data", [])
        except Exception as e:
            logger.error(f"管理端查询订单状态失败: {e}")
        return []

    async def admin_get_dish_ranking(self, token: str) -> list[dict]:
        """管理端: 菜品销量排名"""
        logger.info("管理端工具 - 菜品销量排名")
        try:
            resp = await self.client.get(
                "/api/dashboard/dishRanking",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data", [])
        except Exception as e:
            logger.error(f"管理端查询菜品排名失败: {e}")
        return []

    async def admin_get_bad_dish_ranking(self, token: str, top: int = 10) -> list[dict]:
        """管理端: 差评菜品排名"""
        logger.info("管理端工具 - 差评菜品排名: top=%s", top)
        try:
            resp = await self.client.get(
                "/api/dashboard/badDishRanking",
                params={"top": top},
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data", [])
        except Exception as e:
            logger.error(f"管理端查询差评菜品失败: {e}")
        return []

    async def admin_get_alert_data(self, token: str) -> Optional[dict]:
        """管理端: 告警数据 (待接单/待退款/催单)"""
        logger.info("管理端工具 - 告警数据")
        try:
            resp = await self.client.get(
                "/api/dashboard/alertData",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data")
        except Exception as e:
            logger.error(f"管理端查询告警失败: {e}")
        return None

    async def admin_get_efficiency(self, token: str) -> Optional[dict]:
        """管理端: 运营效率 (平均出餐/配送时间等)"""
        logger.info("管理端工具 - 运营效率")
        try:
            resp = await self.client.get(
                "/api/dashboard/efficiency",
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data")
        except Exception as e:
            logger.error(f"管理端查询效率失败: {e}")
        return None

    async def admin_get_statistics(
        self, token: str, mode: str = "single",
        start_date: str = None, end_date: str = None,
        category_id: int = None, keyword: str = None,
    ) -> Optional[dict]:
        """
        管理端: 数据统计 (按日期范围/分类/关键词)
        mode: single/range/category
        start_date/end_date: yyyy-MM-dd
        """
        logger.info("管理端工具 - 数据统计: mode=%s, start=%s, end=%s", mode, start_date, end_date)
        try:
            params = {"mode": mode}
            if start_date:
                params["startDate"] = start_date
            if end_date:
                params["endDate"] = end_date
            if category_id:
                params["categoryId"] = category_id
            if keyword:
                params["keyword"] = keyword
            resp = await self.client.get(
                "/api/statistics/data",
                params=params,
                headers=self._headers(token)
            )
            if resp.status_code == 200:
                return resp.json().get("data")
        except Exception as e:
            logger.error(f"管理端查询统计失败: {e}")
        return None

    def admin_get_excel_url(self, export_type: str) -> str:
        """
        构造 Excel 导出下载 URL (前端直接访问下载)。
        export_type: employees / riders / orders
        """
        return f"{self.base_url}/api/common/excel/export/{export_type}"

    # ============================================
    # 生命周期
    # ============================================

    async def close(self):
        """关闭 HTTP 客户端"""
        await self.client.aclose()
        logger.info("Java 后端 HTTP 客户端已关闭")
