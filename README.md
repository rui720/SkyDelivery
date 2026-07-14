# 苍穹外卖 - 智能外卖平台

苍穹外卖是一个企业级全栈外卖平台，覆盖 **管理后台（Vue 3）**、**用户端（微信小程序）** 和 **骑手端（微信小程序）** 三个终端。实现了从点餐、支付、接单、配送、评价到数据分析的完整外卖业务闭环。

---

## 快速开始

### 前置要求

- JDK 17+
- MySQL 8.x + Redis 7.x
- Node.js 18+
- Docker（可选，用于容器化部署）

### 5 分钟本地启动

```bash
# 1. 初始化数据库
#    执行 sql/ 目录下的初始化脚本到 MySQL（数据库名：sky_take_out）

# 2. 修改数据库配置
#    rear-end/sky-take-out/sky-server/src/main/resources/config/datasource.yml

# 3. 构建并启动后端
cd rear-end/sky-take-out
mvn clean install -DskipTests
mvn -pl sky-server spring-boot:run

# 4. 启动管理端前端
cd front
npm install
npm run dev
# 访问 http://localhost:5173
```

### 访问地址

| 终端 | 地址 | 说明 |
|------|------|------|
| 管理后台 | http://localhost:5173 | Vue 3 管理端 |
| 后端 API | http://localhost:8080 | Spring Boot 服务 |
| API 文档 | http://localhost:8080/swagger-ui.html | SpringDoc OpenAPI |
| API 文档(替代) | http://localhost:8080/v3/api-docs | OpenAPI JSON |

---

## 技术栈

### 后端

| 技术 | 版本 | 用途 |
|------|------|------|
| Java 17 | 17 | 开发语言 |
| Spring Boot | 3.2.5 | 微服务框架 |
| Maven | - | 多模块项目构建 |
| MyBatis-Plus | 3.5.15 | ORM 框架 |
| MySQL | 8.x | 关系型数据库 |
| Redis | 7.x | 缓存、限流、分布式锁 |
| Spring WebSocket | - | 实时消息推送（订单状态变更） |
| Spring AOP | - | 切面编程（操作日志、权限校验） |
| Spring Validation | - | 参数校验 |
| JWT (jjwt) | 0.12.5 | 三端独立身份认证 |
| Lombok | 1.18.30 | 代码简化 |
| Hutool | 5.8.42 | 工具类库 |
| SpringDoc OpenAPI | 2.3.0 | API 文档（Swagger UI） |
| Spring Security Crypto | - | BCrypt 密码加密 |
| PageHelper | 2.1.0 | 分页插件 |
| JUnit 5 + Mockito | - | 单元测试（51 个测试用例） |

### 前端

| 终端 | 技术栈 |
|------|--------|
| 管理后台 | Vue 3 + TypeScript + Vite + Element Plus + Pinia + ECharts |
| 用户端 | 微信小程序原生 + Vant Weapp |
| 骑手端 | 微信小程序原生 + Vant Weapp |

### DevOps & 云服务

| 技术/服务 | 用途 |
|-----------|------|
| Docker & Docker Compose | 容器化一键部署 |
| Nginx | 反向代理 + 静态资源服务 |
| 阿里云 OSS | 图片/文件存储 |
| 支付宝沙箱支付 | 模拟真实支付流程 |
| 阿里云短信服务 | 短信通知 |

---

## 项目结构

```
苍穹外卖/
├── front/                        # 管理端前端（Vue 3 + TypeScript）
│   └── src/
│       ├── api/                  # HTTP 请求封装
│       ├── components/           # 公共组件（表格、表单、图片上传、分页等）
│       ├── hooks/                # 组合式逻辑（CRUD 通用 hooks、WebSocket、仪表盘等）
│       ├── router/               # 路由配置（含路由守卫）
│       ├── stores/               # Pinia 状态管理
│       ├── types/                # TypeScript 类型定义
│       └── views/                # 15+ 业务页面
│
├── rear-end/
│   └── sky-take-out/             # 后端多模块 Maven 工程
│       ├── sky-common/           # 公共模块（注解、常量、异常、工具类）
│       ├── sky-pojo/             # POJO 模块（实体、VO、DTO、枚举）
│       ├── sky-server/           # 服务端模块（Spring Boot 主应用）
│       │   └── src/
│       │       ├── main/java/com/sky/
│       │       │   ├── controller/  # API 控制器（admin / user / rider）
│       │       │   ├── service/     # 业务逻辑层
│       │       │   ├── mapper/      # MyBatis-Plus Mapper
│       │       │   ├── config/      # 配置类（CORS、Redis、WebSocket、Swagger）
│       │       │   ├── interceptor/ # JWT 拦截器（三端独立鉴权）
│       │       │   ├── aspect/      # AOP 切面（日志、超级管理员校验）
│       │       │   ├── websocket/   # WebSocket 实时推送
│       │       │   └── task/        # 定时任务（订单超时自动取消）
│       │       ├── test/           # 单元测试（51 个用例）
│       │       └── resources/      # 配置文件（按功能拆分）
│       └── sql/                    # 数据库初始化脚本
│
├── rider-front/                  # 骑手端微信小程序
│
├── docker-compose.yml            # Docker 一键部署
├── Dockerfile                    # 后端容器镜像
└── nginx.conf                    # Nginx 配置
```

---

## 核心功能

