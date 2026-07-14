# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

苍穹外卖 (Sky Take-Out) is a food delivery platform with four applications:

| Part | Directory | Tech Stack |
|------|-----------|------------|
| 管理端 (Admin SPA) | `front/` | Vue 3 + TypeScript + Vite + Element Plus + Pinia + ECharts |
| 用户端 (Customer) | `user-front/` | WeChat Mini Program + Vant Weapp |
| 配送端 (Rider) | `rider-front/` | WeChat Mini Program + Vant Weapp |
| 后端 (Backend) | `rear-end/sky-take-out/` | Spring Boot 3.2.5 / Java 17 / Maven multi-module |

The backend serves all three frontends (admin, customer mini-program, rider mini-program) through REST APIs under `/api/` and WebSocket at `/ws/`.

## 项目技术栈

### 后端技术栈

| 分类 | 技术/框架 | 版本 | 用途 |
|------|-----------|------|------|
| **基础框架** | Spring Boot | 3.2.5 | 应用主框架，IoC容器、自动配置 |
| | Java | 17 | 开发语言 |
| | Maven | 3.9+ | 项目构建、依赖管理 |
| **ORM/数据库** | MyBatis-Plus | 3.5.15 | ORM框架，通用CRUD、分页、条件构造器 |
| | MySQL | 8.0 | 关系型数据库 |
| | Redis | 7.x | 缓存、分布式锁、骑手实时位置 |
| **缓存** | Spring Cache + Redis | — | 声明式缓存注解（@Cacheable/@CacheEvict/@CachePut） |
| **消息队列** | RabbitMQ | — | 异步消息、延迟队列（订单超时处理） |
| | Spring AMQP | 3.1.4 | RabbitMQ 集成 |
| **WebSocket** | Spring WebSocket | — | 实时推送（新订单、状态变更、位置更新） |
| **安全认证** | JWT (jjwt) | 0.12.5 | Token 签发与验证，admin/user/rider 三种角色 |
| | Spring Security Crypto | — | BCrypt 密码加密 |
| **API文档** | SpringDoc OpenAPI (Swagger) | 2.3.0 | 接口文档自动生成 |
| **支付** | Alipay SDK | 4.40.251.ALL | 支付宝沙箱支付 |
| **文件存储** | 阿里云 OSS SDK | 3.18.1 | 图片存储与访问 |
| **短信** | 阿里云 SMS SDK | 3.1.0 | 短信验证码 |
| **定时任务** | Spring Task (@Scheduled) | — | 订单超时自动取消 |
| **AOP** | Spring AOP + AspectJ | — | 操作日志、权限校验、登录限流 |
| **Excel** | Apache POI | 5.2.5 | Excel 导入导出（员工/骑手/订单数据） |
| **HTTP客户端** | RestTemplate | — | 微信登录等外部 API 调用 |
| **监控** | Spring Boot Actuator | — | 健康检查、指标暴露 |
| | Micrometer + Prometheus | — | 应用监控指标 |
| **工具库** | Lombok | 1.18.30 | 简化代码（@Data/@Slf4j 等） |
| | Hutool | 5.8.42 | 通用工具库 |
| | Jackson + jsr310 | — | JSON 序列化与时间处理 |

### 后端模块结构

