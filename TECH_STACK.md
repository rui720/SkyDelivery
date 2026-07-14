# 苍穹外卖 - 项目技术栈总览

> 本文档系统梳理苍穹外卖项目所使用的全部技术栈，涵盖后端、前端、小程序、AI 客服、DevOps、监控、安全等七大领域，共计 **45+ 项技术**。
> 每项技术包含：**版本 / 用途 / 选择理由 / 对比同类技术的优势**。

---

## 一、项目架构总览

苍穹外卖是一个多端外卖平台，由四端 + 一个 AI 微服务组成：

| 模块 | 目录 | 技术定位 |
|------|------|----------|
| 管理端 (Admin SPA) | `front/` | Vue 3 + TypeScript + Vite 桌面端后台 |
| 用户端 (Customer) | `user-front/` | 微信小程序原生 + Vant Weapp |
| 骑手端 (Rider) | `rider-front/` | 微信小程序原生 + Vant Weapp |
| 后端服务 (Backend) | `rear-end/sky-take-out/` | Spring Boot 3.2.5 / Java 17 / Maven 多模块 |
| AI 智能客服 (AI Service) | `sky-ai-service/` | Python FastAPI + RAG 架构 |

后端通过 `/api/` REST 接口和 `/ws/` WebSocket 同时服务三端，AI 服务通过 RabbitMQ 与后端解耦。

---

## 二、后端技术栈（Java / Spring Boot）

### 2.1 基础框架

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Spring Boot** | 3.2.5 | 应用主框架，IoC 容器、自动配置 | 业界 Java 后端事实标准，开箱即用 | 相比 Spring MVCXML 配置，零配置启动；相比 Solon/Quarkus 生态更完善 |
| **Java** | 17 (LTS) | 开发语言 | 长期支持版本，records/密封类/模式匹配 | 相比 Java 8 性能提升 15%+，GC 更优；相比 Java 21 生态兼容性更稳 |
| **Maven** | 3.9+ | 项目构建、依赖管理 |约定优于配置，依赖管理稳定 | 相比 Gradle 学习曲线更平缓，企业项目应用更广 |
| **Spring Boot DevTools** | — | 热部署 | 开发期自动重启 | 相比 JRebel 免费且足够用 |

### 2.2 ORM 与数据库

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **MyBatis-Plus** | 3.5.15 | ORM 框架，通用 CRUD、条件构造器、分页 | 国内主流，代码量极少 | 相比 MyBatis 自带 CRUD 无需手写；相比 JPA/Hibernate SQL 控制力更强 |
| **MyBatis-Plus Generator** | 3.5.15 | 代码生成器（Controller/Service/Mapper） | 一键生成完整分层代码 | 相比手写效率提升 10 倍 |
| **Velocity** | 2.3 | 代码生成模板引擎 | MyBatis-Plus 默认模板引擎 | 相比 FreeMarker 轻量 |
| **PageHelper** | 2.1.0 | 物理分页插件 | 兼容老代码分页 | 与 MyBatis-Plus 分页插件互补 |
| **MySQL** | 8.0 | 关系型数据库 | 主流开源数据库，支持窗口函数/CTE/JSON | 相比 PostgreSQL 国内云服务支持更好；相比 Oracle 免费开源 |
| **HikariCP** | 默认 | 数据库连接池 | Spring Boot 默认，性能最优 | 相比 Druid 性能高 30%+；Druid 监控强但占用高 |
| **Redis** | 7.x | 缓存 / 分布式锁 / 骑手实时位置 | 内存级性能，单线程无锁 | 相比 Memcached 支持多种数据结构；相比 KeyDB 生态更稳 |

### 2.3 缓存与限流

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Spring Cache** | — | 声明式缓存注解（`@Cacheable`/`@CacheEvict`/`@CachePut`） | 业务代码与缓存解耦，企业级标准 | 相比 `RedisCacheUtil` 手动封装更声明式、可维护；切换底层缓存零成本 |
| **Spring Data Redis + Lettuce** | — | Redis 客户端 | 基于 Netty 异步非阻塞，线程安全 | 相比 Jedis 性能更高、连接复用更好 |
| **commons-pool2** | — | Lettuce 连接池 | 连接复用，避免频繁建连 | 必备组件 |
| **Redis Lua 脚本（DefaultRedisScript）** | — | 登录限流原子操作 | 消除"检查+自增"竞态条件 | 相比 Redis 计数器非原子操作，避免并发下限流失效 |

