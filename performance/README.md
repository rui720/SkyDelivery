# 苍穹外卖 - 性能工程

## 目录结构

```
performance/
├── jmeter/           # JMeter 压测脚本
│   ├── login-flow.jmx      # 登录认证压测
│   ├── order-flow.jmx      # 订单核心流程压测
│   ├── mixed-workload.jmx  # 混合业务场景压测
│   └── README.md           # 压测执行指南
├── reports/          # 压测报告（gitignored）
│   └── template.md   # 压测报告模板
└── README.md         # 本文件
```

## 压测目标

| 接口 | 目标 QPS | 目标 p99 响应时间 | 说明 |
|------|---------|-------------------|------|
| 员工登录 | > 500 | < 500ms | JWT 签发 + 数据库查询 |
| 分类查询 | > 2000 | < 200ms | Redis 缓存命中 |
| 菜品查询 | > 1500 | < 300ms | Redis 缓存命中 |
| 订单列表 | > 500 | < 800ms | 分页查询 + 多表关联 |
| 下单流程 | > 200 | < 1s | 事务 + 库存扣减 + 消息推送 |

## 性能优化策略

### 1. 数据库层
- **HikariCP 连接池调优**：max-pool=50, cachePrepStmts=true, useServerPrepStmts=true
- **SQL 优化**：避免 SELECT *，使用覆盖索引，分页优化
- **读写分离**：MySQL 主从复制，读请求走从库

### 2. 缓存层
- **Redis 多级缓存**：热点数据（分类、菜品）使用 @Cacheable 注解
- **缓存预热**：项目启动时自动加载热门分类和菜品到缓存
- **缓存策略**：allkeys-lru 淘汰策略 + 过期时间 TTL

### 3. 应用层
- **Tomcat 线程池调优**：max=200, min-spare=20, accept-count=100
- **WebSocket 性能**：连接池化管理，心跳检测
- **异步处理**：订单超时使用 RabbitMQ 延迟队列，避免定时轮询

### 4. 架构层
- **水平扩展**：后端无状态设计，可多实例部署
- **Nginx 反向代理**：负载均衡 + 静态文件缓存
- **CDN 加速**：静态资源（图片、CSS/JS）走 CDN

## 压测报告模板

每次压测后，将结果填入 `reports/template.md` 并保存为 `reports/YYYY-MM-DD-scenario.md`。