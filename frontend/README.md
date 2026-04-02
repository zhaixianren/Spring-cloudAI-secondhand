# 校园二手交易平台 - 前端

## 启动步骤

### 1. 安装依赖
```bash
npm install
```

### 2. 启动开发服务器
```bash
npm run dev
```

### 3. 访问应用
浏览器打开 `http://localhost:3000`

## 重要说明

### 端口配置
- **前端**：`http://localhost:3000`（Vue 开发服务器）
- **网关/API**：`http://localhost:8081`（Spring Cloud Gateway，再由网关转发到各微服务）

### 启动顺序
1. **先启动网关与各微服务**：确保 `http://localhost:8081` 可访问（或按项目文档启动）
2. **再启动前端**：运行 `npm run dev`，前端会自动代理 API 请求到后端

### 代理配置
前端通过 Vite 代理将 `/api` 和 `/uploads` 请求转发到后端：
- `/api/*` → `http://localhost:8081/api/*`
- `/uploads/*` → `http://localhost:8081/uploads/*`（经网关转发到 user 服务，见 `vite.config.js`）

## 常见问题

### 无法访问 localhost:3000
- 检查前端是否已启动：运行 `npm run dev`
- 检查端口 3000 是否被占用
- 查看终端是否有错误信息

### API 请求失败
- 确保网关已启动并运行在 `http://localhost:8081`
- 检查浏览器控制台的错误信息
- 确认 API 可以正常访问（如 `http://localhost:8081/api/auth/me`，需已登录态或按接口要求）