### 2.4 消息队列与异步

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **RabbitMQ** | 3.13 | 异步消息、延迟队列（订单超时取消） | 路由灵活，管理界面完善 | 相比 Kafka 更适合业务消息（非日志流）；相比 RocketMQ 部署更简单 |
| **Spring AMQP** | 3.1.4 | RabbitMQ 集成 | 注解式监听 `@RabbitListener` | 相比手动 ACK 编码量少 80% |

### 2.5 实时通信

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Spring WebSocket** | — | 实时推送（12 种消息类型） | 原生支持，与 Spring 生态无缝 | 相比 Netty 自建编码量少；相比 STOMP 更灵活 |
| **WebSocket 三角色 Session 池** | — | admin/user/rider 独立通道 | 角色隔离，定向推送 | 业务定制化设计 |

### 2.6 安全认证

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **JWT (jjwt)** | 0.12.5 | Token 签发与验证，admin/user/rider 三角色 | 无状态认证，水平扩展友好 | 相比 Session 无需服务端存储；相比 OAuth2 简单轻量 |
| **Spring Security Crypto** | — | BCrypt 密码加密 | 仅引入 crypto 模块避免 Security 自动配置干扰 | 相比 MD5/SHA 抗彩虹表；自带盐值 |
| **JWT 拦截器（JwtInterceptor）** | — | 角色级访问控制 | 基于注解 `@AutoFill`/`@SuperAdmin` 灵活 | 业务定制 |

### 2.7 第三方服务集成

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **阿里云 OSS SDK** | 3.18.1 | 图片存储与访问 | 国内 CDN 加速好 | 相比七牛生态更全；相比自建 MinIO 免运维 |
| **Alipay SDK** | 4.40.251.ALL | 支付宝沙箱支付 | 沙箱环境便于演示 | 相比微信支付接入更简单 |
| **阿里云 SMS SDK** | 3.1.0 | 短信验证码 | 国内到达率高 | 相比腾讯云 SMS 价格略高但更稳 |
| **RestTemplate** | — | 微信登录 code2session 调用 | Spring 内置 | 相比 WebClient 同步更易调试 |

### 2.8 API 文档与工具

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **SpringDoc OpenAPI (Swagger)** | 2.3.0 | 接口文档自动生成 | Spring Boot 3.x 适配 | 相比 springfox 持续维护；相比 Apifox 自动同步 |
| **Apache POI** | 5.2.5 | Excel 导入导出（员工/骑手/订单） | Java 生态 Excel 事实标准 | 相比 EasyExcel 功能更全；POI 内存略高但数据量小 |
| **Lombok** | 1.18.30 | 简化代码（`@Data`/`@Slf4j`） | 减少样板代码 | 相比手写 getter/setter 代码量减半 |
| **Hutool** | 5.8.42 | 通用工具库 | 国内常用，工具齐全 | 相比 Apache Commons 中文友好 |
| **Jackson + jsr310** | — | JSON 序列化与时间处理 | Spring Boot 默认 | 相比 Fastjson 安全无漏洞 |
| **Spring Boot Validation** | — | 参数校验（`@NotBlank`/`@NotNull`） | JSR-380 标准 | 相比手写 if 校验声明式 |

### 2.9 AOP 与定时任务

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Spring AOP + AspectJ** | — | 操作日志、权限校验、登录限流切面 | 横切关注点解耦 | 相比硬编码业务代码零侵入 |
| **Spring Task (@Scheduled)** | — | 订单超时自动取消 | 内置 cron 表达式 | 相比 XXL-Job 无需额外部署，单机足够 |

### 2.10 监控与运维

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Spring Boot Actuator** | — | 健康检查、指标暴露 | Spring 原生 | 相比自建监控零成本 |
| **Micrometer + Prometheus Registry** | — | 应用监控指标 | 业界 metric 事实标准 | 相比 Dropwizard Metrics 生态更广 |

### 2.11 测试

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **spring-boot-starter-test** | — | 集成测试 | Spring 官方 | — |
| **Mockito** | — | 单元测试 Mock | Java 生态主流 | 相比 PowerMock API 更简洁 |

---