```
rear-end/sky-take-out/          (Maven parent POM, packaging=pom)
├── sky-common/                  Shared: Result<T>, annotations, config (MybatisPlusConfig),
│                                exceptions (BusinessException, UnauthorizedException), util (DesensitizeUtil)
├── sky-pojo/                    Entities, VOs, DTOs, constants (OrderStatus)
└── sky-server/                  Main Spring Boot application
    └── com.sky/
        ├── SkyApplication.java           Entry point, @EnableScheduling, @EnableCaching
        ├── aspect/                       LoginRateLimiterAspect, OperationLogAspect, SuperAdminAspect
        ├── config/                       AlipayConfig, CorsConfig, OssConfig, PasswordEncoderConfig,
        │                                 RedisConfiguration, RestTemplateConfig, SwaggerConfig,
        │                                 WebSocketConfiguration
        ├── controller/admin/             Admin API controllers (Auth, Category, Dish, Setmeal, Flavor,
        │                                 Order, Dashboard, Statistics, Coupon, Notice, Review, Shop,
        │                                 User, Common, Sms, Debug, Excel)
        ├── controller/user/              User API controllers (Login, Dish, Setmeal, Address, Cart,
        │                                 Coupon, Favorite, Notice, Shop, Sms, Common)
        ├── controller/rider/             Rider SMS controller
        ├── controller/                   PaymentController
        ├── interceptor/JwtInterceptor    JWT validation + role-based access
        ├── mapper/                       MyBatis-Plus mapper interfaces (20+ mappers)
        ├── service/ + service/impl/      Business logic layer
        ├── task/OrderTimeoutTask         Scheduled order timeout check
        ├── util/                         JwtUtil, RedisCacheUtil, UserContext, SecurityUtils,
        │                                 OssUtil, SmsUtil, WechatUtil, ExcelUtil
        ├── exception/GlobalExceptionHandler  Global exception handler
        └── websocket/OrderWebSocketHandler   Real-time push (admin/user/rider channels)
```

### 管理端前端技术栈

| 分类 | 技术/框架 | 版本 | 用途 |
|------|-----------|------|------|
| **框架** | Vue | 3.5.29 | 前端 MVVM 框架 |
| **语言** | TypeScript | 5.9.3 | 类型安全 |
| **构建** | Vite | 7.3.1 | 开发服务器与构建 |
| **UI组件** | Element Plus | 2.13.5 | 桌面端组件库 |
| | @element-plus/icons-vue | 2.3.2 | 图标库 |
| **状态管理** | Pinia | 3.0.4 | 全局状态管理 |
| **路由** | Vue Router | 5.0.3 | 前端路由 |
| **HTTP** | Axios | 1.14.0 | HTTP 请求（含拦截器、401 自动跳转） |
| **图表** | ECharts | 6.0.0 | 数据可视化 |
| **拖拽** | SortableJS | 1.15.7 | 拖拽排序 |
| **CSS** | SCSS (Sass) | 1.98.0 | CSS 预处理器 |
| **代码检查** | vue-tsc | 3.2.5 | Vue TypeScript 类型检查 |

### 用户小程序技术栈

| 分类 | 技术/框架 | 版本 | 用途 |
|------|-----------|------|------|
| **框架** | 微信小程序原生 | — | 小程序开发框架 |
| **UI组件** | Vant Weapp | 1.11.7 | 有赞小程序组件库 |

### 骑手小程序技术栈

| 分类 | 技术/框架 | 版本 | 用途 |
|------|-----------|------|------|
| **框架** | 微信小程序原生 | — | 小程序开发框架 |
| **UI组件** | Vant Weapp | 1.11.7 | 有赞小程序组件库 |

## Common Commands

### Admin Frontend (`front/`)

```sh
cd front
npm install          # install dependencies
npm run dev          # start dev server on port 5173 with hot-reload
npm run build        # type-check + production build
npm run type-check   # vue-tsc type checking only
npm run preview      # preview production build
```

The Vite dev server proxies `/api`, `/upload`, `/images` to `http://localhost:8080` and `/ws` to `ws://localhost:8080`.

### Backend (`rear-end/sky-take-out/`)

```sh
cd "rear-end/sky-take-out"
./mvnw spring-boot:run          # start Spring Boot (uses dev profile by default)
./mvnw test                      # run all tests
./mvnw -pl sky-server test       # run tests for a specific module
./mvnw clean package -DskipTests # build all modules
```

Requires: Java 17, MySQL 8 at `localhost:3306/sky_take_out`, Redis at `localhost:6379`.

### User Mini Program (`user-front/`)

