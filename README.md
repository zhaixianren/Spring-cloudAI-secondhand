# 闲人二手 · 校园二手AI交易平台

一个功能完整的校园二手商品交易平台，采用 **Vue 3 前端 + Spring Cloud 微服务** 架构，支持商品发布与浏览、订单、实时聊天、**智能客服（DeepSeek）**、信用评级等能力。

## 声明
本项目是本人大三做的一个用于学习的项目，可以作为项目参考，但请勿作为商品出售。


## 📋 项目概述

本项目面向校园场景，提供商品发布与搜索、下单与履约、私信聊天、评价与信用、系统通知等完整链路；后端经 **API 网关** 统一对外，各业务独立部署，配置与注册可通过 **Nacos** 管理。

### 核心特性

- 🛍️ **商品管理**：商品发布、编辑、下架、多图上传
- 🔍 **智能搜索**：关键词搜索、分类筛选
- 💬 **实时聊天**：WebSocket（STOMP）实时消息；**官方客服账号支持 DeepSeek 智能回复（流式 SSE + WebSocket 增量推送）**
- 🤖 **智能客服**：用户向指定客服用户发消息后，异步调用 DeepSeek OpenAI 兼容接口，支持 **流式输出** 与失败兜底文案（详见下文「智能客服」）
- 📦 **订单系统**：订单创建、确认购买、发货、收货等流程
- ⭐ **评价系统**：商品评价、信用联动
- 📊 **信用体系**：基于交易与评分的信用展示
- 🔔 **通知中心**：订单与系统通知
- 👤 **用户中心**：资料、收藏、订单入口
- 🏪 **店铺功能**：店铺页与在售商品
- 👨‍💼 **管理后台**：商品审核、用户与数据统计（管理员）

## 🛠️ 技术栈

### 前端技术

- **框架**：Vue 3 (Composition API)
- **路由**：Vue Router 4
- **状态管理**：Pinia
- **UI 组件库**：Element Plus
- **HTTP 客户端**：Axios
- **WebSocket**：SockJS + STOMP.js
- **构建工具**：Vite 5

### 后端技术

- **框架**：Spring Boot 3.3.x、Spring Cloud（网关、Nacos 配置与发现）
- **ORM**：MyBatis-Plus
- **数据库**：MySQL 8.0+（多库按服务划分，如用户/商品/聊天等）
- **缓存**：Redis（可选，用于热点读等场景）
- **WebSocket**：Spring WebSocket + STOMP；网关转发 `/ws/**` 至 `service-chat`
- **认证**：JWT（`Authorization: Bearer`）+ 部分会话兼容；STOMP `CONNECT` 需携带 Bearer
- **智能客服**：直连 DeepSeek `chat/completions`（非 Spring AI），支持 **SSE 流式** 与 **非流式** 兜底
- **Java 版本**：JDK 17

## 🏗️ 微服务架构

对外流量经 **网关（8081）** 进入，按路径路由到各微服务；注册与配置中心为 **Nacos**（本地默认 `localhost:8848`，可通过环境变量覆盖）。

```mermaid
flowchart LR
  subgraph Client["客户端"]
    FE["Vue3 前端\n(dev: 3000)"]
  end

  subgraph Edge["入口"]
    GW["gateway\n:8081"]
  end

  subgraph Services["微服务（默认端口）"]
    U["service-user\n:8087\nauth / user / shop\nadmin / follow / collect\ncredit / uploads"]
    G["service-goods\n:8085"]
    O["service-order\n:8086"]
    C["service-chat\n:8090\nREST + WebSocket"]
    N["service-notification\n:8083"]
    R["service-rating\n:8088"]
    REC["service-recommend\n:8089\n(内部/扩展)"]
  end

  subgraph Infra["基础设施"]
    Nacos["Nacos\n配置 / 注册"]
    DB[("MySQL")]
    Redis[("Redis\n可选")]
  end

  subgraph AI["第三方"]
    DS["DeepSeek API\n(智能客服)"]
  end

  FE -->|"/api /uploads /ws"| GW
  GW --> U
  GW --> G
  GW --> O
  GW --> C
  GW --> N
  GW --> R
  U & G & O & C & N & R & REC -.-> Nacos
  U & G & O & C & N & R & REC --> DB
  U & G & O & C & N & R & REC -.-> Redis
  C --> DS
```

