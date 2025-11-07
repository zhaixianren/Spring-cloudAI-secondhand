# 聊天功能使用说明

## 功能概述

已实现完整的实时聊天功能，用户可以在平台上与卖家进行实时对话。

## 数据库初始化

### 步骤1：执行SQL脚本

在MySQL中执行 `create-chat-tables.sql` 文件创建聊天相关的表：

```bash
mysql -u root -p secondhand_db < create-chat-tables.sql
```

或者直接在MySQL客户端中执行文件内容。

## 后端安装依赖

### 步骤2：安装WebSocket依赖

依赖已添加到 `pom.xml`，如果还未安装，运行：

```bash
cd backend
mvn clean install
```

## 前端安装依赖

### 步骤3：安装前端依赖

```bash
cd frontend
npm install
```

这会自动安装 `sockjs-client` 和 `stompjs` 库。

## 功能说明

### 1. 聊天入口

- **商品详情页**：点击"聊一聊"按钮，自动跳转到与卖家的聊天页面
- **浮动按钮**：点击右侧的"消息"按钮，进入聊天列表页面
- **直接访问**：访问 `/chat` 查看所有聊天会话

### 2. 聊天功能

- **实时消息**：使用WebSocket实现实时消息推送
- **消息历史**：自动加载历史消息记录
- **未读提醒**：显示未读消息数量
- **已读状态**：打开会话时自动标记消息为已读

### 3. API接口

#### REST API（HTTP）

- `POST /api/chat/session` - 创建或获取聊天会话
- `GET /api/chat/sessions` - 获取用户的聊天会话列表
- `GET /api/chat/messages` - 获取会话的消息列表
- `POST /api/chat/read` - 标记消息为已读
- `GET /api/chat/unread-count` - 获取未读消息数

#### WebSocket端点

- 连接地址：`ws://localhost:8080/ws/chat`
- 发送消息：`/app/chat/send`
- 接收消息：`/user/{userId}/queue/messages`

## 使用流程

1. **用户A在商品详情页点击"聊一聊"**
   - 系统自动创建或获取与卖家的聊天会话
   - 跳转到聊天页面，自动打开与卖家的对话

2. **发送消息**
   - 在输入框输入消息内容
   - 点击"发送"按钮或按 `Ctrl+Enter`（Mac: `Cmd+Enter`）
   - 消息通过WebSocket实时发送给接收者

3. **接收消息**
   - 接收者在线时，消息通过WebSocket实时推送
   - 接收者离线时，消息保存在数据库中
   - 下次打开聊天页面时自动加载未读消息

4. **查看聊天列表**
   - 点击"消息"按钮查看所有聊天会话
   - 会话列表按最后消息时间排序
   - 显示未读消息数量

## 技术架构

### 后端

- **Spring Boot WebSocket**：使用STOMP协议
- **数据库**：MySQL存储聊天会话和消息
- **实时推送**：使用 `SimpMessagingTemplate` 进行点对点消息推送

### 前端

- **SockJS + STOMP**：WebSocket客户端
- **Vue 3**：聊天界面组件
- **自动重连**：WebSocket断线自动重连机制

## 注意事项

1. **用户认证**：所有聊天功能需要用户登录
2. **WebSocket连接**：首次进入聊天页面时自动连接
3. **消息持久化**：所有消息都会保存到数据库
4. **会话管理**：同一对用户只有一个会话，按商品ID区分（可选）

## 故障排查

### WebSocket连接失败

- 检查后端服务是否启动
- 检查端口8080是否被占用
- 检查浏览器控制台的错误信息

### 消息发送失败

- 检查WebSocket连接状态
- 检查用户是否已登录
- 查看后端日志

### 消息未实时推送

- 检查WebSocket连接是否正常
- 确认接收者在线
- 检查网络连接

## 后续扩展

可以添加的功能：
- 图片/文件发送
- 消息撤回
- 消息搜索
- 群聊功能
- 消息推送通知


