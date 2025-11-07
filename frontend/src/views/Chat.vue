<template>
  <div class="chat-page">
    <Header />
    <div class="chat-container">
      <!-- 左侧会话列表 -->
      <div class="session-list">
        <div class="session-header">
          <h2>消息</h2>
        </div>
        <div v-loading="sessionLoading" class="session-items">
          <!-- 通知中心入口 -->
          <div
            class="session-item notification-center"
            :class="{ active: showNotifications }"
            @click="showNotificationCenter"
          >
            <el-avatar :size="50" style="background: #ffd600;">
              <el-icon :size="24" style="color: #000;"><Bell /></el-icon>
            </el-avatar>
            <div class="session-info">
              <div class="session-name-row">
                <span class="session-name">通知中心</span>
                <span v-if="unreadNotificationCount > 0" class="unread-badge">{{ unreadNotificationCount }}</span>
              </div>
              <div class="session-last-message">系统通知</div>
            </div>
          </div>
          
          <div
            v-for="session in sessionList"
            :key="session.sessionId"
            class="session-item"
            :class="{ active: currentSessionId === session.sessionId && !showNotifications }"
            @click="selectSession(session)"
          >
            <el-avatar :src="getAvatarUrl(session.otherUser?.avatarUrl)" :size="50" />
            <div class="session-info">
              <div class="session-name-row">
                <span class="session-name">{{ session.otherUser?.nickname || '用户' + session.otherUser?.userId }}</span>
                <span v-if="session.unreadCount > 0" class="unread-badge">{{ session.unreadCount }}</span>
              </div>
              <div class="session-last-message">{{ session.lastMessage || '暂无消息' }}</div>
              <div class="session-time">{{ formatTime(session.lastMessageTime) }}</div>
            </div>
          </div>
          <el-empty v-if="!sessionLoading && sessionList.length === 0" description="暂无聊天记录" />
        </div>
      </div>

      <!-- 右侧聊天窗口 -->
      <div class="chat-window">
        <!-- 通知中心 -->
        <div v-if="showNotifications" class="notification-content">
          <div class="notification-header">
            <h2>通知中心</h2>
            <el-button text type="primary" @click="markAllNotificationsRead" :disabled="unreadNotificationCount === 0">
              全部标记已读
            </el-button>
          </div>
          <div v-loading="notificationsLoading" class="notifications-list">
            <div
              v-for="notification in notifications"
              :key="notification.notificationId"
              class="notification-item"
              :class="{ unread: !notification.isRead }"
              @click="handleNotificationClick(notification)"
            >
              <div class="notification-icon">
                <el-icon :size="24" style="color: #ffd600;"><Bell /></el-icon>
              </div>
              <div class="notification-content-wrapper">
                <div class="notification-title-row">
                  <span class="notification-title">{{ notification.title }}</span>
                  <el-tag v-if="!notification.isRead" type="warning" size="small">未读</el-tag>
                </div>
                <div class="notification-content-text">{{ notification.content }}</div>
                <div class="notification-time">{{ formatTime(notification.createTime) }}</div>
              </div>
            </div>
            <el-empty v-if="!notificationsLoading && notifications.length === 0" description="暂无通知" />
          </div>
        </div>
        <!-- 聊天窗口 -->
        <div v-else-if="!currentSession" class="chat-placeholder">
          <el-empty description="请选择一个会话开始聊天" />
        </div>
        <div v-else class="chat-content">
          <!-- 聊天头部 -->
          <div class="chat-header">
          <div class="chat-header-info">
            <el-avatar :src="getAvatarUrl(currentSession.otherUser?.avatarUrl)" :size="40" />
            <span class="chat-user-name">{{ currentSession.otherUser?.nickname || '用户' + currentSession.otherUser?.userId }}</span>
            <span class="connection-status" :class="{ 'connected': websocketService.isConnected(), 'disconnected': !websocketService.isConnected() }">
              <el-icon v-if="websocketService.isConnected()"><CircleCheckFilled /></el-icon>
              <el-icon v-else><WarningFilled /></el-icon>
              {{ websocketService.isConnected() ? '实时连接' : '轮询模式' }}
            </span>
          </div>
          </div>

          <!-- 消息列表 -->
          <div class="messages-container" ref="messagesContainer">
            <div v-loading="messagesLoading" class="messages-list">
              <div
                v-for="msg in messages"
                :key="msg.messageId"
                class="message-item"
                :class="{ 'message-sent': msg.senderId === userId, 'message-received': msg.senderId !== userId }"
              >
                <div class="message-content">
                  <div class="message-text">{{ msg.content }}</div>
                  <div class="message-time">{{ formatMessageTime(msg.createTime) }}</div>
                </div>
              </div>
              <el-empty v-if="!messagesLoading && messages.length === 0" description="暂无消息，开始聊天吧" />
            </div>
          </div>

          <!-- 输入框 -->
          <div class="chat-input">
            <el-input
              v-model="inputMessage"
              type="textarea"
              :rows="3"
              placeholder="输入消息..."
              @keydown.ctrl.enter="sendMessage"
              @keydown.meta.enter="sendMessage"
            />
            <div class="input-actions">
              <el-button type="primary" @click="sendMessage" :disabled="!inputMessage.trim() || sending">
                <el-icon><Promotion /></el-icon>
                发送
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Promotion, CircleCheckFilled, WarningFilled, Bell } from '@element-plus/icons-vue'
import Header from '@/components/Header.vue'
import api from '@/utils/api'
import websocketService from '@/utils/websocket'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const sessionList = ref([])
const sessionLoading = ref(false)
const currentSession = ref(null)
const currentSessionId = ref(null)
const messages = ref([])
const messagesLoading = ref(false)
const inputMessage = ref('')
const sending = ref(false)
const userId = ref(null)
const messagesContainer = ref(null)
const pollingTimer = ref(null)
const lastMessageTime = ref(null) // 记录最后一条消息的时间，用于轮询
const showNotifications = ref(false)
const notifications = ref([])
const notificationsLoading = ref(false)
const unreadNotificationCount = ref(0)
const notificationPollingTimer = ref(null)