Open in WeChat DevTools. Run `npm install` if Vant Weapp components need updating. The mini program connects to the backend at `http://localhost:8080`.

### Rider Mini Program (`rider-front/`)

Open in WeChat DevTools. Run `npm install` if Vant Weapp components need updating. The mini program connects to the backend at `http://localhost:8080`.

## Architecture

### Backend Request Flow

1. `JwtInterceptor.preHandle()` — validates Bearer token, extracts userId/username/role into request attributes, enforces `tokenType=admin` for management endpoints
2. Controller receives request with DTO params
3. Service layer handles business logic
4. Mapper (MyBatis-Plus) executes SQL; complex queries defined in `resources/mapper/*.xml`
5. Response wrapped in `Result<T>` (com.sky.tool.Result, code 200 = success)

### Admin Frontend Structure

```
front/src/
├── api/             Axios request functions (authApi, categoryApi, dishApi, setmealApi,
│                    orderApi, couponApi, employeeApi, userApi, uploadApi, dashboardApi,
│                    statisticsApi, reviewApi, noticeApi, riderApi, flavorApi, shopApi)
├── components/      Shared components
│   └── common/      SearchBar, Pagination, DataTable, FormDialog, ImagePicker
│   └── FlavorManager/
├── hooks/           Composable logic per feature
│   ├── common/      useTable, useSearch, useForm, useActions, useSearchTable
│   ├── orderHooks/  useOrderData, useOrderFilter, useOrderActions, useOrderWebSocket
│   ├── dishHooks/   useDishList, useDishActions, useDishForm
│   ├── categoryHooks/ useCategoryList, useCategoryActions, useCategoryForm
│   ├── setmealHooks/ useSetmealList, useSetmealActions, useSetmealForm
│   ├── employeeHooks/ useEmployeeList, useEmployeeActions, useEmployeeSelection, useEmployeeForm
│   ├── userHooks/   useUserList
│   └── dashboardHooks/ useDashboardData
├── router/          Vue Router with auth guard, role-based access, and superAdminOnly meta
├── stores/          Pinia stores (user.ts for auth/role state; counter.ts is scaffold remnant)
├── types/           TypeScript interfaces (common.ts, dishType, categoryType, setmealType,
│                    orderType, employeeType, userType, dashboardType)
├── utils/           request.ts (Axios instance + interceptors), timeUtils.ts
└── views/           Page components per feature
    ├── loginViews/      员工登录
    ├── dashboardViews/  数据管理 (superAdminOnly) — StatsCard, DishRanking, OrderTrendChart
    ├── orderViews/      工作台 (OrderTabs, OrderCard, OrderModals) — WebSocket实时来单提醒
    ├── orderRecordViews/ 订单记录 (roles: 0, 1, 2)
    ├── statisticsViews/ 数据统计 (superAdminOnly)
    ├── categoryViews/   分类管理 (roles: 0, 1)
    ├── dishViews/       菜品管理 (roles: 0, 1)
    ├── setmealViews/    套餐管理 (roles: 0, 1)
    ├── employeeViews/   员工管理 (roles: 0, 1)
    ├── reviewViews/     评价管理 (superAdminOnly)
    ├── riderViews/      骑手管理 (superAdminOnly)
    ├── noticeViews/     公告管理 (superAdminOnly)
    ├── refundViews/     退款管理 (superAdminOnly)
    ├── couponViews/     优惠券管理 (superAdminOnly)
    ├── userViews/       用户管理
    ├── profileViews/    个人中心
    └── Home.vue         布局容器 (含侧边栏导航)
```

**Auth flow**: Login → backend returns JWT token + user info → stored in localStorage → Axios interceptor attaches `Authorization: Bearer <token>` on every request. The router guard checks `token` and `userInfo` in localStorage, and enforces `superAdminOnly` routes (role === 0).

**Roles**: `role: 0` = super admin (all access), `role: 1` = regular employee (limited to `/order` workbench, order record, `/profile` and content management), `role: 2` = additional role with order record access.