**路径与网关路由（节选）**：`/api/auth/**`、`/api/user/**`、`/api/goods/**`、`/api/order/**`、`/api/chat/**`、`/api/notification/**`、`/api/rating/**`、`/uploads/**`、`/ws/**` → 详见 `gateway/src/main/resources/application.yml`。

**Nacos 上如何建 Data ID、命名空间与环境变量**：见下文 **「Nacos 配置说明」** 章节。

### 智能客服数据流（简图）

```mermaid
sequenceDiagram
  participant U as 用户浏览器
  participant GW as gateway
  participant SC as service-chat
  participant DS as DeepSeek API

  U->>GW: 发消息给官方客服用户
  GW->>SC: /api/chat/message 等
  SC->>SC: 消息落库
  SC-->>U: WebSocket ai_stream_start
  SC->>DS: SSE chat/completions stream=true
  loop 增量
    DS-->>SC: token 增量
    SC-->>U: WebSocket ai_stream_delta
  end
  SC->>SC: 合并全文再落库客服回复
  SC-->>U: WebSocket ai_stream_end
```

## 🖼️ 项目展示（请自行替换截图）

> 建议在仓库中创建目录 **`docs/images/`**，将展示图放入后，把下面路径改成你的文件名（或取消注释）。  
> GitHub 会直接渲染 Markdown 图片；若文件尚未上传，会显示裂图，属正常现象。

| 序号 | 说明 | 占位路径（请替换） |
|:---:|:---|:---|
| 1 | 首页 / 商品列表 | `docs/images/showcase-01-home.png` |
| 2 | 商品详情 | `docs/images/showcase-02-goods-detail.png` |
| 3 | 聊天 / 智能客服 | `docs/images/showcase-03-chat-ai.png` |
| 4 | 发布商品 / 下单 | `docs/images/showcase-04-publish-order.png` `docs/images/showcase-04-publish-order2.png`|
| 5 | 抢优惠券 | `docs/images/showcase-05-profile-order.png` |

### 项目截图（已上传到仓库后可直接显示）

![首页 / 商品列表](docs/images/showcase-01-home.png)
![商品详情](docs/images/showcase-02-goods-detail.png)
![聊天与智能客服](docs/images/showcase-03-chat-ai.png)
![发布商品与下单](docs/images/showcase-04-publish-order.png)
![发布商品与下单(2)](docs/images/showcase-04-publish-order2.png)
![抢优惠券](docs/images/showcase-05-profile-order.png)

## 📁 项目结构

```
second_hand trading/
├── frontend/                 # 前端项目
│   ├── src/
│   │   ├── components/      # 公共组件
│   │   │   ├── Header.vue           # 顶部导航栏
│   │   │   ├── LoginModal.vue       # 登录模态框
│   │   │   ├── FloatingActions.vue  # 浮动操作按钮
│   │   │   ├── AddressSelector.vue  # 地址选择器
│   │   │   └── RatingDialog.vue     # 评价对话框
│   │   ├── views/            # 页面组件
│   │   │   ├── Home.vue             # 首页
│   │   │   ├── GoodsDetail.vue      # 商品详情
│   │   │   ├── Search.vue           # 搜索页
│   │   │   ├── Publish.vue          # 发布商品
│   │   │   ├── Shop.vue             # 店铺页
│   │   │   ├── Profile.vue          # 个人中心
│   │   │   ├── Chat.vue             # 聊天页
│   │   │   ├── OrderList.vue        # 订单列表
│   │   │   ├── OrderDetail.vue      # 订单详情
│   │   │   ├── CreateOrder.vue      # 创建订单
│   │   │   └── Admin.vue            # 管理后台
│   │   ├── router/           # 路由配置
│   │   ├── stores/           # Pinia 状态管理
│   │   └── utils/            # 工具函数
│   ├── package.json
│   └── vite.config.js
│
├── gateway/                  # API 网关（默认 8081）
├── model/                    # 统一实体
├── common/                   # 公共模块（安全、配置等）
├── service-user/             # 用户/登录/地址/店铺/管理员/关注/收藏
├── service-goods/            # 商品
├── service-order/            # 订单
├── service-chat/             # 聊天与 WebSocket
├── service-notification/     # 通知
├── service-rating/           # 评价
├── service-recommend/        # 推荐
│
└── README.md                # 项目说明文档
```