function getAvatarUrl(url) {
  if (!url) return '/uploads/default_avatar.png'
  if (url.startsWith('http://') || url.startsWith('https://')) {
    return url
  }
  if (url.startsWith('/')) {
    return url
  }
  return '/uploads/' + url
}

function formatTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now - date
  
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 604800000) return Math.floor(diff / 86400000) + '天前'
  
  return date.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' })
}

function formatMessageTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

async function loadSessionList() {
  sessionLoading.value = true
  try {
    const res = await api.get('/chat/sessions')
    console.log('加载会话列表响应:', res.data)
    if (res.data.code === 0) {
      sessionList.value = res.data.data || []
    } else {
      // 如果是未登录错误，直接跳转，不显示错误
      if (res.data.code === 401) {
        userStore.openLoginModal('/chat')
        return
      }
      ElMessage.error(res.data.message || '加载会话列表失败')
    }
  } catch (e) {
    console.error('加载会话列表失败:', e)
    // 如果是未登录错误，直接跳转
    if (e.response?.status === 401) {
      userStore.openLoginModal('/chat')
      return
    }
    ElMessage.error('加载会话列表失败: ' + (e.response?.data?.message || e.message))
  } finally {
    sessionLoading.value = false
  }
}

async function loadMessages(sessionId) {
  if (!sessionId) return
  messagesLoading.value = true
  try {
    const res = await api.get('/chat/messages', {
      params: { sessionId, page: 1, size: 100 }
    })
    if (res.data.code === 0) {
      messages.value = res.data.data.records || []
      // 滚动到底部
      await nextTick()
      scrollToBottom()
      // 标记为已读
      await api.post('/chat/read', null, { params: { sessionId } })
    }
  } catch (e) {
    console.error('加载消息失败:', e)
  } finally {
    messagesLoading.value = false
  }
}

function scrollToBottom() {
  if (messagesContainer.value) {
    const container = messagesContainer.value
    container.scrollTop = container.scrollHeight
  }
}

function selectSession(session) {
  showNotifications.value = false
  stopNotificationPolling()
  currentSession.value = session
  currentSessionId.value = session.sessionId
  loadMessages(session.sessionId)
  
  // 如果WebSocket未连接，确保轮询在运行
  if (!websocketService.isConnected() && !pollingTimer.value) {
    startPolling()
  }
}