### User Mini Program Pages

```
user-front/pages/
├── login/        微信用户登录/注册
├── home/         首页 (菜品浏览、搜索、分类、收藏筛选)
├── cart/         购物车
├── order/        下单页 (地址选择、备注、优惠券选择、价格明细)
├── orders/       订单列表 (tabBar，按状态筛选)
├── profile/      我的 (tabBar, 个人中心、菜单入口)
├── refunds/      我的退款 (独立退款记录页)
├── favorites/    收藏夹
├── review/       评价
├── myReviews/    我的评价
└── coupons/      优惠券
```

**Auth flow**: `App.silentLogin()` calls `wx.login()` → sends code to `/api/user/wx/login` → receives JWT token → stores in `wx.storage` and `App.globalData`. The config (`utils/config.js`) supports a `SKIP_PAYMENT` flag for test mode.

### Rider Mini Program Pages

```
rider-front/pages/
├── login/        骑手登录
├── home/         待接单 (首页tab，含配送接单/退款取货切换)
├── delivering/   配送中 (含配送订单/退款取货切换)
├── history/      历史订单
├── mine/         我的（个人中心）
└── exception/    异常上报
```

**Auth flow**: `App.silentLogin()` calls `wx.login()` → sends code to `/api/rider/wx/login` → receives JWT token → stores as `rider_token` in `wx.storage` and `App.globalData`.

**Location reporting**: `App.startLocationReport()` runs a 10-second interval that calls `PUT /api/rider/location` with the rider's current coordinates. Stopped on logout via `stopLocationReport()`.

**Tab bar**: 待接单 (home), 配送中 (delivering), 历史 (history), 我的 (mine).

### WebSocket (Real-time Updates)

`OrderWebSocketHandler` manages three session pools (admin/user/rider) and broadcasts typed messages:
- `NEW_ORDER` → admin (new order placed)
- `ORDER_STATUS_CHANGE` → admin + specific user (status transitions, refund)
- `ORDER_CANCELLED` → admin + rider (order cancelled)
- `ORDER_TIMEOUT` → rider (delivery timeout)
- `SHOP_STATUS_CHANGE` → user + rider (shop open/close)
- `NOTICE_CHANGE` → user + rider (new notice)
- `NEW_ORDER_AVAILABLE` → rider (delivery order available)
- `RIDER_ACCEPTED` → admin + user (rider accepted order)
- `RIDER_COMPLETED` → admin + user (order delivered)
- `RIDER_LOCATION` → user + admin (rider GPS tracking)
- `REFUND_PICKUP_REQUEST` → rider (new refund pickup order)
- `REFUND_PICKUP_STATUS` → admin + user + rider (pickup status change)

Admin front-end uses `useOrderWebSocket` hook to receive real-time order notifications and auto-refresh the order list.

### Database

MySQL database `sky_take_out`. SQL init scripts in `rear-end/sky-take-out/sql/`. MyBatis-Plus configured with `map-underscore-to-camel-case: true`, auto-increment IDs, logic delete (value=1). Key tables include: employee, category, dish, dish_flavor, dish_flavor_relation, setmeal, setmeal_dish, orders, order_detail, shopping_cart, user, address_book, rider, rider_location, rider_income, coupon, user_coupon, review, notice, delivery_exception, operation_log, user_favorite.

### Configuration

- Backend config: `sky-server/src/main/resources/application.yml` + `config/*.yml` (按功能拆分)
- Spring profiles: dev (开发) / prod (生产)，通过 `SPRING_PROFILES_ACTIVE` 切换
- JWT secret and expiration, WeChat appid/secret, upload paths, Alipay config, OSS config in `sky.*` namespace
- Docker support: `Dockerfile` + `docker-entrypoint.sh` at project root
- Vite proxy config in `front/vite.config.ts`
- WeChat appid in `user-front/project.config.json` and `rider-front/project.config.json`