## 三、管理端前端技术栈（Vue 3 + TypeScript）

### 3.1 核心框架

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Vue** | 3.5.29 | 前端 MVVM 框架 | Composition API + 性能提升 | 相比 Vue 2 性能提升 2 倍；相比 React 学习曲线更平缓 |
| **TypeScript** | 5.9.3 | 类型安全 | 大型项目必备 | 相比 JS 重构无压力，IDE 智能提示完整 |
| **Vite** | 7.3.1 | 开发服务器与构建 | 基于 ESBuild，启动 < 1s | 相比 Webpack 启动快 100 倍；HMR 即时 |
| **Vue Router** | 5.0.3 | 前端路由 | Vue 官方推荐 | 相比自建 hash 路由支持懒加载/守卫 |
| **Pinia** | 3.0.4 | 全局状态管理 | Vue 3 官方推荐 | 相比 Vuex API 更简洁，TS 支持更好 |

### 3.2 UI 与可视化

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Element Plus** | 2.13.5 | 桌面端组件库 | Vue 3 生态最全 | 相比 Ant Design Vue 中文文档更好；相比 Naive UI 组件更全 |
| **@element-plus/icons-vue** | 2.3.2 | 图标库 | 与 Element Plus 配套 | — |
| **ECharts** | 6.0.0 | 数据可视化 | 国内主流，图表丰富 | 相比 Chart.js 类型更多；相比 D3 上手更快 |
| **SortableJS** | 1.15.7 | 拖拽排序（菜品分类/规格） | 轻量无依赖 | 相比 vuedraggable 更灵活 |

### 3.3 工程化

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Axios** | 1.14.0 | HTTP 请求（拦截器/401 自动跳转） | 浏览器+Node 双端 | 相比 fetch 拦截器/取消/超时更完善 |
| **SCSS (Sass)** | 1.98.0 | CSS 预处理器 | 变量/嵌套/mixin | 相比 Less 功能更强；相比 Stylus 生态更广 |
| **vue-tsc** | 3.2.5 | Vue TypeScript 类型检查 | Vue 官方 | 相比 Vetur 更新更勤 |
| **vite-plugin-vue-devtools** | 8.0.6 | 调试面板 | Vue 3 官方推荐 | 相比 Vue Devtools 浏览器插件功能更全 |
| **npm-run-all2** | 8.0.4 | 脚本并行执行 | 类型检查与构建并行 | 相比 `&&` 串行更快 |

---

## 四、用户/骑手小程序技术栈

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **微信小程序原生框架** | — | 小程序开发 | 官方支持，性能最优 | 相比 Taro/uni-app 无编译损耗，体积更小 |
| **Vant Weapp** | 1.11.7 | 有赞小程序组件库 | 业界主流，组件齐全 | 相比 WeUI 功能更全；相比 ColorUI 维护更勤 |
| **ESLint** | — | 代码检查 | 业界标准 | 相比 JSHint 规则更丰富 |

**用户小程序特性**：
- 静默登录 `wx.login()` → JWT
- 购物车、订单、退款、收藏、评价、优惠券完整流程
- `SKIP_PAYMENT` 测试模式开关

**骑手小程序特性**：
- 10 秒间隔上报 GPS 位置到 Redis
- 待接单/配送中/历史/异常上报 4 个 Tab
- WebSocket 接收新订单/超时提醒

---

## 五、AI 智能客服微服务（Python / FastAPI / RAG）

### 5.1 Web 框架

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Python** | 3.12 | 开发语言 | 性能提升 + match 语句 | 相比 3.10 性能提升 5% |
| **FastAPI** | 0.115.0 | Web 框架 | 异步 + 自动 OpenAPI 文档 | 相比 Flask 原生异步；相比 Django 轻量 |
| **Uvicorn** | 0.32.1 | ASGI 服务器 | 基于 uvloop 高性能 | 相比 Gunicorn 支持异步 |
| **Pydantic** | 2.10.3 | 数据校验 | 性能比 v1 提升 5-50 倍 | 相比 marshmallow 与 FastAPI 深度集成 |
| **pydantic-settings** | 2.6.1 | 环境变量配置管理 | Pydantic 官方 | 相比 python-dotenv 类型安全 |

