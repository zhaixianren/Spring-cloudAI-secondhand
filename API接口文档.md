## 接口文档（后端 REST API 概览）

说明：
- 基础路径前缀均为 `/api/...`。
- 返回统一结构：`{ code: 0, msg: "OK", data: ... }`；错误时 `code != 0`，`msg` 为错误信息。
- 身份认证：除公开接口外，均需携带登录态（Cookie/Session 或 `Authorization: Bearer <token>`，视前端实现）。
- 时间均为服务器时区（Asia/Shanghai）。

### 1. 鉴权 AuthController（/api/auth）
- POST `/send-code` 发送验证码（注册/登录用）
  - body: `{ phone: string }`
- POST `/register` 注册
  - body: `{ phone, password, code, nickname? }`
- POST `/login` 账号密码登录
  - body: `{ phone, password }`
- POST `/login-by-code` 验证码登录
  - body: `{ phone, code }`
- POST `/logout` 退出登录
- GET `/me` 获取当前登录用户信息

### 2. 用户 UserController（/api/user）
- GET `/profile` 获取个人资料
- POST `/profile` 更新个人资料
  - body: `{ nickname?, gender?, signature? ... }`
- POST `/avatar/upload` 上传头像
  - form-data: `file`(image)
- GET `/trades` 我的交易记录（买家+卖家合并分页）
  - query: `page? number`, `size? number`

### 3. 地址 UserAddressController（/api/address）
- GET `/list` 地址列表
- GET `/default` 默认地址
- POST `/add` 新增地址
- POST `/update` 更新地址
- POST `/delete` 删除地址
- POST `/set-default` 设为默认

### 4. 关注 FollowController（/api/follow）
- POST `/user/{userId}` 关注
- DELETE `/user/{userId}` 取消关注
- GET `/user/{userId}/check` 是否已关注
- GET `/user/{userId}/followers` 粉丝列表
- GET `/user/{userId}/following` 关注列表

### 5. 收藏 CollectController（/api/collect）
- POST `/goods/{goodsId}` 收藏商品
- DELETE `/goods/{goodsId}` 取消收藏
- GET `/goods/{goodsId}/check` 是否已收藏
- GET `/my` 我的收藏（分页）

### 6. 商品 GoodsController（/api/goods）
- POST `/publish` 发布商品
  - body: `{ title, description, price, categoryId, images?[] ... }`
- POST `/upload-images` 上传商品图片（multipart）
  - form-data: `files[]`
- GET `/list` 商品列表（分页/筛选）
  - query: `page,size,categoryId?,sellerId?,status?`
- GET `/search` 搜索
  - query: `q,page,size`
- GET `/{goodsId}` 商品详情

### 7. 订单 OrderController（/api/order）
- POST `/create` 创建订单
  - body: `{ goodsId, addressId, remark? }`
- POST `/confirm-purchase` 买家支付确认（如有支付流程）
  - body: `{ orderId }`
- POST `/confirm-ship` 卖家发货
  - body: `{ orderId, expressNo?, company? }`
- POST `/confirm-receive` 买家确认收货（返回 `needsRating`）
  - body: `{ orderId }`
- POST `/cancel` 取消订单
  - body: `{ orderId, reason? }`
- GET `/{orderId}` 订单详情
- GET `/buyer/list` 我买到的
  - query: `page,size,status?`
- GET `/seller/list` 我卖出的
  - query: `page,size,status?`
- GET `/{orderId}/rating` 查询订单是否已有评价

### 8. 聊天 ChatController（/api/chat）
- POST `/session` 创建/打开会话
  - body: `{ toUserId }`
- GET `/sessions` 会话列表
- GET `/messages` 拉取消息
  - query: `sessionId,page,size`
- POST `/message` 发送消息
  - body: `{ sessionId, content }`
- POST `/read` 标记消息已读
  - body: `{ sessionId }`
- GET `/unread-count` 未读总数（消息）

### 9. 通知 NotificationController（/api/notification）
- GET `/list` 通知列表
  - query: `page,size,type?`
- GET `/unread-count` 未读总数（通知）
- POST `/read` 标记单条已读
  - body: `{ notificationId }`
- POST `/read-all` 全部已读
- POST `/delete` 删除通知
  - body: `{ notificationId }`

### 10. 评价 RatingController（/api/rating）
- POST `/create` 新增评价（买家收货后）
  - body: `{ orderId, rating(1-5), comment?, isAuto? }`
- GET `/order/{orderId}` 查询订单评价
- GET `/goods/{goodsId}` 查询商品评价列表
  - query: `page,size`
- GET `/seller/{sellerId}/average` 卖家平均评分

### 11. 信用 CreditController（/api/credit）
- GET `/me` 我的信用概况
  - 返回：`{ creditLevel, averageRating, completionRate, disputeRate, ... }`
- GET `/me/logs` 信用变动日志（如有）
- POST `/recompute` 触发重算（需管理员/内部）

### 12. 店铺 UserShopController（/api/shop）
- GET `/{userId}` 店铺主页信息（含信用等级等聚合）

### 13. 推荐 RecommendController（/api/recommend）
- POST `/image` 基于图片的相似推荐（如有）
  - form-data: `image`

### 14. 管理 AdminController（/api/admin）
- GET `/goods/pending` 待审核商品列表
- POST `/goods/{id}/approve` 审核通过
- POST `/goods/{id}/reject` 审核拒绝
- POST `/goods/{id}/offshelf` 强制下架
- GET `/goods/all` 全部商品（管理视角）
- PUT `/goods/{id}` 管理编辑
- DELETE `/goods/images/{imageId}` 删除图片
- GET `/users` 用户列表
- POST `/users/{id}/disable` 禁用用户
- GET `/stats` 平台统计

### 15. 全局健康 GlobalController（/api）
- GET `/health` 健康检查（供负载/探活）

---
示例响应（成功）：
```json
{
  "code": 0,
  "msg": "OK",
  "data": { "items": [], "total": 0 }
}
```

错误示例：
```json
{
  "code": 40001,
  "msg": "参数错误"
}
```

鉴权说明：
- 登录接口之外，大多数接口需要用户登录；管理员接口需管理员权限。
- 前端通常以 Cookie/Session 或 `Authorization` 头携带凭据，后端据项目配置验证。

分页通用参数：
- `page` 从 1 开始、`size` 每页条数；返回体附带 `total`/`pages` 等（视实现）。