## 🔧 环境要求

### 开发环境

- **Node.js**：>= 16.0.0
- **npm**：>= 8.0.0
- **Java**：JDK 17+
- **Maven**：>= 3.6.0
- **MySQL**：>= 8.0
- **Nacos**：>= 2.x（配置中心 / 注册发现；可选，见 `optional:nacos` 说明）

### 数据库配置

- 各服务使用独立库或同一实例多库，具体见各模块 `application.yml` / Nacos 配置。
- **切勿**将真实数据库密码、JWT Secret、API Key 提交到公开仓库；请使用环境变量或 Nacos 加密配置。

## 🚀 快速开始

### 1. 克隆项目

```bash
git clone <repository-url>
cd <项目目录>
```

### 2. 数据库初始化

创建数据库并执行 SQL 脚本：

```sql
CREATE DATABASE secondhand_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

执行项目中的 SQL 脚本创建表结构（需要根据实际 SQL 文件执行）。

### 3. 后端启动（微服务 + 网关）

业务接口经 **网关** 统一入口（默认 `http://localhost:8081`）。请在本地启动 **gateway** 以及各 `service-*`（端口与路由见 `gateway/src/main/resources/application.yml`）。  
典型做法：在 IDE 中分别运行 `GatewayApplication` 与各 `Service*Application`，或使用多个终端对各模块执行 `mvn spring-boot:run`。

- **Nacos**：若要在配置中心统一管理参数，需先启动 **Nacos（默认 8848）**，并在控制台创建各 **`secondhand-*.yml`**（见 **「Nacos 配置说明」**）。
可在 IDE（Run Configuration）里通过环境变量注入 `DEEPSEEK_API_KEY`（示例截图可自行补充）。

- **仅本地调试**：`spring.config.import` 使用了 **`optional:nacos:...`**，Nacos 未启动时仍可主要靠各模块本地 `application.yml` 启动（以你本机配置为准）。

### 4. 前端启动

```bash
cd frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
```

前端服务启动在：`http://localhost:3000`

### 5. 访问应用

打开浏览器访问：`http://localhost:3000`

## 🔧 Nacos 配置说明

各微服务与网关通过 **Nacos** 做**配置中心**与**服务注册发现**（见各模块 `src/main/resources/bootstrap.yml` 及 `application.yml` 中的 `spring.config.import`）。

### 本地启动 Nacos

