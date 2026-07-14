"""
AI 客服 Agent 完整测试 — 自动生成 JWT token, 测试全流程
用法: D:\Computer\Conda_Miniconda\data\envs\sky-ai-env\python.exe test_agent.py
"""
import requests
import time
import jwt  # PyJWT
import json

BASE_URL = "http://127.0.0.1:8000"
JAVA_BACKEND_URL = "http://127.0.0.1:8080"

# JWT 配置 (与 Java 后端 application-local.properties 一致)
JWT_SECRET = "c2t5LXRha2Utb3V0LWp3dC1zZWNyZXQta2V5LTIwMjY="
TEST_USER_ID = 1


def generate_token(user_id: int = TEST_USER_ID) -> str:
    """生成用户 JWT token (与 Java 后端 JwtUtil.generateUserToken 一致)"""
    payload = {
        "userId": user_id,
        "openid": f"test_{user_id}",
        "name": f"测试用户{user_id}",
        "type": "user",
        "sub": str(user_id),
        "iat": int(time.time()),
        "exp": int(time.time()) + 86400,  # 24小时
    }
    token = jwt.encode(payload, JWT_SECRET, algorithm="HS256")
    return token


def test_api(name: str, message: str, token: str = "", user_id: int = TEST_USER_ID):
    """测试单个用例"""
    print(f"\n{'='*70}")
    print(f"测试: {name}")
    print(f"用户: {message}")
    print(f"{'='*70}")

    payload = {
        "user_id": user_id,
        "session_id": f"agent-test-{int(time.time())}",
        "message": message,
        "token": token,
    }

    try:
        start = time.time()
        resp = requests.post(f"{BASE_URL}/api/chat", json=payload, timeout=90)
        elapsed = time.time() - start

        if resp.status_code == 200:
            data = resp.json()
            print(f"意图:   {data.get('intent', 'N/A')}")
            print(f"来源:   {data.get('sources', [])}")
            print(f"回复:   {data.get('reply', '')}")
            print(f"耗时:   {elapsed:.2f}s")
            return data
        else:
            print(f"HTTP错误: {resp.status_code}")
            print(resp.text)
    except Exception as e:
        print(f"异常: {e}")
    return None


def main():
    print("=" * 70)
    print("苍穹外卖 AI 客服 Agent - 完整测试")
    print("=" * 70)

    # 1. 健康检查
    try:
        resp = requests.get(f"{BASE_URL}/health", timeout=5)
        print(f"AI服务状态: {resp.json()['status']}")
    except:
        print("AI服务未启动!")
        return

    # 2. Java 后端检查
    try:
        resp = requests.get(f"{JAVA_BACKEND_URL}/actuator/health", timeout=5)
        print(f"后端状态:   {resp.json().get('status', 'unknown')}")
    except:
        print("后端未启动, Agent 写操作将失败")

    # 3. 生成 token
    token = generate_token()
    print(f"测试Token: {token[:50]}...")

    # 4. Agent 操作测试
    print(f"\n{'='*70}")
    print("Phase 1: Agent 操作测试 (需要 Java 后端)")
    print(f"{'='*70}")

    test_api("1. 搜索菜品", "帮我搜索一下有没有麻辣香锅", token)
    time.sleep(1)

    test_api("2. 查询购物车", "我购物车里有什么", token)
    time.sleep(1)

    test_api("3. 加购物车", "帮我加一份鱼香肉丝到购物车", token)
    time.sleep(1)

    test_api("4. 再查购物车", "现在购物车里有什么", token)
    time.sleep(1)

    test_api("5. 查订单列表", "我有哪些订单", token)
    time.sleep(1)

    test_api("6. 查默认地址", "我的默认收货地址是什么", token)
    time.sleep(1)

    test_api("7. 查骑手位置", "骑手到哪了？还有多久送达？我的订单号是1", token)
    time.sleep(1)

    test_api("8. 取消订单", "帮我取消订单号1", token)
    time.sleep(1)

    test_api("9. 提交评价", "我要给订单1打5星好评，味道很好", token)
    time.sleep(1)

    test_api("10. 清空购物车", "帮我清空购物车", token)

    # 5. 对话/查询测试
    print(f"\n{'='*70}")
    print("Phase 2: 对话/查询测试 (RAG + LLM)")
    print(f"{'='*70}")

    test_api("11. 菜品推荐", "有什么好吃的菜品推荐？", token)
    time.sleep(1)

    test_api("12. 政策咨询", "你们的配送范围是多少公里？", token)
    time.sleep(1)

    test_api("13. 闲聊", "你好呀，今天天气怎么样", token)

    print(f"\n{'='*70}")
    print("测试完成!")
    print(f"{'='*70}")


if __name__ == "__main__":
    main()