async function sendMessage() {
  if (!inputMessage.value.trim() || !currentSession.value || sending.value) {
    return
  }

  const content = inputMessage.value.trim()
  const receiverId = currentSession.value.otherUser.userId
  const sessionId = currentSession.value.sessionId

  sending.value = true
  try {
    // 检查WebSocket连接状态
    const wsConnected = websocketService.isConnected()
    
    if (wsConnected) {
      // 通过WebSocket发送消息
      const sent = websocketService.sendMessage(userId.value, receiverId, sessionId, content)
      
      if (sent) {
        // 立即添加到消息列表（乐观更新）
        const tempMessage = {
          messageId: Date.now(),
          sessionId,
          senderId: userId.value,
          receiverId,
          content,
          messageType: 0,
          isRead: 0,
          createTime: new Date().toISOString()
        }
        messages.value.push(tempMessage)
        inputMessage.value = ''
        
        await nextTick()
        scrollToBottom()
      } else {
        // WebSocket发送失败，改用HTTP API
        await sendMessageViaHttp(userId.value, receiverId, sessionId, content)
      }
    } else {
      // WebSocket未连接，使用HTTP API发送消息
      console.log('WebSocket未连接，使用HTTP API发送消息')
      await sendMessageViaHttp(userId.value, receiverId, sessionId, content)
    }
  } catch (e) {
    console.error('发送消息失败:', e)
    ElMessage.error('发送失败: ' + (e.response?.data?.message || e.message))
  } finally {
    sending.value = false
  }
}

// 通过HTTP API发送消息（备用方案）
async function sendMessageViaHttp(senderId, receiverId, sessionId, content) {
  try {
    // 使用后端API直接发送消息（使用URLSearchParams）
    const params = new URLSearchParams()
    params.append('receiverId', receiverId)
    if (sessionId) {
      params.append('sessionId', sessionId)
    }
    params.append('content', content)
    
    const res = await api.post('/chat/message', params, {
      headers: {
        'Content-Type': 'application/x-www-form-urlencoded'
      }
    })
    
    if (res.data.code === 0) {
      // 从响应中获取sessionId（如果之前没有）
      const actualSessionId = res.data.data?.sessionId || sessionId
      
      // 更新当前会话的sessionId（如果之前没有）
      if (!currentSession.value.sessionId && actualSessionId) {
        currentSession.value.sessionId = actualSessionId
        currentSessionId.value = actualSessionId
      }
      
      // 添加消息到列表
      const message = {
        messageId: res.data.data?.messageId || Date.now(),
        sessionId: actualSessionId,
        senderId,
        receiverId,
        content,
        messageType: 0,
        isRead: 0,
        createTime: new Date().toISOString()
      }
      messages.value.push(message)
      inputMessage.value = ''
      
      await nextTick()
      scrollToBottom()
      
      // 重新加载会话列表以更新最后消息
      await loadSessionList()
    } else {
      throw new Error(res.data.message || '发送失败')
    }
  } catch (e) {
    console.error('HTTP发送消息失败:', e)
    throw e
  }
}

function handleWebSocketMessage(data) {
  console.log('收到WebSocket消息:', data)
  if (data.type === 'message') {
    // 如果是当前会话的消息，添加到消息列表
    if (data.sessionId === currentSessionId.value || 
        (currentSession.value && data.senderId === currentSession.value.otherUser.userId)) {
      // 检查消息是否已存在（避免重复）
      const exists = messages.value.some(m => m.messageId === data.messageId)
      if (!exists) {
        messages.value.push({
          messageId: data.messageId,
          sessionId: data.sessionId,
          senderId: data.senderId,
          receiverId: data.receiverId,
          content: data.content,
          messageType: 0,
          isRead: 1,
          createTime: new Date(data.timestamp).toISOString()
        })
        nextTick(() => scrollToBottom())
      }
    }
    
    // 更新会话列表
    loadSessionList()
  }
}

