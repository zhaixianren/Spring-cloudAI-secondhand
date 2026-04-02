/**
 * 官方客服会话：与 user 表中某一固定 user_id 聊天。
 * 请在库里为该用户设置昵称「闲人客服」（或任意昵称，前端会按 ID 显示固定名称）。
 * 构建/开发时可通过 VITE_CUSTOMER_SERVICE_USER_ID 覆盖（默认与后端 customer-service.user-id 一致，如 5）。
 */
const raw = import.meta.env.VITE_CUSTOMER_SERVICE_USER_ID
export const CUSTOMER_SERVICE_USER_ID =
  raw !== undefined && raw !== '' && !Number.isNaN(Number(raw)) ? Number(raw) : 5

export const CUSTOMER_SERVICE_DISPLAY_NAME = '闲人客服'
