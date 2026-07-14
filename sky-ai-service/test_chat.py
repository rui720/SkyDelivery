"""
AI 客服 Agent 测试脚本 — 覆盖对话 + Agent 操作场景
用法: D:\Computer\Conda_Miniconda\data\envs\sky-ai-env\python.exe test_chat.py
"""
import requests
import time

BASE_URL = "http://127.0.0.1:8000"

# ========== 测试用例 ==========
TEST_CASES = [
    # --- Agent 操作类 ---
    {
        "name": "1. Agent 下单",
        "message": "帮我点一份麻辣香锅",
        "token": "",  # 需要 Java 后端的 JWT token
    },
    {
        "name": "2. Agent 查购物车",
        "message": "我购物车里有什么？",
        "token": "",
    },
    {
        "name": "3. Agent 取消订单",
        "message": "帮我取消订单12345",
        "token": "",
    },
    {
        "name": "4. Agent 提交评价",
        "message": "我要给订单100打5星好评，菜品味道很好",
        "token": "",
    },
    {
        "name": "5. Agent 查骑手位置",
        "message": "骑手到哪了？还有多久送达？订单号12345",
        "token": "",
    },
    {
        "name": "6. Agent 清空购物车",
        "message": "帮我清空购物车",
        "token": "",
    },
    # --- 对话/查询类 ---
    {
        "name": "7. 菜品推荐",
        "message": "有什么好吃的菜品推荐？",
        "token": "",
    },
    {
        "name": "8. 政策咨询",
        "message": "你们的配送范围是多少公里？",
        "token": "",
    },
    {
        "name": "9. 闲聊",
        "message": "你好呀",
        "token": "",
    },
]


def run_test(case: dict, session_id: str, user_id: int = 1):
    """执行单个测试用例"""
    print(f"\n{'='*60}")
    print(f"测试: {case['name']}")
    print(f"用户: {case['message']}")
    if case.get("token"):
        print(f"Token: {case['token'][:20]}...")
    print(f"{'='*60}")

    payload = {
        "user_id": user_id,
        "session_id": session_id,
        "message": case["message"],
        "token": case.get("token", ""),
    }

    try:
        start = time.time()
        resp = requests.post(f"{BASE_URL}/api/chat", json=payload, timeout=60)
        elapsed = time.time() - start

        if resp.status_code == 200:
            data = resp.json()
            print(f"意图: {data.get('intent', 'N/A')}")
            print(f"来源: {data.get('sources', [])}")
            print(f"回复: {data.get('reply', '')}")
            print(f"耗时: {elapsed:.2f}s")
        else:
            print(f"HTTP错误: {resp.status_code}")
            print(resp.text)
    except requests.exceptions.ConnectionError:
        print("连接失败! 请确认 AI 客服服务已启动")
    except requests.exceptions.Timeout:
        print("请求超时! (60s)")
    except Exception as e:
        print(f"异常: {e}")


def main():
    print("=" * 60)
    print("苍穹外卖 AI 客服 Agent - 测试脚本")
    print("=" * 60)

    # 健康检查
    try:
        resp = requests.get(f"{BASE_URL}/health", timeout=5)
        if resp.status_code == 200:
            print(f"服务状态: {resp.json()['status']}")
        else:
            print("服务异常")
            return
    except requests.exceptions.ConnectionError:
        print("无法连接! 请先启动:")
        print("  cd sky-ai-service")
        print("  python -m uvicorn app.main:app --host 0.0.0.0 --port 8000")
        return

    session_id = "agent-test-001"
    for case in TEST_CASES:
        run_test(case, session_id)
        time.sleep(1)

    print(f"\n{'='*60}")
    print("测试完成!")
    print(f"{'='*60}")
    print("\n提示: Agent 操作类测试(1-6)需要 Java 后端运行 + 有效 token")
    print("      对话类测试(7-9)不需要 token")


if __name__ == "__main__":
    main()