onMounted(async () => {
  // 检查登录状态
  await userStore.checkSession()
  if (!userStore.isLoggedIn) {
    // 显示登录模态框
    userStore.openLoginModal('/chat')
    return
  }

  userId.value = userStore.userId
  
  // 加载会话列表
  await loadSessionList()
  
  // 加载未读通知数量
  await loadUnreadNotificationCount()
  
  // 如果路由中有userId参数，自动创建/选择会话
  const targetUserId = route.params.userId
  if (targetUserId) {
    const goodsId = route.query.goodsId ? parseInt(route.query.goodsId) : null
    await openChatWithUser(parseInt(targetUserId), goodsId)
  }
  
  // 连接WebSocket（持续尝试连接）
  console.log('🔌 开始连接WebSocket, userId:', userId.value)
  websocketService.connect(userId.value, handleWebSocketMessage, (error) => {
    console.error('❌ WebSocket连接错误:', error)
    // WebSocket连接失败，启动轮询，同时继续尝试重连
    startPolling()
  }).then(() => {
    console.log('✅ WebSocket连接成功!')
    console.log('连接状态:', websocketService.getConnectionStatus())
    // 连接成功后停止轮询
    stopPolling()
  }).catch((e) => {
    console.error('❌ WebSocket连接失败:', e)
    // 启动轮询作为备用方案，同时继续尝试重连（重连逻辑在websocket.js中）
    startPolling()
  })
  
  // 延迟检查，如果WebSocket未连接，启动轮询
  setTimeout(() => {
    const status = websocketService.getConnectionStatus()
    console.log('WebSocket连接状态检查:', status)
    if (!status.connected) {
      console.log('⚠️ WebSocket未连接，启动轮询机制（同时继续尝试重连）')
      startPolling()
    } else {
      console.log('✅ WebSocket已连接，无需轮询')
    }
  }, 2000)
})

// 启动轮询检查新消息
function startPolling() {
  if (pollingTimer.value) {
    return // 已经在轮询中
  }
  
  console.log('📡 启动轮询机制（WebSocket未连接时）')
  pollingTimer.value = setInterval(async () => {
    // 如果WebSocket已连接，停止轮询
    if (websocketService.isConnected()) {
      console.log('✅ WebSocket已连接，停止轮询')
      stopPolling()
      return
    }
    
    // 检查登录状态，如果未登录则停止轮询并跳转
    await userStore.checkSession()
    if (!userStore.isLoggedIn) {
      console.log('⚠️ 用户未登录，停止轮询并跳转')
      stopPolling()
      userStore.openLoginModal('/chat')
      return
    }
    
    // 只检查新消息，不刷新整个页面
    if (currentSessionId.value) {
      await checkNewMessages()
    }
    
    // 更新会话列表（只更新数据，不刷新页面）
    try {
      const res = await api.get('/chat/sessions')
      if (res.data.code === 0) {
        // 只更新数据，不触发页面刷新
        sessionList.value = res.data.data || []
      } else if (res.data.code === 401) {
        // 未登录，停止轮询并跳转
        stopPolling()
        userStore.openLoginModal('/chat')
        return
      }
    } catch (e) {
      // 如果是401错误，停止轮询并跳转
      if (e.response?.status === 401) {
        stopPolling()
        userStore.openLoginModal('/chat')
        return
      }
      // 其他错误静默失败，不显示错误
      console.error('轮询更新会话列表失败:', e)
    }
  }, 5000) // 改为每5秒轮询一次，减少频率
}

// 停止轮询
function stopPolling() {
  if (pollingTimer.value) {
    clearInterval(pollingTimer.value)
    pollingTimer.value = null
  }
}

// 检查新消息（只更新新消息，不刷新整个列表）
async function checkNewMessages() {
  if (!currentSessionId.value) return
  
  try {
    const res = await api.get('/chat/messages', {
      params: { sessionId: currentSessionId.value, page: 1, size: 100 }
    })
    
    if (res.data.code === 0) {
      const newMessages = res.data.data.records || []
      
      // 检查是否有新消息（通过比较messageId）
      const currentMessageIds = new Set(messages.value.map(m => m.messageId))
      
      // 只添加新消息，不替换整个列表
      let hasNewMessages = false
      newMessages.forEach(msg => {
        if (!currentMessageIds.has(msg.messageId)) {
          messages.value.push(msg)
          hasNewMessages = true
        }
      })
      
      // 如果有新消息，滚动到底部
      if (hasNewMessages) {
        await nextTick()
        scrollToBottom()
        console.log('📨 收到新消息（轮询）')
      }
    } else if (res.data.code === 401) {
      // 未登录，停止轮询并跳转
      stopPolling()
      userStore.openLoginModal('/chat')
      return
    }
  } catch (e) {
    // 如果是401错误，停止轮询并跳转
    if (e.response?.status === 401) {
      stopPolling()
      userStore.openLoginModal('/chat')
      return
    }
    console.error('检查新消息失败:', e)
  }
}