### 5.2 RAG 核心组件

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **ChromaDB** | 0.5.0+ | 向量数据库（嵌入式持久化） | 轻量零运维，Python 原生 | 相比 Milvus 无需独立部署；相比 Pinecone 本地化无成本 |
| **sentence-transformers** | 3.3.1 | 嵌入模型加载器 | HuggingFace 官方 | 相比 transformers API 更简洁 |
| **bge-large-zh-v1.5** | — | 中文嵌入模型（本地部署于 `./model/`） | MTEB 中文榜首，GPU 加速 | 相比 OpenAI text-embedding-3 免费且本地化 |
| **OpenAI SDK** | 1.51.0 | 调用 DeepSeek LLM | 兼容 OpenAI 协议 | DeepSeek 原生支持，无需切换 SDK |
| **DeepSeek-v4-flash** | — | 大语言模型 | 性价比高，中文能力强 | 相比 GPT-4o 价格低 90%；相比通义千问 API 更稳定 |

### 5.3 RAG 业务模块

| 模块 | 路径 | 用途 |
|------|------|------|
| **意图分类器** | `app/core/intent_classifier.py` | 6 种意图：FAQ/订单查询/政策咨询/投诉/推荐/闲聊 |
| **检索器** | `app/rag/retriever.py` | Chroma 向量检索 + 重排序 |
| **Prompt 管理器** | `app/rag/prompt_manager.py` | 上下文拼接 + Few-shot 模板 |
| **推荐模块** | `app/core/recommender.py` | 整合订单历史 + 评价 + 热门 + 语义检索 |
| **事件监听器** | `app/events/listener.py` | 消费 RabbitMQ 知识更新事件 |
| **知识库更新器** | `app/knowledge/updater.py` | 增量同步 Java 后端数据到 Chroma |
| **主动服务** | `app/proactive/` | 订单提醒、异常告警推送 |

### 5.4 数据与缓存

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Redis** | 5.2.0 | 缓存 LLM 响应、会话上下文 | 与后端共用 Redis 实例 | — |
| **httpx** | 0.27.2 | 调用 Java 后端 API | 异步高性能 | 相比 requests 支持异步 |
| **python-dotenv** | 1.0.1 | 加载 `.env` 配置 | 业界标准 | — |

### 5.5 测试

| 技术 | 版本 | 用途 | 选择理由 |
|------|------|------|----------|
| **pytest** | 8.3.3 | 单元测试 | Python 主流 |
| **pytest-asyncio** | 0.24.0 | 异步测试 | FastAPI 必备 |
| **flake8** | — | 代码检查 | CI 流水线集成 |

### 5.6 RAG 架构特点

**数据分层存储**：
- **MySQL**：结构化数据（订单、评价、用户）→ 通过 Java 后端 API 查询
- **Chroma**：语义数据（菜品描述、政策、FAQ）→ 三个 Collection（`sky_menus`/`sky_policies`/`sky_faqs`）
- **Redis**：LLM 响应缓存、会话上下文

**事件驱动知识更新**：
```
Java 后端数据变更 → RabbitMQ 事件 → AI 服务消费 → 增量更新 Chroma 向量
```

---

## 六、DevOps 与部署

### 6.1 容器化

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Docker** | — | 容器化 | 业界标准 | 相比虚拟机轻量，启动秒级 |
| **Docker 多阶段构建** | — | Node.js 构建前端 → JDK 构建后端 → JRE+Nginx 运行 | 镜像体积最小化 | 最终镜像仅含 JRE+Nginx，体积 < 300MB |
| **Docker Compose** | — | 7 服务编排（MySQL/Redis/RabbitMQ/Backend/AI/Prometheus/Grafana） | 一键启动全栈 | 相比 K8s 单机部署更简单 |

### 6.2 反向代理

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Nginx** | — | 反向代理 + WebSocket 代理 + HTTPS | 业界标准 | 相比 Caddy 生态更成熟；相比 Traefik 资源占用更低 |
| **docker-entrypoint.sh** | — | Nginx + Spring Boot 双启动 | 单容器承载 | 简化部署 |

**Nginx 配置要点**：
- HTTP → HTTPS 强制跳转
- SSL 证书 + TLS 1.2/1.3
- HSTS / X-Frame-Options / X-XSS-Protection 安全头
- WebSocket 超时 30 分钟（`proxy_read_timeout 1800s`）
- 静态文件 `try_files` SPA 路由支持

