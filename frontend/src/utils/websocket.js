import SockJS from 'sockjs-client'
import { Stomp } from 'stompjs'

/**
 * 与后端 JwtStompChannelInterceptor 一致：STOMP CONNECT 必须带 Bearer，否则 CONNECT 被拒绝，
 * 后续经 WebSocket 发送的消息会因 Principal 校验失败被服务端静默丢弃。
 */
function buildStompConnectHeaders() {
  const token = localStorage.getItem('accessToken')
  if (!token) return {}
  const normalized = token.startsWith('Bearer ') ? token.slice(7) : token
  return { Authorization: `Bearer ${normalized}` }
}

class WebSocketService {
  constructor() {
    this.stompClient = null
    this.connected = false
    this.subscriptions = new Map()
    this.reconnectAttempts = 0
    this.maxReconnectAttempts = 5
    this.reconnectDelay = 3000
  }

  connect(userId, onMessage, onError) {
    if (this.connected) {
      return Promise.resolve()
    }

    return new Promise((resolve, reject) => {
      // 使用相对路径，通过Vite代理访问
      const socket = new SockJS('/ws/chat')
      this.stompClient = Stomp.over(socket)
      
      // 禁用调试信息
      this.stompClient.debug = null
      
      this.stompClient.connect(
        buildStompConnectHeaders(),
        (frame) => {
          console.log('✅ WebSocket连接成功!')
          console.log('连接信息:', frame)
          this.connected = true
          this.reconnectAttempts = 0
          
          // 订阅个人消息队列
          const subscription = this.stompClient.subscribe(`/user/${userId}/queue/messages`, (message) => {
            console.log('收到WebSocket消息:', message.body)
            const data = JSON.parse(message.body)
            if (onMessage) {
              onMessage(data)
            }
          })
          
          this.subscriptions.set('user-messages', subscription)
          console.log('已订阅消息队列: /user/' + userId + '/queue/messages')
          resolve()
        },
        (error) => {
          console.error('❌ WebSocket连接失败:', error)
          console.error('错误详情:', error.headers, error.body)
          this.connected = false
          if (onError) {
            onError(error)
          }
          this.handleReconnect(userId, onMessage, onError)
          reject(error)
        }
      )
    })
  }

  handleReconnect(userId, onMessage, onError) {
    // 移除重连次数限制，持续尝试连接
    this.reconnectAttempts++
    const attemptNum = this.reconnectAttempts
    console.log(`🔄 尝试重连 WebSocket (第${attemptNum}次)...`)
    
    setTimeout(() => {
      // 如果已经连接成功，停止重连
      if (this.isConnected()) {
        console.log('✅ WebSocket已连接，停止重连')
        return
      }
      
      this.connect(userId, onMessage, onError)
        .then(() => {
          console.log('✅ WebSocket重连成功!')
          this.reconnectAttempts = 0
        })
        .catch(() => {
          // 重连失败，继续尝试
          console.log(`⚠️ 重连失败，${this.reconnectDelay / 1000}秒后继续尝试...`)
          this.handleReconnect(userId, onMessage, onError)
        })
    }, this.reconnectDelay)
  }

  sendMessage(senderId, receiverId, sessionId, content) {
    if (!this.connected || !this.stompClient) {
      console.error('WebSocket未连接')
      return false
    }

    const message = {
      senderId,
      receiverId,
      sessionId,
      content
    }

    this.stompClient.send('/app/chat/send', {}, JSON.stringify(message))
    return true
  }

  disconnect() {
    // 取消所有订阅
    this.subscriptions.forEach((subscription) => {
      subscription.unsubscribe()
    })
    this.subscriptions.clear()

    if (this.stompClient && this.connected) {
      this.stompClient.disconnect()
      this.connected = false
      console.log('WebSocket已断开')
    }
  }

  isConnected() {
    // 检查连接状态：需要stompClient存在、connected为true，且stompClient.connected也为true
    const connected = this.connected && this.stompClient && this.stompClient.connected === true
    if (!connected) {
      console.log('WebSocket连接状态检查: 未连接')
      console.log('- this.connected:', this.connected)
      console.log('- this.stompClient存在:', !!this.stompClient)
      console.log('- this.stompClient.connected:', this.stompClient?.connected)
    }
    return connected
  }
  
  getConnectionStatus() {
    return {
      connected: this.isConnected(),
      hasClient: !!this.stompClient,
      subscriptions: this.subscriptions.size,
      reconnectAttempts: this.reconnectAttempts
    }
  }
}

// 导出单例
export default new WebSocketService()