async function openChatWithUser(otherUserId, goodsId) {
  try {
    console.log('打开聊天: otherUserId=', otherUserId, 'goodsId=', goodsId)
    // 创建或获取会话
    const res = await api.post('/chat/session', null, {
      params: { otherUserId, goodsId }
    })
    
    console.log('创建会话响应:', res.data)
    if (res.data.code === 0) {
      const sessionId = res.data.data.sessionId
      // 重新加载会话列表
      await loadSessionList()
      // 找到对应的会话并选中
      const session = sessionList.value.find(s => s.sessionId === sessionId)
      if (session) {
        selectSession(session)
      } else {
        ElMessage.warning('会话创建成功，但未找到会话信息')
      }
    } else {
      ElMessage.error(res.data.message || '创建会话失败')
    }
  } catch (e) {
    console.error('打开聊天失败:', e)
    ElMessage.error('打开聊天失败: ' + (e.response?.data?.message || e.message))
  }
}

// 通知中心相关函数
async function showNotificationCenter() {
  showNotifications.value = true
  currentSession.value = null
  currentSessionId.value = null
  await loadNotifications()
  startNotificationPolling()
}

async function loadNotifications() {
  notificationsLoading.value = true
  try {
    const res = await api.get('/notification/list', {
      params: { page: 1, size: 50 }
    })
    if (res.data.code === 0) {
      notifications.value = res.data.data.notifications || []
      unreadNotificationCount.value = res.data.data.unreadCount || 0
    }
  } catch (e) {
    console.error('加载通知列表失败:', e)
  } finally {
    notificationsLoading.value = false
  }
}

async function loadUnreadNotificationCount() {
  try {
    const res = await api.get('/notification/unread-count')
    if (res.data.code === 0) {
      unreadNotificationCount.value = res.data.data || 0
    }
  } catch (e) {
    console.error('加载未读通知数量失败:', e)
  }
}

function handleNotificationClick(notification) {
  // 标记为已读
  if (!notification.isRead) {
    api.post('/notification/read', null, {
      params: { notificationId: notification.notificationId }
    }).then(() => {
      notification.isRead = true
      if (unreadNotificationCount.value > 0) {
        unreadNotificationCount.value--
      }
    }).catch(e => {
      console.error('标记通知已读失败:', e)
    })
  }
  
  // 根据通知类型跳转
  if (notification.actionUrl) {
    router.push(notification.actionUrl)
  } else if (notification.relatedType === 'order' && notification.relatedId) {
    // 如果是订单相关通知，跳转到订单详情页
    router.push(`/order/${notification.relatedId}`)
  }
}

async function markAllNotificationsRead() {
  try {
    const res = await api.post('/notification/read-all')
    if (res.data.code === 0) {
      ElMessage.success('全部标记已读成功')
      await loadNotifications()
      unreadNotificationCount.value = 0
    }
  } catch (e) {
    console.error('标记全部已读失败:', e)
    ElMessage.error('操作失败')
  }
}

function startNotificationPolling() {
  // 每10秒轮询一次未读通知数量
  if (notificationPollingTimer.value) {
    clearInterval(notificationPollingTimer.value)
  }
  notificationPollingTimer.value = setInterval(async () => {
    if (showNotifications.value) {
      await loadNotifications()
    } else {
      await loadUnreadNotificationCount()
    }
  }, 10000)
}

function stopNotificationPolling() {
  if (notificationPollingTimer.value) {
    clearInterval(notificationPollingTimer.value)
    notificationPollingTimer.value = null
  }
}

onUnmounted(() => {
  stopPolling()
  stopNotificationPolling()
  websocketService.disconnect()
})

watch(() => userStore.userId, (newUserId) => {
  if (newUserId) {
    userId.value = newUserId
  }
})
</script>