### 6.3 CI/CD

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **GitHub Actions** | — | CI/CD 流水线 | GitHub 原生集成 | 相比 Jenkins 无需自建；相比 GitLab CI 与 GitHub 仓库无缝 |
| **actions/checkout** | v4 | 拉取代码 | 官方 | — |
| **actions/setup-java** | v4 | Java 环境 | 官方 | — |
| **actions/setup-node** | v4 | Node.js 环境 | 官方 | — |
| **actions/setup-python** | v5 | Python 环境 | 官方 | — |
| **docker/build-push-action** | v6 | 构建并推送镜像 | 官方 | — |
| **GHCR (GitHub Container Registry)** | — | 镜像仓库 | 与 GitHub 集成 | 相比 Docker Hub 无限速 |

**CI/CD 流水线 4 个 Job**：
1. **backend-build**：MySQL+Redis 服务容器 → 编译 → 测试 → 打包 JAR
2. **frontend-build**：Node 22 → npm ci → 类型检查 → 构建
3. **docker-build**：下载前后端产物 → 构建镜像 → 推送 GHCR（仅 main 分支）
4. **ai-service-check**：Python 3.12 → flake8 代码检查

---

## 七、监控与可观测性

| 技术 | 版本 | 用途 | 选择理由 | 对比优势 |
|------|------|------|----------|----------|
| **Prometheus** | v2.53.0 | 指标采集 | CNCF 毕业，业界标准 | 相比 InfluxDB 拉模式更适合监控 |
| **Grafana** | 11.1.0 | 监控可视化 | 支持多数据源 | 相比 Kibana 更专注时序 |
| **Spring Boot Actuator** | — | 健康检查 + Prometheus 端点 | Spring 原生 | `/actuator/prometheus` 直接对接 |
| **RabbitMQ Management Plugin** | — | 消息队列监控 | 内置控制台 15672 | — |
| **Logback 日志轮转** | — | 日志管理 | Spring Boot 默认 | 按天/大小切割，保留 30 天 |

**Prometheus 采集目标**：
- `backend:8080/actuator/prometheus` - Spring Boot 应用指标
- `rabbitmq:15692` - RabbitMQ 消息队列指标

**Grafana 数据源**：自动加载 `datasource.yml`，默认 Prometheus。

---

## 八、性能工程

| 技术 | 用途 | 选择理由 |
|------|------|----------|
| **JMeter** | 性能压测脚本（登录/订单/混合场景） | 开源主流，支持分布式压测 |

**性能目标**：
| 接口 | 目标 QPS | 目标 p99 |
|------|---------|---------|
| 员工登录 | > 500 | < 500ms |
| 分类查询（缓存命中） | > 2000 | < 200ms |
| 菜品查询（缓存命中） | > 1500 | < 300ms |
| 订单列表 | > 500 | < 800ms |
| 下单流程 | > 200 | < 1s |

**性能优化策略**：
- HikariCP 连接池（max-pool=50、cachePrepStmts）
- Redis 多级缓存（@Cacheable + allkeys-lru + TTL）
- Tomcat 线程池（max=200、min-spare=20、accept-count=100）
- RabbitMQ 延迟队列替代定时轮询
- 后端无状态设计，支持水平扩展
- Vite Manual Chunks 分包优化

---

## 九、安全与配置管理

### 9.1 敏感信息管理方案

| 机制 | 用途 | 选择理由 |
|------|------|----------|
| **application-local.properties** | 本地真实密钥（gitignored） | Spring Boot Profile 原生加载，无需第三方库 |
| **application-local.properties.example** | 模板文件（可提交） | 新开发者复制即用 |
| **`${VAR}` 无默认值占位符** | 强制注入环境变量 | 防止密钥以默认值形式泄露到 Git |
| **`SPRING_PROFILES_ACTIVE=dev,local`** | 双 Profile 激活 | dev 提供业务配置，local 提供密钥 |

**敏感信息清单**：
- JWT_SECRET_KEY
- DATASOURCE_PASSWORD
- REDIS_PASSWORD
- RABBITMQ_PASSWORD
- OSS_ACCESS_KEY_ID / OSS_ACCESS_KEY_SECRET
- 微信 AppID / AppSecret
- SMS_ACCESS_KEY_ID / SMS_ACCESS_KEY_SECRET
- ALIPAY_APP_PRIVATE_KEY / ALIPAY_PUBLIC_KEY
- LLM_API_KEY（DeepSeek）