### 管理后台
| 模块 | 功能 |
|------|------|
| 📊 数据仪表盘 | 营业数据概览、订单趋势图、销量排行 |
| 👥 员工管理 | 账号 CRUD、角色分配（超级管理员/普通员工） |
| 📂 分类管理 | 菜品/套餐分类 CRUD |
| 🍽️ 菜品管理 | 菜品 CRUD、起售/停售、口味管理、图片上传 |
| 📦 套餐管理 | 套餐 CRUD、起售/停售 |
| 📋 订单管理 | 接单 → 备餐 → 配送 → 完成，**退款审核** |
| ⭐ 评价管理 | 用户评价查看与回复 |
| 📈 数据统计 | 用户统计、订单统计、销量排行 Top10 |
| 📢 公告管理 | 系统公告发布 |
| 🎫 优惠券管理 | 优惠券发放与管理 |

### 用户端（微信小程序）
| 模块 | 功能 |
|------|------|
| 🔐 登录 | 微信授权 + 手机号登录 |
| 🏠 首页 | 菜品分类浏览、搜索、公告 |
| 🛒 购物车 | 添加/删除/修改数量 |
| 💳 下单支付 | 提交订单、支付宝支付 |
| 📋 订单管理 | 订单列表/详情、催单、取消订单、**再来一单**、**退款申请** |
| 📍 地址管理 | 收货地址 CRUD |
| ❤️ 收藏 | 菜品收藏/取消收藏 |
| ✍️ 评价 | 订单评价与晒图 |

### 骑手端（微信小程序）
| 模块 | 功能 |
|------|------|
| 📥 接单 | 查看可接订单、抢单 |
| 🚚 配送管理 | 配送中订单管理、状态更新 |
| 📍 位置上报 | 每 10 秒自动上报骑手实时位置 |
| ⚠️ 异常上报 | 交通意外、商家出餐慢等异常处理 |
| 📜 历史订单 | 历史配送记录查看 |
| 💰 收入统计 | 骑手收入查看与提现 |

---

## 核心架构设计

### 请求处理流程

```
客户端请求
    ↓
JwtInterceptor.preHandle()  ← 校验 Token、提取用户信息、角色鉴权
    ↓
Controller  ← 接收参数、调用 Service
    ↓
Service     ← 业务逻辑、事务管理
    ↓
Mapper      ← MyBatis-Plus 执行 SQL
    ↓
数据库
    ↓
返回 Result<T> 统一格式响应
```

### 实时消息推送（WebSocket）

```
管理端 ←──→ OrderWebSocketHandler ←──→ 用户端
  ↑                                          ↑
  └────────── 骑手端 ←────────────────────────┘
```

**支持的消息类型：** 新订单通知、订单状态变更、骑手接单通知、骑手位置更新、店铺状态变更、公告变更

### 订单状态机

```
待接单 → 备餐中 → 待取餐 → 派送中 → 已完成
  ↓        ↓
已取消    退款审核 → 同意退款（订单取消）
                  → 拒绝退款（订单继续流转）
```

每个状态流转都有**完整的单元测试覆盖**。

### 安全体系

- **JWT 三端独立认证**：admin / user / rider 三种 Token，拦截器统一校验
- **角色权限控制**：超级管理员（role=0）拥有全部权限，普通员工部分受限
- **AOP 切面保护**：`@RequireSuperAdmin` 注解保护敏感操作
- **BCrypt 密码加密**：安全存储用户密码
- **登录限流**：Redis 实现登录失败次数限制和账号临时锁定
- **Spring Validation**：统一参数校验

### 支付系统

- **支付宝沙箱支付**：真实支付流程对接，异步通知验签
- **模拟支付模式**：开发测试时可切换，无需真实支付

---

## 单元测试

项目包含 **51 个单元测试用例**，覆盖核心业务逻辑层（Service）：

| 测试类 | 测试数 | 覆盖核心逻辑 |
|--------|--------|-------------|
| `OrderServiceImplTest` | 30 | 接单/拒单/备餐/配送/退款审核/状态统计/文字转换 |
| `UserOrderServiceImplTest` | 15 | 取消订单/申请退款/订单详情 |
| `DishServiceImplTest` | 6 | 起售停售/菜品详情查询 |

- 使用 **JUnit 5** + **Mockito** 隔离数据库依赖
- 遵循 **AAA 模式**（Arrange-Act-Assert）
- 每个被测试方法覆盖正常路径 + 异常路径 + 边界条件

---

## Docker 部署

```bash
# 一键启动全部服务
docker compose up -d

# 查看服务状态
docker compose ps

# 查看日志
docker compose logs -f backend
```

> 首次启动会自动执行 `sql/` 目录下的初始化脚本到 MySQL。

### 环境变量参考

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `SPRING_PROFILES_ACTIVE` | 运行环境 | `dev` |
| `MYSQL_ROOT_PASSWORD` | MySQL 密码 | `root123456` |
| `JWT_SECRET_KEY` | JWT 密钥 | `sky-take-out-jwt-secret-key-2024` |
| `OSS_ENDPOINT` | OSS 地域节点 | - |
| `OSS_BUCKET_NAME` | OSS Bucket 名称 | - |
| `OSS_ACCESS_KEY_ID` | OSS AccessKey | - |
| `OSS_ACCESS_KEY_SECRET` | OSS AccessKey Secret | - |

---

## 开发环境要求

| 工具 | 版本 |
|------|------|
| JDK | 17+ |
| Maven | 3.8+ |
| Node.js | 18+ |
| MySQL | 8.x |
| Redis | 7.x |
| Docker | 24+（可选） |
| 微信开发者工具 | 最新版（可选，用于小程序开发） |