<style scoped>
.chat-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.chat-container {
  display: flex;
  max-width: 1400px;
  margin: 20px auto;
  height: calc(100vh - 100px);
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.session-list {
  width: 300px;
  border-right: 1px solid #e0e0e0;
  display: flex;
  flex-direction: column;
}

.session-header {
  padding: 20px;
  border-bottom: 1px solid #e0e0e0;
}

.session-header h2 {
  margin: 0;
  font-size: 20px;
  font-weight: bold;
}

.session-items {
  flex: 1;
  overflow-y: auto;
}

.session-item {
  display: flex;
  padding: 15px;
  cursor: pointer;
  border-bottom: 1px solid #f0f0f0;
  transition: background 0.2s;
}

.session-item:hover {
  background: #f9f9f9;
}

.session-item.active {
  background: #e8f4fd;
}

.notification-center.active {
  background: #fffef0;
  border-left: 3px solid #ffd600;
}

.session-info {
  flex: 1;
  margin-left: 12px;
  overflow: hidden;
}

.session-name-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.session-name {
  font-weight: bold;
  font-size: 14px;
  color: #333;
}

.unread-badge {
  background: #ff4d4f;
  color: #fff;
  border-radius: 10px;
  padding: 2px 8px;
  font-size: 12px;
  min-width: 20px;
  text-align: center;
}

.session-last-message {
  font-size: 12px;
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: 4px;
}

.session-time {
  font-size: 11px;
  color: #999;
}

.chat-window {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.chat-placeholder {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.chat-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0; /* 确保flex子元素可以正确收缩 */
  overflow: hidden; /* 防止内容溢出 */
}

.chat-header {
  padding: 15px 20px;
  border-bottom: 1px solid #e0e0e0;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.chat-header-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.chat-user-name {
  font-weight: bold;
  font-size: 16px;
  margin-right: 12px;
}

.connection-status {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  padding: 4px 8px;
  border-radius: 4px;
  background: #f0f0f0;
}

.connection-status.connected {
  color: #67c23a;
  background: #f0f9ff;
}

.connection-status.disconnected {
  color: #e6a23c;
  background: #fef0e6;
}

.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #f9f9f9;
  min-height: 0; /* 确保flex子元素可以正确收缩 */
}

.messages-list {
  min-height: 100%;
}

.message-item {
  margin-bottom: 15px;
  display: flex;
}

.message-item.message-sent {
  justify-content: flex-end;
}

.message-item.message-received {
  justify-content: flex-start;
}

.message-content {
  max-width: 70%;
  padding: 10px 15px;
  border-radius: 12px;
  word-wrap: break-word;
}

.message-sent .message-content {
  background: #409eff;
  color: #fff;
}

.message-received .message-content {
  background: #fff;
  color: #333;
  border: 1px solid #e0e0e0;
}

.message-text {
  font-size: 14px;
  line-height: 1.5;
}

.message-time {
  font-size: 11px;
  margin-top: 4px;
  opacity: 0.7;
}

.chat-input {
  padding: 15px 20px;
  border-top: 1px solid #e0e0e0;
  background: #fff;
  position: relative;
  z-index: 10;
  flex-shrink: 0; /* 防止输入区域被压缩 */
}

.input-actions {
  margin-top: 10px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  width: 100%;
  flex-shrink: 0; /* 防止按钮区域被压缩 */
}

.input-actions .el-button {
  min-width: 100px;
  height: 40px;
}

/* 通知中心样式 */
.notification-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.notification-header {
  padding: 20px;
  border-bottom: 1px solid #e0e0e0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.notification-header h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}

.notifications-list {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}

.notification-item {
  padding: 15px;
  margin-bottom: 12px;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  gap: 15px;
  background: #fff;
}

.notification-item:hover {
  border-color: #ffd600;
  box-shadow: 0 2px 8px rgba(255, 214, 0, 0.2);
}

.notification-item.unread {
  background: #fffef0;
  border-color: #ffd600;
}

.notification-icon {
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fffef0;
  border-radius: 50%;
}

.notification-content-wrapper {
  flex: 1;
  min-width: 0;
}

.notification-title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.notification-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.notification-content-text {
  font-size: 14px;
  color: #666;
  line-height: 1.6;
  margin-bottom: 8px;
}

.notification-time {
  font-size: 12px;
  color: #999;
}
</style>