### 9.2 .gitignore 关键排除项

```gitignore
# 敏感配置
.env
.env.*
application-local.properties
application-*-local.properties

# AI 服务
sky-ai-service/model/           # 嵌入模型文件（约 1.3GB）
sky-ai-service/chroma_data/     # 向量数据库
sky-ai-service/.env

# Java
target/
*.class
*.jar

# IDE
.idea/
.vscode/
*.iml

# OS
.DS_Store
Thumbs.db

# 日志
*.log
```

### 9.3 HTTPS 与安全头

- TLS 1.2/1.3 + ECDHE 加密套件
- HSTS（max-age=63072000）
- X-Content-Type-Options: nosniff
- X-Frame-Options: DENY
- X-XSS-Protection: 1; mode=block

---

## 十、关键技术决策总结

### 10.1 缓存：Spring Cache 注解 vs RedisCacheUtil 手动封装

**选择：Spring Cache 注解**
- 优势：声明式、业务代码零侵入、底层可切换（Redis/Caffeine）
- 改造点：DishServiceImpl/SetmealServiceImpl/CategoryServiceImpl 共 17 处 `@Cacheable`/`@CacheEvict`

### 10.2 限流：Redis Lua 脚本 vs Redis 计数器

**选择：Redis Lua 脚本（DefaultRedisScript）**
- 优势：原子操作消除竞态条件，高并发下限流准确
- 改造点：LoginRateLimiterAspect 使用 `@PostConstruct` 初始化脚本

### 10.3 配置注入：application-local.properties vs .env

**选择：application-local.properties + `${VAR}` 无默认值占位符**
- 优势：Spring Boot 原生 Profile 机制，无需 spring-dotenv 第三方库
- 教训：`${VAR:默认值}` 中的默认值等于明文暴露密钥，必须用无默认值占位符

### 10.4 向量数据库：Chroma vs Milvus

**选择：Chroma（嵌入式持久化模式）**
- 优势：Python 原生、零运维、与 sentence-transformers 无缝集成
- 数据存储：`./chroma_data/` 目录，三个 Collection

### 10.5 嵌入模型：bge-large-zh vs OpenAI text-embedding

**选择：bge-large-zh-v1.5（本地部署）**
- 优势：MTEB 中文榜前列、GPU 加速、零 API 成本、数据不出本地

### 10.6 LLM：DeepSeek-v4-flash vs GPT-4o

**选择：DeepSeek-v4-flash**
- 优势：中文能力强、价格低 90%、兼容 OpenAI SDK 协议

---

## 十一、技术栈统计

| 领域 | 技术数量 |
|------|---------|
| Java 后端 | 22 项 |
| 管理端前端 | 11 项 |
| 小程序（双端） | 3 项 |
| AI 客服微服务 | 13 项 |
| DevOps / 部署 | 9 项 |
| 监控 | 5 项 |
| 安全配置 | 4 项 |
| **合计** | **67 项**（含版本号独立计数） |

---

## 十二、相关文档索引

| 文档 | 路径 | 内容 |
|------|------|------|
| 项目总览 | `CLAUDE.md` | 项目结构、命令、架构说明 |
| Docker 编排 | `docker-compose.yml` | 7 服务生产编排 |
| 后端 Dockerfile | `rear-end/sky-take-out/Dockerfile` | 多阶段构建 |
| Nginx 生产配置 | `nginx.conf` | HTTPS + 反向代理 |
| Nginx 开发配置 | `rear-end/sky-take-out/nginx.conf` | HTTP 直连 |
| Prometheus 配置 | `monitoring/prometheus.yml` | 指标采集 |
| Grafana 数据源 | `monitoring/grafana/datasources/datasource.yml` | 自动加载 |
| CI/CD 流水线 | `.github/workflows/ci-cd.yml` | GitHub Actions |
| AI 服务说明 | `sky-ai-service/README.md` | RAG 架构详解 |
| 性能工程 | `performance/README.md` | JMeter 压测指南 |
| 数据库结构 | `SQLStructure.md` | 表结构说明 |

---

*文档更新时间：2026-07-10*
*维护者：项目开发者*
