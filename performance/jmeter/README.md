# 苍穹外卖 - 性能压测指南

## 前置条件

1. 安装 [JMeter 5.6+](https://jmeter.apache.org/download_jmeter.cgi)
2. 确保后端服务已启动（本地开发 或 docker compose）
3. 确保测试数据已初始化

## 压测脚本说明

| 脚本文件 | 测试目标 | 主要接口 |
|---------|---------|---------|
| `login-flow.jmx` | 登录认证流程 | 员工登录、JWT 鉴权 |
| `category-query.jmx` | 分类查询 | 分类列表查询（Redis 缓存命中） |
| `order-flow.jmx` | 订单核心流程 | 创建订单、查询订单、订单状态流转 |
| `mixed-workload.jmx` | 混合业务场景 | 模拟真实用户操作组合 |

## 运行方式

### 方式一：使用 JMeter GUI（调试用）

```bash
# 打开 JMeter GUI，再打开 .jmx 文件运行
jmeter
```

### 方式二：命令行压测（生产用）

```bash
# 基础压测（10 线程，循环 10 次，共 100 请求）
jmeter -n -t login-flow.jmx -l results/login-report.jtl

# 进阶：自定义并发数
jmeter -n -t order-flow.jmx -Jthreads=50 -Jduration=120 -l results/order-report.jtl

# 生成 HTML 报告
jmeter -n -t mixed-workload.jmx -l results/mixed-report.jtl -e -o results/mixed-report/
```

## 参数说明

所有脚本支持以下可配置参数（通过 `-J` 传入）：

| 参数名 | 默认值 | 说明 |
|--------|--------|------|
| `host` | `localhost` | 目标服务器地址 |
| `port` | `80` | 目标服务器端口 |
| `threads` | `10` | 并发线程数 |
| `duration` | `60` | 压测持续时间（秒） |
| `rampup` | `5` | 线程启动时间（秒） |

## 压测场景建议

### 场景 1：轻量压测（验证基本性能）
```bash
jmeter -n -t mixed-workload.jmx -Jthreads=20 -Jduration=60 -l results/light-report.jtl -e -o results/light-report/
```

### 场景 2：中等压测（识别瓶颈）
```bash
jmeter -n -t mixed-workload.jmx -Jthreads=100 -Jduration=180 -l results/medium-report.jtl -e -o results/medium-report/
```

### 场景 3：高压压测（极限测试）
```bash
jmeter -n -t order-flow.jmx -Jthreads=500 -Jduration=300 -l results/heavy-report.jtl -e -o results/heavy-report/
```

## 性能指标参考

| 指标 | 优秀 | 良好 | 需优化 |
|------|------|------|--------|
| 响应时间 (p50) | < 200ms | < 500ms | > 1s |
| 响应时间 (p99) | < 500ms | < 2s | > 5s |
| QPS | > 1000 | > 500 | < 100 |
| 错误率 | < 0.1% | < 1% | > 5% |
| CPU 使用率 | < 60% | < 80% | > 90% |
| 内存使用率 | < 70% | < 85% | > 95% |