import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true
})

// 请求拦截器 - 添加请求日志
api.interceptors.request.use(
  config => {
    const token = localStorage.getItem('accessToken')
    const url = config.url || ''
    const isAuthEndpoint = url.startsWith('/auth/login')
      || url.startsWith('/auth/login-by-code')
      || url.startsWith('/auth/register')
      || url.startsWith('/auth/send-code')

    config.headers = config.headers || {}
    // 登录/注册相关接口不应携带历史 token，避免旧 token 干扰鉴权链路
    if (isAuthEndpoint) {
      delete config.headers.Authorization
    } else if (token) {
      const normalizedToken = token.startsWith('Bearer ') ? token.slice(7) : token
      // 统一强制覆盖注入 Authorization，避免个别请求对象导致 header 丢失
      config.headers.Authorization = `Bearer ${normalizedToken}`
    }
    console.log('发送请求:', config.method?.toUpperCase(), config.url, config.params || config.data)
    return config
  },
  error => {
    console.error('请求错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
api.interceptors.response.use(
  response => {
    // 如果是401错误，静默处理（不输出日志，避免刷屏）
    if (response.data?.code === 401) {
      return Promise.reject({
        response: {
          status: 401,
          data: response.data
        }
      })
    }
    return response
  },
  error => {
    // 401 不再在这里全局 logout：
    // 某些边缘接口（如未读数）401 会导致“刚登录立刻被登出”的误判。
    // 登录态统一交给业务侧显式调用 /auth/me 决定。
    if (error.response?.status === 401) {
      return Promise.reject(error)
    }
    
    // 其他错误才显示日志和提示
    if (error.response?.status !== 401) {
      console.error('响应错误:', error.config?.url, error.message, error.response?.data)
    }
    
    if (error.response?.status === 403) {
      // 403错误由路由守卫或页面组件处理，这里不重复提示
      // 避免"需要管理员权限"的提示重复出现
    } else if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时，请检查网络连接')
    } else if (!error.response) {
      ElMessage.error('无法连接到服务器，请确认后端服务已启动')
    } else if (error.response?.status !== 401) {
      // 401错误不显示提示
      ElMessage.error(error.response?.data?.message || '请求失败')
    }
    return Promise.reject(error)
  }
)

export default api