1. 下载并启动 [Nacos](https://nacos.io/) **2.x**（单机模式即可），默认控制台：`http://localhost:8848/nacos`（默认账号密码见官方文档）。
2. 确保端口 **8848** 未被占用；服务与网关默认连 `localhost:8848`。

### 控制台里要配什么

| 项 | 说明 |
|---|---|
| **命名空间（Namespace）** | 默认使用 `public`；多环境可建 `dev` / `prod`，并通过环境变量 **`NACOS_NAMESPACE`** 指定命名空间 ID（与 `bootstrap.yml` 中 `${NACOS_NAMESPACE:public}` 对应）。 |
| **Group** | 固定为 **`DEFAULT_GROUP`**（与代码一致）。 |
| **配置格式** | **YAML**。 |
| **Data ID** | 见下表（文件名规则：`secondhand-<spring.application.name>.yml`）。 |

### Data ID 与服务对应表

在 Nacos「配置管理 → 配置列表」中新建配置，**Data ID** 必须为：

| Data ID | 说明 |
|---|---|
| `secondhand-gateway.yml` | 网关路由、JWT 等与网关相关项 |
| `secondhand-service-user.yml` | 用户、认证、店铺、管理、关注、收藏、信用、上传等 |
| `secondhand-service-goods.yml` | 商品服务 |
| `secondhand-service-order.yml` | 订单服务 |
| `secondhand-service-chat.yml` | 聊天、WebSocket、**智能客服（`customer-service`、`ai.deepseek`）** |
| `secondhand-service-notification.yml` | 通知服务 |
| `secondhand-service-rating.yml` | 评价服务 |
| `secondhand-service-recommend.yml` | 推荐服务(功能还未完善，可以不开启该服务) |

内容与各模块本地 `application.yml` 中**可外移**的部分一致（如数据源、Redis、`app.jwt`、业务开关等）。**不要把真实密码、API Key 提交到公开仓库**；生产环境用 Nacos 加密配置或环境变量注入。

### 代码侧如何加载

- **`bootstrap.yml`**：`spring.cloud.nacos.config.prefix` 为 **`secondhand-${spring.application.name}`**，`file-extension: yml`，因此会拉取上表同名 Data ID。
- **`application.yml`**：`spring.config.import: optional:nacos:secondhand-${spring.application.name}.yml`  
  - **`optional`**：Nacos 暂时不可用时，仍可使用本地 `application.yml` 启动，便于离线开发。

### 修改 Nacos 地址（本机以外）

各模块 `bootstrap.yml` 中默认 **`server-addr: localhost:8848`**。部署到服务器后请改为内网 Nacos 地址，或通过 Spring 支持的环境变量覆盖，例如：

- `SPRING_CLOUD_NACOS_CONFIG_SERVER_ADDR` → 配置中心地址  
- `SPRING_CLOUD_NACOS_DISCOVERY_SERVER_ADDR` → 注册中心地址  

（具体以当前 Spring Cloud Alibaba 版本为准，可在启动日志中确认是否连上 Nacos。）

### 智能客服相关配置放哪

建议将 **`customer-service`**（开关、`user-id`、展示名）与 **`ai.deepseek`**（`enabled`、`api-key` / 环境变量引用、`stream-enabled`、`model`、`system-prompt` 等）写在 **`secondhand-service-chat.yml`**，便于与代码中 `@ConfigurationProperties` 前缀一致；本地也可用 `application.yml` 覆盖调试。

---

## 📚 功能模块详解

### 1. 用户认证

- **登录/注册**：手机号 + 密码/验证码登录
- **会话管理**：基于 Session 的认证机制
- **路由守卫**：未登录用户自动跳转登录
- **登录模态框**：全局登录弹窗，无需跳转页面

**相关文件**：
- `frontend/src/components/LoginModal.vue`
- `service-user/src/main/java/com/secondhand/controller/AuthController.java`

### 2. 商品管理

#### 商品发布
- 商品标题、描述、价格设置
- 多图片上传（最多 9 张）
- 分类选择
- 商品状态管理（在售/已下架/已售出）

#### 商品浏览
- 首页商品列表（分页加载）
- 商品详情页（图片轮播、卖家信息、信用等级）
- 商品搜索（关键词匹配）
- 分类筛选

**相关文件**：
- `frontend/src/views/Publish.vue`
- `frontend/src/views/Home.vue`
- `frontend/src/views/GoodsDetail.vue`
- `service-goods/src/main/java/com/secondhand/controller/GoodsController.java`

### 3. 订单系统

#### 订单流程
1. **创建订单**：选择收货地址，确认商品信息
2. **确认购买**：买家确认订单并支付
3. **卖家发货**：卖家确认发货，商品状态变为已售出
4. **确认收货**：买家确认收货
5. **商品评价**：买家对商品进行评价（1-5星）

#### 订单管理
- 订单列表（我买到的/我卖出的）
- 订单详情查看
- 订单状态跟踪
- 订单取消

**相关文件**：
- `frontend/src/views/CreateOrder.vue`
- `frontend/src/views/OrderList.vue`
- `frontend/src/views/OrderDetail.vue`
- `service-order/src/main/java/com/secondhand/controller/OrderController.java`

### 4. 实时聊天与智能客服

#### 功能特性
- WebSocket（SockJS + STOMP）实时消息；HTTP 作为未连接时的发送兜底
- 消息历史、会话列表、未读提醒；聊天页集成通知中心入口
- **智能客服**：向配置中的官方客服用户（默认 `userId=5`，与前端 `customerService` 配置一致）发送消息后，由 `service-chat` 异步调用 **DeepSeek**（OpenAI 兼容 `/v1/chat/completions`）
  - 支持 **SSE 流式**：通过 WebSocket 推送 `ai_stream_start` / `ai_stream_delta` / `ai_stream_end`
  - 可关闭流式（配置 `ai.deepseek.stream-enabled: false`）退回整段回复
  - API Key 建议用环境变量 **`DEEPSEEK_API_KEY`** 或 Nacos 中的 `ai.deepseek.api-key`
- STOMP 连接需在 **CONNECT** 帧携带 `Authorization: Bearer <JWT>`（与 `frontend/src/utils/websocket.js` 一致）

#### 使用方式
- 商品详情页「聊一聊」、右侧浮动「消息」等入口进入聊天
- 在会话列表中选择 **闲人客服**（名称可配置）即可使用智能回复

**相关文件**：
- `frontend/src/views/Chat.vue`、`frontend/src/config/customerService.js`
- `service-chat/.../ChatController.java`、`ChatWebSocketController.java`
- `service-chat/.../CustomerAiReplyService.java`、`DeepSeekChatClient.java`
- `service-chat/.../config/AiDeepseekProperties.java`

### 5. 评价与信用系统

#### 评价功能
- 订单完成后自动弹出评价对话框
- 1-5 星评分 + 文字评价
- 24 小时内未评价自动 5 星好评

#### 信用等级
- **极好**：平均评分 >= 4 星
- **好**：平均评分 >= 3 星（默认）
- **一般**：平均评分 < 3 星

#### 信用分计算
- 基于订单完成率
- 基于平均评分
- 定时任务自动计算

**相关文件**：
- `frontend/src/components/RatingDialog.vue`
- `service-rating/src/main/java/com/secondhand/service/RatingService.java`
- `service-user/src/main/java/com/secondhand/controller/CreditController.java`

### 6. 通知系统

#### 通知类型
- 订单通知（下单、发货、收货）
- 系统消息
- 聊天消息提醒

#### 通知中心
- 统一的通知列表
- 未读消息计数
- 点击跳转到相关页面

**相关文件**：
- `frontend/src/views/Chat.vue`（通知中心集成在聊天页）
- `service-notification/src/main/java/com/secondhand/controller/NotificationController.java`

### 7. 个人中心

#### 功能模块
- **基本信息**：昵称、头像、地址管理
- **我的收藏**：收藏的商品列表
- **我的订单**：订单列表入口
- **交易记录**：所有交易历史（买家/卖家）
- **信用分**：信用分数、等级、完成率、评价记录

**相关文件**：
- `frontend/src/views/Profile.vue`
- `service-user/src/main/java/com/secondhand/controller/UserController.java`

### 8. 店铺功能

- 个人店铺展示
- 店铺商品列表
- 卖家信用等级展示
- 店铺信息展示

**相关文件**：
- `frontend/src/views/Shop.vue`
- `service-user/src/main/java/com/secondhand/controller/UserShopController.java`

### 9. 管理后台

- 商品审核（待审核/已通过/已拒绝）
- 用户管理
- 数据统计

**相关文件**：
- `frontend/src/views/Admin.vue`
- `service-user/src/main/java/com/secondhand/controller/AdminController.java`

## 🔌 API 接口说明

### 认证接口

- `POST /api/auth/login` - 用户登录
- `POST /api/auth/register` - 用户注册
- `GET /api/auth/me` - 获取当前用户信息
- `POST /api/auth/logout` - 用户登出

### 商品接口

- `GET /api/goods/list` - 获取商品列表
- `GET /api/goods/search` - 搜索商品
- `GET /api/goods/{id}` - 获取商品详情
- `POST /api/goods/publish` - 发布商品
- `POST /api/goods/{id}/images` - 上传商品图片

### 订单接口

- `POST /api/order/create` - 创建订单
- `POST /api/order/{id}/confirm-purchase` - 确认购买
- `POST /api/order/{id}/confirm-ship` - 确认发货
- `POST /api/order/{id}/confirm-receive` - 确认收货
- `GET /api/order/{id}` - 获取订单详情
- `GET /api/order/buyer` - 获取买家订单列表
- `GET /api/order/seller` - 获取卖家订单列表

### 聊天接口

- `POST /api/chat/session` - 创建或获取聊天会话
- `GET /api/chat/sessions` - 获取聊天会话列表
- `GET /api/chat/messages` - 获取消息列表
- `GET /api/chat/unread-count` - 获取未读消息数

### 评价接口

- `POST /api/rating/add` - 添加评价
- `GET /api/rating/order/{orderId}` - 获取订单评价

### 通知接口

- `GET /api/notification/list` - 获取通知列表
- `GET /api/notification/unread-count` - 获取未读通知数
- `POST /api/notification/read` - 标记通知已读

### 用户接口

- `GET /api/user/profile` - 获取用户资料
- `POST /api/user/profile` - 更新用户资料
- `GET /api/user/trades` - 获取交易记录

### 信用接口

- `GET /api/credit/me` - 获取当前用户信用分
- `GET /api/credit/me/logs` - 获取信用分变动记录

## 🎨 前端路由

| 路径 | 名称 | 说明 | 需要登录 |
|------|------|------|---------|
| `/` | Home | 首页 | ❌ |
| `/goods/:id` | GoodsDetail | 商品详情 | ❌ |
| `/search` | Search | 搜索页 | ❌ |
| `/publish` | Publish | 发布商品 | ✅ |
| `/profile` | Profile | 个人中心 | ✅ |
| `/shop/:userId` | Shop | 店铺页 | ❌ |
| `/chat` | Chat | 聊天列表 | ✅ |
| `/chat/:userId` | ChatWithUser | 与指定用户聊天 | ✅ |
| `/order/create` | CreateOrder | 创建订单 | ✅ |
| `/order` | OrderList | 订单列表 | ✅ |
| `/order/:orderId` | OrderDetail | 订单详情 | ✅ |
| `/admin` | Admin | 管理后台 | ✅（需管理员） |

## 📝 数据库表结构

主要数据表：

- `user` - 用户表
- `goods` - 商品表
- `goods_image` - 商品图片表
- `order` - 订单表
- `user_address` - 用户地址表
- `goods_rating` - 商品评价表
- `chat_session` - 聊天会话表
- `chat_message` - 聊天消息表
- `notification` - 通知表
- `credit_score` - 信用分表
- `credit_log` - 信用分变动日志表

## ⚙️ 配置说明

本地开发可只改各服务 `application.yml`；与团队共用时建议把**环境相关项**迁到 **Nacos**（见上文「Nacos 配置说明」）。

### 后端配置

编辑各服务的 `application.yml`（例如 `gateway` 与各 `service-*`），或与 Nacos 中的 `secondhand-*.yml` 保持一致：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/secondhand_db
    username: root
    password: your_password  # 修改为你的数据库密码

app:
  upload-dir: uploads  # 文件上传目录
  recommend-count: 5  # 推荐商品数量
```

### 前端配置

开发环境下，Vite 将 `/api`、`/uploads`、`/ws` 代理到网关或用户服务，详见 `frontend/vite.config.js`（生产环境请通过 Nginx 等同域反代）。

## 🐛 常见问题

### 1. 后端启动失败

**问题**：数据库连接失败
- 检查数据库是否已启动
- 确认数据库用户名密码是否正确
- 检查 `application.yml` 中的数据库配置

**问题**：端口被占用
- 修改 `application.yml` 中的 `server.port`
- 或关闭占用 8081 端口（网关）或各微服务端口的程序

### 2. 前端启动失败

**问题**：依赖安装失败
```bash
# 清除缓存后重新安装
rm -rf node_modules package-lock.json
npm install
```

**问题**：API 请求失败
- 确保后端服务已启动
- 检查浏览器控制台错误信息
- 确认代理配置正确

### 3. Nacos 连不上或配置不生效

- 确认 Nacos 进程已监听 **8848**，控制台能打开。
- 核对 **Data ID** 是否为 `secondhand-<服务名>.yml`（如 `secondhand-service-chat.yml`）、**Group** 是否为 `DEFAULT_GROUP`。
- 云上部署时检查 `bootstrap.yml` 中的 **`server-addr`** 是否仍为 `localhost`，应改为 Nacos 内网地址或环境变量。
- `optional:nacos` 下 Nacos 不可达时服务仍可能启动，此时以本地 `application.yml` 为准，排查是否误以为自己已切到远程配置。

### 4. WebSocket 连接失败

- 检查后端服务是否正常运行
- 确认 WebSocket 配置正确
- 查看浏览器控制台和服务器日志

### 5. 图片上传失败

- 检查 `uploads` 目录是否存在且有写权限
- 确认文件大小未超过限制（默认 10MB）
- 检查文件格式是否支持

## 🔐 安全说明

- 所有需要认证的接口都需要登录
- 管理员接口需要管理员权限
- 文件上传有大小和格式限制
- SQL 注入防护（使用 MyBatis 参数化查询）
- XSS 防护（前端数据转义）

## 📈 性能优化

- 商品列表分页加载
- 图片懒加载
- WebSocket 连接复用
- 定时任务优化（信用分计算）



## 📄 许可证

本项目仅供学习交流使用。



---

**最后更新**：2026-04-01

