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
- **后端**：`http://localhost:8080`（Spring Boot API 服务器）

### 启动顺序
1. **先启动后端**：确保 `http://localhost:8080` 可以访问
2. **再启动前端**：运行 `npm run dev`，前端会自动代理 API 请求到后端

### 代理配置
前端通过 Vite 代理将 `/api` 和 `/uploads` 请求转发到后端：
- `/api/*` → `http://localhost:8080/api/*`
- `/uploads/*` → `http://localhost:8080/uploads/*`

## 常见问题

### 无法访问 localhost:3000
- 检查前端是否已启动：运行 `npm run dev`
- 检查端口 3000 是否被占用
- 查看终端是否有错误信息

### API 请求失败
- 确保后端已启动并运行在 `http://localhost:8080`
- 检查浏览器控制台的错误信息
- 确认后端 API 可以正常访问（如 `http://localhost:8080/api/auth/me`）
